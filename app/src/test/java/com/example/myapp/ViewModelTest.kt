package com.example.myapp

import com.example.myapp.data.AuthRepository
import com.example.myapp.data.FinanceRepository
import com.example.myapp.data.SampleData
import com.example.myapp.data.Session
import com.example.myapp.data.TxType
import com.example.myapp.data.Wallet
import com.example.myapp.data.db.DataDatabase
import com.example.myapp.domain.FinanceData
import com.example.myapp.domain.postDueTransactions
import com.example.myapp.domain.postDueWithNotice
import com.example.myapp.ui.viewmodel.AddTxnViewModel
import com.example.myapp.ui.viewmodel.AppViewModel
import com.example.myapp.ui.viewmodel.FinanceWriteViewModel
import com.example.myapp.data.Settings
import com.example.myapp.ui.viewmodel.TransactionsViewModel
import com.example.myapp.ui.viewmodel.WalletDetailViewModel
import com.example.myapp.ui.viewmodel.LoginViewModel
import com.example.myapp.ui.viewmodel.RegisterViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import com.example.myapp.domain.ReportPeriod
import com.example.myapp.ui.viewmodel.ReportViewModel
import com.example.myapp.ui.viewmodel.PlanViewModel
import com.example.myapp.ui.viewmodel.JoinGroupViewModel
import com.example.myapp.data.SharedGroupRepository
import com.example.myapp.data.SharedGroupsState
import com.example.myapp.ui.viewmodel.GroupsViewModel
import kotlinx.coroutines.flow.flowOf
import com.example.myapp.data.GroupInvite
import com.example.myapp.data.GroupInviteRepository
import com.example.myapp.data.InviteCode
import com.example.myapp.data.InviteInbox
import com.example.myapp.ui.viewmodel.OnlineDetailState
import com.example.myapp.ui.viewmodel.OnlineGroupDetailViewModel
import com.example.myapp.data.SharedGroup
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.runCurrent

private open class FakeFinance : FinanceRepository {
    override val data = MutableStateFlow(SampleData)
    override suspend fun updateAndAwait(change: (FinanceData) -> FinanceData) = data.update(change)
    override suspend fun openUser(session: Session) = Unit
    override suspend fun closeUser() = Unit
}

private class DetailGroups : SharedGroupRepository {
    val state = MutableStateFlow<SharedGroupsState>(
        SharedGroupsState.Loading
    )

    var calls = 0

    override fun observeMyGroups(): MutableStateFlow<SharedGroupsState> {
        calls++
        return state
    }

    override suspend fun createGroup(
        name: String
    ): String? = null
}

private class FakeInvites : GroupInviteRepository {
    var requests = 0

    var lastCode = ""

    var reject = false

    var gate:
            kotlinx.coroutines.CompletableDeferred<Unit>? = null

    override fun observeInbox() =
        flowOf(InviteInbox("owner"))

    override suspend fun issue(
        groupId: String
    ) = "ABC123"

    override suspend fun request(
        code: String
    ) {
        requests++

        lastCode = code

        gate?.await()

        require(!reject) {
            "Mã đã dùng"
        }
    }

    override suspend fun decide(
        invite: GroupInvite,
        approve: Boolean
    ) = Unit
}

private class FakeAuth : AuthRepository {
    override val session = MutableStateFlow<Session?>(null)
    override suspend fun register(name: String, email: String, pass: String): String? = null
    override suspend fun login(email: String, pass: String): String? =
        if (pass == "matkhau123") null else "Email hoặc mật khẩu không đúng"
    override suspend fun resetPassword(email: String): String? = null
    override suspend fun logout() = Unit
}

private class FakeSharedGroupRepository :
    SharedGroupRepository {
    var createCount = 0

    var lastCreatedName = ""

    var createError: String? = null

    override fun observeMyGroups() =
        flowOf<SharedGroupsState>(
            SharedGroupsState.Success(emptyList())
        )

    override suspend fun createGroup(
        name: String
    ): String? {
        createCount++

        lastCreatedName = name

        return createError
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ViewModelTest {
    @Test fun deletionRequiresServerAcknowledgmentAndSameAccountBeforeLocalErase() = runTest {
        val auth = FakeAuth()
        auth.session.value = Session("first", "An", "an@example.com")
        var erased = false
        var called = 0
        val removal = object : com.example.myapp.data.AccountRemoval {
            override suspend fun request(uid: String, password: String) {
                called++
                if (called == 1) throw java.io.IOException()
            }
            override suspend fun eraseLocal(uid: String): Boolean {
                erased = true
                return true
            }
        }
        val store = androidx.datastore.preferences.core.PreferenceDataStoreFactory.create(scope = backgroundScope) {
            error("Không đọc cài đặt khi yêu cầu xóa")
        }
        val vm = com.example.myapp.ui.viewmodel.AccountViewModel(
            FakeFinance(), auth, com.example.myapp.data.SettingsRepository(store), removal,
        )
        vm.requestDeletion("test")
        assertFalse(vm.deletionSent)
        vm.eraseLocal { error("Không được xóa khi chưa nhận yêu cầu") }
        assertFalse(erased)
        vm.requestDeletion("test")
        vm.requestDeletion("test")
        assertTrue(vm.deletionSent)
        assertEquals(2, called)
        auth.session.value = Session("second", "B", "b@example.com")
        vm.eraseLocal { error("Không được xóa nhầm tài khoản") }
        assertFalse(erased)
    }

    @Test fun walletMonthOnlyCountsCurrentMonthAndBothTransferDirections() {
        val repo = FakeFinance()
        val vm = WalletDetailViewModel(repo, "cash", false)
        val d = repo.data.value.copy(txns = listOf(
            com.example.myapp.data.Txn(1, "Thu", "salary", "cash", null, 20, TxType.INCOME, 20250131),
            com.example.myapp.data.Txn(2, "Đến", "transfer", "other", "cash", 50, TxType.TRANSFER, 20250201),
            com.example.myapp.data.Txn(3, "Đi", "transfer", "cash", "other", 12, TxType.TRANSFER, 20250202),
        ))
        assertEquals(WalletDetailViewModel.Month(50, 12, 2), vm.month(d, 20250210))
    }

    @Test fun rejectsWholeKeyOrPasteWhenAmountTooLong() = runTest {
        val repo = FakeFinance()
        val form = AddTxnViewModel(repo, TxType.INCOME)
        form.onAmount("1234567890")
        form.onAmount(com.example.myapp.ui.padInput(form.amount, "000"))
        assertEquals("1234567890", form.amount)
        assertFalse(form.save())
        val move = com.example.myapp.ui.viewmodel.WalletMoveViewModel(repo, "cash", false)
        repeat(10) { move.key("1") }
        move.key("000")
        assertEquals(1111111111L, move.amount)
        assertEquals(com.example.myapp.ui.viewmodel.AMOUNT_LIMIT_MESSAGE, move.error(repo.data.value))
        val wallet = com.example.myapp.ui.viewmodel.AddWalletViewModel(repo)
        wallet.name = "Ví"
        wallet.onBalanceText("1000000000000")
        assertFalse(wallet.save())
        wallet.onBalanceText("1000")
        assertTrue(wallet.save())
    }

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @After fun tearDown() = Dispatchers.resetMain()

    @Test fun planStartsOnRequestedSectionAndKeepsManualSelection() {
        val repo = FakeFinance()
        assertEquals(0, PlanViewModel(repo).segment)
        val savings = PlanViewModel(repo, showGoals = true)
        assertEquals(1, savings.segment)
        savings.segment = 0
        assertEquals(0, savings.segment)
    }

    @Test fun shortcutsResetFiltersAndOnlySearchRequestsFocusOnce() {
        val repo = FakeFinance()
        val vm = TransactionsViewModel(repo)
        vm.filter = 2
        vm.query = "Không có kết quả"
        vm.showAll()
        assertEquals(repo.data.value.recentFirst, vm.visible(repo.data.value))
        assertFalse(vm.consumeSearchRequest())
        vm.filter = 4
        vm.query = "Từ khóa cũ"
        vm.showAll(search = true)
        assertEquals(0, vm.filter)
        assertEquals("", vm.query)
        assertTrue(vm.consumeSearchRequest())
        assertFalse(vm.consumeSearchRequest())
    }

    @Test fun failedTransactionKeepsFormAndRetrySavesExactlyOnce() = runTest {
        val gate = CompletableDeferred<Unit>()
        val repo = object : FakeFinance() {
            var attempts = 0
            override suspend fun updateAndAwait(change: (FinanceData) -> FinanceData) {
                attempts++
                gate.await()
                if (attempts == 1) throw java.io.IOException("đầy bộ nhớ")
                super.updateAndAwait(change)
            }
        }
        repo.data.value = com.example.myapp.data.createInitialData()
        val form = AddTxnViewModel(repo, TxType.INCOME)
        val writes = FinanceWriteViewModel()
        form.onAmount("100000")
        form.note = "Lương"
        var closed = false
        fun submit() = writes.submit { if (form.save()) closed = true }
        submit()
        submit()
        assertTrue(writes.saving)
        assertEquals(1, repo.attempts)
        assertFalse(closed)
        gate.complete(Unit)
        assertFalse(writes.saving)
        assertTrue(writes.error != null)
        assertFalse(closed)
        assertEquals("100000", form.amount)
        assertEquals("Lương", form.note)
        assertEquals(0L, repo.data.value.totalBalance)
        writes.dismissError()
        submit()
        assertTrue(closed)
        assertNull(writes.error)
        assertEquals(100_000L, repo.data.value.totalBalance)
        assertEquals("Lương", repo.data.value.txns.single().title)
    }

    @Test fun startupDoesNotShowEmptyAccountWhenDatabaseCannotOpen() {
        val auth = FakeAuth().apply { session.value = Session("uid", "An", "an@example.com") }
        val repo = object : FakeFinance() {
            var failOpen = true
            override suspend fun openUser(session: Session) {
                if (failOpen) throw IllegalStateException("Migration failed")
            }
        }
        val vm = AppViewModel(auth, repo, flowOf(Settings()))
        assertFalse(vm.ready)
        assertTrue(vm.openFailed)
        repo.failOpen = false
        vm.retryOpen()
        assertTrue(vm.ready)
        assertFalse(vm.openFailed)
    }

    @Test fun appReportsRecurringExpenseThatOverdrawsAWallet() = kotlinx.coroutines.runBlocking {
        val today = com.example.myapp.domain.FinanceDate.today()
        val repo = FakeFinance()
        repo.data.value = FinanceData(
            wallets = listOf(Wallet("cash", "Tiền mặt", 10_000, "cash")),
            txns = listOf(com.example.myapp.data.Txn(1, "Tiền nhà", "bills", "cash", amount = 50_000,
                type = TxType.EXPENSE, day = 20240115, nextRepeatDay = today)),
        )
        val vm = AppViewModel(FakeAuth(), repo, flowOf(Settings()))
        val job = launch { vm.observeSchedules(today) }
        kotlinx.coroutines.withTimeout(5_000) { while (vm.scheduleNotice == null) kotlinx.coroutines.delay(10) }
        job.cancel()
        val notice = checkNotNull(vm.scheduleNotice)
        assertEquals(listOf("Tiền nhà" to -40_000L), notice.overdrafts.map { it.txn.title to it.wallet.balance })
        assertEquals(-40_000L, repo.data.value.totalBalance)
        vm.dismissScheduleNotice()
        assertNull(vm.scheduleNotice)
    }

    @Test fun walletDeletionRechecksBalanceBeforeConfirming() = runTest {
        val repo = FakeFinance()
        repo.data.value = FinanceData(wallets = listOf(Wallet("cash", "Tiền mặt", 80_000, "cash")))
            .addGoal("Du lịch", 200_000)
            .deposit(0, "cash", 80_000)
        val vm = WalletDetailViewModel(repo, "cash", openSettings = false)
        vm.deleting = true
        assertTrue(vm.canDelete(repo.data.value))

        repo.updateAndAwait { it.withdrawGoal(0, "cash", 80_000) }
        val changed = repo.data.value
        assertFalse(vm.canDelete(changed))
        assertFalse(vm.delete())
        assertTrue(vm.deleting)
        assertEquals(changed, repo.data.value)

        repo.updateAndAwait { it.deposit(0, "cash", 80_000) }
        assertTrue(vm.delete())
        assertFalse(vm.deleting)
        assertFalse(vm.canDelete(repo.data.value))
        assertTrue(repo.data.value.wallets.isEmpty())
        assertEquals(80_000L, repo.data.value.totalAssets)
    }

    @Test fun cancellingKeepsIncomeAndConfirmingAllowsNegativeBalanceAndStopsRepeat() = runTest {
        val repo = FakeFinance()
        val initial = FinanceData(wallets = listOf(Wallet("cash", "Tiền mặt", 0, "cash")))
            .addTxn("Lương", 100_000, TxType.INCOME, "salary", "cash", recurring = true)
            .addTxn("Ăn trưa", 80_000, TxType.EXPENSE, "food", "cash")
        repo.data.value = initial
        val vm = TransactionsViewModel(repo)
        val income = initial.txns.last()
        vm.requestDelete(income)
        val preview = initial.previewDeletion(vm.deleteId!!)!!
        assertEquals(-80_000L, preview.deficitWallet!!.balance)
        vm.cancelDelete()
        assertNull(vm.deleteId)
        assertEquals(initial, repo.data.value)

        vm.requestDelete(income)
        vm.confirmDelete(preview)
        assertNull(vm.deleteId)
        assertEquals(-80_000L, repo.data.value.totalBalance)
        assertEquals(listOf(initial.txns.first()), repo.data.value.txns)
    }

    @Test fun staleConfirmationCannotSilentlyOverdrawTheWallet() = runTest {
        val repo = FakeFinance()
        val initial = FinanceData(wallets = listOf(Wallet("cash", "Tiền mặt", 0, "cash")))
            .addTxn("Lương", 100_000, TxType.INCOME, "salary", "cash")
        repo.data.value = initial
        val vm = TransactionsViewModel(repo)
        vm.requestDelete(initial.txns.single())
        val shown = initial.previewDeletion(vm.deleteId!!)!!
        assertNull(shown.deficitWallet)
        repo.updateAndAwait { it.addTxn("Đi lại", 30_000, TxType.EXPENSE, "transport", "cash") }
        vm.confirmDelete(shown)
        assertEquals(70_000L, repo.data.value.totalBalance)
        val updated = repo.data.value.previewDeletion(vm.deleteId!!)!!
        assertEquals(-30_000L, updated.deficitWallet!!.balance)
        vm.confirmDelete(updated)
        assertEquals(-30_000L, repo.data.value.totalBalance)
    }

    @Test fun recurringSwitchCreatesScheduleAndCanBeStopped() = runTest {
        val repo = FakeFinance()
        val vm = AddTxnViewModel(repo, TxType.INCOME)
        vm.recurring = true
        vm.onAmount("120000")
        assertTrue(vm.save())
        val history = com.example.myapp.ui.viewmodel.TransactionsViewModel(repo)
        history.filter = 4
        val scheduled = history.visible(repo.data.value).single()
        assertTrue(scheduled.nextRepeatDay!! > scheduled.day)
        history.stopSchedule(scheduled)
        assertTrue(history.visible(repo.data.value).isEmpty())
        assertEquals(scheduled.id, repo.data.value.txns.first().id)
    }

    @Test fun addTxnRejectsEmptyAmount() = runTest {
        val repo = FakeFinance()
        val vm = AddTxnViewModel(repo, TxType.EXPENSE)
        assertFalse(vm.save())
        assertEquals("Số tiền phải lớn hơn 0", vm.amountError)
        assertEquals(SampleData, repo.data.value)
    }

    @Test fun addTxnSavesThroughRepository() = runTest {
        val repo = FakeFinance()
        val vm = AddTxnViewModel(repo, TxType.EXPENSE)
        vm.onAmount("45.000đ")
        assertTrue(vm.save())
        val saved = repo.data.value.txns.first()
        assertEquals(45_000L, saved.amount)
        assertEquals("Ăn uống", saved.title)
    }

    @Test fun registerLiveChecksFollowInput() {
        val vm = RegisterViewModel(FakeAuth())
        assertFalse(vm.nameOk); assertFalse(vm.emailOk); assertFalse(vm.confirmOk)
        assertEquals(listOf(false, false, false), vm.passwordRules)
        vm.name = "An"; vm.onEmail("an@gmail.com"); vm.password = "abcdefg1"
        assertTrue(vm.nameOk); assertTrue(vm.emailOk)
        assertEquals(listOf(true, true, true), vm.passwordRules)
        vm.confirm = "abcdefg"; assertFalse(vm.confirmOk)
        vm.confirm = "abcdefg1"; assertTrue(vm.confirmOk)
        vm.password = "12345678"; assertEquals(listOf(true, false, true), vm.passwordRules)
    }

    @Test fun loginShowsErrorAndSucceeds() {
        val vm = LoginViewModel(FakeAuth())
        var done = false
        vm.email = "a@example.com"
        vm.onPassword("sai")
        vm.login { done = true }
        assertEquals("Email hoặc mật khẩu không đúng", vm.passwordError)
        assertFalse(done)
        vm.onPassword("matkhau123")
        vm.login { done = true }
        assertNull(vm.passwordError)
        assertTrue(done)
    }

    @Test
    fun zeroBalanceExpenseRequiresConfirmationAndCancelKeepsForm() = runTest {
        val repo = FakeFinance()
        val initial = com.example.myapp.data.createInitialData()
        repo.data.value = initial
        val vm = AddTxnViewModel(repo, TxType.EXPENSE)
        vm.note = "Ăn sáng"
        vm.onAmount("25000")

        assertFalse(vm.save())
        assertNull(vm.amountError)
        val shown = checkNotNull(vm.pendingDeficit)
        assertEquals("cash", shown.wallet.id)
        assertEquals(-25_000L, shown.balanceAfter)
        assertEquals(initial, repo.data.value)

        vm.cancelDeficit()
        assertNull(vm.pendingDeficit)
        assertFalse(vm.save(shown))
        assertEquals(initial, repo.data.value)
        assertEquals("25000", vm.amount)
        assertEquals("Ăn sáng", vm.note)

        assertFalse(vm.save())
        val confirmed = checkNotNull(vm.pendingDeficit)
        assertTrue(vm.save(confirmed))
        assertNull(vm.pendingDeficit)
        assertFalse(vm.save(confirmed))
        assertEquals(-25_000L, repo.data.value.totalBalance)
        assertEquals("Ăn sáng", repo.data.value.txns.single().title)
    }

    @Test fun expenseChecksOnlyTheChosenWalletAndWarnsAgainWhenAlreadyNegative() = runTest {
        val repo = FakeFinance()
        repo.data.value = FinanceData(wallets = listOf(
            Wallet("other", "Ngân hàng", 100_000, "bank"),
            Wallet("cash", "Tiền mặt", 10_000, "cash"),
        ))
        val vm = AddTxnViewModel(repo, TxType.EXPENSE)
        vm.walletId = "cash"
        vm.onAmount("15000")
        assertFalse(vm.save())
        val first = checkNotNull(vm.pendingDeficit)
        assertEquals(-5_000L, first.balanceAfter)
        assertTrue(vm.save(first))
        assertFalse(vm.save())
        val second = checkNotNull(vm.pendingDeficit)
        assertEquals(-20_000L, second.balanceAfter)
        assertTrue(vm.save(second))
        assertEquals(listOf(100_000L, -20_000L), repo.data.value.wallets.map { it.balance })
    }

    @Test fun spendingExactBalanceNeedsNoConfirmation() = runTest {
        val repo = FakeFinance()
        repo.data.value = FinanceData(wallets = listOf(Wallet("cash", "Tiền mặt", 10_000, "cash")))
        val vm = AddTxnViewModel(repo, TxType.EXPENSE)
        vm.onAmount("10000")
        assertTrue(vm.save())
        assertNull(vm.pendingDeficit)
        assertEquals(0L, repo.data.value.totalBalance)
    }

    @Test fun recurringExpenseKeepsPostingWhenShortAndIsReported() = runTest {
        // Cùng quy tắc với thêm tay: kỳ sau vẫn ghi khi ví thiếu tiền, và người dùng được báo.
        val repo = FakeFinance()
        repo.data.value = com.example.myapp.data.createInitialData()
        val vm = AddTxnViewModel(repo, TxType.EXPENSE)
        vm.recurring = true
        vm.onAmount("50000")
        assertFalse(vm.save())
        assertTrue(vm.save(checkNotNull(vm.pendingDeficit)))
        val saved = repo.data.value
        val original = saved.txns.single()
        // Giả lập kỳ tới đã đến hạn hôm nay.
        val today = com.example.myapp.domain.FinanceDate.today()
        val due = saved.copy(txns = listOf(original.copy(nextRepeatDay = today)))
        val posting = due.postDueWithNotice(today)
        val posted = posting.data
        assertEquals(2, posted.txns.size)
        assertEquals(-100_000L, posted.wallets.single { it.id == original.walletId }.balance)
        assertEquals(listOf(today), checkNotNull(posting.notice).overdrafts.map { it.txn.day })
    }

    @Test fun expenseCannotWrapNegativeBalanceIntoPositive() = runTest {
        val repo = FakeFinance()
        val initial = FinanceData(wallets = listOf(Wallet("cash", "Tiền mặt", Long.MIN_VALUE, "cash")))
        repo.data.value = initial
        val vm = AddTxnViewModel(repo, TxType.EXPENSE)
        vm.onAmount("1")
        assertFalse(vm.save())
        assertNull(vm.pendingDeficit)
        assertEquals("Số dư sau khi chi vượt giới hạn", vm.amountError)
        assertEquals(initial, repo.data.value)
    }

    @Test fun staleConfirmationCannotAuthorizeAnotherAmountOrWallet() = runTest {
        val repo = FakeFinance()
        val initial = com.example.myapp.data.createInitialData().addWallet("Ví phụ", 0)
        repo.data.value = initial
        val vm = AddTxnViewModel(repo, TxType.EXPENSE)
        vm.onAmount("10000")
        assertFalse(vm.save())
        val shown = checkNotNull(vm.pendingDeficit)
        vm.onAmount("20000")
        assertFalse(vm.save(shown))
        assertFalse(vm.save())
        val updated = checkNotNull(vm.pendingDeficit)
        vm.walletId = initial.wallets.last().id
        assertFalse(vm.save(updated))
        assertEquals(initial, repo.data.value)
    }

    @Test fun transferStillRequiresEnoughMoney() = runTest {
        val repo = FakeFinance()
        val vm = AddTxnViewModel(repo, TxType.TRANSFER)
        vm.walletId = "cash"
        vm.onAmount("999999999")

        assertFalse(vm.save())
        assertNull(vm.pendingDeficit)
        assertEquals("Số dư ví không đủ", vm.amountError)
        assertEquals(SampleData, repo.data.value)
    }

    @Test
    fun rejectTransferToSameWallet() = runTest {
        val repo = FakeFinance()
        val vm = AddTxnViewModel(repo, TxType.TRANSFER)

        vm.walletId = "cash"
        vm.toWalletId = "cash"
        vm.onAmount("10000")

        assertFalse(vm.save())
        assertEquals(SampleData, repo.data.value)
    }

    @Test
    fun rejectTransferToMissingWallet() = runTest {
        val repo = FakeFinance()
        val vm = AddTxnViewModel(repo, TxType.TRANSFER)

        vm.walletId = "cash"
        vm.toWalletId = "unknown"
        vm.onAmount("10000")

        assertFalse(vm.save())
        assertEquals(SampleData, repo.data.value)
    }

    @Test
    fun newAccountStartsWithZeroBalance() {
        val data = com.example.myapp.data.createInitialData()

        assertEquals(0L, data.totalBalance)
        assertEquals(1, data.wallets.size)
        assertTrue(data.txns.isEmpty())
        assertTrue(data.groups.isEmpty())
        assertTrue(data.budgets.isEmpty())
        assertTrue(data.goals.isEmpty())
    }

    @Test
    fun newAccountCanReceiveIncome() = runTest {
        val repo = FakeFinance()

        repo.data.value =
            com.example.myapp.data.createInitialData()

        val vm = AddTxnViewModel(repo, TxType.INCOME)

        vm.onAmount("1000000")

        assertTrue(vm.save())
        assertEquals(1000000L, repo.data.value.totalBalance)
    }

    @Test
    fun sameUidUsesSameDatabase() {

        val uid = "firebase_uid_001"

        val db1 = DataDatabase.databaseName(uid)
        val db2 = DataDatabase.databaseName(uid)

        assertEquals(db1, db2)
    }

    @Test
    fun differentUidUsesDifferentDatabase() {

        val db1 = DataDatabase.databaseName("user_A")
        val db2 = DataDatabase.databaseName("user_B")

        assertFalse(db1 == db2)
    }

    @Test(expected = IllegalArgumentException::class)
    fun emptyUidIsRejected() {

        DataDatabase.databaseName("")
    }

    @Test
    fun reportDefaultsToCurrentMonth() {

        val vm = ReportViewModel(FakeFinance())

        assertEquals(ReportPeriod.MONTH, vm.period)
        assertEquals(0, vm.offset)
    }

    @Test
    fun reportMovesToPreviousPeriod() {

        val vm = ReportViewModel(FakeFinance())

        vm.previousPeriod()

        assertEquals(-1, vm.offset)

        val range = vm.getRange(20261215)

        assertEquals(20261101, range.startDate)
        assertEquals(20261130, range.endDate)
    }

    @Test
    fun reportCannotMoveIntoFuture() {

        val vm = ReportViewModel(FakeFinance())

        vm.nextPeriod()

        assertEquals(0, vm.offset)
        assertFalse(vm.canGoNext)
    }

    @Test
    fun reportChangingPeriodResetsOffset() {

        val vm = ReportViewModel(FakeFinance())

        vm.previousPeriod()
        vm.previousPeriod()

        vm.selectPeriod(ReportPeriod.YEAR.ordinal)

        assertEquals(ReportPeriod.YEAR, vm.period)
        assertEquals(0, vm.offset)
    }

    @Test
    fun reportResetReturnsToCurrentPeriod() {

        val vm = ReportViewModel(FakeFinance())

        vm.previousPeriod()
        vm.previousPeriod()
        vm.previousPeriod()

        vm.resetPeriod()

        assertEquals(0, vm.offset)
    }

    @Test
    fun reportFiltersCorrectMonth() {

        val repo = FakeFinance()

        val vm = ReportViewModel(repo)

        val range = vm.getRange(20261215)

        val report = vm.getReportData(
            repo.data.value,
            range
        )

        assertEquals(12000000L, report.totalIncome)

        assertEquals(6830000L, report.totalExpense)

        assertEquals(5170000L, report.netIncome)
    }

    @Test
    fun addBudgetThroughViewModel() = runTest {
        val repo = FakeFinance()
        val vm = PlanViewModel(repo)

        vm.openAddBudget()
        vm.selectBudgetCategory("health")
        vm.onBudgetLimit("1000000")

        assertTrue(vm.saveBudget())

        val budget = repo.data.value.budgets.first {
            it.categoryId == "health"
        }

        assertEquals(1_000_000L, budget.limit)
        assertFalse(vm.budgetDialogOpen)
    }

    @Test
    fun rejectInvalidBudgetLimit() = runTest {
        val repo = FakeFinance()
        val vm = PlanViewModel(repo)

        vm.openAddBudget()

        for (input in listOf("", "0", "-100", "abc", "1234567890123")) {
            vm.onBudgetLimit(input)

            assertFalse(vm.saveBudget())
            assertTrue(vm.budgetError != null)
            assertTrue(vm.budgetDialogOpen)
            assertEquals(SampleData, repo.data.value)
        }
    }

    @Test
    fun editBudgetThroughViewModel() = runTest {
        val repo = FakeFinance()
        val vm = PlanViewModel(repo)

        val budget = repo.data.value
            .budgetStatuses()
            .first { it.category.id == "food" }

        vm.openEditBudget(budget)

        assertEquals("3000000", vm.budgetLimit)

        vm.onBudgetLimit("5000000")

        assertTrue(vm.saveBudget())

        val updated = repo.data.value.budgets.first {
            it.categoryId == "food"
        }

        assertEquals(5_000_000L, updated.limit)

        assertEquals(
            SampleData.budgets.size,
            repo.data.value.budgets.size
        )
    }

    @Test
    fun cancelDeleteBudgetKeepsData() {
        val repo = FakeFinance()
        val vm = PlanViewModel(repo)

        val budget = repo.data.value
            .budgetStatuses()
            .first()

        vm.requestDeleteBudget(budget)
        vm.cancelDeleteBudget()

        assertNull(vm.deletingBudget)
        assertEquals(SampleData, repo.data.value)
    }

    @Test
    fun confirmDeleteBudgetKeepsTransactions() = runTest {
        val repo = FakeFinance()
        val vm = PlanViewModel(repo)

        val budget = repo.data.value
            .budgetStatuses()
            .first()

        vm.requestDeleteBudget(budget)
        vm.confirmDeleteBudget()

        assertNull(vm.deletingBudget)

        assertTrue(
            repo.data.value.budgets.none {
                it.categoryId == budget.category.id
            }
        )

        assertEquals(
            SampleData.txns,
            repo.data.value.txns
        )

        assertEquals(
            SampleData.wallets,
            repo.data.value.wallets
        )
    }

    @Test
    fun createGoalThroughViewModel() = runTest {
        val repo = FakeFinance()

        repo.data.value =
            com.example.myapp.data.createInitialData()

        val vm = PlanViewModel(repo)

        vm.openAddGoal()

        vm.onGoalName("Mua laptop")
        vm.onGoalTarget("20000000")

        assertTrue(vm.saveGoal())

        val goal = repo.data.value.goals.single()

        assertEquals("Mua laptop", goal.name)
        assertEquals(20_000_000L, goal.target)
        assertEquals(0L, goal.saved)

        assertFalse(vm.goalDialogOpen)
    }

    @Test
    fun rejectInvalidGoalForm() = runTest {
        val repo = FakeFinance()
        val vm = PlanViewModel(repo)

        vm.openAddGoal()

        vm.onGoalName("   ")
        vm.onGoalTarget("0")

        assertFalse(vm.saveGoal())

        assertTrue(vm.goalNameError != null)
        assertTrue(vm.goalTargetError != null)
        assertTrue(vm.goalDialogOpen)

        assertEquals(SampleData, repo.data.value)
    }

    @Test
    fun cancelCreateGoalKeepsData() {
        val repo = FakeFinance()
        val vm = PlanViewModel(repo)

        vm.openAddGoal()

        vm.onGoalName("Mua xe")
        vm.onGoalTarget("30000000")

        vm.closeGoalDialog()

        assertFalse(vm.goalDialogOpen)
        assertEquals("", vm.goalName)
        assertEquals("", vm.goalTarget)

        assertEquals(SampleData, repo.data.value)
    }

    @Test
    fun createAndDepositThroughViewModel() = runTest {
        val repo = FakeFinance()
        val vm = PlanViewModel(repo)

        val assetsBefore = repo.data.value.totalAssets

        vm.openAddGoal()
        vm.onGoalName("Mua tai nghe")
        vm.onGoalTarget("500000")

        assertTrue(vm.saveGoal())

        val index = repo.data.value.goals.lastIndex

        vm.openDeposit(index)
        vm.selectDepositWallet("cash")
        vm.onDepositAmount("500000")

        assertTrue(vm.saveDeposit())

        val goal = repo.data.value.goals[index]

        assertTrue(goal.isCompleted)
        assertEquals(500_000L, goal.saved)
        assertEquals(assetsBefore, repo.data.value.totalAssets)
    }

    @Test
    fun depositFailureKeepsDialogOpen() = runTest {
        val repo = FakeFinance()
        val vm = PlanViewModel(repo)

        vm.openDeposit(0)
        vm.selectDepositWallet("cash")
        vm.onDepositAmount("999999999")

        assertFalse(vm.saveDeposit())

        assertEquals(
            "Số dư ví không đủ",
            vm.depositError
        )

        assertTrue(vm.depositIndex != null)
        assertEquals(SampleData, repo.data.value)
    }

    @Test
    fun withdrawThroughViewModel() = runTest {
        val repo = FakeFinance()
        val vm = PlanViewModel(repo)

        val before = repo.data.value

        vm.openWithdraw(0)
        vm.selectDepositWallet("vcb")
        vm.onDepositAmount("500000")

        assertTrue(vm.isWithdrawing)
        assertTrue(vm.saveDeposit())

        val after = repo.data.value

        assertEquals(
            before.goals[0].saved - 500_000,
            after.goals[0].saved
        )

        assertEquals(
            before.totalAssets,
            after.totalAssets
        )

        assertNull(vm.depositIndex)
        assertFalse(vm.isWithdrawing)
    }

    @Test
    fun cancelDeleteGoalKeepsData() {
        val repo = FakeFinance()
        val vm = PlanViewModel(repo)

        val goal = repo.data.value.goals.first()

        vm.requestDeleteGoal(goal)
        vm.cancelDeleteGoal()

        assertNull(vm.deletingGoal)
        assertEquals(SampleData, repo.data.value)
    }

    @Test
    fun rejectDeletingFundedGoalThroughViewModel() = runTest {
        val repo = FakeFinance()
        val vm = PlanViewModel(repo)

        vm.requestDeleteGoal(
            repo.data.value.goals.first()
        )

        assertFalse(vm.confirmDeleteGoal())
        assertTrue(vm.deleteGoalError != null)
        assertEquals(SampleData, repo.data.value)
    }

    @Test
    fun rejectDeletingChangedGoal() = runTest {
        val repo = FakeFinance()
        val vm = PlanViewModel(repo)

        repo.updateAndAwait {
            it.addGoal("Mua xe", 20_000_000)
        }

        val index = repo.data.value.goals.lastIndex

        vm.requestDeleteGoal(
            repo.data.value.goals[index]
        )

        repo.updateAndAwait {
            it.deposit(index, "cash", 100_000)
        }

        val beforeDelete = repo.data.value

        assertFalse(vm.confirmDeleteGoal())

        assertEquals(
            beforeDelete,
            repo.data.value
        )
    }

    @Test
    fun validInviteCode() {
        val vm = JoinGroupViewModel(FakeInvites())

        vm.onCode("ABC123")

        assertTrue(vm.validateCode())
        assertNull(vm.codeError)
    }

    @Test
    fun inviteCodeConvertsToUppercase() {
        val vm = JoinGroupViewModel(FakeInvites())

        vm.onCode("abc123")

        assertEquals("ABC123", vm.code)
        assertTrue(vm.validateCode())
    }

    @Test
    fun rejectEmptyInviteCode() {

        val vm = JoinGroupViewModel(FakeInvites())

        vm.onCode("")

        assertFalse(vm.validateCode())
        assertTrue(vm.codeError != null)
    }

    @Test
    fun rejectInvalidInviteCodeLength() {
        val vm = JoinGroupViewModel(FakeInvites())

        vm.onCode("ABC")

        assertFalse(vm.validateCode())

        vm.onCode("ABCDEFG")

        assertFalse(vm.validateCode())
    }

    @Test
    fun rejectInvalidInviteCharacters() {
        val vm = JoinGroupViewModel(FakeInvites())

        vm.onCode("ABC@12")

        assertFalse(vm.validateCode())
    }

    @Test
    fun createOnlineGroupSuccessfully() {
        val shared = FakeSharedGroupRepository()

        val vm = GroupsViewModel(
            shared
        )

        vm.openOnlineGroupDialog()
        vm.onOnlineGroupName("Du lịch Đà Lạt")

        vm.createOnlineGroup()

        assertEquals(1, shared.createCount)

        assertEquals(
            "Du lịch Đà Lạt",
            shared.lastCreatedName
        )

        assertFalse(vm.onlineDialogOpen)
        assertFalse(vm.isCreatingGroup)
        assertNull(vm.onlineGroupError)
    }

    @Test
    fun rejectBlankOnlineGroupName() {
        val shared = FakeSharedGroupRepository()

        val vm = GroupsViewModel(
            shared
        )

        vm.openOnlineGroupDialog()
        vm.onOnlineGroupName("   ")

        vm.createOnlineGroup()

        assertEquals(0, shared.createCount)
        assertTrue(vm.onlineGroupError != null)
        assertTrue(vm.onlineDialogOpen)
    }

    @Test
    fun rejectLongOnlineGroupName() {
        val shared = FakeSharedGroupRepository()

        val vm = GroupsViewModel(
            shared
        )

        vm.openOnlineGroupDialog()
        vm.onOnlineGroupName("A".repeat(101))

        vm.createOnlineGroup()

        assertEquals(0, shared.createCount)
        assertTrue(vm.onlineGroupError != null)
    }

    @Test
    fun onlineGroupCreationShowsServerError() {
        val shared = FakeSharedGroupRepository()

        shared.createError = "Không có quyền truy cập"

        val vm = GroupsViewModel(
            shared
        )

        vm.openOnlineGroupDialog()
        vm.onOnlineGroupName("Nhóm bạn")

        vm.createOnlineGroup()

        assertEquals(
            "Không có quyền truy cập",
            vm.onlineGroupError
        )

        assertTrue(vm.onlineDialogOpen)
        assertFalse(vm.isCreatingGroup)
    }

    @Test
    fun cancelOnlineGroupCreation() {
        val shared = FakeSharedGroupRepository()

        val vm = GroupsViewModel(
            shared
        )

        vm.openOnlineGroupDialog()
        vm.onOnlineGroupName("Nhóm bạn")

        vm.closeOnlineGroupDialog()

        assertFalse(vm.onlineDialogOpen)
        assertEquals("", vm.onlineGroupName)
        assertEquals(0, shared.createCount)
    }

    @Test
    fun requestNormalizesAndSubmitsOnce() {
        val repo = FakeInvites()

        val vm = JoinGroupViewModel(repo)

        vm.onCode(" abc123 ")

        vm.requestJoin()
        vm.requestJoin()

        assertEquals("ABC123", repo.lastCode)

        assertEquals(1, repo.requests)

        assertTrue(vm.sent)

        assertFalse(vm.busy)
    }

    @Test
    fun invalidCodeDoesNotCallRepository() {
        val repo = FakeInvites()

        val vm = JoinGroupViewModel(repo)

        vm.onCode("INVALID!")

        vm.requestJoin()

        assertEquals(0, repo.requests)

        assertFalse(vm.sent)
    }

    @Test
    fun rejectedInviteCanBeRetried() {
        val repo = FakeInvites()

        val vm = JoinGroupViewModel(repo)

        repo.reject = true

        vm.onCode("QWER99")

        vm.requestJoin()

        assertFalse(vm.sent)

        assertFalse(vm.busy)

        assertEquals("Mã đã dùng", vm.message)

        repo.reject = false

        vm.onCode("ABCD11")

        vm.requestJoin()

        assertTrue(vm.sent)
    }

    @Test
    fun ignoreSecondTapDuringRequest() {
        val repo = FakeInvites()

        repo.gate = kotlinx.coroutines.CompletableDeferred()

        val vm = JoinGroupViewModel(repo)

        vm.onCode("ABC123")

        vm.requestJoin()

        vm.requestJoin()

        assertTrue(vm.busy)

        assertEquals(1, repo.requests)

        repo.gate!!.complete(Unit)

        assertTrue(vm.sent)
    }

    @Test
    fun generatedCodesAlwaysHaveValidFormat() {
        repeat(1000) {
            assertTrue(
                InviteCode.valid(
                    InviteCode.generate()
                )
            )
        }
    }

    private val onlineGroup = SharedGroup(
        id = "g",

        name = "Du lịch",

        ownerUid = "a",

        memberUids = listOf(
            "c",
            "b",
            "a"
        )
    )

    private fun asMember() = FakeAuth().apply {
        session.value = Session(
            "b",
            "B",
            "b@example.test"
        )
    }

    @Test
    fun detailSelectsByIdAndOrdersOwnerThenViewer() = runTest {
        val repo = DetailGroups()

        repo.state.value = SharedGroupsState.Success(
            listOf(
                onlineGroup.copy(id = "other"),
                onlineGroup
            )
        )

        val vm = OnlineGroupDetailViewModel(
            "g",
            repo,
            asMember()
        )

        val states = mutableListOf<OnlineDetailState>()

        backgroundScope.launch {
            vm.detail.collect {
                states.add(it)
            }
        }

        runCurrent()

        val detail = states.last() as OnlineDetailState.Ready

        assertEquals("g", detail.group.id)

        assertEquals("b", detail.viewerUid)

        assertEquals(
            listOf("a", "b", "c"),
            detail.members
        )
    }

    @Test
    fun detailUpdatesAndHidesRemovedGroup() = runTest {
        val repo = DetailGroups()

        val vm = OnlineGroupDetailViewModel(
            "g",
            repo,
            asMember()
        )

        var state: OnlineDetailState =
            OnlineDetailState.Loading

        backgroundScope.launch {
            vm.detail.collect {
                state = it
            }
        }

        runCurrent()

        assertEquals(
            OnlineDetailState.Loading,
            state
        )

        repo.state.value = SharedGroupsState.Success(
            listOf(onlineGroup)
        )

        runCurrent()

        assertEquals(
            3,
            (state as OnlineDetailState.Ready).members.size
        )

        val larger = onlineGroup.copy(
            memberUids = onlineGroup.memberUids + "d"
        )

        repo.state.value = SharedGroupsState.Success(
            listOf(larger)
        )

        runCurrent()

        assertEquals(
            4,
            (state as OnlineDetailState.Ready).members.size
        )

        repo.state.value = SharedGroupsState.Success(
            emptyList()
        )

        runCurrent()

        assertEquals(
            OnlineDetailState.Unavailable,
            state
        )
    }

    @Test
    fun detailClearsOnAccountSwitchAndLogout() = runTest {
        val repo = DetailGroups()

        val auth = asMember()

        repo.state.value = SharedGroupsState.Success(
            listOf(onlineGroup)
        )

        val vm = OnlineGroupDetailViewModel(
            "g",
            repo,
            auth
        )

        var state: OnlineDetailState =
            OnlineDetailState.Loading

        backgroundScope.launch {

            vm.detail.collect {
                state = it
            }
        }

        runCurrent()

        assertTrue(
            state is OnlineDetailState.Ready
        )

        auth.session.value = Session(
            "outsider",
            "D",
            "d@example.test"
        )

        runCurrent()

        assertEquals(
            OnlineDetailState.Unavailable,
            state
        )

        auth.session.value = null

        runCurrent()

        assertEquals(
            OnlineDetailState.SignedOut,
            state
        )
    }

    @Test
    fun detailWaitsForServerAndCanRetry() = runTest {
        val repo = DetailGroups()

        val vm = OnlineGroupDetailViewModel(
            "g",
            repo,
            asMember()
        )

        var state: OnlineDetailState =
            OnlineDetailState.Loading

        backgroundScope.launch {

            vm.detail.collect {
                state = it
            }
        }

        repo.state.value =
            SharedGroupsState.WaitingForServer

        runCurrent()

        assertEquals(
            OnlineDetailState.Waiting,
            state
        )

        repo.state.value =
            SharedGroupsState.Error("Lỗi mạng")

        runCurrent()

        assertEquals(
            OnlineDetailState.Error("Lỗi mạng"),
            state
        )

        vm.retry()

        runCurrent()

        assertEquals(2, repo.calls)

        repo.state.value = SharedGroupsState.Success(
            listOf(onlineGroup)
        )

        runCurrent()

        assertTrue(
            state is OnlineDetailState.Ready
        )
    }

    @Test fun addTxnUsesSelectedDate() = runTest {
        val repo = FakeFinance()
        val vm = AddTxnViewModel(repo, TxType.EXPENSE)
        vm.onAmount("50000")
        vm.day = 20261201
        assertTrue(vm.save())
        assertEquals(20261201, repo.data.value.txns.first().day)
    }

    @Test fun editFormUpdatesDayWithoutChangingBalance() = runTest {
        val repo = FakeFinance()
        val target = repo.data.value.txns.first()
        val vm = AddTxnViewModel(repo, TxType.EXPENSE, editId = target.id)
        vm.day = 20261120
        assertTrue(vm.save())
        assertEquals(20261120, repo.data.value.txns.first { it.id == target.id }.day)
        assertEquals(SampleData.totalBalance, repo.data.value.totalBalance)
    }

    @Test fun reportViewModelPreservesPendingSaveAndWritesNonEmptyOutput() = kotlinx.coroutines.test.runTest {
        val repo = FakeFinance()
        val fakeExporter = object : com.example.myapp.data.FinanceExporter {
            override fun exportToCache(
                report: com.example.myapp.domain.ExportReport,
                format: com.example.myapp.domain.ExportFormat,
            ): java.io.File = java.io.File("dummy")

            override fun exportPdf(
                report: com.example.myapp.domain.ExportReport,
                output: java.io.OutputStream,
            ) {
                output.write("PDF".toByteArray())
            }

            override fun exportExcelCsv(
                report: com.example.myapp.domain.ExportReport,
                output: java.io.OutputStream,
            ) {
                output.write(com.example.myapp.domain.FinanceExport.toCsv(report).toByteArray(Charsets.UTF_8))
            }
        }
        val vm = com.example.myapp.ui.viewmodel.ReportViewModel(repo, fakeExporter)
        val range = vm.getRange(20261207)
        val report = vm.buildExportReport(repo.data.value, null, range, true, "Báo cáo")

        vm.prepareSaveExport(report, com.example.myapp.domain.ExportFormat.EXCEL)
        assertEquals(com.example.myapp.domain.ExportFormat.EXCEL, vm.pendingSaveReport?.second)

        val out = java.io.ByteArrayOutputStream()
        var succeeded = false
        val done = kotlinx.coroutines.CompletableDeferred<Unit>()
        vm.savePendingToStream(
            openStream = { out },
            onSuccess = {
                succeeded = true
                done.complete(Unit)
            },
            onError = { done.completeExceptionally(it) },
        )
        done.await()
        assertTrue(succeeded)
        assertTrue(out.toByteArray().isNotEmpty())
        assertNull(vm.pendingSaveReport)
    }


    // ---- Nạp tiền vào mục tiêu khi danh sách thay đổi trong lúc hộp thoại đang mở ----

    @Test
    fun depositGoesToTheChosenGoalEvenIfListIsReordered() = runTest {
        val repo = FakeFinance()
        val vm = PlanViewModel(repo, showGoals = true)
        val laptop = repo.data.value.goals[1]

        vm.openDeposit(1) // chọn "Mua laptop"
        vm.selectDepositWallet("cash")
        vm.onDepositAmount("100000")
        repo.data.update { it.copy(goals = it.goals.reversed()) } // danh sách đổi thứ tự

        assertTrue(vm.saveDeposit())

        val goals = repo.data.value.goals
        assertEquals(laptop.saved + 100_000, goals.first { it.name == "Mua laptop" }.saved)
        assertEquals(SampleData.goals[0].saved, goals.first { it.name == "Quỹ du lịch Nhật" }.saved)
    }

    @Test
    fun openingDialogUsesTheGoalThatWasShownNotTheOneNowAtThatPosition() = runTest {
        val repo = FakeFinance()
        val vm = PlanViewModel(repo, showGoals = true)
        val shown = repo.data.value.goals[0] // đang hiển thị ở vị trí 0: "Quỹ du lịch Nhật"
        repo.data.update { it.copy(goals = it.goals.reversed()) } // đổi thứ tự trước khi bấm

        vm.openDeposit(shown)
        assertEquals("Quỹ du lịch Nhật", vm.selectedGoal?.name)
        vm.selectDepositWallet("cash")
        vm.onDepositAmount("100000")
        assertTrue(vm.saveDeposit())
        assertEquals(shown.saved + 100_000, repo.data.value.goals.first { it.name == "Quỹ du lịch Nhật" }.saved)
        assertEquals(SampleData.goals[1].saved, repo.data.value.goals.first { it.name == "Mua laptop" }.saved)

        // Mục tiêu đã thay đổi hoặc bị xóa thì không mở hộp thoại cho mục tiêu khác.
        vm.closeDeposit()
        vm.openWithdraw(shown)
        assertNull(vm.selectedGoal)
        assertNull(vm.depositIndex)
    }

    @Test
    fun depositIsRefusedIfTheChosenGoalWasRemoved() = runTest {
        val repo = FakeFinance()
        val vm = PlanViewModel(repo, showGoals = true)

        vm.openDeposit(0) // chọn "Quỹ du lịch Nhật"
        vm.selectDepositWallet("cash")
        vm.onDepositAmount("100000")
        repo.data.update { it.copy(goals = listOf(it.goals[1])) } // mục tiêu đã chọn bị xóa

        assertFalse(vm.saveDeposit())

        assertEquals("Mục tiêu đã thay đổi, vui lòng mở lại", vm.depositError)
        assertEquals(SampleData.goals[1].saved, repo.data.value.goals.single().saved) // không nạp nhầm
        assertEquals(SampleData.totalBalance, repo.data.value.totalBalance)
    }
    @Test fun reportViewModelOverviewFiltersByMonthAndSelectedDay() {
        val repo = FakeFinance()
        val vm = com.example.myapp.ui.viewmodel.ReportViewModel(repo)
        val range = vm.overviewMonthRange(20261207)

        val monthTxns = vm.overviewTransactions(repo.data.value, range)
        assertTrue(monthTxns.isNotEmpty())
        assertTrue(monthTxns.none { it.type == TxType.TRANSFER })

        val activeDays = vm.overviewDaysWithActivity(repo.data.value, range)
        assertTrue(20261207 in activeDays)

        vm.selectOverviewDay(20261207)
        val dayTxns = vm.overviewTransactions(repo.data.value, range)
        assertTrue(dayTxns.isNotEmpty())
        assertTrue(dayTxns.all { it.day == 20261207 })

        vm.selectOverviewDay(20261207)
        assertNull(vm.selectedOverviewDay)
        assertEquals(monthTxns.size, vm.overviewTransactions(repo.data.value, range).size)
    }

    @Test fun overviewDropsSelectedDayWhenMonthChangesByItself() {
        val repo = FakeFinance()
        val vm = com.example.myapp.ui.viewmodel.ReportViewModel(repo)
        val november = vm.overviewMonthRange(20261130)
        vm.selectOverviewDay(20261130) // chọn 30/11 khi đang ở tháng 11
        assertEquals(20261130, vm.overviewDay(november))

        // Qua nửa đêm: today = 1/12, offset vẫn 0 nên tháng hiển thị là tháng 12.
        val december = vm.overviewMonthRange(20261201)
        assertNull(vm.overviewDay(december))
        // Danh sách là cả tháng 12, không phải ngày 30/11 của tháng cũ.
        val shown = vm.overviewTransactions(repo.data.value, december)
        assertTrue(shown.isNotEmpty())
        assertTrue(shown.all { december.containsDate(it.day) })
        assertEquals(december, vm.overviewExportRange(december))

        vm.syncOverviewDay(december)
        assertNull(vm.selectedOverviewDay)
    }

    @Test fun overviewExportUsesSelectedDayOnlyWhileItBelongsToTheMonth() {
        val repo = FakeFinance()
        val vm = com.example.myapp.ui.viewmodel.ReportViewModel(repo)
        val december = vm.overviewMonthRange(20261207)
        assertEquals(december, vm.overviewExportRange(december))
        vm.selectOverviewDay(20261205)
        val day = vm.overviewExportRange(december)
        assertEquals(20261205, day.startDate)
        assertEquals(20261205, day.endDate)
        // Ngày còn hợp lệ thì syncOverviewDay không đụng vào.
        vm.syncOverviewDay(december)
        assertEquals(20261205, vm.selectedOverviewDay)
    }

    @Test fun overviewKeepsEveryTransactionOfABusyMonthSoPagingOnlyAffectsDrawing() {
        // 500 giao dịch trong tháng 12: danh sách đầy đủ, mới nhất trước; giao diện chỉ vẽ từng trang.
        val repo = FakeFinance()
        var d = FinanceData(wallets = listOf(Wallet("cash", "Tiền mặt", 0, "cash")))
        repeat(500) { i ->
            d = d.addTxn("g$i", 1_000L, TxType.EXPENSE, "food", "cash", day = 20261201 + i % 7)
        }
        repo.data.value = d
        val vm = com.example.myapp.ui.viewmodel.ReportViewModel(repo)
        val range = vm.overviewMonthRange(20261207)
        val all = vm.overviewTransactions(d, range)
        assertEquals(500, all.size)
        assertEquals(all.sortedWith(compareByDescending<com.example.myapp.data.Txn> { it.day }.thenByDescending { it.id }), all)
        val page = all.take(com.example.myapp.ui.viewmodel.ReportViewModel.OVERVIEW_PAGE)
        assertEquals(30, page.size)
        assertEquals(500_000L, all.sumOf { it.amount }) // tổng tính trên toàn bộ, không trên trang
    }

    @Test fun overviewDayTotalDoesNotChangeWhenLoadingMorePages() {
        // Đúng kịch bản của reviewer: một ngày có 1 khoản thu 100.000đ rồi 30 khoản chi 1.000đ.
        val day = 20261207
        var d = FinanceData(wallets = listOf(Wallet("cash", "Tiền mặt", 0, "cash")))
            .addTxn("Thu", 100_000L, TxType.INCOME, "salary", "cash", day = day)
        repeat(30) { d = d.addTxn("Chi $it", 1_000L, TxType.EXPENSE, "food", "cash", day = day) }
        val repo = FakeFinance()
        repo.data.value = d
        val vm = com.example.myapp.ui.viewmodel.ReportViewModel(repo)
        val all = vm.overviewTransactions(d, vm.overviewMonthRange(day)) // mới nhất trước: 30 khoản chi, khoản thu ở cuối
        assertEquals(31, all.size)

        val page = com.example.myapp.ui.viewmodel.ReportViewModel.OVERVIEW_PAGE
        val firstPage = all.take(page)
        assertTrue(firstPage.none { it.type == TxType.INCOME }) // khoản thu nằm ở trang sau
        // Tổng tính trên trang đầu sẽ sai (-30.000đ); tổng đúng là +70.000đ trước và sau khi "Xem thêm".
        assertEquals(-30_000L, firstPage.sumOf { -it.amount })
        val nets = com.example.myapp.ui.viewmodel.ReportViewModel.overviewDayNets(all)
        assertEquals(70_000L, nets[day])
        assertEquals(nets, com.example.myapp.ui.viewmodel.ReportViewModel.overviewDayNets(all.take(page * 2)))
    }

    @Test fun overviewDayNetsSplitsDaysAndIgnoresTransfers() {
        val a = com.example.myapp.data.Txn(1, "a", "salary", "cash", amount = 500, type = TxType.INCOME, day = 20261201)
        val b = com.example.myapp.data.Txn(2, "b", "food", "cash", amount = 200, type = TxType.EXPENSE, day = 20261201)
        val c = com.example.myapp.data.Txn(3, "c", "food", "cash", amount = 50, type = TxType.EXPENSE, day = 20261202)
        val t = com.example.myapp.data.Txn(4, "t", "transfer", "cash", "vcb", 999, TxType.TRANSFER, 20261202)
        assertEquals(
            mapOf(20261201 to 300L, 20261202 to -50L),
            com.example.myapp.ui.viewmodel.ReportViewModel.overviewDayNets(listOf(a, b, c, t)),
        )
    }

    @Test fun reportViewModelCalendarBuildsValidMonthGrid() {
        val range = com.example.myapp.domain.ReportDateUtils.getRange(
            com.example.myapp.domain.ReportPeriod.MONTH,
            20261207,
            0,
        )
        val cells = com.example.myapp.ui.viewmodel.ReportViewModel.buildMonthCalendarCells(range)
        assertEquals(0, cells.size % 7)
        assertTrue(20261201 in cells)
        assertTrue(20261231 in cells)
        assertEquals(31, cells.count { it != null })
    }

}