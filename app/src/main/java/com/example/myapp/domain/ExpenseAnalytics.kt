package com.example.myapp.domain

import com.example.myapp.data.TxType

// Chi tiêu của một tháng
data class MonthlyExpense(
    val year: Int,
    val month: Int,
    val amount: Long
)

// Kết quả so sánh chi tiêu
data class ExpenseComparison(
    val current: Long,
    val previous: Long
) {

    val difference: Long
        get() = current - previous

    val percentage: Double?
        get() {
            if (previous == 0L) return null

            return difference.toDouble() /
                    previous.toDouble() * 100
        }

    val isIncreased: Boolean
        get() = difference > 0

    val isDecreased: Boolean
        get() = difference < 0

    val isUnchanged: Boolean
        get() = difference == 0L
}

object ExpenseAnalytics {

    // Thống kê chi tiêu 6 tháng
    fun lastSixMonths(
        data: FinanceData,
        endDate: Int = FinanceDate.today()
    ): List<MonthlyExpense> {

        require(FinanceDate.isValid(endDate)) {
            "Ngày kết thúc không hợp lệ"
        }

        val expensesByMonth = mutableMapOf<Int, Long>()
        for (t in data.txns) {
            if (t.type != TxType.EXPENSE || t.day > endDate) continue
            val key = t.day / 100
            expensesByMonth[key] = (expensesByMonth[key] ?: 0L) + t.amount
        }

        return (-5..0).map { offset ->

            val range = ReportDateUtils.getRange(
                period = ReportPeriod.MONTH,
                date = endDate,
                offset = offset
            )

            val year = FinanceDate.year(
                range.startDate
            )

            val month = FinanceDate.month(
                range.startDate
            )

            val key = year * 100 + month

            MonthlyExpense(
                year = year,
                month = month,
                amount = expensesByMonth[key] ?: 0L
            )
        }
    }

    // So sánh chi tiêu với kỳ trước
    fun compareExpenses(
        data: FinanceData,
        period: ReportPeriod,
        date: Int = FinanceDate.today(),
        offset: Int = 0
    ): ExpenseComparison {

        val currentData = data.forPeriod(
            period = period,
            date = date,
            offset = offset
        )

        val previousData = data.forPeriod(
            period = period,
            date = date,
            offset = offset - 1
        )

        return ExpenseComparison(
            current = currentData.totalExpense,
            previous = previousData.totalExpense
        )
    }
}
