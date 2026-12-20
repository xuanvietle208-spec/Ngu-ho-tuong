package com.example.myapp.ui.viewmodel

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.myapp.MyApp
import com.example.myapp.di.AppContainer

/** Tạo (hoặc lấy lại) ViewModel của màn hiện tại, tiêm repository từ [AppContainer]. */
@Composable
inline fun <reified VM : ViewModel> appViewModel(crossinline create: AppContainer.() -> VM): VM {
    val container = (LocalContext.current.applicationContext as MyApp).container
    return viewModel { container.create() }
}

internal const val AMOUNT_LIMIT_MESSAGE = "Số tiền tối đa 12 chữ số"
internal const val MAX_AMOUNT = 999_999_999_999L
internal fun digits(s: String) = s.filter { it.isDigit() }
