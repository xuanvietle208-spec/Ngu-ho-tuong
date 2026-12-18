package com.example.myapp.ui

// File sinh tự động từ design/soft-icons/export_kt.py (bộ icon bản C). Sửa hình ở gen.py rồi chạy lại.

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BakeryDining
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ChildFriendly
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DirectionsBike
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.Fastfood
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalBar
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Pool
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material.icons.rounded.SportsBasketball
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.SportsTennis
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.myapp.ui.theme.AppTheme

/** Cách tô một phần của icon. */
private enum class K { Line, Thick, AccentLine, Accent, Shift, Dot }

private class P(val kind: K, val d: String) {
    val path: Path by lazy { PathParser().parsePathString(d).toPath() }
}

/** Màu của icon: Brand (mặc định), Muted (tab chưa chọn), OnHero (trên thẻ xanh). */
enum class IconTone { Brand, Muted, OnHero, Danger, Success }

/** Màu theo ý nghĩa của icon: xóa và tiền ra (chi, chuyển đi) màu đỏ; thêm và tiền vào (thu, nạp) màu xanh lá. */
fun semanticTone(key: String): IconTone? = when (key) {
    "delete", "north_east" -> IconTone.Danger
    "add", "south_west" -> IconTone.Success
    else -> null
}

/** Nền ô tròn chứa icon: đỏ nhạt cho icon đỏ, xanh lá nhạt cho icon xanh lá, còn lại xanh dương nhạt. */
@Composable
fun iconContainer(key: String?): Color {
    val c = AppTheme.colors
    return when (key?.let(::semanticTone)) {
        IconTone.Danger -> c.errorContainer
        IconTone.Success -> c.incomeContainer
        else -> c.primaryDeep
    }
}

private val SHAPES: Map<String, List<P>> = mapOf(
    "restaurant" to listOf(
        P(K.AccentLine, "M18.5 4l-2.5 8.5M23 5l-4 7.5"),
        P(K.Accent, "M8.5 15a7.5 4.5 0 0 1 15 0z"),
        P(K.Line, "M5 15h22c0 6.2-4.9 10.5-11 10.5S5 21.2 5 15z"),
        P(K.Line, "M12 28h8"),
    ), // Ăn uống
    "directions_car" to listOf(
        P(K.Shift, "M9.5 14l2.3-4.6a2 2 0 0 1 1.8-1.1h4.8a2 2 0 0 1 1.8 1.1l2.3 4.6z"),
        P(K.Line, "M9 14l2.5-5a2 2 0 0 1 1.8-1.1h5.4a2 2 0 0 1 1.8 1.1L23 14"),
        P(K.Line, "M5 22v-5a3 3 0 0 1 3-3h16a3 3 0 0 1 3 3v5"),
        P(K.Line, "M5 22h22"),
        P(K.Accent, "M7.7 23a2.8 2.8 0 1 0 5.6 0a2.8 2.8 0 1 0 -5.6 0z"),
        P(K.Accent, "M18.7 23a2.8 2.8 0 1 0 5.6 0a2.8 2.8 0 1 0 -5.6 0z"),
        P(K.Dot, "M7.4 18a1.1 1.1 0 1 0 2.2 0a1.1 1.1 0 1 0 -2.2 0z"),
    ), // Di chuyển
    "shopping_bag" to listOf(
        P(K.Shift, "M8 12h16l-1.2 12.5a2 2 0 0 1-2 1.8H11.2a2 2 0 0 1-2-1.8z"),
        P(K.Line, "M7 11h18l-1.3 14a2 2 0 0 1-2 1.8H10.3a2 2 0 0 1-2-1.8z"),
        P(K.Line, "M12 14V9a4 4 0 0 1 8 0v5"),
        P(K.Accent, "M13.4 20a2.6 2.6 0 1 0 5.2 0a2.6 2.6 0 1 0 -5.2 0z"),
    ), // Mua sắm
    "bolt" to listOf(
        P(K.Line, "M9 4h14a3 3 0 0 1 3 3v18a3 3 0 0 1 -3 3h-14a3 3 0 0 1 -3 -3v-18a3 3 0 0 1 3 -3z"),
        P(K.Accent, "M17.5 8l-6 9h4.5l-1.5 7 6-9.5h-4.5z"),
        P(K.Line, "M10 8h2"),
    ), // Hóa đơn
    "local_hospital" to listOf(
        P(K.Shift, "M16 26.5C7 21 5 15.6 6 12.3c1.1-4 6.4-5.4 10-1.4 3.6-4 8.9-2.6 10 1.4 1 3.3-1 8.7-10 14.2z"),
        P(K.Line, "M16 27C6 21 4 15.5 5 12c1.2-4.5 7-6 11-1.6 4-4.4 9.8-2.9 11 1.6 1 3.5-1 9-11 15z"),
        P(K.AccentLine, "M16 13.5v7M12.5 17h7"),
    ), // Sức khỏe
    "menu_book" to listOf(
        P(K.Shift, "M16 9c3-2 7-2.5 11-2v17c-4-.5-8 0-11 2z"),
        P(K.Line, "M16 9c-3-2-7-2.5-11-2v17c4-.5 8 0 11 2 3-2 7-2.5 11-2V7c-4-.5-8 0-11 2z"),
        P(K.Line, "M16 9v17"),
        P(K.AccentLine, "M8.5 12.5h4M8.5 16.5h4"),
    ), // Giáo dục
    "payments" to listOf(
        P(K.Line, "M8 6.5h18a2.5 2.5 0 0 1 2.5 2.5v11"),
        P(K.Shift, "M7 10h15a3 3 0 0 1 3 3v9a3 3 0 0 1 -3 3h-15a3 3 0 0 1 -3 -3v-9a3 3 0 0 1 3 -3z"),
        P(K.Line, "M7 10h15a3 3 0 0 1 3 3v9a3 3 0 0 1 -3 3h-15a3 3 0 0 1 -3 -3v-9a3 3 0 0 1 3 -3z"),
        P(K.Accent, "M10.9 17.5a3.6 3.6 0 1 0 7.2 0a3.6 3.6 0 1 0 -7.2 0z"),
        P(K.Dot, "M6.9 14a1.1 1.1 0 1 0 2.2 0a1.1 1.1 0 1 0 -2.2 0z"),
        P(K.Dot, "M19.9 21a1.1 1.1 0 1 0 2.2 0a1.1 1.1 0 1 0 -2.2 0z"),
    ), // Lương
    "card_giftcard" to listOf(
        P(K.Shift, "M6 10.5h20a2 2 0 0 1 2 2v1.5a2 2 0 0 1 -2 2h-20a2 2 0 0 1 -2 -2v-1.5a2 2 0 0 1 2 -2z"),
        P(K.Line, "M6 16v9a2 2 0 0 0 2 2h16a2 2 0 0 0 2-2v-9"),
        P(K.Line, "M6 10.5h20a2 2 0 0 1 2 2v1.5a2 2 0 0 1 -2 2h-20a2 2 0 0 1 -2 -2v-1.5a2 2 0 0 1 2 -2z"),
        P(K.AccentLine, "M16 10.5V27"),
        P(K.Line, "M16 10.5c-1.5-4.5-6.5-5-6.5-2.3 0 2.3 3.6 2.3 6.5 2.3 2.9 0 6.5 0 6.5-2.3 0-2.7-5-2.2-6.5 2.3"),
    ), // Quà tặng
    "swap_horiz" to listOf(
        P(K.Line, "M6 11h19M20.5 6.5L25 11l-4.5 4.5"),
        P(K.AccentLine, "M26 21H7M11.5 16.5L7 21l4.5 4.5"),
    ), // Chuyển khoản
    "payments_cash" to listOf(
        P(K.Shift, "M6.5 8.5h19a3 3 0 0 1 3 3v9a3 3 0 0 1 -3 3h-19a3 3 0 0 1 -3 -3v-9a3 3 0 0 1 3 -3z"),
        P(K.Line, "M6 8h20a3 3 0 0 1 3 3v10a3 3 0 0 1 -3 3h-20a3 3 0 0 1 -3 -3v-10a3 3 0 0 1 3 -3z"),
        P(K.Accent, "M12 16a4 4 0 1 0 8 0a4 4 0 1 0 -8 0z"),
        P(K.Dot, "M6.4 12a1.1 1.1 0 1 0 2.2 0a1.1 1.1 0 1 0 -2.2 0z"),
        P(K.Dot, "M23.4 20a1.1 1.1 0 1 0 2.2 0a1.1 1.1 0 1 0 -2.2 0z"),
    ), // Tiền mặt
    "account_balance" to listOf(
        P(K.Shift, "M5 12L16 5.6 27 12z"),
        P(K.Line, "M4 12.5L16 5l12 7.5z"),
        P(K.Line, "M8 16v7M13 16v7M19 16v7M24 16v7"),
        P(K.Line, "M4 27h24"),
        P(K.Accent, "M14.4 9.8a1.6 1.6 0 1 0 3.2 0a1.6 1.6 0 1 0 -3.2 0z"),
    ), // Ngân hàng
    "account_balance_wallet" to listOf(
        P(K.Line, "M6 9.5V8a3 3 0 0 1 3-3h13v4.5"),
        P(K.Shift, "M7.5 9.5h17.0a3.5 3.5 0 0 1 3.5 3.5v10.5a3.5 3.5 0 0 1 -3.5 3.5h-17.0a3.5 3.5 0 0 1 -3.5 -3.5v-10.5a3.5 3.5 0 0 1 3.5 -3.5z"),
        P(K.Line, "M7.5 9.5h17.0a3.5 3.5 0 0 1 3.5 3.5v10.5a3.5 3.5 0 0 1 -3.5 3.5h-17.0a3.5 3.5 0 0 1 -3.5 -3.5v-10.5a3.5 3.5 0 0 1 3.5 -3.5z"),
        P(K.Accent, "M28 14.5h-5.5a3.7 3.7 0 0 0 0 7.4H28z"),
        P(K.Dot, "M21.6 18.2a1.2 1.2 0 1 0 2.4 0a1.2 1.2 0 1 0 -2.4 0z"),
    ), // Ví điện tử
    "category" to listOf(
        P(K.Line, "M5 10a5 5 0 1 0 10 0a5 5 0 1 0 -10 0z"),
        P(K.Accent, "M22 4.5l5.5 9.5h-11z"),
        P(K.Line, "M7.5 18h5.0a2.5 2.5 0 0 1 2.5 2.5v5.0a2.5 2.5 0 0 1 -2.5 2.5h-5.0a2.5 2.5 0 0 1 -2.5 -2.5v-5.0a2.5 2.5 0 0 1 2.5 -2.5z"),
        P(K.Shift, "M17 23a5 5 0 1 0 10 0a5 5 0 1 0 -10 0z"),
        P(K.Line, "M17 23a5 5 0 1 0 10 0a5 5 0 1 0 -10 0z"),
    ), // Danh mục
    "savings" to listOf(
        P(K.Accent, "M14.4 4.6a2.6 2.6 0 1 0 5.2 0a2.6 2.6 0 1 0 -5.2 0z"),
        P(K.Shift, "M6.5 17c0-4.7 4.2-7.5 9.5-7.5s9.5 2.8 9.5 7.5c0 2.4-1.1 4.3-2.9 5.7V25h-3v-1.8h-7.2V25H9.4v-2.3c-1.8-1.4-2.9-3.3-2.9-5.7z"),
        P(K.Line, "M6 17c0-5 4.5-8 10-8s10 3 10 8c0 2.5-1.2 4.5-3 6v3h-3.5v-2h-7v2H9v-3c-1.8-1.5-3-3.5-3-6z"),
        P(K.Line, "M13 13h5"),
        P(K.Dot, "M20.3 15.5a1.2 1.2 0 1 0 2.4 0a1.2 1.2 0 1 0 -2.4 0z"),
        P(K.Line, "M26 17h2"),
    ), // Kế hoạch
    "flag" to listOf(
        P(K.Accent, "M8 5.5h14.5l-3 4.8 3 4.8H8z"),
        P(K.Line, "M8 5h15l-3 5 3 5H8"),
        P(K.Line, "M8 28V4"),
    ), // Mục tiêu
    "lock" to listOf(
        P(K.Line, "M10.5 14v-3.5a5.5 5.5 0 0 1 11 0V14"),
        P(K.Shift, "M10.0 14h12.0a3.5 3.5 0 0 1 3.5 3.5v6.5a3.5 3.5 0 0 1 -3.5 3.5h-12.0a3.5 3.5 0 0 1 -3.5 -3.5v-6.5a3.5 3.5 0 0 1 3.5 -3.5z"),
        P(K.Line, "M10.0 14h12.0a3.5 3.5 0 0 1 3.5 3.5v6.5a3.5 3.5 0 0 1 -3.5 3.5h-12.0a3.5 3.5 0 0 1 -3.5 -3.5v-6.5a3.5 3.5 0 0 1 3.5 -3.5z"),
        P(K.AccentLine, "M16 19v3.5"),
    ), // Bảo mật
    "dark_mode" to listOf(
        P(K.Shift, "M19.5 5.5a10.5 10.5 0 1 0 8 14.5 8.6 8.6 0 0 1-8-14.5z"),
        P(K.Line, "M19.5 5a11 11 0 1 0 8.5 15 9 9 0 0 1-8.5-15z"),
        P(K.Accent, "M25 4l1 2.5 2.5 1-2.5 1-1 2.5-1-2.5-2.5-1 2.5-1z"),
    ), // Giao diện tối
    "fingerprint" to listOf(
        P(K.Line, "M7 20c.8-2.3.8-5 .8-7a8.2 8.2 0 0 1 16.4 0v3"),
        P(K.AccentLine, "M12.5 26c1.4-2.3 2-5 2-9.5a1.5 1.5 0 0 1 3 0c0 5-.8 8.4-2.7 11"),
        P(K.Line, "M21 26.5c1-2.2 1.6-4.6 1.6-7.5"),
        P(K.Line, "M11.2 21.5c.5-1.8.6-3.4.6-5"),
    ), // Vân tay
    "repeat" to listOf(
        P(K.Line, "M6 16A10 10 0 0 1 23 9M23.5 4v5.5H18"),
        P(K.AccentLine, "M26 16a10 10 0 0 1-17 7M8.5 28v-5.5H14"),
    ), // Định kỳ
    "group" to listOf(
        P(K.Accent, "M18.9 11.5a3.6 3.6 0 1 0 7.2 0a3.6 3.6 0 1 0 -7.2 0z"),
        P(K.AccentLine, "M19.5 19.5a7 7 0 0 1 9 6.5"),
        P(K.Shift, "M7.5 11a4.5 4.5 0 1 0 9.0 0a4.5 4.5 0 1 0 -9.0 0z"),
        P(K.Line, "M7.5 11a4.5 4.5 0 1 0 9.0 0a4.5 4.5 0 1 0 -9.0 0z"),
        P(K.Line, "M4 26.5a8 8 0 0 1 16 0"),
    ), // Nhóm
    "document_scanner" to listOf(
        P(K.Line, "M5 10V7.5A2.5 2.5 0 0 1 7.5 5H10M22 5h2.5A2.5 2.5 0 0 1 27 7.5V10M27 22v2.5a2.5 2.5 0 0 1-2.5 2.5H22M10 27H7.5A2.5 2.5 0 0 1 5 24.5V22"),
        P(K.Line, "M11 10.5h10M11 21.5h7"),
        P(K.AccentLine, "M4 16h24"),
    ), // Quét hóa đơn
    "bar_chart" to listOf(
        P(K.Line, "M6.8 17h1.9a1.8 1.8 0 0 1 1.8 1.8v6.4a1.8 1.8 0 0 1 -1.8 1.8h-1.9a1.8 1.8 0 0 1 -1.8 -1.8v-6.4a1.8 1.8 0 0 1 1.8 -1.8z"),
        P(K.Accent, "M15.05 11h1.9a1.8 1.8 0 0 1 1.8 1.8v12.4a1.8 1.8 0 0 1 -1.8 1.8h-1.9a1.8 1.8 0 0 1 -1.8 -1.8v-12.4a1.8 1.8 0 0 1 1.8 -1.8z"),
        P(K.Line, "M15.05 11h1.9a1.8 1.8 0 0 1 1.8 1.8v12.4a1.8 1.8 0 0 1 -1.8 1.8h-1.9a1.8 1.8 0 0 1 -1.8 -1.8v-12.4a1.8 1.8 0 0 1 1.8 -1.8z"),
        P(K.Line, "M23.3 5h1.9a1.8 1.8 0 0 1 1.8 1.8v18.4a1.8 1.8 0 0 1 -1.8 1.8h-1.9a1.8 1.8 0 0 1 -1.8 -1.8v-18.4a1.8 1.8 0 0 1 1.8 -1.8z"),
    ), // Báo cáo
    "notifications" to listOf(
        P(K.Shift, "M16 5a6.5 6.5 0 0 1 6.5 6.5v5l2.2 3.6H7.3l2.2-3.6v-5A6.5 6.5 0 0 1 16 5z"),
        P(K.Line, "M16 4a7 7 0 0 1 7 7v5l2.5 4a1 1 0 0 1-.9 1.5H7.4a1 1 0 0 1-.9-1.5L9 16v-5a7 7 0 0 1 7-7z"),
        P(K.AccentLine, "M12.8 25.5a3.3 3.3 0 0 0 6.4 0"),
    ), // Thông báo
    "settings" to listOf(
        P(K.Thick, "M24.00 16.00L26.60 16.00M21.66 21.66L23.50 23.50M16.00 24.00L16.00 26.60M10.34 21.66L8.50 23.50M8.00 16.00L5.40 16.00M10.34 10.34L8.50 8.50M16.00 8.00L16.00 5.40M21.66 10.34L23.50 8.50"),
        P(K.Shift, "M7.800000000000001 16a8.2 8.2 0 1 0 16.4 0a8.2 8.2 0 1 0 -16.4 0z"),
        P(K.Line, "M7.800000000000001 16a8.2 8.2 0 1 0 16.4 0a8.2 8.2 0 1 0 -16.4 0z"),
        P(K.Accent, "M12.6 16a3.4 3.4 0 1 0 6.8 0a3.4 3.4 0 1 0 -6.8 0z"),
    ), // Cài đặt
    "home" to listOf(
        P(K.Shift, "M6 14.5L16 6.5l10 8V25a1.5 1.5 0 0 1-1.5 1.5H7.5A1.5 1.5 0 0 1 6 25z"),
        P(K.Line, "M5 14L16 5l11 9v11a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2z"),
        P(K.Accent, "M14.5 19h3.0a1.5 1.5 0 0 1 1.5 1.5v5.0a1.5 1.5 0 0 1 -1.5 1.5h-3.0a1.5 1.5 0 0 1 -1.5 -1.5v-5.0a1.5 1.5 0 0 1 1.5 -1.5z"),
    ), // Tổng quan
    "report" to listOf(
        P(K.Line, "M5 5v20a2 2 0 0 0 2 2h20"),
        P(K.AccentLine, "M10 21l5-6 4 3 7-9"),
        P(K.Accent, "M24 9a2 2 0 1 0 4 0a2 2 0 1 0 -4 0z"),
    ), // Báo cáo
    "receipt_long" to listOf(
        P(K.Shift, "M8.5 4.5h15V27l-2.6-1.8-2.6 1.8-2.3-1.8-2.3 1.8-2.6-1.8-2.6 1.8z"),
        P(K.Line, "M8 4h16v24l-3-2-2.7 2-2.3-2-2.3 2-2.7-2-3 2z"),
        P(K.AccentLine, "M12 10h8M12 15h8M12 20h5"),
    ), // Giao dịch
    "group_nav" to listOf(
        P(K.Accent, "M18.9 11.5a3.6 3.6 0 1 0 7.2 0a3.6 3.6 0 1 0 -7.2 0z"),
        P(K.AccentLine, "M19.5 19.5a7 7 0 0 1 9 6.5"),
        P(K.Line, "M7.5 11a4.5 4.5 0 1 0 9.0 0a4.5 4.5 0 1 0 -9.0 0z"),
        P(K.Line, "M4 26.5a8 8 0 0 1 16 0"),
    ), // Nhóm
    "person" to listOf(
        P(K.Shift, "M11 11a5 5 0 1 0 10 0a5 5 0 1 0 -10 0z"),
        P(K.Line, "M11 11a5 5 0 1 0 10 0a5 5 0 1 0 -10 0z"),
        P(K.Line, "M6 27a10 10 0 0 1 20 0"),
        P(K.Accent, "M22.3 7a2.2 2.2 0 1 0 4.4 0a2.2 2.2 0 1 0 -4.4 0z"),
    ), // Tài khoản
    "search" to listOf(
        P(K.Shift, "M5.0 13.5a8.5 8.5 0 1 0 17.0 0a8.5 8.5 0 1 0 -17.0 0z"),
        P(K.Line, "M5.0 13.5a8.5 8.5 0 1 0 17.0 0a8.5 8.5 0 1 0 -17.0 0z"),
        P(K.AccentLine, "M20 20l7 7"),
    ), // Tìm kiếm
    "visibility" to listOf(
        P(K.Shift, "M4 16c3-5.5 7-8.5 12-8.5s9 3 12 8.5c-3 5.5-7 8.5-12 8.5S7 21.5 4 16z"),
        P(K.Line, "M4 16c3-5.5 7-8.5 12-8.5s9 3 12 8.5c-3 5.5-7 8.5-12 8.5S7 21.5 4 16z"),
        P(K.Accent, "M12.2 16a3.8 3.8 0 1 0 7.6 0a3.8 3.8 0 1 0 -7.6 0z"),
    ), // Hiện
    "visibility_off" to listOf(
        P(K.Line, "M4 16c3-5.5 7-8.5 12-8.5s9 3 12 8.5c-3 5.5-7 8.5-12 8.5S7 21.5 4 16z"),
        P(K.Accent, "M12.4 16a3.6 3.6 0 1 0 7.2 0a3.6 3.6 0 1 0 -7.2 0z"),
        P(K.AccentLine, "M6 5l20 22"),
    ), // Ẩn
    "add" to listOf(
        P(K.Line, "M16 6v20M6 16h20"),
    ), // Thêm
    "close" to listOf(
        P(K.Line, "M8 8l16 16M24 8L8 24"),
    ), // Đóng
    "check" to listOf(
        P(K.Line, "M6 16.5l7 7L26 9"),
    ), // Xong
    "delete" to listOf(
        P(K.Shift, "M11 9h10a3 3 0 0 1 3 3v12a3 3 0 0 1 -3 3h-10a3 3 0 0 1 -3 -3v-12a3 3 0 0 1 3 -3z"),
        P(K.Line, "M5 9h22"),
        P(K.Line, "M12 9V6.5A1.5 1.5 0 0 1 13.5 5h5A1.5 1.5 0 0 1 20 6.5V9"),
        P(K.Line, "M8 9l1 15a3 3 0 0 0 3 3h8a3 3 0 0 0 3-3l1-15"),
        P(K.AccentLine, "M13.5 14v8M18.5 14v8"),
    ), // Xóa
    "edit" to listOf(
        P(K.Shift, "M6 26l1.4-6L20 7.4a2.8 2.8 0 0 1 4 0l.6.6a2.8 2.8 0 0 1 0 4L12 24.6z"),
        P(K.Line, "M6 26l1.4-6L20 7.4a2.8 2.8 0 0 1 4 0l.6.6a2.8 2.8 0 0 1 0 4L12 24.6z"),
        P(K.AccentLine, "M17.5 10l4.5 4.5"),
    ), // Sửa
    "edit_note" to listOf(
        P(K.Line, "M24 16.5V9a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v14a4 4 0 0 0 4 4h8"),
        P(K.Line, "M9 11h10M9 16.5h6"),
        P(K.Shift, "M18 26l1-4 8-8a2 2 0 0 1 3 3l-8 8z"),
        P(K.AccentLine, "M18 26l1-4 8-8a2 2 0 0 1 3 3l-8 8z"),
    ), // Ghi chú
    "calendar_month" to listOf(
        P(K.Shift, "M8 7h16a4 4 0 0 1 4 4v13a4 4 0 0 1 -4 4h-16a4 4 0 0 1 -4 -4v-13a4 4 0 0 1 4 -4z"),
        P(K.Line, "M8 7h16a4 4 0 0 1 4 4v13a4 4 0 0 1 -4 4h-16a4 4 0 0 1 -4 -4v-13a4 4 0 0 1 4 -4z"),
        P(K.AccentLine, "M4 14h24"),
        P(K.Line, "M10 4v5M22 4v5"),
        P(K.Dot, "M9.8 20a1.2 1.2 0 1 0 2.4 0a1.2 1.2 0 1 0 -2.4 0z"),
        P(K.Dot, "M14.8 20a1.2 1.2 0 1 0 2.4 0a1.2 1.2 0 1 0 -2.4 0z"),
        P(K.Dot, "M19.8 20a1.2 1.2 0 1 0 2.4 0a1.2 1.2 0 1 0 -2.4 0z"),
    ), // Lịch
    "north_east" to listOf(
        P(K.Line, "M9 23L23 9"),
        P(K.AccentLine, "M12.5 9H23v10.5"),
    ), // Chi
    "south_west" to listOf(
        P(K.Line, "M23 9L9 23"),
        P(K.AccentLine, "M19.5 23H9V12.5"),
    ), // Thu
    "cloud_upload" to listOf(
        P(K.Shift, "M9.5 25a6 6 0 0 1-1-11.9A8.2 8.2 0 0 1 24 12.5 6.3 6.3 0 0 1 23 25z"),
        P(K.Line, "M9.5 25a6 6 0 0 1-1-11.9A8.2 8.2 0 0 1 24 12.5 6.3 6.3 0 0 1 23 25z"),
        P(K.AccentLine, "M16 22v-7M12.8 17.8L16 14.6l3.2 3.2"),
    ), // Sao lưu
    "cloud_download" to listOf(
        P(K.Shift, "M9.5 25a6 6 0 0 1-1-11.9A8.2 8.2 0 0 1 24 12.5 6.3 6.3 0 0 1 23 25z"),
        P(K.Line, "M9.5 25a6 6 0 0 1-1-11.9A8.2 8.2 0 0 1 24 12.5 6.3 6.3 0 0 1 23 25z"),
        P(K.AccentLine, "M16 14v7.5M12.8 18.7L16 21.9l3.2-3.2"),
    ), // Khôi phục
    "cloud_done" to listOf(
        P(K.Shift, "M9.5 25a6 6 0 0 1-1-11.9A8.2 8.2 0 0 1 24 12.5 6.3 6.3 0 0 1 23 25z"),
        P(K.Line, "M9.5 25a6 6 0 0 1-1-11.9A8.2 8.2 0 0 1 24 12.5 6.3 6.3 0 0 1 23 25z"),
        P(K.AccentLine, "M12.5 18.5l2.6 2.6 5.2-5.4"),
    ), // Đã đồng bộ
    "download" to listOf(
        P(K.Line, "M5 21v3a3 3 0 0 0 3 3h16a3 3 0 0 0 3-3v-3"),
        P(K.AccentLine, "M16 5v15M10.5 14.5L16 20l5.5-5.5"),
    ), // Tải xuống
    "info" to listOf(
        P(K.Shift, "M4 16a12 12 0 1 0 24 0a12 12 0 1 0 -24 0z"),
        P(K.Line, "M4 16a12 12 0 1 0 24 0a12 12 0 1 0 -24 0z"),
        P(K.AccentLine, "M16 15v6.5"),
        P(K.Dot, "M14.6 10.8a1.4 1.4 0 1 0 2.8 0a1.4 1.4 0 1 0 -2.8 0z"),
    ), // Thông tin
    "warning" to listOf(
        P(K.Shift, "M16 5L28.5 26.5h-25z"),
        P(K.Line, "M16 5L28.5 26.5h-25z"),
        P(K.AccentLine, "M16 13v6"),
        P(K.Dot, "M14.7 22.6a1.3 1.3 0 1 0 2.6 0a1.3 1.3 0 1 0 -2.6 0z"),
    ), // Cảnh báo
    "chevron_right" to listOf(
        P(K.Line, "M12 7l9 9-9 9"),
    ), // Tiếp
    "chevron_left" to listOf(
        P(K.Line, "M20 7l-9 9 9 9"),
    ), // Lùi
    "arrow_back" to listOf(
        P(K.Line, "M26 16H7M14.5 8.5L7 16l7.5 7.5"),
    ), // Quay lại
    "mail" to listOf(
        P(K.Shift, "M8 7h16a4 4 0 0 1 4 4v10a4 4 0 0 1 -4 4h-16a4 4 0 0 1 -4 -4v-10a4 4 0 0 1 4 -4z"),
        P(K.Line, "M8 7h16a4 4 0 0 1 4 4v10a4 4 0 0 1 -4 4h-16a4 4 0 0 1 -4 -4v-10a4 4 0 0 1 4 -4z"),
        P(K.AccentLine, "M5.5 10.5L16 18l10.5-7.5"),
    ), // Thư
    "camera_alt" to listOf(
        P(K.Shift, "M8 10h16a4 4 0 0 1 4 4v8a4 4 0 0 1 -4 4h-16a4 4 0 0 1 -4 -4v-8a4 4 0 0 1 4 -4z"),
        P(K.Line, "M8 10h16a4 4 0 0 1 4 4v8a4 4 0 0 1 -4 4h-16a4 4 0 0 1 -4 -4v-8a4 4 0 0 1 4 -4z"),
        P(K.Line, "M11 10l1.8-3.6a1.5 1.5 0 0 1 1.3-.9h3.8a1.5 1.5 0 0 1 1.3.9L21 10"),
        P(K.Accent, "M11.6 18a4.4 4.4 0 1 0 8.8 0a4.4 4.4 0 1 0 -8.8 0z"),
    ), // Máy ảnh
    "image" to listOf(
        P(K.Shift, "M8 5h16a4 4 0 0 1 4 4v14a4 4 0 0 1 -4 4h-16a4 4 0 0 1 -4 -4v-14a4 4 0 0 1 4 -4z"),
        P(K.Line, "M8 5h16a4 4 0 0 1 4 4v14a4 4 0 0 1 -4 4h-16a4 4 0 0 1 -4 -4v-14a4 4 0 0 1 4 -4z"),
        P(K.Accent, "M8.6 12a2.4 2.4 0 1 0 4.8 0a2.4 2.4 0 1 0 -4.8 0z"),
        P(K.AccentLine, "M4.5 23l7-7 5 5 4-4 7 7"),
    ), // Ảnh
    "qr_code_scanner" to listOf(
        P(K.Line, "M5 10V7.5A2.5 2.5 0 0 1 7.5 5H10M22 5h2.5A2.5 2.5 0 0 1 27 7.5V10M27 22v2.5a2.5 2.5 0 0 1-2.5 2.5H22M10 27H7.5A2.5 2.5 0 0 1 5 24.5V22"),
        P(K.Accent, "M11.5 10.5h2.5a1 1 0 0 1 1 1v2.5a1 1 0 0 1 -1 1h-2.5a1 1 0 0 1 -1 -1v-2.5a1 1 0 0 1 1 -1z"),
        P(K.Accent, "M18 10.5h2.5a1 1 0 0 1 1 1v2.5a1 1 0 0 1 -1 1h-2.5a1 1 0 0 1 -1 -1v-2.5a1 1 0 0 1 1 -1z"),
        P(K.Accent, "M11.5 17h2.5a1 1 0 0 1 1 1v2.5a1 1 0 0 1 -1 1h-2.5a1 1 0 0 1 -1 -1v-2.5a1 1 0 0 1 1 -1z"),
        P(K.Dot, "M17.900000000000002 19.3a1.4 1.4 0 1 0 2.8 0a1.4 1.4 0 1 0 -2.8 0z"),
    ), // Quét mã
    "backspace" to listOf(
        P(K.Shift, "M11 6.5h15a3 3 0 0 1 3 3v13a3 3 0 0 1-3 3H11L3 16z"),
        P(K.Line, "M11 6.5h15a3 3 0 0 1 3 3v13a3 3 0 0 1-3 3H11L3 16z"),
        P(K.AccentLine, "M15.5 12l8 8M23.5 12l-8 8"),
    ), // Xóa số
    "logout" to listOf(
        P(K.Line, "M13 5.5H8A2.5 2.5 0 0 0 5.5 8v16A2.5 2.5 0 0 0 8 26.5h5"),
        P(K.AccentLine, "M12 16h16M23 11l5 5-5 5"),
    ), // Đăng xuất
    "group_add" to listOf(
        P(K.Shift, "M7.5 11a4.5 4.5 0 1 0 9.0 0a4.5 4.5 0 1 0 -9.0 0z"),
        P(K.Line, "M7.5 11a4.5 4.5 0 1 0 9.0 0a4.5 4.5 0 1 0 -9.0 0z"),
        P(K.Line, "M3.5 26.5a8.5 8.5 0 0 1 17 0"),
        P(K.AccentLine, "M25 8v8M21 12h8"),
    ), // Thêm thành viên
    "trending_up" to listOf(
        P(K.AccentLine, "M4 22l8-8 5 5 11-11"),
        P(K.Line, "M21.5 8H28v6.5"),
    ), // Tăng
    "credit_card" to listOf(
        P(K.Shift, "M7 7h18a4 4 0 0 1 4 4v10a4 4 0 0 1 -4 4h-18a4 4 0 0 1 -4 -4v-10a4 4 0 0 1 4 -4z"),
        P(K.Line, "M7 7h18a4 4 0 0 1 4 4v10a4 4 0 0 1 -4 4h-18a4 4 0 0 1 -4 -4v-10a4 4 0 0 1 4 -4z"),
        P(K.AccentLine, "M3 13.5h26"),
        P(K.Accent, "M8.3 18.5h4.4a1.3 1.3 0 0 1 1.3 1.3v0.0a1.3 1.3 0 0 1 -1.3 1.3h-4.4a1.3 1.3 0 0 1 -1.3 -1.3v-0.0a1.3 1.3 0 0 1 1.3 -1.3z"),
    ), // Thẻ
    "more_horiz" to listOf(
        P(K.Dot, "M4.8 16a2.2 2.2 0 1 0 4.4 0a2.2 2.2 0 1 0 -4.4 0z"),
        P(K.Dot, "M13.8 16a2.2 2.2 0 1 0 4.4 0a2.2 2.2 0 1 0 -4.4 0z"),
        P(K.Dot, "M22.8 16a2.2 2.2 0 1 0 4.4 0a2.2 2.2 0 1 0 -4.4 0z"),
    ), // Thêm
    "fastfood" to listOf(
        P(K.Accent, "M5.5 14.5a10.5 8 0 0 1 21 0z"),
        P(K.Line, "M5.5 14.5h21"),
        P(K.Line, "M4 19h24"),
        P(K.Shift, "M6 23h20v.5a3.5 3.5 0 0 1-3.5 3.5h-13A3.5 3.5 0 0 1 6 23.5z"),
        P(K.Line, "M6 23h20v.5a3.5 3.5 0 0 1-3.5 3.5h-13A3.5 3.5 0 0 1 6 23.5z"),
    ), // Đồ ăn nhanh
    "local_cafe" to listOf(
        P(K.AccentLine, "M11 3.5v3M16 3.5v3"),
        P(K.Shift, "M6 11h16v8a7 7 0 0 1-7 7h-2a7 7 0 0 1-7-7z"),
        P(K.Line, "M6 11h16v8a7 7 0 0 1-7 7h-2a7 7 0 0 1-7-7z"),
        P(K.Line, "M22 13h2.5a3 3 0 0 1 0 6H21.5"),
    ), // Cà phê
    "bakery_dining" to listOf(
        P(K.Shift, "M6 24V15a7.5 7.5 0 0 1 7.5-7.5h5A7.5 7.5 0 0 1 26 15v9a2.5 2.5 0 0 1-2.5 2.5h-15A2.5 2.5 0 0 1 6 24z"),
        P(K.Line, "M6 24V15a7.5 7.5 0 0 1 7.5-7.5h5A7.5 7.5 0 0 1 26 15v9a2.5 2.5 0 0 1-2.5 2.5h-15A2.5 2.5 0 0 1 6 24z"),
        P(K.AccentLine, "M12 14l2.5 3M17 14l2.5 3"),
    ), // Bánh
    "local_bar" to listOf(
        P(K.Shift, "M5 6h22L16 17.5z"),
        P(K.Line, "M5 6h22L16 17.5z"),
        P(K.Line, "M16 17.5V27M11 27h10"),
        P(K.Accent, "M20.5 5a2 2 0 1 0 4 0a2 2 0 1 0 -4 0z"),
    ), // Đồ uống
    "checkroom" to listOf(
        P(K.Shift, "M11 5L4 9.5l3.5 5.5 2.5-1.5V27h12V13.5l2.5 1.5L28 9.5 21 5a5 5 0 0 1-10 0z"),
        P(K.Line, "M11 5L4 9.5l3.5 5.5 2.5-1.5V27h12V13.5l2.5 1.5L28 9.5 21 5a5 5 0 0 1-10 0z"),
        P(K.AccentLine, "M12.5 9c1 2.2 6 2.2 7 0"),
    ), // Quần áo
    "content_cut" to listOf(
        P(K.Shift, "M5.5 22.5a3.5 3.5 0 1 0 7.0 0a3.5 3.5 0 1 0 -7.0 0z"),
        P(K.Line, "M5.5 22.5a3.5 3.5 0 1 0 7.0 0a3.5 3.5 0 1 0 -7.0 0z"),
        P(K.Line, "M5.5 9.5a3.5 3.5 0 1 0 7.0 0a3.5 3.5 0 1 0 -7.0 0z"),
        P(K.AccentLine, "M11.7 11.7L27 24M11.7 20.3L27 8"),
    ), // Làm đẹp
    "water_drop" to listOf(
        P(K.Shift, "M16 4.5C11.5 10.5 7 14.5 7 19.5a9 9 0 0 0 18 0c0-5-4.5-9-9-15z"),
        P(K.Line, "M16 4.5C11.5 10.5 7 14.5 7 19.5a9 9 0 0 0 18 0c0-5-4.5-9-9-15z"),
        P(K.AccentLine, "M12 20.5a4.2 4.2 0 0 0 3.2 3.5"),
    ), // Nước
    "wifi" to listOf(
        P(K.AccentLine, "M2.5 12.5a19 19 0 0 1 27 0"),
        P(K.Line, "M7 17.5a12.5 12.5 0 0 1 18 0"),
        P(K.Line, "M11.5 22.2a6 6 0 0 1 9 0"),
        P(K.Accent, "M14 26.2a2 2 0 1 0 4 0a2 2 0 1 0 -4 0z"),
    ), // Wifi
    "build" to listOf(
        P(K.Shift, "M21.5 5a6.5 6.5 0 0 0-6.2 8.6L5.7 23.2a2.7 2.7 0 0 0 3.8 3.8l9.6-9.6A6.5 6.5 0 0 0 27 10.5l-3.6 3.6-3.8-.8-.8-3.8L22.4 6A6.5 6.5 0 0 0 21.5 5z"),
        P(K.Line, "M21.5 5a6.5 6.5 0 0 0-6.2 8.6L5.7 23.2a2.7 2.7 0 0 0 3.8 3.8l9.6-9.6A6.5 6.5 0 0 0 27 10.5l-3.6 3.6-3.8-.8-.8-3.8L22.4 6A6.5 6.5 0 0 0 21.5 5z"),
        P(K.Accent, "M6.799999999999999 24.8a1.4 1.4 0 1 0 2.8 0a1.4 1.4 0 1 0 -2.8 0z"),
    ), // Sửa chữa
    "two_wheeler" to listOf(
        P(K.Shift, "M2.5 21.5a4.5 4.5 0 1 0 9.0 0a4.5 4.5 0 1 0 -9.0 0z"),
        P(K.Line, "M2.5 21.5a4.5 4.5 0 1 0 9.0 0a4.5 4.5 0 1 0 -9.0 0z"),
        P(K.Line, "M20.5 21.5a4.5 4.5 0 1 0 9.0 0a4.5 4.5 0 1 0 -9.0 0z"),
        P(K.AccentLine, "M7 21.5L12.5 13H20l5 8.5"),
        P(K.Line, "M18.5 8.5h4l1.5 3"),
        P(K.Accent, "M11 13h8l-1.2 3.5h-6z"),
    ), // Xe máy
    "local_gas_station" to listOf(
        P(K.Shift, "M8.5 5h8.0a2.5 2.5 0 0 1 2.5 2.5v17.0a2.5 2.5 0 0 1 -2.5 2.5h-8.0a2.5 2.5 0 0 1 -2.5 -2.5v-17.0a2.5 2.5 0 0 1 2.5 -2.5z"),
        P(K.Line, "M8.5 5h8.0a2.5 2.5 0 0 1 2.5 2.5v17.0a2.5 2.5 0 0 1 -2.5 2.5h-8.0a2.5 2.5 0 0 1 -2.5 -2.5v-17.0a2.5 2.5 0 0 1 2.5 -2.5z"),
        P(K.Accent, "M10.5 9h4a1 1 0 0 1 1 1v2.5a1 1 0 0 1 -1 1h-4a1 1 0 0 1 -1 -1v-2.5a1 1 0 0 1 1 -1z"),
        P(K.Line, "M19 13h2.5a2.5 2.5 0 0 1 2.5 2.5V22a2 2 0 0 0 4 0V11l-4-4"),
        P(K.Line, "M4 27h17"),
    ), // Xăng
    "directions_bus" to listOf(
        P(K.Shift, "M10 4h12a4 4 0 0 1 4 4v12a4 4 0 0 1 -4 4h-12a4 4 0 0 1 -4 -4v-12a4 4 0 0 1 4 -4z"),
        P(K.Line, "M10 4h12a4 4 0 0 1 4 4v12a4 4 0 0 1 -4 4h-12a4 4 0 0 1 -4 -4v-12a4 4 0 0 1 4 -4z"),
        P(K.AccentLine, "M6 14h20"),
        P(K.Line, "M11 8.5h10"),
        P(K.Accent, "M9.7 19.5a1.8 1.8 0 1 0 3.6 0a1.8 1.8 0 1 0 -3.6 0z"),
        P(K.Accent, "M18.7 19.5a1.8 1.8 0 1 0 3.6 0a1.8 1.8 0 1 0 -3.6 0z"),
        P(K.Line, "M9 24v3M23 24v3"),
    ), // Xe buýt
    "directions_bike" to listOf(
        P(K.Shift, "M2.2 21a4.8 4.8 0 1 0 9.6 0a4.8 4.8 0 1 0 -9.6 0z"),
        P(K.Line, "M2.2 21a4.8 4.8 0 1 0 9.6 0a4.8 4.8 0 1 0 -9.6 0z"),
        P(K.Line, "M20.2 21a4.8 4.8 0 1 0 9.6 0a4.8 4.8 0 1 0 -9.6 0z"),
        P(K.AccentLine, "M7 21l5.5-9h9L25 21"),
        P(K.Line, "M16 21l-3.5-9"),
        P(K.Line, "M10.5 12h4"),
        P(K.Line, "M19.5 8H23"),
    ), // Xe đạp
    "flight" to listOf(
        P(K.Shift, "M16 3c1.3 0 2 1 2 2.5V12l10 6.5v2.5l-10-3v5.5l3 2.2V30l-5-1.5L11 30v-1.3l3-2.2V18l-10 3v-2.5L14 12V5.5C14 4 14.7 3 16 3z"),
        P(K.Line, "M16 3c1.3 0 2 1 2 2.5V12l10 6.5v2.5l-10-3v5.5l3 2.2V30l-5-1.5L11 30v-1.3l3-2.2V18l-10 3v-2.5L14 12V5.5C14 4 14.7 3 16 3z"),
    ), // Du lịch
    "sports_soccer" to listOf(
        P(K.Shift, "M4 16a12 12 0 1 0 24 0a12 12 0 1 0 -24 0z"),
        P(K.Line, "M4 16a12 12 0 1 0 24 0a12 12 0 1 0 -24 0z"),
        P(K.Accent, "M16 10.5l4.7 3.4-1.8 5.5h-5.8l-1.8-5.5z"),
        P(K.AccentLine, "M16 10.5V4.5M20.7 13.9l5.4-1.8M18.9 19.4l3.4 4.7M13.1 19.4l-3.4 4.7M11.3 13.9L5.9 12.1"),
    ), // Bóng đá
    "sports_basketball" to listOf(
        P(K.Shift, "M4 16a12 12 0 1 0 24 0a12 12 0 1 0 -24 0z"),
        P(K.Line, "M4 16a12 12 0 1 0 24 0a12 12 0 1 0 -24 0z"),
        P(K.AccentLine, "M4 16h24M16 4v24"),
        P(K.Line, "M7 7c4.5 3 4.5 15 0 18M25 7c-4.5 3-4.5 15 0 18"),
    ), // Bóng rổ
    "sports_tennis" to listOf(
        P(K.Shift, "M4 16a12 12 0 1 0 24 0a12 12 0 1 0 -24 0z"),
        P(K.Line, "M4 16a12 12 0 1 0 24 0a12 12 0 1 0 -24 0z"),
        P(K.AccentLine, "M5.5 9c5.5 3 5.5 11 0 14M26.5 9c-5.5 3-5.5 11 0 14"),
    ), // Tennis
    "fitness_center" to listOf(
        P(K.Shift, "M9.0 10h0.5a1.5 1.5 0 0 1 1.5 1.5v9.0a1.5 1.5 0 0 1 -1.5 1.5h-0.5a1.5 1.5 0 0 1 -1.5 -1.5v-9.0a1.5 1.5 0 0 1 1.5 -1.5z"),
        P(K.Line, "M4 13v6M8 10v12M24 10v12M28 13v6"),
        P(K.Line, "M9.0 10h0.5a1.5 1.5 0 0 1 1.5 1.5v9.0a1.5 1.5 0 0 1 -1.5 1.5h-0.5a1.5 1.5 0 0 1 -1.5 -1.5v-9.0a1.5 1.5 0 0 1 1.5 -1.5z"),
        P(K.AccentLine, "M11 16h10"),
    ), // Tập gym
    "pool" to listOf(
        P(K.Accent, "M18.4 8a2.6 2.6 0 1 0 5.2 0a2.6 2.6 0 1 0 -5.2 0z"),
        P(K.Line, "M7 17.5L15 11l5 3.5"),
        P(K.AccentLine, "M3 22c2.5 0 2.5 2 5 2s2.5-2 5-2 2.5 2 5 2 2.5-2 5-2 2.5 2 4 2"),
        P(K.Line, "M3 27.5c2.5 0 2.5 1.5 5 1.5s2.5-1.5 5-1.5 2.5 1.5 5 1.5 2.5-1.5 5-1.5"),
    ), // Bơi lội
    "sports_esports" to listOf(
        P(K.Shift, "M9 9h14a6 6 0 0 1 5.7 4.3l1.2 5.2a3.4 3.4 0 0 1-5.9 3L21 20H11l-3 1.5a3.4 3.4 0 0 1-5.9-3l1.2-5.2A6 6 0 0 1 9 9z"),
        P(K.Line, "M9 9h14a6 6 0 0 1 5.7 4.3l1.2 5.2a3.4 3.4 0 0 1-5.9 3L21 20H11l-3 1.5a3.4 3.4 0 0 1-5.9-3l1.2-5.2A6 6 0 0 1 9 9z"),
        P(K.AccentLine, "M9.5 13v5M7 15.5h5"),
        P(K.Accent, "M20.0 14.5a1.5 1.5 0 1 0 3.0 0a1.5 1.5 0 1 0 -3.0 0z"),
        P(K.Accent, "M22.5 17.5a1.5 1.5 0 1 0 3.0 0a1.5 1.5 0 1 0 -3.0 0z"),
    ), // Game
    "movie" to listOf(
        P(K.Shift, "M7 8h18a3 3 0 0 1 3 3v13a3 3 0 0 1 -3 3h-18a3 3 0 0 1 -3 -3v-13a3 3 0 0 1 3 -3z"),
        P(K.Line, "M7 8h18a3 3 0 0 1 3 3v13a3 3 0 0 1 -3 3h-18a3 3 0 0 1 -3 -3v-13a3 3 0 0 1 3 -3z"),
        P(K.AccentLine, "M4 14h24"),
        P(K.Line, "M10 8l-3 6M16 8l-3 6M22 8l-3 6"),
    ), // Phim
    "music_note" to listOf(
        P(K.Line, "M12 22V7l13-3v15"),
        P(K.Shift, "M4.9 23a3.6 3.6 0 1 0 7.2 0a3.6 3.6 0 1 0 -7.2 0z"),
        P(K.Accent, "M4.9 23a3.6 3.6 0 1 0 7.2 0a3.6 3.6 0 1 0 -7.2 0z"),
        P(K.Accent, "M17.9 20a3.6 3.6 0 1 0 7.2 0a3.6 3.6 0 1 0 -7.2 0z"),
    ), // Âm nhạc
    "smartphone" to listOf(
        P(K.Shift, "M12 3h8a4 4 0 0 1 4 4v18a4 4 0 0 1 -4 4h-8a4 4 0 0 1 -4 -4v-18a4 4 0 0 1 4 -4z"),
        P(K.Line, "M12 3h8a4 4 0 0 1 4 4v18a4 4 0 0 1 -4 4h-8a4 4 0 0 1 -4 -4v-18a4 4 0 0 1 4 -4z"),
        P(K.Line, "M14 7h4"),
        P(K.AccentLine, "M13.5 24.5h5"),
    ), // Điện thoại
    "laptop_mac" to listOf(
        P(K.Shift, "M8.5 6h15.0a2.5 2.5 0 0 1 2.5 2.5v9.0a2.5 2.5 0 0 1 -2.5 2.5h-15.0a2.5 2.5 0 0 1 -2.5 -2.5v-9.0a2.5 2.5 0 0 1 2.5 -2.5z"),
        P(K.Line, "M8.5 6h15.0a2.5 2.5 0 0 1 2.5 2.5v9.0a2.5 2.5 0 0 1 -2.5 2.5h-15.0a2.5 2.5 0 0 1 -2.5 -2.5v-9.0a2.5 2.5 0 0 1 2.5 -2.5z"),
        P(K.Line, "M3 24h26l-1.5 2.5a2 2 0 0 1-1.7 1H6.2a2 2 0 0 1-1.7-1z"),
    ), // Laptop
    "favorite" to listOf(
        P(K.Shift, "M16 27C6 21 4 15.5 5 12c1.2-4.5 7-6 11-1.6 4-4.4 9.8-2.9 11 1.6 1 3.5-1 9-11 15z"),
        P(K.Line, "M16 27C6 21 4 15.5 5 12c1.2-4.5 7-6 11-1.6 4-4.4 9.8-2.9 11 1.6 1 3.5-1 9-11 15z"),
        P(K.AccentLine, "M10 12.5a4 4 0 0 1 3-2"),
    ), // Tình cảm
    "family_restroom" to listOf(
        P(K.Shift, "M6.6 8a3.4 3.4 0 1 0 6.8 0a3.4 3.4 0 1 0 -6.8 0z"),
        P(K.Line, "M6.6 8a3.4 3.4 0 1 0 6.8 0a3.4 3.4 0 1 0 -6.8 0z"),
        P(K.Line, "M4 27v-9a6 6 0 0 1 12 0v9"),
        P(K.Accent, "M20.4 13a2.6 2.6 0 1 0 5.2 0a2.6 2.6 0 1 0 -5.2 0z"),
        P(K.AccentLine, "M18.5 27v-5.5a4.5 4.5 0 0 1 9 0V27"),
    ), // Gia đình
    "child_friendly" to listOf(
        P(K.Shift, "M6 17a10 10 0 1 0 20 0a10 10 0 1 0 -20 0z"),
        P(K.Line, "M6 17a10 10 0 1 0 20 0a10 10 0 1 0 -20 0z"),
        P(K.AccentLine, "M13 20.5a4 4 0 0 0 6 0"),
        P(K.Dot, "M11.3 15a1.2 1.2 0 1 0 2.4 0a1.2 1.2 0 1 0 -2.4 0z"),
        P(K.Dot, "M18.3 15a1.2 1.2 0 1 0 2.4 0a1.2 1.2 0 1 0 -2.4 0z"),
        P(K.AccentLine, "M16 7c0-2 2-3 3.5-2"),
    ), // Em bé
    "cake" to listOf(
        P(K.Shift, "M8 15h16a3 3 0 0 1 3 3v6a3 3 0 0 1 -3 3h-16a3 3 0 0 1 -3 -3v-6a3 3 0 0 1 3 -3z"),
        P(K.Line, "M8 15h16a3 3 0 0 1 3 3v6a3 3 0 0 1 -3 3h-16a3 3 0 0 1 -3 -3v-6a3 3 0 0 1 3 -3z"),
        P(K.AccentLine, "M5 21c2.8 2 4.5-2 7 0s4.5 2 7 0 4.5 2 8 0"),
        P(K.Line, "M16 15v-4"),
        P(K.Accent, "M16 4c2 2.5 2 4.5 0 6.5-2-2-2-4 0-6.5z"),
    ), // Sinh nhật
    "volunteer_activism" to listOf(
        P(K.Accent, "M16 5.5c-2-2.6-6-1.4-6 1.7 0 2.7 3.5 4.7 6 6.5 2.5-1.8 6-3.8 6-6.5 0-3.1-4-4.3-6-1.7z"),
        P(K.Line, "M3 19.5h5V28H3z"),
        P(K.Line, "M8 21.5l5-1h7.5a2 2 0 0 1 0 4H15"),
        P(K.Line, "M8 25l6 2h7.5L29 22"),
    ), // Từ thiện
    "pets" to listOf(
        P(K.Accent, "M5.7 13a2.8 2.8 0 1 0 5.6 0a2.8 2.8 0 1 0 -5.6 0z"),
        P(K.Accent, "M11.2 8a2.8 2.8 0 1 0 5.6 0a2.8 2.8 0 1 0 -5.6 0z"),
        P(K.Accent, "M17.7 8a2.8 2.8 0 1 0 5.6 0a2.8 2.8 0 1 0 -5.6 0z"),
        P(K.Accent, "M23.2 13a2.8 2.8 0 1 0 5.6 0a2.8 2.8 0 1 0 -5.6 0z"),
        P(K.Shift, "M16 15c-4 0-7.5 5-7.5 8.2 0 2.3 1.8 3.5 4 3.5 1.4 0 2.4-.7 3.5-.7s2.1.7 3.5.7c2.2 0 4-1.2 4-3.5C23.5 20 20 15 16 15z"),
        P(K.Line, "M16 15c-4 0-7.5 5-7.5 8.2 0 2.3 1.8 3.5 4 3.5 1.4 0 2.4-.7 3.5-.7s2.1.7 3.5.7c2.2 0 4-1.2 4-3.5C23.5 20 20 15 16 15z"),
    ), // Thú cưng
    "lightbulb" to listOf(
        P(K.Shift, "M16 4.5a8 8 0 0 0-4.5 14.6V22h9v-2.9A8 8 0 0 0 16 4.5z"),
        P(K.Line, "M16 4.5a8 8 0 0 0-4.5 14.6V22h9v-2.9A8 8 0 0 0 16 4.5z"),
        P(K.Line, "M12 26h8"),
        P(K.AccentLine, "M13 22.5h6"),
    ), // Ý tưởng
    "flash_on" to listOf(
        P(K.Shift, "M18 3L8 17.5h7L13.5 29 24 14h-7z"),
        P(K.Line, "M18 3L8 17.5h7L13.5 29 24 14h-7z"),
    ), // Điện
)

/** Khóa icon bản C cho một ImageVector Material đang dùng trong app; null nếu bộ mới chưa có. */
fun brandKeyOf(icon: ImageVector): String? = when (icon) {
    Icons.Rounded.Restaurant -> "restaurant"
    Icons.Rounded.DirectionsCar -> "directions_car"
    Icons.Rounded.ShoppingBag -> "shopping_bag"
    Icons.Rounded.Bolt -> "bolt"
    Icons.Rounded.LocalHospital -> "local_hospital"
    Icons.Rounded.MenuBook, Icons.AutoMirrored.Rounded.MenuBook -> "menu_book"
    Icons.Rounded.Payments -> "payments"
    Icons.Rounded.CardGiftcard -> "card_giftcard"
    Icons.Rounded.SwapHoriz -> "swap_horiz"
    Icons.Rounded.AccountBalance -> "account_balance"
    Icons.Rounded.AccountBalanceWallet -> "account_balance_wallet"
    Icons.Rounded.Category -> "category"
    Icons.Rounded.Savings -> "savings"
    Icons.Rounded.Flag -> "flag"
    Icons.Rounded.Lock -> "lock"
    Icons.Rounded.DarkMode -> "dark_mode"
    Icons.Rounded.Fingerprint -> "fingerprint"
    Icons.Rounded.Repeat -> "repeat"
    Icons.Rounded.Groups, Icons.Rounded.Group -> "group"
    Icons.Rounded.DocumentScanner -> "document_scanner"
    Icons.Rounded.BarChart -> "bar_chart"
    Icons.Rounded.Notifications -> "notifications"
    Icons.Rounded.Settings -> "settings"
    Icons.Rounded.Home -> "home"
    Icons.AutoMirrored.Rounded.ShowChart -> "report"
    Icons.AutoMirrored.Rounded.ReceiptLong, Icons.Rounded.Receipt -> "receipt_long"
    Icons.Rounded.Person -> "person"
    Icons.Rounded.Search -> "search"
    Icons.Rounded.Visibility -> "visibility"
    Icons.Rounded.VisibilityOff -> "visibility_off"
    Icons.Rounded.Add -> "add"
    Icons.Rounded.Close -> "close"
    Icons.Rounded.Check -> "check"
    Icons.Rounded.Delete -> "delete"
    Icons.Rounded.Edit -> "edit"
    Icons.Rounded.EditNote -> "edit_note"
    Icons.Rounded.CalendarMonth -> "calendar_month"
    Icons.Rounded.NorthEast -> "north_east"
    Icons.Rounded.SouthWest -> "south_west"
    Icons.Rounded.CloudUpload -> "cloud_upload"
    Icons.Rounded.CloudDownload -> "cloud_download"
    Icons.Rounded.CloudDone -> "cloud_done"
    Icons.Rounded.Download -> "download"
    Icons.Rounded.Info -> "info"
    Icons.Rounded.Warning -> "warning"
    Icons.Rounded.ChevronRight, Icons.AutoMirrored.Rounded.KeyboardArrowRight -> "chevron_right"
    Icons.AutoMirrored.Rounded.KeyboardArrowLeft -> "chevron_left"
    Icons.AutoMirrored.Rounded.ArrowBack -> "arrow_back"
    Icons.Rounded.Mail -> "mail"
    Icons.Rounded.CameraAlt -> "camera_alt"
    Icons.Rounded.Image -> "image"
    Icons.Rounded.QrCodeScanner -> "qr_code_scanner"
    Icons.AutoMirrored.Rounded.Backspace -> "backspace"
    Icons.AutoMirrored.Rounded.Logout -> "logout"
    Icons.Rounded.GroupAdd -> "group_add"
    Icons.Rounded.TrendingUp -> "trending_up"
    Icons.Rounded.CreditCard -> "credit_card"
    Icons.Rounded.MoreHoriz -> "more_horiz"
    Icons.Rounded.Fastfood -> "fastfood"
    Icons.Rounded.LocalCafe -> "local_cafe"
    Icons.Rounded.BakeryDining -> "bakery_dining"
    Icons.Rounded.LocalBar -> "local_bar"
    Icons.Rounded.Checkroom -> "checkroom"
    Icons.Rounded.ContentCut -> "content_cut"
    Icons.Rounded.WaterDrop -> "water_drop"
    Icons.Rounded.Wifi -> "wifi"
    Icons.Rounded.Build -> "build"
    Icons.Rounded.TwoWheeler -> "two_wheeler"
    Icons.Rounded.LocalGasStation -> "local_gas_station"
    Icons.Rounded.DirectionsBus -> "directions_bus"
    Icons.Rounded.DirectionsBike -> "directions_bike"
    Icons.Rounded.Flight -> "flight"
    Icons.Rounded.SportsSoccer -> "sports_soccer"
    Icons.Rounded.SportsBasketball -> "sports_basketball"
    Icons.Rounded.SportsTennis -> "sports_tennis"
    Icons.Rounded.FitnessCenter -> "fitness_center"
    Icons.Rounded.Pool -> "pool"
    Icons.Rounded.SportsEsports -> "sports_esports"
    Icons.Rounded.Movie -> "movie"
    Icons.Rounded.MusicNote -> "music_note"
    Icons.Rounded.Smartphone -> "smartphone"
    Icons.Rounded.LaptopMac -> "laptop_mac"
    Icons.Rounded.Favorite -> "favorite"
    Icons.Rounded.FamilyRestroom -> "family_restroom"
    Icons.Rounded.ChildFriendly -> "child_friendly"
    Icons.Rounded.Cake -> "cake"
    Icons.Rounded.VolunteerActivism -> "volunteer_activism"
    Icons.Rounded.Pets -> "pets"
    Icons.Rounded.Lightbulb -> "lightbulb"
    Icons.Rounded.FlashOn -> "flash_on"
    else -> null
}

/**
 * Icon nét bản C trên lưới 32: nét xanh đậm, mảng nhấn màu primary, lớp nhạt lệch xuống phải.
 * Mọi màu lấy từ theme nên tự đổi theo chế độ sáng/tối.
 */
@Composable
fun BrandIcon(key: String, size: Dp = 24.dp, tone: IconTone? = null, modifier: Modifier = Modifier) {
    val shapes = SHAPES[key] ?: return
    val c = AppTheme.colors
    // Không chỉ định tông thì icon có ý nghĩa (xóa, thêm, thu, chi) tự lấy màu đỏ/xanh lá, còn lại xanh dương.
    val tone = tone ?: semanticTone(key) ?: IconTone.Brand
    val ink: Color
    val accent: Color
    val shift: Color
    val shifted: Boolean
    when (tone) {
        IconTone.Brand -> {
            ink = c.onDeep; accent = c.primary
            shift = lerp(c.primaryDeep, c.secondary, if (c.isDark) 0.25f else 0.45f); shifted = true
        }
        IconTone.Muted -> {
            ink = c.textMuted; accent = c.textMuted.copy(alpha = 0.75f); shift = c.containerHigh; shifted = false
        }
        IconTone.OnHero -> {
            ink = c.onHero; accent = c.onHero.copy(alpha = 0.8f); shift = c.onHero.copy(alpha = 0.22f); shifted = false
        }
        IconTone.Danger -> {
            ink = c.expense; accent = c.expense
            shift = lerp(c.errorContainer, c.expense, if (c.isDark) 0.35f else 0.25f); shifted = true
        }
        IconTone.Success -> {
            ink = c.income; accent = c.income
            shift = lerp(c.incomeContainer, c.income, if (c.isDark) 0.35f else 0.25f); shifted = true
        }
    }
    Canvas(modifier.size(size)) {
        scale(this.size.width / 32f, pivot = Offset.Zero) {
            val line = Stroke(2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            for (p in shapes) when (p.kind) {
                K.Shift -> translate(if (shifted) 1.8f else 0f, if (shifted) 1.8f else 0f) { drawPath(p.path, shift) }
                K.Line -> drawPath(p.path, ink, style = line)
                K.Thick -> drawPath(p.path, ink, style = Stroke(4.6f, cap = StrokeCap.Round))
                K.AccentLine -> drawPath(p.path, accent, style = line)
                K.Accent -> drawPath(p.path, accent)
                K.Dot -> drawPath(p.path, ink)
            }
        }
    }
}

/** Ô tròn chứa icon bản C (icon chiếm 56% ô); nền đỏ/xanh lá nhạt cho icon có ý nghĩa, còn lại primaryDeep. */
@Composable
fun IconTile(key: String, size: Dp = 40.dp, modifier: Modifier = Modifier) {
    Box(modifier.size(size).clip(CircleShape).background(iconContainer(key)), contentAlignment = Alignment.Center) {
        BrandIcon(key, size * 0.56f)
    }
}
