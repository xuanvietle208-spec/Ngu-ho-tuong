package com.example.myapp

import android.os.Bundle
import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.example.myapp.ui.rememberToday
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.myapp.ui.App
import com.example.myapp.ui.navigation.NavViewModel
import com.example.myapp.ui.navigation.Route
import com.example.myapp.ui.screens.ScheduleNoticeDialog
import com.example.myapp.ui.viewmodel.AppViewModel
import com.example.myapp.ui.theme.MyAppTheme

class MainActivity : ComponentActivity() {
    private val appViewModel: AppViewModel by viewModels {
        val c = (application as MyApp).container
        viewModelFactory { initializer { AppViewModel(c.auth, c.finance, c.settings.settings) } }
    }
    private val nav: NavViewModel by viewModels()

    private val lockSession: LockSession by viewModels()
    private val appLock = AppLock(this) { lockSession }

    override fun onStop() {
        if (!isChangingConfigurations) appLock.lock()
        super.onStop()
    }

    override fun onDestroy() {
        appLock.dispose()
        super.onDestroy()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        appLock.initialize()
        enableEdgeToEdge()
        nav.start(if (appViewModel.signedIn) Route.Main else Route.Intro)
        setContent {
            val settings by appViewModel.settings.collectAsStateWithLifecycle()
            val display = settings ?: return@setContent
            val dark = display.darkMode ?: isSystemInDarkTheme()
            // Icon thanh trạng thái/điều hướng theo giao diện của app, không theo hệ thống.
            LaunchedEffect(dark) {
                val style = if (dark) SystemBarStyle.dark(Color.TRANSPARENT) else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            MyAppTheme(darkTheme = dark) {
                // Preserve Activity Result keys while the lock screen replaces the app
                // so a document picker result can be delivered after authentication.
                val unlockedState = rememberSaveableStateHolder()
                if (appLock.locked) {
                    UnlockScreen(appLock)
                } else if (appViewModel.openFailed) {
                    AlertDialog(
                        onDismissRequest = { finish() },
                        title = { Text("Chưa mở được dữ liệu") },
                        text = { Text("Kiểm tra dung lượng máy và phiên bản ứng dụng rồi thử lại. Đừng xóa dữ liệu ứng dụng.") },
                        confirmButton = { TextButton(onClick = appViewModel::retryOpen) { Text("Thử lại") } },
                        dismissButton = { TextButton(onClick = { finish() }) { Text("Đóng") } },
                    )
                } else if (appViewModel.ready) {
                    val today = rememberToday()
                    LaunchedEffect(today) {
                        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                            appViewModel.observeSchedules(today)
                        }
                    }
                    LaunchedEffect(appViewModel.scheduleError) {
                        if (appViewModel.scheduleError) {
                            android.widget.Toast.makeText(
                                this@MainActivity,
                                "Chưa lưu được giao dịch lặp. Kiểm tra dung lượng và mở lại ứng dụng.",
                                android.widget.Toast.LENGTH_LONG,
                            ).show()
                        }
                    }
                    appViewModel.scheduleNotice?.let { notice ->
                        ScheduleNoticeDialog(notice, display.hideBalance, appViewModel::dismissScheduleNotice)
                    }
                    androidx.compose.runtime.CompositionLocalProvider(LocalAppLock provides appLock) {
                        unlockedState.SaveableStateProvider("unlocked") {
                            App(nav, display)
                        }
                    }
                }
            }
        }
    }
}
