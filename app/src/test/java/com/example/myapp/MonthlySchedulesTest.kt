package com.example.myapp

import com.example.myapp.data.*
import com.example.myapp.domain.*
import org.junit.Assert.*
import org.junit.Test

class MonthlySchedulesTest {
    private val rent = Txn(1, "Tiền nhà", "bills", "a", amount = 50, type = TxType.EXPENSE,
        day = 20240131, nextRepeatDay = 20240229)

    private fun ledger(balance: Long, vararg items: Txn) = FinanceData(
        wallets = listOf(Wallet("a", "A", balance, "cash"), Wallet("b", "B", 0, "cash")),
        txns = items.toList(),
    )

    @Test fun endOfMonthKeepsOriginalDay() {
        assertEquals(20240229, firstRepeat(20240131, 20240131))
        assertEquals(20240331, firstRepeat(20240131, 20240229))
        assertEquals(20250228, firstRepeat(20250131, 20250131))
        assertEquals(20250131, firstRepeat(20241231, 20241231))
        assertEquals(20250131, firstRepeat(20240131, 20250115))
    }

    @Test fun multipleMissedPeriodsPostExactlyOnce() {
        val d = ledger(200, rent)
        assertSame(d, d.postDueTransactions(20240228))
        val after = d.postDueTransactions(20240430)
        assertEquals(listOf(20240430, 20240331, 20240229, 20240131), after.txns.map { it.day })
        assertEquals(50L, after.totalBalance)
        assertEquals(20240531, after.txns.single { it.nextRepeatDay != null }.nextRepeatDay)
        assertEquals(4, after.txns.distinctBy { it.id }.size)
        assertEquals(after, after.toDb().toModel().postDueTransactions(20240430))
        // Bản sao lưu không mang bộ đếm id (khi khôi phục lấy giá trị lớn hơn của máy).
        assertEquals(after.copy(lastId = 0), BackupCodec.decode(BackupCodec.encode(after)).postDueTransactions(20240430))
    }

    @Test fun transferWaitsAndRetriesWithoutPartialDebit() {
        val transfer = rent.copy(type = TxType.TRANSFER, categoryId = "transfer", toWalletId = "b")
        val d = ledger(40, transfer)
        assertSame(d, d.postDueTransactions(20240229))
        val after = d.addTxn("Lương", 10, TxType.INCOME, "salary", "a", day = 20240301)
            .postDueTransactions(20240301)
        assertEquals(listOf(0L, 50L), after.wallets.map { it.balance })
        assertEquals(20240229, after.txns.first().day)
        assertSame(after, after.postDueTransactions(20240301))
    }

    @Test fun expensePostsEvenWhenWalletIsShortLikeManualEntry() {
        val d = ledger(30, rent)
        val after = d.postDueTransactions(20240229)
        assertEquals(2, after.txns.size)
        assertEquals(-20L, after.wallets.first { it.id == "a" }.balance)
        assertEquals(20240331, after.txns.single { it.nextRepeatDay != null }.nextRepeatDay)
        val notice = d.postDueWithNotice(20240229).notice!!
        assertEquals(listOf(20240229 to -20L), notice.overdrafts.map { it.txn.day to it.wallet.balance })
        assertEquals(after, d.postDueWithNotice(20240229).data)
    }

    @Test fun onlyPeriodsPostedWhileShortAreReported() {
        // Ví 120, ba kỳ chi 50: tháng 2 còn 70, tháng 3 còn 20 (đủ tiền), chỉ tháng 4 thiếu.
        val notice = ledger(120, rent).postDueWithNotice(20240430).notice!!
        assertEquals(listOf(20240430 to -30L), notice.overdrafts.map { it.txn.day to it.wallet.balance })
    }

    @Test fun severalShortPeriodsAreAllReported() {
        val posting = ledger(0, rent).postDueWithNotice(20240430)
        assertEquals(-150L, posting.data.totalBalance)
        assertEquals(listOf(-50L, -100L, -150L), posting.notice!!.overdrafts.map { it.wallet.balance })
    }

    @Test fun shortExpenseIsReportedEvenIfALaterIncomeCoversIt() {
        // Kỳ chi 50 ngày 10 làm ví âm, kỳ thu 80 ngày 20 bù lại: vẫn phải báo kỳ chi.
        val expense = rent.copy(day = 20240110, nextRepeatDay = 20240210)
        val salary = rent.copy(id = 2, type = TxType.INCOME, amount = 80, categoryId = "salary",
            day = 20240120, nextRepeatDay = 20240220)
        val posting = ledger(0, expense, salary).postDueWithNotice(20240225)
        assertEquals(30L, posting.data.wallets.first { it.id == "a" }.balance)
        assertEquals(listOf(20240210 to -50L), posting.notice!!.overdrafts.map { it.txn.day to it.wallet.balance })
    }

    @Test fun noNoticeWhenWalletHasEnoughOrPeriodIsIncome() {
        assertNull(ledger(200, rent).postDueWithNotice(20240229).notice)
        // Ví đã âm từ trước mà kỳ lặp là khoản thu thì không báo.
        val salary = rent.copy(type = TxType.INCOME, categoryId = "salary")
        assertNull(ledger(-100, salary).postDueWithNotice(20240229).notice)
    }

    @Test fun noticesMergeInOrder() {
        val a = Wallet("a", "A", -20, "cash")
        val first = ScheduleNotice(listOf(Overdraft(rent, a)))
        val later = ScheduleNotice(listOf(Overdraft(rent.copy(id = 2), a.copy(balance = -70))))
        assertEquals(listOf(1L, 2L), (first + later).overdrafts.map { it.txn.id })
    }

    @Test fun expenseNeverUnderflowsTheBalance() {
        val d = ledger(Long.MIN_VALUE + 10, rent)
        assertSame(d, d.postDueTransactions(20240229))
    }

    @Test fun incomeBeforeExpenseOnSameDay() {
        val salary = rent.copy(id = 2, type = TxType.INCOME, amount = 75, categoryId = "salary")
        val d = ledger(0, rent, salary).postDueTransactions(20240229)
        assertEquals(25L, d.totalBalance)
        assertEquals(4, d.txns.size)
    }

    @Test fun cancelKeepsHistoryAndDeleteStopsSchedule() {
        val d = ledger(100, rent)
        val stopped = d.stopRepeating(rent.id).postDueTransactions(20240331)
        assertEquals(listOf(rent.copy(nextRepeatDay = null)), stopped.txns)
        assertEquals(d.wallets, stopped.wallets)
        assertTrue(d.deleteTxn(rent).postDueTransactions(20240331).txns.isEmpty())
    }

    @Test fun editingDateReschedulesAndHistoricalEntryDoesNotBackfill() {
        val d = ledger(100, rent).updateTxnDay(1, 20240115)
        assertEquals(firstRepeat(20240115, FinanceDate.today()), d.txns.single().nextRepeatDay)
        assertSame(d, d.postDueTransactions(FinanceDate.today()))
    }

    @Test fun oldBackupWithoutScheduleStaysOneOff() {
        val d = ledger(100, rent.copy(nextRepeatDay = null))
        val payload = BackupCodec.encode(d)
        assertFalse("nextRepeatDay" in payload.txns.single().fields)
        assertEquals(d, BackupCodec.decode(payload).postDueTransactions(20240430))
    }

    @Test(expected = IllegalArgumentException::class)
    fun malformedBackupScheduleRejected() {
        BackupCodec.encode(ledger(100, rent.copy(nextRepeatDay = 20240231)))
    }
}
