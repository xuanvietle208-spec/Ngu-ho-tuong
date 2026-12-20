package com.example.myapp

import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.text.TextLayoutResult
import com.example.myapp.ui.screens.TermsCheck
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.myapp.data.Settings
import com.example.myapp.ui.App
import com.example.myapp.ui.navigation.NavViewModel
import com.example.myapp.ui.navigation.Route
import com.example.myapp.ui.screens.ThemeDialog
import com.example.myapp.ui.theme.MyAppTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class MainShortcutsTest {
    @get:Rule val compose = createComposeRule()

    private fun openOverview() {
        val nav = NavViewModel().apply { start(Route.Main) }
        compose.setContent { MyAppTheme(darkTheme = false) { App(nav, Settings()) } }
    }

    @Test fun savingsAndBudgetOpenTheirOwnSections() {
        openOverview()
        compose.onNodeWithText("Tiết kiệm").performScrollTo().performClick()
        compose.onNodeWithText("Đã tiết kiệm", substring = true).assertExists()
        compose.onNodeWithContentDescription("Quay lại").performClick()
        compose.onNodeWithText("Ngân sách").performScrollTo().performClick()
        compose.onNodeWithText("Ngân sách tháng", substring = true).assertExists()
    }

    @Test fun searchOpensFocusedAndUnusedBellIsHidden() {
        openOverview()
        compose.onNodeWithContentDescription("Thông báo").assertDoesNotExist()
        compose.onNodeWithContentDescription("Tìm giao dịch").performClick()
        compose.onNode(hasSetTextAction()).assertIsFocused()
    }

    @Test fun reportShowAllClearsOldSearchAndRepeatFilterWithoutOpeningKeyboard() {
        openOverview()
        compose.onNodeWithContentDescription("Tìm giao dịch").performClick()
        compose.onNode(hasSetTextAction()).performTextInput("old")
        compose.onNodeWithText("Lặp tháng").performScrollTo().performClick()
        compose.onNodeWithText("Chọn giao dịch gốc", substring = true).assertExists()
        compose.onNodeWithText("Báo cáo").performClick()
        compose.onNodeWithText("Xem tất cả").performScrollTo().performClick()
        compose.onNode(hasSetTextAction()).assertIsNotFocused()
        compose.onNodeWithContentDescription("Xóa tìm kiếm").assertDoesNotExist()
        compose.onNodeWithText("Chọn giao dịch gốc", substring = true).assertDoesNotExist()
    }

    @Test fun manualTransactionHasNoSampleScan() {
        openOverview()
        compose.onNodeWithText("Thêm chi").performClick()
        compose.onNodeWithText("Giao dịch mới").assertExists()
        compose.onNodeWithContentDescription("Quét hóa đơn").assertDoesNotExist()
    }

    @Test fun openingPoliciesDoesNotConsent() {
        var changed = false
        compose.setContent {
            MyAppTheme(darkTheme = false) { TermsCheck(false, { changed = true }, false) }
        }
        for (link in listOf("Điều khoản sử dụng", "Chính sách quyền riêng tư")) {
            val label = compose.onNodeWithText("Tôi đồng ý", substring = true, useUnmergedTree = true)
            val results = mutableListOf<TextLayoutResult>()
            label.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
            val layout = results.first()
            val point = layout.getBoundingBox(layout.layoutInput.text.text.indexOf(link) + 2).center
            label.performTouchInput { click(point) }
            compose.onNodeWithText(link).assertExists()
            compose.onNodeWithText("Đóng").performClick()
            compose.runOnIdle { assertEquals(false, changed) }
        }
    }

    @Test fun themeDialogOffersAllThreeChoices() {
        val selected = mutableListOf<Boolean?>()
        compose.setContent {
            MyAppTheme(darkTheme = true) {
                ThemeDialog(current = true, onDismiss = {}, onSelect = { selected.add(it) })
            }
        }
        compose.onNodeWithText("Tối").assertIsSelected().performClick()
        compose.onNodeWithText("Sáng").performClick()
        compose.onNodeWithText("Theo hệ thống").performClick()
        compose.runOnIdle { assertEquals(listOf(true, false, null), selected) }
    }
}
