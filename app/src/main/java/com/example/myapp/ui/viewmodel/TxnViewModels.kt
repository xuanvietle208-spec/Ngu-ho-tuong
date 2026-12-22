package com.example.myapp.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.example.myapp.data.FinanceRepository
import com.example.myapp.data.TxType
import com.example.myapp.data.Txn
import com.example.myapp.data.Wallet
import com.example.myapp.domain.FinanceData
import com.example.myapp.domain.FinanceDate

internal data class ExpenseDeficit(val wallet: Wallet, val amount: Long) {
    val balanceAfter = wallet.balance - amount
}

// Chụp giá trị lúc nhấn Lưu. Trong khi chờ Room, lịch lặp có thể đã trừ tiền từ ví.
internal suspend fun FinanceRepository.saveTransaction(
    title: String,
    amount: Long,
    type: TxType,
    categoryId: String,
    walletId: String,
    toWalletId: String? = null,
    day: Int = FinanceDate.today(),
    recurring: Boolean = false,
    allowDeficit: (ExpenseDeficit) -> Boolean = { false },
): Boolean {
    var saved = false
    updateAndAwait { current ->
        val source = current.wallets.firstOrNull { it.id == walletId } ?: return@updateAndAwait current
        if (type == TxType.TRANSFER && source.balance < amount) return@updateAndAwait current
        if (type == TxType.EXPENSE && source.balance < amount) {
            if (source.balance < Long.MIN_VALUE + amount) return@updateAndAwait current
            if (!allowDeficit(ExpenseDeficit(source, amount))) return@updateAndAwait current
        }
        saved = true
        current.addTxn(title, amount, type, categoryId, walletId, toWalletId, day, recurring)
    }
    return saved
}

/**
 * Mọi ví bị sửa làm số dư âm thêm: số dư giảm so với trước khi sửa và xuống dưới 0.
 * Một lần sửa có thể chạm hai ví (đổi ví, đổi loại, chuyển ví) nên phải liệt kê đủ, không chỉ ví đầu tiên.
 * Dùng chung [ExpenseDeficit]: [ExpenseDeficit.amount] là phần số dư bị giảm.
 */
internal fun editDeficits(before: FinanceData, after: FinanceData): List<ExpenseDeficit> =
    before.wallets.mapNotNull { old ->
        val now = after.wallets.firstOrNull { it.id == old.id }?.balance ?: return@mapNotNull null
        if (now < 0 && now < old.balance) ExpenseDeficit(old, old.balance - now) else null
    }

/**
 * Chuyển ví khi sửa có hợp lệ không. Số dư khả dụng là số dư ví nguồn *sau khi hoàn lại giao dịch cũ*,
 * không phải số dư hiện tại (ví dụ khoản chi 100.000 làm ví từ 20.000 xuống -80.000 thì khả dụng là 20.000).
 * Ngoại lệ để vẫn sửa được ghi chú/ngày: giao dịch cũ cũng là chuyển từ chính ví này và số tiền không tăng,
 * nên ví nguồn không bị âm thêm so với trước khi sửa.
 */
internal fun transferAllowed(data: FinanceData, original: Txn, walletId: String, amount: Long): Boolean {
    val stored = data.txns.firstOrNull { it.id == original.id } ?: return false
    val available = data.walletsAfterDeletion(stored).firstOrNull { it.id == walletId }?.balance ?: return false
    if (amount <= available) return true
    return stored.type == TxType.TRANSFER && stored.walletId == walletId && amount <= stored.amount
}

/**
 * Sửa giao dịch theo cùng quy tắc với khi thêm: chuyển ví không được vượt số dư ví nguồn,
 * còn các trường hợp khác làm ví âm thì cần người dùng xác nhận đúng mức âm đó.
 * Trả null nếu đã lưu, ngược lại là lý do chưa lưu (rỗng khi đang chờ xác nhận thâm hụt).
 */
internal suspend fun FinanceRepository.saveEdit(
    original: Txn,
    title: String,
    amount: Long,
    type: TxType,
    categoryId: String,
    walletId: String,
    toWalletId: String?,
    day: Int,
    recurring: Boolean,
    allowDeficit: (List<ExpenseDeficit>) -> Boolean = { false },
): String? {
    var problem: String? = null
    updateAndAwait { current ->
        val next = try {
            current.updateTxn(original, title, amount, type, categoryId, walletId, toWalletId, day, recurring)
        } catch (e: IllegalArgumentException) {
            problem = e.message ?: "Không thể sửa giao dịch"
            return@updateAndAwait current
        }
        // Kiểm tra trong lượt ghi, trên số dư mới nhất: không tin kết quả đã kiểm tra lúc nhập.
        if (type == TxType.TRANSFER && !transferAllowed(current, original, walletId, amount)) {
            problem = "Số dư ví không đủ"
            return@updateAndAwait current
        }
        val deficits = editDeficits(current, next)
        if (deficits.isEmpty()) return@updateAndAwait next
        // Xác nhận phải khớp toàn bộ danh sách ví bị âm tính trên dữ liệu mới nhất.
        if (allowDeficit(deficits)) next else {
            problem = ""
            current
        }
    }
    return problem
}

class AddTxnViewModel(
    private val finance: FinanceRepository,
    initial: TxType,
    editId: Long? = null,
) : ViewModel() {
    val data = finance.data

    /** Giao dịch đang sửa, chụp lúc mở màn. null khi thêm mới. */
    private val editing: Txn? = editId?.let { id -> finance.data.value.txns.firstOrNull { it.id == id } }
    val isEditing = editId != null

    /** Mở màn sửa cho giao dịch đã bị xóa. */
    val missing = editId != null && editing == null
    val editingRecurring = editing?.nextRepeatDay != null

    var type by mutableStateOf(editing?.type ?: initial)
        private set
    var amount by mutableStateOf(editing?.amount?.toString().orEmpty())
        private set
    var categoryId by mutableStateOf(
        editing?.categoryId
            ?: finance.data.value.effectiveCategories.firstOrNull { it.type == initial }?.id.orEmpty()
    )
    var walletId by mutableStateOf(
        editing?.walletId ?: finance.data.value.wallets.firstOrNull()?.id.orEmpty()
    )
    var toWalletId by mutableStateOf(
        editing?.toWalletId ?: finance.data.value.wallets.firstOrNull { it.id != walletId }?.id.orEmpty()
    )

    // Tiêu đề tự đặt bằng tên danh mục thì để trống ghi chú, để đổi danh mục thì tiêu đề đổi theo.
    var note by mutableStateOf(
        editing?.let { t -> t.title.takeUnless { it == finance.data.value.category(t.categoryId).name } }.orEmpty()
    )
    var day by mutableIntStateOf(editing?.day ?: FinanceDate.today())
    var recurring by mutableStateOf(editing?.nextRepeatDay != null)

    /** Lỗi khi lưu bản sửa, ví dụ giao dịch vừa bị lịch lặp thay đổi. */
    var saveError by mutableStateOf<String?>(null)
        private set
    private var tried by mutableStateOf(false)
    internal var pendingDeficit by mutableStateOf<ExpenseDeficit?>(null)
        private set

    /** Các ví sẽ bị âm nếu lưu bản sửa, chờ người dùng xác nhận. */
    internal var pendingEditDeficits by mutableStateOf<List<ExpenseDeficit>?>(null)
        private set

    val categories get() = finance.data.value.effectiveCategories.filter { it.type == type }
    private val amountValue get() = amount.toLongOrNull() ?: 0L
    // Khi sửa, số dư dùng để kiểm tra là số dư nếu chưa có giao dịch cũ.
    private val selectedWallet: Wallet?
        get() {
            val d = finance.data.value
            val wallets = editing?.let { e -> d.txns.firstOrNull { it.id == e.id } }?.let(d::walletsAfterDeletion) ?: d.wallets
            return wallets.firstOrNull { it.id == walletId }
        }

    // Thêm mới: không vượt số dư ví. Sửa: tính trên số dư sau khi hoàn giao dịch cũ (xem [transferAllowed]).
    private fun transferOk(): Boolean {
        val e = editing
        return if (e == null) amountValue <= (selectedWallet?.balance ?: 0L)
        else transferAllowed(finance.data.value, e, walletId, amountValue)
    }

    private var tooLong by mutableStateOf(false)
    val amountError: String?
        get() {
            if (tooLong) return AMOUNT_LIMIT_MESSAGE
            if (!tried) return null
            val balance = selectedWallet?.balance
            return when {
                amountValue <= 0 -> "Số tiền phải lớn hơn 0"
                balance == null -> "Không tìm thấy ví"
                type == TxType.TRANSFER && !transferOk() -> "Số dư ví không đủ"
                type == TxType.EXPENSE && balance < Long.MIN_VALUE + amountValue -> "Số dư sau khi chi vượt giới hạn"
                else -> null
            }
        }

    val walletError: String?
        get() {
            if (type != TxType.TRANSFER) return null
            return when {
                finance.data.value.wallets.size < 2 -> "Bạn cần ít nhất 2 ví để chuyển tiền"
                walletId == toWalletId -> "Ví nguồn và ví đích phải khác nhau"
                finance.data.value.wallets.none { it.id == toWalletId } -> "Vui lòng chọn ví đích"
                else -> null
            }
        }

    val dateError: String?
        get() = if (tried) {
            FinanceDate.transactionDayError(day)
        } else null

    fun onType(value: TxType) {
        type = value
        categories.firstOrNull()?.let { categoryId = it.id }
    }

    fun onAmount(value: String) {
        val input = digits(value)
        tooLong = input.length > 12
        if (!tooLong) amount = input
    }

    fun cancelDeficit() {
        pendingDeficit = null
        pendingEditDeficits = null
    }

    /** Chỉ dùng một lần xác nhận cho đúng ví và khoản chi đã hiển thị. */
    internal suspend fun save(
        confirmed: ExpenseDeficit? = null,
        confirmedEdit: List<ExpenseDeficit>? = null,
    ): Boolean {
        if (confirmed !== pendingDeficit || confirmedEdit !== pendingEditDeficits) return false
        pendingDeficit = null
        pendingEditDeficits = null
        saveError = null
        if (missing) {
            saveError = "Giao dịch không còn tồn tại"
            return false
        }
        if (confirmed != null && editing == null &&
            (type != TxType.EXPENSE || walletId != confirmed.wallet.id || amountValue != confirmed.amount)
        ) {
            return false
        }
        tried = true
        if (amountError != null || walletError != null || dateError != null) return false

        val transfer = type == TxType.TRANSFER
        val currentData = finance.data.value

        val category = if (transfer) {
            "transfer"
        } else {
            val validList = currentData.effectiveCategories.filter { it.type == type }
            if (validList.any { it.id == categoryId }) categoryId
            else validList.firstOrNull()?.id ?: return false
        }

        val title = note.trim().ifBlank {
            currentData.category(category).name
        }

        if (editing != null) {
            val problem = finance.saveEdit(
                original = editing,
                title = title,
                amount = amountValue,
                type = type,
                categoryId = category,
                walletId = walletId,
                toWalletId = if (transfer) toWalletId else null,
                day = day,
                recurring = recurring,
                allowDeficit = { latest ->
                    if (latest != confirmedEdit) pendingEditDeficits = latest
                    latest == confirmedEdit
                },
            )
            if (!problem.isNullOrEmpty()) saveError = problem
            return problem == null
        }

        return finance.saveTransaction(
            title = title,
            amount = amountValue,
            type = type,
            categoryId = category,
            walletId = walletId,
            toWalletId = if (transfer) toWalletId else null,
            day = day,
            recurring = recurring,
            allowDeficit = { latest ->
                // Kiểm tra trong lượt ghi để không dùng xác nhận cũ khi số dư vừa thay đổi.
                if (latest != confirmed) pendingDeficit = latest
                latest == confirmed
            },
        )
    }
}
