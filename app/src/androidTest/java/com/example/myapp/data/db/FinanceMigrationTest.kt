package com.example.myapp.data.db

import com.example.myapp.data.TxType
import com.example.myapp.data.Txn
import com.example.myapp.data.Wallet
import com.example.myapp.data.toDb
import com.example.myapp.data.toModel
import com.example.myapp.domain.FinanceData
import kotlin.system.measureNanoTime
import android.content.Context
import android.database.sqlite.SQLiteException
import androidx.room.RoomDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class FinanceMigrationTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val fileName = "migration-test-${UUID.randomUUID()}.db"

    @After fun cleanup() { context.deleteDatabase(fileName) }

    private inline fun <T : RoomDatabase> T.withDatabase(block: (T) -> Unit) {
        try {
            block(this)
        } finally {
            close()
        }
    }

    // Cấu trúc cũ trước khi thêm bảng categories và cột nextRepeatDay.
    private fun seed(version: Int, users: Boolean = false, categories: Boolean = false) {
        context.openOrCreateDatabase(fileName, Context.MODE_PRIVATE, null).use { db ->
            db.execSQL("CREATE TABLE wallets (id TEXT NOT NULL PRIMARY KEY, pos INTEGER NOT NULL, name TEXT NOT NULL, balance INTEGER NOT NULL, iconKey TEXT NOT NULL)")
            db.execSQL("""CREATE TABLE txns (id INTEGER NOT NULL PRIMARY KEY, pos INTEGER NOT NULL,
                title TEXT NOT NULL, categoryId TEXT NOT NULL, walletId TEXT NOT NULL,
                toWalletId TEXT, amount INTEGER NOT NULL, type TEXT NOT NULL, day INTEGER NOT NULL)""")
            db.execSQL("CREATE TABLE budgets (categoryId TEXT NOT NULL PRIMARY KEY, pos INTEGER NOT NULL, limitAmount INTEGER NOT NULL)")
            db.execSQL("CREATE TABLE goals (pos INTEGER NOT NULL PRIMARY KEY, name TEXT NOT NULL, target INTEGER NOT NULL, saved INTEGER NOT NULL)")
            db.execSQL("CREATE TABLE groups (id TEXT NOT NULL PRIMARY KEY, pos INTEGER NOT NULL, name TEXT NOT NULL)")
            db.execSQL("CREATE TABLE members (groupId TEXT NOT NULL, pos INTEGER NOT NULL, id TEXT NOT NULL, name TEXT NOT NULL, PRIMARY KEY(groupId,pos))")
            db.execSQL("""CREATE TABLE group_expenses (groupId TEXT NOT NULL, pos INTEGER NOT NULL,
                id INTEGER NOT NULL, title TEXT NOT NULL, paidBy TEXT NOT NULL, amount INTEGER NOT NULL,
                participants TEXT NOT NULL, PRIMARY KEY(groupId,pos))""")
            db.execSQL("CREATE TABLE group_paid (groupId TEXT NOT NULL, pos INTEGER NOT NULL, fromId TEXT NOT NULL, toId TEXT NOT NULL, amount INTEGER NOT NULL, PRIMARY KEY(groupId,pos))")
            db.execSQL("INSERT INTO wallets VALUES ('cash',0,'Tiền mặt',-80000,'cash')")
            db.execSQL("INSERT INTO txns VALUES (21,0,'Ăn trưa','food','cash',NULL,80000,'EXPENSE',20250131)")
            db.execSQL("INSERT INTO goals VALUES (0,'Du lịch',200000,80000)")
            if (users) {
                db.execSQL("CREATE TABLE users (email TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, salt TEXT NOT NULL, hash TEXT NOT NULL)")
                db.execSQL("INSERT INTO users VALUES ('user@example.com','An','s','h')")
            }
            if (categories) {
                db.execSQL("CREATE TABLE categories (id TEXT NOT NULL PRIMARY KEY, pos INTEGER NOT NULL, name TEXT NOT NULL, type TEXT NOT NULL, iconKey TEXT NOT NULL, colorHex INTEGER NOT NULL)")
                db.execSQL("INSERT INTO categories VALUES ('food',0,'Bữa trưa','EXPENSE','food',123)")
            }
            db.version = version
        }
    }

    private suspend fun checkData(dao: DataDao, customCategory: Boolean = false) {
        val data = dao.load()
        assertEquals(-80000L, data.wallets.single().balance)
        assertEquals(80000L, data.goals.single().saved)
        assertEquals(21L, data.txns.single().id)
        // Migration khởi tạo bộ đếm id theo id lớn nhất đang có (giao dịch 21), không để về 0.
        assertEquals(21L, data.lastId)
        assertNull(data.txns.single().nextRepeatDay)
        if (customCategory) assertEquals("Bữa trưa", data.categories.single().name)
        else assertTrue(data.categories.isEmpty())
        dao.putTxns(listOf(data.txns.single().copy(nextRepeatDay = 20250228)))
        assertEquals(20250228, dao.txns().single().nextRepeatDay)
    }

    @Test fun personalV1ToV3() = runBlocking {
        seed(1)
        DataDatabase.build(context, fileName).withDatabase { checkData(it.dao()) }
    }

    @Test fun personalV2ToV3() = runBlocking {
        seed(2, categories = true)
        DataDatabase.build(context, fileName).withDatabase { checkData(it.dao(), customCategory = true) }
    }

    @Test fun legacyV1ToV4() = runBlocking {
        seed(1)
        AppDatabase.build(context, fileName).withDatabase { checkData(it.dao()) }
    }

    @Test fun legacyV2ToV4() = runBlocking {
        seed(2, users = true)
        AppDatabase.build(context, fileName).withDatabase {
            checkData(it.dao())
            assertEquals("An", it.users().user("user@example.com")?.name)
        }
    }

    @Test fun legacyV3ToV4() = runBlocking {
        seed(3, users = true, categories = true)
        AppDatabase.build(context, fileName).withDatabase { checkData(it.dao(), customCategory = true) }
    }

    @Test fun incrementalWritesMatchFullSnapshot() = runBlocking {
        DataDatabase.build(context, fileName).withDatabase { db ->
            val dao = db.dao()
            for (n in listOf(1_000, 10_000)) {
                val before = FinanceData(
                    wallets = listOf(Wallet("cash", "Ví", 100, "cash")),
                    txns = List(n) { Txn(it.toLong(), "Thu", "salary", "cash", amount = 1L, type = TxType.INCOME, day = 20240101) },
                )
                val after = before.addTxn("Thu", 50L, TxType.INCOME, "salary", "cash", day = 20240102)
                val full = mutableListOf<Long>()
                val delta = mutableListOf<Long>()
                repeat(4) {
                    dao.replaceAll(before.toDb())
                    val a = measureNanoTime { dao.replaceAll(after.toDb()) }
                    dao.replaceAll(before.toDb())
                    val b = measureNanoTime { dao.saveChanges(before, after) }
                    if (it > 0) { full.add(a); delta.add(b) }
                }
                android.util.Log.i("RoomPerf", "n=$n fullUs=" + full.sorted()[1] / 1000 + " deltaUs=" + delta.sorted()[1] / 1000)
                assertEquals(after, dao.load().toModel())
                val edited = after.updateTxnDay(10, 20240102)
                dao.saveChanges(after, edited)
                val deleted = edited.deleteTxn(edited.txns[25])
                dao.saveChanges(edited, deleted)
                assertEquals(deleted, dao.load().toModel())
                // toModel() nâng bộ đếm id lên ít nhất bằng id lớn nhất, nên dữ liệu mong đợi cũng phải vậy.
                val restored = before.copy(txns = before.txns.reversed(), lastId = deleted.lastId).withIdFloor()
                dao.saveChanges(deleted, restored)
                assertEquals(restored, dao.load().toModel())
            }
        }
    }

    @Test fun walletRollsBackIfIncrementalInsertFails() = runBlocking {
        DataDatabase.build(context, fileName).withDatabase { db ->
            val before = FinanceData(wallets = listOf(Wallet("cash", "Ví", 100, "cash")))
            db.dao().replaceAll(before.toDb())
            db.openHelper.writableDatabase.execSQL(
                "CREATE TRIGGER reject_txn BEFORE INSERT ON txns BEGIN SELECT RAISE(ABORT, 'test'); END"
            )
            try {
                db.dao().saveChanges(before, before.addTxn("Thu", 10L, TxType.INCOME, "salary", "cash"))
                fail("Phải trả lỗi")
            } catch (_: SQLiteException) {
                assertEquals(before, db.dao().load().toModel())
            }
        }
    }

    @Test fun failedInsertDoesNotEraseExistingRows() = runBlocking {
        seed(1)
        DataDatabase.build(context, fileName).withDatabase { db ->
            val original = db.dao().load()
            db.openHelper.writableDatabase.execSQL(
                "CREATE TRIGGER reject_txn BEFORE INSERT ON txns BEGIN SELECT RAISE(ABORT, 'test'); END"
            )
            try {
                db.dao().replaceAll(original)
                fail("Phải trả lỗi khi không thể ghi giao dịch")
            } catch (_: SQLiteException) {
                val after = db.dao().load()
                assertEquals(original.wallets, after.wallets)
                assertEquals(original.txns, after.txns)
                assertEquals(original.goals, after.goals)
            }
        }
    }
}
