package com.example.myapp.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen

data class Settings(
    val hideBalance: Boolean = false,
    val darkMode: Boolean? = null, // Không lưu khóa này khi chọn theo hệ thống.
)

private val Context.displaySettings by preferencesDataStore(name = "display_settings")

/** Tùy chọn hiển thị được lưu trên thiết bị, dùng chung cho các phiên đăng nhập. */
class SettingsRepository(private val store: DataStore<Preferences>) {
    constructor(context: Context) : this(context.applicationContext.displaySettings)

    private val hidden = booleanPreferencesKey("hide_balance")
    private val dark = booleanPreferencesKey("dark_mode")

    val settings: Flow<Settings> = store.data
        .map { Settings(hideBalance = it[hidden] ?: false, darkMode = it[dark]) }
        .retryWhen { error, _ ->
            if (error !is IOException) return@retryWhen false
            // Không để lộ số dư nếu chưa đọc được tùy chọn.
            emit(Settings(hideBalance = true))
            delay(5_000)
            true
        }

    suspend fun toggleHideBalance() {
        store.edit { it[hidden] = !(it[hidden] ?: false) }
    }

    suspend fun setDarkMode(value: Boolean?) {
        store.edit { if (value == null) it.remove(dark) else it[dark] = value }
    }
}
