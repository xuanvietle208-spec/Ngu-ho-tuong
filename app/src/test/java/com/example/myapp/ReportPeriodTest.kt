package com.example.myapp

import com.example.myapp.data.SampleData
import com.example.myapp.data.TxType
import com.example.myapp.domain.DateRange
import com.example.myapp.domain.ReportDateUtils
import com.example.myapp.domain.ReportPeriod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportPeriodTest {

    @Test
    fun currentWeekRange() {

        val range = ReportDateUtils.getRange(
            ReportPeriod.WEEK,
            20261215
        )

        assertEquals(20261214, range.startDate)
        assertEquals(20261220, range.endDate)
    }

    @Test
    fun previousWeekRange() {

        val range = ReportDateUtils.getRange(
            ReportPeriod.WEEK,
            20261215,
            -1
        )

        assertEquals(20261207, range.startDate)
        assertEquals(20261213, range.endDate)
    }

    @Test
    fun weekAcrossYears() {

        val range = ReportDateUtils.getRange(
            ReportPeriod.WEEK,
            20270101
        )

        assertEquals(20261228, range.startDate)
        assertEquals(20270103, range.endDate)
    }

    @Test
    fun currentMonthRange() {

        val range = ReportDateUtils.getRange(
            ReportPeriod.MONTH,
            20261215
        )

        assertEquals(20261201, range.startDate)
        assertEquals(20261231, range.endDate)
    }

    @Test
    fun previousMonthAcrossYears() {

        val range = ReportDateUtils.getRange(
            ReportPeriod.MONTH,
            20270115,
            -1
        )

        assertEquals(20261201, range.startDate)
        assertEquals(20261231, range.endDate)
    }

    @Test
    fun leapYearFebruary() {

        val range = ReportDateUtils.getRange(
            ReportPeriod.MONTH,
            20240215
        )

        assertEquals(20240201, range.startDate)
        assertEquals(20240229, range.endDate)
    }

    @Test
    fun normalFebruary() {

        val range = ReportDateUtils.getRange(
            ReportPeriod.MONTH,
            20260215
        )

        assertEquals(20260201, range.startDate)
        assertEquals(20260228, range.endDate)
    }

    @Test
    fun currentYearRange() {

        val range = ReportDateUtils.getRange(
            ReportPeriod.YEAR,
            20261215
        )

        assertEquals(20260101, range.startDate)
        assertEquals(20261231, range.endDate)
    }

    @Test
    fun previousYearRange() {

        val range = ReportDateUtils.getRange(
            ReportPeriod.YEAR,
            20261215,
            -1
        )

        assertEquals(20250101, range.startDate)
        assertEquals(20251231, range.endDate)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectInvalidRange() {

        DateRange(
            startDate = 20261231,
            endDate = 20261201
        )
    }

    @Test
    fun filterTransactionsByYear() {

        val data = pastSampleData.addTxn(
            title = "Lương tháng 1",
            amount = 5000000,
            type = TxType.INCOME,
            categoryId = "salary",
            walletId = "cash",
            day = 20250115
        )

        val result = data.forPeriod(
            ReportPeriod.YEAR,
            20250101
        )

        assertEquals(1, result.txns.size)
        assertEquals(5000000L, result.totalIncome)
        assertEquals(0L, result.totalExpense)
        assertEquals(5000000L, result.netIncome)
    }

    @Test
    fun emptyPeriodReturnsZero() {

        val result = SampleData.forPeriod(
            ReportPeriod.MONTH,
            20280101
        )

        assertTrue(result.txns.isEmpty())

        assertEquals(0L, result.totalIncome)
        assertEquals(0L, result.totalExpense)
        assertEquals(0L, result.netIncome)
    }

    @Test
    fun transferDoesNotAffectReport() {

        val data = pastSampleData.addTxn(
            title = "Chuyển ví",
            amount = 100000,
            type = TxType.TRANSFER,
            categoryId = "transfer",
            walletId = "cash",
            toWalletId = "vcb",
            day = 20250115
        )

        val result = data.forPeriod(
            ReportPeriod.MONTH,
            20250101
        )

        assertEquals(0L, result.totalIncome)
        assertEquals(0L, result.totalExpense)
        assertEquals(0L, result.netIncome)
    }
}