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

/** Một kỳ chi được ghi khi ví không đủ tiền; [wallet] là ví ngay sau khi ghi kỳ đó. */
data class Overdraft(val txn: Txn, val wallet: Wallet)

/** Các kỳ chi đã ghi khi ví thiếu tiền, để báo cho người dùng ngay thay vì đợi họ mở danh sách. */
data class ScheduleNotice(val overdrafts: List<Overdraft>) {
    /** Gộp với thông báo chưa đóng. */
    operator fun plus(later: ScheduleNotice) = ScheduleNotice(overdrafts + later.overdrafts)
}

/** Kết quả ghi bù: dữ liệu mới và các kỳ đã ghi khi thiếu tiền (null nếu không có). */
data class SchedulePosting(val data: FinanceData, val notice: ScheduleNotice?)

/** Mỗi kỳ tạo một giao dịch thường. Ngày kế tiếp và số dư được lưu cùng một lần ghi Room. */
internal fun FinanceData.postDueTransactions(today: Int): FinanceData = postDueWithNotice(today).data

/**
 * Như [postDueTransactions], đồng thời ghi lại từng kỳ chi bị thiếu tiền ngay lúc ghi kỳ đó: kỳ ghi khi
 * ví còn đủ thì không bị liệt kê, và kỳ làm ví âm vẫn được báo dù kỳ thu sau đó bù lại.
 */
internal fun FinanceData.postDueWithNotice(today: Int): SchedulePosting {
    if (txns.none { (it.nextRepeatDay ?: Int.MAX_VALUE) <= today }) return SchedulePosting(this, null)
    val queue = PriorityQueue(compareBy<Txn> { it.nextRepeatDay }
        .thenBy { it.type != TxType.INCOME }.thenBy { it.id })
    txns.filterTo(queue) { (it.nextRepeatDay ?: Int.MAX_VALUE) <= today }

    val advanced = mutableMapOf<Long, Int>()
    val overdrafts = mutableListOf<Overdraft>()
    var result = this
    while (queue.isNotEmpty()) {
        val t = queue.remove()
        val due = checkNotNull(t.nextRepeatDay)
        // Giữ nguyên kỳ chuyển ví còn thiếu tiền. Khi số dư thay đổi, thử lại từ đúng kỳ này.
        if (!result.canPost(t)) continue
        val short = t.type == TxType.EXPENSE &&
            result.wallets.first { it.id == t.walletId }.balance < t.amount
        result = result.addTxn(t.title, t.amount, t.type, t.categoryId, t.walletId, t.toWalletId, due)
        if (short) overdrafts += Overdraft(result.txns.first(), result.wallets.first { it.id == t.walletId })
        val next = firstRepeat(t.day, due)
        advanced[t.id] = next
        if (next <= today) queue.add(t.copy(nextRepeatDay = next))
    }
    if (advanced.isEmpty()) return SchedulePosting(this, null)
    val posted = result.copy(txns = result.txns.map { t ->
        advanced[t.id]?.let { t.copy(nextRepeatDay = it) } ?: t
    })
    return SchedulePosting(posted, overdrafts.takeIf { it.isNotEmpty() }?.let(::ScheduleNotice))
}

internal fun FinanceData.stopRepeating(id: Long): FinanceData =
    copy(txns = txns.map { if (it.id == id) it.copy(nextRepeatDay = null) else it })
