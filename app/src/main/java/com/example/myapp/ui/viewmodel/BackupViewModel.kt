package com.example.myapp.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapp.data.BackupCodec
import com.example.myapp.data.BackupInfo
import com.example.myapp.data.BackupRepository
import com.example.myapp.data.FinanceRepository
import com.example.myapp.data.backupCounts
import com.example.myapp.domain.FinanceDate
import com.example.myapp.domain.postDueWithNotice
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class BackupTask { Checking, Backup, Restore }

/** Màn sao lưu/khôi phục thủ công dữ liệu tài chính lên Firestore. */
class BackupViewModel(
    private val finance: FinanceRepository,
    private val backup: BackupRepository,
    private val worker: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {
    val data = finance.data

    /** Bản sao lưu gần nhất trên cloud; `null` nếu chưa có hoặc chưa kiểm tra xong. */
    var info by mutableStateOf<BackupInfo?>(null)
        private set

    /** Việc đang chạy, `null` nếu rảnh. Chỉ cho chạy một việc một lúc. */
    var task by mutableStateOf<BackupTask?>(null)
        private set

    /** Đã kiểm tra được cloud (kể cả khi chưa có bản sao lưu nào). */
    var checked by mutableStateOf(false)
        private set

    var message by mutableStateOf<String?>(null)
        private set

    var error by mutableStateOf<String?>(null)
        private set

    /** Bản sao lưu người dùng đang được hỏi xác nhận khôi phục; khôi phục đúng bản này. */
    var restoreTarget by mutableStateOf<BackupInfo?>(null)
        private set

    val confirmingRestore: Boolean get() = restoreTarget != null

    /** Bản sao lưu sẽ bị thay thế nếu người dùng xác nhận; `null` nếu không đang hỏi. */
    var overwriteTarget by mutableStateOf<BackupInfo?>(null)
        private set

    val confirmingOverwrite: Boolean get() = overwriteTarget != null

    /**
     * Dữ liệu trên máy ít hơn bản sao lưu sắp bị thay: dấu hiệu vừa cài lại app
     * (chỉ có dữ liệu mặc định) hoặc đã xóa nhiều. Khi đó nên khôi phục trước thay vì sao lưu đè.
     */
    val overwriteLosesData: Boolean
        get() = overwriteTarget?.let { finance.data.value.backupCounts().total < it.counts.total } ?: false

    val busy: Boolean get() = task != null

    init {
        refresh()
    }

    fun refresh() = launchTask(BackupTask.Checking) { checkLatest() }

    private suspend fun checkLatest() {
        backup.latest()
            .onSuccess { info = it; checked = true }
            .onFailure { error = it.message }
    }

    /**
     * Bấm "Sao lưu ngay". Nếu đã có bản sao lưu thì phải được xác nhận mới ghi đè, để dữ liệu mặc định
     * sau khi cài lại app không vô tình thay bản sao lưu đang có.
     */
    fun askBackup() {
        if (busy) return
        // Kiểm tra trước cả bước xác nhận. Repository kiểm tra lại ảnh chụp thực tế khi tải lên.
        val snapshot = finance.data.value
        launchTask(BackupTask.Checking, onDone = {
            if (error == null && checked) {
                val existing = info
                if (existing == null) startBackup(replacing = null) else overwriteTarget = existing
            }
        }) {
            val problem = withContext(worker) { BackupCodec.problemOf(snapshot) }
            if (problem != null) {
                error = "Dữ liệu trên máy không hợp lệ nên chưa thể sao lưu: $problem"
            } else if (!checked) checkLatest()
        }
    }

    fun cancelOverwrite() {
        overwriteTarget = null
    }

    fun confirmOverwrite() {
        val target = overwriteTarget ?: return
        overwriteTarget = null
        startBackup(replacing = target.id)
    }

    private fun startBackup(replacing: String?) = launchTask(BackupTask.Backup) {
        backup.backup(finance.data.value, replacing)
            .onSuccess {
                info = it
                checked = true
                message = "Đã sao lưu ${it.counts.txns} giao dịch và ${it.counts.wallets} ví."
            }
            .onFailure {
                error = it.message
                // Có thể thiết bị khác vừa sao lưu: cập nhật lại để người dùng thấy bản hiện có.
                backup.latest().onSuccess { latest -> info = latest }
            }
    }

    /** Khôi phục ghi đè dữ liệu trên máy nên phải được người dùng xác nhận trước. */
    fun askRestore() {
        if (!busy) restoreTarget = info
    }

    fun cancelRestore() {
        restoreTarget = null
    }

    fun confirmRestore() {
        val target = restoreTarget ?: return
        restoreTarget = null
        launchTask(BackupTask.Restore) {
            backup.restore(target.id)
                .onSuccess { restored ->
                    try {
                        // Nhóm chia tiền nằm trên Firestore riêng nên giữ nguyên.
                        // Chỉ báo thành công sau khi Room đã lưu xong.
                        // Ghi bù trong cùng lần khôi phục để lỗi Room hoàn tác cả lịch và số dư.
                        // Bộ đếm id của máy phải được áp dụng TRƯỚC khi ghi bù: các kỳ ghi bù cũng được cấp id,
                        // nên nếu dùng bộ đếm của bản sao lưu thì chúng có thể nhận lại id đã dùng trên máy này.
                        val today = FinanceDate.today()
                        val localLastId = finance.data.value.lastId
                        val prepared = withContext(worker) { restored.withCounterAtLeast(localLastId).postDueWithNotice(today) }
                        var posting = prepared
                        finance.updateAndAwait { current ->
                            // Máy vừa cấp thêm id trong lúc đang tính (thêm giao dịch/ví): tính lại trên bộ đếm mới nhất.
                            posting = if (current.lastId > localLastId) {
                                restored.withCounterAtLeast(current.lastId).postDueWithNotice(today)
                            } else prepared
                            posting.data.copy(groups = current.groups)
                        }
                        val ready = posting.data
                        val extra = ready.txns.size - restored.txns.size
                        message = "Đã khôi phục ${restored.txns.size} giao dịch và ${restored.wallets.size} ví vào máy." +
                            (if (extra > 0) " Đã ghi bù $extra giao dịch lặp." else "") +
                            (posting.notice?.let { n ->
                                " Có kỳ chi được ghi khi ví thiếu tiền: " +
                                    n.overdrafts.map { it.wallet.name }.distinct().joinToString() + "."
                            } ?: "")
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        error = "Không lưu được dữ liệu khôi phục vào máy, dữ liệu cũ được giữ nguyên."
                    }
                }
                .onFailure {
                    error = it.message
                    // Có thể bản đó đã bị thay bằng bản mới hơn: cập nhật lại để người dùng thấy.
                    backup.latest().onSuccess { latest -> info = latest }
                }
        }
    }

    private fun launchTask(kind: BackupTask, onDone: () -> Unit = {}, block: suspend () -> Unit) {
        if (busy) return
        task = kind
        message = null
        error = null
        viewModelScope.launch {
            try {
                block()
            } finally {
                task = null
            }
            onDone()
        }
    }
}
