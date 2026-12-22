package com.example.myapp

import com.example.myapp.data.FinanceRepository
import com.example.myapp.data.SampleData
import com.example.myapp.data.Session
import com.example.myapp.data.TxType
import com.example.myapp.data.Txn
import com.example.myapp.data.Wallet
import com.example.myapp.domain.FinanceData
import com.example.myapp.domain.FinanceDate
import com.example.myapp.domain.firstRepeat
import com.example.myapp.domain.postDueTransactions
import com.example.myapp.ui.viewmodel.AddTxnViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

private class EditFakeFinance(start: FinanceData) : FinanceRepository {
    override val data = MutableStateFlow(start)
    override suspend fun updateAndAwait(change: (FinanceData) -> FinanceData) = data.update(change)
    override suspend fun openUser(session: Session) = Unit
    override suspend fun closeUser() = Unit
}

class TxnEditTest {
    private val data = SampleData
    private fun FinanceData.balance(id: String) = wallets.first { it.id == id }.balance
    private fun FinanceData.txn(id: Long) = txns.first { it.id == id }

    // ---- Domain ----

    @Test fun editingAmountOnlyMovesTheDifference() {
        val lunch = data.txn(1) // chi 65.000 từ ví tiền mặt
        val after = data.updateTxn(lunch, lunch.title, 80_000, TxType.EXPENSE, "food", "cash", day = lunch.day)
        assertEquals(data.balance("cash") - 15_000, after.balance("cash"))
        assertEquals(80_000L, after.txn(1).amount)
        assertEquals(data.txns.map { it.id }, after.txns.map { it.id }) // giữ id và vị trí
    }

    @Test fun movingExpenseToAnotherWalletRefundsTheOldOne() {
        val lunch = data.txn(1)
        val after = data.updateTxn(lunch, lunch.title, lunch.amount, TxType.EXPENSE, "food", "momo", day = lunch.day)
        assertEquals(data.balance("cash") + 65_000, after.balance("cash"))
        assertEquals(data.balance("momo") - 65_000, after.balance("momo"))
        assertEquals(data.totalBalance, after.totalBalance)
    }

    @Test fun changingTypeAndCategoryIsTheSameAsDeleteThenAdd() {
        val lunch = data.txn(1)
        val after = data.updateTxn(lunch, "Được mời", 65_000, TxType.INCOME, "gift", "cash", day = lunch.day)
        assertEquals(data.balance("cash") + 130_000, after.balance("cash"))
        assertEquals(data.spent("food") - 65_000, after.spent("food"))
        assertEquals(data.totalIncome + 65_000, after.totalIncome)
    }

    @Test fun editingTransferMovesBothSides() {
        val transfer = data.txn(5) // vcb -> momo 500.000
        val after = data.updateTxn(transfer, transfer.title, 300_000, TxType.TRANSFER, "transfer", "vcb", "cash", transfer.day)
        assertEquals(data.balance("vcb") + 200_000, after.balance("vcb"))
        assertEquals(data.balance("momo") - 500_000, after.balance("momo"))
        assertEquals(data.balance("cash") + 300_000, after.balance("cash"))
        assertEquals(data.totalBalance, after.totalBalance)
    }

    @Test fun transferBecomingExpenseDropsDestinationAndUsesCategory() {
        val transfer = data.txn(5)
        val after = data.updateTxn(transfer, "Mua sách", 500_000, TxType.EXPENSE, "edu", "vcb", "momo", transfer.day)
        val edited = after.txn(5)
        assertNull(edited.toWalletId)
        assertEquals("edu", edited.categoryId)
        assertEquals(data.balance("momo") - 500_000, after.balance("momo"))
        assertEquals(data.balance("vcb"), after.balance("vcb"))
    }

    @Test fun staleOrMissingTransactionIsRefused() {
        val lunch = data.txn(1)
        val changed = data.updateTxnDay(lunch.id, 20261101)
        val stale = assertThrows(IllegalArgumentException::class.java) {
            changed.updateTxn(lunch, "x", 1, TxType.EXPENSE, "food", "cash", day = lunch.day)
        }
        assertEquals("Giao dịch vừa thay đổi, vui lòng mở lại", stale.message)
        val gone = data.deleteTxn(lunch)
        assertThrows(IllegalArgumentException::class.java) {
            gone.updateTxn(lunch, "x", 1, TxType.EXPENSE, "food", "cash", day = lunch.day)
        }
    }

    @Test fun invalidEditsAreRefusedAndChangeNothing() {
        val lunch = data.txn(1)
        assertThrows(IllegalArgumentException::class.java) {
            data.updateTxn(lunch, "x", 0, TxType.EXPENSE, "food", "cash", day = lunch.day)
        }
        assertThrows(IllegalArgumentException::class.java) {
            data.updateTxn(lunch, "x", 1, TxType.EXPENSE, "food", "khong-co", day = lunch.day)
        }
        assertThrows(IllegalArgumentException::class.java) {
            data.updateTxn(lunch, "x", 1, TxType.TRANSFER, "transfer", "cash", "cash", lunch.day)
        }
        assertThrows(IllegalArgumentException::class.java) {
            data.updateTxn(lunch, "x", 1, TxType.EXPENSE, "food", "cash", day = 20260230)
        }
    }

    @Test fun unchangedEditReturnsSameData() {
        val lunch = data.txn(1)
        assertSame(data, data.updateTxn(lunch, lunch.title, lunch.amount, lunch.type, lunch.categoryId, lunch.walletId, day = lunch.day))
    }

    private val rent = Txn(1, "Tiền nhà", "bills", "a", amount = 50, type = TxType.EXPENSE,
        day = 20240131, nextRepeatDay = 20240229)
    private val ledger = FinanceData(wallets = listOf(Wallet("a", "A", 1_000, "cash")), txns = listOf(rent))

    @Test fun editingRecurringOriginalAppliesToFuturePeriods() {
        val edited = ledger.updateTxn(rent, "Tiền nhà mới", 70, TxType.EXPENSE, "bills", "a", day = rent.day)
        assertEquals(20240229, edited.txn(1).nextRepeatDay) // cùng ngày: giữ lịch
        val posted = edited.postDueTransactions(20240229)
        val copy = posted.txns.first { it.id != 1L }
        assertEquals("Tiền nhà mới", copy.title)
        assertEquals(70L, copy.amount)
        assertEquals(1_000L + 50 - 70 - 70, posted.balance("a")) // hoàn 50 cũ, trừ 70 mới, rồi kỳ sau 70
    }

    @Test fun recurringSwitchStopsOrStartsSchedule() {
        val stopped = ledger.updateTxn(rent, rent.title, rent.amount, rent.type, rent.categoryId, rent.walletId, day = rent.day, recurring = false)
        assertNull(stopped.txn(1).nextRepeatDay)
        assertEquals(ledger.wallets, stopped.wallets)
        val started = stopped.updateTxn(stopped.txn(1), rent.title, rent.amount, rent.type, rent.categoryId, rent.walletId, day = rent.day, recurring = true)
        assertEquals(firstRepeat(rent.day, FinanceDate.today()), started.txn(1).nextRepeatDay)
    }

    @Test fun changingDayOfRecurringOriginalReschedules() {
        val edited = ledger.updateTxn(rent, rent.title, rent.amount, rent.type, rent.categoryId, rent.walletId, day = 20240115)
        assertEquals(firstRepeat(20240115, FinanceDate.today()), edited.txn(1).nextRepeatDay)
    }

    // ---- ViewModel ----

    @Test fun editFormIsPrefilledFromTheTransaction() {
        val vm = AddTxnViewModel(EditFakeFinance(data), TxType.INCOME, editId = 5)
        assertTrue(vm.isEditing)
        assertFalse(vm.missing)
        assertEquals(TxType.TRANSFER, vm.type)
        assertEquals("500000", vm.amount)
        assertEquals("vcb", vm.walletId)
        assertEquals("momo", vm.toWalletId)
        assertEquals("Chuyển sang MoMo", vm.note)
        assertEquals(20261205, vm.day)
    }

    @Test fun titleThatIsJustTheCategoryNameFollowsTheNewCategory() = runTest {
        val start = data.addTxn("Ăn uống", 10_000, TxType.EXPENSE, "food", "cash", day = 20261207)
        val id = start.txns.first().id
        val repo = EditFakeFinance(start)
        val vm = AddTxnViewModel(repo, TxType.EXPENSE, editId = id)
        assertEquals("", vm.note)
        vm.categoryId = "transport"
        assertTrue(vm.save())
        assertEquals("Đi lại", repo.data.value.txn(id).title)
    }

    @Test fun savingEditUpdatesInPlace() = runTest {
        val repo = EditFakeFinance(data)
        val vm = AddTxnViewModel(repo, TxType.EXPENSE, editId = 1)
        vm.onAmount("70000")
        vm.walletId = "momo"
        vm.day = 20261206
        assertTrue(vm.save())
        val after = repo.data.value
        assertEquals(data.txns.size, after.txns.size)
        assertEquals(Triple(70_000L, "momo", 20261206), after.txn(1).let { Triple(it.amount, it.walletId, it.day) })
        assertEquals(data.balance("cash") + 65_000, after.balance("cash"))
        assertEquals(data.balance("momo") - 70_000, after.balance("momo"))
    }

    @Test fun transferCheckUsesBalanceBeforeTheOldTransfer() = runTest {
        // Ví nguồn còn 0 đ sau khi chuyển 100.000: sửa thành 100.000 vẫn hợp lệ, 100.001 thì không.
        val start = FinanceData(wallets = listOf(Wallet("a", "A", 100_000, "bank"), Wallet("b", "B", 0, "cash")))
            .addTxn("Chuyển", 100_000, TxType.TRANSFER, "transfer", "a", "b", day = 20261201)
        val id = start.txns.single().id
        val repo = EditFakeFinance(start)
        val vm = AddTxnViewModel(repo, TxType.EXPENSE, editId = id)
        vm.onAmount("100001")
        assertFalse(vm.save())
        assertEquals("Số dư ví không đủ", vm.amountError)
        assertEquals(start, repo.data.value)
        vm.onAmount("90000")
        assertTrue(vm.save())
        assertEquals(listOf(10_000L, 90_000L), repo.data.value.wallets.map { it.balance })
    }

    @Test fun expenseOnOverdrawnWalletCannotBeEditedIntoATransferBeyondRestoredBalance() = runTest {
        // Ví A 20.000đ, B 0đ. Chi 100.000đ từ A (A còn -80.000đ), rồi sửa thành chuyển 100.000đ A -> B.
        // Hoàn khoản chi cũ thì A chỉ có 20.000đ nên không đủ để chuyển 100.000đ.
        val start = FinanceData(wallets = listOf(Wallet("a", "A", 20_000, "cash"), Wallet("b", "B", 0, "cash")))
            .addTxn("Chi", 100_000, TxType.EXPENSE, "food", "a", day = 20261201)
        assertEquals(-80_000L, start.balance("a"))
        val id = start.txns.single().id
        val repo = EditFakeFinance(start)
        val vm = AddTxnViewModel(repo, TxType.EXPENSE, editId = id)
        vm.onType(TxType.TRANSFER)
        vm.toWalletId = "b"
        vm.onAmount("100000")
        assertFalse(vm.save())
        assertEquals("Số dư ví không đủ", vm.amountError)
        assertEquals(start, repo.data.value)

        // Chuyển đúng bằng số dư khả dụng (20.000đ) thì được.
        vm.onAmount("20000")
        assertTrue(vm.save())
        assertEquals(listOf(0L, 20_000L), repo.data.value.wallets.map { it.balance })
    }

    @Test fun domainCheckAlsoRefusesWhenBalanceChangedAfterTheFormWasFilled() = runTest {
        // Biểu mẫu hợp lệ lúc nhập, nhưng ví bị trừ thêm trước khi lưu: kiểm tra lại trong lượt ghi.
        val start = FinanceData(wallets = listOf(Wallet("a", "A", 100_000, "cash"), Wallet("b", "B", 0, "cash")))
            .addTxn("Chi", 10_000, TxType.EXPENSE, "food", "a", day = 20261201)
        val id = start.txns.single().id
        val repo = EditFakeFinance(start)
        val vm = AddTxnViewModel(repo, TxType.EXPENSE, editId = id)
        vm.onType(TxType.TRANSFER)
        vm.toWalletId = "b"
        vm.onAmount("100000")
        assertNull(vm.amountError)
        repo.updateAndAwait { it.addTxn("Chi thêm", 50_000, TxType.EXPENSE, "food", "a", day = 20261202) }
        val before = repo.data.value
        assertFalse(vm.save())
        assertEquals(before, repo.data.value)
    }

    @Test fun editThatOverdrawsAWalletNeedsConfirmation() = runTest {
        val start = FinanceData(wallets = listOf(Wallet("a", "A", 50_000, "cash")))
            .addTxn("Ăn", 50_000, TxType.EXPENSE, "food", "a", day = 20261201)
        val id = start.txns.single().id
        val repo = EditFakeFinance(start)
        val vm = AddTxnViewModel(repo, TxType.EXPENSE, editId = id)
        vm.onAmount("80000")
        assertFalse(vm.save())
        val warning = vm.pendingEditDeficits
        assertNotNull(warning)
        assertEquals(listOf(-30_000L), warning!!.map { it.balanceAfter })
        assertNull(vm.saveError)
        assertEquals(start, repo.data.value)
        assertTrue(vm.save(confirmedEdit = warning))
        assertEquals(-30_000L, repo.data.value.balance("a"))
    }

    @Test fun editThatOverdrawsTwoWalletsListsBothAndNeedsBothConfirmed() = runTest {
        // A, B đều 0 đ. Sửa khoản thu 100.000 của A thành khoản chi 60.000 của B: cả hai ví đều âm.
        val start = FinanceData(wallets = listOf(Wallet("a", "A", 0, "cash"), Wallet("b", "B", 0, "cash")),
            txns = listOf(Txn(1, "Thu", "gift", "a", amount = 100_000, type = TxType.INCOME, day = 20261201)))
        val repo = EditFakeFinance(start)
        val vm = AddTxnViewModel(repo, TxType.EXPENSE, editId = 1)
        vm.onType(TxType.EXPENSE)
        vm.walletId = "b"
        vm.onAmount("60000")
        assertFalse(vm.save())
        val warning = vm.pendingEditDeficits!!
        assertEquals(listOf("a" to -100_000L, "b" to -60_000L), warning.map { it.wallet.id to it.balanceAfter })
        assertEquals(start, repo.data.value)

        // Xác nhận cũ không dùng được nếu số dư đã đổi (danh sách tính lại khác đi).
        repo.updateAndAwait { it.copy(wallets = it.wallets.map { w -> if (w.id == "b") w.copy(balance = 10_000) else w }) }
        assertFalse(vm.save(confirmedEdit = warning))
        val fresh = vm.pendingEditDeficits!!
        assertEquals(listOf("a" to -100_000L, "b" to -50_000L), fresh.map { it.wallet.id to it.balanceAfter })
        assertTrue(vm.save(confirmedEdit = fresh))
        assertEquals(listOf(-100_000L, -50_000L), repo.data.value.wallets.map { it.balance })
    }

    @Test fun onlyChangingNoteOfTransferFromNegativeWalletIsAllowed() = runTest {
        // Đã chuyển 100.000 rồi chi tiếp nên ví nguồn còn -10.000. Sửa ghi chú không đổi số dư nào.
        val start = FinanceData(wallets = listOf(Wallet("a", "A", 100_000, "bank"), Wallet("b", "B", 0, "cash")))
            .addTxn("Chuyển", 100_000, TxType.TRANSFER, "transfer", "a", "b", day = 20261201)
            .addTxn("Ăn", 10_000, TxType.EXPENSE, "food", "a", day = 20261202)
        val id = start.txns.last().id
        val repo = EditFakeFinance(start)
        val vm = AddTxnViewModel(repo, TxType.EXPENSE, editId = id)
        vm.note = "Chuyển tiết kiệm"
        assertTrue(vm.save())
        assertNull(vm.amountError)
        assertEquals("Chuyển tiết kiệm", repo.data.value.txn(id).title)
        assertEquals(listOf(-10_000L, 100_000L), repo.data.value.wallets.map { it.balance })

        // Nhưng chuyển nhiều hơn làm ví nguồn âm thêm thì vẫn bị chặn như khi thêm.
        val more = AddTxnViewModel(repo, TxType.EXPENSE, editId = id)
        more.onAmount("100001")
        assertFalse(more.save())
        assertEquals("Số dư ví không đủ", more.amountError)
        // Chuyển ít hơn thì ví nguồn bớt âm: cho phép.
        more.onAmount("50000")
        assertTrue(more.save())
        assertEquals(listOf(40_000L, 50_000L), repo.data.value.wallets.map { it.balance })
    }

    @Test fun editRefusedWhenTransactionChangedMeanwhile() = runTest {
        val repo = EditFakeFinance(data)
        val vm = AddTxnViewModel(repo, TxType.EXPENSE, editId = 1)
        repo.updateAndAwait { it.updateTxnDay(1, 20261101) }
        vm.onAmount("70000")
        assertFalse(vm.save())
        assertEquals("Giao dịch vừa thay đổi, vui lòng mở lại", vm.saveError)
        assertEquals(65_000L, repo.data.value.txn(1).amount)
    }

    @Test fun editOfDeletedTransactionIsMissing() = runTest {
        val vm = AddTxnViewModel(EditFakeFinance(data), TxType.EXPENSE, editId = 999)
        assertTrue(vm.missing)
        assertFalse(vm.save())
    }
}
