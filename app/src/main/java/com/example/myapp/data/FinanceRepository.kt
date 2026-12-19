package com.example.myapp.data

import android.content.Context
import android.util.Log
import com.example.myapp.data.db.DataDao
import com.example.myapp.data.db.DataDatabase
import com.example.myapp.domain.FinanceData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.coroutines.cancellation.CancellationException

/** Nguồn dữ liệu duy nhất cho các ViewModel. */
interface FinanceRepository {
    val data: StateFlow<FinanceData>
    fun update(change: (FinanceData) -> FinanceData)

    /**
     * Như [update] nhưng chỉ trả về khi dữ liệu đã được lưu xuống Room.
     * Nếu không lưu được thì hoàn lại dữ liệu cũ rồi ném lỗi, để nơi gọi không báo thành công sai.
     */
    suspend fun updateAndAwait(change: (FinanceData) -> FinanceData) {
        update(change)
    }

    /** Nạp dữ liệu tài chính theo Firebase UID. */
    suspend fun openUser(session: Session)

    /** Lưu dữ liệu còn lại và giải phóng phiên hiện tại. */
    suspend fun closeUser()
}

class RoomFinanceRepository(
    /** Mở DAO của tài khoản theo Firebase UID (tách ra để kiểm thử mà không cần Android). */
    private val daoFor: (uid: String) -> DataDao,
) : FinanceRepository {
    constructor(context: Context) : this({ uid -> DataDatabase.forUser(context, uid).dao() })

    private val state = MutableStateFlow(FinanceData())
    override val data = state.asStateFlow()
    private val scope = CoroutineScope(
        SupervisorJob() + Dispatchers.IO
    )

    /** Đồng bộ các thao tác với database **/
    private val dbMutex = Mutex()

    /** Bảo vệ việc thay đổi trạng thái trong RAM **/
    private val stateLock = Any()

    /** DAO của tài khoản đang đăng nhập **/
    private var currentDao: DataDao? = null

    /** Dữ liệu gần nhất đã ghi thành công **/
    private var lastSaved: FinanceData? = null

    override fun update(change: (FinanceData) -> FinanceData) {
        val dao = synchronized(stateLock) {
            val activeDao = currentDao ?: return
            state.value = change(state.value)
            activeDao
        }

        scope.launch {
            try {
                dbMutex.withLock {
                    if (currentDao === dao) {
                        saveIfChanged(dao, state.value)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(
                    "FinanceRepository",
                    "Không thể lưu dữ liệu",
                    e
                )
            }
        }
    }

    override suspend fun updateAndAwait(change: (FinanceData) -> FinanceData) {
        withContext(Dispatchers.IO) {
            ensureActive() // đã bị hủy thì không đụng vào dữ liệu

            val (dao, before, after) = synchronized(stateLock) {
                val active = currentDao ?: throw IllegalStateException("Chưa đăng nhập")
                val old = state.value
                val new = change(old)
                state.value = new
                Triple(active, old, new)
            }

            // Từ đây RAM đã đổi, nên việc ghi Room (và hoàn lại nếu lỗi) phải làm cho xong dù coroutine
            // bị hủy. Nếu dừng giữa chừng thì RAM và Room sẽ lệch nhau: RAM có dữ liệu khôi phục mà Room
            // chưa có, hoặc ngược lại. Việc hủy được áp dụng ngay sau khối này.
            withContext(NonCancellable) {
                try {
                    dbMutex.withLock {
                        check(currentDao === dao) { "Phiên đăng nhập đã thay đổi" }
                        saveIfChanged(dao, state.value)
                    }
                } catch (e: Exception) {
                    synchronized(stateLock) {
                        // Chỉ hoàn lại nếu chưa có thay đổi nào khác chen vào.
                        if (currentDao === dao && state.value === after) state.value = before
                    }
                    throw e
                }
            }
        }
    }

    private suspend fun saveIfChanged(
        dao: DataDao,
        snapshot: FinanceData
    ) {
        if (snapshot == lastSaved) return

        dao.replaceAll(snapshot.toDb())

        lastSaved = snapshot
    }

    override suspend fun openUser(session: Session) = withContext(Dispatchers.IO) {
        require(session.uid.isNotBlank()) {
            "Firebase UID không hợp lệ"
        }

        dbMutex.withLock {
            // Lưu dữ liệu và đóng phiên trước
            flushAndClear()

            // Mở database theo UID
            val dao = daoFor(session.uid)

            val saved = dao.load()

            val userData = if (
                saved.wallets.isEmpty() &&
                saved.txns.isEmpty() &&
                saved.budgets.isEmpty() &&
                saved.goals.isEmpty() &&
                saved.groups.isEmpty() &&
                saved.members.isEmpty() &&
                saved.expenses.isEmpty() &&
                saved.paid.isEmpty() &&
                saved.categories.isEmpty()
            ) {
                val initialData = createInitialData()

                dao.replaceAll(initialData.toDb())

                initialData
            } else {
                saved.toModel()
            }

            synchronized(stateLock) {
                currentDao = dao
                lastSaved = userData
                state.value = userData
            }
        }
    }

    override suspend fun closeUser() {
        withContext(Dispatchers.IO) {
            dbMutex.withLock {
                flushAndClear()
            }
        }
    }

    private suspend fun flushAndClear() {

        val dao = currentDao ?: return

        while (true) {
            val snapshot = state.value

            saveIfChanged(dao, snapshot)

            synchronized(stateLock) {
                if (state.value === snapshot) {

                    currentDao = null
                    lastSaved = null

                    state.value = FinanceData()

                    return
                }
            }
        }
    }
}
