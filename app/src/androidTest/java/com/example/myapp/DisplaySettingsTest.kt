package com.example.myapp

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.platform.app.InstrumentationRegistry
import com.example.myapp.data.Settings
import com.example.myapp.data.SettingsRepository
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class DisplaySettingsTest {
    private val file = File(
        InstrumentationRegistry.getInstrumentation().targetContext.cacheDir,
        "display-${UUID.randomUUID()}.preferences_pb",
    )

    @After fun cleanup() { file.delete() }

    private suspend fun openStore(block: suspend SettingsRepository.() -> Unit) {
        val job = SupervisorJob()
        val store = PreferenceDataStoreFactory.create(scope = CoroutineScope(Dispatchers.IO + job)) { file }
        try {
            SettingsRepository(store).block()
        } finally {
            job.cancelAndJoin()
        }
    }

    @Test fun preferencesSurviveReopeningAndCanFollowSystemAgain() = runBlocking {
        openStore {
            assertEquals(Settings(), settings.first())
            toggleHideBalance()
            setDarkMode(true)
        }
        openStore {
            assertEquals(Settings(hideBalance = true, darkMode = true), settings.first())
            setDarkMode(false)
        }
        openStore {
            assertEquals(Settings(hideBalance = true, darkMode = false), settings.first())
            setDarkMode(null)
        }
        openStore {
            assertEquals(Settings(hideBalance = true), settings.first())
            toggleHideBalance()
        }
        openStore { assertEquals(Settings(), settings.first()) }
    }
}
