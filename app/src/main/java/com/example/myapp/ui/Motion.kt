package com.example.myapp.ui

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
