package com.example.myapp.domain

import com.example.myapp.data.Txn
import com.example.myapp.data.TxType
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

private fun FinanceData.canPost(t: Txn): Boolean {
    val source = wallets.find { it.id == t.walletId } ?: return false
    if (t.amount <= 0 || (t.type != TxType.INCOME && source.balance < t.amount)) return false
    val receiving = when (t.type) {
        TxType.EXPENSE -> return true
        TxType.INCOME -> source
        TxType.TRANSFER -> wallets.find { it.id == t.toWalletId && it.id != t.walletId } ?: return false
    }
    return receiving.balance <= Long.MAX_VALUE - t.amount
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
        // Giữ nguyên kỳ còn thiếu tiền. Khi số dư thay đổi, thử lại từ đúng kỳ này.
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
