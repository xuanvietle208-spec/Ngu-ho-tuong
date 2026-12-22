@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.example.myapp.ui.screens

import com.example.myapp.ui.pastelFor
import com.example.myapp.ui.HeroStat
import com.example.myapp.ui.AppFab
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Receipt
import com.example.myapp.ui.SmallButton
import com.example.myapp.ui.ListRow
import com.example.myapp.ui.PastelBadge
import com.example.myapp.ui.BtnStyle
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.window.Dialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import kotlin.math.abs
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapp.ui.navigation.LocalNav
import com.example.myapp.ui.navigation.Route
import com.example.myapp.ui.viewmodel.appViewModel
import com.example.myapp.domain.Catalog
import com.example.myapp.ui.viewmodel.GroupsViewModel
import com.example.myapp.ui.viewmodel.JoinGroupViewModel
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material3.AlertDialog
import com.example.myapp.ui.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import com.example.myapp.ui.SectionHeader
import com.example.myapp.ui.Spinner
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
import com.example.myapp.data.MAX_CUSTOM_SHARES
import com.example.myapp.ui.viewmodel.OnlineExpenseViewModel
import com.example.myapp.data.SharedGroup
import com.example.myapp.data.Transfer
import com.example.myapp.data.summary
import com.example.myapp.data.isSettled
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import com.example.myapp.data.DebtSummary
import com.example.myapp.data.canLeave
import com.example.myapp.data.fits
import com.example.myapp.data.allows
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Info
import androidx.compose.ui.graphics.vector.ImageVector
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

/** Dòng thông báo trạng thái: nền xanh nhạt, hoặc nền đỏ nhạt khi là lỗi. */
@Composable
private fun Notice(text: String, error: Boolean = false, icon: ImageVector = Icons.Rounded.Info, loading: Boolean = false) {
    val c = AppTheme.colors
    val (bg, fg) = if (error) c.errorContainer to c.onErrorContainer else c.primaryDeep to c.onDeep
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(bg).padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        if (loading) Spinner(fg) else Icon(icon, null, tint = fg, modifier = Modifier.size(20.dp))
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

// Hộp tạo nhóm: icon, câu giải thích, ô tên có đếm ký tự, nút chính tô đậm
@Composable
private fun CreateGroupDialog(
    name: String,
    onName: (String) -> Unit,
    error: String?,
    busy: Boolean,
    onCreate: () -> Unit,
    onDismiss: () -> Unit,
) {
    val c = AppTheme.colors
    val focus = remember { FocusRequester() }
    Dialog(onDismissRequest = { if (!busy) onDismiss() }) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(c.card)
                .verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(Icons.Rounded.GroupAdd, null, tint = c.primary, modifier = Modifier.size(40.dp))
            Spacer(Modifier.height(12.dp))
            Text("Tạo nhóm mới", style = AppType.titleCard, color = c.text, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Text("Bạn sẽ là chủ nhóm và mời bạn bè bằng mã.", style = AppType.body, color = c.textMuted, textAlign = TextAlign.Center)
            Spacer(Modifier.height(18.dp))
            AppField(
                label = "Tên nhóm",
                value = name,
                onChange = onName,
                modifier = Modifier.focusRequester(focus),
                placeholder = "Du lịch Đà Lạt",
                error = error,
            )
            Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                Text("Đổi được sau khi tạo", style = AppType.caption, color = c.textMuted, modifier = Modifier.weight(1f))
                Text("${name.trim().length}/100", style = AppType.caption, color = if (name.trim().length > 100) c.expense else c.textMuted)
            }
            Spacer(Modifier.height(18.dp))
            AppButton(if (busy) "Đang tạo nhóm…" else "Tạo nhóm", onCreate, enabled = !busy)
            AppButton("Hủy", onDismiss, style = BtnStyle.Text, enabled = !busy)
        }
    }
    // Mở hộp là gõ được ngay
    LaunchedEffect(Unit) { focus.requestFocus() }
}

// ---------------- S12 Danh sách nhóm ----------------
@Composable
fun GroupsScreen() {
    val c = AppTheme.colors

    val nav = LocalNav.current

    val vm = appViewModel {
        GroupsViewModel(sharedGroups)
    }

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

    Column(Modifier.fillMaxSize()) {
        TopBar("Nhóm")
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Hai việc chính của nhóm đặt ngang hàng, nền trắng như các nút ở trang chủ
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GroupAction(Icons.Rounded.GroupAdd, "Tạo nhóm", Modifier.weight(1f).fillMaxHeight(), vm::openOnlineGroupDialog)
                GroupAction(Icons.Rounded.QrCodeScanner, "Nhập mã mời", Modifier.weight(1f).fillMaxHeight()) { nav.push(Route.JoinGroup) }
            }
            inbox.error?.let { Notice(it, error = true) }
            inviteVm.message?.let { Notice(it) }
            when (val state = onlineState) {
                SharedGroupsState.SignedOut -> Notice("Đăng nhập để dùng nhóm trực tuyến.")
                SharedGroupsState.Loading -> Notice("Đang tải nhóm…", loading = true)
                SharedGroupsState.WaitingForServer -> Notice("Đang chờ kết nối máy chủ…", icon = Icons.Rounded.CloudOff)
                is SharedGroupsState.Error -> Notice(state.message, error = true)
                is SharedGroupsState.Success -> {
                    if (state.groups.isEmpty()) {
                        GroupEmpty("Chưa có nhóm nào", "Tạo nhóm hoặc nhập mã mời để cùng chia tiền với bạn bè.")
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
        }
    }
    if (vm.onlineDialogOpen) {
        CreateGroupDialog(
            name = vm.onlineGroupName,
            onName = vm::onOnlineGroupName,
            error = vm.onlineGroupError,
            busy = vm.isCreatingGroup,
            onCreate = vm::createOnlineGroup,
            onDismiss = vm::closeOnlineGroupDialog,
        )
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
    var now by remember { androidx.compose.runtime.mutableLongStateOf(System.currentTimeMillis()) }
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

// ---------------- Chi tiết nhóm trực tuyến ----------------
@Composable
fun OnlineGroupDetailScreen(id: String) {
    val nav = LocalNav.current
    val c = AppTheme.colors
    val vm = appViewModel { OnlineGroupDetailViewModel(id, sharedGroups, auth) }
    val detail by vm.detail.collectAsStateWithLifecycle(initialValue = OnlineDetailState.Loading)
    val expenseVm = appViewModel { OnlineExpenseViewModel(id, onlineExpenses, auth) }
    val book by expenseVm.book.collectAsStateWithLifecycle(initialValue = ExpenseBook())

    // Xóa nhóm xong thì quay lại danh sách nhóm
    LaunchedEffect(expenseVm.closed) {
        if (expenseVm.closed) nav.pop()
    }

    val ready = detail as? OnlineDetailState.Ready
    val bookReady = ready != null && book.error == null && book.uid == ready.viewerUid
    val canWrite = ready != null && bookReady && !ready.group.deleting

    // Đang nhập khoản chi thì màn nhập thay cho màn chi tiết
    val draft = expenseVm.draft
    if (ready != null && canWrite && draft != null && draft.author == ready.viewerUid) {
        ExpenseForm(ready, book, expenseVm, draft)
        return
    }

    Box(Modifier.fillMaxSize().background(c.bg)) {
        Column(Modifier.fillMaxSize()) {
            TopBar(ready?.group?.name ?: "Chi tiết nhóm", onBack = { nav.pop() }) {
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

            when (val state = detail) {
                OnlineDetailState.Loading -> Text("Đang tải nhóm…", Modifier.padding(16.dp), color = c.textMuted)
                OnlineDetailState.SignedOut -> Text("Vui lòng đăng nhập lại.", Modifier.padding(16.dp), color = c.text)
                OnlineDetailState.Unavailable -> Text(
                    "Nhóm không còn tồn tại hoặc bạn không còn là thành viên.",
                    Modifier.padding(16.dp), color = c.text
                )
                OnlineDetailState.Waiting, is OnlineDetailState.Error -> Column(Modifier.padding(16.dp)) {
                    Text(
                        (state as? OnlineDetailState.Error)?.message ?: "Đang chờ kết nối máy chủ…",
                        color = c.textMuted
                    )
                    TextButton(onClick = vm::retry) { Text("Thử lại") }
                }
                is OnlineDetailState.Ready -> OnlineGroupContent(state, book, expenseVm, Modifier.weight(1f))
            }
        }
        if (ready != null && canWrite) {
            AppFab({
                expenseVm.edit(
                    OnlineExpense(
                        paidBy = ready.viewerUid,
                        participants = ready.group.memberUids,
                        author = ready.viewerUid
                    )
                )
            }, Modifier.align(Alignment.BottomEnd).padding(16.dp), label = "Thêm khoản chi")
        }
    }
}

@Composable
private fun OnlineGroupContent(
    state: OnlineDetailState.Ready,
    book: ExpenseBook,
    vm: OnlineExpenseViewModel,
    modifier: Modifier
) {
    val c = AppTheme.colors
    val group = state.group
    val uid = state.viewerUid
    val owner = group.isOwner(uid)
    val bookReady = book.error == null && book.uid == uid

    // Khoản chi đã hủy vẫn được giữ trên máy chủ để đối soát, nhưng không hiện nữa.
    val rows = remember(bookReady, book.rows) { if (bookReady) book.rows.filterNot { it.voided } else emptyList() }

    var debt by remember(group, book) { mutableStateOf<DebtSummary?>(null) }
    val myShare = debt?.shares?.get(uid) ?: if (debt != null) 0L else null
    var failed by remember(group, book) { mutableStateOf(false) }
    LaunchedEffect(group, book) {
        if (bookReady) {
            // Công nợ và phần của bạn cùng tính ở luồng nền để không làm giật màn hình
            debt = withContext(Dispatchers.Default) { book.summary(group) }
            failed = debt == null
        }
    }

    // Phần mời chỉ dành cho chủ nhóm; nhóm đang xóa dở thì không mời, không duyệt
    val inviteVm = if (owner && !group.deleting) appViewModel { JoinGroupViewModel(groupInvites) } else null
    val inbox = inviteVm?.inbox?.collectAsStateWithLifecycle(initialValue = InviteInbox())?.value
    val allInvites = inbox?.takeIf { it.uid == uid }?.invites.orEmpty()
    val now = rememberClockUntilNextExpiry(allInvites)
    val invites = allInvites.filter { it.groupId == group.id && it.isActiveAt(now) }
    // Chỉ tin danh sách mã khi đã tải xong, không lỗi và đúng tài khoản đang xem
    val invitesReady = inbox != null && inbox.uid == uid && inbox.error == null

    // Nhóm dùng lâu có hàng trăm khoản: chỉ hiện các khoản mới nhất, bấm "Xem thêm" để mở tiếp.
    var shownRows by rememberSaveable { androidx.compose.runtime.mutableIntStateOf(EXPENSE_PAGE) }

    // Chỉ giữ mã khoản chi để hộp chi tiết luôn đọc dữ liệu mới nhất
    var detailId by remember { mutableStateOf<String?>(null) }
    val detailRow = rows.firstOrNull { it.id == detailId }
    // Khoản chi bị hủy (kể cả từ máy khác) thì đóng hộp
    LaunchedEffect(bookReady, detailId, detailRow == null) {
        if (bookReady && detailRow == null) detailId = null
    }

    LazyColumn(
        modifier = modifier.padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (group.deleting) {
            item {
                Notice(
                    "Nhóm đang được xóa dở nên không ghi thêm được. Chủ nhóm bấm biểu tượng thùng rác để xóa nốt.",
                    error = true
                )
            }
        }

        item {
            AppCard(fill = c.hero, radius = 28.dp, padding = 20.dp) {
                Text(
                    "Tổng chi nhóm · ${group.memberCount} thành viên" + if (bookReady) " · ${rows.size} khoản" else "",
                    style = AppType.labelLarge, color = c.onHero
                )
                Text(
                    if (bookReady) rows.sumOf { it.amount }.vnd() else "…",
                    style = AppType.amountL, color = c.onHero, maxLines = 1
                )
                Spacer(Modifier.height(16.dp))
                // Hai ô luôn cao bằng nhau, kể cả khi một nhãn phải xuống dòng
                Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HeroStat(Icons.Rounded.Groups, "Phần của bạn", myShare?.vnd() ?: "…", Modifier.weight(1f).fillMaxHeight())
                    if (inviteVm != null) {
                        val invite = invites.firstOrNull()
                        val create = Modifier.clip(RoundedCornerShape(16.dp))
                            .clickable(enabled = invitesReady && invite == null && !inviteVm.busy, role = Role.Button) { inviteVm.issue(group.id) }
                        HeroStat(
                            Icons.Rounded.QrCodeScanner,
                            "Mã mời",
                            invite?.code ?: if (invitesReady) "Tạo mã" else "…",
                            Modifier.weight(1f).fillMaxHeight().then(create)
                        )
                    } else {
                        val mine = debt?.balances?.get(uid) ?: 0L
                        HeroStat(
                            Icons.Rounded.SwapHoriz,
                            when { mine > 0 -> "Bạn được nhận"; mine < 0 -> "Bạn cần trả"; else -> "Số dư của bạn" },
                            if (debt == null) "…" else abs(mine).vnd(),
                            Modifier.weight(1f).fillMaxHeight()
                        )
                    }
                }
            }
        }

        inbox?.error?.let { item { Notice(it, error = true) } }
        inviteVm?.message?.let { item { Notice(it) } }
        if (vm.message.isNotBlank()) item { Notice(vm.message) }

        if (inviteVm != null) {
            items(invites, key = { "invite:${it.code}" }) { invite -> InviteCard(invite, inviteVm) }
        }

        val summary = debt
        when {
            book.error != null -> item {
                Notice(book.error.orEmpty(), error = true)
                TextButton(onClick = vm::retry) { Text("Thử lại") }
            }
            !bookReady -> item { Text("Đang tải khoản chi…", color = c.textMuted) }
            summary == null -> item {
                Text(if (failed) "Dữ liệu nhóm chưa khớp" else "Đang tính công nợ…", color = c.textMuted)
                if (failed) TextButton(onClick = vm::retry) { Text("Tải lại") }
            }
            else -> {
                item { DebtPanel(group, book, summary, vm) }
                item { MemberBalances(state, book, summary, vm) }
                item { SectionHeader("Khoản chi") }
                if (rows.isEmpty()) {
                    item {
                        AppCard { Text("Chưa có khoản chi nào.", style = AppType.body, color = c.textMuted) }
                    }
                }
                // Mỗi khoản là một mục riêng để LazyColumn chỉ dựng phần đang thấy
                items(rows.take(shownRows), key = { "expense:${it.id}" }) { row ->
                    AppCard(padding = 0.dp) {
                        ListRow(
                            Icons.Rounded.Receipt, row.title,
                            "${book.label(row.paidBy)} trả · ${if (row.shares == null) "chia đều" else "chia riêng"} ${row.participants.size} người",
                            Tone.Info, onClick = { detailId = row.id }
                        ) {
                            Text(row.amount.vnd(), style = AppType.bodyBold, color = c.text)
                        }
                    }
                }
                if (rows.size > shownRows) {
                    item(key = "expense:more") {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            TextButton(onClick = { shownRows += EXPENSE_PAGE }) {
                                Text("Xem thêm ${minOf(EXPENSE_PAGE, rows.size - shownRows)} khoản cũ hơn")
                            }
                        }
                    }
                }
                if (book.canLeave(group, summary)) {
                    item {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            ConfirmAction(
                                "Rời nhóm",
                                "Bạn sẽ mất quyền xem nhóm ${group.name}. Lịch sử vẫn được giữ.",
                                vm
                            ) { vm.leave(group, book, summary) }
                        }
                    }
                }
            }
        }
    }

    detailRow?.let { row -> ExpenseDetailDialog(group, book, row, vm) { detailId = null } }
}

private const val EXPENSE_PAGE = 30

private fun clockText(millis: Long): String =
    java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date(millis))

/** Mã đang hiệu lực: chờ người xin vào, hoặc duyệt người đã gửi yêu cầu. */
@Composable
private fun InviteCard(invite: GroupInvite, vm: JoinGroupViewModel) {
    val c = AppTheme.colors
    val clipboard = LocalClipboardManager.current
    AppCard {
        if (invite.requesterUid != null) {
            Text("${invite.requesterName} xin vào nhóm", style = AppType.titleCard, color = c.text)
            SelectionContainer { Text("UID: ${invite.requesterUid}", style = AppType.caption, color = c.textMuted) }
            Text("Xác nhận đúng người trước khi duyệt. Tên hiển thị có thể trùng.", style = AppType.body, color = c.textMuted)
            Text("Mã ${invite.code} hết hạn lúc ${clockText(invite.expiresAtMillis())}", style = AppType.body, color = c.textMuted)
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SmallButton("Duyệt", { if (!vm.busy) vm.decide(invite, true) }, fill = true)
                SmallButton("Từ chối", { if (!vm.busy) vm.decide(invite, false) })
            }
        } else {
            Text("Mã ${invite.code} đang chờ người nhập", style = AppType.bodyStrong, color = c.text)
            Text("Dùng cho một người, hết hạn lúc ${clockText(invite.expiresAtMillis())}.", style = AppType.body, color = c.textMuted)
            Row {
                TextButton(onClick = { clipboard.setText(AnnotatedString(invite.code)) }) { Text("Sao chép mã") }
                TextButton(onClick = { vm.decide(invite, false) }, enabled = !vm.busy) { Text("Hủy mã", color = c.expense) }
            }
        }
    }
}

/** Số dư từng người; dòng của mình đổi được tên, chủ nhóm mời người khác ra từ nút ba chấm. */
@Composable
private fun MemberBalances(
    state: OnlineDetailState.Ready,
    book: ExpenseBook,
    summary: DebtSummary,
    vm: OnlineExpenseViewModel
) {
    val c = AppTheme.colors
    val group = state.group
    val me = state.viewerUid
    var renaming by rememberSaveable { mutableStateOf(false) }
    var removing by remember { mutableStateOf<String?>(null) }
    var reporting by remember { mutableStateOf<String?>(null) }

    fun name(id: String) = book.names[id]?.takeIf { it.isNotBlank() } ?: "Thành viên · ${id.takeLast(6)}"

    // Người đã rời mà còn số dư vẫn phải thấy
    val ids = (state.members + summary.balances.filterValues { it != 0L }.keys).distinct()

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader("Số dư thành viên")
        AppCard(padding = 0.dp) {
            ids.forEachIndexed { i, id ->
                val b = summary.balances[id] ?: 0L
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MemberAvatar(name(id), i)
                    Column(Modifier.weight(1f)) {
                        // Tên có thể trùng: người khác luôn kèm 6 ký tự cuối UID
                        Text(if (id == me) "${name(id)} (bạn)" else book.label(id), style = AppType.bodyStrong, color = c.text)
                        val role = when {
                            !group.isMember(id) -> "Đã rời · "
                            group.isOwner(id) -> "Chủ nhóm · "
                            else -> ""
                        }
                        Text(
                            role + when { b > 0 -> "Được nhận lại"; b < 0 -> "Còn nợ"; else -> "Đã cân bằng" },
                            style = AppType.body, color = c.textMuted
                        )
                    }
                    Text(
                        if (b == 0L) "0 đ" else abs(b).vndSigned(b > 0),
                        style = AppType.bodyBold,
                        color = if (b > 0) c.income else if (b < 0) c.expense else c.textMuted
                    )
                    Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                        if (id == me && !group.deleting) {
                            AppIconButton(Icons.Rounded.Edit, "Đổi tên của bạn", { renaming = true })
                        } else if (id != me && group.isMember(id) && !group.deleting) {
                            var menu by remember { mutableStateOf(false) }
                            AppIconButton(Icons.Rounded.MoreVert, "Tùy chọn cho ${name(id)}", { menu = true })
                            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                                DropdownMenuItem(
                                    text = { Text("Báo cáo vi phạm") },
                                    enabled = !vm.busy,
                                    onClick = { menu = false; reporting = id }
                                )
                                val removable = book.isSettled(id, summary.balances)
                                if (group.isOwner(me)) DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text("Mời ra khỏi nhóm")
                                            if (!removable) {
                                                Text("Cần tất toán công nợ trước", style = AppType.caption, color = c.textMuted)
                                            }
                                        }
                                    },
                                    enabled = removable && !vm.busy,
                                    onClick = {
                                        menu = false
                                        removing = id
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    reporting?.let { target ->
        AlertDialog(
            onDismissRequest = { reporting = null },
            title = { Text("Báo cáo thành viên?") },
            text = { Text("Gửi mã nhóm và mã thành viên " + book.label(target) + " để người quản lý xem xét.") },
            confirmButton = {
                TextButton(enabled = !vm.busy, onClick = {
                    reporting = null
                    vm.flag(book, "member", target)
                }) { Text("Gửi báo cáo") }
            },
            dismissButton = { TextButton(onClick = { reporting = null }) { Text("Hủy") } },
        )
    }

    if (renaming) {
        var draft by rememberSaveable { mutableStateOf(book.names[me].orEmpty()) }
        AlertDialog(
            onDismissRequest = { renaming = false },
            title = { Text("Tên của bạn trong nhóm") },
            text = { AppField(label = "Tên hiển thị", value = draft, onChange = { draft = it }) },
            confirmButton = {
                TextButton(enabled = !vm.busy && draft.isNotBlank(), onClick = {
                    vm.rename(me, draft)
                    renaming = false
                }) { Text("Lưu") }
            },
            dismissButton = { TextButton(onClick = { renaming = false }) { Text("Hủy") } }
        )
    }

    removing?.let { target ->
        AlertDialog(
            onDismissRequest = { removing = null },
            title = { Text("Mời ra khỏi nhóm") },
            text = { Text("${book.label(target)} sẽ không còn xem được nhóm ${group.name}. Các khoản chi cũ có người này vẫn được giữ.") },
            confirmButton = {
                TextButton(enabled = !vm.busy, onClick = {
                    removing = null
                    vm.removeMember(group, book, target)
                }) { Text("Xác nhận") }
            },
            dismissButton = { TextButton(onClick = { removing = null }) { Text("Quay lại") } }
        )
    }
}

@Composable
private fun ExpenseDetailDialog(
    group: SharedGroup,
    book: ExpenseBook,
    row: OnlineExpense,
    vm: OnlineExpenseViewModel,
    close: () -> Unit
) {
    val c = AppTheme.colors
    val category = row.categoryId?.let { id -> Catalog.categories.firstOrNull { it.id == id }?.name } ?: "Chưa phân loại"
    AlertDialog(
        onDismissRequest = close,
        title = { Text(row.title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(row.amount.vnd(), style = AppType.titleCard, color = c.primary)
                Text("Danh mục: $category", color = c.textMuted)
                Text("Trả tiền: ${book.label(row.paidBy)}", color = c.text)
                val shares = row.shares
                if (shares == null) {
                    Text("Chia đều cho: " + row.participants.joinToString { book.label(it) }, color = c.text)
                } else {
                    Text("Chia theo số tiền:", color = c.text)
                    row.participants.forEach { Text("${book.label(it)}: ${(shares[it] ?: 0L).vnd()}", color = c.text) }
                }
                Text("Người ghi: ${book.label(row.author)}", color = c.textMuted)
                if (row.author != book.uid && !group.deleting) {
                    ConfirmAction("Báo cáo vi phạm", "Gửi mã nhóm và mã khoản chi để người quản lý xem xét.", vm) {
                        vm.flag(book, "expense", row.id)
                        close()
                    }
                }
                if (row.canVoid(group, book.uid) && !group.deleting) {
                    ConfirmAction(
                        "Hủy khoản chi",
                        "${row.title} · ${row.amount.vnd()}\n" +
                            (if (row.author == book.uid) "" else "Khoản này do ${book.label(row.author)} ghi, hãy báo cho họ biết. ") +
                            "Khoản chi sẽ biến mất khỏi danh sách và công nợ được tính lại. Không hoàn tiền.",
                        vm
                    ) {
                        vm.voidExpense(group, book, row)
                        close()
                    }
                } else if ((row.author == book.uid || group.isOwner(book.uid)) && !group.deleting) {
                    Text("Không hủy được vì có người đã rời nhóm.", color = c.textMuted)
                }
            }
        },
        confirmButton = { TextButton(onClick = close) { Text("Đóng") } }
    )
}

/** Ô nhập phần của từng người cùng chia, kèm số tiền còn thiếu hoặc vượt. */
@Composable
private fun CustomShares(
    members: List<String>,
    shares: Map<String, Long>,
    book: ExpenseBook,
    vm: OnlineExpenseViewModel,
    row: OnlineExpense
) {
    val c = AppTheme.colors
    if (row.participants.size > MAX_CUSTOM_SHARES) {
        Notice("Chia theo số tiền chỉ hỗ trợ tối đa $MAX_CUSTOM_SHARES người.", error = true)
        return
    }
    members.filter { it in row.participants }.forEach { who ->
        key(who) {
            AppField(
                "Phần của ${book.label(who)} (đ)",
                shares[who]?.toString().orEmpty(),
                {
                    if (it.isEmpty() || it.matches(Regex("[0-9]{1,12}"))) {
                        vm.edit(row.withShare(who, it.toLongOrNull() ?: 0L))
                    }
                },
                keyboardType = KeyboardType.Number
            )
        }
    }
    val left = row.sharesLeft
    when {
        left > 0L -> Text("Còn thiếu ${left.vnd()}", style = AppType.bodyBold, color = c.expense)
        left < 0L -> Text("Vượt ${(-left).vnd()} so với khoản chi", style = AppType.bodyBold, color = c.expense)
        row.participants.any { it !in shares } ->
            Text("Còn người chưa có số tiền. Bỏ chọn người không phải trả.", style = AppType.bodyBold, color = c.expense)
        row.amount > 0L -> Text("Đã khớp với khoản chi", style = AppType.bodyBold, color = c.primary)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExpenseForm(
    state: OnlineDetailState.Ready,
    book: ExpenseBook,
    vm: OnlineExpenseViewModel,
    row: OnlineExpense
) {
    val c = AppTheme.colors
    val uid = state.viewerUid
    BackHandler { vm.edit(null) }
    Column(Modifier.fillMaxSize().background(c.bg).imePadding()) {
        TopBar("Thêm khoản chi", onBack = { vm.edit(null) })
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AppField("Nội dung", row.title, { vm.edit(row.copy(title = it)) })
            AppField(
                "Số tiền (đ)",
                if (row.amount == 0L) "" else row.amount.toString(),
                {
                    if (it.isEmpty() || it.matches(Regex("[0-9]{1,12}"))) {
                        vm.edit(row.copy(amount = it.toLongOrNull() ?: 0L))
                    }
                },
                keyboardType = KeyboardType.Number
            )
            SectionHeader("Danh mục (tùy chọn)")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppChip("Chưa phân loại", row.categoryId == null) { vm.edit(row.copy(categoryId = null)) }
                Catalog.categories.filter { it.type == TxType.EXPENSE }.forEach { cat ->
                    val selected = row.categoryId == cat.id
                    AppChip(cat.name, selected, cat.icon) {
                        vm.edit(row.copy(categoryId = if (selected) null else cat.id))
                    }
                }
            }
            SectionHeader("Người trả")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                state.members.forEach { who ->
                    AppChip(book.label(who), row.paidBy == who) { vm.edit(row.copy(paidBy = who)) }
                }
            }
            SectionHeader("Người cùng chia")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                state.members.forEach { who ->
                    AppChip(book.label(who), who in row.participants) { vm.edit(row.toggleParticipant(who)) }
                }
            }
            SectionHeader("Cách chia")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppChip("Chia đều", row.shares == null) { vm.edit(row.copy(shares = null)) }
                AppChip("Theo số tiền", row.shares != null) { vm.edit(row.copy(shares = row.shares.orEmpty())) }
            }
            row.shares?.let { shares -> CustomShares(state.members, shares, book, vm, row) }
            if (vm.message.isNotBlank()) Notice(vm.message, error = true)
            AppButton("Lưu khoản chi", { vm.save(state.group, uid) }, enabled = !vm.busy && row.sharesReady)
            Spacer(Modifier.height(16.dp))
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

/** Gợi ý ai trả ai, các khoản đang chờ xác nhận và lịch sử thanh toán. */
@Composable
private fun DebtPanel(
    group: SharedGroup,
    book: ExpenseBook,
    result: DebtSummary,
    vm: OnlineExpenseViewModel
) {
    val c = AppTheme.colors
    var history by rememberSaveable { mutableStateOf(false) }
    var limit by rememberSaveable { androidx.compose.runtime.mutableIntStateOf(5) }

    fun line(t: Transfer) = "${book.label(t.from)} → " + "${book.label(t.to)} · " + t.amount.vnd()
    fun sentence(t: Transfer) = "${book.label(t.from)} trả ${book.label(t.to)} ${t.amount.vnd()}"

    val (pending, done) = remember(book.payments) {
        book.payments.partition { it.status == "pending" || it.status == "undo" }
    }
    val waiting = remember(pending) { pending.flatMap { listOf(it.transfer.from, it.transfer.to) }.toSet() }
    val missing = result.balances.any { (id, v) -> v != 0L && !group.isMember(id) }

    AppCard(radius = 20.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PastelBadge(Icons.Rounded.SwapHoriz, "swap")
            Text("Gợi ý thanh toán", style = AppType.titleCard, color = c.text)
        }
        if (missing) {
            Text(
                "Cần mời lại người đã rời nhóm còn số dư trước khi tất toán.",
                Modifier.padding(top = 8.dp), style = AppType.body, color = c.expense
            )
        } else {
            if (result.plan.isEmpty() && pending.isEmpty()) {
                Text(
                    "Mọi người đã cân bằng, không cần chuyển thêm.",
                    Modifier.padding(top = 8.dp), style = AppType.body, color = c.textMuted
                )
            }
            result.plan.filter { it.from !in waiting && it.to !in waiting }.forEach { step ->
                val t = step.copy(amount = minOf(step.amount, 999_999_999_999L))
                Row(
                    Modifier.fillMaxWidth().padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(sentence(t), Modifier.weight(1f), style = AppType.body, color = c.text)
                    // Chỉ người chuyển tiền mới báo được là đã trả
                    if (t.from == book.uid && !group.deleting) {
                        ConfirmAction("Đã trả", line(t) + "\nChỉ ghi sổ sau khi chuyển tiền thật.", vm) {
                            vm.report(book, t)
                        }
                    }
                }
            }
        }

        pending.forEach { p ->
            val t = p.transfer
            val warn = if (p.status == "pending" && !result.fits(t)) {
                "Công nợ đã thay đổi. Xác nhận có thể tạo số dư ngược. "
            } else {
                ""
            }
            val note = warn + "Đối chiếu thực tế: " + line(t) + ". Chỉ ghi sổ."

            Text(sentence(t), Modifier.padding(top = 12.dp), style = AppType.bodyStrong, color = c.text)
            Text(
                if (p.status == "undo") "Đang đề nghị đảo xác nhận" else "Chờ người nhận xác nhận",
                style = AppType.body, color = c.textMuted
            )
            if (warn.isNotEmpty()) Text(warn, style = AppType.body, color = c.expense)

            val actions = if (p.status == "undo") {
                listOf("Đồng ý đảo" to "reversed", "Giữ xác nhận" to "confirmed")
            } else {
                listOf("Đã nhận đủ" to "confirmed", "Từ chối" to "rejected", "Hủy báo chuyển" to "cancelled")
            }
            if (!group.deleting) {
                Row {
                    actions.filter { p.allows(book.uid, it.second) }.forEach { (label, next) ->
                        ConfirmAction(label, note, vm) { vm.resolve(book, p, next) }
                    }
                }
            }
        }

        if (done.isNotEmpty()) {
            TextButton(onClick = { history = !history }) {
                Text(if (history) "Ẩn lịch sử" else "Lịch sử thanh toán (${done.size})")
            }
        }
        if (history) {
            done.take(limit).forEach { p ->
                val label = when (p.status) {
                    "confirmed" -> "Đã nhận"
                    "reversed" -> "Đã đảo xác nhận"
                    "rejected" -> "Đã từ chối"
                    else -> "Đã hủy"
                }
                Text("$label · ${line(p.transfer)}", style = AppType.body, color = c.textMuted)
                if (p.allows(book.uid, "undo") && group.isMember(p.transfer.from) && !group.deleting) {
                    ConfirmAction(
                        "Đề nghị đảo xác nhận",
                        line(p.transfer) + "\nChỉ dùng khi ghi nhầm. Cần người gửi đồng ý. Không chuyển tiền.",
                        vm
                    ) { vm.resolve(book, p, "undo") }
                }
            }
            if (limit < done.size) TextButton(onClick = { limit += 10 }) { Text("Xem thêm") }
        }
    }
}
