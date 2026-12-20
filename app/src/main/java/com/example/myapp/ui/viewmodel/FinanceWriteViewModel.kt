package com.example.myapp.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Một lần lưu trên mỗi màn hình, giữ trạng thái khi xoay máy. */
class FinanceWriteViewModel : ViewModel() {
    var saving by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    fun dismissError() { error = null }

    fun submit(action: suspend () -> Unit) {
        if (saving) return
        saving = true
        error = null
        viewModelScope.launch {
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                error = "Hãy kiểm tra dung lượng trống trên máy rồi thử lưu lại."
            } finally {
                saving = false
            }
        }
    }
}
