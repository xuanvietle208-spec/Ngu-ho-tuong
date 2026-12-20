package com.example.myapp

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.test.platform.app.InstrumentationRegistry
import com.example.myapp.data.Session
import com.example.myapp.data.Settings
import com.example.myapp.data.TxType
import com.example.myapp.data.Txn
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

class WalletHistoryTest {
    @get:Rule val compose = createComposeRule()

    @Test fun largeHistoryIsLazyAndIsolatedBetweenAccounts() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as MyApp
        val repo = app.container.finance
        val a = Session(UUID.randomUUID().toString(), "A", "a@example.com")
        val b = Session(UUID.randomUUID().toString(), "B", "b@example.com")
        val nav = NavViewModel().apply { start(Route.WalletDetail("cash")) }
        try {
            runBlocking {
                repo.openUser(a)
                val rows = List(10_000) {
                    Txn(it + 1L, "Khoản " + it, "salary", "cash", amount = 10L, type = TxType.INCOME, day = 20240101)
                }
                repo.updateAndAwait { data ->
                    data.copy(wallets = listOf(data.wallets.single().copy(balance = 100_000L)), txns = rows)
                }
                repo.openUser(b)
                assertTrue(repo.data.value.txns.isEmpty())
                assertEquals(0L, repo.data.value.totalBalance)
                repo.openUser(a)
                assertEquals(rows, repo.data.value.txns)
                assertEquals(100_000L, repo.data.value.totalBalance)
            }
            compose.setContent { MyAppTheme(darkTheme = false) { App(nav, Settings(hideBalance = true)) } }
            compose.onNodeWithText("100.000 đ", substring = true).assertDoesNotExist()
            compose.onAllNodesWithText("Giao dịch")[0].performClick()
            compose.waitUntil(timeoutMillis = 20_000) {
                compose.onAllNodesWithText("Khoản 9999").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText("Khoản 9999").assertIsDisplayed()
            compose.onNodeWithText("Khoản 0").assertDoesNotExist()
            compose.onNode(hasScrollToIndexAction()).performScrollToIndex(10_000)
            compose.onNodeWithText("Khoản 0").assertIsDisplayed()
        } finally {
            compose.runOnIdle { nav.reset(Route.Intro) }
            runBlocking { repo.closeUser() }
            for (user in listOf(a, b)) app.deleteDatabase(DataDatabase.databaseName(user.uid))
        }
    }
}
