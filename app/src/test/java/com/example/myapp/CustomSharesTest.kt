package com.example.myapp

import com.example.myapp.data.*
import org.junit.Assert.*
import org.junit.Test

// Khoản chi chia theo số tiền riêng của từng người
class CustomSharesTest {
    private val group = SharedGroup("g", "Nhóm phòng", "an", listOf("an", "binh", "chi"))

    // An trả 300.000: An chịu 150.000, Bình 100.000, Chi 50.000
    private val dinner = OnlineExpense(
        title = "Ăn tối",
        amount = 300_000L,
        paidBy = "an",
        participants = listOf("an", "binh", "chi"),
        author = "an",
        shares = mapOf("an" to 150_000L, "binh" to 100_000L, "chi" to 50_000L)
    )

    private fun book(vararg rows: OnlineExpense) = ExpenseBook(uid = "an", rows = rows.toList())

    private fun rejected(row: OnlineExpense): String =
        assertThrows(IllegalArgumentException::class.java) { row.validate(group, "an") }.message.orEmpty()

    @Test fun eachMemberOwesTheirOwnPart() {
        dinner.validate(group, "an")
        val debt = book(dinner).summary(group)!!
        assertEquals(mapOf("an" to 150_000L, "binh" to -100_000L, "chi" to -50_000L), debt.balances)
        assertEquals(dinner.shares, debt.shares)
        assertEquals(setOf(Transfer("binh", "an", 100_000L), Transfer("chi", "an", 50_000L)), debt.plan.toSet())
        assertEquals(100_000L, book(dinner).shareOf(group, "binh"))
    }

    @Test fun evenAndCustomExpensesAddUp() {
        // Bình trả 90.000 chia đều ba người
        val taxi = dinner.copy(id = "taxi", amount = 90_000L, paidBy = "binh", shares = null)
        val debt = book(dinner, taxi).summary(group)!!
        assertEquals(mapOf("an" to 120_000L, "binh" to -40_000L, "chi" to -80_000L), debt.balances)
        assertEquals(0L, debt.balances.values.sum())
    }

    @Test fun payerCanStayOutOfTheSplit() {
        val gift = dinner.copy(participants = listOf("binh", "chi"), shares = mapOf("binh" to 200_000L, "chi" to 100_000L))
        gift.validate(group, "an")
        assertEquals(300_000L, book(gift).summary(group)!!.balances["an"])
    }

    @Test fun partsMustMatchTheAmountAndTheParticipants() {
        assertTrue(rejected(dinner.withShare("chi", 30_000L)).contains("thiếu 20.000 đ"))
        assertTrue(rejected(dinner.withShare("chi", 70_000L)).contains("vượt 20.000 đ"))
        val missing = "Nhập số tiền cho từng người cùng chia"
        assertEquals(missing, rejected(dinner.copy(shares = emptyMap())))
        assertEquals(missing, rejected(dinner.copy(shares = mapOf("an" to 200_000L, "binh" to 100_000L))))
        assertEquals(missing, rejected(dinner.copy(participants = listOf("an", "binh"))))
        assertEquals(missing, rejected(dinner.copy(shares = mapOf("an" to 350_000L, "binh" to -100_000L, "chi" to 50_000L))))
    }

    @Test fun saveIsBlockedUntilEveryPartIsFilled() {
        assertTrue(dinner.sharesReady)
        assertTrue(dinner.copy(shares = null).sharesReady)
        assertFalse(dinner.withShare("chi", 30_000L).sharesReady)
        assertFalse(dinner.withShare("chi", 70_000L).sharesReady)

        // Tổng đã khớp nhưng Chi chưa có số tiền: chưa lưu được, bỏ chọn Chi thì được
        val matched = dinner.copy(shares = mapOf("an" to 200_000L, "binh" to 100_000L))
        assertEquals(0L, matched.sharesLeft)
        assertFalse(matched.sharesReady)
        assertTrue(matched.toggleParticipant("chi").sharesReady)

        val ids = List(MAX_CUSTOM_SHARES + 1) { "m$it" }
        val crowd = dinner.copy(amount = ids.size * 1_000L, participants = ids, shares = ids.associateWith { 1_000L })
        assertFalse(crowd.sharesReady)
        assertTrue(crowd.copy(shares = null).sharesReady)
    }

    @Test fun customSplitIsLimitedToWhatTheRulesCanCheck() {
        fun row(size: Int): Pair<SharedGroup, OnlineExpense> {
            val ids = List(size) { "m$it" }
            return SharedGroup("g", "Lớp", "m0", ids) to dinner.copy(
                amount = size * 1_000L, paidBy = "m0", author = "m0", participants = ids, shares = ids.associateWith { 1_000L }
            )
        }
        row(MAX_CUSTOM_SHARES).let { (g, r) -> r.validate(g, "m0") }
        row(MAX_CUSTOM_SHARES + 1).let { (g, r) ->
            assertThrows(IllegalArgumentException::class.java) { r.validate(g, "m0") }
            r.copy(shares = null).validate(g, "m0")
        }
    }

    @Test fun brokenPartsFromTheServerDoNotProduceADebt() {
        assertNull(book(dinner.withShare("chi", 1L)).summary(group))
    }

    @Test fun editingTheDraftKeepsPartsInStep() {
        assertEquals(0L, dinner.sharesLeft)
        assertEquals(0L, dinner.copy(shares = null).sharesLeft)
        assertEquals(300_000L, dinner.copy(shares = emptyMap()).sharesLeft)
        assertEquals(-20_000L, dinner.withShare("chi", 70_000L).sharesLeft)
        assertFalse("chi" in dinner.withShare("chi", 0L).shares!!)

        // Bỏ chọn một người thì phần của họ mất theo; chọn lại thì phải nhập lại
        val without = dinner.toggleParticipant("chi")
        assertEquals(listOf("an", "binh"), without.participants)
        assertEquals(50_000L, without.sharesLeft)
        assertEquals(50_000L, without.toggleParticipant("chi").sharesLeft)
        assertNull(dinner.copy(shares = null).toggleParticipant("chi").shares)
    }
}
