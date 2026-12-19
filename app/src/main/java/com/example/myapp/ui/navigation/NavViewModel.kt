package com.example.myapp.ui.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import com.example.myapp.data.TxType

sealed interface Route {
    data object Intro : Route
    data object Login : Route
    data object Register : Route
    data object Forgot : Route
    data object Main : Route
    data class AddTxn(val type: TxType = TxType.EXPENSE) : Route
    data object Scan : Route
    data object ConfirmOcr : Route
    data object Plan : Route
    data object Wallets : Route
    data class WalletDetail(val id: String, val openSettings: Boolean = false) : Route
    /** Nạp tiền vào ví [id] từ ví khác ([incoming] = true) hoặc chuyển từ ví [id] sang ví khác. */
    data class WalletMove(val id: String, val incoming: Boolean) : Route
    data object AddWallet : Route
    data object Categories : Route
    data object Security : Route
    data object Backup : Route
    data object Lock : Route
    data object JoinGroup : Route
    data object AddGroup : Route

    data class OnlineGroupDetail(val id: String) : Route
    data class GroupDetail(val id: String) : Route
    data class AddGroupExpense(val id: String) : Route
}

/** Một màn trong ngăn xếp, có kho ViewModel riêng (bị xóa khi đóng màn). */
class NavEntry(val route: Route) : ViewModelStoreOwner {
    override val viewModelStore = ViewModelStore()
}

/** Ngăn xếp màn hình và tab đang chọn; sống qua việc xoay màn hình. */
class NavViewModel : ViewModel() {
    val stack = mutableStateListOf<NavEntry>()
    var tab by mutableIntStateOf(0)

    val current: NavEntry get() = stack.last()

    /** Đặt màn đầu tiên khi mở ứng dụng. */
    fun start(route: Route) { if (stack.isEmpty()) stack.add(NavEntry(route)) }

    fun push(r: Route) { stack.add(NavEntry(r)) }

    fun pop() { if (stack.size > 1) stack.removeAt(stack.lastIndex).viewModelStore.clear() }

    fun reset(r: Route) {
        stack.forEach { it.viewModelStore.clear() }
        stack.clear()
        stack.add(NavEntry(r))
        tab = 0
    }

    /** Đóng các màn của luồng quét hóa đơn sau khi lưu, rồi mở tab Giao dịch. */
    fun finishScan() {
        val closing = stack.filter { it.route == Route.Scan || it.route == Route.ConfirmOcr || it.route is Route.AddTxn }
        closing.forEach { it.viewModelStore.clear() }
        stack.removeAll(closing)
        if (stack.isEmpty()) stack.add(NavEntry(Route.Main))
        tab = 2
    }

    override fun onCleared() = stack.forEach { it.viewModelStore.clear() }
}

val LocalNav = staticCompositionLocalOf<NavViewModel> { error("Chưa có NavViewModel") }
