package com.example.myapp

import com.example.myapp.data.AuthRepository
import com.example.myapp.data.FinanceRepository
import com.example.myapp.data.SampleData
import com.example.myapp.data.Session
import com.example.myapp.data.TxType
import com.example.myapp.data.db.DataDatabase
import com.example.myapp.domain.FinanceData
import com.example.myapp.ui.viewmodel.AddTxnViewModel
import com.example.myapp.ui.viewmodel.LoginViewModel
import com.example.myapp.ui.viewmodel.RegisterViewModel
import kotlinx.coroutines.Dispatchers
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
import com.example.myapp.ui.viewmodel.GroupDetailViewModel
import com.example.myapp.ui.viewmodel.AddGroupExpenseViewModel
import com.example.myapp.ui.viewmodel.AddGroupViewModel
import com.example.myapp.domain.Catalog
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

private class FakeFinance : FinanceRepository {
    override val data = MutableStateFlow(SampleData)
    override fun update(change: (FinanceData) -> FinanceData) = data.update(change)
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
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @After fun tearDown() = Dispatchers.resetMain()

    @Test fun recurringSwitchCreatesScheduleAndCanBeStopped() {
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

    @Test fun addTxnRejectsEmptyAmount() {
        val repo = FakeFinance()
        val vm = AddTxnViewModel(repo, TxType.EXPENSE)
        assertFalse(vm.save())
        assertEquals("Số tiền phải lớn hơn 0", vm.amountError)
        assertEquals(SampleData, repo.data.value)
    }

    @Test fun addTxnSavesThroughRepository() {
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
    fun rejectExpenseWhenBalanceInsufficient() {
        val repo = FakeFinance()
        val vm = AddTxnViewModel(repo, TxType.EXPENSE)

        vm.walletId = "cash"
        vm.onAmount("999999999")

        assertFalse(vm.save())
        assertEquals("Số dư ví không đủ", vm.amountError)
        assertEquals(SampleData, repo.data.value)
    }

    @Test
    fun rejectTransferToSameWallet() {
        val repo = FakeFinance()
        val vm = AddTxnViewModel(repo, TxType.TRANSFER)

        vm.walletId = "cash"
        vm.toWalletId = "cash"
        vm.onAmount("10000")

        assertFalse(vm.save())
        assertEquals(SampleData, repo.data.value)
    }

    @Test
    fun rejectTransferToMissingWallet() {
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
    fun newAccountCanReceiveIncome() {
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
    fun addBudgetThroughViewModel() {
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
    fun rejectInvalidBudgetLimit() {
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
    fun editBudgetThroughViewModel() {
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
    fun confirmDeleteBudgetKeepsTransactions() {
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
    fun createGoalThroughViewModel() {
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
    fun rejectInvalidGoalForm() {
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
    fun createAndDepositThroughViewModel() {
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
    fun depositFailureKeepsDialogOpen() {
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
    fun withdrawThroughViewModel() {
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
    fun rejectDeletingFundedGoalThroughViewModel() {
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
    fun rejectDeletingChangedGoal() {
        val repo = FakeFinance()
        val vm = PlanViewModel(repo)

        repo.update {
            it.addGoal("Mua xe", 20_000_000)
        }

        val index = repo.data.value.goals.lastIndex

        vm.requestDeleteGoal(
            repo.data.value.goals[index]
        )

        repo.update {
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
    fun rejectRepeatedPaymentClick() {

        val repo = FakeFinance()

        val vm = GroupDetailViewModel(
            repo,
            "dalat"
        )

        val group = repo.data.value.group("dalat")!!

        val transfer = group.suggestions().first()

        assertTrue(vm.markPaid(group, transfer))

        val afterFirstPayment = repo.data.value

        assertFalse(vm.markPaid(group, transfer))

        assertEquals(
            afterFirstPayment,
            repo.data.value
        )

        assertTrue(vm.paymentError != null)
    }

    @Test
    fun rejectRepeatedExpenseSave() {

        val repo = FakeFinance()

        val vm = AddGroupExpenseViewModel(
            repo,
            "dalat"
        )

        vm.title = "Ăn tối"
        vm.onAmount("300000")

        assertTrue(vm.save())

        val afterFirstSave = repo.data.value

        assertFalse(vm.save())

        assertEquals(
            afterFirstSave,
            repo.data.value
        )
    }

    @Test
    fun createGroupUsesLoggedInUser() {

        val repo = FakeFinance()
        val auth = FakeAuth()

        auth.session.value = Session(
            uid = "user123",
            name = "Nguyễn Văn Nam",
            email = "nam@example.com"
        )

        val vm = AddGroupViewModel(repo, auth)

        vm.onName("Đi du lịch")
        vm.onMembers("Bình, Chi")

        assertTrue(vm.save())

        val created = repo.data.value.groups.last()

        assertEquals(
            "Nguyễn Văn Nam",
            created.memberName(Catalog.ME)
        )

        assertEquals(3, created.members.size)
    }

    @Test
    fun rejectCreateGroupWithoutLogin() {

        val repo = FakeFinance()
        val auth = FakeAuth()

        val vm = AddGroupViewModel(repo, auth)

        vm.onName("Đi chơi")

        assertFalse(vm.save())

        assertEquals(
            "Vui lòng đăng nhập lại",
            vm.saveError
        )

        assertEquals(SampleData, repo.data.value)
    }

    @Test
    fun parseGroupMembersCorrectly() {

        val vm = AddGroupViewModel(
            FakeFinance(),
            FakeAuth()
        )

        vm.onMembers(" Bình, Chi, , Dũng,   ")

        assertEquals(
            listOf("Bình", "Chi", "Dũng"),
            vm.parseMembers()
        )
    }

    @Test
    fun rejectRepeatedCreateGroup() {

        val repo = FakeFinance()
        val auth = FakeAuth()

        auth.session.value = Session(
            "user123",
            "Nguyễn Văn Nam",
            "nam@example.com"
        )

        val vm = AddGroupViewModel(repo, auth)

        vm.onName("Đi chơi")
        vm.onMembers("Bình, Chi")

        assertTrue(vm.save())

        val afterFirstSave = repo.data.value

        assertFalse(vm.save())

        assertEquals(
            afterFirstSave,
            repo.data.value
        )
    }

    @Test
    fun differentGroupsHaveDifferentIds() {

        val repo = FakeFinance()
        val auth = FakeAuth()

        auth.session.value = Session(
            "user123",
            "Nguyễn Văn Nam",
            "nam@example.com"
        )

        val first = AddGroupViewModel(repo, auth)
        first.onName("Nhóm 1")
        assertTrue(first.save())

        val second = AddGroupViewModel(repo, auth)
        second.onName("Nhóm 2")
        assertTrue(second.save())

        val groups = repo.data.value.groups.takeLast(2)

        assertTrue(
            groups[0].id != groups[1].id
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
            FakeFinance(),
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
            FakeFinance(),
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
            FakeFinance(),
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
            FakeFinance(),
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
            FakeFinance(),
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
    fun onlineGroupDoesNotChangeLocalData() {
        val local = FakeFinance()
        val shared = FakeSharedGroupRepository()

        val vm = GroupsViewModel(
            local,
            shared
        )

        vm.openOnlineGroupDialog()
        vm.onOnlineGroupName("Nhóm trực tuyến")

        vm.createOnlineGroup()

        assertEquals(
            SampleData,
            local.data.value
        )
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

    @Test fun addTxnUsesSelectedDate() {
        val repo = FakeFinance()
        val vm = AddTxnViewModel(repo, TxType.EXPENSE)
        vm.onAmount("50000")
        vm.day = 20261201
        assertTrue(vm.save())
        assertEquals(20261201, repo.data.value.txns.first().day)
    }

    @Test fun transactionsViewModelUpdateDayUpdatesRepoAndClearsState() {
        val repo = FakeFinance()
        val vm = com.example.myapp.ui.viewmodel.TransactionsViewModel(repo)
        val target = repo.data.value.txns.first()
        vm.editingDateTxn = target
        vm.updateDay(target, 20261120)
        assertEquals(20261120, repo.data.value.txns.first { it.id == target.id }.day)
        assertNull(vm.editingDateTxn)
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

}
