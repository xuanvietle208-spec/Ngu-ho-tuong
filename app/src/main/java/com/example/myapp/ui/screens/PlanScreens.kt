@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.example.myapp.ui.screens

import com.example.myapp.domain.FinanceDate
import androidx.compose.material.icons.rounded.NorthEast
import com.example.myapp.ui.HeroStat
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import com.example.myapp.ui.Icon
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapp.ui.navigation.LocalNav
import com.example.myapp.ui.navigation.Route
import com.example.myapp.ui.viewmodel.appViewModel
import com.example.myapp.ui.icon
import com.example.myapp.ui.viewmodel.PlanViewModel
import com.example.myapp.ui.viewmodel.CategoriesViewModel
import com.example.myapp.ui.viewmodel.SecurityViewModel
import com.example.myapp.ui.IconBadge
import com.example.myapp.ui.SmallButton
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.myapp.data.TxType
import com.example.myapp.data.vnd
import com.example.myapp.ui.AppButton
import com.example.myapp.ui.AppCard
import com.example.myapp.ui.AppChip
import com.example.myapp.ui.AppField
import com.example.myapp.ui.AppFab
import com.example.myapp.ui.BtnStyle
import com.example.myapp.ui.ListRow
import com.example.myapp.ui.Segmented
import com.example.myapp.ui.Tone
import com.example.myapp.ui.TopBar
import com.example.myapp.ui.rememberToday
import com.example.myapp.ui.theme.AppTheme
import com.example.myapp.ui.theme.AppType
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.ui.draw.clip
import com.example.myapp.ui.AppIconButton
import com.example.myapp.ui.CATEGORY_ICON_OPTIONS

@Composable
private fun SwitchRow(checked: Boolean, onChange: (Boolean) -> Unit) {
    val c = AppTheme.colors
    Switch(
        checked = checked, onCheckedChange = onChange,
    )
}

// ---------------- S16 Kế hoạch ----------------
@Composable
fun PlanScreen() {
    val c = AppTheme.colors
    val nav = LocalNav.current
    val vm = appViewModel { PlanViewModel(finance) }
    val data by vm.data.collectAsStateWithLifecycle()
    val today = rememberToday()
    val monthData = remember(data, today) {
        data.forMonth(today)
    }
    val seg = vm.segment
    Box(Modifier.fillMaxSize().background(c.bg)) {
        Column(Modifier.fillMaxSize()) {
            TopBar("Kế hoạch", onBack = { nav.pop() })
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 96.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Segmented(listOf("Ngân sách", "Mục tiêu tiết kiệm"), seg) { vm.segment = it }
                if (seg == 0) {
                    val st = monthData.budgetStatuses()
                    val limit = st.sumOf { it.limit }
                    val used = st.sumOf { it.used }
                    AppCard(fill = c.hero, radius = 28.dp, padding = 20.dp) {
                        Text("Ngân sách tháng ${FinanceDate.month(today)} · ${st.size} danh mục", style = AppType.labelLarge, color = c.onHero)
                        Text(limit.vnd(), style = AppType.amountL, color = c.onHero, maxLines = 1)
                        Spacer(Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HeroStat(Icons.Rounded.NorthEast, "Đã chi", used.vnd(), Modifier.weight(1f))
                            HeroStat(Icons.Rounded.Savings, if (used > limit) "Vượt" else "Còn lại", (if (used > limit) used - limit else limit - used).vnd(), Modifier.weight(1f))
                        }
                    }
                    if (data.budgets.isEmpty()) {
                        Text(
                            "Chưa có ngân sách. Bấm + để thêm.",
                            style = AppType.body,
                            color = c.textMuted
                        )
                    }

                    for (status in monthData.budgetStatuses()) {
                        AppCard {
                            Column {
                                BudgetRow(status)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    TextButton(
                                        onClick = {
                                            vm.openEditBudget(status)
                                        }
                                    ) {
                                        Text("Sửa")
                                    }
                                    TextButton(
                                        onClick = {
                                            vm.requestDeleteBudget(status)
                                        }
                                    ) {
                                        Text(
                                            "Xóa",
                                            color = c.expense
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Text(
                        "Ứng dụng cảnh báo khi sử dụng từ 80% hạn mức và báo đỏ khi vượt ngân sách.",
                        style = AppType.body,
                        color = c.textMuted,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                } else {
                    AppCard(fill = c.hero, radius = 28.dp, padding = 20.dp) {
                        Text("Đã tiết kiệm · ${data.goals.size} mục tiêu", style = AppType.labelLarge, color = c.onHero)
                        Text(data.goals.sumOf { it.saved }.vnd(), style = AppType.amountL, color = c.onHero, maxLines = 1)
                        Spacer(Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HeroStat(Icons.Rounded.Flag, "Mục tiêu", data.goals.sumOf { it.target }.vnd(), Modifier.weight(1f))
                            HeroStat(Icons.Rounded.Savings, "Còn thiếu", data.goals.sumOf { (it.target - it.saved).coerceAtLeast(0L) }.vnd(), Modifier.weight(1f))
                        }
                    }
                    if (data.goals.isEmpty()) {
                        Text(
                            "Bạn chưa có mục tiêu tiết kiệm. Bấm + để tạo mục tiêu mới.",
                            style = AppType.body,
                            color = c.textMuted
                        )
                    }
                    data.goals.forEachIndexed { i, g ->
                        val p = g.progress
                        AppCard {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                                    androidx.compose.foundation.Canvas(Modifier.size(64.dp)) {
                                        val sw = 6.dp.toPx()
                                        val tl = androidx.compose.ui.geometry.Offset(sw / 2, sw / 2)
                                        val sz = androidx.compose.ui.geometry.Size(size.width - sw, size.height - sw)
                                        drawArc(c.primaryTint, 0f, 360f, false, tl, sz, style = androidx.compose.ui.graphics.drawscope.Stroke(sw))
                                        drawArc(c.primary, -90f, 360f * p, false, tl, sz, style = androidx.compose.ui.graphics.drawscope.Stroke(sw, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                                    }
                                    Icon(Icons.Rounded.Flag, null, tint = c.primary)
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(g.name, style = AppType.titleCard, color = c.text)
                                    Text("${g.saved.vnd()} / ${g.target.vnd()}", style = AppType.body, color = c.textMuted)
                                }
                                Text(
                                    "${g.percentage}%",
                                    style = AppType.titleScreen,
                                    color = c.primary
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            if (g.isCompleted) {
                                Text(
                                    "Đã hoàn thành mục tiêu",
                                    style = AppType.bodyBold,
                                    color = c.primary
                                )

                            } else {
                                Text(
                                    "Còn thiếu: ${g.remaining.vnd()}",
                                    style = AppType.body,
                                    color = c.textMuted
                                )

                                Spacer(Modifier.height(8.dp))

                                SmallButton(
                                    "Nạp tiền",
                                    { vm.openDeposit(i) },
                                    Modifier.fillMaxWidth(),
                                    icon = Icons.Rounded.Add,
                                    fill = true
                                )
                            }
                            if (g.saved > 0L) {
                                Spacer(Modifier.height(8.dp))

                                SmallButton(
                                    "Rút tiền",
                                    { vm.openWithdraw(i) },
                                    Modifier.fillMaxWidth(),
                                    fill = false
                                )
                            }
                            if (g.saved == 0L) {
                                TextButton(
                                    onClick = {
                                        vm.requestDeleteGoal(g)
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        "Xóa mục tiêu",
                                        color = c.expense
                                    )
                                }
                            }
                        }
                    }
                    AppCard(fill = c.primaryTint, radius = 16.dp) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Rounded.Info, null, tint = c.onTint, modifier = Modifier.size(20.dp))
                            Text("Tiền nạp vào mục tiêu được chuyển khỏi ví nhưng không tính là khoản chi trong báo cáo.", style = AppType.body, color = c.onTint)
                        }
                    }
                }
            }
        }
        if (seg == 0 && vm.freeCategories(data).isNotEmpty()) {
            AppFab(
                onClick = vm::openAddBudget,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp),
                label = "Thêm ngân sách"
            )
        }
        if (seg == 1) {
            AppFab(
                onClick = vm::openAddGoal,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp),
                label = "Tạo mục tiêu"
            )
        }
    }
    if (vm.budgetDialogOpen) {

        val free = vm.freeCategories(data)
        val editing = vm.editingBudget

        AlertDialog(
            onDismissRequest = vm::closeBudgetDialog,

            title = {
                Text(
                    if (editing == null)
                        "Thêm ngân sách"
                    else
                        "Sửa ngân sách"
                )
            },

            text = {
                Column(
                    verticalArrangement =
                        Arrangement.spacedBy(12.dp)
                ) {

                    if (editing == null) {

                        FlowRow(
                            horizontalArrangement =
                                Arrangement.spacedBy(8.dp)
                        ) {

                            free.forEach { category ->

                                AppChip(
                                    category.name,
                                    vm.budgetCategory == category.id
                                ) {
                                    vm.selectBudgetCategory(category.id)
                                }
                            }
                        }

                    } else {

                        Text(
                            editing.category.name,
                            style = AppType.bodyBold,
                            color = c.text
                        )
                    }

                    AppField(
                        label = "Hạn mức (đ)",
                        value = vm.budgetLimit,
                        onChange = vm::onBudgetLimit,
                        keyboardType = KeyboardType.Number,
                        placeholder = "2000000",
                        error = vm.budgetError
                    )
                }
            },

            confirmButton = {
                TextButton(
                    onClick = { vm.saveBudget() },
                    enabled = editing != null || free.isNotEmpty()
                ) {
                    Text("Lưu")
                }
            },

            dismissButton = {
                TextButton(
                    onClick = vm::closeBudgetDialog
                ) {
                    Text("Hủy")
                }
            }
        )
    }

    // Hộp thoại xác nhận xóa ngân sách
    vm.deletingBudget?.let { budget ->
        AlertDialog(
            onDismissRequest = vm::cancelDeleteBudget,
            title = {
                Text("Xóa ngân sách")
            },
            text = {
                Text(
                    "Bạn có chắc muốn xóa ngân sách " +
                            "${budget.category.name}?\n\n" +
                            "Các giao dịch đã ghi vẫn được giữ nguyên."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = vm::confirmDeleteBudget
                ) {
                    Text(
                        "Xóa",
                        color = c.expense
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = vm::cancelDeleteBudget
                ) {
                    Text("Hủy")
                }
            }
        )
    }

    vm.deletingGoal?.let { goal ->
        AlertDialog(
            onDismissRequest = vm::cancelDeleteGoal,
            title = {
                Text("Xóa mục tiêu")
            },
            text = {

                Column(
                    verticalArrangement =
                        Arrangement.spacedBy(8.dp)
                ) {

                    Text(
                        "Bạn có chắc muốn xóa mục tiêu ${goal.name}?"
                    )

                    vm.deleteGoalError?.let { error ->

                        Text(
                            error,
                            color = c.expense
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { vm.confirmDeleteGoal() }
                ) {
                    Text(
                        "Xóa",
                        color = c.expense
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = vm::cancelDeleteGoal
                ) {
                    Text("Hủy")
                }
            }
        )
    }

    if (vm.goalDialogOpen) {
        AlertDialog(
            onDismissRequest = vm::closeGoalDialog,
            title = {
                Text("Tạo mục tiêu tiết kiệm")
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(
                        rememberScrollState()
                    ),
                    verticalArrangement =
                        Arrangement.spacedBy(12.dp)
                ) {
                    AppField(
                        label = "Tên mục tiêu",
                        value = vm.goalName,
                        onChange = vm::onGoalName,
                        placeholder = "Mua laptop",
                        error = vm.goalNameError
                    )

                    AppField(
                        label = "Số tiền mục tiêu (đ)",
                        value = vm.goalTarget,
                        onChange = vm::onGoalTarget,
                        keyboardType = KeyboardType.Number,
                        placeholder = "20000000",
                        error = vm.goalTargetError
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { vm.saveGoal() }
                ) {
                    Text("Tạo")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = vm::closeGoalDialog
                ) {
                    Text("Hủy")
                }
            }
        )
    }

    vm.depositIndex?.let {
        val goal = vm.selectedGoal

        if (goal != null) {
            val selectedWallet = data.wallets.firstOrNull {
                it.id == vm.depositWalletId
            }
            AlertDialog(
                onDismissRequest = vm::closeDeposit,
                title = {
                    Text(
                        if (vm.isWithdrawing)
                            "Rút tiền: ${goal.name}"
                        else
                            "Nạp tiền: ${goal.name}"
                    )
                },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(
                            rememberScrollState()
                        ),
                        verticalArrangement =
                            Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            if (vm.isWithdrawing)
                                "Có thể rút: ${goal.saved.vnd()}"
                            else
                                "Còn thiếu: ${goal.remaining.vnd()}",
                            style = AppType.bodyBold
                        )
                        Text(
                            if (vm.isWithdrawing)
                                "Chọn ví nhận"
                            else
                                "Chọn ví nguồn",
                            style = AppType.body
                        )

                        FlowRow(
                            horizontalArrangement =
                                Arrangement.spacedBy(8.dp)
                        ) {
                            data.wallets.forEach { wallet ->
                                AppChip(
                                    wallet.name,
                                    vm.depositWalletId == wallet.id
                                ) {
                                    vm.selectDepositWallet(wallet.id)
                                }
                            }
                        }

                        selectedWallet?.let { wallet ->
                            Text(
                                "Số dư: ${wallet.balance.vnd()}",
                                style = AppType.body,
                                color = c.textMuted
                            )
                        }

                        AppField(
                            label = "Số tiền (đ)",
                            value = vm.depositAmount,
                            onChange = vm::onDepositAmount,
                            keyboardType = KeyboardType.Number,
                            placeholder = "500000",
                            error = vm.depositError
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = { vm.saveDeposit() },
                        enabled = selectedWallet != null
                    ) {
                        Text(
                            if (vm.isWithdrawing) "Rút" else "Nạp"
                        )
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = vm::closeDeposit
                    ) {
                        Text("Hủy")
                    }
                }
            )
        }
    }
}

// ---------------- S19 Danh mục ----------------
@Composable
fun CategoriesScreen() {
    val c = AppTheme.colors
    val nav = LocalNav.current
    val vm = appViewModel { CategoriesViewModel(finance) }
    val data by vm.data.collectAsStateWithLifecycle()
    val today = rememberToday()
    val monthData = remember(data, today) { data.forMonth(today) }
    val type = vm.type
    val list = remember(data, type) { data.effectiveCategories.filter { it.type == type } }

    Box(Modifier.fillMaxSize().background(c.bg)) {
        Column(Modifier.fillMaxSize()) {
            TopBar("Danh mục", onBack = { nav.pop() })
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Segmented(listOf("Chi tiêu", "Thu nhập"), vm.segment) { vm.segment = it }
                AppCard(padding = 0.dp) {
                    list.forEach { cat ->
                        ListRow(
                            icon = cat.icon,
                            title = cat.name,
                            subtitle = if (type == TxType.EXPENSE) "Đã chi ${monthData.spent(cat.id).vnd()} tháng này" else null,
                            tone = if (type == TxType.EXPENSE) Tone.Warning else Tone.Primary,
                            trailing = {
                                Row {
                                    AppIconButton(Icons.Rounded.Edit, "Sửa", { vm.openEdit(cat) })
                                    AppIconButton(Icons.Rounded.Delete, "Xóa", { vm.requestDelete(cat) }, tint = c.expense)
                                }
                            }
                        )
                    }
                }
            }
        }
        AppFab(
            onClick = vm::openAdd,
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
            label = "Thêm danh mục"
        )
    }

    // Hộp thoại Thêm / Sửa danh mục kèm lưới 42 icon
    if (vm.dialogOpen) {
        AlertDialog(
            onDismissRequest = vm::closeDialog,
            title = { Text(if (vm.editingCategory == null) "Thêm danh mục" else "Sửa danh mục") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AppField(
                        label = "Tên danh mục",
                        value = vm.categoryName,
                        onChange = vm::onNameChange,
                        placeholder = "Ví dụ: Bóng đá, Trà sữa...",
                        error = vm.dialogError
                    )
                    Text("Chọn biểu tượng", style = AppType.bodyBold, color = c.textMuted)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CATEGORY_ICON_OPTIONS.forEach { (key, iconVector) ->
                            val selected = vm.selectedIconKey == key
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) c.primaryTint else c.containerHigh)
                                    .border(
                                        width = if (selected) 2.dp else 0.dp,
                                        color = if (selected) c.primary else androidx.compose.ui.graphics.Color.Transparent,
                                        shape = CircleShape
                                    )
                                    .clickable { vm.selectIcon(key) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = iconVector,
                                    contentDescription = key,
                                    tint = if (selected) c.onTint else c.textMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = vm::saveCategory) { Text("Lưu") }
            },
            dismissButton = {
                TextButton(onClick = vm::closeDialog) { Text("Hủy") }
            }
        )
    }

    // Hộp thoại Xác nhận xóa danh mục
    vm.deletingCategory?.let { cat ->
        AlertDialog(
            onDismissRequest = vm::cancelDelete,
            title = { Text("Xóa danh mục") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Bạn có chắc muốn xóa danh mục “${cat.name}”?")
                    vm.deleteError?.let { Text(it, color = c.expense) }
                }
            },
            confirmButton = {
                TextButton(onClick = vm::confirmDelete) { Text("Xóa", color = c.expense) }
            },
            dismissButton = {
                TextButton(onClick = vm::cancelDelete) { Text("Hủy") }
            }
        )
    }
}

// ---------------- S20 Bảo mật ----------------
@Composable
fun SecurityScreen() {
    val c = AppTheme.colors
    val nav = LocalNav.current
    val vm = appViewModel { SecurityViewModel(settings) }
    val settings by vm.settings.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().background(c.bg)) {
        TopBar("Bảo mật", onBack = { nav.pop() })
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            AppCard(fill = c.hero, radius = 28.dp, padding = 20.dp) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Box(Modifier.size(56.dp).clip(CircleShape).background(c.card), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Lock, null, tint = c.primary)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Khóa ứng dụng", style = AppType.labelLarge, color = c.onHero)
                        Text(if (settings.pinEnabled) "Đang bật" else "Đang tắt", style = AppType.titleScreen, color = c.onHero)
                        Text(
                            when { !settings.pinEnabled -> "Ai cầm máy cũng mở được app"; settings.biometricEnabled -> "Mã PIN hoặc vân tay"; else -> "Chỉ dùng mã PIN" },
                            style = AppType.body, color = c.onHero,
                        )
                    }
                }
            }
            AppCard(padding = 0.dp) {
                ListRow(Icons.Rounded.Lock, "Khóa ứng dụng bằng mã PIN", "Hỏi mã PIN mỗi khi mở ứng dụng", Tone.Info) { SwitchRow(settings.pinEnabled) { vm.setPin(it) } }
                ListRow(Icons.Rounded.Fingerprint, "Mở khóa bằng vân tay", if (settings.pinEnabled) "Dùng sinh trắc học thay cho PIN" else "Bật mã PIN trước", Tone.Info) {
                    SwitchRow(settings.biometricEnabled) { vm.setBiometric(it) }
                }
            }
            AppButton("Xem thử màn hình mở khóa", { nav.push(Route.Lock) }, style = BtnStyle.Secondary, icon = Icons.Rounded.Lock)
            Text("Dữ liệu tài chính được lưu trên thiết bị và chỉ đồng bộ khi bạn đã đăng nhập.", style = AppType.body, color = c.textMuted)
        }
    }
}
