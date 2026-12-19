package com.example.myapp

import com.example.myapp.data.SampleData
import com.example.myapp.data.TxType
import com.example.myapp.domain.ExpenseAnalytics
import com.example.myapp.domain.ExpenseComparison
import com.example.myapp.domain.FinanceData
import com.example.myapp.domain.ReportPeriod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpenseAnalyticsTest {

    @Test
    fun returnsSixMonths() {

        val result = ExpenseAnalytics.lastSixMonths(
            SampleData,
            20261231
        )

        assertEquals(6, result.size)
    }

    @Test
    fun calculatesCorrectMonthlyExpense() {

        val result = ExpenseAnalytics.lastSixMonths(
            SampleData,
            20261231
        )

        assertEquals(
            6830000L,
            result.last().amount
        )
    }

    @Test
    fun emptyMonthsReturnZero() {

        val result = ExpenseAnalytics.lastSixMonths(
            FinanceData(),
            20261231
        )

        assertTrue(
            result.all { it.amount == 0L }
        )
    }

    @Test
    fun handlesMonthsAcrossYears() {

        val result = ExpenseAnalytics.lastSixMonths(
            SampleData,
            20270215
        )

        assertEquals(2026, result.first().year)
        assertEquals(9, result.first().month)

        assertEquals(2027, result.last().year)
        assertEquals(2, result.last().month)
    }

    @Test
    fun calculatesIncreaseCorrectly() {

        val result = ExpenseComparison(
            current = 1500000,
            previous = 1000000
        )

        assertEquals(
            50.0,
            result.percentage!!,
            0.001
        )

        assertTrue(result.isIncreased)
    }

    @Test
    fun calculatesDecreaseCorrectly() {

        val result = ExpenseComparison(
            current = 3000000,
            previous = 5000000
        )

        assertEquals(
            -40.0,
            result.percentage!!,
            0.001
        )

        assertTrue(result.isDecreased)
    }

    @Test
    fun previousZeroReturnsNullPercentage() {

        val result = ExpenseComparison(
            current = 500000,
            previous = 0
        )

        assertNull(result.percentage)
    }

    @Test
    fun equalExpensesRemainUnchanged() {

        val result = ExpenseComparison(
            current = 1000000,
            previous = 1000000
        )

        assertTrue(result.isUnchanged)

        assertEquals(0L, result.difference)
    }

    @Test
    fun comparesActualMonthlyData() {

        val data = pastSampleData.addTxn(
            title = "Ăn sáng",
            amount = 50000,
            type = TxType.EXPENSE,
            categoryId = "food",
            walletId = "cash",
            day = 20250105
        )

        val result = ExpenseAnalytics.compareExpenses(
            data = data,
            period = ReportPeriod.MONTH,
            date = 20250115
        )

        assertEquals(50000L, result.current)
        assertEquals(6830000L, result.previous)
    }

    @Test
    fun excludesTransfersFromChart() {

        val data = SampleData.addTxn(
            title = "Chuyển ví",
            amount = 500000,
            type = TxType.TRANSFER,
            categoryId = "transfer",
            walletId = "cash",
            toWalletId = "vcb",
            day = 20261215
        )

        val result = ExpenseAnalytics.lastSixMonths(
            data,
            20261231
        )

        assertEquals(
            6830000L,
            result.last().amount
        )
    }
}