package com.example.myapp.domain

import com.example.myapp.data.TxType
import com.example.myapp.data.vnd

// Một dòng dữ liệu trong bảng báo cáo thu chi cá nhân
data class ExportRow(
    val dateText: String,
    val title: String,
    val typeLabel: String,
    val categoryName: String,
    val walletName: String,
    val amount: Long,
    val type: TxType,
)

// Báo cáo tổng hợp để xuất PDF hoặc Excel (CSV)
data class ExportReport(
    val title: String,
    val generatedDateText: String,
    val totalIncome: Long,
    val totalExpense: Long,
    val netAmount: Long,
    val rows: List<ExportRow>,
)

enum class ExportFormat(val extension: String, val mimeType: String) {
    PDF("pdf", "application/pdf"),
    EXCEL("csv", "text/csv"),
}

object FinanceExport {

    // Tạo báo cáo thu chi cá nhân từ FinanceData (mặc định gồm cả thu và chi, không gồm chuyển ví)
    fun buildReport(
        data: FinanceData,
        filterType: TxType? = null,
        fromDate: Int? = null,
        toDate: Int? = null,
        title: String = "Báo cáo Thu - Chi cá nhân",
    ): ExportReport {
        require(filterType != TxType.TRANSFER) {
            "Chỉ hỗ trợ xuất giao dịch thu hoặc chi"
        }
        if (fromDate != null) {
            require(FinanceDate.isValid(fromDate)) { "Ngày bắt đầu không hợp lệ" }
        }
        if (toDate != null) {
            require(FinanceDate.isValid(toDate)) { "Ngày kết thúc không hợp lệ" }
        }
        if (fromDate != null && toDate != null) {
            require(fromDate <= toDate) { "Khoảng ngày không hợp lệ" }
        }

        val wallets = data.wallets.associate { it.id to it.name }
        val categories = data.effectiveCategories.associate { it.id to it.name }
        val dates = mutableMapOf<Int, String>()
        var totalIncome = 0L
        var totalExpense = 0L
        val rows = buildList {
            for (txn in data.recentFirst) {
                if (txn.type == TxType.TRANSFER || (filterType != null && txn.type != filterType)) continue
                if (toDate != null && txn.day > toDate) continue
                if (fromDate != null && txn.day < fromDate) break
                if (txn.type == TxType.INCOME) totalIncome += txn.amount else totalExpense += txn.amount
                add(ExportRow(
                    dateText = dates.getOrPut(txn.day) { FinanceDate.format(txn.day) },
                    title = txn.title,
                    typeLabel = txn.type.label,
                    categoryName = categories[txn.categoryId] ?: Catalog.category(txn.categoryId).name,
                    walletName = wallets[txn.walletId] ?: "?",
                    amount = txn.amount,
                    type = txn.type,
                ))
            }
        }

        return ExportReport(
            title = title,
            generatedDateText = FinanceDate.format(FinanceDate.today()),
            totalIncome = totalIncome,
            totalExpense = totalExpense,
            netAmount = totalIncome - totalExpense,
            rows = rows,
        )
    }

    fun formatNetAmount(amount: Long): String =
        if (amount < 0) "-${(-amount).vnd()}" else amount.vnd()

    // Xuất nội dung CSV chuẩn UTF-8 BOM để mở trực tiếp bằng Excel không lỗi tiếng Việt
    fun toCsv(report: ExportReport): String = buildString {
        append('\uFEFF')
        appendLine(csvLine(listOf(sanitizeFormula(report.title))))
        appendLine(csvLine(listOf("Ngày xuất", report.generatedDateText)))
        appendLine()
        appendLine(csvLine(listOf("STT", "Ngày", "Nội dung", "Loại", "Danh mục", "Ví", "Số tiền (VNĐ)")))

        report.rows.forEachIndexed { index, row ->
            val signedAmount = if (row.type == TxType.INCOME) row.amount else -row.amount
            appendLine(
                csvLine(
                    listOf(
                        (index + 1).toString(),
                        row.dateText,
                        sanitizeFormula(row.title),
                        sanitizeFormula(row.typeLabel),
                        sanitizeFormula(row.categoryName),
                        sanitizeFormula(row.walletName),
                        signedAmount.toString(),
                    )
                )
            )
        }

        appendLine()
        appendLine(csvLine(listOf("Tổng thu", report.totalIncome.vnd())))
        appendLine(csvLine(listOf("Tổng chi", report.totalExpense.vnd())))
        appendLine(csvLine(listOf("Chênh lệch", formatNetAmount(report.netAmount))))
    }

    private fun sanitizeFormula(text: String): String {
        if (text.isEmpty()) return text
        return if (text[0] in charArrayOf('=', '+', '-', '@', '\t', '\r')) {
            "'$text"
        } else {
            text
        }
    }

    private fun csvLine(cells: List<String>): String =
        cells.joinToString(",") { cell ->
            val escaped = cell.replace("\"", "\"\"")
            if (escaped.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) {
                "\"$escaped\""
            } else {
                escaped
            }
        }
}
