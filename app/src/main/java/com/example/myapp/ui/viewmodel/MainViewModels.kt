package com.example.myapp.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapp.data.AccountRemoval
import com.example.myapp.data.AuthRepository
import com.example.myapp.data.FinanceExporter
import com.example.myapp.data.FinanceRepository
import com.example.myapp.data.SettingsRepository
import com.example.myapp.data.TxType
import com.example.myapp.data.Txn
import com.example.myapp.domain.Catalog
import com.example.myapp.domain.FinanceData
import com.example.myapp.domain.FinanceDate
import com.example.myapp.domain.TxnDeletion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.myapp.domain.DateRange
import com.example.myapp.domain.ReportDateUtils
import com.example.myapp.domain.ReportPeriod
import com.example.myapp.domain.ExpenseAnalytics
import com.example.myapp.domain.ExpenseComparison
import com.example.myapp.domain.ExportFormat
import com.example.myapp.domain.ExportReport
import com.example.myapp.domain.FinanceExport
import com.example.myapp.domain.MonthlyExpense
import com.example.myapp.domain.stopRepeating

class OverviewViewModel(
    finance: FinanceRepository,
    private val auth: AuthRepository,
    private val settingsRepo: SettingsRepository,
) : ViewModel() {
    val data = finance.data
    val userName get() = auth.session.value?.name.orEmpty()
    val firstName get() = auth.session.value?.firstName ?: "bạn"

    suspend fun toggleHideBalance() = settingsRepo.toggleHideBalance()
}

class ReportViewModel(
    finance: FinanceRepository,
    private val exporter: FinanceExporter? = null,
) : ViewModel() {

    // Dữ liệu tài chính gốc
    val data = finance.data

    // Mặc định xem báo cáo tháng
    var period by mutableStateOf(ReportPeriod.MONTH)
        private set

    // 0: Biểu đồ, 1: Tổng quan (lịch theo tháng)
    var reportTab by mutableIntStateOf(0)

    var overviewMonthOffset by mutableIntStateOf(0)
        private set

    var selectedOverviewDay by mutableStateOf<Int?>(null)
        private set

    // Độ lệch so với kỳ hiện tại
    var offset by mutableIntStateOf(0)
        private set

    // Danh sách các loại báo cáo
    val periods = ReportPeriod.entries

    // Chọn loại báo cáo
    fun selectPeriod(index: Int) {

        val selected = periods.getOrNull(index)
            ?: return

        period = selected

        offset = 0
    }

    // Quay về kỳ trước
    fun previousPeriod() {
        offset--
    }

    // Chuyển sang kỳ sau
    fun nextPeriod() {
        if (offset < 0) {
            offset++
        }
    }

    // Quay về kỳ hiện tại
    fun resetPeriod() {
        offset = 0
    }

    // Kiểm tra có thể chuyển sang kỳ sau không
    val canGoNext: Boolean
        get() = offset < 0

    fun previousOverviewMonth() {
        overviewMonthOffset--
        selectedOverviewDay = null
    }

    fun nextOverviewMonth() {
        if (overviewMonthOffset < 0) {
            overviewMonthOffset++
            selectedOverviewDay = null
        }
    }

    fun resetOverviewMonth() {
        overviewMonthOffset = 0
        selectedOverviewDay = null
    }

    val canGoNextOverviewMonth: Boolean
        get() = overviewMonthOffset < 0

    fun selectOverviewDay(day: Int) {
        selectedOverviewDay = if (selectedOverviewDay == day) null else day
    }

    fun overviewMonthRange(today: Int): DateRange =
        ReportDateUtils.getRange(ReportPeriod.MONTH, today, overviewMonthOffset)

    fun overviewMonthTitle(range: DateRange): String =
        ReportDateUtils.getTitle(ReportPeriod.MONTH, range)

    /**
     * Ngày đang chọn, chỉ khi còn thuộc tháng đang hiển thị [range]. Tháng đổi mà không qua nút chuyển
     * tháng (qua nửa đêm cuối tháng, đổi múi giờ) thì ngày cũ của tháng trước không còn hiệu lực.
     */
    fun overviewDay(range: DateRange): Int? = selectedOverviewDay?.takeIf { range.containsDate(it) }

    /** Dọn trạng thái khi ngày đã chọn không còn thuộc tháng đang hiển thị. */
    fun syncOverviewDay(range: DateRange) {
        if (selectedOverviewDay != null && overviewDay(range) == null) selectedOverviewDay = null
    }

    /** Khoảng thời gian để xuất báo cáo ở tab Tổng quan: ngày đang chọn hợp lệ, nếu không thì cả tháng. */
    fun overviewExportRange(range: DateRange): DateRange =
        overviewDay(range)?.let { DateRange(it, it) } ?: range

    fun overviewTransactions(source: FinanceData, range: DateRange): List<Txn> {
        val selected = overviewDay(range)
        return source.recentFirst
            .filter { it.type == TxType.INCOME || it.type == TxType.EXPENSE }
            .filter { if (selected != null) it.day == selected else range.containsDate(it.day) }
    }

    fun overviewDaysWithActivity(source: FinanceData, range: DateRange): Set<Int> =
        source.txns
            .asSequence()
            .filter { (it.type == TxType.INCOME || it.type == TxType.EXPENSE) && range.containsDate(it.day) }
            .map { it.day }
            .toSet()

    // Lấy khoảng ngày của kỳ đang chọn
    fun getRange(today: Int): DateRange {
        return ReportDateUtils.getRange(
            period = period,
            date = today,
            offset = offset
        )
    }

    // Lấy tiêu đề báo cáo
    fun getTitle(range: DateRange): String {
        return ReportDateUtils.getTitle(
            period = period,
            range = range
        )
    }

    // Lọc dữ liệu báo cáo
    fun getReportData(
        source: FinanceData,
        range: DateRange
    ): FinanceData {
        return source.forRange(range)
    }

    var pendingSaveReport by mutableStateOf<Pair<ExportReport, ExportFormat>?>(null)
        private set
    var exporting by mutableStateOf(false)
        private set

    fun buildExportReport(
        source: FinanceData,
        filterType: TxType?,
        range: DateRange,
        allTime: Boolean,
        title: String,
    ): ExportReport = FinanceExport.buildReport(
        data = source,
        filterType = filterType,
        fromDate = if (allTime) null else range.startDate,
        toDate = if (allTime) null else range.endDate,
        title = title,
    )

    fun prepareSaveExport(report: ExportReport, format: ExportFormat) {
        pendingSaveReport = report to format
    }

    fun clearPendingSave() {
        pendingSaveReport = null
    }

    fun exportToCacheAsync(
        report: ExportReport,
        format: ExportFormat,
        onSuccess: (java.io.File) -> Unit,
        onError: (Throwable) -> Unit,
    ) {
        if (exporting) return
        exporting = true
        viewModelScope.launch {
            try {
                val file = withContext(Dispatchers.IO) {
                    exportToCache(report, format)
                }
                onSuccess(file)
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                onError(t)
            } finally {
                exporting = false
            }
        }
    }

    fun savePendingToStream(
        openStream: () -> java.io.OutputStream?,
        onSuccess: () -> Unit,
        onError: (Throwable) -> Unit,
    ) {
        val pending = pendingSaveReport ?: return
        pendingSaveReport = null
        exporting = true
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    openStream()?.use { out ->
                        exportToStream(pending.first, pending.second, out)
                    } ?: error("Không mở được tệp để ghi")
                }
                onSuccess()
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                onError(t)
            } finally {
                exporting = false
            }
        }
    }

    fun exportToCache(report: ExportReport, format: ExportFormat): java.io.File =
        requireNotNull(exporter) { "Chưa khởi tạo bộ xuất file" }.exportToCache(report, format)

    fun exportToStream(report: ExportReport, format: ExportFormat, out: java.io.OutputStream) {
        val exp = requireNotNull(exporter) { "Chưa khởi tạo bộ xuất file" }
        when (format) {
            ExportFormat.PDF -> exp.exportPdf(report, out)
            ExportFormat.EXCEL -> exp.exportExcelCsv(report, out)
        }
    }

    // Lấy dữ liệu biểu đồ 6 tháng
    fun getMonthlyExpenses(
        source: FinanceData,
        today: Int
    ): List<MonthlyExpense> {

        val range = getRange(today)

        val endDate = minOf(
            range.endDate,
            today
        )

        return ExpenseAnalytics.lastSixMonths(
            data = source,
            endDate = endDate
        )
    }

    // So sánh với kỳ trước
    fun getExpenseComparison(
        source: FinanceData,
        today: Int
    ): ExpenseComparison {

        return ExpenseAnalytics.compareExpenses(
            data = source,
            period = period,
            date = today,
            offset = offset
        )
    }

    var chartStyle by mutableIntStateOf(0) // 0 đường cong, 1 cột
    var listType by mutableStateOf(TxType.EXPENSE)

    /** Số liệu cho biểu đồ: nhãn trục, thu và chi theo từng mốc, [pastCount] mốc đã diễn ra. */
    data class Series(val labels: List<String>, val income: List<Long>, val expense: List<Long>, val pastCount: Int)

    fun series(d: FinanceData, range: DateRange, today: Int): Series = buildSeries(d, period, range, today)

    companion object {
        private val weekdays = listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")

        val calendarWeekdays = weekdays

        /** Số giao dịch hiển thị mỗi lần ở tab Tổng quan; bấm "Xem thêm" để mở tiếp. */
        const val OVERVIEW_PAGE = 30

        /**
         * Tổng thu - chi của từng ngày, tính trên TOÀN BỘ [txns] (không phải phần đang hiển thị): một ngày có
         * giao dịch nằm ở nhiều trang thì tổng vẫn đúng ngay từ trang đầu.
         */
        fun overviewDayNets(txns: List<Txn>): Map<Int, Long> {
            val nets = HashMap<Int, Long>()
            for (t in txns) {
                val signed = when (t.type) {
                    TxType.INCOME -> t.amount
                    TxType.EXPENSE -> -t.amount
                    TxType.TRANSFER -> 0L
                }
                nets[t.day] = (nets[t.day] ?: 0L) + signed
            }
            return nets
        }

        fun buildMonthCalendarCells(range: DateRange): List<Int?> {
            val year = FinanceDate.year(range.startDate)
            val month = FinanceDate.month(range.startDate)
            val cal = java.util.GregorianCalendar().apply {
                clear()
                set(year, month - 1, 1, 12, 0)
            }
            val leadingEmpty = (cal.get(java.util.Calendar.DAY_OF_WEEK) - java.util.Calendar.MONDAY + 7) % 7
            val daysInMonth = cal.getActualMaximum(java.util.Calendar.DAY_OF_MONTH)
            val cells = MutableList<Int?>(leadingEmpty) { null }
            for (d in 1..daysInMonth) {
                cells += year * 10000 + month * 100 + d
            }
            while (cells.size % 7 != 0) cells += null
            return cells
        }

        private fun toInt(c: java.util.Calendar) =
            c.get(java.util.Calendar.YEAR) * 10000 + (c.get(java.util.Calendar.MONTH) + 1) * 100 + c.get(java.util.Calendar.DAY_OF_MONTH)

        /** Chia kỳ báo cáo thành các mốc: tuần theo ngày, tháng theo ngày, năm theo tháng. */
        fun buildSeries(d: FinanceData, period: ReportPeriod, range: DateRange, today: Int): Series {
            val cal = java.util.GregorianCalendar().apply {
                clear()
                set(FinanceDate.year(range.startDate), FinanceDate.month(range.startDate) - 1, FinanceDate.day(range.startDate), 12, 0)
            }
            val buckets = mutableListOf<Pair<String, IntRange>>()
            when (period) {
                ReportPeriod.WEEK -> repeat(7) { i ->
                    val day = toInt(cal)
                    buckets += weekdays[i] to day..day
                    cal.add(java.util.Calendar.DAY_OF_MONTH, 1)
                }
                ReportPeriod.MONTH -> while (toInt(cal) <= range.endDate) {
                    val day = toInt(cal)
                    val n = FinanceDate.day(day)
                    buckets += (if (n == 1 || n % 5 == 0) "$n" else "") to day..day
                    cal.add(java.util.Calendar.DAY_OF_MONTH, 1)
                }
                ReportPeriod.YEAR -> {
                    val y = FinanceDate.year(range.startDate)
                    for (m in 1..12) buckets += "T$m" to (y * 10000 + m * 100 + 1)..(y * 10000 + m * 100 + 31)
                }
            }
            val indices = buckets.indices.associateBy { buckets[it].second.first }
            val income = LongArray(buckets.size)
            val expense = LongArray(buckets.size)
            for (t in d.txns) {
                if (!range.containsDate(t.day)) continue
                val key = if (period == ReportPeriod.YEAR) t.day / 100 * 100 + 1 else t.day
                val index = indices[key] ?: continue
                when (t.type) {
                    TxType.INCOME -> income[index] += t.amount
                    TxType.EXPENSE -> expense[index] += t.amount
                    TxType.TRANSFER -> Unit
                }
            }
            return Series(
                labels = buckets.map { it.first },
                income = income.toList(),
                expense = expense.toList(),
                pastCount = buckets.count { it.second.first <= today },
            )
        }
    }
}

class TransactionsViewModel(private val finance: FinanceRepository) : ViewModel() {
    val data = finance.data
    var filter by mutableIntStateOf(0) // 0 tất cả, 1 chi, 2 thu, 3 chuyển ví, 4 lịch tháng
    var query by mutableStateOf("")
    private var searchRequested = false

    fun showAll(search: Boolean = false) {
        filter = 0
        query = ""
        searchRequested = search
    }

    fun consumeSearchRequest(): Boolean {
        val requested = searchRequested
        searchRequested = false
        return requested
    }

    var selectedTxn by mutableStateOf<Txn?>(null)
    var editingDateTxn by mutableStateOf<Txn?>(null)
    var deleteId by mutableStateOf<Long?>(null)
        private set

    fun visible(d: FinanceData, filter: Int = this.filter, query: String = this.query): List<Txn> {
        val type = listOf(null, TxType.EXPENSE, TxType.INCOME, TxType.TRANSFER).getOrNull(filter)
        val all = query.isBlank()
        if (filter == 0 && all) return d.recentFirst
        return d.recentFirst.filter {
            (filter != 4 || it.nextRepeatDay != null) &&
                (type == null || it.type == type) &&
                (all || it.title.contains(query, ignoreCase = true))
        }
    }

    var dateError by mutableStateOf<String?>(null)
        private set

    suspend fun updateDay(txn: Txn, newDay: Int) {
        dateError = FinanceDate.transactionDayError(newDay)

        if (dateError != null) return

        finance.updateAndAwait {
            it.updateTxnDay(txn.id, newDay)
        }

        editingDateTxn = null
    }

    suspend fun stopSchedule(txn: Txn) {
        finance.updateAndAwait { data -> if (txn in data.txns) data.stopRepeating(txn.id) else data }
        selectedTxn = null
    }

    fun requestDelete(txn: Txn) {
        selectedTxn = null
        deleteId = txn.id
    }

    fun cancelDelete() {
        deleteId = null
    }

    suspend fun confirmDelete(shown: TxnDeletion) {
        if (deleteId != shown.txn.id) return
        finance.updateAndAwait { current ->
            // Nếu lịch lặp vừa làm đổi số tiền cảnh báo, chờ xác nhận lại trên số mới.
            if (current.previewDeletion(shown.txn.id) == shown) current.deleteTxn(shown.txn) else current
        }
        if (data.value.txns.none { it.id == shown.txn.id }) deleteId = null
    }
}

class AccountViewModel(
    private val finance: FinanceRepository,
    private val auth: AuthRepository,
    private val settingsRepo: SettingsRepository,
    private val removal: AccountRemoval,
) : ViewModel() {
    val data = finance.data
    val name get() = auth.session.value?.name.orEmpty()
    val email get() = auth.session.value?.email.orEmpty()

    var loggingOut by mutableStateOf(false)
        private set

    var logoutError by mutableStateOf<String?>(null)
        private set

    suspend fun setDarkMode(on: Boolean?) = settingsRepo.setDarkMode(on)

    private var requestedUid by mutableStateOf<String?>(null)
    val deletionSent get() = requestedUid != null
    var requestingDeletion by mutableStateOf(false)
        private set
    var deletionError by mutableStateOf<String?>(null)
        private set

    fun requestDeletion(password: String) {
        if (requestingDeletion || loggingOut || deletionSent || password.isEmpty()) return
        val uid = auth.session.value?.uid ?: return
        requestingDeletion = true
        deletionError = null
        viewModelScope.launch {
            try {
                removal.request(uid, password)
                if (auth.session.value?.uid == uid) requestedUid = uid
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                deletionError = "Chưa gửi được yêu cầu. Hãy kiểm tra mật khẩu và kết nối rồi thử lại."
            } finally {
                requestingDeletion = false
            }
        }
    }

    fun eraseLocal(onDone: (Boolean) -> Unit) {
        val uid = requestedUid ?: return
        if (loggingOut || requestingDeletion || auth.session.value?.uid != uid) return
        loggingOut = true
        viewModelScope.launch {
            val erased = try {
                removal.eraseLocal(uid)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (auth.session.value != null) {
                    deletionError = "Chưa xóa được dữ liệu trên máy."
                    return@launch
                }
                false
            } finally {
                loggingOut = false
            }
            onDone(erased)
        }
    }

    fun logout(onDone: () -> Unit) {
        if (loggingOut || requestingDeletion) return

        loggingOut = true
        logoutError = null

        viewModelScope.launch {
            try {
                auth.logout()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                logoutError = "Không thể hoàn tất đăng xuất. Hãy kiểm tra dung lượng máy và thử lại."
                return@launch
            } finally {
                loggingOut = false
            }

            onDone()
        }
    }
}
