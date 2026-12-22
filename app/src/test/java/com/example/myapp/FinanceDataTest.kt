package com.example.myapp

import com.example.myapp.data.SampleData
import com.example.myapp.data.TxType
import com.example.myapp.data.Wallet
import com.example.myapp.data.summary
import com.example.myapp.data.toDb
import com.example.myapp.data.toModel
import com.example.myapp.data.vnd
import com.example.myapp.data.vndSigned
import com.example.myapp.domain.FinanceData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FinanceDataTest {
    private val data = SampleData
    private fun FinanceData.balance(id: String) = wallets.first { it.id == id }.balance

    @Test fun totalBalanceOfSample() = assertEquals(18_450_000L, data.totalBalance)

    @Test fun deletingSpentTransferWarnsAboutDestinationEvenWhenTotalIsPositive() {
        val d = FinanceData(wallets = listOf(Wallet("a", "A", 100_000, "bank"), Wallet("b", "B", 0, "cash")))
            .addTxn("Chuyển", 100_000, TxType.TRANSFER, "transfer", "a", "b")
            .addTxn("Ăn trưa", 80_000, TxType.EXPENSE, "food", "b")
        val transfer = d.txns.last()
        val preview = d.previewDeletion(transfer.id)!!
        assertEquals(Wallet("b", "B", -80_000, "cash"), preview.deficitWallet)
        val result = d.deleteTxn(transfer)
        assertEquals(100_000L, result.balance("a"))
        assertEquals(-80_000L, result.balance("b"))
        assertEquals(d.totalBalance, result.totalBalance)
    }

    @Test fun warnOnlyWhenDeletionCreatesOrDeepensADeficit() {
        val d = FinanceData(wallets = listOf(Wallet("a", "A", 0, "cash")))
            .addTxn("Thu", 40_000, TxType.INCOME, "gift", "a")
        val income = d.txns.single()
        assertNull(d.previewDeletion(income.id)!!.deficitWallet) // còn đúng 0 đ
        val negative = d.copy(wallets = listOf(d.wallets.single().copy(balance = -20_000)))
        assertEquals(-60_000L, negative.previewDeletion(income.id)!!.deficitWallet!!.balance)
        val expense = income.copy(type = TxType.EXPENSE, amount = 5_000)
        val refund = negative.copy(txns = listOf(expense))
        assertNull(refund.previewDeletion(expense.id)!!.deficitWallet) // hoàn tiền, vẫn âm nhưng ít hơn
        assertNull(refund.previewDeletion(9999L))
    }

    @Test fun balancesKeepMinusSignAndTransactionAmountsHaveOnlyOneSign() {
        assertEquals("−80.000 đ", (-80_000L).vnd())
        assertEquals("80.000 đ", 80_000L.vnd())
        assertEquals("0 đ", 0L.vnd())
        assertEquals("−80.000 đ", (-80_000L).vndSigned(false))
        assertEquals("+80.000 đ", 80_000L.vndSigned(true))
    }

    @Test fun expenseReducesWalletAndCanBeUndone() {
        val after = data.addTxn("Phở", 50_000, TxType.EXPENSE, "food", "cash")
        assertEquals(data.balance("cash") - 50_000, after.balance("cash"))
        assertEquals(data.spent("food") + 50_000, after.spent("food"))
        val undone = after.deleteTxn(after.txns.first())
        assertEquals(data, undone.copy(lastId = data.lastId)) // bộ đếm id không lùi
        assertEquals(after.txns.first().id, undone.lastId)
    }

    @Test fun transferMovesMoneyWithoutChangingTotal() {
        val after = data.addTxn("Chuyển ví", 100_000, TxType.TRANSFER, "transfer", "vcb", "cash")
        assertEquals(data.totalBalance, after.totalBalance)
        assertEquals(data.balance("cash") + 100_000, after.balance("cash"))
        assertEquals(data, after.deleteTxn(after.txns.first()).copy(lastId = data.lastId))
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

    // Nạp dữ liệu chưa có bộ đếm thì bộ đếm được đặt theo id lớn nhất đang có.
    @Test fun databaseMappingRoundTrips() = assertEquals(data.withIdFloor(), data.toDb().toModel())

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

    @Test fun expenseOnMissingWalletIsRejectedAndChangesNothing() {
        val d = data
        try {
            d.addTxn("Phở", 50_000, TxType.EXPENSE, "food", "da-xoa")
            org.junit.Assert.fail("phải từ chối ví không tồn tại")
        } catch (e: IllegalArgumentException) {
            assertEquals("Ví không tồn tại", e.message)
        }
    }

    @Test fun incomeOnMissingWalletIsRejected() {
        try {
            data.addTxn("Lương", 1_000_000, TxType.INCOME, "salary", "khong-co")
            org.junit.Assert.fail("phải từ chối ví không tồn tại")
        } catch (e: IllegalArgumentException) {
            assertEquals("Ví không tồn tại", e.message)
        }
    }

    @Test fun transferFromMissingWalletIsRejected() {
        try {
            data.addTxn("Chuyển", 1, TxType.TRANSFER, "transfer", "khong-co", data.wallets.first().id)
            org.junit.Assert.fail("phải từ chối ví nguồn không tồn tại")
        } catch (e: IllegalArgumentException) {
            assertEquals("Ví nguồn không tồn tại", e.message)
        }
    }

    @Test fun deletedTxnIdIsNeverReusedEvenInTheSameMillisecond() {
        // Xóa rồi thêm ngay, lặp 1.000 lần (không chờ): mọi id phải khác nhau.
        var d = data
        val seen = HashSet<Long>(d.txns.map { it.id })
        repeat(1_000) {
            d = d.addTxn("x$it", 1, TxType.INCOME, "salary", "cash")
            val added = d.txns.first()
            org.junit.Assert.assertTrue("id ${added.id} bị cấp lại", seen.add(added.id))
            d = d.deleteTxn(added)
        }
        assertEquals(data.txns, d.txns)
    }

    @Test fun counterSurvivesRoomAndDoesNotDependOnClock() {
        val added = data.addTxn("Phở", 50_000, TxType.EXPENSE, "food", "cash")
        val id = added.txns.first().id
        val reloaded = added.deleteTxn(added.txns.first()).toDb().toModel()
        assertEquals(id, reloaded.lastId)
        assertEquals(id + 1, reloaded.addTxn("Bún", 1, TxType.EXPENSE, "food", "cash").txns.first().id)
    }

    @Test fun upgradedDataDeletingTheLargestIdFirstDoesNotReuseIt() {
        // Dữ liệu cũ có giao dịch 101, 102 và ví w7; bảng meta mới nên lastId = 0.
        val old = FinanceData(
            wallets = listOf(Wallet("w7", "Ví", 0, "cash")),
            txns = listOf(
                com.example.myapp.data.Txn(102, "b", "food", "w7", amount = 1, type = TxType.INCOME, day = 20261201),
                com.example.myapp.data.Txn(101, "a", "food", "w7", amount = 1, type = TxType.INCOME, day = 20261201),
            ),
        )
        val loaded = old.toDb().toModel() // nạp dữ liệu cũ lần đầu
        assertEquals(102L, loaded.lastId)
        val afterDelete = loaded.deleteTxn(loaded.txns.first { it.id == 102L })
        assertEquals(103L, afterDelete.addTxn("mới", 1, TxType.INCOME, "salary", "w7", day = 20261201).txns.first().id)
        // Id ví lớn hơn mọi giao dịch cũng được tính.
        val walletHeavy = old.copy(wallets = listOf(Wallet("w500", "Ví", 0, "cash"))).toDb().toModel()
        assertEquals(500L, walletHeavy.lastId)
    }

    @Test fun idFloorNeverLowersAnExistingCounter() {
        val d = data.copy(lastId = 9_999_999L)
        assertEquals(9_999_999L, d.withIdFloor().lastId)
        assertEquals(data.highestId, data.withIdFloor().lastId)
    }

    @Test fun dataWithoutCounterStartsAfterLargestId() {
        // Ví dụ dữ liệu khôi phục từ máy có đồng hồ chạy nhanh: id lớn hơn thời điểm hiện tại.
        val future = System.currentTimeMillis() + 3_600_000
        val d = FinanceData(wallets = data.wallets, txns = listOf(data.txns.first().copy(id = future)))
        assertEquals(future + 1, d.addTxn("x", 1, TxType.INCOME, "salary", "cash").txns.first().id)
    }

    @Test fun idsStayUniqueWithinTheSameMillisecond() {
        var d = data
        repeat(50) { d = d.addTxn("x$it", 1, TxType.INCOME, "salary", "cash") }
        assertEquals(d.txns.size, d.txns.map { it.id }.toSet().size)
        // Giao dịch thêm sau có id lớn hơn, nên thứ tự "mới nhất trước" trong cùng ngày vẫn đúng.
        val added = d.txns.take(50).map { it.id }
        assertEquals(added.sortedDescending(), added)
    }

    @Test fun deletedWalletIdIsNeverReused() {
        var d = data
        val seen = HashSet<String>()
        repeat(1_000) {
            d = d.addWallet("Ví tạm", 0)
            val wallet = d.wallets.last()
            org.junit.Assert.assertTrue("id ${wallet.id} bị cấp lại", seen.add(wallet.id))
            d = d.deleteWallet(wallet.id)
        }
        assertEquals(data.wallets, d.wallets)
    }
}
