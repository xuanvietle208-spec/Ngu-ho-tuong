package com.example.myapp.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.example.myapp.data.vnd
import com.example.myapp.ui.theme.AppTheme
import com.example.myapp.ui.theme.AppType
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

/**
 * Biểu đồ thu (xanh) và chi (đỏ) theo từng mốc.
 * [bars] = false: hai đường cong mềm có vùng tô mờ bên dưới; true: cột đôi bo tròn.
 * Khi đổi dữ liệu hoặc kiểu, đường và cột mọc lên từ trục trong 700 ms.
 * Chỉ vẽ [upTo] mốc đầu (các mốc sau là tương lai, vẫn hiện nhãn trục); điểm cuối có chấm tròn.
 * Người dùng trình đọc màn hình nghe tổng thu và tổng chi thay vì từng điểm.
 */
@Composable
fun IncomeExpenseChart(
    labels: List<String>,
    income: List<Long>,
    expense: List<Long>,
    bars: Boolean,
    modifier: Modifier = Modifier,
    upTo: Int = labels.size,
) {
    val c = AppTheme.colors
    val progress = remember { Animatable(0f) }
    LaunchedEffect(labels, income, expense, bars, upTo) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
    }
    val measurer = rememberTextMeasurer()
    val axis = AppType.caption.copy(color = c.textMuted)
    val steps = 4
    val stepValue = niceStep(maxOf(income.maxOrNull() ?: 0L, expense.maxOrNull() ?: 0L, 1L) / steps.toDouble())
    val top = stepValue * steps
    val desc = "Biểu đồ thu chi. Tổng thu ${income.sum().vnd()}, tổng chi ${expense.sum().vnd()}."

    Canvas(modifier.fillMaxWidth().height(220.dp).semantics { contentDescription = desc }) {
        val n = labels.size
        if (n == 0 || upTo <= 0) return@Canvas
        val yTexts = (0..steps).map { measurer.measure(shortMoney(stepValue * it), axis) }
        val labelW = yTexts.maxOf { it.size.width }.toFloat()
        val xTextH = measurer.measure("T2", axis).size.height.toFloat()
        val left = labelW + 10.dp.toPx()
        val bottom = size.height - xTextH - 8.dp.toPx()
        val topY = yTexts.first().size.height / 2f
        val h = bottom - topY
        val slot = (size.width - left) / n
        fun xAt(i: Int) = left + slot * (i + 0.5f)
        fun yAt(v: Long) = bottom - h * (v.toFloat() / top) * progress.value

        // Lưới ngang nét đứt + nhãn trục tiền
        for (i in 0..steps) {
            val y = bottom - h * i / steps
            drawLine(
                c.outline, Offset(left, y), Offset(size.width, y), strokeWidth = 1.dp.toPx(),
                pathEffect = if (i == 0) null else PathEffect.dashPathEffect(floatArrayOf(8f, 8f)),
            )
            val t = yTexts[i]
            drawText(t, topLeft = Offset(labelW - t.size.width, y - t.size.height / 2f))
        }
        // Nhãn trục thời gian
        labels.forEachIndexed { i, s ->
            val t = measurer.measure(s, axis)
            drawText(t, topLeft = Offset(xAt(i) - t.size.width / 2f, bottom + 8.dp.toPx()))
        }

        if (bars) {
            val bw = minOf(slot * 0.26f, 12.dp.toPx())
            val gap = 4.dp.toPx()
            for (i in 0 until upTo) {
                listOf(income[i] to c.income, expense[i] to c.expense).forEachIndexed { k, (v, col) ->
                    val x = if (k == 0) xAt(i) - gap / 2 - bw else xAt(i) + gap / 2
                    val y = yAt(v)
                    if (bottom - y > 0.5f) drawRoundRect(col, Offset(x, y), Size(bw, bottom - y), CornerRadius(bw / 2))
                }
            }
        } else {
            fun curve(vals: List<Long>) = Path().apply {
                moveTo(xAt(0), yAt(vals[0]))
                for (i in 1 until upTo) {
                    val mx = (xAt(i - 1) + xAt(i)) / 2
                    cubicTo(mx, yAt(vals[i - 1]), mx, yAt(vals[i]), xAt(i), yAt(vals[i]))
                }
            }
            listOf(expense to c.expense, income to c.income).forEach { (vals, col) ->
                val line = curve(vals)
                val area = Path().apply {
                    addPath(line)
                    lineTo(xAt(upTo - 1), bottom)
                    lineTo(xAt(0), bottom)
                    close()
                }
                drawPath(area, Brush.verticalGradient(listOf(col.copy(alpha = 0.22f), col.copy(alpha = 0f)), startY = topY, endY = bottom))
                drawPath(line, col, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                val end = Offset(xAt(upTo - 1), yAt(vals[upTo - 1]))
                drawCircle(c.card, 6.dp.toPx(), end)
                drawCircle(col, 6.dp.toPx(), end, style = Stroke(3.dp.toPx()))
            }
        }
    }
}

/** Bước lưới "đẹp" (1, 1.5, 2, 2.5, 3, 4, 5, 6, 8 × 10^k) không nhỏ hơn [raw]. */
private fun niceStep(raw: Double): Long {
    if (raw <= 0) return 1
    val mag = 10.0.pow(floor(log10(raw)))
    val nice = listOf(1.0, 1.5, 2.0, 2.5, 3.0, 4.0, 5.0, 6.0, 8.0, 10.0).first { it * mag >= raw - 1e-9 }
    return (nice * mag).toLong().coerceAtLeast(1)
}

/** 12_000_000 -> "12tr", 1_500_000 -> "1,5tr", 250_000 -> "250k". */
private fun shortMoney(v: Long): String = when {
    v == 0L -> "0"
    v >= 1_000_000 -> ("%.1f".format(v / 1_000_000.0)).removeSuffix(".0").removeSuffix(",0").replace('.', ',') + "tr"
    v >= 1_000 -> "${v / 1_000}k"
    else -> v.toString()
}
