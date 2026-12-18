package com.example.myapp.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Token màu Material 3, phong cách ví điện tử: nền xám xanh rất nhạt, thẻ trắng, màu nhấn xanh dương #2563EB.
 * Thẻ nổi bật (số dư) chuyển màu xanh #2360E6 -> #1D4ED8. Biểu tượng danh mục và tiện ích dùng 8 cặp màu nhạt.
 * Thu/chi luôn kèm mũi tên và dấu +/−, không chỉ dựa vào màu.
 * Mọi cặp chữ/nền đạt 4.5:1, viền và đồ họa 3:1, cả sáng và tối (đã kiểm bằng script).
 * Các tên cũ (bg, surface, text, primaryTint...) được giữ để màn hình cũ vẫn dùng được.
 */
data class AppColors(
    // Nền và bề mặt
    val bg: Color,                 // M3 surface: nền màn hình
    val surface: Color,            // M3 surface (trùng bg)
    val card: Color,               // surfaceContainerLow: thẻ
    val container: Color,          // surfaceContainer: thanh điều hướng, thẻ nhấn
    val containerHigh: Color,      // surfaceContainerHigh: ô tìm kiếm, dialog
    val containerHighest: Color,   // surfaceContainerHighest
    val containerLowest: Color,    // surfaceContainerLowest
    val outline: Color,            // outlineVariant: đường kẻ, viền nhạt
    val outlineStrong: Color,      // outline: viền ô nhập, viền nút
    val text: Color,               // onSurface
    val textMuted: Color,          // onSurfaceVariant
    // Màu chính
    val primary: Color, val onPrimary: Color,
    val hero: Color, val heroEnd: Color, val onHero: Color,                // thẻ nổi bật duy nhất của màn (số dư, tổng chi)
    val primaryDeep: Color, val onDeep: Color,         // primaryContainer: nền biểu tượng, thẻ nhạt
    val primaryTint: Color, val onTint: Color,         // secondaryContainer: chỉ báo nav, nút tonal, chip chọn
    val secondary: Color,
    val tertiary: Color, val tertiaryContainer: Color, val onTertiaryContainer: Color,
    // Trạng thái
    val expense: Color,                                // error
    val errorContainer: Color, val onErrorContainer: Color,
    val income: Color, val incomeContainer: Color,     // xanh lá: tiền vào, thêm mới
    val warningBg: Color, val warningText: Color, val warningBar: Color,
    val info: Color, val accent1: Color, val accent2: Color,
    val inverseSurface: Color, val inverseOnSurface: Color,
    /** Cặp (nền, biểu tượng) màu nhạt cho biểu tượng tròn của danh mục và tiện ích. */
    val pastels: List<Pair<Color, Color>>,
    val isDark: Boolean,
)

val LightAppColors = AppColors(
    bg = Color(0xFFF6F8FC), surface = Color(0xFFF6F8FC),
    card = Color(0xFFFFFFFF), container = Color(0xFFEEF2F9), containerHigh = Color(0xFFE6EBF5),
    containerHighest = Color(0xFFDDE3F0), containerLowest = Color(0xFFFFFFFF),
    outline = Color(0xFFDFE4EE), outlineStrong = Color(0xFF6F7787),
    text = Color(0xFF141A26), textMuted = Color(0xFF586174),
    primary = Color(0xFF2563EB), onPrimary = Color(0xFFFFFFFF),
    hero = Color(0xFF2360E6), heroEnd = Color(0xFF1D4ED8), onHero = Color(0xFFFFFFFF),
    primaryDeep = Color(0xFFE3ECFF), onDeep = Color(0xFF1E40AF),
    primaryTint = Color(0xFFDCE7FE), onTint = Color(0xFF1E3A8A),
    secondary = Color(0xFF7C9CF0),
    tertiary = Color(0xFF6D28D9), tertiaryContainer = Color(0xFFEDE4FF), onTertiaryContainer = Color(0xFF4C1D95),
    expense = Color(0xFFC62828), errorContainer = Color(0xFFFDE2E1), onErrorContainer = Color(0xFF7F1D1D),
    income = Color(0xFF15803D), incomeContainer = Color(0xFFDCF5E5),
    warningBg = Color(0xFFFEF3C7), warningText = Color(0xFF78350F), warningBar = Color(0xFFB45309),
    info = Color(0xFF0F6E73), accent1 = Color(0xFF7C9CF0), accent2 = Color(0xFFB45309),
    inverseSurface = Color(0xFF232937), inverseOnSurface = Color(0xFFEEF1F7),
    pastels = listOf(
        Color(0xFFFFF4CC) to Color(0xFF8A5A00),
        Color(0xFFFFE8D6) to Color(0xFF9A4A00),
        Color(0xFFDCEBFF) to Color(0xFF1D4ED8),
        Color(0xFFEDE4FF) to Color(0xFF5B21B6),
        Color(0xFFDCF5E5) to Color(0xFF166534),
        Color(0xFFFDE2EC) to Color(0xFF9D174D),
        Color(0xFFD5F3F5) to Color(0xFF0F6E73),
        Color(0xFFFDE2E1) to Color(0xFF991B1B),
    ),
    isDark = false,
)

val DarkAppColors = AppColors(
    bg = Color(0xFF0E1117), surface = Color(0xFF0E1117),
    card = Color(0xFF171B24), container = Color(0xFF1C212B), containerHigh = Color(0xFF252B37),
    containerHighest = Color(0xFF303746), containerLowest = Color(0xFF0A0C11),
    outline = Color(0xFF2E3544), outlineStrong = Color(0xFF8891A3),
    text = Color(0xFFE6E9F0), textMuted = Color(0xFFAEB5C3),
    primary = Color(0xFF8AB4FF), onPrimary = Color(0xFF0B2A6B),
    hero = Color(0xFF2557D6), heroEnd = Color(0xFF173FAF), onHero = Color(0xFFFFFFFF),
    primaryDeep = Color(0xFF1B2A4A), onDeep = Color(0xFFC9DAFF),
    primaryTint = Color(0xFF22335A), onTint = Color(0xFFD6E2FF),
    secondary = Color(0xFF9DB8F5),
    tertiary = Color(0xFFC4B5FD), tertiaryContainer = Color(0xFF2D2347), onTertiaryContainer = Color(0xFFE4DBFF),
    expense = Color(0xFFFF8A80), errorContainer = Color(0xFF4A1C1C), onErrorContainer = Color(0xFFFFDAD6),
    income = Color(0xFF6EE7A0), incomeContainer = Color(0xFF143524),
    warningBg = Color(0xFF4A3510), warningText = Color(0xFFFDE68A), warningBar = Color(0xFFF5B841),
    info = Color(0xFF7FE0E4), accent1 = Color(0xFF9DB8F5), accent2 = Color(0xFFF5B841),
    inverseSurface = Color(0xFFE6E9F0), inverseOnSurface = Color(0xFF232937),
    pastels = listOf(
        Color(0xFF3A3112) to Color(0xFFFFD966),
        Color(0xFF3D2A18) to Color(0xFFFFB27A),
        Color(0xFF1D2C4A) to Color(0xFF93BBFF),
        Color(0xFF2D2347) to Color(0xFFC4B0FF),
        Color(0xFF17352A) to Color(0xFF86E0A8),
        Color(0xFF3D1C2A) to Color(0xFFF9A8C8),
        Color(0xFF123839) to Color(0xFF7FE0E4),
        Color(0xFF3D1C1C) to Color(0xFFFCA5A5),
    ),
    isDark = true,
)

val LocalAppColors = staticCompositionLocalOf { LightAppColors }

object AppTheme {
    val colors: AppColors
        @Composable get() = LocalAppColors.current
}
