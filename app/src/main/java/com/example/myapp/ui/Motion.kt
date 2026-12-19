package com.example.myapp.ui

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.layout.size
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

/**
 * Cho nội dung mới hiện dần vào, kèm trượt nhẹ: [direction] = 1 từ phải sang (mở màn mới),
 * -1 từ trái sang (quay lại), 0 chỉ mờ dần (đổi tab).
 * Chỉ màn mới chuyển động; màn cũ bỏ ngay vì ViewModel của nó đã bị xóa khi đóng.
 * Máy tắt hiệu ứng trong cài đặt thì Compose tự bỏ qua thời lượng.
 */
@Composable
fun EnterMotion(direction: Int, millis: Int, content: @Composable () -> Unit) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) { progress.animateTo(1f, tween(millis, easing = FastOutSlowInEasing)) }
    Box(
        Modifier.fillMaxSize().graphicsLayer {
            alpha = progress.value
            translationX = (1f - progress.value) * 32.dp.toPx() * direction
        }
    ) { content() }
}

/** Tỉ lệ chạy từ 0 tới [ratio] khi thanh vừa hiện ra, và chạy tiếp từ chỗ cũ khi số liệu đổi. */
@Composable
fun animatedRatio(ratio: Float): Float {
    var target by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(ratio) { target = ratio }
    val value by animateFloatAsState(target, tween(600, easing = FastOutSlowInEasing), label = "ratio")
    return value
}

/** Màu đổi dần trong [SELECT_MILLIS] khi chọn hoặc bỏ chọn. */
@Composable
fun selectColor(target: Color): Color {
    val value by animateColorAsState(target, tween(SELECT_MILLIS), label = "select")
    return value
}

const val SELECT_MILLIS = 180

/** Vòng xoay nhỏ báo đang chạy, dùng cạnh chữ. */
@Composable
fun Spinner(color: Color, size: Dp = 20.dp) =
    CircularProgressIndicator(Modifier.size(size), color = color, strokeWidth = 2.dp)
