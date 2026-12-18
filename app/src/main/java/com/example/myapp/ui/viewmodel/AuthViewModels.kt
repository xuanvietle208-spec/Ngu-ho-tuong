package com.example.myapp.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapp.data.AuthRepository
import kotlinx.coroutines.launch

private fun validEmail(s: String) = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$").matches(s.trim())
private fun validPassword(s: String) = s.length >= 8 && s.any { it.isLetter() } && s.any { it.isDigit() }

class LoginViewModel(private val auth: AuthRepository) : ViewModel() {
    var email by mutableStateOf("")
    var password by mutableStateOf("")
        private set
    var busy by mutableStateOf(false)
        private set
    private var tried by mutableStateOf(false)
    private var authError by mutableStateOf<String?>(null)

    val emailError get() = if (tried && !validEmail(email)) "Email không đúng định dạng" else null
    val passwordError get() = if (tried && password.isEmpty()) "Vui lòng nhập mật khẩu" else authError

    fun onPassword(value: String) { password = value; authError = null }

    fun login(onSuccess: () -> Unit) {
        tried = true
        if (busy || !validEmail(email) || password.isEmpty()) return
        busy = true
        viewModelScope.launch {
            authError = auth.login(email, password)
            busy = false
            if (authError == null) onSuccess()
        }
    }
}

class RegisterViewModel(private val auth: AuthRepository) : ViewModel() {
    var name by mutableStateOf("")
    var email by mutableStateOf("")
        private set
    var password by mutableStateOf("")
    var confirm by mutableStateOf("")
    var agree by mutableStateOf(false)
    var busy by mutableStateOf(false)
        private set
    private var tried by mutableStateOf(false)
    private var authError by mutableStateOf<String?>(null)

    val nameError get() = if (tried && name.isBlank()) "Vui lòng nhập họ tên" else null
    val emailError get() = if (tried && !validEmail(email)) "Email không đúng định dạng" else authError
    val passwordError get() = if (tried && !validPassword(password)) "Tối thiểu 8 ký tự, gồm chữ và số" else null
    val confirmError get() = if (tried && confirm != password) "Mật khẩu nhập lại không khớp" else null
    val agreeError get() = tried && !agree

    // Trạng thái hiển thị ngay khi đang gõ (không cần bấm nút): ô đúng có dấu tích, mật khẩu có ba điều kiện.
    val nameOk get() = name.isNotBlank()
    val emailOk get() = validEmail(email) && authError == null
    val passwordRules get() = listOf(password.length >= 8, password.any { it.isLetter() }, password.any { it.isDigit() })
    val confirmOk get() = confirm.isNotEmpty() && confirm == password

    fun onEmail(value: String) { email = value; authError = null }

    fun register(onSuccess: () -> Unit) {
        tried = true
        if (busy || name.isBlank() || !validEmail(email) || !validPassword(password) || password != confirm || !agree) return
        busy = true
        viewModelScope.launch {
            authError = auth.register(name, email, password)
            busy = false
            if (authError == null) onSuccess()
        }
    }
}

class ForgotViewModel(private val auth: AuthRepository) : ViewModel() {
    var email by mutableStateOf("")
        private set
    var sent by mutableStateOf(false)
        private set
    var busy by mutableStateOf(false)
        private set
    private var tried by mutableStateOf(false)
    private var sendError by mutableStateOf<String?>(null)

    val emailError get() = if (tried && !validEmail(email)) "Email không đúng định dạng" else sendError

    fun onEmail(value: String) { email = value; sent = false; sendError = null }

    fun send() {
        tried = true
        if (busy || !validEmail(email)) return
        busy = true
        viewModelScope.launch {
            sendError = auth.resetPassword(email)
            busy = false
            sent = sendError == null
        }
    }
}

/** Mã PIN demo: 1234. */
class LockViewModel(private val auth: AuthRepository) : ViewModel() {
    var pin by mutableStateOf("")
        private set
    var wrong by mutableStateOf(false)
        private set
    val firstName get() = auth.session.value?.firstName ?: "bạn"

    fun press(key: String, onUnlock: () -> Unit) {
        if (pin.length >= 4) return
        pin += key
        wrong = false
        if (pin.length == 4) {
            if (pin == "1234") onUnlock() else { wrong = true; pin = "" }
        }
    }

    fun delete() { pin = pin.dropLast(1) }
}
