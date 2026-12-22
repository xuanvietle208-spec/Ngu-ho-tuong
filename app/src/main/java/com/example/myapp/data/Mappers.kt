package com.example.myapp.data

import com.example.myapp.data.db.BudgetEntity
import com.example.myapp.data.db.CategoryEntity
import com.example.myapp.data.db.DbData
import com.example.myapp.data.db.GoalEntity
import com.example.myapp.data.db.GroupEntity
import com.example.myapp.data.db.GroupExpenseEntity
import com.example.myapp.data.db.MemberEntity
import com.example.myapp.data.db.PaidEntity
import com.example.myapp.data.db.TxnEntity
import com.example.myapp.data.db.WalletEntity
import com.example.myapp.domain.FinanceData
import com.example.myapp.domain.FinanceDate

/** Chuyển đổi giữa model và bảng Room. */
internal fun Txn.toRow(pos: Int) =
    TxnEntity(id, pos, title, categoryId, walletId, toWalletId, amount, type.name, day, nextRepeatDay)

fun FinanceData.toDb(): DbData {
    val members = mutableListOf<MemberEntity>()
    val expenses = mutableListOf<GroupExpenseEntity>()
    val paid = mutableListOf<PaidEntity>()
    val groupRows = groups.mapIndexed { gi, g ->
        g.members.forEachIndexed { i, m -> members += MemberEntity(g.id, i, m.id, m.name) }
        g.expenses.forEachIndexed { i, e ->
            expenses += GroupExpenseEntity(g.id, i, e.id, e.title, e.paidBy, e.amount, e.participants.joinToString(","))
        }
        g.paid.forEachIndexed { i, t -> paid += PaidEntity(g.id, i, t.from, t.to, t.amount) }
        GroupEntity(g.id, gi, g.name)
    }
    return DbData(
        wallets = wallets.mapIndexed { i, w -> WalletEntity(w.id, i, w.name, w.balance, w.iconKey) },
        txns = txns.mapIndexed { i, t -> t.toRow(i) },
        budgets = budgets.mapIndexed { i, b -> BudgetEntity(b.categoryId, i, b.limit) },
        goals = goals.mapIndexed { i, g -> GoalEntity(i, g.name, g.target, g.saved) },
        groups = groupRows, members = members, expenses = expenses, paid = paid,
        categories = categories.mapIndexed { i, c ->
            CategoryEntity(c.id, i, c.name, c.type.name, c.iconKey, c.colorHex)
        },
        lastId = lastId,
    )
}

fun DbData.toModel() = FinanceData(
    wallets = wallets.map { Wallet(it.id, it.name, it.balance, it.iconKey) },
    txns = txns.map {
        Txn(
            id = it.id,
            title = it.title,
            categoryId = it.categoryId,
            walletId = it.walletId,
            toWalletId = it.toWalletId,
            amount = it.amount,
            type = TxType.valueOf(it.type),
            day = FinanceDate.fromStoredDate(it.day),
            nextRepeatDay = it.nextRepeatDay
        )
    },
    budgets = budgets.map { Budget(it.categoryId, it.limitAmount) },
    goals = goals.map { Goal(it.name, it.target, it.saved) },
    groups = groups.map { g ->
        Group(
            g.id, g.name,
            members.filter { it.groupId == g.id }.map { Member(it.id, it.name) },
            expenses.filter { it.groupId == g.id }.map { GroupExpense(it.id, it.title, it.paidBy, it.amount, it.participants.split(",").filter { p -> p.isNotEmpty() }) },
            paid.filter { it.groupId == g.id }.map { Transfer(it.fromId, it.toId, it.amount) },
        )
    },
    categories = categories.map {
        Category(
            id = it.id,
            name = it.name,
            type = TxType.valueOf(it.type),
            iconKey = it.iconKey,
            colorHex = it.colorHex,
            pos = it.pos
        )
    },
    lastId = lastId,
).withIdFloor()
