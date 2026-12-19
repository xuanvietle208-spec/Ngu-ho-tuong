package com.example.myapp

import com.example.myapp.data.SampleData
import com.example.myapp.data.TxType
import com.example.myapp.domain.FinanceExport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FinanceExportTest {
    private val data = SampleData

    @Test fun buildReportIncludesIncomeAndExpenseOnly() {
        val report = FinanceExport.buildReport(data)
        assertTrue(report.rows.none { it.type == TxType.TRANSFER })
        assertEquals(data.monthIncome, report.totalIncome)
        assertEquals(data.monthExpense, report.totalExpense)
        assertEquals(data.monthIncome - data.monthExpense, report.netAmount)
    }

    @Test fun buildReportFiltersByTypeAndDateRange() {
        val report = FinanceExport.buildReport(
            data = data,
            filterType = TxType.EXPENSE,
            fromDate = 20261203,
            toDate = 20261205,
        )
        assertTrue(report.rows.all { it.type == TxType.EXPENSE })
        assertEquals(0L, report.totalIncome)
        assertTrue(report.totalExpense > 0L)
    }

    @Test(expected = IllegalArgumentException::class)
    fun buildReportRejectsTransferFilter() {
        FinanceExport.buildReport(data, filterType = TxType.TRANSFER)
    }

    @Test fun toCsvIncludesBomHeaderAndEscapesSpecialCharacters() {
        val withComma = data.addTxn("Cơm, \"trưa\"", 45_000L, TxType.EXPENSE, "food", "cash", day = 20261207)
        val report = FinanceExport.buildReport(withComma)
        val csv = FinanceExport.toCsv(report)

        assertTrue(csv.startsWith("\uFEFF"))
        assertTrue(csv.contains("STT,Ngày,Nội dung,Loại,Danh mục,Ví,Số tiền (VNĐ)"))
        assertTrue(csv.contains("\"Cơm, \"\"trưa\"\"\""))
        assertTrue(csv.contains("Tổng thu,"))
        assertTrue(csv.contains("Tổng chi,"))
        assertTrue(csv.contains("Chênh lệch,"))
    }

    @Test fun negativeNetAmountPreservesMinusSign() {
        val expenseOnly = FinanceExport.buildReport(
            data = data,
            filterType = TxType.EXPENSE,
        )
        assertTrue(expenseOnly.netAmount < 0L)
        assertTrue(FinanceExport.formatNetAmount(expenseOnly.netAmount).startsWith("-"))
        val csv = FinanceExport.toCsv(expenseOnly)
        assertTrue(csv.contains("Chênh lệch,-"))
    }

    @Test fun toCsvSanitizesFormulaCharactersInTextFields() {
        val dangerous = data
            .addTxn("=SUM(A1:A5)", 10_000L, TxType.EXPENSE, "food", "cash", day = 20261207)
            .addTxn("+cmd", 20_000L, TxType.EXPENSE, "food", "cash", day = 20261207)
            .addTxn("-hack", 30_000L, TxType.EXPENSE, "food", "cash", day = 20261207)
            .addTxn("@import", 40_000L, TxType.EXPENSE, "food", "cash", day = 20261207)
        val report = FinanceExport.buildReport(dangerous, title = "=Báo cáo")
        val csv = FinanceExport.toCsv(report)

        assertTrue(csv.contains("'=Báo cáo"))
        assertTrue(csv.contains("'=SUM(A1:A5)"))
        assertTrue(csv.contains("'+cmd"))
        assertTrue(csv.contains("'-hack"))
        assertTrue(csv.contains("'@import"))
    }
}
