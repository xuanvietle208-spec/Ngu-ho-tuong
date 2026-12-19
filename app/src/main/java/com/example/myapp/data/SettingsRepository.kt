package com.example.myapp.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class Settings(
    val hideBalance: Boolean = false,
    val darkMode: Boolean? = null, // null = theo hệ thống
)

/** Cài đặt trong phiên chạy của ứng dụng. */
class SettingsRepository {
    private val state = MutableStateFlow(Settings())
    val settings = state.asStateFlow()
    fun update(change: (Settings) -> Settings) = state.update(change)
}
