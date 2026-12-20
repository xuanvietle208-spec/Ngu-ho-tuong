@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.example.myapp.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.ui.platform.LocalConfiguration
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.QrCodeScanner
import com.example.myapp.ui.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapp.ui.navigation.LocalNav
import com.example.myapp.ui.navigation.Route
import com.example.myapp.ui.viewmodel.appViewModel
import com.example.myapp.ui.icon
import com.example.myapp.ui.viewmodel.AddTxnViewModel
import com.example.myapp.ui.viewmodel.ConfirmOcrViewModel
import com.example.myapp.data.TxType
import com.example.myapp.data.vnd
import com.example.myapp.domain.FinanceDate
import com.example.myapp.domain.firstRepeat
import com.example.myapp.ui.rememberToday
import com.example.myapp.ui.AmountBox
import com.example.myapp.ui.AppButton
import com.example.myapp.ui.CategoryGrid
import com.example.myapp.ui.DayPickerDialog
import com.example.myapp.ui.NumberPad
import com.example.myapp.ui.PastelBadge
import com.example.myapp.ui.padInput
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.ui.semantics.Role
import com.example.myapp.ui.AppCard
import com.example.myapp.ui.AppChip
import com.example.myapp.ui.AppField
import com.example.myapp.ui.AppIconButton
import com.example.myapp.ui.BtnStyle
import com.example.myapp.ui.Divider
import com.example.myapp.ui.Segmented
import com.example.myapp.ui.TopBar
import com.example.myapp.ui.theme.AppTheme
import com.example.myapp.ui.theme.AppType

private fun grouped(s: String): String = if (s.isEmpty()) "" else s.toLong().vnd().removeSuffix(" đ")

// ---------------- S09 Thêm giao dịch ----------------
@Composable
fun AddTxnScreen(initial: TxType) {
    val c = AppTheme.colors
    val nav = LocalNav.current
    val vm = appViewModel { AddTxnViewModel(finance, initial) }
    val writes = financeWrites()
    val save = {
        val entry = nav.current
        writes.submit {
            if (vm.save() && nav.current === entry) nav.pop()
        }
    }
    val data by vm.data.collectAsStateWithLifecycle()
    val t = vm.type
    val today = rememberToday()
    var showDatePicker by remember { mutableStateOf(false) }

    val imeOpen = WindowInsets.isImeVisible
    val focus = LocalFocusManager.current
    // Bàn phím số chỉ hiện khi bấm vào ô số tiền
    var padOpen by rememberSaveable { mutableStateOf(false) }
    val showPad = padOpen && !imeOpen
    BackHandler(enabled = showPad) { padOpen = false }
    // Bấm chỗ khác thì đóng cả bàn phím số lẫn bàn phím chữ, trừ khi bấm vào chính ô ghi chú.
    // Chỉ quan sát, không giành lượt bấm của nút hay ô nhập; cuộn danh sách thì không tính là bấm.
    val touchedNote = remember { mutableStateOf(false) }
    val closeKeyboardsOnTap = Modifier.pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            touchedNote.value = false
            if (waitForUpOrCancellation(PointerEventPass.Initial) != null) {
                padOpen = false
                if (!touchedNote.value) focus.clearFocus()
            }
        }
    }
    val amountColor = when (t) { TxType.EXPENSE -> c.expense; TxType.INCOME -> c.income; TxType.TRANSFER -> c.text }

    val config = LocalConfiguration.current
    val shortScreen = config.screenHeightDp < 500
    // Rộng từ 840dp, hoặc rộng từ 560dp mà thấp (điện thoại nằm ngang): chia hai khung.
    val twoPane = config.screenWidthDp >= 840 || (config.screenWidthDp >= 560 && shortScreen)
    // Điện thoại nằm ngang mở bàn phím chữ: bàn phím chiếm gần hết chiều cao, nên tạm ẩn
    // tiêu đề, nút Lưu và khung số tiền để ô đang gõ không bị che.
    val typingOnShort = imeOpen && shortScreen
    val amountBlock: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Số tiền", style = AppType.labelLarge, color = c.text)
            // Chưa nhập thì "0 đ" để màu chữ phụ, tránh trông như đang báo lỗi.
            AmountBox(
                if (vm.amount.isEmpty()) "0 đ" else grouped(vm.amount) + " đ",
                vm.amountError != null,
                if (vm.amount.isEmpty()) c.textMuted else amountColor,
                big = !(twoPane && shortScreen),
                focused = showPad,
                onClick = {
                    focus.clearFocus()
                    padOpen = true
                },
            )
            vm.amountError?.let { Text(it, style = AppType.caption, color = c.expense) }
        }
    }
    val formBlock: @Composable ColumnScope.() -> Unit = {
        if (t != TxType.TRANSFER) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Danh mục", style = AppType.labelLarge, color = c.text)
                CategoryGrid(vm.categories, vm.categoryId) { vm.categoryId = it }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(if (t == TxType.TRANSFER) "Từ ví" else "Ví", style = AppType.labelLarge, color = c.text)
            androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                data.wallets.forEach { AppChip(it.name, vm.walletId == it.id, it.icon) { vm.walletId = it.id } }
            }
        }
        if (t == TxType.TRANSFER) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Đến ví", style = AppType.labelLarge, color = c.text)
                androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    data.wallets.forEach { AppChip(it.name, vm.toWalletId == it.id, it.icon) { vm.toWalletId = it.id } }
                }
                vm.walletError?.let { Text(it, style = AppType.caption, color = c.expense) }
            }
        }
        // Đánh dấu lượt bấm rơi vào ô ghi chú để không đóng bàn phím ngay dưới ngón tay
        Box(
            Modifier.pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    touchedNote.value = true
                }
            }
        ) { AppField("Ghi chú", vm.note, { vm.note = it }, placeholder = "Không bắt buộc", leading = Icons.Rounded.EditNote) }
        AppCard(radius = 20.dp, padding = 0.dp) {
            Row(
                Modifier.fillMaxWidth().clickable { showDatePicker = true }.padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                PastelBadge(Icons.Rounded.CalendarMonth, "calendar")
                Column(Modifier.weight(1f)) {
                    Text("Ngày giao dịch", style = AppType.bodyStrong, color = c.text)
                    Text(FinanceDate.label(vm.day), style = AppType.body, color = c.textMuted)
                }
                Icon(Icons.Rounded.ChevronRight, "Chọn ngày", tint = c.textMuted)
            }
        }

        vm.dateError?.let {
            Text(
                text = it,
                color = c.expense,
                style = AppType.body
            )
        }

        AppCard(radius = 20.dp, padding = 0.dp) {
            Row(
                Modifier.fillMaxWidth().clickable(role = Role.Switch) { vm.recurring = !vm.recurring }.padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                PastelBadge(Icons.Rounded.Repeat, "repeat")
                Column(Modifier.weight(1f)) {
                    Text("Lặp lại hằng tháng", style = AppType.bodyStrong, color = c.text)
                    val next = firstRepeat(vm.day, today)
                    Text(
                        if (vm.recurring) "Kỳ tới ${FinanceDate.format(next)}. App ghi bù khi mở, chỉ khi ví đủ tiền."
                        else "Ngày ${FinanceDate.day(vm.day)} mỗi tháng hoặc ngày cuối tháng nếu tháng ngắn hơn.",
                        style = AppType.body, color = c.textMuted,
                    )
                }
                Switch(checked = vm.recurring, onCheckedChange = null)
            }
        }
        Spacer(Modifier.height(4.dp))
    }
    Column(Modifier.fillMaxSize().background(c.bg)) {
        if (!typingOnShort) TopBar("Giao dịch mới", onBack = { nav.pop() }, navIcon = Icons.Rounded.Close, actions = {
            AppIconButton(Icons.Rounded.DocumentScanner, "Quét hóa đơn", { nav.push(Route.Scan) }, tint = AppTheme.colors.text, filled = true)
        })
        if (twoPane) {
            // Màn rộng: bên trái biểu mẫu, bên phải số tiền và bàn phím số.
            // Màn thấp (điện thoại nằm ngang): nút Lưu đưa sang khung trái và phím thấp lại,
            // để ô số tiền luôn còn chỗ hiển thị.
            Row(Modifier.weight(1f)) {
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    Column(Modifier.weight(1f).then(closeKeyboardsOnTap).verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 8.dp, top = 4.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Segmented(TxType.entries.map { it.label }, t.ordinal) { vm.onType(TxType.entries[it]) }
                        formBlock()
                    }
                    if (shortScreen && !typingOnShort) AppButton("Lưu giao dịch", save, Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp).then(closeKeyboardsOnTap))
                }
                if (!typingOnShort) Column(Modifier.width(if (shortScreen) 340.dp else 400.dp).fillMaxHeight()) {
                    Column(Modifier.weight(1f).then(closeKeyboardsOnTap).verticalScroll(rememberScrollState()).padding(start = 8.dp, end = 16.dp, top = 4.dp)) { amountBlock() }
                    if (!shortScreen) AppButton("Lưu giao dịch", save, Modifier.padding(16.dp).then(closeKeyboardsOnTap))
                    if (showPad) NumberPad(keyHeight = when { config.screenHeightDp < 400 -> 34.dp; shortScreen -> 40.dp; else -> 56.dp }) { vm.onAmount(padInput(vm.amount, it)) }
                }
            }
        } else {
            Column(Modifier.weight(1f).then(closeKeyboardsOnTap).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Segmented(TxType.entries.map { it.label }, t.ordinal) { vm.onType(TxType.entries[it]) }
                amountBlock()
                formBlock()
            }
            AppButton("Lưu giao dịch", save, Modifier.padding(16.dp).then(closeKeyboardsOnTap))
            // Bàn phím số riêng cho ô số tiền; không hiện cùng lúc với bàn phím hệ thống (nhập ghi chú).
            if (showPad) NumberPad { vm.onAmount(padInput(vm.amount, it)) }
        }
    }
    if (showDatePicker) {
        DayPickerDialog(
            initialDay = vm.day,
            onDismiss = { showDatePicker = false },
            onConfirm = {
                vm.day = it
                showDatePicker = false
            },
        )
    }
}

// ---------------- S10 Quét hóa đơn ----------------
@Composable
fun ScanScreen() {
    val c = AppTheme.colors
    val nav = LocalNav.current
    val dark = Color(0xFF0E1117)
    Column(Modifier.fillMaxSize().background(dark).padding(horizontal = 20.dp, vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(CircleShape).background(Color.White).clickable { nav.pop() }, contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Close, "Đóng", tint = dark)
            }
            Text("Quét hóa đơn", style = AppType.titleCard, color = Color.White, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            Box(Modifier.size(44.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.FlashOn, "Đèn flash", tint = dark)
            }
        }
        Spacer(Modifier.height(16.dp))
        Box(
            Modifier.fillMaxWidth().height(440.dp).clip(RoundedCornerShape(26.dp)).drawBehind {
                drawRoundRect(
                    c.primary, cornerRadius = androidx.compose.ui.geometry.CornerRadius(26.dp.toPx()),
                    style = Stroke(3.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(28f, 14f))),
                )
            },
            contentAlignment = Alignment.Center,
        ) {
            Column(
                Modifier.width(210.dp).rotate(-3f).background(Color.White).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("HIGHLANDS COFFEE", style = AppType.bodyBold, color = dark)
                Text("25 Tràng Tiền, Hà Nội", style = AppType.caption, color = Color(0xFF586174))
                Divider()
                for ((a, b) in listOf("Phin sữa đá (M)" to "39.000", "Bánh mì que" to "20.000")) {
                    Row(Modifier.fillMaxWidth()) { Text(a, style = AppType.caption, color = dark, modifier = Modifier.weight(1f)); Text(b, style = AppType.caption, color = dark) }
                }
                Divider()
                Row(Modifier.fillMaxWidth()) { Text("TỔNG", style = AppType.label, color = dark, modifier = Modifier.weight(1f)); Text("59.000", style = AppType.bodyBold, color = dark) }
                Text("07/12/2026 08:42", style = AppType.caption, color = Color(0xFF586174))
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(
            Modifier.clip(CircleShape).background(c.heroEnd).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Rounded.Info, null, tint = Color.White, modifier = Modifier.size(16.dp))
            Text("Đặt hóa đơn trong khung, giữ máy thẳng", style = AppType.label, color = Color.White)
        }
        Spacer(Modifier.weight(1f))
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(Color.White).clickable { nav.push(Route.ConfirmOcr) }, contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Image, "Chọn từ thư viện", tint = dark)
            }
            Box(
                Modifier.size(76.dp).clip(CircleShape).border(4.dp, Color.White, CircleShape).padding(6.dp).clip(CircleShape).background(Color.White)
                    .clickable { nav.push(Route.ConfirmOcr) },
            )
            Spacer(Modifier.size(48.dp))
        }
    }
}

// ---------------- S11 Xác nhận kết quả OCR ----------------
@Composable
fun ConfirmOcrScreen() {
    val c = AppTheme.colors
    val nav = LocalNav.current
    val vm = appViewModel { ConfirmOcrViewModel(finance) }
    val writes = financeWrites()
    val data by vm.data.collectAsStateWithLifecycle()
    var showDatePicker by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(c.bg)) {
        TopBar("Kiểm tra thông tin", onBack = { nav.pop() })
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            AppCard(fill = c.hero, radius = 28.dp, padding = 20.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Đã đọc được 4 trường từ hóa đơn", style = AppType.labelLarge, color = c.onHero, modifier = Modifier.weight(1f))
                    Icon(Icons.Rounded.Receipt, null, tint = c.onHero)
                }
                Spacer(Modifier.height(12.dp))
                Text(vm.store.ifBlank { "Chưa có tên cửa hàng" }, style = AppType.titleCard, color = c.onHero, maxLines = 1)
                Text((vm.amount.toLongOrNull() ?: 0L).vnd(), style = AppType.amountL, color = c.onHero, maxLines = 1)
                Text("07/12/2026 · 08:42", style = AppType.body, color = c.onHero)
            }
            AppCard(fill = c.warningBg) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Rounded.Warning, null, tint = c.warningText, modifier = Modifier.size(20.dp))
                    Text("Kiểm tra lại trước khi lưu. Trường có dấu ⚠ được đọc với độ tin cậy thấp.", style = AppType.body, color = c.warningText)
                }
            }
            AppField("Cửa hàng", vm.store, { vm.store = it }, error = vm.storeError)
            AppField("Số tiền (đ)", vm.amount, vm::onAmount, keyboardType = KeyboardType.Number,
                helper = "Tổng trên hóa đơn: 59.000 đ", error = vm.amountError)
            AppField(
                label = "Ngày ⚠",
                value = FinanceDate.format(vm.day),
                onChange = {},
                helper = "Độ tin cậy thấp, hãy kiểm tra lại",
                error = vm.dateError,
                readOnly = true,
                trailing = {
                    IconButton(onClick = { showDatePicker = true }) {
                        Icon(Icons.Rounded.CalendarMonth, "Chọn ngày", tint = c.textMuted)
                    }
                },
            )
            Text("Danh mục (gợi ý)", style = AppType.labelLarge, color = c.text)
            CategoryGrid(vm.expenseCategories, vm.categoryId) { vm.categoryId = it }
            Text("Ví", style = AppType.labelLarge, color = c.text)
            androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                data.wallets.forEach { AppChip(it.name, vm.walletId == it.id, it.icon) { vm.walletId = it.id } }
            }
        }
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AppButton("Lưu giao dịch", { writes.submit { if (vm.save()) nav.finishScan() } })
            AppButton("Chụp lại", { nav.pop() }, style = BtnStyle.Secondary)
        }
    }
    if (showDatePicker) {
        DayPickerDialog(
            initialDay = vm.day,
            onDismiss = { showDatePicker = false },
            onConfirm = {
                vm.day = it
                showDatePicker = false
            },
        )
    }
}
