package com.example.myapp

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import com.example.myapp.data.Session
import com.example.myapp.data.Settings
import com.example.myapp.data.db.DataDatabase
import com.example.myapp.ui.App
import com.example.myapp.ui.navigation.NavViewModel
import com.example.myapp.ui.navigation.Route
import com.example.myapp.ui.theme.MyAppTheme
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AddExpenseTest {
    @get:Rule val compose = createComposeRule()

    @Test fun zeroBalanceExpenseCanBeCancelledThenConfirmed() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as MyApp
        val repo = app.container.finance
        val user = Session(UUID.randomUUID().toString(), "An", "an@example.com")
        val nav = NavViewModel().apply { start(Route.Main) }
        val display = mutableStateOf(Settings())
        try {
            runBlocking { repo.openUser(user) }
            compose.setContent { MyAppTheme(darkTheme = false) { App(nav, display.value) } }
            compose.onNodeWithText("Thêm chi").performClick()
            compose.onNodeWithText("0 đ").performClick()
            for (key in listOf("2", "5", "000")) compose.onNodeWithText(key).performClick()
            compose.onNodeWithText("Lưu giao dịch").performClick()
            compose.onNodeWithText("Cảnh báo thâm hụt").assertIsDisplayed()
            compose.onNodeWithText("−25.000 đ").assertIsDisplayed()
            compose.onNodeWithText("Hủy").performClick()
            compose.onNodeWithText("25.000 đ").assertIsDisplayed()
            assertEquals(0L, repo.data.value.totalBalance)
            assertTrue(repo.data.value.txns.isEmpty())

            compose.runOnIdle { display.value = Settings(hideBalance = true) }
            compose.onNodeWithText("Lưu giao dịch").performClick()
            compose.onNodeWithText("−25.000 đ").assertDoesNotExist()
            compose.onNodeWithText("••••••••").assertIsDisplayed()
            compose.runOnIdle { display.value = Settings() }
            compose.onNodeWithText("Vẫn thêm").performClick()
            compose.waitUntil(timeoutMillis = 10_000) { nav.current.route == Route.Main }
            compose.onNodeWithText("Thâm hụt", substring = true).assertIsDisplayed()
            assertEquals(-25_000L, repo.data.value.totalBalance)
            assertEquals(25_000L, repo.data.value.txns.single().amount)
        } finally {
            compose.runOnIdle { nav.reset(Route.Intro) }
            runBlocking { repo.closeUser() }
            app.deleteDatabase(DataDatabase.databaseName(user.uid))
        }
    }
}
