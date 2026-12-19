package com.example.myapp.data

import android.util.Log
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.snapshots
import java.security.SecureRandom
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.tasks.await

data class GroupInvite(
    val code: String,
    val groupId: String,
    val ownerUid: String,
    val createdAt: Timestamp,
    val requesterUid: String?,
    val requesterName: String?
)

data class InviteInbox(
    val uid: String = "",
    val invites: List<GroupInvite> = emptyList(),
    val error: String? = null
)

interface GroupInviteRepository {
    fun observeInbox(): Flow<InviteInbox>

    suspend fun issue(
        groupId: String
    ): String

    suspend fun request(
        code: String
    )

    suspend fun decide(
        invite: GroupInvite,
        approve: Boolean
    )
}

internal const val INVITE_TTL_MS = 600_000L

internal object InviteCode {
    private const val ALPHABET =
        "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    private val random = SecureRandom()

    fun generate(): String = buildString {

        repeat(6) {
            append(
                ALPHABET[
                    random.nextInt(ALPHABET.length)
                ]
            )
        }
    }

    fun valid(code: String): Boolean {
        return code.matches(
            Regex("[A-Z0-9]{6}")
        )
    }
}

class FirestoreGroupInviteRepository(
    private val db: FirebaseFirestore,
    private val auth: AuthRepository
) : GroupInviteRepository {

    private companion object {
        const val TAG = "GroupInviteRepo"
    }

    private val codes
        get() = db.collection("groupInvites")

    private val groups
        get() = db.collection("sharedGroups")

    private suspend fun deleteExpired(expired: List<GroupInvite>) {
        for (chunk in expired.chunked(500)) {
            try {
                val batch = db.batch()
                chunk.forEach { batch.delete(codes.document(it.code)) }
                batch.commit().await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Chưa dọn được mã mời hết hạn", e)
            }
        }
    }

    // Lấy phiên đăng nhập hiện tại
    private fun session(): Session =
        requireNotNull(
            auth.session.value?.takeIf {
                it.uid.isNotBlank()
            }
        ) {
            "Vui lòng đăng nhập lại"
        }

    // Chuyển dữ liệu Firestore thành GroupInvite
    private fun read(
        doc: DocumentSnapshot
    ) = GroupInvite(
        code = doc.id,

        groupId = requireNotNull(
            doc.getString("groupId")
        ),

        ownerUid = requireNotNull(
            doc.getString("ownerUid")
        ),

        createdAt = requireNotNull(
            doc.getTimestamp("createdAt")
        ),

        requesterUid = doc.getString("requesterUid"),

        requesterName = doc.getString("requesterName")
    )

    // Theo dõi danh sách mã mời
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeInbox(): Flow<InviteInbox> =
        auth.session
            .map { it?.uid }
            .distinctUntilChanged()
            .flatMapLatest { uid ->

                if (uid.isNullOrBlank()) {
                    return@flatMapLatest flowOf(
                        InviteInbox()
                    )
                }

                codes
                    .whereEqualTo("ownerUid", uid)
                    .snapshots(MetadataChanges.INCLUDE)

                    .map { snapshot ->

                        if (
                            snapshot.metadata.isFromCache ||
                            snapshot.metadata.hasPendingWrites()
                        ) {
                            InviteInbox()

                        } else {

                            val now = System.currentTimeMillis()
                            val (active, expired) = snapshot.documents
                                .map(::read)
                                .partition { now - it.createdAt.toDate().time < INVITE_TTL_MS }

                            if (expired.isNotEmpty()) {
                                deleteExpired(expired)
                            }

                            val items = active.sortedByDescending {
                                it.createdAt
                            }

                            InviteInbox(uid, items)
                        }
                    }

                    .onStart {
                        emit(InviteInbox())
                    }

                    .catch {
                        emit(
                            InviteInbox(
                                error = "Chưa tải được mã mời. Kiểm tra kết nối và Rules."
                            )
                        )
                    }
            }

    // Tạo mã mời
    override suspend fun issue(
        groupId: String
    ): String {

        val uid = session().uid
        val groupRef = groups.document(groupId)
        var issuedCode = ""

        val fields = mapOf(
            "groupId" to groupId,
            "ownerUid" to uid,
            "createdAt" to FieldValue.serverTimestamp()
        )

        db.runTransaction { tx ->

            val groupSnap = tx.get(groupRef)
            require(groupSnap.exists()) {
                "Không tìm thấy nhóm"
            }
            require(groupSnap.getString("ownerUid") == uid) {
                "Chỉ chủ nhóm được tạo mã mời"
            }

            val currentCode = groupSnap.getString("activeInviteCode")
            if (!currentCode.isNullOrBlank()) {
                val currentRef = codes.document(currentCode)
                val currentSnap = tx.get(currentRef)
                if (currentSnap.exists()) {
                    val createdAt = currentSnap.getTimestamp("createdAt")?.toDate()?.time
                    val active = createdAt != null &&
                        System.currentTimeMillis() - createdAt < INVITE_TTL_MS
                    require(!active) {
                        "Nhóm đã có mã mời đang hiệu lực"
                    }
                    tx.delete(currentRef)
                }
            }

            var code = InviteCode.generate()
            while (code == currentCode) {
                code = InviteCode.generate()
            }
            issuedCode = code

            tx.set(
                codes.document(code),
                fields
            )
            tx.update(
                groupRef,
                "activeInviteCode",
                code
            )

            Unit

        }.await()

        return issuedCode
    }

    // Gửi yêu cầu tham gia nhóm
    override suspend fun request(
        code: String
    ) {

        require(InviteCode.valid(code)) {
            "Mã không hợp lệ"
        }

        val user = session()

        val fields = mapOf<String, Any>(
            "requesterUid" to user.uid,
            "requesterName" to user.name
                .trim()
                .ifBlank { "Thành viên" }
                .take(100)
        )

        db.runTransaction { tx ->

            tx.update(
                codes.document(code),
                fields
            )

            Unit

        }.await()
    }

    // Duyệt hoặc từ chối yêu cầu
    override suspend fun decide(
        invite: GroupInvite,
        approve: Boolean
    ) {

        require(session().uid == invite.ownerUid) {
            "Chỉ chủ nhóm được xử lý mã"
        }

        val ref = codes.document(invite.code)

        val group = groups.document(invite.groupId)

        db.runTransaction { tx ->

            val current = tx.get(ref)

            require(
                current.exists() &&
                        read(current) == invite
            ) {
                "Mã đã thay đổi. Hãy kiểm tra lại."
            }

            val groupSnap = tx.get(group)
            val clearsActive =
                groupSnap.getString("activeInviteCode") == invite.code

            if (approve) {

                val uid = requireNotNull(
                    invite.requesterUid
                ) {
                    "Chưa có yêu cầu"
                }

                val updates = mutableMapOf<String, Any>(
                    "memberUids" to FieldValue.arrayUnion(uid),
                    "lastInviteCode" to invite.code
                )
                if (clearsActive) {
                    updates["activeInviteCode"] = FieldValue.delete()
                }

                tx.update(group, updates)
            } else if (clearsActive) {
                tx.update(group, "activeInviteCode", FieldValue.delete())
            }

            tx.delete(ref)

            Unit

        }.await()
    }
}