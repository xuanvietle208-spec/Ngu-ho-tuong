package com.example.myapp.ui

import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.layout.widthIn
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

/** Bề rộng tối đa của nội dung trên màn rộng. */
val CONTENT_MAX_WIDTH = 720.dp

/** Màn Giao dịch mới chia hai khung nên cần rộng hơn. */
val WIDE_FORM_WIDTH = 1040.dp

/** Từ 600dp (tablet, điện thoại nằm ngang) dùng thanh điều hướng dọc bên trái. */
@Composable
fun isWideScreen(): Boolean = LocalConfiguration.current.screenWidthDp >= 600

@Composable
private fun CenteredContent(maxWidth: Dp, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Box(Modifier.widthIn(max = maxWidth).fillMaxSize()) { content() }
    }
}

@Composable
fun App(nav: NavViewModel) {
    val c = AppTheme.colors
    BackHandler(enabled = nav.stack.size > 1) { nav.pop() }
    val entry = nav.current
    val top = entry.route
    val wide = isWideScreen()
    // Độ sâu ngăn xếp của màn trước, để biết đang mở thêm hay quay lại
    val lastDepth = remember { intArrayOf(nav.stack.size) }
    Box(Modifier.fillMaxSize().background(c.bg)) {
        // Vùng thanh cử chỉ cùng màu với thanh điều hướng của app (surfaceContainer) ở màn chính.
        Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().windowInsetsBottomHeight(WindowInsets.navigationBars)
                .background(if (top == Route.Main && !wide) c.container else c.bg),
        )
        // Màn Tổng quan có phần đầu nền xanh nhạt: tô thanh trạng thái cùng màu cho liền khối.
        if (top == Route.Main && nav.tab == 0) {
            Box(Modifier.align(Alignment.TopCenter).fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(c.primaryDeep))
        }
        Box(Modifier.fillMaxSize().systemBarsPadding().imePadding()) {
            // ViewModel của mỗi màn gắn với mục tương ứng trong ngăn xếp.
            key(entry) {
                CompositionLocalProvider(LocalViewModelStoreOwner provides entry, LocalNav provides nav) {
                    val screen: @Composable () -> Unit = {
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
                            Route.JoinGroup -> JoinGroupScreen()
                            Route.AddGroup -> AddGroupScreen()
                            is Route.OnlineGroupDetail -> OnlineGroupDetailScreen(r.id)
                            is Route.GroupDetail -> GroupDetailScreen(r.id)
                            is Route.AddGroupExpense -> AddGroupExpenseScreen(r.id)
                        }
                    }
                    // Màn rộng (tablet, điện thoại nằm ngang): nội dung giữ bề rộng đọc được, căn giữa.
                    // Màn chính tự lo bố cục, các màn đăng nhập đã tự giới hạn bề rộng.
                    val selfLaidOut = top == Route.Main || top == Route.Intro || top == Route.Login || top == Route.Register || top == Route.Forgot
                    val depth = nav.stack.size
                    val direction = remember { if (depth >= lastDepth[0]) 1 else -1 }
                    SideEffect { lastDepth[0] = depth }
                    EnterMotion(direction, 280) {
                        if (selfLaidOut) screen() else CenteredContent(if (top is Route.AddTxn) WIDE_FORM_WIDTH else CONTENT_MAX_WIDTH, screen)
                    }
                }
            }
        }
    }
}
