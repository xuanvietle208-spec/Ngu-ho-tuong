package com.example.myapp.data

import android.content.Context
import androidx.core.content.edit

/**
 * Một tài liệu của sổ nhóm (khoản chi hoặc thanh toán) kèm thời điểm theo giờ máy chủ, tính bằng micro giây.
 * [changedAt] là lần ghi gần nhất: tạo (createdAt), hủy khoản chi (voidedAt) hoặc đổi trạng thái thanh toán (resolvedAt).
 */
internal data class LedgerDoc<T>(val id: String, val value: T, val createdAt: Long, val changedAt: Long)

/**
 * Đồng bộ tăng dần sổ nhóm online.
 *
 * Công nợ phải tính trên toàn bộ khoản chi và thanh toán, nên không thể chỉ tải một trang. Thay vào đó máy giữ
 * bản đã đồng bộ trong bộ nhớ đệm của Firestore và một mốc [watermark] cho mỗi tập. Lần mở sau chỉ đọc từ máy chủ
 * các tài liệu được tạo hoặc đổi từ mốc đó. Tài liệu trong sổ không bị xóa (trừ khi xóa cả nhóm) và chỉ đổi qua
 * voidedAt/resolvedAt, nên bản trong bộ nhớ đệm + phần thay đổi là đủ, miễn là bộ nhớ đệm không mất tài liệu nào:
 * điều này được kiểm bằng count() trên máy chủ ([isComplete]).
 */
internal object LedgerSync {
    /** Gộp theo id, giữ bản ghi mới nhất. Mới tạo trước, giống thứ tự createdAt giảm dần trước đây. */
    fun <T> merge(vararg parts: List<LedgerDoc<T>>): List<LedgerDoc<T>> {
        val byId = LinkedHashMap<String, LedgerDoc<T>>()
        for (part in parts) for (doc in part) {
            val old = byId[doc.id]
            if (old == null || doc.changedAt >= old.changedAt) byId[doc.id] = doc
        }
        return byId.values.sortedWith(compareByDescending<LedgerDoc<T>> { it.createdAt }.thenBy { it.id })
    }

    /** Mốc cho lần đồng bộ sau: thời điểm ghi muộn nhất đã thấy. null khi tập còn trống. */
    fun watermark(docs: List<LedgerDoc<*>>): Long? = docs.maxOfOrNull { it.changedAt }

    /**
     * Bộ đã gộp chỉ đáng tin khi sổ không đổi trong lúc kiểm tra ([revBefore] == [revAfter]: mọi lần ghi khoản chi
     * hoặc thanh toán đều phải tăng ledgerRev, firestore.rules buộc điều này) và số tài liệu khớp máy chủ.
     */
    fun isComplete(revBefore: Long, revAfter: Long, serverCount: Long, merged: Int): Boolean =
        revBefore == revAfter && serverCount == merged.toLong()

    fun micros(seconds: Long, nanos: Int): Long = seconds * 1_000_000 + nanos / 1_000
}

/** Mốc đồng bộ của từng tập trong từng nhóm, theo tài khoản. */
interface LedgerMarks {
    suspend fun get(key: String): Long?
    suspend fun put(key: String, value: Long)
    suspend fun remove(key: String)
}

class MemoryLedgerMarks : LedgerMarks {
    private val marks = java.util.concurrent.ConcurrentHashMap<String, Long>()
    override suspend fun get(key: String) = marks[key]
    override suspend fun put(key: String, value: Long) { marks[key] = value }
    override suspend fun remove(key: String) { marks.remove(key) }
}

/** Lưu mốc trên máy. Mất mốc chỉ làm lần mở sau đọc lại toàn bộ, không làm sai công nợ. */
class PrefsLedgerMarks(context: Context) : LedgerMarks {
    private val prefs = context.applicationContext.getSharedPreferences("ledger_sync", Context.MODE_PRIVATE)
    override suspend fun get(key: String): Long? = if (prefs.contains(key)) prefs.getLong(key, 0L) else null
    override suspend fun put(key: String, value: Long) { prefs.edit { putLong(key, value) } }
    override suspend fun remove(key: String) { prefs.edit { remove(key) } }
}
