package com.example.myapp.ui.screens

import com.example.myapp.ui.selectColor
import com.example.myapp.ui.animatedRatio
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyColumn
import com.example.myapp.ui.EnterMotion
import androidx.compose.runtime.key
import androidx.compose.foundation.layout.IntrinsicSize
import android.content.Intent
import android.widget.Toast
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Download
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import com.example.myapp.domain.ExportFormat
import com.example.myapp.domain.ExportReport
import com.example.myapp.ui.IncomeExpenseChart
import com.example.myapp.ui.PillToggle
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.myapp.ui.PastelBadge
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import com.example.myapp.ui.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationBarItem
import androidx.compose.ui.unit.Density
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import com.example.myapp.data.Settings
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapp.ui.navigation.LocalNav
import com.example.myapp.ui.navigation.Route
import com.example.myapp.ui.viewmodel.appViewModel
import com.example.myapp.domain.BudgetStatus
import com.example.myapp.domain.Catalog
import com.example.myapp.ui.icon
import com.example.myapp.ui.toneColors
import com.example.myapp.ui.viewmodel.OverviewViewModel
import com.example.myapp.ui.viewmodel.ReportViewModel
import com.example.myapp.ui.viewmodel.TransactionsViewModel
import com.example.myapp.ui.viewmodel.AccountViewModel
import com.example.myapp.data.TxType
import com.example.myapp.data.Txn
import com.example.myapp.data.vnd
import com.example.myapp.data.vndSigned
import com.example.myapp.ui.AppButton
import com.example.myapp.ui.AppCard
import com.example.myapp.ui.AppChip
import com.example.myapp.ui.AppIconButton
import com.example.myapp.ui.AppProgress
import com.example.myapp.ui.BtnStyle
import com.example.myapp.ui.HeroStat
import com.example.myapp.ui.IconBadge
import com.example.myapp.ui.ListRow
import com.example.myapp.ui.SectionHeader
import com.example.myapp.ui.DayPickerDialog
import com.example.myapp.ui.Segmented
import com.example.myapp.ui.Tone
import com.example.myapp.ui.TopBar
import com.example.myapp.ui.TxnRow
import com.example.myapp.ui.theme.AppTheme
import com.example.myapp.ui.theme.AppType
import com.example.myapp.domain.FinanceData
import com.example.myapp.domain.FinanceDate
import com.example.myapp.ui.rememberToday
import androidx.compose.runtime.remember
import com.example.myapp.domain.ReportPeriod
import kotlin.math.abs
import com.example.myapp.domain.BudgetLevel
import com.example.myapp.ui.BrandIcon
import com.example.myapp.ui.brandKeyOf
import com.example.myapp.ui.iconContainer
import com.example.myapp.ui.IconTone

private data class NavTab(val label: String, val icon: ImageVector, val selectedIcon: ImageVector, val brandKey: String)

private val tabs = listOf(
    NavTab("Tổng quan", Icons.Outlined.Home, Icons.Rounded.Home, "home"),
    NavTab("Báo cáo", Icons.Outlined.BarChart, Icons.Rounded.BarChart, "report"),
    NavTab("Giao dịch", Icons.AutoMirrored.Rounded.ReceiptLong, Icons.AutoMirrored.Rounded.ReceiptLong, "receipt_long"),
    NavTab("Nhóm", Icons.Outlined.Group, Icons.Rounded.Group, "group_nav"),
    NavTab("Tài khoản", Icons.Outlined.Person, Icons.Rounded.Person, "person"),
)

@Composable
fun MainScreen(display: Settings) {
    val c = AppTheme.colors
    val nav = LocalNav.current
    val transactions = appViewModel { TransactionsViewModel(finance) }
    fun openTransactions(search: Boolean) {
        transactions.showAll(search)
        nav.tab = 2
    }
    val wide = com.example.myapp.ui.isWideScreen()
    val body: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit = {
        key(nav.tab) {
            EnterMotion(0, 150) {
                when (nav.tab) {
                    0 -> OverviewScreen(display.hideBalance, ::openTransactions)
                    1 -> ReportScreen { openTransactions(search = false) }
                    2 -> TransactionsScreen(transactions)
                    3 -> GroupsScreen()
                    else -> AccountScreen(display.darkMode, display.hideBalance)
                }
            }
        }
    }
    @Composable
    fun tabLabel(text: String) {
        val d = LocalDensity.current
        // Màn càng hẹp thì mỗi mục càng ít chỗ: hạ trần phóng chữ để nhãn dài nhất ("Tổng quan") không bị cắt
        val maxScale = ((LocalWindowInfo.current.containerDpSize.width.value - 32) / 5f / 57f).coerceIn(1f, 1.3f)
        CompositionLocalProvider(LocalDensity provides Density(d.density, fontScale = minOf(d.fontScale, maxScale))) {
            Text(text, style = AppType.labelMedium.copy(fontSize = 11.sp, letterSpacing = 0.sp), maxLines = 1, softWrap = false)
        }
    }
    if (wide) {
        // Màn rộng: thanh điều hướng dọc bên trái, nội dung giữ bề rộng đọc được ở giữa phần còn lại.
        val tint = with(LocalDensity.current) { 360.dp.toPx() }
        Row(
            Modifier.fillMaxSize().background(
                if (nav.tab == 0) Brush.verticalGradient(listOf(c.primaryDeep, c.bg), startY = 0f, endY = tint)
                else Brush.verticalGradient(listOf(c.bg, c.bg))
            )
        ) {
            // Màn thấp (điện thoại nằm ngang): bỏ nhãn dưới icon cho vừa 5 tab; nhãn vẫn đọc được qua trợ năng.
            // Cột cuộn được để dù màn rất thấp vẫn chạm tới đủ tab.
            val shortScreen = LocalWindowInfo.current.containerDpSize.height < 480.dp
            Box(Modifier.width(80.dp).fillMaxHeight().background(c.card), contentAlignment = Alignment.Center) {
                Column(Modifier.verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                    tabs.indices.forEach { i ->
                        val t = tabs[i]
                        val on = nav.tab == i
                        NavigationRailItem(
                            selected = on,
                            onClick = { nav.tab = i },
                            icon = {
                                BrandIcon(
                                    t.brandKey, Modifier.semantics { contentDescription = t.label },
                                    26.dp, if (on) IconTone.Brand else IconTone.Muted,
                                )
                            },
                            label = if (shortScreen) null else ({ tabLabel(t.label) }),
                            alwaysShowLabel = !shortScreen,
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = c.primary, selectedTextColor = c.primary, indicatorColor = Color.Transparent,
                                unselectedIconColor = c.textMuted, unselectedTextColor = c.textMuted,
                            ),
                        )
                    }
                }
            }
            Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
                Box(Modifier.widthIn(max = com.example.myapp.ui.CONTENT_MAX_WIDTH).fillMaxSize()) { body() }
            }
        }
        return
    }
    Column(Modifier.fillMaxSize().background(c.bg)) {
        Box(Modifier.weight(1f)) { body() }
        NavigationBar(containerColor = c.card, tonalElevation = 0.dp) {
            @Composable
            fun item(i: Int) {
                val t = tabs[i]
                val on = nav.tab == i
                NavigationBarItem(
                    selected = on,
                    onClick = { nav.tab = i },
                    icon = { BrandIcon(t.brandKey, size = 26.dp, tone = if (on) IconTone.Brand else IconTone.Muted) },
                    label = { tabLabel(t.label) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = c.primary, selectedTextColor = c.primary, indicatorColor = Color.Transparent,
                        unselectedIconColor = c.textMuted, unselectedTextColor = c.textMuted,
                    ),
                )
            }
            tabs.indices.forEach { item(it) }
        }
    }
}

// ---------------- S06 Tổng quan ----------------
@Composable
fun OverviewScreen(hide: Boolean, openTransactions: (Boolean) -> Unit) {
    val c = AppTheme.colors
    val nav = LocalNav.current
    val vm = appViewModel { OverviewViewModel(finance, auth, settings) }
    val data by vm.data.collectAsStateWithLifecycle()
    val writes = financeWrites()
    val today = rememberToday()
    val currentMonth = FinanceDate.month(today)
    val monthData = remember(data, today) { data.forMonth(today) }
    val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
    val greeting = when (hour) { in 5..10 -> "Chào buổi sáng"; in 11..13 -> "Chào buổi trưa"; in 14..17 -> "Chào buổi chiều"; else -> "Chào buổi tối" }
    val budgets = remember(monthData) { monthData.budgetStatuses() }
    val recent = remember(data) { data.latest(3) }
    // Phần đầu nền xanh rất nhạt, nhạt dần về màu nền; nền đứng yên, nội dung cuộn trên nó.
    val tintHeight = with(LocalDensity.current) { 360.dp.toPx() }
    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(c.primaryDeep, c.bg), startY = 0f, endY = tintHeight)
        )
    ) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 8.dp, bottom = 24.dp),
        ) {
            val pad = Modifier.padding(horizontal = 16.dp)
            // Ảnh đại diện, lời chào và lối tắt tìm kiếm giao dịch.
            Row(pad.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(48.dp).clip(CircleShape).background(c.card), contentAlignment = Alignment.Center) {
                    Text(vm.userName.take(1).uppercase(), style = AppType.titleCard, color = c.onDeep)
                }
                Column(Modifier.weight(1f).padding(start = 4.dp)) {
                    Text(greeting, style = AppType.label, color = c.textMuted)
                    Text(vm.userName, style = AppType.titleScreen, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                AppIconButton(Icons.Rounded.Search, "Tìm giao dịch", { openTransactions(true) }, tint = c.text, filled = true)
            }
            Spacer(Modifier.height(12.dp))
            // Số dư: chữ tối to đậm trên nền nhạt, nút mắt màu xanh để luôn nhìn thấy
            Column(pad) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val label = if (!hide && data.totalBalance < 0) "Thâm hụt" else "Tổng số dư"
                    Text("$label · ${data.wallets.size} ví", style = AppType.labelLarge, color = c.textMuted)
                    Box(
                        Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button) {
                            writes.submit { vm.toggleHideBalance() }
                        },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (hide) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            if (hide) "Hiện số dư" else "Ẩn số dư",
                            tint = c.primary, modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Text(
                    if (hide) "••••••••" else data.totalBalance.vnd(),
                    style = AppType.amountL, color = if (!hide && data.totalBalance < 0) c.expense else c.text, maxLines = 1,
                )
            }
            Spacer(Modifier.height(16.dp))
            // Thu / chi tháng: hai ô trắng, chỉ số tiền mang màu
            Row(pad.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MonthStat("Thu tháng $currentMonth", if (hide) "••••" else monthData.monthIncome.vndSigned(true), if (hide) c.text else c.income, Modifier.weight(1f))
                MonthStat("Chi tháng $currentMonth", if (hide) "••••" else monthData.monthExpense.vndSigned(false), if (hide) c.text else c.expense, Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
            // Ba nút nền trắng; chỉ mũi tên và chữ mang màu: chi đỏ, thu xanh lá, chuyển xanh dương
            Row(pad.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuickPill(Icons.Rounded.NorthEast, "Thêm chi", c.expense, Modifier.weight(1f).fillMaxHeight()) { nav.push(Route.AddTxn(TxType.EXPENSE)) }
                QuickPill(Icons.Rounded.SouthWest, "Thêm thu", c.income, Modifier.weight(1f).fillMaxHeight()) { nav.push(Route.AddTxn(TxType.INCOME)) }
                QuickPill(Icons.Rounded.SwapHoriz, "Chuyển ví", c.primary, Modifier.weight(1f).fillMaxHeight()) { nav.push(Route.AddTxn(TxType.TRANSFER)) }
            }
            Spacer(Modifier.height(12.dp))
            // Tiện ích: 6 ô, 3 cột trong một thẻ trắng (Báo cáo, Giao dịch đã có ở thanh dưới)
            Column(pad) {
                SectionHeader("Tiện ích")
                val items = listOf(
                    Triple(Icons.Rounded.AccountBalanceWallet, "Ví") { nav.push(Route.Wallets) },
                    Triple(Icons.Rounded.Savings, "Ngân sách") { nav.push(Route.Plan()) },
                    Triple(Icons.Rounded.Flag, "Tiết kiệm") { nav.push(Route.Plan(showGoals = true)) },
                    Triple(Icons.Rounded.Groups, "Chia nhóm") { nav.tab = 3 },
                    Triple(Icons.Rounded.Category, "Danh mục") { nav.push(Route.Categories) },
                    Triple(Icons.Rounded.Lock, "Bảo mật") { nav.push(Route.Security) },
                )
                AppCard(padding = 12.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items.chunked(3).forEach { row ->
                            Row(Modifier.fillMaxWidth()) {
                                row.forEach { (icon, label, go) -> ServiceItem(icon, label, Modifier.weight(1f), go) }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            // Ngân sách: chưa có thì nhắc và mời đặt ngay
            Column(pad) {
                if (budgets.isEmpty()) {
                    SectionHeader("Ngân sách tháng $currentMonth")
                    EmptyHint(
                        Icons.Rounded.Savings,
                        "Chưa đặt ngân sách tháng này",
                        "Đặt hạn mức cho từng danh mục để app nhắc khi sắp tiêu quá tay.",
                        "Đặt ngân sách", BtnStyle.Primary,
                    ) { nav.push(Route.Plan()) }
                } else {
                    SectionHeader("Ngân sách tháng $currentMonth", "Xem tất cả") { nav.push(Route.Plan()) }
                    AppCard {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            for (status in budgets) BudgetRow(status, hide)
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            // Giao dịch gần đây: chưa có thì mời ghi khoản chi đầu tiên
            Column(pad) {
                if (recent.isEmpty()) {
                    SectionHeader("Giao dịch gần đây")
                    EmptyHint(
                        Icons.AutoMirrored.Rounded.ReceiptLong,
                        "Chưa có giao dịch nào",
                        "Ghi khoản chi đầu tiên, số dư và báo cáo sẽ tự cập nhật.",
                        "Ghi khoản chi", BtnStyle.Secondary,
                    ) { nav.push(Route.AddTxn(TxType.EXPENSE)) }
                } else {
                    SectionHeader("Giao dịch gần đây", "Xem tất cả") { openTransactions(false) }
                    AppCard(padding = 0.dp) {
                        Spacer(Modifier.height(4.dp))
                        recent.forEach { TxnRow(it, data.wallets, data.effectiveCategories, hide) }
                        Spacer(Modifier.height(4.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthStat(label: String, value: String, valueColor: Color, modifier: Modifier) {
    val c = AppTheme.colors
    Column(modifier.clip(RoundedCornerShape(18.dp)).background(c.card).padding(horizontal = 14.dp, vertical = 12.dp)) {
        Text(label, style = AppType.caption, color = c.textMuted, maxLines = 1)
        Text(value, style = AppType.bodyBold, color = valueColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun QuickPill(icon: ImageVector, label: String, color: Color, modifier: Modifier, onClick: () -> Unit) {
    val c = AppTheme.colors
    // Icon trên, chữ dưới: chữ được dùng cả bề ngang nên không bị cắt trên màn hẹp hoặc khi phóng to cỡ chữ
    Column(
        modifier.heightIn(min = 72.dp).clip(RoundedCornerShape(22.dp)).background(c.card).clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, null, tint = color, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(4.dp))
        Text(label, style = AppType.labelLarge, color = color, textAlign = TextAlign.Center)
    }
}

@Composable
private fun EmptyHint(icon: ImageVector, title: String, body: String, action: String, style: BtnStyle, onAction: () -> Unit) {
    val c = AppTheme.colors
    AppCard {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, null, tint = c.primary, modifier = Modifier.size(28.dp))
            Text(title, style = AppType.bodyBold, color = c.text, textAlign = TextAlign.Center)
            Text(body, style = AppType.body, color = c.textMuted, textAlign = TextAlign.Center)
            Spacer(Modifier.height(4.dp))
            AppButton(action, onAction, Modifier.widthIn(max = 240.dp), style = style)
        }
    }
}

@Composable
private fun ServiceItem(icon: ImageVector, label: String, modifier: Modifier, onClick: () -> Unit) {
    val c = AppTheme.colors
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).clickable(role = Role.Button, onClick = onClick).padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Icon phẳng, không ô tròn nền: để nét icon tự đứng, hàng tiện ích nhẹ hẳn đi.
        Icon(icon, null, modifier = Modifier.size(28.dp), tint = c.primary)
        Text(label, style = AppType.labelMedium, color = c.text, textAlign = TextAlign.Center, maxLines = 2)
    }
}

@Composable
fun BudgetRow(budget: BudgetStatus, hide: Boolean = false) {
    val c = AppTheme.colors
    val (cat, limit, used) = budget
    val ratio = budget.ratio

    val (tone, statusColor, status) = when (budget.level) {
        BudgetLevel.NORMAL -> Triple(
            Tone.Info,
            c.textMuted,
            "Còn ${budget.remaining.vnd()}"
        )

        BudgetLevel.WARNING -> Triple(
            Tone.Warning,
            c.warningBar,
            "Đã dùng ${budget.percentage}%"
        )

        BudgetLevel.REACHED -> Triple(
            Tone.Warning,
            c.warningBar,
            "Đã hết hạn mức"
        )

        BudgetLevel.EXCEEDED -> Triple(
            Tone.Expense,
            c.expense,
            "Vượt ${budget.exceededAmount.vnd()}"
        )
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            // Icon danh mục nét phẳng một màu, cùng kiểu với tiện ích
            Icon(cat.icon, null, tint = c.primary, modifier = Modifier.size(24.dp))
            Column(Modifier.weight(1f)) {
                Text(cat.name, style = AppType.bodyBold, color = c.text)
                Text(if (hide) "••••" else "${used.vnd().removeSuffix(" đ")} / ${limit.vnd()}", style = AppType.label, color = c.textMuted, maxLines = 1)
            }
            if (!hide) Text(status, style = AppType.labelMedium, color = statusColor)
        }
        if (!hide) AppProgress(ratio)
    }
}

// ---------------- S07 Báo cáo ----------------
@Composable
fun ReportScreen(onShowAll: () -> Unit) {
    val c = AppTheme.colors
    val context = LocalContext.current
    val vm = appViewModel { ReportViewModel(finance, financeExporter) }
    val data by vm.data.collectAsStateWithLifecycle()
    val today = rememberToday()
    val range = remember(today, vm.period, vm.offset) { vm.getRange(today) }
    val reportData = remember(data, range) { vm.getReportData(data, range) }
    val reportTitle = vm.getTitle(range)
    val parts = remember(reportData) { reportData.expenseByCategory() }
    val income = reportData.totalIncome
    val total = reportData.totalExpense
    val remaining = reportData.netIncome
    val monthlyExpenses = remember(data, today, vm.period, vm.offset) { vm.getMonthlyExpenses(data, today) }
    val comparison = remember(data, today, vm.period, vm.offset) { vm.getExpenseComparison(data, today) }
    val previousPeriodLabel = when (vm.period) {
        ReportPeriod.WEEK -> "tuần trước"
        ReportPeriod.MONTH -> "tháng trước"
        ReportPeriod.YEAR -> "năm trước"
    }
    val palette = listOf(c.primary, c.tertiary, c.warningBar, c.secondary, c.expense, c.outlineStrong)
    val s = remember(reportData, range, vm.period, today) { vm.series(reportData, range, today) }
    val overviewRange = remember(today, vm.overviewMonthOffset) { vm.overviewMonthRange(today) }
    val overviewTitle = vm.overviewMonthTitle(overviewRange)
    // Tháng tự đổi (qua nửa đêm cuối tháng) thì bỏ ngày đã chọn của tháng cũ.
    androidx.compose.runtime.LaunchedEffect(overviewRange) { vm.syncOverviewDay(overviewRange) }

    val exportScope = rememberCoroutineScope()
    var preparing by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var exportFormat by remember { mutableStateOf(ExportFormat.PDF) }
    var exportFilterIndex by remember { androidx.compose.runtime.mutableIntStateOf(0) } // 0: Thu & Chi, 1: Chi, 2: Thu
    var exportAllTime by remember { mutableStateOf(false) }

    val createDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*"),
    ) { uri ->
        if (uri == null) {
            vm.clearPendingSave()
            return@rememberLauncherForActivityResult
        }
        vm.savePendingToStream(
            openStream = { context.contentResolver.openOutputStream(uri) },
            onSuccess = {
                Toast.makeText(context, "Đã lưu báo cáo thành công", Toast.LENGTH_SHORT).show()
            },
            onError = {
                Toast.makeText(context, "Lỗi lưu file: ${it.message}", Toast.LENGTH_SHORT).show()
            },
        )
    }

    Column(Modifier.fillMaxSize()) {
        TopBar("Báo cáo", actions = { AppIconButton(Icons.Rounded.Download, "Xuất báo cáo", { showExportDialog = true }, tint = c.text, filled = true) })
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Segmented(
                options = listOf("Biểu đồ", "Tổng quan"),
                selected = vm.reportTab,
                onSelect = { vm.reportTab = it },
            )
            if (vm.reportTab == 1) {
                OverviewReportTab(
                    vm = vm,
                    data = data,
                    today = today,
                    monthRange = overviewRange,
                    monthTitle = overviewTitle,
                    onShowAll = onShowAll,
                )
            } else {
            Segmented(
                options = vm.periods.map { it.label },
                selected = vm.period.ordinal,
                onSelect = { index -> vm.selectPeriod(index) },
            )
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                AppIconButton(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Kỳ trước", { vm.previousPeriod() }, tint = c.text, filled = true)
                Text(
                    text = reportTitle, style = AppType.titleCard, color = c.text, textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f).clickable { vm.resetPeriod() },
                )
                AppIconButton(
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Kỳ sau", { vm.nextPeriod() },
                    tint = if (vm.canGoNext) c.text else c.outlineStrong, filled = true,
                )
            }
            // Thẻ biểu đồ: tiêu đề, biểu đồ, chú thích + đổi kiểu
            AppCard(radius = 24.dp, padding = 16.dp) {
                Column {
                    Text("Biểu đồ thu chi", style = AppType.titleCard, color = c.text)
                    Text(
                        if (remaining >= 0) "Còn lại ${remaining.vnd()}" else "Thâm hụt ${(-remaining).vnd()}",
                        style = AppType.label, color = if (remaining >= 0) c.textMuted else c.expense,
                    )
                }
                Spacer(Modifier.height(12.dp))
                IncomeExpenseChart(s.labels, s.income, s.expense, bars = vm.chartStyle == 1, upTo = s.pastCount)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LegendDot(c.income, "Thu nhập")
                    Spacer(Modifier.width(16.dp))
                    LegendDot(c.expense, "Chi tiêu")
                    Spacer(Modifier.weight(1f))
                    ChartToggle(Icons.AutoMirrored.Rounded.ShowChart, "Biểu đồ đường", vm.chartStyle == 0) { vm.chartStyle = 0 }
                    ChartToggle(Icons.Rounded.BarChart, "Biểu đồ cột", vm.chartStyle == 1) { vm.chartStyle = 1 }
                }
            }
            // Tổng thu / chi trong kỳ
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SumCard(Icons.Rounded.SouthWest, c.pastels[4], income.vnd(), "Thu nhập", Modifier.weight(1f))
                SumCard(Icons.Rounded.NorthEast, c.pastels[7], total.vnd(), "Chi tiêu", Modifier.weight(1f))
            }
            // Giao dịch trong kỳ, lọc theo thu hoặc chi
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader("Giao dịch", "Xem tất cả") { onShowAll() }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PillToggle("Thu nhập", vm.listType == TxType.INCOME, Modifier.weight(1f)) { vm.listType = TxType.INCOME }
                    PillToggle("Chi tiêu", vm.listType == TxType.EXPENSE, Modifier.weight(1f)) { vm.listType = TxType.EXPENSE }
                }
                val list = remember(reportData, vm.listType) { reportData.latest(5, vm.listType) }
                if (list.isEmpty()) {
                    Text(
                        "Không có khoản ${if (vm.listType == TxType.INCOME) "thu" else "chi"} nào trong kỳ này.",
                        style = AppType.body, color = c.textMuted, modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                    )
                } else {
                    list.forEach { t -> AppCard(radius = 20.dp, padding = 0.dp) { TxnRow(t, data.wallets, data.effectiveCategories) } }
                }
            }
            AppCard {
                Text("Chi theo danh mục", style = AppType.titleCard, color = c.text)
                if (total <= 0L) {
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "Chưa có khoản chi trong kỳ này", style = AppType.body, color = c.textMuted,
                        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(16.dp))
                    return@AppCard
                }
                Spacer(Modifier.height(16.dp))
                Box(Modifier.size(180.dp).align(Alignment.CenterHorizontally), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.size(180.dp)) {
                        val sw = 22.dp.toPx()
                        var start = -90f
                        parts.forEachIndexed { i, (_, v) ->
                            val sweep = 360f * v / total
                            drawArc(
                                palette[i % palette.size], start + 1f, (sweep - 2f).coerceAtLeast(0.5f), false,
                                topLeft = Offset(sw / 2, sw / 2), size = Size(size.width - sw, size.height - sw), style = Stroke(sw),
                            )
                            start += sweep
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Tổng chi", style = AppType.label, color = c.textMuted)
                        Text("%.2f tr".format(total / 1_000_000.0).replace('.', ','), style = AppType.titleScreen, color = c.text)
                    }
                }
                Spacer(Modifier.height(16.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    parts.forEachIndexed { i, (cat, v) ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(Modifier.size(10.dp).clip(CircleShape).background(palette[i % palette.size]))
                            Text(cat.name, style = AppType.body, color = c.text, modifier = Modifier.weight(1f))
                            Text(v.vnd(), style = AppType.body, color = c.textMuted)
                            Text("${(v * 100 / total)}%", style = AppType.bodyBold, color = c.text, textAlign = TextAlign.End, modifier = Modifier.width(40.dp))
                        }
                    }
                }
            }
            AppCard {
                Text("Chi tiêu 6 tháng gần nhất", style = AppType.titleCard, color = c.text)
                Spacer(Modifier.height(16.dp))
                val maxExpense = monthlyExpenses.maxOfOrNull { it.amount } ?: 0L
                if (maxExpense == 0L) {
                    Text(text = "Chưa có dữ liệu chi tiêu", style = AppType.body, color = c.textMuted)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        monthlyExpenses.forEach { item ->
                            val ratio = item.amount.toFloat() / maxExpense.toFloat()
                            Column {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(text = "T${item.month}/${item.year}", style = AppType.label, color = c.textMuted)
                                    Text(text = item.amount.vnd(), style = AppType.bodyBold, color = c.text)
                                }
                                Spacer(Modifier.height(6.dp))
                                Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(8.dp)).background(c.primaryTint)) {
                                    if (item.amount > 0L) {
                                        Box(
                                            Modifier.fillMaxWidth(animatedRatio(ratio.coerceIn(0f, 1f))).height(8.dp)
                                                .clip(RoundedCornerShape(8.dp)).background(c.primary),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            AppCard(fill = c.primaryTint) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Rounded.Lightbulb, null, tint = c.onTint)
                    Column {
                        Text("So sánh chi tiêu", style = AppType.titleCard, color = c.onTint)
                        Spacer(Modifier.height(8.dp))
                        Text("Kỳ đang xem: ${comparison.current.vnd()}", style = AppType.body, color = c.onTint)
                        Text("Kỳ trước: ${comparison.previous.vnd()}", style = AppType.body, color = c.onTint)
                        Spacer(Modifier.height(8.dp))
                        val percent = comparison.percentage
                        Text(
                            text = when {
                                comparison.isUnchanged -> "Chi tiêu không thay đổi so với $previousPeriodLabel."
                                percent == null -> "Kỳ trước chưa phát sinh chi tiêu."
                                comparison.isIncreased -> "Chi tiêu tăng %.1f%% so với $previousPeriodLabel.".format(abs(percent))
                                else -> "Chi tiêu giảm %.1f%% so với $previousPeriodLabel.".format(abs(percent))
                            },
                            style = AppType.bodyBold, color = c.onTint,
                        )
                        if (vm.offset == 0) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Kỳ hiện tại chưa kết thúc. Số liệu được so sánh với toàn bộ kỳ trước.",
                                style = AppType.caption, color = c.onTint,
                            )
                        }
                    }
                }
            }
            }
        }
    }
    if (showExportDialog) {
        val exporting = vm.exporting || preparing
        val filterType = listOf(null, TxType.EXPENSE, TxType.INCOME)[exportFilterIndex]
        val activeSelectedDay = if (vm.reportTab == 1) vm.overviewDay(overviewRange) else null
        val activeRange = if (vm.reportTab == 1) vm.overviewExportRange(overviewRange) else range
        val activeTitle = when {
            vm.reportTab == 1 && activeSelectedDay != null -> "Ngày ${FinanceDate.format(activeSelectedDay)}"
            vm.reportTab == 1 -> overviewTitle
            else -> reportTitle
        }
        val exportTitle = if (exportAllTime) "Báo cáo Thu - Chi (Tất cả)" else "Báo cáo Thu - Chi ($activeTitle)"
        fun prepare(onReady: (com.example.myapp.domain.ExportReport, ExportFormat) -> Unit) {
            if (preparing || vm.exporting) return
            val snapshot = data
            val all = exportAllTime
            val format = exportFormat
            preparing = true
            exportScope.launch {
                try {
                    val report = withContext(Dispatchers.Default) {
                        vm.buildExportReport(snapshot, filterType, activeRange, all, exportTitle)
                    }
                    onReady(report, format)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    vm.clearPendingSave()
                    Toast.makeText(context, "Chưa thể tạo báo cáo. Hãy thử lại.", Toast.LENGTH_SHORT).show()
                } finally {
                    preparing = false
                }
            }
        }
        @OptIn(ExperimentalLayoutApi::class)
        AlertDialog(
            onDismissRequest = { if (!exporting) showExportDialog = false },
            icon = { Icon(Icons.Rounded.Download, null) },
            title = { Text("Xuất báo cáo") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("Định dạng file", style = AppType.labelLarge, color = c.text)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AppChip("PDF (có bảng)", exportFormat == ExportFormat.PDF) { exportFormat = ExportFormat.PDF }
                        AppChip("Excel (.csv)", exportFormat == ExportFormat.EXCEL) { exportFormat = ExportFormat.EXCEL }
                    }
                    Text("Loại giao dịch", style = AppType.labelLarge, color = c.text)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf("Thu & Chi", "Chi tiêu", "Thu nhập").forEachIndexed { idx, label ->
                            AppChip(label, exportFilterIndex == idx) { exportFilterIndex = idx }
                        }
                    }
                    Text("Phạm vi", style = AppType.labelLarge, color = c.text)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AppChip("Kỳ đang xem", !exportAllTime) { exportAllTime = false }
                        AppChip("Tất cả", exportAllTime) { exportAllTime = true }
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        enabled = !exporting,
                        onClick = {
                            prepare { report, format ->
                                vm.exportToCacheAsync(
                                    report = report,
                                    format = format,
                                    onSuccess = { file ->
                                        showExportDialog = false
                                        runCatching {
                                            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                            val intent = Intent(Intent.ACTION_SEND).apply {
                                                type = format.mimeType
                                                putExtra(Intent.EXTRA_STREAM, uri)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            context.startActivity(Intent.createChooser(intent, "Chia sẻ / Mở báo cáo"))
                                        }.onFailure {
                                            Toast.makeText(context, "Không thể chia sẻ: ${it.message}", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    onError = {
                                        Toast.makeText(context, "Không thể tạo file: ${it.message}", Toast.LENGTH_SHORT).show()
                                    },
                                )
                            }
                        },
                    ) { Text("Chia sẻ") }
                    TextButton(
                        enabled = !exporting,
                        onClick = {
                            prepare { report, format ->
                                vm.prepareSaveExport(report, format)
                                showExportDialog = false
                                createDocLauncher.launch("bao_cao_thu_chi.${format.extension}")
                            }
                        },
                    ) { Text("Lưu file") }
                }
            },
            dismissButton = {
                TextButton(enabled = !exporting, onClick = { showExportDialog = false }) { Text("Hủy") }
            },
        )
    }
}

@Composable
private fun OverviewReportTab(
    vm: ReportViewModel,
    data: FinanceData,
    today: Int,
    monthRange: com.example.myapp.domain.DateRange,
    monthTitle: String,
    onShowAll: () -> Unit,
) {
    val c = AppTheme.colors
    val cells = remember(monthRange) { ReportViewModel.buildMonthCalendarCells(monthRange) }
    val activeDays = remember(data, monthRange) { vm.overviewDaysWithActivity(data, monthRange) }
    val selectedDay = vm.overviewDay(monthRange)
    val txns = remember(data, monthRange, selectedDay) { vm.overviewTransactions(data, monthRange) }

    // Màn này nằm trong khung cuộn dọc nên không dùng LazyColumn được. Tháng có hàng trăm giao dịch thì chỉ
    // vẽ từng trang; tổng thu/chi bên dưới vẫn tính trên toàn bộ giao dịch.
    var shownCount by remember(monthRange, selectedDay) { androidx.compose.runtime.mutableIntStateOf(ReportViewModel.OVERVIEW_PAGE) }
    val shown = remember(txns, shownCount) { txns.take(shownCount) }
    val hasMore = txns.size > shown.size
    // Tổng từng ngày tính trên toàn bộ txns; shown chỉ giới hạn số dòng được vẽ.
    val dayNets = remember(txns) { ReportViewModel.overviewDayNets(txns) }

    val dayIncome = remember(txns) { txns.filter { it.type == TxType.INCOME }.sumOf { it.amount } }
    val dayExpense = remember(txns) { txns.filter { it.type == TxType.EXPENSE }.sumOf { it.amount } }

    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        AppIconButton(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Tháng trước", { vm.previousOverviewMonth() }, tint = c.text, filled = true)
        Text(
            text = monthTitle,
            style = AppType.titleCard,
            color = c.text,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f).clickable { vm.resetOverviewMonth() },
        )
        AppIconButton(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            "Tháng sau",
            { vm.nextOverviewMonth() },
            tint = if (vm.canGoNextOverviewMonth) c.text else c.outlineStrong,
            filled = true,
        )
    }

    AppCard(radius = 24.dp, padding = 16.dp) {
        Row(Modifier.fillMaxWidth()) {
            ReportViewModel.calendarWeekdays.forEach { label ->
                Text(
                    text = label,
                    style = AppType.caption,
                    color = c.textMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            cells.chunked(7).forEach { week ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    week.forEach { day ->
                        if (day == null) {
                            Spacer(Modifier.weight(1f).height(42.dp))
                        } else {
                            val isSelected = selectedDay == day
                            val isToday = day == today
                            val hasActivity = day in activeDays
                            val isFuture = day > today
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        when {
                                            isSelected -> c.primary
                                            isToday -> c.primaryTint
                                            else -> Color.Transparent
                                        }
                                    )
                                    .clickable(enabled = !isFuture) { vm.selectOverviewDay(day) },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Text(
                                    text = FinanceDate.day(day).toString(),
                                    style = if (isSelected || isToday) AppType.bodyBold else AppType.body,
                                    color = when {
                                        isSelected -> Color.White
                                        isFuture -> c.outlineStrong
                                        isToday -> c.onTint
                                        else -> c.text
                                    },
                                )
                                if (hasActivity) {
                                    Spacer(Modifier.height(2.dp))
                                    Box(
                                        Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) Color.White else c.primary),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        SumCard(Icons.Rounded.SouthWest, c.pastels[4], dayIncome.vnd(), "Thu nhập", Modifier.weight(1f))
        SumCard(Icons.Rounded.NorthEast, c.pastels[7], dayExpense.vnd(), "Chi tiêu", Modifier.weight(1f))
    }

    if (selectedDay != null) {
        SectionHeader(
            title = "Ngày ${FinanceDate.format(selectedDay)}",
            action = "Xem cả tháng",
            onAction = { vm.selectOverviewDay(selectedDay) },
        )
        if (txns.isEmpty()) {
            AppCard {
                Text(
                    "Không có khoản thu hoặc chi nào trong ngày ${FinanceDate.format(selectedDay)}.",
                    style = AppType.body,
                    color = c.textMuted,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            AppCard(radius = 20.dp, padding = 0.dp) {
                shown.forEach { t -> TxnRow(t, data.wallets, data.effectiveCategories) }
            }
            if (hasMore) LoadMoreButton(txns.size - shown.size) { shownCount += ReportViewModel.OVERVIEW_PAGE }
        }
    } else {
        SectionHeader("Chi tiêu & thu nhập trong tháng", "Xem tất cả") { onShowAll() }
        if (txns.isEmpty()) {
            AppCard {
                Text(
                    "Chưa có giao dịch thu hoặc chi nào trong $monthTitle.",
                    style = AppType.body,
                    color = c.textMuted,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            shown.groupBy { it.day }.forEach { (day, items) ->
                Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 4.dp)) {
                    Text(FinanceDate.label(day), style = AppType.bodyBold, color = c.primary, modifier = Modifier.weight(1f))
                    val net = dayNets[day] ?: 0L
                    Text(
                        if (net >= 0) net.vndSigned(true) else (-net).vndSigned(false),
                        style = AppType.labelMedium,
                        color = c.textMuted,
                    )
                }
                AppCard(radius = 20.dp, padding = 0.dp) {
                    items.forEach { t -> TxnRow(t, data.wallets, data.effectiveCategories) }
                }
            }
            if (hasMore) LoadMoreButton(txns.size - shown.size) { shownCount += ReportViewModel.OVERVIEW_PAGE }
        }
    }
}

@Composable
private fun LoadMoreButton(remaining: Int, onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        TextButton(onClick) { Text("Xem thêm ${minOf(ReportViewModel.OVERVIEW_PAGE, remaining)} giao dịch cũ hơn ($remaining còn lại)") }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
        Text(label, style = AppType.caption, color = AppTheme.colors.textMuted)
    }
}

@Composable
private fun ChartToggle(icon: ImageVector, desc: String, on: Boolean, onClick: () -> Unit) {
    val c = AppTheme.colors
    Box(
        Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.RadioButton, onClickLabel = desc, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(36.dp).clip(CircleShape).background(selectColor(if (on) c.primaryDeep else c.primaryDeep.copy(alpha = 0f))), contentAlignment = Alignment.Center) {
            Icon(icon, desc, tint = if (on) c.primary else c.textMuted, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun SumCard(icon: ImageVector, tone: Pair<Color, Color>, value: String, label: String, modifier: Modifier) {
    val c = AppTheme.colors
    Row(
        modifier.clip(RoundedCornerShape(20.dp)).background(c.card).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(44.dp).clip(CircleShape).background(tone.first), contentAlignment = Alignment.Center) {
            // Mũi tên thu/chi tự lấy màu xanh lá/đỏ trên nền tròn nhạt cùng tông.
            Icon(icon, null, modifier = Modifier.size(24.dp))
        }
        Column {
            Text(value, style = AppType.bodyBold, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(label, style = AppType.caption, color = c.textMuted)
        }
    }
}

// ---------------- S08 Giao dịch ----------------
@Composable
fun TransactionsScreen(vm: TransactionsViewModel) {
    val c = AppTheme.colors
    val searchFocus = remember { FocusRequester() }
    androidx.compose.runtime.LaunchedEffect(vm) {
        if (vm.consumeSearchRequest()) searchFocus.requestFocus()
    }
    val writes = financeWrites()
    val data by vm.data.collectAsStateWithLifecycle()
    val filter = vm.filter
    val query = vm.query
    // Hủy phép lọc cũ khi gõ tiếp. Giữ danh sách hiện tại đến khi kết quả mới sẵn sàng.
    val byDay by androidx.compose.runtime.produceState(
        emptyMap<Int, List<Txn>>(), data, filter, query,
    ) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            vm.visible(data, filter, query).groupBy { it.day }
        }
    }
    val today = rememberToday()
    val currentMonth = FinanceDate.month(today)
    val monthData = remember(data, today) {
        data.forMonth(today)
    }
    val remaining = monthData.monthIncome - monthData.monthExpense
    Column(Modifier.fillMaxSize()) {
        TopBar("Giao dịch")
        // Search bar M3
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 4.dp).fillMaxWidth().height(56.dp).clip(CircleShape).background(c.containerHigh).padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Icon(Icons.Rounded.Search, null, tint = c.textMuted)
            Box(Modifier.weight(1f)) {
                if (vm.query.isEmpty()) Text("Tìm giao dịch", style = AppType.bodyStrong, color = c.textMuted)
                BasicTextField(
                    vm.query, { vm.query = it }, singleLine = true,
                    textStyle = AppType.bodyStrong.copy(color = c.text), cursorBrush = SolidColor(c.primary),
                    modifier = Modifier.fillMaxWidth().focusRequester(searchFocus),
                )
            }
            if (vm.query.isNotEmpty()) AppIconButton(Icons.Rounded.Close, "Xóa tìm kiếm", { vm.query = "" }) else Spacer(Modifier.width(12.dp))
        }
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Tất cả", "Chi tiêu", "Thu nhập", "Chuyển ví", "Lặp tháng").forEachIndexed { i, s -> AppChip(s, vm.filter == i) { vm.filter = i } }
        }
        // Mỗi giao dịch là một mục có khóa riêng: chỉ dựng phần đang thấy, và dòng dời chỗ mượt khi thêm, xóa, lọc
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "hero") { AppCard(fill = c.hero, radius = 28.dp, padding = 20.dp) {
                Text("Tháng $currentMonth · ${monthData.txns.size} giao dịch", style = AppType.labelLarge, color = c.onHero)
                Text(
                    if (remaining >= 0) "Còn lại ${remaining.vnd()}" else "Thâm hụt ${(-remaining).vnd()}",
                    style = AppType.titleScreen, color = c.onHero,
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HeroStat(Icons.Rounded.SouthWest, "Thu", monthData.monthIncome.vndSigned(true), Modifier.weight(1f))
                    HeroStat(Icons.Rounded.NorthEast, "Chi", monthData.monthExpense.vndSigned(false), Modifier.weight(1f))
                }
            } }
            if (vm.filter == 4) {
                item(key = "repeat-hint") {
                    Text("Chọn giao dịch gốc để xem kỳ tới hoặc dừng lịch lặp.", style = AppType.body, color = c.textMuted, modifier = Modifier.animateItem())
                }
            }
            if (byDay.isEmpty()) item(key = "empty") {
                Column(Modifier.animateItem().fillMaxWidth().padding(vertical = 48.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ReceiptLong, null, tint = c.outlineStrong, modifier = Modifier.size(48.dp))
                    Text("Chưa có giao dịch phù hợp", style = AppType.titleCard, color = c.text)
                    Text("Thử đổi bộ lọc hoặc thêm giao dịch ở tab Tổng quan.", style = AppType.body, color = c.textMuted, textAlign = TextAlign.Center)
                }
            }
            byDay.forEach { (day, items) ->
                item(key = "day:$day") { Row(Modifier.animateItem().fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 12.dp, bottom = 4.dp)) {
                    Text(Catalog.dayLabel(day), style = AppType.bodyBold, color = c.primary, modifier = Modifier.weight(1f))
                    val sum = items.sumOf { if (it.type == TxType.INCOME) it.amount else if (it.type == TxType.EXPENSE) -it.amount else 0L }
                    Text(if (sum >= 0) sum.vndSigned(true) else (-sum).vndSigned(false), style = AppType.labelMedium, color = c.textMuted)
                } }
                items(items, key = { "txn:${it.id}" }) { t -> AppCard(Modifier.animateItem(), radius = 20.dp, padding = 0.dp) { TxnRow(t, data.wallets, data.effectiveCategories) { vm.selectedTxn = t } } }
            }
        }
    }
    vm.selectedTxn?.let { selected ->
        val t = data.txns.find { it.id == selected.id } ?: selected
        AlertDialog(
            onDismissRequest = { vm.selectedTxn = null },
            icon = { Icon(Icons.Rounded.CalendarMonth, null) },
            title = { Text(t.title) },
            text = {
                Column {
                    Text("${t.amount.vnd()} · ${data.walletName(t.walletId)} · ${FinanceDate.format(t.day)}")
                    t.nextRepeatDay?.let { due ->
                        val label = if (due <= today) "Kỳ đang chờ" else "Kỳ tiếp theo"
                        Text("$label · ${FinanceDate.format(due)}", style = AppType.bodyBold)
                        if (due <= today) Text("App sẽ thử lại khi số dư thay đổi.", style = AppType.body)
                        Text("Sửa ngày sẽ đặt lại lịch. Dừng lặp vẫn giữ lịch sử.", style = AppType.body)
                        TextButton({ writes.submit { vm.stopSchedule(t) } }) { Text("Dừng lặp hằng tháng") }
                    }
                }
            },
            confirmButton = {
                TextButton({
                    vm.editingDateTxn = t
                    vm.selectedTxn = null
                }) { Text("Sửa ngày") }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton({ vm.requestDelete(t) }) { Text("Xóa", color = c.expense) }
                    TextButton({ vm.selectedTxn = null }) { Text("Đóng") }
                }
            },
        )
    }
    vm.editingDateTxn?.let { t ->
        val context = androidx.compose.ui.platform.LocalContext.current
        DayPickerDialog(
            initialDay = t.day,
            onDismiss = { vm.editingDateTxn = null },
            onConfirm = { newDay ->
                writes.submit {
                    vm.updateDay(t, newDay)
                    vm.dateError?.let {
                        android.widget.Toast.makeText(context, it, android.widget.Toast.LENGTH_SHORT).show()
                    }
                }
            },
        )
    }
    vm.deleteId?.let { id ->
        val preview = remember(data, id) { data.previewDeletion(id) }
        if (preview == null) {
            androidx.compose.runtime.LaunchedEffect(id) { vm.cancelDelete() }
        } else if (preview.deficitWallet != null) {
            val t = preview.txn
            DeficitDialog(
                title = "Số dư ví sẽ âm",
                description = "Xóa “${t.title}” · ${t.amount.vnd()}",
                walletName = preview.deficitWallet.name,
                balanceAfter = preview.deficitWallet.balance,
                balanceLabel = "Số dư sau khi xóa",
                message = if (t.nextRepeatDay == null) "Không thể hoàn tác sau khi xóa."
                    else "Lịch lặp cũng sẽ dừng. Không thể hoàn tác.",
                confirmLabel = "Vẫn xóa",
                onCancel = vm::cancelDelete,
                onConfirm = { writes.submit { vm.confirmDelete(preview) } },
            )
        } else {
            val t = preview.txn
            AlertDialog(
                onDismissRequest = vm::cancelDelete,
                icon = { Icon(Icons.Rounded.Delete, null) },
                title = { Text("Xóa giao dịch?") },
                text = {
                    val extra = if (t.nextRepeatDay != null) " Lịch lặp cũng sẽ dừng." else ""
                    Text("Xóa “${t.title} · ${t.amount.vnd()}” và cập nhật lại số dư ví.$extra Không thể hoàn tác.")
                },
                confirmButton = { TextButton({ writes.submit { vm.confirmDelete(preview) } }) { Text("Xóa", color = c.expense) } },
                dismissButton = { TextButton(vm::cancelDelete) { Text("Hủy") } },
            )
        }
    }
}

@Composable
internal fun DeficitDialog(
    title: String,
    description: String,
    walletName: String,
    balanceAfter: Long?,
    balanceLabel: String,
    message: String,
    confirmLabel: String,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    val c = AppTheme.colors
    Dialog(onDismissRequest = onCancel) {
        Column(
            Modifier.widthIn(max = 360.dp).fillMaxWidth().clip(RoundedCornerShape(28.dp))
                .background(c.card).verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            IconBadge(Icons.Rounded.Warning, Tone.Warning, 48.dp)
            Spacer(Modifier.height(12.dp))
            Text(title, style = AppType.titleScreen, color = c.text, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Text(
                description,
                style = AppType.body, color = c.textMuted, textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(16.dp))
            Column(
                Modifier.fillMaxWidth().background(c.errorContainer, RoundedCornerShape(16.dp)).padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(walletName, style = AppType.bodyBold, color = c.onErrorContainer, textAlign = TextAlign.Center)
                Text(balanceAfter?.vnd() ?: "••••••••", style = AppType.titleScreen, color = c.expense, textAlign = TextAlign.Center)
                Text(balanceLabel, style = AppType.label, color = c.onErrorContainer)
            }
            Spacer(Modifier.height(12.dp))
            Text(
                message,
                style = AppType.body, color = c.textMuted, textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val button = Modifier.weight(1f).heightIn(min = 48.dp)
                Button(
                    onClick = onCancel, modifier = button,
                    colors = ButtonDefaults.buttonColors(containerColor = c.container, contentColor = c.text),
                    contentPadding = PaddingValues(8.dp),
                ) { Text("Hủy", style = AppType.button) }
                Button(
                    onClick = onConfirm, modifier = button,
                    colors = ButtonDefaults.buttonColors(containerColor = c.expense, contentColor = MaterialTheme.colorScheme.onError),
                    contentPadding = PaddingValues(8.dp),
                ) { Text(confirmLabel, style = AppType.button, textAlign = TextAlign.Center) }
            }
        }
    }
}

// ---------------- S17 Tài khoản ----------------
@Composable
fun AccountScreen(darkMode: Boolean?, hide: Boolean) {
    val c = AppTheme.colors
    val nav = LocalNav.current
    val lock = com.example.myapp.LocalAppLock.current
    val vm = appViewModel { AccountViewModel(finance, auth, settings, accountRemoval) }
    val data by vm.data.collectAsStateWithLifecycle()
    val today = rememberToday()
    val monthCount = remember(data, today) { data.forMonth(today).txns.size }
    val writes = financeWrites()
    val context = LocalContext.current
    var policy by remember { mutableStateOf<Policy?>(null) }
    var showDeletion by rememberSaveable { mutableStateOf(false) }
    var showTheme by rememberSaveable { mutableStateOf(false) }
    val chev: @Composable () -> Unit = { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = c.textMuted) }
    Column(Modifier.fillMaxSize()) {
        TopBar("Tài khoản")
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AppCard(fill = c.hero, radius = 28.dp, padding = 20.dp) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Box(Modifier.size(56.dp).clip(CircleShape).background(c.onHero.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                        Text(vm.name.take(1).uppercase(), style = AppType.titleScreen, color = c.onHero)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(vm.name, style = AppType.titleScreen, color = c.onHero, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(vm.email, style = AppType.body, color = c.onHero, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HeroStat(Icons.Rounded.AccountBalanceWallet, "Tổng số dư · ${data.wallets.size} ví", if (hide) "••••••" else data.totalBalance.vnd(), Modifier.weight(1f))
                    HeroStat(Icons.AutoMirrored.Rounded.ReceiptLong, "Giao dịch tháng ${FinanceDate.month(today)}", monthCount.toString(), Modifier.weight(1f))
                }
            }
            Text("Tài chính", style = AppType.titleCard, color = c.text, modifier = Modifier.padding(start = 4.dp, top = 12.dp))
            AppCard(padding = 0.dp) {
                ListRow(Icons.Rounded.AccountBalanceWallet, "Ví và tài khoản", "${data.wallets.size} ví · ${if (hide) "••••••" else data.totalBalance.vnd()}", Tone.Plain, { nav.push(Route.Wallets) }, chev)
                ListRow(Icons.Rounded.Category, "Danh mục", "${data.effectiveCategories.size} danh mục", Tone.Plain, { nav.push(Route.Categories) }, chev)
                ListRow(Icons.Rounded.Savings, "Kế hoạch", "Ngân sách và mục tiêu", Tone.Plain, { nav.push(Route.Plan()) }, chev)
                ListRow(Icons.Rounded.CloudUpload, "Sao lưu dữ liệu", "Lưu lên đám mây và khôi phục", Tone.Plain, { nav.push(Route.Backup) }, chev)
            }
            Text("Bảo mật và hiển thị", style = AppType.titleCard, color = c.text, modifier = Modifier.padding(start = 4.dp, top = 12.dp))
            AppCard(padding = 0.dp) {
                ListRow(Icons.Rounded.DarkMode, "Giao diện", themeLabel(darkMode), Tone.Info, { showTheme = true }, chev)
                ListRow(Icons.Rounded.Lock, "Bảo mật", if (lock.enabled) "Đã bật khóa ứng dụng" else "Chưa bật khóa ứng dụng", Tone.Info, { nav.push(Route.Security) }, chev)
            }
            Spacer(Modifier.height(8.dp))

            AppCard(padding = 0.dp) {
                ListRow(Icons.Rounded.Flag, "Điều khoản sử dụng", "Quy tắc sử dụng và chia sẻ", Tone.Plain, { policy = Policy.TERMS }, chev)
                ListRow(Icons.Rounded.Lock, "Quyền riêng tư", "Cách lưu và xử lý dữ liệu", Tone.Plain, { policy = Policy.PRIVACY }, chev)
            }
            TextButton(onClick = { showDeletion = true }, enabled = !vm.loggingOut) {
                Text("Yêu cầu xóa tài khoản", color = c.expense)
            }
            vm.logoutError?.let { message ->
                Text(
                    text = message,
                    color = c.expense,
                    style = AppType.body
                )
            }

            AppButton(
                text = if (vm.loggingOut) {
                    "Đang lưu dữ liệu..."
                } else {
                    "Đăng xuất"
                },
                onClick = {
                    vm.logout {
                        nav.reset(Route.Login)
                    }
                },
                enabled = !vm.loggingOut,
                style = BtnStyle.Danger,
                icon = Icons.AutoMirrored.Rounded.Logout,
                loading = vm.loggingOut,
            )
        }
    }
    policy?.let { PolicyDialog(it) { policy = null } }
    if (showDeletion) {
        DeletionDialog(vm, close = { showDeletion = false }) { erased ->
            if (!erased) Toast.makeText(context, "Đã đăng xuất nhưng chưa xóa được dữ liệu trên máy.", Toast.LENGTH_LONG).show()
            nav.reset(Route.Login)
        }
    }
    if (showTheme) {
        ThemeDialog(darkMode, onDismiss = { showTheme = false }) { choice ->
            writes.submit {
                vm.setDarkMode(choice)
                showTheme = false
            }
        }
    }
}

private fun themeLabel(darkMode: Boolean?) = when (darkMode) {
    null -> "Theo hệ thống"
    true -> "Tối"
    false -> "Sáng"
}

@Composable
internal fun ThemeDialog(current: Boolean?, onDismiss: () -> Unit, onSelect: (Boolean?) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.DarkMode, null) },
        title = { Text("Giao diện") },
        text = {
            Column(Modifier.selectableGroup()) {
                listOf(null, false, true).forEach { mode ->
                    val selected = mode == current
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(16.dp))
                            .selectable(selected, role = Role.RadioButton) { onSelect(mode) }
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        RadioButton(selected = selected, onClick = null)
                        Text(themeLabel(mode), style = AppType.body)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Hủy") } },
    )
}
