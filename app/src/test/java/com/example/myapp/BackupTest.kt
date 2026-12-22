package com.example.myapp

import com.example.myapp.data.BackupCodec
import com.example.myapp.data.BackupCounts
import com.example.myapp.data.BackupException
import com.example.myapp.data.BackupInfo
import com.example.myapp.data.BackupItem
import com.example.myapp.data.BackupPayload
import com.example.myapp.data.BackupRepository
import com.example.myapp.data.Budget
import com.example.myapp.data.backupCounts
import com.example.myapp.data.Category
import com.example.myapp.data.FinanceRepository
import com.example.myapp.data.Goal
import com.example.myapp.data.Group
import com.example.myapp.data.Member
import com.example.myapp.data.Session
import com.example.myapp.data.TxType
import com.example.myapp.data.Txn
import com.example.myapp.data.Wallet
import com.example.myapp.domain.FinanceData
import com.example.myapp.ui.viewmodel.BackupTask
import com.example.myapp.ui.viewmodel.BackupViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test

private val sample = FinanceData(
    wallets = listOf(
        Wallet("cash", "Tiền mặt", 1_500_000, "cash"),
        Wallet("w101", "Vietcombank", 9_000_000, "bank"),
    ),
    txns = listOf(
        Txn(103, "Chuyển ví", "transfer", "w101", "cash", 500_000, TxType.TRANSFER, 20261216),
        Txn(102, "Lương", "salary", "w101", null, 12_000_000, TxType.INCOME, 20261215),
        Txn(101, "Phở", "food", "cash", null, 50_000, TxType.EXPENSE, 20261214),
    ),
    budgets = listOf(Budget("food", 3_000_000), Budget("transport", 1_000_000)),
    goals = listOf(Goal("Du lịch", 20_000_000, 7_500_000), Goal("Laptop", 25_000_000, 0)),
    categories = listOf(
        Category("food", "Ăn uống", TxType.EXPENSE, "restaurant", 0xFFFF9800, 0),
        Category("salary", "Lương", TxType.INCOME, "work", 0xFF4CAF50, 1),
        Category("c/custom", "Có ký tự / lạ", TxType.EXPENSE, "category", 0xFF123456, 2),
    ),
)

private fun item(vararg fields: Pair<String, Any?>) = BackupItem(mapOf(*fields))

class BackupCodecTest {
    @Test fun roundTripKeepsEverythingInOrder() {
        assertEquals(sample, BackupCodec.decode(BackupCodec.encode(sample)))
    }

    @Test(expected = IllegalArgumentException::class)
    fun emptyBackupNeverReplacesWallets() { BackupCodec.decode(BackupPayload()) }

    @Test fun savingsSurviveBackupAfterLastEmptyWalletIsRemoved() {
        val d = FinanceData(wallets = listOf(Wallet("cash", "Ví", 100, "cash")))
            .addGoal("Học phí", 500)
            .deposit(0, "cash", 100)
            .deleteWallet("cash")
        assertTrue(d.wallets.isEmpty())
        assertEquals(d, BackupCodec.decode(BackupCodec.encode(d)))
    }

    @Test fun negativeWalletBalanceStillRoundTrips() {
        val d = sample.copy(wallets = sample.wallets.map { it.copy(balance = -50) })
        assertEquals(d, BackupCodec.decode(BackupCodec.encode(d)))
    }

    @Test fun sharedGroupsAreNotBackedUp() {
        val withGroup = sample.copy(groups = listOf(Group("g1", "Nhóm", listOf(Member("m1", "An")))))
        assertEquals(sample, BackupCodec.decode(BackupCodec.encode(withGroup)))
    }

    @Test fun orderComesFromPosNotFromArrivalOrder() {
        // Firestore trả tài liệu theo khóa, không theo thứ tự đã ghi.
        val p = BackupCodec.encode(sample)
        val shuffled = BackupPayload(
            p.wallets.reversed(), p.txns.reversed(), p.budgets.reversed(), p.goals.reversed(), p.categories.reversed(),
        )
        assertEquals(sample, BackupCodec.decode(shuffled))
    }

    @Test fun countsMatchPayload() {
        assertEquals(BackupCounts(2, 3, 2, 2, 3), BackupCodec.encode(sample).counts)
        assertEquals(12, BackupCodec.encode(sample).counts.total)
    }

    @Test fun firestoreNumbersAsInt_orLong_areAccepted() {
        // Firestore trả số nguyên dạng Long; test dùng Int để chắc chắn đọc được cả hai.
        val p = BackupPayload(
            wallets = listOf(item("pos" to 0, "id" to "cash", "name" to "Tiền mặt", "balance" to 100, "iconKey" to "cash")),
        )
        assertEquals(100L, BackupCodec.decode(p).wallets.single().balance)
    }

    @Test fun missingFieldIsRejected() {
        val p = BackupPayload(wallets = listOf(item("pos" to 0, "id" to "cash", "name" to "Tiền mặt", "iconKey" to "cash")))
        try {
            BackupCodec.decode(p)
            fail("phải báo thiếu trường balance")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("balance"))
        }
    }

    @Test fun wrongTypeIsRejected() {
        val p = BackupPayload(budgets = listOf(item("pos" to 0, "categoryId" to "food", "limit" to "nhiều")))
        try {
            BackupCodec.decode(p)
            fail("phải báo sai kiểu trường limit")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("limit"))
        }
    }

    @Test fun unknownTransactionTypeIsRejected() {
        val bad = BackupCodec.encode(sample).txns.first().fields + ("type" to "KHONG_CO")
        try {
            BackupCodec.decode(BackupPayload(txns = listOf(BackupItem(bad))))
            fail("phải từ chối loại giao dịch lạ")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("type"))
        }
    }

    @Test fun dayOutOfIntRangeIsRejected() {
        val bad = BackupCodec.encode(sample).txns.first().fields + ("day" to 99_999_999_999L)
        try {
            BackupCodec.decode(BackupPayload(txns = listOf(BackupItem(bad))))
            fail("phải từ chối ngày ngoài phạm vi Int")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("day"))
        }
    }
}

/** Dữ liệu hỏng trên máy không được đưa vào bản sao lưu. */
class BackupEncodeValidationTest {
    private fun rejects(data: FinanceData, mention: String) {
        try {
            BackupCodec.encode(data)
            fail("phải từ chối sao lưu ($mention)")
        } catch (e: IllegalArgumentException) {
            assertTrue("thông báo '${e.message}' phải nhắc tới '$mention'", e.message!!.contains(mention))
        }
        assertTrue(BackupCodec.problemOf(data)!!.contains(mention))
    }

    private fun withTxn(t: Txn) = sample.copy(txns = sample.txns + t)

    @Test fun validDataPasses() {
        assertNull(BackupCodec.problemOf(sample))
        BackupCodec.encode(sample)
    }

    @Test fun transferWithoutDestinationIsRejected() =
        rejects(withTxn(Txn(200, "x", "transfer", "cash", null, 1, TxType.TRANSFER, 20261216)), "thiếu ví đích")

    @Test fun transferToSameWalletIsRejected() =
        rejects(withTxn(Txn(200, "x", "transfer", "cash", "cash", 1, TxType.TRANSFER, 20261216)), "trùng nhau")

    @Test fun transferToMissingWalletIsRejected() =
        rejects(withTxn(Txn(200, "x", "transfer", "cash", "khong-co", 1, TxType.TRANSFER, 20261216)), "khong-co")

    @Test fun missingSourceWalletIsRejected() =
        rejects(withTxn(Txn(200, "x", "food", "da-xoa", null, 1, TxType.EXPENSE, 20261216)), "da-xoa")

    @Test fun invalidDayIsRejected() =
        rejects(withTxn(Txn(200, "x", "food", "cash", null, 1, TxType.EXPENSE, 20260230)), "ngày không hợp lệ")

    @Test fun duplicateIdsAreRejected() {
        rejects(withTxn(sample.txns.first()), "giao dịch bị trùng")
        rejects(sample.copy(wallets = sample.wallets + sample.wallets.first()), "ví bị trùng")
    }
}

class BackupValidationTest {
    private val base = BackupCodec.encode(sample)

    private fun rejects(payload: BackupPayload, mention: String) {
        try {
            BackupCodec.decode(payload)
            fail("phải từ chối bản sao lưu ($mention)")
        } catch (e: IllegalArgumentException) {
            assertTrue("thông báo '${e.message}' phải nhắc tới '$mention'", e.message!!.contains(mention))
        }
    }

    private fun BackupPayload.withTxns(f: (List<BackupItem>) -> List<BackupItem>) =
        BackupPayload(wallets, f(txns), budgets, goals, categories)

    private fun BackupItem.with(vararg changes: Pair<String, Any?>) = BackupItem(fields + changes)

    @Test fun invalidAmountsLimitsAndGoalsAreRejected() {
        for (amount in listOf(-50L, 0L, 1.5)) {
            rejects(base.withTxns { listOf(it.first().with("amount" to amount)) }, if (amount is Double) "amount" else "số tiền")
        }
        rejects(BackupPayload(base.wallets, budgets = listOf(base.budgets.first().with("limit" to -10))), "ngân sách")
        for (saved in listOf(-30, 20_000_001)) {
            rejects(BackupPayload(base.wallets, goals = listOf(base.goals.first().with("saved" to saved))), "mục tiêu")
        }
        rejects(base.withTxns { it + it.first() }, "pos")
        rejects(base.withTxns { listOf(it.first().with("categoryId" to "food")) }, "danh mục")
    }

    @Test fun validBackupStillPasses() {
        assertEquals(sample, BackupCodec.decode(base))
    }

    @Test fun duplicateWalletIdIsRejected() {
        val p = BackupPayload(base.wallets + base.wallets.first().with("pos" to 9), base.txns, base.budgets, base.goals, base.categories)
        rejects(p, "ví bị trùng")
    }

    @Test fun duplicateTransactionIdIsRejected() {
        rejects(base.withTxns { it + it.first().with("pos" to 9) }, "giao dịch bị trùng")
    }

    @Test fun duplicateBudgetCategoryIsRejected() {
        val p = BackupPayload(base.wallets, base.txns, base.budgets + base.budgets.first().with("pos" to 9), base.goals, base.categories)
        rejects(p, "ngân sách bị trùng")
    }

    @Test fun duplicateCategoryIdIsRejected() {
        val p = BackupPayload(base.wallets, base.txns, base.budgets, base.goals, base.categories + base.categories.first().with("pos" to 9))
        rejects(p, "danh mục bị trùng")
    }

    @Test fun transactionOnMissingWalletIsRejected() {
        rejects(base.withTxns { l -> l.map { if (it.fields["id"] == 101L) it.with("walletId" to "da-xoa") else it } }, "da-xoa")
    }

    @Test fun transferToMissingWalletIsRejected() {
        rejects(base.withTxns { l -> l.map { if (it.fields["id"] == 103L) it.with("toWalletId" to "khong-co") else it } }, "khong-co")
    }

    @Test fun transferWithoutDestinationWalletIsRejected() {
        val bad = base.withTxns { l -> l.map { if (it.fields["id"] == 103L) BackupItem(it.fields - "toWalletId") else it } }
        rejects(bad, "thiếu ví đích")
    }

    @Test fun transferToTheSameWalletIsRejected() {
        // 103 chuyển từ w101: đặt ví đích trùng ví nguồn.
        rejects(base.withTxns { l -> l.map { if (it.fields["id"] == 103L) it.with("toWalletId" to "w101") else it } }, "trùng nhau")
    }

    @Test fun invalidCalendarDaysAreRejected() {
        for (day in listOf(0, 31, 20261300, 20261232, 20260230, 20260431, 123)) {
            rejects(base.withTxns { l -> l.map { if (it.fields["id"] == 101L) it.with("day" to day) else it } }, "ngày không hợp lệ")
        }
    }

    @Test fun leapDayIsAccepted() {
        val p = base.withTxns { l -> l.map { if (it.fields["id"] == 101L) it.with("day" to 20240229) else it } }
        assertEquals(20240229, BackupCodec.decode(p).txns.first { it.id == 101L }.day)
    }
}

private class BackupFakeFinance(initial: FinanceData = sample) : FinanceRepository {
    override val data = MutableStateFlow(initial)
    var saveGate: CompletableDeferred<Unit>? = null
    var saveFails = false
    var updates = 0
    var awaitedUpdates = 0

    fun update(change: (FinanceData) -> FinanceData) {
        updates++
        data.update(change)
    }

    override suspend fun updateAndAwait(change: (FinanceData) -> FinanceData) {
        awaitedUpdates++
        val before = data.value
        data.update(change)
        saveGate?.await()
        if (saveFails) {
            data.value = before // như bản thật: hoàn lại dữ liệu cũ khi không lưu được
            throw java.io.IOException("đầy bộ nhớ")
        }
    }
    override suspend fun openUser(session: Session) = Unit
    override suspend fun closeUser() = Unit
}

private class BackupFakeRepo : BackupRepository {
    var stored: FinanceData? = null
    val saved = mutableMapOf<String, FinanceData>() // chỉ giữ bản mới nhất, như Firestore sau khi dọn bản cũ
    var lastRestoreId: String? = null
    var info: BackupInfo? = null
    var failWith: String? = null
    var gate: CompletableDeferred<Unit>? = null
    var backups = 0
    var restores = 0
    var lastReplacing: String? = null
    var failFirstLatest = false

    override suspend fun latest(): Result<BackupInfo?> {
        if (failFirstLatest) {
            failFirstLatest = false
            return Result.failure(BackupException("Không kết nối được máy chủ."))
        }
        return failWith?.let { Result.failure(BackupException(it)) } ?: Result.success(info)
    }

    override suspend fun backup(data: FinanceData, replacing: String?): Result<BackupInfo> {
        gate?.await()
        failWith?.let { return Result.failure(BackupException(it)) }
        lastReplacing = replacing
        if (replacing != info?.id) {
            return Result.failure(BackupException("Bản sao lưu trên đám mây đã thay đổi."))
        }
        backups++
        stored = data
        saved.clear()
        saved["b$backups"] = data
        val i = BackupInfo("b$backups", 1_000L * backups, BackupCodec.encode(data).counts)
        info = i
        return Result.success(i)
    }

    override suspend fun restore(backupId: String): Result<FinanceData> {
        failWith?.let { return Result.failure(BackupException(it)) }
        restores++
        lastRestoreId = backupId
        return saved[backupId]?.let { Result.success(it) }
            ?: Result.failure(BackupException("Bản sao lưu này không còn nữa."))
    }
}

/** Bấm "Sao lưu ngay" và đồng ý nếu được hỏi ghi đè. */
private fun BackupViewModel.backupConfirmed() {
    askBackup()
    confirmOverwrite()
}

@OptIn(ExperimentalCoroutinesApi::class)
class BackupViewModelTest {
    private fun model(finance: FinanceRepository, backup: BackupRepository) =
        BackupViewModel(finance, backup, Dispatchers.Main.immediate)

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @After fun tearDown() = Dispatchers.resetMain()

    @Test fun opensWithLatestBackupInfo() {
        val backup = BackupFakeRepo().apply { info = BackupInfo("b0", 5, BackupCounts(1, 2, 3, 4, 5)) }
        val vm = model(BackupFakeFinance(), backup)
        assertEquals("b0", vm.info?.id)
        assertTrue(vm.checked)
        assertNull(vm.task)
    }

    @Test fun corruptLocalDataIsNeverBackedUp() {
        val corrupt = sample.copy(
            txns = sample.txns + Txn(200, "x", "transfer", "cash", "cash", 1, TxType.TRANSFER, 20261216),
        )
        val backup = BackupFakeRepo() // chưa có bản sao lưu nào
        val vm = model(BackupFakeFinance(corrupt), backup)

        vm.askBackup()

        assertTrue(vm.error!!.contains("không hợp lệ"))
        assertTrue(vm.error!!.contains("trùng nhau"))
        assertEquals(0, backup.backups) // chưa gửi gì lên cloud
        assertFalse(vm.confirmingOverwrite)
        assertNull(vm.task)
    }

    @Test fun corruptLocalDataNeverReplacesAnExistingBackup() {
        val corrupt = sample.copy(
            txns = sample.txns + Txn(200, "x", "transfer", "cash", null, 1, TxType.TRANSFER, 20261216),
        )
        val backup = BackupFakeRepo().apply { info = BackupInfo("tot", 5, sample.backupCounts()) }
        val vm = model(BackupFakeFinance(corrupt), backup)
        vm.askBackup()
        assertTrue(vm.error!!.contains("thiếu ví đích"))
        assertFalse(vm.confirmingOverwrite) // không đến cả bước hỏi ghi đè
        assertEquals(0, backup.backups)
        assertEquals("tot", backup.info?.id)
    }

    @Test fun noBackupYetIsNotAnError() {
        val vm = model(BackupFakeFinance(), BackupFakeRepo())
        assertNull(vm.info)
        assertTrue(vm.checked)
        assertNull(vm.error)
    }

    @Test fun backupNowSendsCurrentData() {
        val finance = BackupFakeFinance()
        val backup = BackupFakeRepo()
        val vm = model(finance, backup)
        vm.backupConfirmed()
        assertEquals(sample, backup.stored)
        assertNotNull(vm.info)
        assertNotNull(vm.message)
        assertNull(vm.error)
        assertNull(vm.task)
    }

    @Test fun backupFailureShowsMessageAndKeepsOldInfo() {
        val backup = BackupFakeRepo().apply { info = BackupInfo("old", 5, BackupCounts()) }
        val vm = model(BackupFakeFinance(), backup)
        backup.failWith = "Không kết nối được máy chủ."
        vm.backupConfirmed()
        assertEquals("Không kết nối được máy chủ.", vm.error)
        assertEquals("old", vm.info?.id)
        assertNull(vm.message)
        assertNull(vm.task)
    }

    @Test fun restoreNeedsConfirmationAndABackup() {
        val finance = BackupFakeFinance()
        val backup = BackupFakeRepo()
        val vm = model(finance, backup)
        vm.askRestore() // chưa có bản sao lưu
        assertFalse(vm.confirmingRestore)

        vm.backupConfirmed()
        finance.update { it.copy(wallets = emptyList()) }
        vm.askRestore()
        assertTrue(vm.confirmingRestore)
        assertEquals(0, backup.restores) // chưa xác nhận thì chưa đọc cloud, chưa ghi đè gì

        vm.cancelRestore()
        assertFalse(vm.confirmingRestore)
        assertTrue(finance.data.value.wallets.isEmpty())
    }

    @Test fun confirmedRestoreReplacesLocalDataButKeepsGroups() {
        val finance = BackupFakeFinance()
        val backup = BackupFakeRepo()
        val vm = model(finance, backup)
        vm.backupConfirmed()

        val group = Group("g1", "Nhóm", listOf(Member("m1", "An")))
        finance.update { FinanceData(groups = listOf(group)) } // máy bị mất dữ liệu cá nhân
        vm.askRestore()
        vm.confirmRestore()

        // Bộ đếm id được nâng lên bằng id lớn nhất của dữ liệu khôi phục (103).
        assertEquals(sample.copy(groups = listOf(group), lastId = 103), finance.data.value)
        assertNotNull(vm.message)
        assertNull(vm.error)
    }

    @Test fun restoresExactlyTheBackupTheUserConfirmed() {
        val finance = BackupFakeFinance()
        val backup = BackupFakeRepo()
        val vm = model(finance, backup)
        vm.backupConfirmed() // b1 = sample
        vm.askRestore()
        assertEquals("b1", vm.restoreTarget?.id)

        // Giữa lúc hộp thoại đang mở, thiết bị khác sao lưu bản mới hơn.
        val newer = sample.copy(wallets = listOf(Wallet("cash", "Khác", 1, "cash")), txns = emptyList())
        runBlocking { backup.backup(newer, replacing = "b1") }

        vm.confirmRestore()

        assertEquals("b1", backup.lastRestoreId) // không tự nhảy sang b2
        // b1 đã bị thay thế nên không còn: báo lỗi, không ghi gì, và cập nhật lại bản mới nhất.
        assertEquals("Bản sao lưu này không còn nữa.", vm.error)
        assertEquals(sample, finance.data.value)
        assertEquals("b2", vm.info?.id)
    }

    @Test fun restoredDataRaisesTheIdCounterSoLargestDeletedIdIsNotReused() {
        // Bản sao lưu từ máy khác có giao dịch id rất lớn, bộ đếm của máy này còn thấp.
        val bigId = 1_900_000_000_000L
        val remote = sample.copy(txns = sample.txns + Txn(bigId, "x", "salary", "cash", amount = 1,
            type = TxType.INCOME, day = 20261216))
        val finance = BackupFakeFinance()
        val backup = BackupFakeRepo().apply {
            info = BackupInfo("b0", 5, BackupCodec.encode(remote).counts)
            saved["b0"] = remote
        }
        val vm = model(finance, backup)
        vm.askRestore()
        vm.confirmRestore()
        assertEquals(bigId, finance.data.value.lastId)
        val afterDelete = finance.data.value.let { it.deleteTxn(it.txns.first { t -> t.id == bigId }) }
        val added = afterDelete.addTxn("mới", 1, TxType.INCOME, "salary", "cash", day = 20261216).txns.first()
        assertEquals(bigId + 1, added.id)
    }

    @Test fun recurringPeriodsPostedDuringRestoreNeverReuseIdsOfThisDevice() {
        // Máy đã cấp id tới 200; bản sao lưu chỉ có id lớn nhất 101 và có giao dịch lặp đến hạn.
        val today = com.example.myapp.domain.FinanceDate.today()
        val remote = sample.copy(
            txns = sample.txns.map { if (it.id == 101L) it.copy(nextRepeatDay = today) else it },
        )
        assertEquals(103L, remote.highestId)
        val finance = BackupFakeFinance()
        finance.update { it.copy(lastId = 200) }
        val backup = BackupFakeRepo().apply {
            info = BackupInfo("b0", 5, BackupCodec.encode(remote).counts)
            saved["b0"] = remote
        }
        val vm = model(finance, backup)
        vm.askRestore()
        vm.confirmRestore()

        assertNull(vm.error)
        val data = finance.data.value
        val posted = data.txns.filter { t -> remote.txns.none { it.id == t.id } }
        assertEquals(1, posted.size)
        assertEquals(201L, posted.single().id) // lớn hơn bộ đếm 200 của máy, không phải 104
        assertEquals(201L, data.lastId)
        assertEquals(data.txns.size, data.txns.map { it.id }.toSet().size)
    }

    @Test fun restoreKeepsTheLargerOfDeviceAndBackupCounters() {
        val finance = BackupFakeFinance()
        val backup = BackupFakeRepo()
        val vm = model(finance, backup)
        vm.backupConfirmed() // b1 = sample, id lớn nhất 103
        finance.update { it.copy(lastId = 5_000) }
        vm.askRestore()
        vm.confirmRestore()
        assertEquals(5_000L, finance.data.value.lastId) // không bị hạ xuống 103

        finance.update { it.copy(lastId = 7) }
        vm.askRestore()
        vm.confirmRestore()
        assertEquals(103L, finance.data.value.lastId) // máy thấp hơn thì lấy id lớn nhất của dữ liệu khôi phục
    }

    @Test fun restoreUsesTheConfirmedIdWhenItStillExists() {
        val finance = BackupFakeFinance()
        val backup = BackupFakeRepo()
        val vm = model(finance, backup)
        vm.backupConfirmed()
        finance.update { it.copy(txns = emptyList()) }
        vm.askRestore()
        vm.confirmRestore()
        assertEquals("b1", backup.lastRestoreId)
        assertEquals(sample.txns, finance.data.value.txns)
        assertFalse(vm.confirmingRestore)
    }

    // ---- Xác nhận trước khi ghi đè bản sao lưu ----

    private val freshInstall = FinanceData(
        wallets = listOf(Wallet("cash", "Tiền mặt", 0, "cash")),
        categories = sample.categories,
    )

    @Test fun firstBackupNeedsNoConfirmation() {
        val backup = BackupFakeRepo()
        val vm = model(BackupFakeFinance(), backup)
        vm.askBackup()
        assertFalse(vm.confirmingOverwrite)
        assertEquals(1, backup.backups)
        assertNull(backup.lastReplacing)
    }

    @Test fun existingBackupIsNotOverwrittenUntilConfirmed() {
        val backup = BackupFakeRepo().apply { info = BackupInfo("b0", 5, sample.backupCounts()) }
        val vm = model(BackupFakeFinance(), backup)

        vm.askBackup()
        assertTrue(vm.confirmingOverwrite)
        assertEquals(0, backup.backups) // chưa ghi gì lên cloud

        vm.cancelOverwrite()
        assertFalse(vm.confirmingOverwrite)
        assertEquals(0, backup.backups)

        vm.askBackup()
        vm.confirmOverwrite()
        assertEquals(1, backup.backups)
        assertEquals("b0", backup.lastReplacing) // thay đúng bản đã được xác nhận
    }

    @Test fun freshInstallIsFlaggedAsLosingData() {
        // Cài lại app: máy chỉ có dữ liệu mặc định, cloud có bản sao lưu đầy đủ.
        val backup = BackupFakeRepo().apply { info = BackupInfo("b0", 5, sample.backupCounts()) }
        val vm = model(BackupFakeFinance(freshInstall), backup)
        vm.askBackup()
        assertTrue(vm.confirmingOverwrite)
        assertTrue(vm.overwriteLosesData)
        assertEquals(0, backup.backups)
    }

    @Test fun normalBackupIsNotFlaggedAsLosingData() {
        val backup = BackupFakeRepo().apply { info = BackupInfo("b0", 5, freshInstall.backupCounts()) }
        val vm = model(BackupFakeFinance(sample), backup)
        vm.askBackup()
        assertTrue(vm.confirmingOverwrite)
        assertFalse(vm.overwriteLosesData)
    }

    @Test fun unknownCloudStateIsCheckedBeforeBackingUp() {
        val backup = BackupFakeRepo().apply {
            info = BackupInfo("b0", 5, sample.backupCounts())
            failFirstLatest = true // mở màn lúc mất mạng
        }
        val vm = model(BackupFakeFinance(freshInstall), backup)
        assertFalse(vm.checked)

        vm.askBackup() // kiểm tra lại, thấy có bản sao lưu, nên phải hỏi chứ không ghi đè luôn
        assertTrue(vm.checked)
        assertTrue(vm.confirmingOverwrite)
        assertEquals(0, backup.backups)
    }

    @Test fun backupIsRefusedWhenCloudStillCannotBeChecked() {
        val backup = BackupFakeRepo().apply { failWith = "Không kết nối được máy chủ." }
        val vm = model(BackupFakeFinance(), backup)
        vm.askBackup()
        assertEquals("Không kết nối được máy chủ.", vm.error)
        assertFalse(vm.confirmingOverwrite)
        assertEquals(0, backup.backups)
    }

    @Test fun backupIsRejectedIfAnotherDeviceBackedUpMeanwhile() {
        val backup = BackupFakeRepo().apply { info = BackupInfo("b0", 5, sample.backupCounts()) }
        val vm = model(BackupFakeFinance(freshInstall), backup)
        vm.askBackup()
        backup.info = BackupInfo("b-khac", 9, sample.backupCounts()) // thiết bị khác vừa sao lưu

        vm.confirmOverwrite()

        assertEquals("Bản sao lưu trên đám mây đã thay đổi.", vm.error)
        assertEquals(0, backup.backups)
        assertEquals("b-khac", vm.info?.id) // hiển thị lại bản hiện có
    }

    @Test fun successIsReportedOnlyAfterRoomHasSaved() {
        val finance = BackupFakeFinance()
        val backup = BackupFakeRepo()
        val vm = model(finance, backup)
        vm.backupConfirmed()
        finance.update { it.copy(txns = emptyList()) }

        finance.saveGate = CompletableDeferred() // Room chưa lưu xong
        vm.askRestore()
        vm.confirmRestore()

        assertEquals(BackupTask.Restore, vm.task)
        assertNull(vm.message) // chưa được báo thành công
        assertEquals(1, finance.awaitedUpdates)

        finance.saveGate!!.complete(Unit)
        assertNull(vm.task)
        assertNotNull(vm.message)
        assertNull(vm.error)
        assertEquals(sample.txns, finance.data.value.txns)
    }

    @Test fun roomSaveFailureIsNotReportedAsSuccess() {
        val finance = BackupFakeFinance()
        val backup = BackupFakeRepo()
        val vm = model(finance, backup)
        vm.backupConfirmed()
        finance.update { it.copy(txns = emptyList()) }
        finance.saveFails = true

        vm.askRestore()
        vm.confirmRestore()

        assertNull(vm.message)
        assertTrue(vm.error!!.contains("Không lưu được"))
        assertTrue(finance.data.value.txns.isEmpty()) // dữ liệu cũ được giữ nguyên
        assertNull(vm.task)
    }

    @Test fun confirmWithoutAskingDoesNothing() {
        val backup = BackupFakeRepo()
        val vm = model(BackupFakeFinance(), backup)
        vm.confirmRestore()
        assertEquals(0, backup.restores)
    }

    @Test fun failedRestoreLeavesLocalDataUntouched() {
        val finance = BackupFakeFinance()
        val backup = BackupFakeRepo()
        val vm = model(finance, backup)
        vm.backupConfirmed()
        finance.update { it.copy(txns = emptyList()) }
        backup.failWith = "Bản sao lưu không đầy đủ (txns: 1/3)."

        vm.askRestore()
        vm.confirmRestore()

        assertEquals("Bản sao lưu không đầy đủ (txns: 1/3).", vm.error)
        assertTrue(finance.data.value.txns.isEmpty())
    }

    @Test fun onlyOneTaskAtATime() {
        val backup = BackupFakeRepo().apply { gate = CompletableDeferred() }
        val vm = model(BackupFakeFinance(), backup)
        vm.backupConfirmed()
        assertEquals(BackupTask.Backup, vm.task)

        vm.backupConfirmed() // bị bỏ qua vì đang chạy
        vm.askRestore()
        assertFalse(vm.confirmingRestore)

        backup.gate!!.complete(Unit)
        assertNull(vm.task)
        assertEquals(1, backup.backups)
    }
}
