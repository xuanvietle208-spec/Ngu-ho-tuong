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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Repeat
import com.example.myapp.ui.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapp.ui.navigation.LocalNav
import com.example.myapp.ui.viewmodel.appViewModel
import com.example.myapp.ui.icon
import com.example.myapp.ui.viewmodel.AddTxnViewModel
import com.example.myapp.ui.viewmodel.ExpenseDeficit
import com.example.myapp.data.TxType
import com.example.myapp.data.vnd
import com.example.myapp.domain.FinanceDate
import com.example.myapp.domain.ScheduleNotice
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
import com.example.myapp.ui.Segmented
import com.example.myapp.ui.TopBar
import com.example.myapp.ui.theme.AppTheme
import com.example.myapp.ui.theme.AppType

private fun grouped(s: String): String = if (s.isEmpty()) "" else s.toLong().vnd().removeSuffix(" đ")

// ---------------- S09 Thêm giao dịch ----------------
@Composable
fun AddTxnScreen(initial: TxType, hideBalance: Boolean, editId: Long? = null) {
    val c = AppTheme.colors
    val nav = LocalNav.current
    val vm = appViewModel { AddTxnViewModel(finance, initial, editId) }
    // Giao dịch đã bị xóa trước khi mở màn sửa: quay lại danh sách.
    if (vm.missing) {
        androidx.compose.runtime.LaunchedEffect(Unit) { nav.pop() }
        return
    }
    val saveLabel = if (vm.isEditing) "Lưu thay đổi" else "Lưu giao dịch"
    val writes = financeWrites()
    fun submit(confirmed: ExpenseDeficit? = null, confirmedEdit: List<ExpenseDeficit>? = null) {
        val entry = nav.current
        writes.submit {
            if (vm.save(confirmed, confirmedEdit) && nav.current === entry) nav.pop()
        }
    }
    val save = { submit() }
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

    val window = LocalWindowInfo.current.containerDpSize
    val shortScreen = window.height < 500.dp
    // Rộng từ 840dp, hoặc rộng từ 560dp mà thấp (điện thoại nằm ngang): chia hai khung.
    val twoPane = window.width >= 840.dp || (window.width >= 560.dp && shortScreen)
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
                        when {
                            !vm.recurring -> "Ngày ${FinanceDate.day(vm.day)} mỗi tháng hoặc ngày cuối tháng nếu tháng ngắn hơn."
                            vm.editingRecurring -> "Các kỳ sau dùng nội dung mới. Kỳ đã ghi giữ nguyên."
                            vm.type == TxType.TRANSFER -> "Kỳ tới ${FinanceDate.format(next)}. App ghi bù khi mở, chờ đến khi ví nguồn đủ tiền."
                            else -> "Kỳ tới ${FinanceDate.format(next)}. App ghi bù khi mở, kể cả khi ví thiếu tiền (sẽ báo nếu ví âm)."
                        },
                        style = AppType.body, color = c.textMuted,
                    )
                }
                Switch(checked = vm.recurring, onCheckedChange = null)
            }
        }
        vm.saveError?.let { Text(it, style = AppType.body, color = c.expense) }
        Spacer(Modifier.height(4.dp))
    }
    Column(Modifier.fillMaxSize().background(c.bg)) {
        if (!typingOnShort) TopBar(if (vm.isEditing) "Sửa giao dịch" else "Giao dịch mới", onBack = { nav.pop() }, navIcon = Icons.Rounded.Close)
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
                    if (shortScreen && !typingOnShort) AppButton(saveLabel, save, Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp).then(closeKeyboardsOnTap))
                }
                if (!typingOnShort) Column(Modifier.width(if (shortScreen) 340.dp else 400.dp).fillMaxHeight()) {
                    Column(Modifier.weight(1f).then(closeKeyboardsOnTap).verticalScroll(rememberScrollState()).padding(start = 8.dp, end = 16.dp, top = 4.dp)) { amountBlock() }
                    if (!shortScreen) AppButton(saveLabel, save, Modifier.padding(16.dp).then(closeKeyboardsOnTap))
                    if (showPad) NumberPad(keyHeight = when { window.height < 400.dp -> 34.dp; shortScreen -> 40.dp; else -> 56.dp }) { vm.onAmount(padInput(vm.amount, it)) }
                }
            }
        } else {
            Column(Modifier.weight(1f).then(closeKeyboardsOnTap).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Segmented(TxType.entries.map { it.label }, t.ordinal) { vm.onType(TxType.entries[it]) }
                amountBlock()
                formBlock()
            }
            AppButton(saveLabel, save, Modifier.padding(16.dp).then(closeKeyboardsOnTap))
            // Bàn phím số riêng cho ô số tiền; không hiện cùng lúc với bàn phím hệ thống (nhập ghi chú).
            if (showPad) NumberPad { vm.onAmount(padInput(vm.amount, it)) }
        }
    }
    vm.pendingEditDeficits?.let { deficits ->
        // Một lần sửa có thể làm âm cả hai ví: liệt kê đủ để người dùng xác nhận đúng những gì sẽ xảy ra.
        androidx.compose.material3.AlertDialog(
            onDismissRequest = vm::cancelDeficit,
            title = { Text(if (deficits.size > 1) "${deficits.size} ví sẽ âm" else "Số dư ví sẽ âm") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    deficits.forEach { d ->
                        Text(
                            if (hideBalance) "• ${d.wallet.name} bị giảm và xuống dưới 0"
                            else "• ${d.wallet.name}: ${d.wallet.balance.vnd()} → ${d.balanceAfter.vnd()}",
                            style = AppType.bodyStrong, color = c.text,
                        )
                    }
                    Text("Bạn vẫn muốn lưu thay đổi này?", style = AppType.body, color = c.textMuted)
                }
            },
            confirmButton = {
                androidx.compose.material3.TextButton({ submit(confirmedEdit = deficits) }) { Text("Vẫn lưu", color = c.expense) }
            },
            dismissButton = { androidx.compose.material3.TextButton(vm::cancelDeficit) { Text("Hủy") } },
        )
    }
    vm.pendingDeficit?.let { preview ->
        DeficitDialog(
            title = "Cảnh báo thâm hụt",
            description = if (hideBalance) "Khoản chi ${preview.amount.vnd()} vượt số dư ví."
                else "Số dư hiện tại là ${preview.wallet.balance.vnd()}.\nBạn sắp chi ${preview.amount.vnd()}.",
            walletName = preview.wallet.name,
            balanceAfter = if (hideBalance) null else preview.balanceAfter,
            balanceLabel = "Số dư sau khi chi",
            message = "Bạn vẫn muốn thêm khoản chi này?",
            confirmLabel = "Vẫn thêm",
            onCancel = vm::cancelDeficit,
            onConfirm = { submit(preview) },
        )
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

/** Báo ngay khi kỳ lặp được ghi làm ví âm, thay vì để người dùng tự phát hiện trong danh sách. */
@Composable
fun ScheduleNoticeDialog(notice: ScheduleNotice, hideBalance: Boolean, onDismiss: () -> Unit) {
    val shown = notice.posted.takeLast(5)
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Repeat, null) },
        title = { Text("Đã ghi giao dịch lặp khi ví thiếu tiền") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                shown.forEach { t ->
                    val amount = if (hideBalance) "" else " · ${t.amount.vnd()}"
                    Text("• ${t.title}$amount · ${FinanceDate.format(t.day)}")
                }
                val more = notice.posted.size - shown.size
                if (more > 0) Text("và $more kỳ khác.")
                notice.overdrawn.forEach { w ->
                    Text(
                        if (hideBalance) "Ví ${w.name} đang âm."
                        else "Ví ${w.name} đang âm ${(-w.balance).vnd()}.",
                        style = AppType.bodyBold,
                    )
                }
                Text("Nạp thêm tiền vào ví, hoặc sửa/xóa giao dịch nếu ghi chưa đúng.", style = AppType.body)
            }
        },
        confirmButton = { androidx.compose.material3.TextButton(onDismiss) { Text("Đã hiểu") } },
    )
}
