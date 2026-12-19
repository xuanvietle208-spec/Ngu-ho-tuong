package com.example.myapp.data

import android.util.Log
import com.example.myapp.domain.FinanceData
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import kotlin.coroutines.cancellation.CancellationException

/**
 * Lưu bản sao lưu tại `users/{uid}/backups/{backupId}`:
 *
 * - Tài liệu `backupId` là phần mô tả: `status`, `schema`, `createdAt`, `counts`.
 * - Các subcollection `wallets`, `txns`, `budgets`, `goals`, `categories` chứa dữ liệu.
 *
 * Quy trình ghi: tạo phần mô tả với `status = uploading`, ghi dữ liệu theo từng lô,
 * rồi mới đổi sang `complete`. Bản đang ghi dở không bao giờ được dùng để khôi phục,
 * và bản cũ chỉ bị xóa sau khi bản mới đã hoàn tất, nên lỗi giữa chừng không làm mất bản đang tốt.
 */
class FirestoreBackupRepository(
    private val firestore: FirebaseFirestore,
    private val auth: AuthRepository,
) : BackupRepository {

    private companion object {
        const val TAG = "Backup"
        const val BATCH_SIZE = 400 // Firestore cho tối đa 500 thao tác mỗi lô
        const val READ_TIMEOUT_MS = 30_000L
        const val TRANSFER_TIMEOUT_MS = 180_000L
        const val STALE_UPLOAD_MS = 60 * 60 * 1000L // bản ghi dở quá 1 giờ coi như bị bỏ

        const val STATUS_UPLOADING = "uploading"
        const val STATUS_COMPLETE = "complete"

        const val WALLETS = "wallets"
        const val TXNS = "txns"
        const val BUDGETS = "budgets"
        const val GOALS = "goals"
        const val CATEGORIES = "categories"
        val COLLECTIONS = listOf(WALLETS, TXNS, BUDGETS, GOALS, CATEGORIES)
    }

    private class Meta(
        val id: String,
        val complete: Boolean,
        val createdAtMillis: Long,
        val schema: Int,
        val counts: BackupCounts?,
    )

    override suspend fun latest(): Result<BackupInfo?> = guarded(READ_TIMEOUT_MS) {
        latestOf(readMetas(uid()))?.toInfo()
    }

    override suspend fun backup(data: FinanceData, replacing: String?): Result<BackupInfo> = guarded(TRANSFER_TIMEOUT_MS) {
        val uid = uid()
        // Kiểm tra dữ liệu trên máy trước mọi thao tác mạng, để dữ liệu hỏng không thay bản sao lưu tốt.
        val payload = try {
            BackupCodec.encode(data)
        } catch (e: IllegalArgumentException) {
            throw BackupException("Dữ liệu trên máy không hợp lệ nên chưa thể sao lưu: ${e.message}", e)
        }

        // Đọc từ máy chủ trước khi ghi: vừa kiểm tra có mạng, vừa biết các bản cũ cần dọn.
        val old = readMetas(uid)
        if (latestOf(old)?.id != replacing) {
            throw BackupException("Bản sao lưu trên đám mây đã thay đổi (có thể từ thiết bị khác). Hãy kiểm tra lại rồi sao lưu.")
        }

        val ref = backups(uid).document()
        ref.set(
            mapOf(
                "schema" to BackupCodec.SCHEMA,
                "status" to STATUS_UPLOADING,
                "createdAt" to FieldValue.serverTimestamp(),
                "counts" to payload.counts.toMap(),
            ),
        ).await()

        upload(ref, WALLETS, payload.wallets)
        upload(ref, TXNS, payload.txns)
        upload(ref, BUDGETS, payload.budgets)
        upload(ref, GOALS, payload.goals)
        upload(ref, CATEGORIES, payload.categories)

        ref.update("status", STATUS_COMPLETE).await()

        val createdAt = ref.get(Source.SERVER).await().getTimestamp("createdAt")?.toDate()?.time
            ?: System.currentTimeMillis()
        removeOld(uid, old)
        BackupInfo(ref.id, createdAt, payload.counts)
    }

    override suspend fun restore(backupId: String): Result<FinanceData> = guarded(TRANSFER_TIMEOUT_MS) {
        val uid = uid()
        val doc = backups(uid).document(backupId).get(Source.SERVER).await()
        if (!doc.exists()) {
            throw BackupException("Bản sao lưu này không còn nữa (có thể đã được thay bằng bản mới hơn). Hãy tải lại.")
        }
        val meta = metaOf(doc)
        if (!meta.complete) throw BackupException("Bản sao lưu này chưa hoàn tất.")
        if (meta.schema > BackupCodec.SCHEMA) {
            throw BackupException("Bản sao lưu do phiên bản ứng dụng mới hơn tạo ra. Hãy cập nhật ứng dụng.")
        }
        val counts = meta.counts ?: throw BackupException("Bản sao lưu bị lỗi.")
        val ref = backups(uid).document(meta.id)

        suspend fun read(name: String, expected: Int): List<BackupItem> {
            val docs = ref.collection(name).get(Source.SERVER).await().documents
            if (docs.size != expected) {
                throw BackupException("Bản sao lưu không đầy đủ ($name: ${docs.size}/$expected).")
            }
            return docs.map { BackupItem(it.data ?: emptyMap()) }
        }

        val payload = BackupPayload(
            wallets = read(WALLETS, counts.wallets),
            txns = read(TXNS, counts.txns),
            budgets = read(BUDGETS, counts.budgets),
            goals = read(GOALS, counts.goals),
            categories = read(CATEGORIES, counts.categories),
        )
        try {
            BackupCodec.decode(payload)
        } catch (e: IllegalArgumentException) {
            throw BackupException("Bản sao lưu bị lỗi: ${e.message}", e)
        }
    }

    // ---- Firestore ----

    private fun backups(uid: String): CollectionReference =
        firestore.collection("users").document(uid).collection("backups")

    private fun uid(): String =
        auth.session.value?.uid?.takeIf { it.isNotBlank() } ?: throw BackupException("Vui lòng đăng nhập lại.")

    private suspend fun readMetas(uid: String): List<Meta> =
        backups(uid).get(Source.SERVER).await().documents.map(::metaOf)

    private fun metaOf(d: DocumentSnapshot) = Meta(
        id = d.id,
        complete = d.getString("status") == STATUS_COMPLETE,
        createdAtMillis = d.getTimestamp("createdAt")?.toDate()?.time ?: 0L,
        schema = (d.getLong("schema") ?: 0L).toInt(),
        counts = countsOf(d.get("counts")),
    )

    private fun latestOf(metas: List<Meta>): Meta? =
        metas.filter { it.complete && it.counts != null }.maxByOrNull { it.createdAtMillis }

    private fun Meta.toInfo() = BackupInfo(id, createdAtMillis, counts!!)

    private suspend fun upload(ref: DocumentReference, name: String, items: List<BackupItem>) {
        val target = ref.collection(name)
        for (chunk in items.chunked(BATCH_SIZE)) {
            val batch = firestore.batch()
            chunk.forEach { batch.set(target.document(it.fields.getValue("pos").toString()), it.fields) }
            batch.commit().await()
        }
    }

    /** Xóa các bản cũ sau khi bản mới đã hoàn tất. Lỗi ở đây không làm hỏng bản sao lưu vừa tạo. */
    private suspend fun removeOld(uid: String, old: List<Meta>) {
        val now = System.currentTimeMillis()
        for (meta in old) {
            // Không đụng vào bản đang được thiết bị khác ghi dở (trừ khi bị bỏ quá lâu).
            val abandoned = !meta.complete && meta.createdAtMillis > 0 && now - meta.createdAtMillis > STALE_UPLOAD_MS
            if (!meta.complete && !abandoned) continue
            try {
                val ref = backups(uid).document(meta.id)
                for (name in COLLECTIONS) {
                    val docs = ref.collection(name).get(Source.SERVER).await().documents
                    for (chunk in docs.chunked(BATCH_SIZE)) {
                        val batch = firestore.batch()
                        chunk.forEach { batch.delete(it.reference) }
                        batch.commit().await()
                    }
                }
                ref.delete().await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Chưa dọn được bản sao lưu cũ ${meta.id}", e)
            }
        }
    }

    // ---- Lỗi ----

    private suspend fun <T> guarded(timeoutMs: Long, block: suspend () -> T): Result<T> = try {
        Result.success(withTimeout(timeoutMs) { block() })
    } catch (e: TimeoutCancellationException) {
        Result.failure(BackupException("Hết thời gian chờ. Hãy kiểm tra kết nối mạng và thử lại.", e))
    } catch (e: CancellationException) {
        throw e
    } catch (e: BackupException) {
        Result.failure(e)
    } catch (e: FirebaseFirestoreException) {
        Log.w(TAG, "Lỗi Firestore: ${e.code}", e)
        Result.failure(BackupException(messageOf(e), e))
    } catch (e: Exception) {
        Log.w(TAG, "Lỗi không xác định", e)
        Result.failure(BackupException("Không thực hiện được, vui lòng thử lại.", e))
    }

    private fun messageOf(e: FirebaseFirestoreException): String = when (e.code) {
        FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "Chưa có quyền sao lưu. Cần cập nhật Firestore rules trên Firebase."
        FirebaseFirestoreException.Code.UNAVAILABLE,
        FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> "Không kết nối được máy chủ."
        FirebaseFirestoreException.Code.UNAUTHENTICATED -> "Phiên đăng nhập đã hết hạn, hãy đăng nhập lại."
        FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED -> "Đã vượt hạn mức Firestore, hãy thử lại sau."
        else -> "Lỗi Firestore (${e.code})."
    }

    private fun BackupCounts.toMap(): Map<String, Int> = mapOf(
        WALLETS to wallets, TXNS to txns, BUDGETS to budgets, GOALS to goals, CATEGORIES to categories,
    )

    private fun countsOf(raw: Any?): BackupCounts? {
        val map = raw as? Map<*, *> ?: return null
        fun n(key: String): Int? = (map[key] as? Number)?.toInt()?.takeIf { it >= 0 }
        return BackupCounts(
            wallets = n(WALLETS) ?: return null,
            txns = n(TXNS) ?: return null,
            budgets = n(BUDGETS) ?: return null,
            goals = n(GOALS) ?: return null,
            categories = n(CATEGORIES) ?: return null,
        )
    }
}
