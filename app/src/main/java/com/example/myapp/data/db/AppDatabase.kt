package com.example.myapp.data.db

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.myapp.data.Txn
import com.example.myapp.data.toDb
import com.example.myapp.data.toRow
import com.example.myapp.domain.FinanceData
import java.security.MessageDigest

// Cột `pos` giữ nguyên thứ tự phần tử trong danh sách giao diện.

//thêm danh mục chi tiêu
@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val pos: Int,
    val name: String,
    val type: String,
    val iconKey: String,
    val colorHex: Long,
)
@Entity(tableName = "wallets")
data class WalletEntity(@PrimaryKey val id: String, val pos: Int, val name: String, val balance: Long, val iconKey: String)

@Entity(tableName = "txns")
data class TxnEntity(
    @PrimaryKey val id: Long, val pos: Int, val title: String, val categoryId: String,
    val walletId: String, val toWalletId: String?, val amount: Long, val type: String, val day: Int,
    val nextRepeatDay: Int? = null,
)

@Entity(tableName = "budgets")
data class BudgetEntity(@PrimaryKey val categoryId: String, val pos: Int, val limitAmount: Long)

@Entity(tableName = "goals")
data class GoalEntity(@PrimaryKey val pos: Int, val name: String, val target: Long, val saved: Long)

@Entity(tableName = "groups")
data class GroupEntity(@PrimaryKey val id: String, val pos: Int, val name: String)

@Entity(tableName = "members", primaryKeys = ["groupId", "pos"])
data class MemberEntity(val groupId: String, val pos: Int, val id: String, val name: String)

@Entity(tableName = "group_expenses", primaryKeys = ["groupId", "pos"])
data class GroupExpenseEntity(
    val groupId: String, val pos: Int, val id: Long, val title: String,
    val paidBy: String, val amount: Long, val participants: String,
)

@Entity(tableName = "group_paid", primaryKeys = ["groupId", "pos"])
data class PaidEntity(val groupId: String, val pos: Int, val fromId: String, val toId: String, val amount: Long)

/** Giá trị đơn lẻ của tài khoản. Hiện có "lastId": id lớn nhất đã cấp, không giảm khi xóa dữ liệu. */
@Entity(tableName = "meta")
data class MetaEntity(@PrimaryKey val name: String, val num: Long)

internal const val LAST_ID = "lastId"

@Entity(tableName = "users")
data class UserEntity(@PrimaryKey val email: String, val name: String, val salt: String, val hash: String)

/** Toàn bộ dữ liệu cần lưu, dùng để đọc/ghi một lần trong một giao dịch. */
data class DbData(
    val wallets: List<WalletEntity>, val txns: List<TxnEntity>, val budgets: List<BudgetEntity>,
    val goals: List<GoalEntity>, val groups: List<GroupEntity>, val members: List<MemberEntity>,
    val expenses: List<GroupExpenseEntity>, val paid: List<PaidEntity>,
    val categories: List<CategoryEntity> = emptyList(),
    val lastId: Long = 0L,
)

@Dao
abstract class DataDao {
    @Query("SELECT * FROM wallets ORDER BY pos") abstract suspend fun wallets(): List<WalletEntity>
    @Query("SELECT * FROM txns ORDER BY pos") abstract suspend fun txns(): List<TxnEntity>
    @Query("SELECT * FROM budgets ORDER BY pos") abstract suspend fun budgets(): List<BudgetEntity>
    @Query("SELECT * FROM goals ORDER BY pos") abstract suspend fun goals(): List<GoalEntity>
    @Query("SELECT * FROM groups ORDER BY pos") abstract suspend fun groups(): List<GroupEntity>
    @Query("SELECT * FROM members ORDER BY groupId, pos") abstract suspend fun members(): List<MemberEntity>
    @Query("SELECT * FROM group_expenses ORDER BY groupId, pos") abstract suspend fun expenses(): List<GroupExpenseEntity>
    @Query("SELECT * FROM group_paid ORDER BY groupId, pos") abstract suspend fun paid(): List<PaidEntity>
    @Query("SELECT * FROM categories ORDER BY pos") abstract suspend fun categories(): List<CategoryEntity>
    @Query("SELECT num FROM meta WHERE name = 'lastId'") abstract suspend fun lastId(): Long?

    @Insert(onConflict = OnConflictStrategy.REPLACE) abstract suspend fun putWallets(l: List<WalletEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) abstract suspend fun putTxns(l: List<TxnEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) abstract suspend fun putBudgets(l: List<BudgetEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) abstract suspend fun putGoals(l: List<GoalEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) abstract suspend fun putGroups(l: List<GroupEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) abstract suspend fun putMembers(l: List<MemberEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) abstract suspend fun putExpenses(l: List<GroupExpenseEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) abstract suspend fun putPaid(l: List<PaidEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) abstract suspend fun putCategories(l: List<CategoryEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) abstract suspend fun putMeta(m: MetaEntity)

    @Query("DELETE FROM wallets") abstract suspend fun clearWallets()
    @Query("DELETE FROM txns") abstract suspend fun clearTxns()
    @Query("DELETE FROM budgets") abstract suspend fun clearBudgets()
    @Query("DELETE FROM goals") abstract suspend fun clearGoals()
    @Query("DELETE FROM groups") abstract suspend fun clearGroups()
    @Query("DELETE FROM members") abstract suspend fun clearMembers()
    @Query("DELETE FROM group_expenses") abstract suspend fun clearExpenses()
    @Query("DELETE FROM group_paid") abstract suspend fun clearPaid()
    @Query("DELETE FROM categories") abstract suspend fun clearCategories()

    @Transaction
    open suspend fun load() = DbData(wallets(), txns(), budgets(), goals(), groups(), members(), expenses(), paid(), categories(), lastId() ?: 0L)

    @Query("SELECT MIN(pos) FROM txns") abstract suspend fun firstPosition(): Int?
    @Query("SELECT pos FROM txns WHERE id = :id") abstract suspend fun positionOf(id: Long): Int?
    @Query("DELETE FROM txns WHERE id = :id") abstract suspend fun deleteTxn(id: Long): Int

    // Chỉ ghi các bảng thay đổi. Giữ số dư và lịch sử trong cùng một giao dịch SQLite.
    @Transaction
    open suspend fun saveChanges(before: FinanceData, after: FinanceData) {
        if (before.groups != after.groups) return replaceAll(after.toDb())
        if (before.lastId != after.lastId) putMeta(MetaEntity(LAST_ID, after.lastId))
        if (before.wallets != after.wallets) {
            val old = before.wallets
            val removed = old.any { w -> after.wallets.none { it.id == w.id } }
            if (removed) clearWallets()
            putWallets(after.wallets.mapIndexedNotNull { i, w ->
                if (!removed && w == old.getOrNull(i)) null
                else WalletEntity(w.id, i, w.name, w.balance, w.iconKey)
            })
        }
        if (before.txns !== after.txns) saveTransactions(before.txns, after.txns)
        if (before.budgets != after.budgets) {
            clearBudgets()
            putBudgets(after.budgets.mapIndexed { i, b -> BudgetEntity(b.categoryId, i, b.limit) })
        }
        if (before.goals != after.goals) {
            clearGoals()
            putGoals(after.goals.mapIndexed { i, g -> GoalEntity(i, g.name, g.target, g.saved) })
        }
        if (before.categories != after.categories) {
            clearCategories()
            putCategories(after.categories.mapIndexed { i, c ->
                CategoryEntity(c.id, i, c.name, c.type.name, c.iconKey, c.colorHex)
            })
        }
    }

    // pos chỉ cần giữ thứ tự. Chèn đầu và xóa không đánh lại số hàng nghìn dòng cũ.
    private suspend fun saveTransactions(old: List<Txn>, rows: List<Txn>) {
        val added = rows.size - old.size
        if (added > 0 && old.indices.all { old[it] == rows[it + added] }) {
            val start = (firstPosition() ?: 0).toLong() - added
            if (start >= Int.MIN_VALUE) {
                putTxns(List(added) { rows[it].toRow(start.toInt() + it) })
                return
            }
        }
        if (added == -1) {
            val i = rows.indices.firstOrNull { rows[it] != old[it] } ?: rows.size
            if ((i until rows.size).all { rows[it] == old[it + 1] }) {
                check(deleteTxn(old[i].id) == 1)
                return
            }
        }
        if (added == 0) {
            val i = rows.indices.firstOrNull { rows[it] != old[it] } ?: return
            if (old[i].id == rows[i].id && (i + 1 until rows.size).all { rows[it] == old[it] }) {
                putTxns(listOf(rows[i].toRow(checkNotNull(positionOf(rows[i].id)))))
                return
            }
        }
        // Khôi phục, sắp xếp lại hoặc ghi bù nhiều kỳ.
        clearTxns()
        putTxns(rows.mapIndexed { i, t -> t.toRow(i) })
    }

    @Transaction
    open suspend fun replaceAll(d: DbData) {
        clearWallets(); clearTxns(); clearBudgets(); clearGoals(); clearGroups(); clearMembers(); clearExpenses(); clearPaid(); clearCategories()
        putWallets(d.wallets); putTxns(d.txns); putBudgets(d.budgets); putGoals(d.goals)
        putGroups(d.groups); putMembers(d.members); putExpenses(d.expenses); putPaid(d.paid); putCategories(d.categories)
        putMeta(MetaEntity(LAST_ID, d.lastId))
    }
}

// Hai database dùng chung bảng tài chính nhưng có số phiên bản khác nhau.
internal class AddCategories(from: Int) : Migration(from, from + 1) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS categories (
                id TEXT NOT NULL PRIMARY KEY,
                pos INTEGER NOT NULL,
                name TEXT NOT NULL,
                type TEXT NOT NULL,
                iconKey TEXT NOT NULL,
                colorHex INTEGER NOT NULL
            )""".trimIndent()
        )
    }
}

// Bộ đếm id lưu riêng để id đã xóa không bị cấp lại. Khởi tạo ngay theo id lớn nhất của giao dịch và ví
// (id ví có dạng "w<số>"), để xóa giao dịch lớn nhất trước khi thêm gì mới cũng không làm id bị cấp lại.
internal class AddMeta(from: Int) : Migration(from, from + 1) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `meta` (`name` TEXT NOT NULL, `num` INTEGER NOT NULL, PRIMARY KEY(`name`))")
        db.execSQL(INIT_LAST_ID)
    }

    companion object {
        internal const val INIT_LAST_ID =
            "INSERT OR REPLACE INTO meta (name, num) SELECT 'lastId', MAX(" +
                "COALESCE((SELECT MAX(id) FROM txns), 0), " +
                "COALESCE((SELECT MAX(CASE WHEN id LIKE 'w%' THEN CAST(SUBSTR(id, 2) AS INTEGER) " +
                "ELSE CAST(id AS INTEGER) END) FROM wallets), 0))"
    }
}

internal class AddMonthlySchedule(from: Int) : Migration(from, from + 1) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE txns ADD COLUMN nextRepeatDay INTEGER")
    }
}

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `users` (`email` TEXT NOT NULL, `name` TEXT NOT NULL, `salt` TEXT NOT NULL, `hash` TEXT NOT NULL, PRIMARY KEY(`email`))")
    }
}

@Dao
interface UserDao {
    @Query("SELECT * FROM users WHERE email = :email") suspend fun user(email: String): UserEntity?
    @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun addUser(u: UserEntity)
}

/** Cơ sở dữ liệu tài khoản (và dữ liệu cũ trước khi tách theo user, chỉ để chuyển sang user đầu tiên). */
@Database(
    entities = [
        WalletEntity::class, TxnEntity::class, BudgetEntity::class, GoalEntity::class,
        GroupEntity::class, MemberEntity::class, GroupExpenseEntity::class, PaidEntity::class,
        UserEntity::class, CategoryEntity::class, MetaEntity::class,
    ],
    version = 5,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): DataDao
    abstract fun users(): UserDao

    companion object {
        @Volatile private var instance: AppDatabase? = null
        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: build(context, "finance.db").also { instance = it }
        }

        internal fun build(context: Context, fileName: String): AppDatabase =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, fileName)
                .addMigrations(MIGRATION_1_2, AddCategories(2), AddMonthlySchedule(3), AddMeta(4))
                .build()
    }
}

/** Dữ liệu tài chính của MỘT người dùng: mỗi tài khoản có một file database riêng. */
@Database(
    entities = [
        WalletEntity::class, TxnEntity::class, BudgetEntity::class, GoalEntity::class,
        GroupEntity::class, MemberEntity::class, GroupExpenseEntity::class, PaidEntity::class, CategoryEntity::class,
        MetaEntity::class,
    ],
    version = 4,
    exportSchema = false,
)
abstract class DataDatabase : RoomDatabase() {
    abstract fun dao(): DataDao

    companion object {
        internal fun databaseName(uid: String): String {
            require(uid.isNotBlank()) {
                "Firebase UID không được để trống"
            }

            val bytes = MessageDigest
                .getInstance("SHA-256")
                .digest(uid.toByteArray(Charsets.UTF_8))

            val hash = bytes.joinToString("") {
                "%02x".format(it)
            }

            return "finance_uid_$hash.db"
        }

        fun forUser(context: Context, uid: String): DataDatabase = build(context, databaseName(uid))

        internal fun build(context: Context, fileName: String): DataDatabase =
            Room.databaseBuilder(context.applicationContext, DataDatabase::class.java, fileName)
                .addMigrations(AddCategories(1), AddMonthlySchedule(2), AddMeta(3))
                .build()
    }
}
