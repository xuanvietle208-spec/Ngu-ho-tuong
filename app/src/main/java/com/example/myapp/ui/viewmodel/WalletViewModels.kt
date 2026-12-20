package com.example.myapp.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.example.myapp.data.FinanceRepository
import com.example.myapp.data.TxType
import com.example.myapp.data.Txn
import com.example.myapp.data.vnd
import com.example.myapp.domain.FinanceData

class WalletsViewModel(finance: FinanceRepository) : ViewModel() {
    val data = finance.data
}

class WalletDetailViewModel(private val finance: FinanceRepository, val id: String, openSettings: Boolean) : ViewModel() {
    val data = finance.data
    var tab by mutableIntStateOf(0) // 0 chi tiết, 1 giao dịch
    var sheet by mutableStateOf(openSettings)
    var renaming by mutableStateOf(false)
    var newName by mutableStateOf("")
    var deleting by mutableStateOf(false)

    fun txns(d: FinanceData): List<Txn> = d.recentFirst.filter { it.walletId == id || it.toWalletId == id }

    /** Tiền vào ví: khoản thu và tiền chuyển đến. */
    fun moneyIn(d: FinanceData) = txns(d).sumOf {
        if (it.type == TxType.INCOME || (it.type == TxType.TRANSFER && it.toWalletId == id)) it.amount else 0L
    }

    /** Tiền ra khỏi ví: khoản chi và tiền chuyển đi. */
    fun moneyOut(d: FinanceData) = txns(d).sumOf {
        if (it.type == TxType.EXPENSE || (it.type == TxType.TRANSFER && it.walletId == id)) it.amount else 0L
    }

    fun startRename(current: String) { newName = current; sheet = false; renaming = true }

    suspend fun saveRename() {
        if (newName.isBlank()) return
        finance.updateAndAwait { it.renameWallet(id, newName.trim()) }
        renaming = false
    }

    fun canDelete(d: FinanceData) = d.canDeleteWallet(id)

    /** Trả về true nếu đã xóa. */
    suspend fun delete(): Boolean {
        if (!canDelete(data.value)) return false
        finance.updateAndAwait { it.deleteWallet(id) }
        if (data.value.wallets.any { it.id == id }) return false
        deleting = false
        return true
    }
}

class WalletMoveViewModel(private val finance: FinanceRepository, val id: String, val incoming: Boolean) : ViewModel() {
    val data = finance.data
    var otherId by mutableStateOf(data.value.wallets.firstOrNull { it.id != id }?.id)
    var amount by mutableLongStateOf(0L)
        private set

    /** Ví bị trừ tiền. */
    fun sourceId() = if (incoming) otherId else id
    fun max(d: FinanceData) = d.wallets.firstOrNull { it.id == sourceId() }?.balance?.coerceAtLeast(0L) ?: 0L

    fun error(d: FinanceData) = when {
        otherId == null -> "Cần ít nhất hai ví để chuyển tiền"
        amount > max(d) -> "Vượt số dư ví nguồn (${max(d).vnd()})"
        else -> null
    }

    fun setFromSlider(v: Long) { amount = v }

    /** Phím của bàn phím số: "0".."9", "000" hoặc "⌫". */
    fun key(k: String) {
        amount = when (k) {
            "⌫" -> amount / 10
            "000" -> if (amount == 0L) 0L else amount * 1000
            else -> amount * 10 + k.toLong()
        }.coerceAtMost(999_999_999_999L)
    }

    suspend fun save(): Boolean {
        val other = otherId ?: return false
        val d = data.value
        if (amount <= 0 || error(d) != null) return false
        val from = if (incoming) other else id
        val to = if (incoming) id else other
        return finance.saveTransaction("Chuyển sang ${d.walletName(to)}", amount, TxType.TRANSFER, "transfer", from, to)
    }
}

class AddWalletViewModel(private val finance: FinanceRepository) : ViewModel() {
    val data = finance.data
    var name by mutableStateOf("")
    var kind by mutableStateOf("wallet") // cash | bank | wallet
    var balance by mutableLongStateOf(0L)
        private set
    var tried by mutableStateOf(false)
        private set

    val nameError get() = if (tried && name.isBlank()) "Vui lòng nhập tên ví" else null

    fun onBalanceText(value: String) { balance = digits(value).toLongOrNull() ?: 0L }
    fun setFromSlider(v: Long) { balance = v }

    suspend fun save(): Boolean {
        tried = true
        if (name.isBlank()) return false
        finance.updateAndAwait { it.addWallet(name.trim(), balance, kind) }
        return true
    }
}
