package com.example.myapp.ui

import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Icon as MaterialIcon
import com.example.myapp.ui.theme.AppTheme

/**
 * Thay cho material3.Icon: nếu icon có bản C (brandKeyOf) thì vẽ bằng bộ icon nét xanh theo theme,
 * ngược lại dùng icon Material như cũ. Màu `tint` chỉ để chọn tông:
 * trắng/onHero -> OnHero, textMuted/outlineStrong -> Muted, xanh/chữ -> Brand.
 * Tint đỏ (expense) -> Danger, xanh lá (income) -> Success; màu trạng thái khác giữ icon Material.
 */
@Composable
fun Icon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
) {
    val key = brandKeyOf(imageVector)
    val c = AppTheme.colors
    val tone = when {
        key == null -> null
        tint == c.expense -> IconTone.Danger
        tint == c.income -> IconTone.Success
        // Trên nền màu đậm (trắng) và chữ phụ (xám) giữ nguyên tông để icon vẫn dễ nhìn.
        tint == c.onHero || tint.luminance() > 0.92f -> IconTone.OnHero
        tint == c.textMuted || tint == c.outlineStrong -> IconTone.Muted
        // Còn lại, icon mang ý nghĩa (xóa, thêm, thu, chi) luôn đỏ/xanh lá, kể cả khi màu mặc định là màu chữ.
        semanticTone(key) != null -> semanticTone(key)
        tint == Color.Unspecified || tint == c.primary || tint == c.onDeep || tint == c.text || tint == c.secondary -> IconTone.Brand
        else -> null
    }
    if (key != null && tone != null) {
        val m = if (contentDescription != null) Modifier.semantics { this.contentDescription = contentDescription } else Modifier
        BrandIcon(key, modifier.then(m), tone = tone)
    } else {
        MaterialIcon(imageVector, contentDescription, modifier, tint)
    }
}
