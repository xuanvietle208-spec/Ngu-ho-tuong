package com.example.myapp.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.example.myapp.data.FinanceRepository
import com.example.myapp.data.Group
import com.example.myapp.data.GroupExpense
import com.example.myapp.data.Transfer
import com.example.myapp.domain.Catalog
import com.example.myapp.data.AuthRepository
import java.util.UUID
import androidx.lifecycle.viewModelScope
import com.example.myapp.data.SharedGroupRepository
import kotlinx.coroutines.launch
import com.example.myapp.data.GroupInvite
import com.example.myapp.data.GroupInviteRepository
import com.example.myapp.data.InviteCode
import com.example.myapp.data.SharedGroup
import com.example.myapp.data.canRemove
import com.example.myapp.data.SharedGroupsState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import com.example.myapp.data.ExpenseBook
import com.example.myapp.data.OnlineExpense
import com.example.myapp.data.OnlineExpenseRepository
import com.example.myapp.data.Payment
import com.example.myapp.data.canLeave
import com.example.myapp.data.DebtSummary

class GroupsViewModel(
    finance: FinanceRepository,
    private val sharedGroups: SharedGroupRepository
) : ViewModel() {
    // Dữ liệu cục bộ
    val data = finance.data

    // Dữ liệu nhóm trực tuyến
    val onlineGroups = sharedGroups.observeMyGroups()

    var onlineDialogOpen by mutableStateOf(false)
        private set

    var onlineGroupName by mutableStateOf("")
        private set

    var onlineGroupError by mutableStateOf<String?>(null)
        private set

    var isCreatingGroup by mutableStateOf(false)
        private set

    fun openOnlineGroupDialog() {

        if (isCreatingGroup) return

        onlineGroupName = ""
        onlineGroupError = null
        onlineDialogOpen = true
    }

    fun closeOnlineGroupDialog() {

        if (isCreatingGroup) return

        onlineDialogOpen = false
        onlineGroupName = ""
        onlineGroupError = null
    }

    fun onOnlineGroupName(value: String) {
        onlineGroupName = value
        onlineGroupError = null
    }

    fun createOnlineGroup() {
        if (isCreatingGroup || !onlineDialogOpen) return

        val name = onlineGroupName.trim()

        if (name.isBlank()) {
            onlineGroupError = "Vui lòng nhập tên nhóm"
            return
        }

        if (name.length > 100) {
            onlineGroupError = "Tên nhóm tối đa 100 ký tự"
            return
        }

        isCreatingGroup = true
        onlineGroupError = null

        viewModelScope.launch {

            try {

                val error = sharedGroups.createGroup(name)

                if (error == null) {

                    onlineDialogOpen = false
                    onlineGroupName = ""

                } else {

                    onlineGroupError = error
                }

            } finally {

                isCreatingGroup = false
            }
        }
    }
}

class GroupDetailViewModel(
    private val finance: FinanceRepository,
    private val groupId: String
) : ViewModel() {
    val data = finance.data

    var paymentError by mutableStateOf<String?>(null)
        private set

    fun clearPaymentError() {
        paymentError = null
    }

    // Lỗi khi đổi tên hoặc xóa nhóm, hiện ngay trong hộp thoại
    var manageError by mutableStateOf<String?>(null)
        private set

    fun clearManageError() {
        manageError = null
    }

    fun rename(name: String): Boolean = manage {
        finance.update { it.renameLocalGroup(groupId, name) }
    }

    fun delete(): Boolean = manage {
        finance.update { it.deleteLocalGroup(groupId) }
    }

    private fun manage(action: () -> Unit): Boolean {
        manageError = null

        return try {
            action()
            true
        } catch (e: IllegalArgumentException) {
            manageError = e.message ?: "Không thể cập nhật nhóm"
            false
        }
    }

    fun markPaid(
        displayedGroup: Group,
        transfer: Transfer
    ): Boolean {

        paymentError = null

        return try {

            finance.update { current ->

                val group = requireNotNull(
                    current.group(groupId)
                ) {
                    "Nhóm không tồn tại"
                }

                require(group == displayedGroup) {
                    "Công nợ đã thay đổi, vui lòng kiểm tra lại"
                }

                require(group.dataError() == null) {
                    "Dữ liệu nhóm không hợp lệ"
                }

                require(transfer in group.suggestions()) {
                    "Khoản thanh toán không còn hợp lệ"
                }

                current.markPaid(
                    groupId,
                    transfer
                )
            }

            true

        } catch (e: IllegalArgumentException) {

            paymentError = e.message
                ?: "Không thể xác nhận thanh toán"

            false
        }
    }
}

class AddGroupExpenseViewModel(
    private val finance: FinanceRepository,
    private val groupId: String
) : ViewModel() {
    val group: Group? = finance.data.value.group(groupId)

    var title by mutableStateOf("")

    var amount by mutableStateOf("")
        private set

    var paidBy by mutableStateOf(Catalog.ME)

    var selected by mutableStateOf(
        group?.members.orEmpty().map { it.id }
    )
        private set

    var saveError by mutableStateOf<String?>(null)
        private set

    private var tried by mutableStateOf(false)

    private var saved = false

    val amountValue: Long
        get() = if (
            amount.length <= 12 &&
            amount.all { it in '0'..'9' }
        ) {
            amount.toLongOrNull() ?: 0L
        } else {
            0L
        }

    val titleError: String?
        get() = if (tried && title.isBlank()) {
            "Vui lòng nhập nội dung"
        } else {
            null
        }

    val amountError: String?
        get() = when {

            !tried -> null

            amount.isBlank() ->
                "Vui lòng nhập số tiền"

            amount.any { it !in '0'..'9' } ->
                "Số tiền chỉ được chứa chữ số"

            amount.length > 12 ->
                "Số tiền tối đa 12 chữ số"

            amountValue <= 0L ->
                "Số tiền phải lớn hơn 0"

            else -> null
        }

    val selectionError: Boolean
        get() = tried && selected.isEmpty()

    fun onAmount(value: String) {
        amount = value
        saveError = null
    }

    fun toggle(memberId: String) {

        if (group?.members?.none {
                it.id == memberId
            } != false
        ) return

        selected = if (memberId in selected) {
            selected - memberId
        } else {
            selected + memberId
        }

        saveError = null
    }

    fun save(): Boolean {

        if (saved) return false

        tried = true
        saveError = null

        if (
            titleError != null ||
            amountError != null ||
            selectionError
        ) {
            return false
        }

        val expense = GroupExpense(
            id = System.nanoTime(),
            title = title.trim(),
            paidBy = paidBy,
            amount = amountValue,
            participants = selected.toList()
        )

        return try {

            finance.update { current ->
                current.addGroupExpense(
                    groupId,
                    expense
                )
            }

            saved = true

            true

        } catch (e: IllegalArgumentException) {

            saveError = e.message
                ?: "Không thể lưu khoản chi"

            false
        }
    }
}

class AddGroupViewModel(
    private val finance: FinanceRepository,
    private val auth: AuthRepository
) : ViewModel() {
    var name by mutableStateOf("")
        private set

    var members by mutableStateOf("")
        private set

    var nameError by mutableStateOf<String?>(null)
        private set

    var saveError by mutableStateOf<String?>(null)
        private set

    private var saved = false

    // Tên người dùng đang đăng nhập
    val ownerName: String
        get() = auth.session.value
            ?.name
            ?.trim()
            .orEmpty()

    // Cập nhật tên nhóm
    fun onName(value: String) {
        name = value
        nameError = null
        saveError = null
    }

    // Cập nhật danh sách thành viên
    fun onMembers(value: String) {
        members = value
        saveError = null
    }

    // Tách chuỗi thành danh sách thành viên
    fun parseMembers(): List<String> {

        return members
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }

    // Lưu nhóm
    fun save(): Boolean {

        if (saved) return false

        nameError = null
        saveError = null

        val session = auth.session.value

        if (session == null) {
            saveError = "Vui lòng đăng nhập lại"
            return false
        }

        if (name.isBlank()) {
            nameError = "Vui lòng nhập tên nhóm"
            return false
        }

        val creatorName = session.name.trim()

        if (creatorName.isBlank()) {
            saveError = "Không tìm thấy tên người dùng"
            return false
        }

        val groupId = UUID.randomUUID().toString()

        val groupName = name.trim()

        val memberNames = parseMembers()

        return try {

            finance.update { current ->

                current.createLocalGroup(
                    groupId = groupId,
                    groupName = groupName,
                    ownerName = creatorName,
                    memberNames = memberNames
                )
            }

            if (finance.data.value.group(groupId) == null) {
                saveError = "Chưa thể lưu nhóm, vui lòng thử lại"
                return false
            }

            saved = true

            true

        } catch (e: IllegalArgumentException) {

            saveError = e.message
                ?: "Không thể tạo nhóm"

            false
        }
    }
}

class JoinGroupViewModel(
    private val invites: GroupInviteRepository
) : ViewModel() {

    val inbox = invites.observeInbox()

    var code by mutableStateOf("")
        private set

    var codeError by mutableStateOf<String?>(null)
        private set

    var message by mutableStateOf<String?>(null)
        private set

    var busy by mutableStateOf(false)
        private set

    var sent by mutableStateOf(false)
        private set

    fun onCode(value: String) {
        if (busy || sent) return
        code = value.trim().uppercase()
        codeError = null
        message = null
    }

    fun validateCode(): Boolean {
        codeError = if (InviteCode.valid(code)) {
            null
        } else {
            "Nhập 6 chữ cái hoặc chữ số"
        }
        return codeError == null
    }

    private fun submit(
        action: suspend () -> String
    ) {
        if (busy) return
        busy = true
        message = null
        viewModelScope.launch {
            try {
                message = action()

            } catch (e: CancellationException) {
                throw e

            } catch (e: IllegalArgumentException) {
                message = e.message

            } catch (e: Exception) {
                message = "Chưa thực hiện được. Kiểm tra mạng, mã mời, thời hạn và quyền truy cập."

            } finally {
                busy = false
            }
        }
    }
    fun issue(groupId: String) = submit {
        invites.issue(groupId)

        "Đã tạo mã. Mỗi mã dùng cho một người trong 10 phút."
    }

    fun requestJoin() {
        if (sent || busy || !validateCode()) return
        val input = code
        submit {
            invites.request(input)
            sent = true

            "Đã gửi yêu cầu. Nhóm sẽ xuất hiện sau khi chủ nhóm duyệt."
        }
    }

    fun decide(
        invite: GroupInvite,
        approve: Boolean
    ) = submit {
        invites.decide(invite, approve)

        if (approve) {
            "Đã thêm thành viên."
        } else {
            "Đã hủy mã."
        }
    }

}

sealed interface OnlineDetailState {
    data object Loading : OnlineDetailState

    data object Waiting : OnlineDetailState

    data object SignedOut : OnlineDetailState

    data object Unavailable : OnlineDetailState

    data class Error(
        val message: String
    ) : OnlineDetailState

    data class Ready(
        val group: SharedGroup,
        val viewerUid: String
    ) : OnlineDetailState {
        val members: List<String> =
            group.memberUids.sortedBy { uid ->
                when (uid) {
                    group.ownerUid -> 0

                    viewerUid -> 1

                    else -> 2
                }
            }
    }
}

class OnlineGroupDetailViewModel(
    private val id: String,
    private val groups: SharedGroupRepository,
    private val auth: AuthRepository
) : ViewModel() {
    private val refresh = MutableStateFlow(0)
    private fun select(
        state: SharedGroupsState,
        uid: String
    ): OnlineDetailState =
        when (state) {
            SharedGroupsState.Loading ->
                OnlineDetailState.Loading

            SharedGroupsState.WaitingForServer ->
                OnlineDetailState.Waiting

            SharedGroupsState.SignedOut ->
                OnlineDetailState.SignedOut

            is SharedGroupsState.Error ->
                OnlineDetailState.Error(
                    state.message
                )
            is SharedGroupsState.Success -> {
                val group = state.groups.firstOrNull {

                    it.id == id && it.isMember(uid)
                }

                if (group == null) {
                    OnlineDetailState.Unavailable

                } else {
                    OnlineDetailState.Ready(
                        group,
                        uid
                    )
                }
            }
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    val detail: Flow<OnlineDetailState> =
        auth.session.flatMapLatest { session ->
            val uid = session?.uid
            if (uid.isNullOrBlank()) {
                flowOf(
                    OnlineDetailState.SignedOut
                )

            } else {
                refresh.flatMapLatest {
                    groups.observeMyGroups()
                        .map { state ->

                            select(state, uid)
                        }
                        .onStart {
                            emit(
                                OnlineDetailState.Loading
                            )
                        }
                        .catch {
                            emit(
                                OnlineDetailState.Error(
                                    "Không tải được nhóm. Hãy thử lại."
                                )
                            )
                        }
                }
            }
        }

    fun retry() {
        refresh.update {
            it + 1
        }
    }
}

class OnlineExpenseViewModel(
    private val id: String,
    private val repo: OnlineExpenseRepository,
    private val auth: AuthRepository

) : ViewModel() {
    private val refresh = MutableStateFlow(0)

    var draft by mutableStateOf<OnlineExpense?>(null)
        private set

    var busy by mutableStateOf(false)
        private set

    var message by mutableStateOf("")
        private set

    @OptIn(ExperimentalCoroutinesApi::class)
    val book = auth.session.flatMapLatest { session ->
        val uid = session?.uid
        if (uid.isNullOrBlank()) {
            flowOf(ExpenseBook())
        } else {
            refresh.flatMapLatest {
                repo.observe(id, uid)
                    .onStart {
                        emit(ExpenseBook())
                    }
                    .catch {
                        emit(
                            ExpenseBook(
                                error = "Không tải được khoản chi. Kiểm tra mạng và Rules."
                            )
                        )
                    }
            }
        }
    }

    fun retry() {
        refresh.update {
            it + 1
        }
    }

    fun edit(row: OnlineExpense?) {
        if (busy) return
        message = ""
        draft = row
    }

    private fun submit(
        uid: String,
        action: suspend () -> String
    ) {
        if (busy || auth.session.value?.uid != uid) {
            return
        }
        busy = true
        message = ""
        viewModelScope.launch {
            try {
                message = action()
            } catch (e: CancellationException) {
                throw e
            } catch (e: IllegalArgumentException) {
                message = e.message.orEmpty()
            } catch (e: Exception) {
                message = "Chưa xác nhận được. Kiểm tra kết nối và danh sách trước khi thử lại."
            } finally {
                busy = false
            }
        }
    }

    fun rename(
        uid: String,
        name: String
    ) = submit(uid) {
        repo.rename(
            id,
            uid,
            name
        )

        "Đã lưu tên trong nhóm."
    }

    fun save(
        group: SharedGroup,
        uid: String
    ) {
        val row = draft ?: return

        submit(uid) {
            require(group.id == id) {
                "Sai nhóm"
            }

            repo.add(
                group,
                uid,
                row
            )

            draft = null

            "Đã lưu khoản chi."
        }
    }

    fun report(
        book: ExpenseBook,
        t: Transfer
    ) = submit(book.uid) {
        repo.report(
            id,
            book.uid,
            book,
            t
        )

        "Đang chờ người nhận xác nhận."
    }

    fun resolve(
        book: ExpenseBook,
        p: Payment,
        status: String
    ) = submit(book.uid) {
        repo.resolve(
            id,
            book.uid,
            p,
            status
        )

        "Đã cập nhật trạng thái thanh toán."
    }

    fun voidExpense(
        group: SharedGroup,
        book: ExpenseBook,
        row: OnlineExpense
    ) = submit(book.uid) {
        require(group.id == id) {
            "Sai nhóm"
        }

        repo.voidExpense(
            group,
            book.uid,
            row
        )

        "Đã hủy khoản chi. Bạn có thể nhập lại khoản đúng."
    }

    // Bật lên sau khi xóa nhóm xong để màn hình tự quay lại danh sách
    var closed by mutableStateOf(false)
        private set

    fun clearMessage() {
        if (!busy) message = ""
    }

    fun renameGroup(
        group: SharedGroup,
        uid: String,
        name: String
    ) = submit(uid) {
        require(group.id == id) {
            "Sai nhóm"
        }

        repo.renameGroup(
            group,
            uid,
            name
        )

        "Đã đổi tên nhóm."
    }

    fun removeMember(
        group: SharedGroup,
        book: ExpenseBook,
        target: String
    ) = submit(book.uid) {
        require(group.id == id && book.canRemove(group, target)) {
            "Thành viên cần tất toán và xử lý xong yêu cầu trước khi bị mời ra."
        }

        repo.removeMember(
            group,
            book.uid,
            target
        )

        "Đã mời thành viên ra khỏi nhóm."
    }

    fun deleteGroup(
        group: SharedGroup,
        uid: String
    ) = submit(uid) {
        require(group.id == id) {
            "Sai nhóm"
        }

        repo.deleteGroup(
            group,
            uid
        )

        closed = true

        "Đã xóa nhóm."
    }

    fun leave(
        group: SharedGroup,
        book: ExpenseBook,
        debt: DebtSummary
    ) = submit(book.uid) {
        require(group.id == id && book.canLeave(group, debt)) {
            "Bạn cần tất toán và xử lý xong yêu cầu trước khi rời nhóm."
        }

        repo.leave(
            group,
            book.uid
        )

        "Đã rời nhóm."
    }
}
