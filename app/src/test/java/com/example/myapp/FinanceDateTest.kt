package com.example.myapp

import com.example.myapp.data.SampleData
import com.example.myapp.data.TxType
import com.example.myapp.domain.FinanceDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FinanceDateTest {

    @Test
    fun extractYearMonthDay() {
        val date = 20261215

        assertEquals(2026, FinanceDate.year(date))
        assertEquals(12, FinanceDate.month(date))
        assertEquals(15, FinanceDate.day(date))
    }

    @Test
    fun formatDateCorrectly() {
        assertEquals(
            "07/12/2026",
            FinanceDate.format(20261207)
        )
    }

    @Test
    fun checkSameMonth() {
        assertTrue(
            FinanceDate.sameMonth(20261201, 20261231)
        )

        assertFalse(
            FinanceDate.sameMonth(20261231, 20270101)
        )
    }

    @Test
    fun checkDifferentYears() {
        assertFalse(
            FinanceDate.sameMonth(20251201, 20261201)
        )
    }

    @Test
    fun rejectInvalidDate() {
        assertFalse(FinanceDate.isValid(20260230))
        assertFalse(FinanceDate.isValid(20261301))
        assertFalse(FinanceDate.isValid(20260015))
    }

    @Test
    fun checkLeapYear() {
        assertTrue(FinanceDate.isValid(20240229))
        assertFalse(FinanceDate.isValid(20260229))
    }

    @Test
    fun convertOldDate() {
        assertEquals(
            20261207,
            FinanceDate.fromStoredDate(7)
        )

        assertEquals(
            20270115,
            FinanceDate.fromStoredDate(20270115)
        )
    }

    @Test
    fun transactionUsesSelectedDate() {
        val result = pastSampleData.addTxn(
            title = "Ăn sáng",
            amount = 30000,
            type = TxType.EXPENSE,
            categoryId = "food",
            walletId = "cash",
            day = 20250115
        )

        assertEquals(
            20250115,
            result.txns.first().day
        )
    }

    @Test
    fun sortTransactionsAcrossYears() {
        val result = pastSampleData.addTxn(
            title = "Lương tháng 1",
            amount = 5000000,
            type = TxType.INCOME,
            categoryId = "salary",
            walletId = "cash",
            day = 20250101
        )

        assertEquals(
            20250101,
            result.recentFirst.first().day
        )
    }

    @Test
    fun filterTransactionsByMonth() {

        val data = pastSampleData.addTxn(
            title = "Lương tháng 1",
            amount = 5000000,
            type = TxType.INCOME,
            categoryId = "salary",
            walletId = "cash",
            day = 20250115
        )

        val january = data.forMonth(20250101)

        assertEquals(1, january.txns.size)

        assertEquals(5000000L, january.monthIncome)

        assertEquals(0L, january.monthExpense)
    }

    @Test
    fun filterSameMonthDifferentYears() {

        val data = pastSampleData.addTxn(
            title = "Ăn sáng",
            amount = 50000,
            type = TxType.EXPENSE,
            categoryId = "food",
            walletId = "cash",
            day = 20251201
        )

        val december2024 = data.forMonth(20241201)

        val december2025 = data.forMonth(20251201)

        assertEquals(
            pastSampleData.monthExpense,
            december2024.monthExpense
        )

        assertEquals(
            50000L,
            december2025.monthExpense
        )
    }

    @Test
    fun filterMonthKeepsWalletBalance() {

        val filtered = SampleData.forMonth(20270101)

        assertEquals(
            SampleData.totalBalance,
            filtered.totalBalance
        )

        assertTrue(filtered.txns.isEmpty())
    }
}