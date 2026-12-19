package com.example.myapp.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.statusBars
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.example.myapp.ui.navigation.LocalNav
import com.example.myapp.ui.navigation.NavViewModel
import com.example.myapp.ui.navigation.Route
import com.example.myapp.ui.screens.AddGroupExpenseScreen
import com.example.myapp.ui.screens.AddGroupScreen
import com.example.myapp.ui.screens.AddTxnScreen
import com.example.myapp.ui.screens.BackupScreen
import com.example.myapp.ui.screens.CategoriesScreen
import com.example.myapp.ui.screens.ConfirmOcrScreen
import com.example.myapp.ui.screens.ForgotScreen
import com.example.myapp.ui.screens.GroupDetailScreen
import com.example.myapp.ui.screens.IntroScreen
import com.example.myapp.ui.screens.JoinGroupScreen
import com.example.myapp.ui.screens.LockScreen
import com.example.myapp.ui.screens.LoginScreen
import com.example.myapp.ui.screens.MainScreen
import com.example.myapp.ui.screens.PlanScreen
import com.example.myapp.ui.screens.RegisterScreen
import com.example.myapp.ui.screens.ScanScreen
import com.example.myapp.ui.screens.SecurityScreen
import com.example.myapp.ui.screens.WalletsScreen
import com.example.myapp.ui.screens.WalletDetailScreen
import com.example.myapp.ui.screens.WalletMoveScreen
import com.example.myapp.ui.screens.AddWalletScreen
import com.example.myapp.ui.theme.AppTheme
import com.example.myapp.ui.screens.OnlineGroupDetailScreen

@Composable
fun App(nav: NavViewModel) {
    val c = AppTheme.colors
    BackHandler(enabled = nav.stack.size > 1) { nav.pop() }
    val entry = nav.current
    val top = entry.route
    Box(Modifier.fillMaxSize().background(c.bg)) {
        // Vùng thanh cử chỉ cùng màu với thanh điều hướng của app (surfaceContainer) ở màn chính.
        Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().windowInsetsBottomHeight(WindowInsets.navigationBars)
                .background(if (top == Route.Main) c.container else c.bg),
        )
        // Màn Tổng quan có phần đầu nền xanh nhạt: tô thanh trạng thái cùng màu cho liền khối.
        if (top == Route.Main && nav.tab == 0) {
            Box(Modifier.align(Alignment.TopCenter).fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(c.primaryDeep))
        }
        Box(Modifier.fillMaxSize().systemBarsPadding().imePadding()) {
            // ViewModel của mỗi màn gắn với mục tương ứng trong ngăn xếp.
            key(entry) {
                CompositionLocalProvider(LocalViewModelStoreOwner provides entry, LocalNav provides nav) {
                    when (val r = top) {
                        Route.Intro -> IntroScreen()
                        Route.Login -> LoginScreen()
                        Route.Register -> RegisterScreen()
                        Route.Forgot -> ForgotScreen()
                        Route.Main -> MainScreen()
                        is Route.AddTxn -> AddTxnScreen(r.type)
                        Route.Scan -> ScanScreen()
                        Route.ConfirmOcr -> ConfirmOcrScreen()
                        Route.Plan -> PlanScreen()
                        Route.Wallets -> WalletsScreen()
                        is Route.WalletDetail -> WalletDetailScreen(r.id, r.openSettings)
                        is Route.WalletMove -> WalletMoveScreen(r.id, r.incoming)
                        Route.AddWallet -> AddWalletScreen()
                        Route.Categories -> CategoriesScreen()
                        Route.Security -> SecurityScreen()
                        Route.Backup -> BackupScreen()
                        Route.Lock -> LockScreen()
                        Route.JoinGroup -> JoinGroupScreen()
                        Route.AddGroup -> AddGroupScreen()
                        is Route.OnlineGroupDetail -> OnlineGroupDetailScreen(r.id)
                        is Route.GroupDetail -> GroupDetailScreen(r.id)
                        is Route.AddGroupExpense -> AddGroupExpenseScreen(r.id)
                    }
                }
            }
        }
    }
}
