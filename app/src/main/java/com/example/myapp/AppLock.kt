package com.example.myapp

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import com.example.myapp.ui.AppButton
import com.example.myapp.ui.theme.AppTheme
import com.example.myapp.ui.theme.AppType

internal val LocalAppLock = staticCompositionLocalOf<AppLock> { error("Missing app lock") }

/**
 * Trạng thái khóa của lần mở app hiện tại. Nằm trong ViewModel nên còn nguyên khi xoay màn hình,
 * và mất khi app bị tắt hẳn; phiên mới luôn bắt đầu ở trạng thái khóa.
 */
internal class LockSession : ViewModel() {
    var locked by mutableStateOf(true)
        private set

    fun lock() { locked = true }
    fun unlock() { locked = false }
}

// Only the selected mode is stored. Android owns and verifies all credentials.
internal class AppLock(
    private val activity: ComponentActivity,
    session: () -> LockSession, // ViewModel chỉ lấy được từ onCreate trở đi.
) {
    private val session by lazy(LazyThreadSafetyMode.NONE, session)
    private enum class Mode { OFF, DEVICE, BIOMETRIC }
    private val prefs by lazy { activity.getSharedPreferences("app_lock", Context.MODE_PRIVATE) }
    private val keyguard get() = activity.getSystemService(KeyguardManager::class.java)
    private var mode by mutableStateOf(Mode.OFF)
    val enabled get() = mode != Mode.OFF
    val biometric get() = mode == Mode.BIOMETRIC
    val supportsBiometric get() = Build.VERSION.SDK_INT >= 28
    val locked get() = enabled && session.locked
    var message by mutableStateOf<String?>(null)
        private set
    private var pending by mutableStateOf<Mode?>(null)
    val busy get() = pending != null
    private var signal: CancellationSignal? = null
    private val credential = activity.registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (it.resultCode == Activity.RESULT_OK) verified() else fail("Đã hủy xác thực.")
    }

    fun initialize() {
        mode = Mode.valueOf(prefs.getString("mode", Mode.OFF.name)!!)
        secureWindow()
    }

    private fun secureWindow() {
        val flag = WindowManager.LayoutParams.FLAG_SECURE
        if (enabled) activity.window.addFlags(flag) else activity.window.clearFlags(flag)
    }

    fun lock() = session.lock()

    fun dispose() {
        pending = null
        signal?.cancel()
    }

    fun configure(enable: Boolean, useBiometric: Boolean) {
        if (locked) return
        val target = when {
            !enable -> Mode.OFF
            useBiometric -> Mode.BIOMETRIC
            else -> Mode.DEVICE
        }
        authenticate(target, target == Mode.BIOMETRIC)
    }

    fun unlock(useBiometric: Boolean) {
        if (locked) authenticate(mode, biometric && useBiometric)
    }

    private fun authenticate(target: Mode, useBiometric: Boolean) {
        if (busy) return
        message = null
        if (keyguard?.isDeviceSecure != true) {
            message = "Hãy đặt khóa màn hình trong Cài đặt Android rồi thử lại."
            return
        }
        pending = target
        try {
            if (useBiometric && Build.VERSION.SDK_INT >= 28) prompt(true)
            else if (Build.VERSION.SDK_INT >= 30) prompt(false)
            else legacyCredential()
        } catch (_: RuntimeException) {
            fail("Không thể mở xác thực. Hãy kiểm tra cài đặt khóa màn hình.")
        }
    }

    @Suppress("DEPRECATION")
    private fun legacyCredential() {
        val intent = keyguard?.createConfirmDeviceCredentialIntent("Xác thực", "Xác nhận khóa màn hình để tiếp tục")
        if (intent != null) credential.launch(intent) else fail("Không thể mở khóa màn hình.")
    }

    @RequiresApi(28)
    private fun prompt(useBiometric: Boolean) {
        val executor = activity.mainExecutor
        val builder = BiometricPrompt.Builder(activity).setTitle("Xác thực để tiếp tục")
        if (useBiometric) {
            builder.setNegativeButton("Hủy", executor) { _, _ -> fail("Đã hủy xác thực.") }
        }
        if (Build.VERSION.SDK_INT >= 30) {
            builder.setAllowedAuthenticators(
                if (useBiometric) BiometricManager.Authenticators.BIOMETRIC_STRONG
                else BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
        }
        val request = CancellationSignal()
        signal = request
        builder.build().authenticate(request, executor, object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                if (signal === request) verified()
            }
            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                if (signal === request) fail(errString.toString())
            }
        })
    }

    private fun fail(reason: String) {
        signal = null
        pending = null
        message = reason
    }

    private fun verified() {
        val target = pending ?: return
        if (target != mode) {
            if (!prefs.edit().putString("mode", target.name).commit()) {
                fail("Chưa lưu được cài đặt. Hãy thử lại.")
                return
            }
            session.unlock() // Mở phiên trước khi bật để màn khóa không hiện thoáng qua.
            mode = target
            secureWindow()
        }
        signal = null
        pending = null
        session.unlock()
        message = null
    }
}

@Composable
internal fun UnlockScreen(lock: AppLock) {
    val c = AppTheme.colors
    Box(Modifier.fillMaxSize().background(c.bg).systemBarsPadding(), contentAlignment = Alignment.Center) {
        Column(
            Modifier.widthIn(max = 400.dp).verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Ứng dụng đã khóa", style = AppType.titleScreen, color = c.text)
            lock.message?.let { Text(it, style = AppType.body, color = c.expense) }
            if (lock.biometric && lock.supportsBiometric) {
                AppButton("Dùng sinh trắc học", { lock.unlock(true) }, enabled = !lock.busy)
            }
            AppButton("Dùng khóa màn hình", { lock.unlock(false) }, enabled = !lock.busy)
        }
    }
}
