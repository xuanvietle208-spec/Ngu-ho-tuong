package com.example.myapp.domain

import com.example.myapp.data.Txn
import com.example.myapp.data.TxType
import com.example.myapp.data.Wallet
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.PriorityQueue

// Luôn dùng ngày của giao dịch gốc. Ngày 31 sang tháng 2 là 28/29, sang tháng 3 lại là 31.
internal fun firstRepeat(original: Int, after: Int): Int {
    val year = FinanceDate.year(after)
    val month = FinanceDate.month(after)
    val calendar = GregorianCalendar(year, month - 1, 1, 12, 0)
    fun occurrence(): Int {
        val day = minOf(FinanceDate.day(original), calendar.getActualMaximum(Calendar.DAY_OF_MONTH))
        return calendar.get(Calendar.YEAR) * 10000 + (calendar.get(Calendar.MONTH) + 1) * 100 + day
    }
    val candidate = occurrence()
    if (candidate > after) return candidate
    calendar.add(Calendar.MONTH, 1)
    return occurrence()
}

/**
 * Cùng quy tắc với thêm tay: khoản chi vẫn được ghi khi ví thiếu tiền (ví âm, người dùng được báo
 * bằng [scheduleNotice]); chuyển ví thì không được vượt số dư ví nguồn nên kỳ đó chờ đến khi đủ tiền.
 */
private fun FinanceData.canPost(t: Txn): Boolean {
    val source = wallets.find { it.id == t.walletId } ?: return false
    if (t.amount <= 0) return false
    return when (t.type) {
        TxType.EXPENSE -> source.balance >= Long.MIN_VALUE + t.amount
        TxType.INCOME -> source.balance <= Long.MAX_VALUE - t.amount
        TxType.TRANSFER -> {
            val receiving = wallets.find { it.id == t.toWalletId && it.id != t.walletId } ?: return false
            source.balance >= t.amount && receiving.balance <= Long.MAX_VALUE - t.amount
        }
    }
}

/** Các kỳ chi đã ghi bù làm ví âm thêm, để báo cho người dùng ngay thay vì đợi họ mở danh sách. */
data class ScheduleNotice(val posted: List<Txn>, val overdrawn: List<Wallet>) {
    /** Gộp với thông báo chưa đóng: giữ các kỳ cũ, số dư lấy theo lần ghi mới nhất. */
    operator fun plus(later: ScheduleNotice) = ScheduleNotice(
        posted = posted + later.posted,
        overdrawn = overdrawn.filter { w -> later.overdrawn.none { it.id == w.id } } + later.overdrawn,
    )
}

/** null nếu lần ghi bù từ [before] sang [after] không làm ví nào âm thêm. */
fun scheduleNotice(before: FinanceData, after: FinanceData): ScheduleNotice? {
    val overdrawn = after.wallets.filter { w ->
        w.balance < 0 && w.balance < (before.wallets.firstOrNull { it.id == w.id }?.balance ?: 0L)
    }
    if (overdrawn.isEmpty()) return null
    val old = before.txns.mapTo(HashSet()) { it.id }
    val posted = after.txns.filter { t ->
        t.id !in old && t.type == TxType.EXPENSE && overdrawn.any { it.id == t.walletId }
    }
    return ScheduleNotice(posted.sortedBy { it.day }, overdrawn)
}

/** Mỗi kỳ tạo một giao dịch thường. Ngày kế tiếp và số dư được lưu cùng một lần ghi Room. */
internal fun FinanceData.postDueTransactions(today: Int): FinanceData {
    if (txns.none { (it.nextRepeatDay ?: Int.MAX_VALUE) <= today }) return this
    val queue = PriorityQueue(compareBy<Txn> { it.nextRepeatDay }
        .thenBy { it.type != TxType.INCOME }.thenBy { it.id })
    txns.filterTo(queue) { (it.nextRepeatDay ?: Int.MAX_VALUE) <= today }

    val advanced = mutableMapOf<Long, Int>()
    var result = this
    while (queue.isNotEmpty()) {
        val t = queue.remove()
        val due = checkNotNull(t.nextRepeatDay)
        // Giữ nguyên kỳ chuyển ví còn thiếu tiền. Khi số dư thay đổi, thử lại từ đúng kỳ này.
        if (!result.canPost(t)) continue
        result = result.addTxn(t.title, t.amount, t.type, t.categoryId, t.walletId, t.toWalletId, due)
        val next = firstRepeat(t.day, due)
        advanced[t.id] = next
        if (next <= today) queue.add(t.copy(nextRepeatDay = next))
    }
    if (advanced.isEmpty()) return this
    return result.copy(txns = result.txns.map { t ->
        advanced[t.id]?.let { t.copy(nextRepeatDay = it) } ?: t
    })
}

internal fun FinanceData.stopRepeating(id: Long): FinanceData =
    copy(txns = txns.map { if (it.id == id) it.copy(nextRepeatDay = null) else it })
