package com.example.myapp.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.example.myapp.data.Transfer
import com.example.myapp.data.AuthRepository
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
    private val sharedGroups: SharedGroupRepository
) : ViewModel() {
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

    fun flag(book: ExpenseBook, type: String, target: String) = submit(book.uid) {
        repo.flag(id, book.uid, type, target)
        "Đã ghi nhận báo cáo vi phạm."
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
