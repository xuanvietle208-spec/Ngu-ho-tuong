package com.example.myapp.ui.screens

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.myapp.ui.viewmodel.FinanceWriteViewModel
import kotlinx.coroutines.delay

@Composable
internal fun financeWrites(): FinanceWriteViewModel {
    val writes = viewModel { FinanceWriteViewModel() }
    if (writes.saving) {
        // Hầu hết lần ghi hoàn tất trong vài mili giây, tránh chớp hộp thoại.
        var showProgress by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            delay(200)
            showProgress = true
        }
        if (showProgress) Dialog(onDismissRequest = {}) { CircularProgressIndicator() }
    }
    writes.error?.let { message ->
        AlertDialog(
            onDismissRequest = writes::dismissError,
            title = { Text("Chưa lưu được thay đổi") },
            text = { Text(message) },
            confirmButton = { TextButton(onClick = writes::dismissError) { Text("Đã hiểu") } },
        )
    }
    return writes
}
