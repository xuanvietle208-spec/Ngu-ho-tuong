package com.example.myapp.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.example.myapp.data.FinanceRepository
import com.example.myapp.data.TxType
import com.example.myapp.domain.Catalog
import androidx.compose.runtime.mutableIntStateOf
import com.example.myapp.domain.FinanceDate

class AddTxnViewModel(private val finance: FinanceRepository, initial: TxType) : ViewModel() {
    val data = finance.data
    var type by mutableStateOf(initial)
        private set
    var amount by mutableStateOf("")
        private set
    var categoryId by mutableStateOf(Catalog.categories.first { it.type == initial }.id)
    var walletId by mutableStateOf(
        finance.data.value.wallets.firstOrNull()?.id.orEmpty()
    )
    var toWalletId by mutableStateOf(
        finance.data.value.wallets
            .getOrNull(1)?.id.orEmpty()
    )
    var note by mutableStateOf("")
    var recurring by mutableStateOf(false)
    var day by mutableIntStateOf(FinanceDate.today())
        private set
    private var tried by mutableStateOf(false)

    val categories get() = finance.data.value.effectiveCategories.filter { it.type == type }
    private val amountValue get() = amount.toLongOrNull() ?: 0L
    private val selectedWallet
        get() = finance.data.value.wallets
            .firstOrNull { it.id == walletId }

    private val availableBalance
        get() = selectedWallet?.balance ?: 0L
    val amountError: String?
        get() {
            if (!tried) return null

            return when {
                amountValue <= 0 ->
                    "Số tiền phải lớn hơn 0"

                selectedWallet == null ->
                    "Không tìm thấy ví"

                type != TxType.INCOME &&
                        amountValue > availableBalance ->
                    "Số dư ví không đủ"

                else -> null
            }
        }
    val walletError: String?
        get() {
            if (type != TxType.TRANSFER) return null

            return when {
                finance.data.value.wallets.size < 2 ->
                    "Bạn cần ít nhất 2 ví để chuyển tiền"

                walletId == toWalletId ->
                    "Ví nguồn và ví đích phải khác nhau"

                finance.data.value.wallets.none {
                    it.id == toWalletId
                } ->
                    "Vui lòng chọn ví đích"

                else -> null
            }
        }

    fun onType(value: TxType) {
        type = value
        Catalog.categories.firstOrNull { it.type == value }?.let { categoryId = it.id }
    }

    fun onAmount(value: String) { amount = digits(value) }

    fun onDay(value: Int) {
        if (FinanceDate.isValid(value)) {
            day = value
        }
    }
    /** Trả về true nếu đã lưu. */
    fun save(): Boolean {
        tried = true

        if (amountError != null || walletError != null) {
            return false
        }

        val transfer = type == TxType.TRANSFER

        val category = if (transfer) {
            "transfer"
        } else {
            categoryId
        }

        val title = note.trim().ifBlank {
            Catalog.category(category).name
        }

        finance.update { data ->
            data.addTxn(
                title = title,
                amount = amountValue,
                type = type,
                categoryId = category,
                walletId = walletId,
                toWalletId = if (transfer) {
                    toWalletId
                } else {
                    null
                },
                day = day,
            )
        }

        return true
    }
}

class ConfirmOcrViewModel(private val finance: FinanceRepository) : ViewModel() {
    val data = finance.data
    var store by mutableStateOf("Highlands Coffee")
    var amount by mutableStateOf("59000")
        private set
    var categoryId by mutableStateOf("food")
    var walletId by mutableStateOf(
        finance.data.value.wallets.firstOrNull()?.id.orEmpty()
    )
    private var tried by mutableStateOf(false)

    private val amountValue get() = amount.toLongOrNull() ?: 0L
    val storeError get() = if (tried && store.isBlank()) "Vui lòng nhập tên cửa hàng" else null
    val amountError: String?
        get() {
            if (!tried) return null

            val wallet = finance.data.value.wallets
                .firstOrNull { it.id == walletId }

            return when {
                amountValue <= 0 ->
                    "Số tiền phải lớn hơn 0"

                wallet == null ->
                    "Không tìm thấy ví"

                amountValue > wallet.balance ->
                    "Số dư ví không đủ"

                else -> null
            }
        }
    val expenseCategories get() = finance.data.value.effectiveCategories.filter { it.type == TxType.EXPENSE }

    fun onAmount(value: String) { amount = digits(value) }

    fun save(): Boolean {
        tried = true
        if (storeError != null || amountError != null) {
            return false
        }
        finance.update { it.addTxn(store, amountValue, TxType.EXPENSE, categoryId, walletId) }
        return true
    }
}
