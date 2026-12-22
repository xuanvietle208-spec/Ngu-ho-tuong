package com.example.myapp

import com.example.myapp.data.RoomFinanceRepository
import com.example.myapp.data.toDb
import com.example.myapp.data.TxType
import com.example.myapp.data.Txn
import com.example.myapp.data.Wallet
import com.example.myapp.domain.FinanceData
import com.example.myapp.domain.postDueTransactions
import com.example.myapp.ui.viewmodel.AddTxnViewModel
import com.example.myapp.data.Session
import com.example.myapp.data.db.BudgetEntity
import com.example.myapp.data.db.CategoryEntity
import com.example.myapp.data.db.DataDao
import com.example.myapp.data.db.DbData
import com.example.myapp.data.db.GoalEntity
import com.example.myapp.data.db.GroupEntity
import com.example.myapp.data.db.GroupExpenseEntity
import com.example.myapp.data.db.MemberEntity
import com.example.myapp.data.db.PaidEntity
import com.example.myapp.data.db.TxnEntity
import com.example.myapp.data.db.WalletEntity
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** DAO trong bộ nhớ: Room "thật" chỉ là danh sách này, đủ để kiểm tra RAM và Room có khớp nhau không. */
private abstract class UnsupportedDao : DataDao() {
    protected fun unsupported(): Nothing = throw UnsupportedOperationException()
    override suspend fun wallets(): List<WalletEntity> = unsupported()
    override suspend fun txns(): List<TxnEntity> = unsupported()
    override suspend fun budgets(): List<BudgetEntity> = unsupported()
    override suspend fun goals(): List<GoalEntity> = unsupported()
    override suspend fun groups(): List<GroupEntity> = unsupported()
    override suspend fun members(): List<MemberEntity> = unsupported()
    override suspend fun expenses(): List<GroupExpenseEntity> = unsupported()
    override suspend fun paid(): List<PaidEntity> = unsupported()
    override suspend fun categories(): List<CategoryEntity> = unsupported()
    override suspend fun putWallets(l: List<WalletEntity>) = unsupported()
    override suspend fun putTxns(l: List<TxnEntity>) = unsupported()
    override suspend fun putBudgets(l: List<BudgetEntity>) = unsupported()
    override suspend fun putGoals(l: List<GoalEntity>) = unsupported()
    override suspend fun putGroups(l: List<GroupEntity>) = unsupported()
    override suspend fun putMembers(l: List<MemberEntity>) = unsupported()
    override suspend fun putExpenses(l: List<GroupExpenseEntity>) = unsupported()
    override suspend fun putPaid(l: List<PaidEntity>) = unsupported()
    override suspend fun putCategories(l: List<CategoryEntity>) = unsupported()
    override suspend fun clearWallets() = unsupported()
    override suspend fun clearTxns() = unsupported()
    override suspend fun clearBudgets() = unsupported()
    override suspend fun clearGoals() = unsupported()
    override suspend fun clearGroups() = unsupported()
    override suspend fun clearMembers() = unsupported()
    override suspend fun clearExpenses() = unsupported()
    override suspend fun clearPaid() = unsupported()
    override suspend fun firstPosition(): Int? = unsupported()
    override suspend fun positionOf(id: Long): Int? = unsupported()
    override suspend fun deleteTxn(id: Long): Int = unsupported()
    override suspend fun clearCategories() = unsupported()
    override suspend fun lastId(): Long? = unsupported()
    override suspend fun putMeta(m: com.example.myapp.data.db.MetaEntity): Unit = unsupported()
}

private class MemoryDao : UnsupportedDao() {
    var stored = DbData(
        emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(),
    )
    var gate: CompletableDeferred<Unit>? = null // replaceAll chờ ở đây cho tới khi được mở
    var entered = CompletableDeferred<Unit>() // báo replaceAll đã bắt đầu
    var failWrites = false
    var writes = 0

    override suspend fun load(): DbData = stored

    override suspend fun putMeta(m: com.example.myapp.data.db.MetaEntity) {
        stored = stored.copy(lastId = m.num)
    }

    override suspend fun saveChanges(before: FinanceData, after: FinanceData) = replaceAll(after.toDb())

    override suspend fun replaceAll(d: DbData) {
        entered.complete(Unit)
        gate?.await()
        if (failWrites) throw java.io.IOException("đầy bộ nhớ")
        stored = d
        writes++
    }

    fun walletNames() = stored.wallets.map { it.name }
}

class RoomFinanceRepositoryTest {
    private val session = Session("uid-1", "An", "an@example.com")

    @Test fun openingOldDataWithoutCounterPersistsItFromTheLargestId() = runBlocking {
        // Dữ liệu cũ: giao dịch 101 và 102, bảng meta mới tạo nên lastId = 0.
        val old = FinanceData(
            wallets = listOf(Wallet("cash", "Tiền mặt", 0, "cash")),
            txns = listOf(
                Txn(102, "b", "food", "cash", amount = 1, type = TxType.INCOME, day = 20261201),
                Txn(101, "a", "food", "cash", amount = 1, type = TxType.INCOME, day = 20261201),
            ),
        )
        val dao = MemoryDao().apply { stored = old.toDb() }
        assertEquals(0L, dao.stored.lastId)
        val repo = newRepo(dao).also { it.openUser(session) }
        assertEquals(102L, repo.data.value.lastId)
        assertEquals(102L, dao.stored.lastId) // đã ghi xuống Room, không chỉ nằm trong RAM

        // Xóa giao dịch lớn nhất trước khi thêm gì mới, rồi đóng và mở lại app.
        repo.updateAndAwait { it.deleteTxn(it.txns.first { t -> t.id == 102L }) }
        val reopened = newRepo(dao).also { it.openUser(session) }
        assertEquals(102L, reopened.data.value.lastId)
        reopened.updateAndAwait { it.addTxn("mới", 1, TxType.INCOME, "salary", "cash", day = 20261201) }
        assertEquals(103L, reopened.data.value.txns.first().id)
    }

    private fun newRepo(dao: MemoryDao) = RoomFinanceRepository { dao }

    private fun RoomFinanceRepository.walletNames() = data.value.wallets.map { it.name }

    @Test fun onlyPublishAfterCommitAndSerializeQueuedChanges() = runBlocking {
        val dao = MemoryDao()
        val repo = newRepo(dao).also { it.openUser(session) }
        val before = repo.data.value
        dao.gate = CompletableDeferred()
        dao.entered = CompletableDeferred()
        val first = launch { repo.updateAndAwait { it.addWallet("A", 100) } }
        withTimeout(5000) { dao.entered.await() }
        val second = launch(start = CoroutineStart.UNDISPATCHED) {
            repo.updateAndAwait { it.addWallet("B", 200) }
        }
        try {
            assertEquals(before, repo.data.value)
            assertFalse(second.isCompleted)
        } finally {
            dao.gate!!.complete(Unit)
        }
        first.join()
        second.join()
        assertEquals(300L, repo.data.value.totalBalance)
        assertEquals(listOf("A", "B"), repo.walletNames().takeLast(2))
        assertEquals(repo.walletNames(), dao.walletNames())
    }

    @Test fun failedWriteDoesNotLeakIntoNextSaveOrReopen() = runBlocking {
        val dao = MemoryDao()
        val repo = newRepo(dao).also { it.openUser(session) }
        dao.failWrites = true
        try {
            repo.updateAndAwait { it.addTxn("Lương", 100_000, TxType.INCOME, "salary", "cash") }
            fail("Phải trả lỗi khi hết dung lượng")
        } catch (_: java.io.IOException) {
            assertEquals(0L, repo.data.value.totalBalance)
            assertTrue(repo.data.value.txns.isEmpty())
        }
        dao.failWrites = false
        repo.updateAndAwait { it.addWallet("Ví mới", 20_000) }
        repo.closeUser()
        repo.openUser(session)
        assertEquals(20_000L, repo.data.value.totalBalance)
        assertTrue(repo.data.value.txns.isEmpty())
    }

    @Test fun waitingExpenseRechecksBalanceAfterAnotherCommit() = runBlocking {
        val dao = MemoryDao()
        val repo = newRepo(dao).also { it.openUser(session) }
        repo.updateAndAwait { it.addTxn("Thu", 100_000, TxType.INCOME, "salary", "cash") }
        val form = AddTxnViewModel(repo, TxType.EXPENSE)
        form.onAmount("80000")
        dao.gate = CompletableDeferred()
        dao.entered = CompletableDeferred()
        val first = launch {
            repo.updateAndAwait { it.addTxn("Trả phí", 50_000, TxType.EXPENSE, "bills", "cash") }
        }
        withTimeout(5000) { dao.entered.await() }
        val pending = async(start = CoroutineStart.UNDISPATCHED) { form.save() }
        dao.gate!!.complete(Unit)
        first.join()
        assertFalse(pending.await())
        val shown = checkNotNull(form.pendingDeficit)
        assertEquals(-30_000L, shown.balanceAfter)
        assertEquals(50_000L, repo.data.value.totalBalance)
        assertEquals(50_000L, dao.stored.wallets.single().balance)

        repo.updateAndAwait { it.addTxn("Đi xe", 10_000, TxType.EXPENSE, "transport", "cash") }
        val writesBeforeConfirm = dao.writes
        assertFalse(form.save(shown))
        val updated = checkNotNull(form.pendingDeficit)
        assertEquals(-40_000L, updated.balanceAfter)
        assertEquals(writesBeforeConfirm, dao.writes)
        assertTrue(form.save(updated))
        assertEquals(writesBeforeConfirm + 1, dao.writes)
        repo.closeUser()
        repo.openUser(session)
        assertEquals(-40_000L, repo.data.value.totalBalance)
        assertEquals(80_000L, repo.data.value.txns.first().amount)
    }

    @Test fun queuedChangeCannotCrossLogout() = runBlocking {
        val dao = MemoryDao()
        val repo = newRepo(dao).also { it.openUser(session) }
        dao.gate = CompletableDeferred()
        dao.entered = CompletableDeferred()
        val first = launch { repo.updateAndAwait { it.addWallet("A", 100) } }
        withTimeout(5000) { dao.entered.await() }
        val logout = launch(start = CoroutineStart.UNDISPATCHED) { repo.closeUser() }
        val stale = async(start = CoroutineStart.UNDISPATCHED) {
            try {
                repo.updateAndAwait { it.addWallet("B", 200) }
                false
            } catch (_: IllegalStateException) {
                true
            }
        }
        dao.gate!!.complete(Unit)
        first.join()
        logout.join()
        assertTrue(stale.await())
        assertTrue(repo.data.value.wallets.isEmpty())
        assertTrue("A" in dao.walletNames())
        assertFalse("B" in dao.walletNames())
    }

    @Test fun monthlyScheduleAndBalanceRollBackAndRetryTogether() = runBlocking {
        val dao = MemoryDao()
        val repo = newRepo(dao).also { it.openUser(session) }
        val original = FinanceData(
            wallets = listOf(Wallet("a", "A", 100, "cash")),
            txns = listOf(Txn(1, "Thu", "salary", "a", amount = 100, type = TxType.INCOME,
                day = 20240131, nextRepeatDay = 20240229))
        )
        repo.updateAndAwait { original }
        dao.failWrites = true
        try {
            repo.updateAndAwait { it.postDueTransactions(20240229) }
            fail("Cần báo lỗi khi không lưu được kỳ mới")
        } catch (_: java.io.IOException) {
            assertEquals(original, repo.data.value)
        }
        dao.failWrites = false
        repo.updateAndAwait { it.postDueTransactions(20240229) }
        repo.closeUser()
        repo.openUser(session)
        val saved = repo.data.value
        assertEquals(200L, saved.totalBalance)
        assertEquals(20240331, saved.txns.last().nextRepeatDay)
        assertEquals(saved, saved.postDueTransactions(20240229))
    }

    @Test fun updateAndAwaitPersistsBeforeReturning() = runBlocking {
        val dao = MemoryDao()
        val repo = newRepo(dao).also { it.openUser(session) }

        repo.updateAndAwait { it.addWallet("Ví mới", 5_000) }

        assertTrue(repo.walletNames().contains("Ví mới"))
        assertTrue(dao.walletNames().contains("Ví mới")) // Room đã có ngay khi hàm trả về
    }

    @Test fun failedSaveRollsBackRam() = runBlocking {
        val dao = MemoryDao()
        val repo = newRepo(dao).also { it.openUser(session) }
        val before = repo.walletNames()
        dao.failWrites = true

        try {
            repo.updateAndAwait { it.addWallet("Ví lỗi", 1) }
            fail("phải ném lỗi khi Room không lưu được")
        } catch (e: java.io.IOException) {
            // mong đợi
        }

        assertEquals(before, repo.walletNames()) // RAM hoàn lại
        assertEquals(before, dao.walletNames()) // Room không đổi
    }

    @Test fun cancelledWhileSavingKeepsRamAndRoomConsistent() = runBlocking {
        val dao = MemoryDao()
        val repo = newRepo(dao).also { it.openUser(session) }
        dao.gate = CompletableDeferred()
        dao.entered = CompletableDeferred()

        val job = launch(Dispatchers.Default) { repo.updateAndAwait { it.addWallet("Ví hủy", 1) } }
        withTimeout(10_000) { dao.entered.await() } // đang ghi xuống Room
        job.cancel() // người dùng thoát màn hình giữa chừng
        dao.gate!!.complete(Unit)
        withTimeout(10_000) { job.join() }

        assertTrue(job.isCancelled)
        // Dù bị hủy, RAM và Room phải cùng một trạng thái (không được chỉ một bên có "Ví hủy").
        assertEquals(repo.walletNames(), dao.walletNames())
    }

    @Test fun cancelledWhileSavingThatFailsRollsBackBoth() = runBlocking {
        val dao = MemoryDao()
        val repo = newRepo(dao).also { it.openUser(session) }
        val before = repo.walletNames()
        dao.gate = CompletableDeferred()
        dao.entered = CompletableDeferred()
        dao.failWrites = true

        val job = launch(Dispatchers.Default) {
            try {
                repo.updateAndAwait { it.addWallet("Ví hủy", 1) }
            } catch (e: java.io.IOException) {
                // lỗi lưu là điều test này chủ ý tạo ra; không để nó làm hỏng scope của test
            }
        }
        withTimeout(10_000) { dao.entered.await() }
        job.cancel()
        dao.gate!!.complete(Unit)
        withTimeout(10_000) { job.join() }

        assertEquals(before, repo.walletNames())
        assertEquals(before, dao.walletNames())
    }

    @Test fun updateAndAwaitWithoutSessionFails() = runBlocking {
        val repo = newRepo(MemoryDao())
        try {
            repo.updateAndAwait { it.addWallet("x", 1) }
            fail("chưa đăng nhập thì phải báo lỗi")
        } catch (e: IllegalStateException) {
            assertFalse(repo.walletNames().contains("x"))
        }
    }
}
