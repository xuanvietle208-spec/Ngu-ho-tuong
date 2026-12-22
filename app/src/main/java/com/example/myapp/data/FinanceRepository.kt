package com.example.myapp.data

import android.content.Context
import com.example.myapp.data.db.DataDao
import com.example.myapp.data.db.DataDatabase
import com.example.myapp.data.db.LAST_ID
import com.example.myapp.data.db.MetaEntity
import com.example.myapp.domain.FinanceData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Dữ liệu đã ghi thành công của người dùng hiện tại. */
interface FinanceRepository {
    val data: StateFlow<FinanceData>

    /** Chỉ công bố dữ liệu sau khi Room ghi xong. Lỗi ghi được trả về cho nơi gọi. */
    suspend fun updateAndAwait(change: (FinanceData) -> FinanceData)

    suspend fun openUser(session: Session)
    suspend fun closeUser()
}

class RoomFinanceRepository private constructor(
    private val context: Context?,
    private val daoFor: ((uid: String) -> DataDao)?,
) : FinanceRepository {
    constructor(context: Context) : this(context.applicationContext, null)
    internal constructor(daoFor: (String) -> DataDao) : this(null, daoFor)

    private var database: DataDatabase? = null

    private val state = MutableStateFlow(FinanceData())
    override val data = state.asStateFlow()
    private val dbMutex = Mutex()

    // Mỗi lần đăng nhập tạo phiên mới, kể cả khi Room dùng lại cùng DAO.
    private class Store(val dao: DataDao)
    @Volatile private var active: Store? = null

    override suspend fun updateAndAwait(change: (FinanceData) -> FinanceData) {
        val store = checkNotNull(active) { "Chưa đăng nhập" }
        dbMutex.withLock {
            currentCoroutineContext().ensureActive()
            check(active === store) { "Phiên đăng nhập đã thay đổi" }
            val before = state.value
            val after = change(before)
            if (after === before) return

            // Không để việc đóng màn hình ngắt giữa lúc commit và cập nhật StateFlow.
            withContext(Dispatchers.IO + NonCancellable) {
                if (after != before) {
                    store.dao.saveChanges(before, after)
                    state.value = after
                }
            }
        }
    }

    override suspend fun openUser(session: Session) = withContext(Dispatchers.IO) {
        require(session.uid.isNotBlank()) { "Firebase UID không hợp lệ" }
        dbMutex.withLock {
            clearSession()
            try {
                val dao = daoFor?.invoke(session.uid) ?: DataDatabase.forUser(checkNotNull(context), session.uid)
                    .also { database = it }.dao()
                val saved = dao.load()
                val userData = if (
                    saved.wallets.isEmpty() && saved.txns.isEmpty() &&
                    saved.budgets.isEmpty() && saved.goals.isEmpty() &&
                    saved.groups.isEmpty() && saved.members.isEmpty() &&
                    saved.expenses.isEmpty() && saved.paid.isEmpty() &&
                    saved.categories.isEmpty()
                ) {
                    createInitialData().also { dao.replaceAll(it.toDb()) }
                } else {
                    saved.toModel().also {
                        // Ghi lại bộ đếm nếu bản lưu chưa có hoặc thấp hơn id đang dùng, để lần mở sau
                        // không phụ thuộc vào việc giao dịch có id lớn nhất còn tồn tại hay không.
                        if (it.lastId != saved.lastId) dao.putMeta(MetaEntity(LAST_ID, it.lastId))
                    }
                }
                active = Store(dao)
                state.value = userData
            } finally {
                if (active == null) clearSession()
            }
        }
    }

    override suspend fun closeUser() = withContext(Dispatchers.IO) { dbMutex.withLock { clearSession() } }

    private fun clearSession() {
        active = null
        state.value = FinanceData()
        database?.close()
        database = null
    }
}
