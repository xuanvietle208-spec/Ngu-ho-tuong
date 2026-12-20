@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.example.myapp.ui.screens

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.material.icons.rounded.QrCodeScanner
import com.example.myapp.ui.PastelBadge
import com.example.myapp.ui.pastelFor
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapp.ui.navigation.LocalNav
import com.example.myapp.ui.navigation.Route
import com.example.myapp.ui.viewmodel.appViewModel
import com.example.myapp.domain.Catalog
import com.example.myapp.ui.viewmodel.GroupsViewModel
import com.example.myapp.ui.viewmodel.GroupDetailViewModel
import com.example.myapp.ui.viewmodel.AddGroupExpenseViewModel
import com.example.myapp.ui.viewmodel.AddGroupViewModel
import com.example.myapp.ui.viewmodel.JoinGroupViewModel
import com.example.myapp.ui.ListRow
import com.example.myapp.ui.SmallButton
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import com.example.myapp.ui.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.myapp.data.SharedGroupsState
import com.example.myapp.data.TxType
import com.example.myapp.data.vnd
import com.example.myapp.data.vndSigned
import com.example.myapp.ui.AppButton
import com.example.myapp.ui.AppCard
import com.example.myapp.ui.AppIconButton
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import com.example.myapp.ui.AppChip
import com.example.myapp.ui.AppField
import com.example.myapp.ui.AppFab
import com.example.myapp.ui.BtnStyle
import com.example.myapp.ui.CategoryGrid
import com.example.myapp.ui.Divider
import com.example.myapp.ui.HeroStat
import com.example.myapp.ui.IconBadge
import com.example.myapp.ui.SectionHeader
import com.example.myapp.ui.Tone
import com.example.myapp.ui.TopBar
import com.example.myapp.ui.icon
import com.example.myapp.ui.theme.AppTheme
import com.example.myapp.ui.theme.AppType
import com.example.myapp.data.GroupInvite
import com.example.myapp.data.INVITE_TTL_MS
import com.example.myapp.data.activeJoinRequests
import com.example.myapp.data.expiresAtMillis
import com.example.myapp.data.isActiveAt
import com.example.myapp.data.InviteInbox
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import com.example.myapp.ui.viewmodel.OnlineGroupDetailViewModel
import com.example.myapp.ui.viewmodel.OnlineDetailState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.myapp.data.ExpenseBook
import com.example.myapp.data.OnlineExpense
import com.example.myapp.ui.viewmodel.OnlineExpenseViewModel
import com.example.myapp.data.SharedGroup
import com.example.myapp.data.Transfer
import com.example.myapp.data.summary
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import com.example.myapp.data.DebtSummary
import com.example.myapp.data.canLeave
import com.example.myapp.data.canRemove
import com.example.myapp.data.fits
import com.example.myapp.data.allows
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Info
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.width
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private val avatarTones = listOf(Tone.Primary, Tone.Accent, Tone.Warning, Tone.Info)

@Composable
private fun MemberAvatar(name: String, index: Int) {
    val c = AppTheme.colors
    val (bg, fg) = pastelFor(name)
    Box(Modifier.size(40.dp).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
        Text(name.first().uppercase(), style = AppType.titleCard, color = fg)
    }
}

/** Nút viên thuốc nền trắng, icon và chữ xanh, dùng cho hai việc chính ở màn Nhóm. */
@Composable
private fun GroupAction(icon: ImageVector, label: String, modifier: Modifier, onClick: () -> Unit) {
    val c = AppTheme.colors
    // Icon trên, chữ dưới như ba nút ở trang chủ: nhãn dài không bị cắt trên màn hẹp
    Column(
        modifier.heightIn(min = 72.dp).clip(RoundedCornerShape(22.dp)).background(c.card).clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, null, tint = c.primary, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(4.dp))
        Text(label, style = AppType.labelLarge, color = c.primary, textAlign = TextAlign.Center)
    }
}

/** Thẻ một nhóm: icon phẳng, tên, dòng phụ, mũi tên; hàng dưới tùy loại nhóm. */
@Composable
private fun GroupCard(name: String, subtitle: String, onClick: () -> Unit, footer: @Composable RowScope.() -> Unit) {
    val c = AppTheme.colors
    AppCard(Modifier.clip(RoundedCornerShape(20.dp)).clickable(onClick = onClick)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Rounded.Groups, null, tint = c.primary, modifier = Modifier.size(28.dp))
            Column(Modifier.weight(1f)) {
                Text(name, style = AppType.titleCard, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = AppType.body, color = c.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, content = footer)
    }
}

/** Ô số liệu nền trắng, chỉ số tiền mang màu. */
@Composable
private fun GroupStat(label: String, value: String, color: Color, modifier: Modifier) {
    val c = AppTheme.colors
    Column(modifier.clip(RoundedCornerShape(18.dp)).background(c.card).padding(horizontal = 14.dp, vertical = 12.dp)) {
        Text(label, style = AppType.caption, color = c.textMuted, maxLines = 1)
        Text(value, style = AppType.bodyBold, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Dòng thông báo trạng thái: nền xanh nhạt, hoặc nền đỏ nhạt khi là lỗi. */
@Composable
private fun Notice(text: String, error: Boolean = false, icon: ImageVector = Icons.Rounded.Info) {
    val c = AppTheme.colors
    val (bg, fg) = if (error) c.errorContainer to c.onErrorContainer else c.primaryDeep to c.onDeep
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(bg).padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = fg, modifier = Modifier.size(20.dp))
        Text(text, style = AppType.body, color = fg)
    }
}

/** Thẻ trống của một khu nhóm. */
@Composable
private fun GroupEmpty(title: String, body: String) {
    val c = AppTheme.colors
    AppCard {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Rounded.Groups, null, tint = c.primary, modifier = Modifier.size(28.dp))
            Text(title, style = AppType.bodyBold, color = c.text, textAlign = TextAlign.Center)
            Text(body, style = AppType.body, color = c.textMuted, textAlign = TextAlign.Center)
        }
    }
}

// ---------------- S12 Danh sách nhóm ----------------
@Composable
fun GroupsScreen() {
    val c = AppTheme.colors

    val nav = LocalNav.current

    val vm = appViewModel {
        GroupsViewModel(
            finance,
            sharedGroups
        )
    }

    val data by vm.data.collectAsStateWithLifecycle()

    val onlineState by vm.onlineGroups
        .collectAsStateWithLifecycle(
            initialValue = SharedGroupsState.Loading
        )

    val inviteVm = appViewModel {
        JoinGroupViewModel(groupInvites)
    }

    val inbox by inviteVm.inbox
        .collectAsStateWithLifecycle(
            initialValue = InviteInbox()
        )
    // Đồng hồ chạy đúng lúc yêu cầu kế tiếp hết hạn, để số trên thẻ tự giảm mà không cần tải lại.
    val now = rememberClockUntilNextExpiry(inbox.invites)

    val validGroups = data.groups.filter {
        it.dataError() == null
    }

    val invalidGroups = data.groups.filter {
        it.dataError() != null
    }

    Column(Modifier.fillMaxSize()) {
        TopBar("Nhóm")
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 96.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionHeader("Nhóm trực tuyến")
            // Hai việc chính của nhóm trực tuyến đặt ngang hàng, nền trắng như các nút ở trang chủ
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GroupAction(Icons.Rounded.GroupAdd, "Tạo nhóm", Modifier.weight(1f).fillMaxHeight(), vm::openOnlineGroupDialog)
                GroupAction(Icons.Rounded.QrCodeScanner, "Nhập mã mời", Modifier.weight(1f).fillMaxHeight()) { nav.push(Route.JoinGroup) }
            }
            inbox.error?.let { Notice(it, error = true) }
            inviteVm.message?.let { Notice(it) }
            when (val state = onlineState) {
                SharedGroupsState.SignedOut -> Notice("Đăng nhập để dùng nhóm trực tuyến.")
                SharedGroupsState.Loading -> Notice("Đang tải nhóm…")
                SharedGroupsState.WaitingForServer -> Notice("Đang chờ kết nối máy chủ…", icon = Icons.Rounded.CloudOff)
                is SharedGroupsState.Error -> Notice(state.message, error = true)
                is SharedGroupsState.Success -> {
                    if (state.groups.isEmpty()) {
                        GroupEmpty("Chưa có nhóm trực tuyến", "Tạo nhóm hoặc nhập mã mời để cùng chia tiền với bạn bè.")
                    }
                    // Nhóm đang xóa dở: thành viên không còn thấy; chủ nhóm vẫn thấy để xóa nốt
                    state.groups.filter { !it.deleting || it.isOwner(inbox.uid) }.forEach { group ->
                        val owner = group.isOwner(inbox.uid)
                        // Chủ nhóm thấy số người đang xin vào; duyệt trong màn chi tiết
                        val requests = if (owner && !group.deleting) inbox.invites.activeJoinRequests(group.id, now) else 0
                        GroupCard(
                            name = group.name,
                            subtitle = if (group.deleting) "Đang xóa dở · mở nhóm để xóa nốt"
                            else "${group.memberCount} thành viên" + if (owner) " · Bạn là chủ nhóm" else "",
                            onClick = { nav.push(Route.OnlineGroupDetail(group.id)) },
                        ) {
                            if (requests > 0) {
                                Text(
                                    "$requests yêu cầu vào nhóm",
                                    style = AppType.labelMedium, color = c.warningText,
                                    modifier = Modifier.clip(CircleShape).background(c.warningBg).padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            Text("Xem chi tiết", style = AppType.labelLarge, color = c.primary)
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = c.primary, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }

            SectionHeader("Nhóm trên thiết bị")
            if (validGroups.isNotEmpty()) {
                val all = validGroups.map { it.balances()[Catalog.ME] ?: 0L }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    GroupStat("Được nhận", all.filter { it > 0 }.sum().vnd(), c.income, Modifier.weight(1f))
                    GroupStat("Cần trả", (-all.filter { it < 0 }.sum()).vnd(), c.expense, Modifier.weight(1f))
                }
            }
            if (data.groups.isEmpty()) {
                GroupEmpty("Chưa có nhóm trên thiết bị", "Bấm Tạo nhóm ở góc dưới để chia tiền chuyến đi, nhà trọ, bữa ăn…")
            }
            for (invalidGroup in invalidGroups) {
                Notice("${invalidGroup.name}: ${invalidGroup.dataError()}. Nhóm này chưa được tính vào tổng công nợ.", error = true)
            }
            for (g in validGroups) {
                val mine = g.balances()[Catalog.ME] ?: 0L
                GroupCard(
                    name = g.name,
                    subtitle = "${g.members.size} thành viên · tổng ${g.total.vnd()}",
                    onClick = { nav.push(Route.GroupDetail(g.id)) },
                ) {
                    Row(Modifier.weight(1f)) {
                        g.members.take(4).forEachIndexed { i, m ->
                            val (bg, fg) = pastelFor(m.name)
                            Box(
                                Modifier.offset(x = (-8 * i).dp).size(28.dp).clip(CircleShape).background(c.card).padding(2.dp).clip(CircleShape).background(bg),
                                contentAlignment = Alignment.Center,
                            ) { Text(m.name.first().uppercase(), style = AppType.caption, color = fg) }
                        }
                    }
                    val (bg, fg, label) = when {
                        mine > 0 -> Triple(c.incomeContainer, c.income, "Bạn được nhận ${mine.vnd()}")
                        mine < 0 -> Triple(c.errorContainer, c.onErrorContainer, "Bạn cần trả ${(-mine).vnd()}")
                        else -> Triple(c.containerHigh, c.textMuted, "Đã cân bằng")
                    }
                    Text(label, style = AppType.labelMedium, color = fg, modifier = Modifier.clip(CircleShape).background(bg).padding(horizontal = 12.dp, vertical = 6.dp))
                }
            }
        }
    }
    if (vm.onlineDialogOpen) {
        AlertDialog(
            onDismissRequest = vm::closeOnlineGroupDialog,
            title = {
                Text("Tạo nhóm trực tuyến")
            },
            text = {
                Column(
                    verticalArrangement =
                        Arrangement.spacedBy(12.dp)
                ) {
                    AppField(
                        label = "Tên nhóm",
                        value = vm.onlineGroupName,
                        onChange = vm::onOnlineGroupName,
                        placeholder = "Du lịch Đà Lạt",
                        error = vm.onlineGroupError
                    )

                    if (vm.isCreatingGroup) {
                        Text(
                            "Đang tạo nhóm trên máy chủ...",
                            style = AppType.body,
                            color = c.textMuted
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = vm::createOnlineGroup,
                    enabled = !vm.isCreatingGroup
                ) {
                    Text("Tạo nhóm")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = vm::closeOnlineGroupDialog,
                    enabled = !vm.isCreatingGroup
                ) {
                    Text("Hủy")
                }
            }
        )
    }
}

// ---------------- S13 Chi tiết nhóm ----------------
@Composable
fun GroupDetailScreen(id: String) {
    val c = AppTheme.colors
    val nav = LocalNav.current
    val vm = appViewModel { GroupDetailViewModel(finance, id) }
    val data by vm.data.collectAsStateWithLifecycle()
    val g = data.group(id) ?: return
    val groupError = g.dataError()
    if (groupError != null) {
        Column(
            Modifier.fillMaxSize()
        ) {
            TopBar(
                "Chi tiết nhóm",
                onBack = { nav.pop() }
            )

            Text(
                groupError,
                color = c.expense,
                modifier = Modifier.padding(16.dp)
            )
        }
        return
    }
    val balances = g.balances()
    val suggestions = g.suggestions()
    Box(Modifier.fillMaxSize().background(c.bg)) {
        Column(Modifier.fillMaxSize()) {
            TopBar(g.name, onBack = { nav.pop() }) {
                GroupManageActions(
                    name = g.name,
                    deleteDetail = "Xóa nhóm ${g.name} cùng ${g.expenses.size} khoản chi và lịch sử thanh toán. Không khôi phục được.",
                    error = vm.manageError,
                    busy = false,
                    onDismiss = vm::clearManageError,
                    onRename = vm::rename,
                    onDelete = {
                        vm.delete().also { done -> if (done) nav.pop() }
                    }
                )
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 96.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AppCard(fill = c.hero, radius = 28.dp, padding = 20.dp) {
                    Text("Tổng chi nhóm · ${g.members.size} thành viên · ${g.expenses.size} khoản", style = AppType.labelLarge, color = c.onHero)
                    Text(g.total.vnd(), style = AppType.amountL, color = c.onHero, maxLines = 1)
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HeroStat(Icons.Rounded.Groups, "Phần của bạn", g.shareOf(Catalog.ME).vnd(), Modifier.weight(1f))
                        HeroStat(Icons.Rounded.QrCodeScanner, "Mã mời", g.id.uppercase().padEnd(6, 'X').take(6), Modifier.weight(1f))
                    }
                }
                AppCard(radius = 20.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        PastelBadge(Icons.Rounded.SwapHoriz, "swap")
                        Text("Gợi ý thanh toán", style = AppType.titleCard, color = c.text)
                    }
                    if (suggestions.isEmpty()) Text("Mọi người đã cân bằng, không cần chuyển thêm.", style = AppType.body, color = c.textMuted, modifier = Modifier.padding(top = 8.dp))
                    vm.paymentError?.let { error ->
                        Text(
                            error,
                            style = AppType.body,
                            color = c.expense,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )

                        SmallButton(
                            "Đã hiểu",
                            { vm.clearPaymentError() }
                        )
                    }
                    for (t in suggestions) {
                        Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("${g.memberName(t.from)} trả ${g.memberName(t.to)} ${t.amount.vnd()}", style = AppType.body, color = c.text, modifier = Modifier.weight(1f))
                            SmallButton(
                                "Đã trả",
                                { vm.markPaid(g, t) },
                                icon = Icons.Rounded.Check
                            )
                        }
                    }
                }
                SectionHeader("Số dư thành viên")
                AppCard(padding = 0.dp) {
                    g.members.forEachIndexed { i, m ->
                        val b = balances[m.id] ?: 0L
                        Row(Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            MemberAvatar(m.name, i)
                            Column(Modifier.weight(1f)) {
                                Text(if (m.id == Catalog.ME) "${m.name} (bạn)" else m.name, style = AppType.bodyStrong, color = c.text)
                                Text(when { b > 0 -> "Được nhận lại"; b < 0 -> "Còn nợ"; else -> "Đã cân bằng" }, style = AppType.body, color = c.textMuted)
                            }
                            Text(
                                when { b > 0 -> b.vndSigned(true); b < 0 -> (-b).vndSigned(false); else -> "0 đ" },
                                style = AppType.bodyBold, color = if (b > 0) c.income else if (b < 0) c.expense else c.textMuted,
                            )
                        }
                    }
                }
                SectionHeader("Khoản chi")
                AppCard(padding = 0.dp) {
                    g.expenses.asReversed().forEach { e ->
                        ListRow(Icons.Rounded.Receipt, e.title, "${g.memberName(e.paidBy)} trả · chia ${e.participants.size} người", Tone.Info) {
                            Text(e.amount.vnd(), style = AppType.bodyBold, color = c.text)
                        }
                    }
                }
            }
        }
        AppFab({ nav.push(Route.AddGroupExpense(id)) }, Modifier.align(Alignment.BottomEnd).padding(16.dp), label = "Thêm khoản chi")
    }
}

// ---------------- S14 Thêm chi chung ----------------
@Composable
fun AddGroupExpenseScreen(id: String) {
    val c = AppTheme.colors
    val nav = LocalNav.current
    val vm = appViewModel { AddGroupExpenseViewModel(finance, id) }
    val g = vm.group ?: return
    if (g.dataError() != null) {
        Column(Modifier.fillMaxSize()) {

            TopBar(
                "Thêm khoản chi",
                onBack = { nav.pop() }
            )

            Text(
                "Dữ liệu nhóm không hợp lệ",
                color = c.expense,
                modifier = Modifier.padding(16.dp)
            )
        }

        return
    }
    val sel = vm.selected
    val amountVal = vm.amountValue
    Column(Modifier.fillMaxSize().background(c.bg)) {
        TopBar("Thêm khoản chi", onBack = { nav.pop() })
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            AppField("Nội dung", vm.title, { vm.title = it }, placeholder = "Ví dụ: Tiền khách sạn", error = vm.titleError)
            AppField("Số tiền (đ)", vm.amount, vm::onAmount, placeholder = "0", keyboardType = KeyboardType.Number,
                error = vm.amountError)
            Text("Ai trả?", style = AppType.label, color = c.textMuted)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { g.members.forEach { AppChip(it.name, vm.paidBy == it.id) { vm.paidBy = it.id } } }
            Text("Chia cho", style = AppType.label, color = c.textMuted)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                g.members.forEach { m ->
                    AppChip(m.name, m.id in sel) { vm.toggle(m.id) }
                }
            }
            if (vm.selectionError) Text("Chọn ít nhất một người", style = AppType.caption, color = c.expense)
            if (sel.isNotEmpty() && amountVal > 0L) {
                val shares = g.splitAmount(
                    amount = amountVal,
                    participants = sel
                )

                AppCard(
                    fill = c.primaryTint,
                    border = false,
                    radius = 16.dp,
                    padding = 12.dp
                ) {

                    Text(
                        "Chi tiết chia tiền",
                        style = AppType.bodyStrong,
                        color = c.onTint
                    )

                    Spacer(Modifier.height(8.dp))

                    shares.forEach { (memberId, share) ->

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement =
                                Arrangement.SpaceBetween
                        ) {

                            Text(
                                g.memberName(memberId),
                                style = AppType.body,
                                color = c.onTint
                            )

                            Text(
                                share.vnd(),
                                style = AppType.bodyStrong,
                                color = c.onTint
                            )
                        }
                    }
                }
            }
        }
        Column(Modifier.padding(20.dp)) {
            vm.saveError?.let { error ->

                Text(
                    error,
                    style = AppType.body,
                    color = c.expense,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
            AppButton("Lưu khoản chi", { if (vm.save()) nav.pop() })
        }
    }
}

// ---------------- Tạo nhóm ----------------
@Composable
fun AddGroupScreen() {
    val c = AppTheme.colors
    val nav = LocalNav.current

    val vm = appViewModel {
        AddGroupViewModel(finance, auth)
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(c.bg)
    ) {

        TopBar(
            "Tạo nhóm",
            onBack = { nav.pop() }
        )

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),

            verticalArrangement =
                Arrangement.spacedBy(16.dp)
        ) {

            AppField(
                label = "Tên nhóm",
                value = vm.name,
                onChange = vm::onName,
                placeholder = "Ví dụ: Đi Sapa",
                error = vm.nameError
            )

            Text(
                "Người tạo: ${vm.ownerName}",
                style = AppType.bodyBold,
                color = c.text
            )

            AppField(
                label = "Thành viên",
                value = vm.members,
                onChange = vm::onMembers,
                placeholder = "Bình, Chi, Dũng",
                helper = "Ngăn cách bằng dấu phẩy. Bạn đã được thêm tự động."
            )

            Text(
                "Tổng số thành viên: ${vm.parseMembers().size + 1}",
                style = AppType.body,
                color = c.textMuted
            )

            vm.saveError?.let { error ->

                Text(
                    error,
                    style = AppType.body,
                    color = c.expense
                )
            }
        }

        Column(
            Modifier.padding(20.dp)
        ) {

            AppButton(
                "Tạo nhóm",
                {
                    if (vm.save()) {
                        nav.pop()
                    }
                }
            )
        }
    }
}

// ---------------- S15 Tham gia nhóm ----------------
@Composable
fun JoinGroupScreen() {
    val c = AppTheme.colors

    val nav = LocalNav.current

    val vm = appViewModel {
        JoinGroupViewModel(groupInvites)
    }

    Column(
        Modifier.fillMaxSize()
            .background(c.bg)
    ) {
        TopBar(
            "Tham gia nhóm",
            onBack = { nav.pop() }
        )

        Column(
            Modifier.padding(16.dp).verticalScroll(rememberScrollState()),

            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            if (!vm.sent) {

                Text(
                    "Gửi yêu cầu trong 10 phút kể từ khi chủ nhóm tạo mã. Chủ nhóm sẽ thấy tên và UID của bạn.",
                    color = c.text
                )

                AppField(
                    "Mã mời",
                    vm.code,
                    vm::onCode,
                    placeholder = "DALA72",
                    error = vm.codeError
                )

                AppButton(
                    "Gửi yêu cầu",
                    vm::requestJoin,
                    enabled = !vm.busy
                )
            }

            vm.message?.let {
                Text(
                    it,
                    color = if (vm.sent) {
                        c.primary
                    } else {
                        c.expense
                    }
                )
            }

            if (vm.sent) {
                val info by vm.inbox
                    .collectAsStateWithLifecycle(
                        initialValue = InviteInbox()
                    )

                if (info.uid.isNotBlank()) {
                    SelectionContainer {
                        Text(
                            "UID của bạn: ${info.uid}\nGửi UID cho chủ nhóm qua kênh riêng để đối chiếu.",
                            color = c.text
                        )
                    }
                }

                AppButton(
                    "Về danh sách nhóm",
                    { nav.pop() }
                )
            }
        }
    }
}

/** Trả về thời gian hiện tại và tự cập nhật đúng lúc mã/yêu cầu sớm nhất hết hạn. */
@Composable
private fun rememberClockUntilNextExpiry(invites: List<GroupInvite>): Long {
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    val nextExpiry = invites.filter { it.isActiveAt(now) }.minOfOrNull { it.expiresAtMillis() }
    LaunchedEffect(nextExpiry) {
        now = System.currentTimeMillis()
        while (nextExpiry != null && now < nextExpiry) {
            delay(nextExpiry - now)
            now = System.currentTimeMillis()
        }
    }
    return now
}

@Composable
private fun InviteActions(
    groupId: String,
    items: List<GroupInvite>,
    vm: JoinGroupViewModel
) {
    val c = AppTheme.colors

    var now by remember { mutableStateOf(System.currentTimeMillis()) }

    val validInvites = items.filter { invite ->
        invite.groupId == groupId &&
            now - invite.createdAt.toDate().time < INVITE_TTL_MS
    }
    val hasActiveInvite = validInvites.isNotEmpty()
    val nextExpiryMillis = validInvites.minOfOrNull {
        it.createdAt.toDate().time + INVITE_TTL_MS
    }

    LaunchedEffect(nextExpiryMillis) {
        now = System.currentTimeMillis()
        while (nextExpiryMillis != null && now < nextExpiryMillis) {
            delay(nextExpiryMillis - now)
            now = System.currentTimeMillis()
        }
    }

    TextButton(
        onClick = {
            vm.issue(groupId)
        },
        enabled = !vm.busy && !hasActiveInvite
    ) {
        Text(if (hasActiveInvite) "Đã có mã hiệu lực" else "Tạo mã mời")
    }

    validInvites.forEach { invite ->
        val expires = java.text.SimpleDateFormat(
            "dd/MM HH:mm:ss",
            LocalLocale.current.platformLocale
        ).format(
            java.util.Date(
                invite.createdAt.toDate().time + INVITE_TTL_MS
            )
        )

        Text(
            "Mã ${invite.code} · Hết hạn $expires",
            color = c.text
        )

        if (invite.requesterUid != null) {
            Text(
                "${invite.requesterName} xin vào nhóm",
                style = AppType.bodyBold,
                color = c.text
            )

            Text(
                "UID: ${invite.requesterUid}",
                style = AppType.caption,
                color = c.textMuted
            )

            Text(
                "Xác nhận đúng người trước khi duyệt. Tên hiển thị có thể trùng.",
                color = c.textMuted
            )
        }

        Row {
            if (invite.requesterUid != null) {
                TextButton(
                    onClick = {
                        vm.decide(invite, true)
                    },
                    enabled = !vm.busy
                ) { Text("Duyệt") }
            }

            TextButton(
                onClick = {
                    vm.decide(invite, false)
                },
                enabled = !vm.busy
            ) {

                Text(
                    if (invite.requesterUid == null) {
                        "Hủy mã"
                    } else {
                        "Từ chối"
                    },
                    color = c.expense
                )
            }
        }
    }
}

@Composable
fun OnlineGroupDetailScreen(id: String) {
    val nav = LocalNav.current

    val c = AppTheme.colors

    val vm = appViewModel {
        OnlineGroupDetailViewModel(
            id,
            sharedGroups,
            auth
        )
    }

    val detail by vm.detail
        .collectAsStateWithLifecycle(
            initialValue = OnlineDetailState.Loading
        )

    val expenseVm = appViewModel {
        OnlineExpenseViewModel(
            id,
            onlineExpenses,
            auth
        )
    }

    // Xóa nhóm xong thì quay lại danh sách nhóm
    LaunchedEffect(expenseVm.closed) {
        if (expenseVm.closed) nav.pop()
    }

    Column(Modifier.fillMaxSize()) {
        TopBar(
            "Chi tiết nhóm",
            onBack = { nav.pop() }
        ) {
            val ready = detail as? OnlineDetailState.Ready

            if (ready != null && ready.group.isOwner(ready.viewerUid)) {
                GroupManageActions(
                    name = ready.group.name,
                    deleteDetail = "Xóa hẳn nhóm ${ready.group.name} với mọi thành viên, cùng toàn bộ khoản chi, " +
                            "lịch sử trả nợ và mã mời. Không khôi phục được.",
                    error = expenseVm.message.takeIf { it.isNotBlank() && !expenseVm.busy },
                    busy = expenseVm.busy,
                    canRename = !ready.group.deleting,
                    onDismiss = expenseVm::clearMessage,
                    onRename = { name ->
                        expenseVm.renameGroup(ready.group, ready.viewerUid, name)
                        true
                    },
                    onDelete = {
                        expenseVm.deleteGroup(ready.group, ready.viewerUid)
                        false
                    }
                )
            }
        }

        (detail as? OnlineDetailState.Ready)?.takeIf { it.group.deleting }?.let {
            Text(
                "Nhóm đang được xóa dở nên không ghi thêm được. " +
                        "Chủ nhóm bấm biểu tượng thùng rác để xóa nốt.",
                Modifier.padding(16.dp),
                color = c.expense
            )
        }

        when (val state = detail) {
            OnlineDetailState.Loading -> {
                Text(
                    "Đang tải nhóm…",
                    Modifier.padding(16.dp),
                    color = c.textMuted
                )
            }

            OnlineDetailState.SignedOut -> {
                Text(
                    "Vui lòng đăng nhập lại.",
                    Modifier.padding(16.dp),
                    color = c.text
                )
            }

            OnlineDetailState.Unavailable -> {
                Text(
                    "Nhóm không còn tồn tại hoặc bạn không còn là thành viên.",
                    Modifier.padding(16.dp),
                    color = c.text
                )
            }

            OnlineDetailState.Waiting,
            is OnlineDetailState.Error -> {
                val hint =
                    if (state is OnlineDetailState.Error) {
                        state.message

                    } else {
                        "Đang chờ kết nối máy chủ…"
                    }

                Column(Modifier.padding(16.dp)) {
                    Text(
                        hint,
                        color = c.textMuted
                    )

                    TextButton(
                        onClick = vm::retry
                    ) {

                        Text("Thử lại")
                    }
                }
            }

            is OnlineDetailState.Ready -> {
                val group = state.group

                val book by expenseVm.book.collectAsStateWithLifecycle(initialValue = ExpenseBook())
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 16.dp),

                    verticalArrangement =
                        Arrangement.spacedBy(10.dp)

                ) {
                    item {
                        Text(
                            group.name,
                            style = AppType.headline,
                            color = c.text
                        )

                        Text(
                            "${group.memberCount} thành viên",
                            style = AppType.body,
                            color = c.textMuted
                        )
                    }

                    // Nhóm đang xóa dở: không mời thêm, không duyệt yêu cầu
                    if (group.isOwner(state.viewerUid) && !group.deleting) {
                        item {
                            val inviteVm = appViewModel {

                                JoinGroupViewModel(groupInvites)
                            }

                            val inbox by inviteVm.inbox
                                .collectAsStateWithLifecycle(
                                    initialValue = InviteInbox()
                                )

                            AppCard {
                                Text(
                                    "Mời thành viên",
                                    style = AppType.titleCard,
                                    color = c.text
                                )

                                inbox.error?.let {

                                    Text(
                                        it,
                                        color = c.expense
                                    )
                                }

                                inviteVm.message?.let {

                                    Text(
                                        it,
                                        color = c.text
                                    )
                                }

                                if (inbox.uid == state.viewerUid) {

                                    InviteActions(
                                        group.id,
                                        inbox.invites,
                                        inviteVm
                                    )
                                }
                            }
                        }
                    }

                    if (book.error != null) {
                        item {
                            Text(
                                book.error.orEmpty(),
                                color = c.expense
                            )

                            TextButton(
                                onClick = expenseVm::retry
                            ) {
                                Text("Thử lại")
                            }
                        }

                    } else if (book.uid != state.viewerUid) {
                        item {
                            Text(
                                "Đang tải khoản chi…",
                                color = c.textMuted
                            )
                        }

                    } else {
                        item {
                            ExpenseForm(
                                state,
                                book,
                                expenseVm
                            )
                        }

                        item {
                            DebtPanel(
                                group,
                                book,
                                expenseVm
                            )
                        }

                        // Khoản chi đã hủy vẫn được giữ trên máy chủ để đối soát,
                        // nhưng không hiện trong danh sách nữa.
                        val activeRows = book.rows.filterNot { it.voided }

                        item {
                            SectionHeader("Khoản chi (${activeRows.size})")
                        }

                        items(
                            activeRows,
                            key = { "expense:${it.id}" }
                        ) { row ->
                            AppCard {
                                Text(
                                    row.title,
                                    style = AppType.titleCard,
                                    color = c.text
                                )

                                Text(
                                    row.amount.vnd(),
                                    color = c.primary
                                )

                                val catLabel = row.categoryId
                                    ?.let { id -> Catalog.categories.firstOrNull { it.id == id }?.name }
                                    ?: "Chưa phân loại"
                                Text(
                                    "Danh mục: $catLabel",
                                    color = c.textMuted
                                )

                                Text(
                                    "Trả tiền: ${book.label(row.paidBy)}",
                                    color = c.text
                                )

                                Text(
                                    "Chia cho: " +
                                            row.participants.joinToString {
                                                book.label(it)
                                            },
                                    color = c.text
                                )

                                Text(
                                    "Người ghi: ${book.label(row.author)}",
                                    color = c.textMuted
                                )

                                if (row.canVoid(group, book.uid)) {
                                    ConfirmAction(
                                        "Hủy khoản chi",
                                        "${row.title} · ${row.amount.vnd()}\n" +
                                                "Khoản chi sẽ biến mất khỏi danh sách và công nợ được tính lại. Không hoàn tiền.",
                                        expenseVm
                                    ) {
                                        expenseVm.voidExpense(
                                            group,
                                            book,
                                            row
                                        )
                                    }
                                } else if (row.author == book.uid && !row.voided) {
                                    Text(
                                        "Không hủy được vì có người đã rời nhóm.",
                                        color = c.textMuted
                                    )
                                }
                            }
                        }
                    }

                    item {
                        SectionHeader("Thành viên")
                    }

                    items(
                        state.members,
                        key = { it }
                    ) { uid ->

                        val owner = group.isOwner(uid)

                        val me = uid == state.viewerUid

                        val role = if (owner) {
                            "Chủ nhóm"
                        } else {
                            "Thành viên"
                        }

                        AppCard {
                            Text(
                                if (me) {
                                    "$role · Bạn"
                                } else {
                                    role
                                },

                                style = AppType.titleCard,

                                color = if (me) {
                                    c.primary
                                } else {
                                    c.text
                                }
                            )

                            SelectionContainer {
                                Text(
                                    if (book.uid == state.viewerUid) {
                                        "${book.names[uid].orEmpty()}  UID: $uid"
                                    } else {
                                        "UID: $uid"
                                    },
                                    style = AppType.body,
                                    color = c.textMuted
                                )
                            }

                            // Chủ nhóm mời người khác ra; chỉ khi họ đã hết nợ
                            if (
                                group.isOwner(state.viewerUid) &&
                                !owner &&
                                book.uid == state.viewerUid
                            ) {
                                val removable = remember(group, book, uid) {
                                    book.canRemove(group, uid)
                                }

                                if (removable) {
                                    ConfirmAction(
                                        "Mời ra khỏi nhóm",
                                        "${book.label(uid)} sẽ không còn xem được nhóm ${group.name}. " +
                                                "Các khoản chi cũ có người này vẫn được giữ.",
                                        expenseVm
                                    ) {
                                        expenseVm.removeMember(
                                            group,
                                            book,
                                            uid
                                        )
                                    }
                                } else {
                                    Text(
                                        "Cần tất toán công nợ với người này trước khi mời ra.",
                                        style = AppType.body,
                                        color = c.textMuted
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Spacer(
                            Modifier.height(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpenseForm(
    state: OnlineDetailState.Ready,
    book: ExpenseBook,
    vm: OnlineExpenseViewModel
) {
    val uid = state.viewerUid

    val c = AppTheme.colors

    var name by rememberSaveable(
        state.group.id,
        uid,
        book.names[uid]
    ) {
        mutableStateOf(book.names[uid].orEmpty())
    }

    AppCard {
        AppField(
            "Tên của bạn trong nhóm",
            name,
            { name = it }
        )

        TextButton(
            onClick = { vm.rename(uid, name) },
            enabled = !vm.busy
        ) { Text("Lưu tên") }

        val row = vm.draft?.takeIf { it.author == uid }

        if (row == null) {
            AppButton(
                "Thêm khoản chi",
                {
                    vm.edit(
                        OnlineExpense(
                            paidBy = uid,
                            participants = state.group.memberUids,
                            author = uid
                        )
                    )
                },
                enabled = !vm.busy
            )
        } else {
            AppField(
                "Nội dung",
                row.title,
                {
                    vm.edit(row.copy(title = it))
                }
            )

            AppField(
                "Số tiền (đ)",
                if (row.amount == 0L) {
                    ""
                } else {
                    row.amount.toString()
                },
                {
                    if (
                        it.isEmpty() ||
                        it.matches(Regex("[0-9]{1,12}"))
                    ) {
                        vm.edit(
                            row.copy(
                                amount = it.toLongOrNull() ?: 0L
                            )
                        )
                    }
                },
                keyboardType = KeyboardType.Number
            )

            SectionHeader("Danh mục (tùy chọn)")

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppChip("Chưa phân loại", row.categoryId == null) {
                    vm.edit(row.copy(categoryId = null))
                }
                Catalog.categories
                    .filter { it.type == TxType.EXPENSE }
                    .forEach { cat ->
                        val selected = row.categoryId == cat.id
                        AppChip(cat.name, selected, cat.icon) {
                            vm.edit(row.copy(categoryId = if (selected) null else cat.id))
                        }
                    }
            }

            SectionHeader("Người trả")

            FlowRow {
                state.members.forEach { who ->
                    AppChip(
                        book.label(who),
                        row.paidBy == who
                    ) {
                        vm.edit(
                            row.copy(paidBy = who)
                        )
                    }
                }
            }

            SectionHeader("Người cùng chia")

            FlowRow {
                state.members.forEach { who ->
                    val selected = who in row.participants

                    AppChip(
                        book.label(who),
                        selected
                    ) {
                        val ids = if (selected) {
                            row.participants - who
                        } else {
                            row.participants + who
                        }
                        vm.edit(
                            row.copy(participants = ids)
                        )
                    }
                }
            }

            AppButton(
                "Lưu khoản chi",
                {
                    vm.save(
                        state.group,
                        uid
                    )
                },
                enabled = !vm.busy
            )
            TextButton(
                onClick = { vm.edit(null) },
                enabled = !vm.busy
            ) {
                Text("Hủy")
            }
        }

        if (vm.message.isNotBlank()) {
            Text(
                vm.message,
                color = c.text
            )
        }

    }
}

// Nút sửa tên và xóa nhóm trên thanh tiêu đề, kèm hai hộp thoại xác nhận.
// onRename / onDelete trả về true khi xong việc để đóng hộp thoại; nhóm online
// chạy nền nên trả false và đóng khi máy chủ xác nhận.
@Composable
private fun GroupManageActions(
    name: String,
    deleteDetail: String,
    error: String?,
    busy: Boolean,
    onDismiss: () -> Unit,
    onRename: (String) -> Boolean,
    onDelete: () -> Boolean,
    canRename: Boolean = true
) {
    val c = AppTheme.colors
    var renaming by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    var draft by rememberSaveable(name) { mutableStateOf(name) }

    // Nhóm đang xóa dở chỉ còn việc xóa nốt
    if (canRename) {
        AppIconButton(Icons.Rounded.Edit, "Đổi tên nhóm", {
            onDismiss()
            draft = name
            renaming = true
        }, tint = c.primary)
    }
    AppIconButton(Icons.Rounded.Delete, "Xóa nhóm", {
        onDismiss()
        deleting = true
    }, tint = c.expense)

    if (renaming && canRename) {
        AlertDialog(
            onDismissRequest = { if (!busy) renaming = false },
            title = { Text("Đổi tên nhóm") },
            text = {
                AppField(
                    label = "Tên nhóm",
                    value = draft,
                    onChange = { draft = it.take(100) },
                    error = error
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !busy && draft.trim().isNotEmpty() && draft.trim() != name,
                    onClick = { if (onRename(draft)) renaming = false }
                ) { Text("Lưu") }
            },
            dismissButton = {
                TextButton(enabled = !busy, onClick = { renaming = false }) { Text("Hủy") }
            }
        )
    }

    if (deleting) {
        AlertDialog(
            onDismissRequest = { if (!busy) deleting = false },
            title = { Text("Xóa nhóm?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(deleteDetail, style = AppType.body, color = c.text)
                    error?.let { Text(it, style = AppType.body, color = c.expense) }
                    if (busy) Text("Đang xóa trên máy chủ…", style = AppType.body, color = c.textMuted)
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !busy,
                    onClick = { if (onDelete()) deleting = false }
                ) { Text("Xóa nhóm", color = c.expense) }
            },
            dismissButton = {
                TextButton(enabled = !busy, onClick = { deleting = false }) { Text("Quay lại") }
            }
        )
    }
}

@Composable
private fun ConfirmAction(
    title: String,
    detail: String,
    vm: OnlineExpenseViewModel,
    run: () -> Unit
) {
    var open by remember(title, detail) { mutableStateOf(false) }

    TextButton(
        onClick = { open = true },
        enabled = !vm.busy
    ) {
        Text(title)
    }

    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(title) },
            text = { Text(detail) },
            confirmButton = {
                TextButton(
                    enabled = !vm.busy,
                    onClick = {
                        open = false
                        run()
                    }
                ) {
                    Text("Xác nhận")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { open = false }
                ) {
                    Text("Quay lại")
                }
            }
        )
    }
}

@Composable
private fun DebtPanel(
    group: SharedGroup,
    book: ExpenseBook,
    vm: OnlineExpenseViewModel
) {
    val c = AppTheme.colors

    var debt by remember(group, book) {
        mutableStateOf<DebtSummary?>(null)
    }

    var failed by remember(group, book) {
        mutableStateOf(false)
    }

    LaunchedEffect(group, book) {
        debt = withContext(Dispatchers.Default) {
            book.summary(group)
        }

        failed = debt == null
    }

    val result = debt

    if (result == null) {
        Text(
            if (failed) {
                "Dữ liệu nhóm chưa khớp"
            } else {
                "Đang tính công nợ…"
            },
            color = c.text
        )
        if (failed) {
            TextButton(
                onClick = vm::retry
            ) {
                Text("Tải lại")
            }
        }

        return
    }

    fun line(t: Transfer) = "${book.label(t.from)} → " + "${book.label(t.to)} · " + t.amount.vnd()
    AppCard {
        SectionHeader("Công nợ")

        result.balances.forEach { (uid, amount) ->
            val role = if (group.isMember(uid)) {
                ""
            } else {
                " (đã rời)"
            }

            val amountText = if (amount == 0L) {
                "0 đ"
            } else {
                amount.vndSigned(amount > 0L)
            }

            Text(
                "${book.label(uid)}$role · $amountText",
                color = c.text
            )
        }

        Text(
            "Dương là được nhận, âm là còn nợ.",
            color = c.textMuted
        )

        val pending = book.payments.filter {
            it.status in listOf("pending", "undo")
        }

        val waiting = pending.flatMap {
            listOf(it.transfer.from, it.transfer.to)
        }.toSet()

        val missing = result.balances.any { (id, v) ->
            v != 0L && !group.isMember(id)
        }

        if (missing) {
            Text(
                "Cần mời lại người đã rời nhóm còn số dư trước khi tất toán.",
                color = c.expense
            )
        } else {
            if (
                result.plan.isEmpty() &&
                pending.isEmpty()
            ) {
                Text(
                    "Không còn công nợ.",
                    color = c.text
                )
            }

            result.plan.filter {
                it.from !in waiting &&
                        it.to !in waiting

            }.forEach { step ->
                val t = step.copy(
                    amount = minOf(
                        step.amount,
                        999_999_999_999L
                    )
                )

                Text(
                    line(t),
                    color = c.text
                )

                if (t.from == book.uid) {

                    ConfirmAction(
                        "Tôi đã chuyển",
                        line(t) + "\nChỉ ghi sổ sau khi chuyển tiền thật.",
                        vm
                    ) {
                        vm.report(book, t)
                    }
                }
            }
        }

        if (pending.isNotEmpty()) {
            SectionHeader("Chờ xử lý")
        }

        pending.forEach { p ->
            val t = p.transfer
            val warn = if (
                p.status == "pending" &&
                !result.fits(t)
            ) {
                "Công nợ đã thay đổi. Xác nhận có thể tạo số dư ngược. "
            } else {
                ""
            }

            val note = warn + "Đối chiếu thực tế: " + "${t.from} → ${t.to}, " + "${t.amount.vnd()}. Chỉ ghi sổ."

            Text(
                line(t),
                color = c.text
            )

            if (warn.isNotEmpty()) {
                Text(
                    warn,
                    color = c.expense
                )
            }

            if (p.status == "undo") {
                Text(
                    "Đang đề nghị đảo xác nhận",
                    color = c.expense
                )
            }

            val actions = if (p.status == "undo") {
                listOf(
                    "Đồng ý đảo" to "reversed",
                    "Giữ xác nhận" to "confirmed"
                )

            } else {
                listOf(
                    "Đã nhận đủ" to "confirmed",
                    "Từ chối" to "rejected",
                    "Hủy báo chuyển" to "cancelled"
                )
            }

            actions.filter {
                p.allows(
                    book.uid,
                    it.second
                )

            }.forEach { (label, next) ->
                ConfirmAction(
                    label,
                    note,
                    vm
                ) {

                    vm.resolve(
                        book,
                        p,
                        next
                    )
                }
            }
        }

        val done = book.payments.filter {
            it.status !in listOf(
                "pending",
                "undo"
            )
        }

        var limit by remember {
            mutableStateOf(5)
        }

        if (done.isNotEmpty()) {
            SectionHeader("Lịch sử")
        }

        done.take(limit).forEach { p ->
            val label = when (p.status) {
                "confirmed" -> "Đã nhận"
                "reversed" -> "Đã đảo xác nhận"
                "rejected" -> "Đã từ chối"
                else -> "Đã hủy"
            }

            Text(
                "$label · ${line(p.transfer)}",
                color = c.textMuted
            )

            if (
                p.allows(book.uid, "undo") &&
                group.isMember(p.transfer.from)
            ) {

                ConfirmAction(
                    "Đề nghị đảo xác nhận",
                    line(p.transfer) + "\nChỉ dùng khi ghi nhầm. " + "Cần người gửi đồng ý. Không chuyển tiền.",
                    vm
                ) {
                    vm.resolve(
                        book,
                        p,
                        "undo"
                    )
                }
            }
        }

        if (limit < done.size) {
            TextButton(
                onClick = { limit += 10 }
            ) {
                Text("Xem thêm")
            }
        }

        if (book.canLeave(group, result)) {
            ConfirmAction(
                "Rời nhóm",
                "Bạn sẽ mất quyền xem nhóm " + "${group.name}. " + "Lịch sử vẫn được giữ.",
                vm
            ) {
                vm.leave(
                    group,
                    book,
                    result
                )
            }
        }
    }
}
