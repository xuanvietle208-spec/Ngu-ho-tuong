package com.example.myapp.data

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.myapp.domain.ExportFormat
import com.example.myapp.domain.ExportReport
import com.example.myapp.domain.ExportRow
import com.example.myapp.domain.FinanceExport
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream

// Giao diện xuất báo cáo thu chi cá nhân ra file
interface FinanceExporter {
    fun exportToCache(report: ExportReport, format: ExportFormat): File
    fun exportPdf(report: ExportReport, output: OutputStream)
    fun exportExcelCsv(report: ExportReport, output: OutputStream)
}

class AndroidFinanceExporter(
    private val context: Context,
) : FinanceExporter {

    override fun exportToCache(report: ExportReport, format: ExportFormat): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        // Không xóa ngay sau khi gửi, ứng dụng nhận có thể mở tệp trễ.
        val cutoff = System.currentTimeMillis() - 24 * 60 * 60 * 1000L
        dir.listFiles()?.forEach { old ->
            if (old.isFile && old.name.startsWith("bao_cao_thu_chi_") && old.lastModified() < cutoff) old.delete()
        }
        val fileName = "bao_cao_thu_chi_${System.currentTimeMillis()}.${format.extension}"
        val file = File(dir, fileName)
        FileOutputStream(file).use { out ->
            when (format) {
                ExportFormat.PDF -> exportPdf(report, out)
                ExportFormat.EXCEL -> exportExcelCsv(report, out)
            }
        }
        return file
    }

    override fun exportExcelCsv(report: ExportReport, output: OutputStream) {
        val content = FinanceExport.toCsv(report)
        output.write(content.toByteArray(Charsets.UTF_8))
        output.flush()
    }

    override fun exportPdf(report: ExportReport, output: OutputStream) {
        val pageWidth = 595
        val pageHeight = 842
        val margin = 32f
        val tableWidth = pageWidth - margin * 2
        val rowHeight = 24f

        // Độ rộng từng cột: STT, Ngày, Nội dung, Loại, Danh mục, Ví, Số tiền
        val colWidths = floatArrayOf(28f, 68f, 145f, 52f, 80f, 68f, tableWidth - 441f)
        val headers = listOf("STT", "Ngày", "Nội dung", "Loại", "Danh mục", "Ví", "Số tiền")

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111827")
            textSize = 16f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4B5563")
            textSize = 10f
        }
        val summaryPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111827")
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val headerBgPaint = Paint().apply {
            color = Color.parseColor("#E5E7EB")
            style = Paint.Style.FILL
        }
        val headerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111827")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val cellTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1F2937")
            textSize = 9f
        }
        val incomePaint = Paint(cellTextPaint).apply { color = Color.parseColor("#0F766E") }
        val expensePaint = Paint(cellTextPaint).apply { color = Color.parseColor("#B91C1C") }
        val borderPaint = Paint().apply {
            color = Color.parseColor("#9CA3AF")
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }

        val doc = PdfDocument()
        var pageNumber = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas
        var y = margin + 16f

        fun drawTableHeader(topY: Float): Float {
            canvas.drawRect(margin, topY, margin + tableWidth, topY + rowHeight, headerBgPaint)
            canvas.drawRect(margin, topY, margin + tableWidth, topY + rowHeight, borderPaint)
            var x = margin
            headers.forEachIndexed { idx, label ->
                if (idx > 0) canvas.drawLine(x, topY, x, topY + rowHeight, borderPaint)
                canvas.drawText(label, x + 4f, topY + 15f, headerTextPaint)
                x += colWidths[idx]
            }
            return topY + rowHeight
        }

        // Tiêu đề và tóm tắt ở trang đầu
        canvas.drawText(report.title, margin, y, titlePaint)
        y += 16f
        canvas.drawText("Ngày xuất: ${report.generatedDateText} · Tổng số giao dịch: ${report.rows.size}", margin, y, subtitlePaint)
        y += 16f
        canvas.drawText(
            "Tổng thu: ${report.totalIncome.vnd()}   |   Tổng chi: ${report.totalExpense.vnd()}   |   Chênh lệch: ${FinanceExport.formatNetAmount(report.netAmount)}",
            margin,
            y,
            summaryPaint,
        )
        y += 14f
        y = drawTableHeader(y)

        report.rows.forEachIndexed { index, row ->
            if (y + rowHeight > pageHeight - margin) {
                doc.finishPage(page)
                pageNumber++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                canvas = page.canvas
                y = drawTableHeader(margin)
            }
            y = drawTableRow(canvas, margin, y, tableWidth, rowHeight, colWidths, index + 1, row, borderPaint, cellTextPaint, incomePaint, expensePaint)
        }

        doc.finishPage(page)
        doc.writeTo(output)
        doc.close()
    }

    private fun drawTableRow(
        canvas: android.graphics.Canvas,
        startX: Float,
        topY: Float,
        tableWidth: Float,
        rowHeight: Float,
        colWidths: FloatArray,
        stt: Int,
        row: ExportRow,
        borderPaint: Paint,
        textPaint: Paint,
        incomePaint: Paint,
        expensePaint: Paint,
    ): Float {
        canvas.drawRect(startX, topY, startX + tableWidth, topY + rowHeight, borderPaint)
        val amountText = if (row.type == TxType.INCOME) row.amount.vndSigned(true) else row.amount.vndSigned(false)
        val cells = listOf(
            stt.toString(),
            row.dateText,
            ellipsize(row.title, textPaint, colWidths[2] - 8f),
            row.typeLabel,
            ellipsize(row.categoryName, textPaint, colWidths[4] - 8f),
            ellipsize(row.walletName, textPaint, colWidths[5] - 8f),
            amountText,
        )
        var x = startX
        cells.forEachIndexed { idx, value ->
            if (idx > 0) canvas.drawLine(x, topY, x, topY + rowHeight, borderPaint)
            val paint = if (idx == 6) {
                if (row.type == TxType.INCOME) incomePaint else expensePaint
            } else textPaint
            if (idx == 6) {
                val tw = paint.measureText(value)
                canvas.drawText(value, x + colWidths[idx] - tw - 4f, topY + 15f, paint)
            } else {
                canvas.drawText(value, x + 4f, topY + 15f, paint)
            }
            x += colWidths[idx]
        }
        return topY + rowHeight
    }

    private fun ellipsize(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
            end--
        }
        return text.substring(0, end) + "…"
    }
}
