package com.example.myapp.ui.screens

import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import com.example.myapp.ui.rememberToday
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import com.example.myapp.ui.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapp.data.Wallet
import com.example.myapp.data.vnd
import com.example.myapp.data.vndSigned
import com.example.myapp.ui.AmountBox
import com.example.myapp.ui.AppButton
import com.example.myapp.ui.NumberPad
import com.example.myapp.ui.SheetRow
import com.example.myapp.ui.AppCard
import com.example.myapp.ui.AppChip
import com.example.myapp.ui.AppField
import com.example.myapp.ui.AppIconButton
import com.example.myapp.ui.Divider
import com.example.myapp.ui.PillToggle
import com.example.myapp.ui.TopBar
import com.example.myapp.ui.TxnRow
import com.example.myapp.ui.icon
import com.example.myapp.ui.navigation.LocalNav
import com.example.myapp.ui.navigation.Route
import com.example.myapp.ui.theme.AppTheme
import com.example.myapp.ui.theme.AppType
import com.example.myapp.ui.viewmodel.AddWalletViewModel
import com.example.myapp.ui.viewmodel.WalletDetailViewModel
import com.example.myapp.ui.viewmodel.WalletMoveViewModel
import com.example.myapp.ui.viewmodel.WalletsViewModel
import com.example.myapp.ui.viewmodel.appViewModel
import kotlin.math.roundToLong

// ---------------- Thẻ ví ----------------

/**
 * Sáu cặp màu chuyển cho thẻ ví, lấy theo thứ tự ví. Chữ trên thẻ luôn trắng:
 * mọi màu đạt tối thiểu 4.5:1 với chữ trắng, kể cả chỗ có hình tròn trang trí mờ 8%.
 */
private val cardGradients = listOf(
    Color(0xFF2360E6) to Color(0xFF1D4ED8), // xanh dương
    Color(0xFFC2410C) to Color(0xFF9A3412), // cam đậm
    Color(0xFF7E22CE) to Color(0xFF6B21A8), // tím
    Color(0xFF047857) to Color(0xFF065F46), // lục
    Color(0xFFBE185D) to Color(0xFF9D174D), // hồng
    Color(0xFF0F766E) to Color(0xFF115E59), // ngọc
)

private fun kindLabel(key: String) = when (key) {
    "cash" -> "Tiền mặt"
    "bank" -> "Ngân hàng"
    else -> "Ví điện tử"
}

/** Thẻ ví chuyển màu: tên và loại ví ở trên, số dư lớn ở giữa, hai thông tin phụ ở dưới. */
@Composable
private fun WalletCard(
    name: String,
    icon: ImageVector,
    balance: String,
    footLeft: Pair<String, String>,
    footRight: Pair<String, String>,
    colorIndex: Int,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val (from, to) = cardGradients[Math.floorMod(colorIndex, cardGradients.size)]
    val white = Color.White
    Column(
        modifier.fillMaxWidth().height(188.dp).clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(from, to)))
            .drawBehind {
                // Các vòng tròn trang trí mờ (giống họa tiết trên thẻ ở ảnh mẫu)
                drawCircle(white.copy(alpha = 0.08f), size.width * 0.45f, Offset(size.width * 0.95f, size.height * 0.05f))
                drawCircle(white.copy(alpha = 0.08f), size.width * 0.32f, Offset(size.width * 0.15f, size.height * 1.15f))
                drawCircle(white.copy(alpha = 0.55f), 15.dp.toPx(), Offset(size.width - 58.dp.toPx(), size.height - 38.dp.toPx()))
                drawCircle(white.copy(alpha = 0.3f), 15.dp.toPx(), Offset(size.width - 38.dp.toPx(), size.height - 38.dp.toPx()))
            }
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClickLabel = "Xem chi tiết $name", onClick = onClick) else Modifier)
            .padding(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(name, style = AppType.titleCard, color = white, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Icon(icon, null, tint = white, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.weight(1f))
        Text(balance, style = AppType.amountL, color = white, maxLines = 1)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
            for ((label, value) in listOf(footLeft, footRight)) {
                Column {
                    Text(label, style = AppType.caption, color = white)
                    Text(value, style = AppType.bodyBold, color = white, maxLines = 1)
                }
            }
        }
    }
}

/** Nhãn nhỏ nền xanh cạnh tên ví (giống nhãn "Active" ở ảnh mẫu). */
@Composable
private fun KindBadge(text: String) {
    val c = AppTheme.colors
    Text(
        text, style = AppType.caption, color = c.onPrimary,
        modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(c.primary).padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

// ---------------- Danh sách ví ----------------

@Composable
fun WalletsScreen(hide: Boolean) {
    val c = AppTheme.colors
    val nav = LocalNav.current
    val vm = appViewModel { WalletsViewModel(finance) }
    val data by vm.data.collectAsStateWithLifecycle()
    val counts = remember(data.txns) {
        val result = mutableMapOf<String, Int>()
        fun count(id: String) { result[id] = (result[id] ?: 0) + 1 }
        data.txns.forEach { t ->
            count(t.walletId)
            t.toWalletId?.takeIf { it != t.walletId }?.let(::count)
        }
        result
    }
    Column(Modifier.fillMaxSize().background(c.bg)) {
        TopBar("Ví của tôi", onBack = { nav.pop() })
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Text("${data.wallets.size} ví · tổng số dư ${if (hide) "••••••" else data.totalBalance.vnd()}", style = AppType.body, color = c.textMuted)
            }
            itemsIndexed(data.wallets, key = { _, w -> w.id }) { i, w ->
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(w.name, style = AppType.titleCard, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                            // Ví đặt tên trùng loại ("Tiền mặt") thì bỏ nhãn loại cho khỏi lặp chữ.
                            if (!w.name.equals(kindLabel(w.iconKey), ignoreCase = true)) KindBadge(kindLabel(w.iconKey))
                        }
                        AppIconButton(Icons.Rounded.MoreHoriz, "Cài đặt ${w.name}", { nav.push(Route.WalletDetail(w.id, openSettings = true)) }, tint = c.text)
                    }
                    WalletCard(
                        w.name, w.icon, if (hide) "••••••" else w.balance.vnd(),
                        "Loại ví" to kindLabel(w.iconKey),
                        "Giao dịch" to "${counts[w.id] ?: 0}",
                        colorIndex = i,
                        onClick = { nav.push(Route.WalletDetail(w.id)) },
                    )
                }
                if (i < data.wallets.lastIndex) Divider()
            }
            item {
                AppButton("Thêm ví", { nav.push(Route.AddWallet) }, icon = Icons.Rounded.Add)
            }
        }
    }
}

// ---------------- Chi tiết ví ----------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletDetailScreen(id: String, openSettings: Boolean, hide: Boolean) {
    val c = AppTheme.colors
    val nav = LocalNav.current
    val vm = appViewModel { WalletDetailViewModel(finance, id, openSettings) }
    val writes = financeWrites()
    val data by vm.data.collectAsStateWithLifecycle()
    val index = data.wallets.indexOfFirst { it.id == id }
    if (index < 0) {
        LaunchedEffect(Unit) { nav.pop() } // ví vừa bị xóa
        return
    }
    val w = data.wallets[index]
    val today = rememberToday()
    val month = remember(data, today, vm) { vm.month(data, today) }
    val count = remember(data, id) { data.walletTxnCount(id) }
    val balance = if (hide) "••••••" else w.balance.vnd()
    val txns by androidx.compose.runtime.produceState<List<com.example.myapp.data.Txn>?>(
        null, vm, data, vm.tab,
    ) {
        if (vm.tab == 1) {
            value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { vm.txns(data) }
        }
    }
    Column(Modifier.fillMaxSize().background(c.bg)) {
        TopBar(w.name, onBack = { nav.pop() }, actions = {
            AppIconButton(Icons.Rounded.Settings, "Cài đặt ví", { vm.sheet = true }, tint = c.text, filled = true)
        })
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PillToggle("Chi tiết", vm.tab == 0, Modifier.weight(1f)) { vm.tab = 0 }
                    PillToggle("Giao dịch", vm.tab == 1, Modifier.weight(1f)) { vm.tab = 1 }
                }
            }
            if (vm.tab == 0) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(if (!hide && w.balance < 0) "Thâm hụt" else "Số dư", style = AppType.bodyStrong, color = c.textMuted, modifier = Modifier.weight(1f))
                            Text(balance, style = AppType.titleScreen, color = if (!hide && w.balance < 0) c.expense else c.text)
                        }
                        WalletCard(
                            w.name, w.icon, balance,
                            "Loại ví" to kindLabel(w.iconKey),
                            "Giao dịch" to "${count}",
                            colorIndex = index,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            ActionTile(Icons.Rounded.SouthWest, "Nạp tiền", c.pastels[4], Modifier.weight(1f)) { nav.push(Route.WalletMove(id, incoming = true)) }
                            ActionTile(Icons.Rounded.NorthEast, "Chuyển đi", c.pastels[7], Modifier.weight(1f)) { nav.push(Route.WalletMove(id, incoming = false)) }
                        }
                        AppCard(radius = 24.dp) {
                            Text("Tháng ${today / 100 % 100}", style = AppType.titleCard, color = c.text)
                            Spacer(Modifier.height(12.dp))
                            Divider()
                            StatLine("Tiền vào", if (hide) "••••" else month.incoming.let { if (it == 0L) it.vnd() else it.vndSigned(true) })
                            StatLine("Tiền ra", if (hide) "••••" else month.outgoing.let { if (it == 0L) it.vnd() else it.vndSigned(false) })
                            StatLine("Số giao dịch", "${month.count}")
                        }
                    }
                }
            } else if (txns == null) {
                item { androidx.compose.material3.LinearProgressIndicator(Modifier.fillMaxWidth()) }
            } else if (txns.isNullOrEmpty()) {
                item {
                    Text("Ví này chưa có giao dịch nào.", style = AppType.body, color = c.textMuted, modifier = Modifier.padding(4.dp))
                }
            } else {
                items(txns.orEmpty(), key = { it.id }) { t ->
                    AppCard(radius = 20.dp, padding = 0.dp) { TxnRow(t, data.wallets, data.effectiveCategories, hide) }
                }
            }
        }
    }

    if (vm.sheet) {
        ModalBottomSheet(
            onDismissRequest = { vm.sheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = c.card,
        ) {
            Text("Cài đặt ${w.name}", style = AppType.titleCard, color = c.text, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp))
            Divider()
            SheetRow(Icons.Rounded.SouthWest, "Nạp tiền vào ví") { vm.sheet = false; nav.push(Route.WalletMove(id, incoming = true)) }
            SheetRow(Icons.Rounded.NorthEast, "Chuyển sang ví khác") { vm.sheet = false; nav.push(Route.WalletMove(id, incoming = false)) }
            SheetRow(Icons.Rounded.Edit, "Đổi tên ví") { vm.startRename(w.name) }
            SheetRow(Icons.Rounded.Delete, "Xóa ví", danger = true) { vm.sheet = false; vm.deleting = true }
            Spacer(Modifier.height(24.dp))
        }
    }
    if (vm.renaming) {
        AlertDialog(
            onDismissRequest = { vm.renaming = false },
            title = { Text("Đổi tên ví") },
            text = { AppField("Tên ví", vm.newName, { vm.newName = it }) },
            confirmButton = { TextButton({ writes.submit { vm.saveRename() } }) { Text("Lưu") } },
            dismissButton = { TextButton({ vm.renaming = false }) { Text("Hủy") } },
        )
    }
    if (vm.deleting) {
        val can = vm.canDelete(data)
        AlertDialog(
            onDismissRequest = { vm.deleting = false },
            title = { Text(if (can) "Xóa ví ${w.name}?" else "Chưa thể xóa ví") },
            text = {
                if (can) {
                    Text("Ví sẽ bị xóa khỏi danh sách. Không thể hoàn tác.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(
                            Modifier.fillMaxWidth().background(c.container, RoundedCornerShape(16.dp)).padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(w.name, style = AppType.bodyBold, color = c.text)
                            Text(
                                balance, style = AppType.titleScreen,
                                color = if (!hide && w.balance < 0) c.expense else c.text,
                            )
                            Text("${count} giao dịch", style = AppType.body, color = c.textMuted)
                        }
                        Text("Chỉ có thể xóa ví khi số dư bằng 0 đ và ví không có giao dịch.")
                    }
                }
            },
            confirmButton = {
                if (can) TextButton({ writes.submit { vm.delete() } }) { Text("Xóa", color = c.expense) }
                else TextButton({ vm.deleting = false }) { Text("Đã hiểu") }
            },
            dismissButton = { if (can) TextButton({ vm.deleting = false }) { Text("Hủy") } },
        )
    }
}

@Composable
private fun ActionTile(icon: ImageVector, label: String, tone: Pair<Color, Color>, modifier: Modifier, onClick: () -> Unit) {
    val c = AppTheme.colors
    Row(
        modifier.heightIn(min = 72.dp).clip(RoundedCornerShape(20.dp)).background(c.card)
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(44.dp).clip(CircleShape).background(tone.first), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = tone.second, modifier = Modifier.size(20.dp))
        }
        Text(label, style = AppType.bodyBold, color = c.text)
    }
}

@Composable
private fun StatLine(label: String, value: String) {
    val c = AppTheme.colors
    Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = AppType.body, color = c.textMuted, modifier = Modifier.weight(1f))
        Text(value, style = AppType.bodyBold, color = c.text)
    }
}

// ---------------- Nạp tiền / chuyển đi ----------------

@Composable
fun WalletMoveScreen(id: String, incoming: Boolean) {
    val c = AppTheme.colors
    val nav = LocalNav.current
    val vm = appViewModel { WalletMoveViewModel(finance, id, incoming) }
    val writes = financeWrites()
    val data by vm.data.collectAsStateWithLifecycle()
    val index = data.wallets.indexOfFirst { it.id == id }
    val w = data.wallets.getOrNull(index) ?: return
    val others = data.wallets.filter { it.id != id }
    val max = vm.max(data).coerceAtMost(com.example.myapp.ui.viewmodel.MAX_AMOUNT)
    val error = vm.error(data)
    Column(Modifier.fillMaxSize().background(c.bg)) {
        TopBar(if (incoming) "Nạp tiền vào ${w.name}" else "Chuyển từ ${w.name}", onBack = { nav.pop() })
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            WalletCard(
                w.name, w.icon, w.balance.vnd(),
                "Loại ví" to kindLabel(w.iconKey),
                "Sau khi ${if (incoming) "nạp" else "chuyển"}" to (if (incoming) w.balance + vm.amount else w.balance - vm.amount).vnd(),
                colorIndex = index,
            )
            Text(if (incoming) "Lấy tiền từ ví" else "Chuyển đến ví", style = AppType.labelLarge, color = c.text)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                others.forEach { o -> AppChip("${o.name} · ${o.balance.vnd()}", vm.otherId == o.id) { vm.otherId = o.id } }
            }
            Text("Số tiền", style = AppType.labelLarge, color = c.text)
            AmountBox(vm.amount.vnd(), isError = error != null && vm.amount > 0)
            AmountSlider(vm.amount, max) { vm.setFromSlider(it) }
            if (error != null && (vm.amount > 0 || others.isEmpty())) Text(error, style = AppType.caption, color = c.expense)
        }
        AppButton(
            "Tiếp tục", { writes.submit { if (vm.save()) nav.pop() } },
            Modifier.padding(16.dp), enabled = vm.amount > 0 && error == null,
        )
        NumberPad(onKey = vm::key)
    }
}

/** Thanh kéo chọn nhanh số tiền, bước 10.000 đ; hiện mốc 0 và mốc tối đa ở hai đầu. */
@Composable
private fun AmountSlider(value: Long, max: Long, onChange: (Long) -> Unit) {
    val c = AppTheme.colors
    if (max <= 0) return
    Column {
        Slider(
            value = value.coerceIn(0, max).toFloat(),
            onValueChange = { onChange(((it / 10_000f).roundToLong() * 10_000).coerceIn(0, max)) },
            valueRange = 0f..max.toFloat(),
            colors = SliderDefaults.colors(thumbColor = c.primary, activeTrackColor = c.primary, inactiveTrackColor = c.primaryTint),
        )
        Row {
            Text("0 đ", style = AppType.caption, color = c.textMuted, modifier = Modifier.weight(1f))
            Text(max.vnd(), style = AppType.caption, color = c.textMuted)
        }
    }
}

// ---------------- Tạo ví ----------------

@Composable
fun AddWalletScreen() {
    val c = AppTheme.colors
    val nav = LocalNav.current
    val vm = appViewModel { AddWalletViewModel(finance) }
    val writes = financeWrites()
    val data by vm.data.collectAsStateWithLifecycle()
    val preview = Wallet("new", vm.name, vm.balance, vm.kind)
    Column(Modifier.fillMaxSize().background(c.bg)) {
        TopBar("Tạo ví mới", onBack = { nav.pop() })
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            WalletCard(
                vm.name.ifBlank { "Ví mới" }, preview.icon, vm.balance.vnd(),
                "Loại ví" to kindLabel(vm.kind), "Giao dịch" to "0",
                colorIndex = data.wallets.size,
            )
            Text("Loại ví", style = AppType.labelLarge, color = c.text)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("cash", "bank", "wallet").forEach { k -> AppChip(kindLabel(k), vm.kind == k) { vm.kind = k } }
            }
            AppField("Tên ví", vm.name, { vm.name = it }, placeholder = "Ví dụ: ZaloPay", error = vm.nameError)
            AppField(
                "Số dư ban đầu (đ)", if (vm.balance == 0L) "" else vm.balance.toString(), vm::onBalanceText,
                placeholder = "0", keyboardType = KeyboardType.Number, error = vm.balanceError,
            )
            AmountSlider(vm.balance, 50_000_000L) { vm.setFromSlider(it) }
        }
        AppButton("Tạo ví", { writes.submit { if (vm.save()) nav.pop() } }, Modifier.padding(16.dp))
    }
}
