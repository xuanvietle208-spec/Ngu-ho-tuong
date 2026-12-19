package com.example.myapp

import com.example.myapp.data.SampleData
import com.example.myapp.data.TxType
import com.example.myapp.data.summary
import com.example.myapp.data.toDb
import com.example.myapp.data.toModel
import com.example.myapp.domain.FinanceData
import org.junit.Assert.assertEquals
import org.junit.Test

class FinanceDataTest {
    private val data = SampleData
    private fun FinanceData.balance(id: String) = wallets.first { it.id == id }.balance

    @Test fun totalBalanceOfSample() = assertEquals(18_450_000L, data.totalBalance)

    @Test fun expenseReducesWalletAndCanBeUndone() {
        val after = data.addTxn("Phở", 50_000, TxType.EXPENSE, "food", "cash")
        assertEquals(data.balance("cash") - 50_000, after.balance("cash"))
        assertEquals(data.spent("food") + 50_000, after.spent("food"))
        assertEquals(data, after.deleteTxn(after.txns.first()))
    }

    @Test fun transferMovesMoneyWithoutChangingTotal() {
        val after = data.addTxn("Chuyển ví", 100_000, TxType.TRANSFER, "transfer", "vcb", "cash")
        assertEquals(data.totalBalance, after.totalBalance)
        assertEquals(data.balance("cash") + 100_000, after.balance("cash"))
        assertEquals(data, after.deleteTxn(after.txns.first()))
    }

    @Test fun idsStayUnique() {
        val after = data.addWallet("A", 0).addTxn("x", 1, TxType.INCOME, "gift", "cash").addWallet("B", 0)
        assertEquals(after.wallets.size, after.wallets.map { it.id }.toSet().size)
        assertEquals(after.txns.size, after.txns.map { it.id }.toSet().size)
    }

    @Test fun groupSuggestionsSettleAllDebts() {
        var d = data
        val group = d.group("dalat")!!
        for (t in group.suggestions()) d = d.markPaid("dalat", t)
        assertEquals(listOf(0L, 0L, 0L), d.group("dalat")!!.balances().values.toList())
    }

    @Test fun databaseMappingRoundTrips() = assertEquals(data, data.toDb().toModel())

    @Test fun updateTxnDayChangesDateWithoutChangingBalance() {
        val target = data.txns.first()
        val updated = data.updateTxnDay(target.id, 20250315)
        assertEquals(20250315, updated.txns.first { it.id == target.id }.day)
        assertEquals(data.totalBalance, updated.totalBalance)
    }

    @Test(expected = IllegalArgumentException::class)
    fun updateTxnDayRejectsInvalidDate() {
        data.updateTxnDay(data.txns.first().id, 20260230)
    }

    @Test fun addCategoryAddsNewCategory() {
        val after = data.addCategory("Thú cưng", TxType.EXPENSE, "pets", 0xFF2196F3)
        val created = after.effectiveCategories.last()
        assertEquals("Thú cưng", created.name)
        assertEquals(TxType.EXPENSE, created.type)
        assertEquals("pets", created.iconKey)
        assertEquals(0xFF2196F3, created.colorHex)
    }

    @Test(expected = IllegalArgumentException::class)
    fun addCategoryRejectsDuplicateName() {
        data.addCategory("Ăn uống", TxType.EXPENSE)
    }

    @Test fun updateCategoryUpdatesFields() {
        val after = data.updateCategory("food", "Ẩm thực", "restaurant", 0xFFFF5722)
        val updated = after.category("food")
        assertEquals("Ẩm thực", updated.name)
        assertEquals("restaurant", updated.iconKey)
        assertEquals(0xFFFF5722, updated.colorHex)
    }

    @Test fun deleteCategoryRemovesUnusedCategory() {
        val added = data.addCategory("Tạm thời", TxType.EXPENSE)
        val createdId = added.effectiveCategories.last().id
        val deleted = added.deleteCategory(createdId)
        assertEquals(data.effectiveCategories.size, deleted.effectiveCategories.size)
    }

    @Test(expected = IllegalArgumentException::class)
    fun deleteCategoryRejectsCategoryWithTxns() {
        data.deleteCategory("food")
    }

    @Test fun onlineExpenseSupportsOptionalCategoryAndDebtSummary() {
        val group = com.example.myapp.data.SharedGroup("g1", "Nhóm", "u1", listOf("u1", "u2"))
        val withCat = com.example.myapp.data.OnlineExpense(
            title = "Ăn tối",
            amount = 200_000L,
            paidBy = "u1",
            participants = listOf("u1", "u2"),
            author = "u1",
            categoryId = "food",
        )
        val withoutCat = com.example.myapp.data.OnlineExpense(
            title = "Tiền nước",
            amount = 100_000L,
            paidBy = "u2",
            participants = listOf("u1", "u2"),
            author = "u2",
        )
        val voided = com.example.myapp.data.OnlineExpense(
            title = "Đã hủy",
            amount = 500_000L,
            paidBy = "u1",
            participants = listOf("u1", "u2"),
            author = "u1",
            voided = true,
            categoryId = "shopping",
        )
        withCat.validate(group, "u1")
        withoutCat.validate(group, "u2")

        val book = com.example.myapp.data.ExpenseBook(
            uid = "u1",
            rows = listOf(withCat, withoutCat, voided),
        )
        val summary = book.summary(group)!!
        assertEquals(50_000L, summary.balances["u1"])
        assertEquals(-50_000L, summary.balances["u2"])
    }
}
