package com.example.myapp.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapp.data.AuthRepository
import com.example.myapp.data.FinanceRepository
import com.example.myapp.data.Settings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import com.example.myapp.domain.postDueTransactions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import com.example.myapp.domain.FinanceData
import com.example.myapp.domain.ScheduleNotice
import com.example.myapp.domain.scheduleNotice

/** Khởi động ứng dụng: nạp dữ liệu của phiên đăng nhập đã lưu và cung cấp giao diện sáng/tối. */
class AppViewModel(
    private val auth: AuthRepository,
    private val finance: FinanceRepository,
    displaySettings: Flow<Settings>,
) : ViewModel() {
    var ready by mutableStateOf(false)
        private set
    val signedIn: Boolean get() = auth.session.value != null
    val settings = displaySettings.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    var scheduleError by mutableStateOf(false)
        private set

    /** Kỳ lặp vừa ghi làm ví âm. Giữ đến khi người dùng đóng, kể cả khi ghi thêm kỳ khác. */
    var scheduleNotice by mutableStateOf<ScheduleNotice?>(null)
        private set

    fun dismissScheduleNotice() {
        scheduleNotice = null
    }

    // Chỉ áp dụng nếu dữ liệu và phiên vẫn là bản đã đọc trước khi tính.
    suspend fun observeSchedules(today: Int) {
        scheduleError = false
        var failed: FinanceData? = null
        finance.data.collect { snapshot ->
            if (snapshot == failed) return@collect
            failed = null
            scheduleError = false
            val posted = withContext(Dispatchers.Default) { snapshot.postDueTransactions(today) }
            if (posted === snapshot) return@collect
            try {
                finance.updateAndAwait { current -> if (current === snapshot) posted else current }
                if (finance.data.value === posted) {
                    scheduleNotice(snapshot, posted)?.let { notice ->
                        scheduleNotice = scheduleNotice?.plus(notice) ?: notice
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Không lặp ghi liên tục nếu ổ đĩa đầy. Thử lại khi mở lại ứng dụng.
                failed = snapshot
                scheduleError = true
            }
        }
    }

    var openFailed by mutableStateOf(false)
        private set

    init { loadSession() }

    fun retryOpen() {
        if (openFailed) loadSession()
    }

    private fun loadSession() {
        openFailed = false
        viewModelScope.launch {
            try {
                auth.session.value?.let { session ->
                    finance.openUser(session)
                }
                ready = true
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                openFailed = true
            }
        }
    }
}
