package com.example.myapp

import com.example.myapp.data.ExpenseBook
import com.example.myapp.data.GroupExpense
import com.example.myapp.data.OnlineExpense
import com.example.myapp.data.Payment
import com.example.myapp.data.SharedGroup
import com.example.myapp.data.Transfer
import com.example.myapp.data.canRemove
import com.example.myapp.domain.Catalog
import com.example.myapp.domain.FinanceData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

// Sửa, xóa nhóm trên máy và điều kiện chủ nhóm online mời thành viên ra
class GroupManageTest {
    private fun twoGroups(): FinanceData = FinanceData()
        .createLocalGroup("g1", "Đi Sapa", "An", listOf("Bình", "Chi"))
        .createLocalGroup("g2", "Tiền nhà", "An", listOf("Dũng"))
        .addGroupExpense(
            "g1",
            GroupExpense(1L, "Ăn trưa", Catalog.ME, 90_000L, listOf(Catalog.ME, "n1", "n2"))
        )

    @Test
    fun renameKeepsMembersAndExpenses() {
        val before = twoGroups()
        val after = before.renameLocalGroup("g1", "  Đi Đà Lạt  ")

        val renamed = after.group("g1")!!
        assertEquals("Đi Đà Lạt", renamed.name)
        assertEquals(before.group("g1")!!.members, renamed.members)
        assertEquals(before.group("g1")!!.expenses, renamed.expenses)
        assertEquals(before.group("g2"), after.group("g2"))
    }

    @Test
    fun renameRejectsBlankAndTooLong() {
        val data = twoGroups()

        assertThrows(IllegalArgumentException::class.java) {
            data.renameLocalGroup("g1", "   ")
        }
        assertThrows(IllegalArgumentException::class.java) {
            data.renameLocalGroup("g1", "a".repeat(101))
        }
        assertThrows(IllegalArgumentException::class.java) {
            data.renameLocalGroup("khong-co", "Tên mới")
        }
    }

    @Test
    fun deleteRemovesOnlyThatGroup() {
        val after = twoGroups().deleteLocalGroup("g1")

        assertEquals(null, after.group("g1"))
        assertEquals(listOf("g2"), after.groups.map { it.id })
    }

    @Test
    fun deleteUnknownGroupFails() {
        assertThrows(IllegalArgumentException::class.java) {
            twoGroups().deleteLocalGroup("khong-co")
        }
    }

    private val group = SharedGroup(
        id = "s1",
        name = "Nhóm phòng",
        ownerUid = "owner",
        memberUids = listOf("owner", "binh", "chi")
    )

    private fun book(
        uid: String = "owner",
        rows: List<OnlineExpense> = emptyList(),
        payments: List<Payment> = emptyList()
    ) = ExpenseBook(
        uid = uid,
        names = mapOf("owner" to "An", "binh" to "Bình", "chi" to "Chi"),
        rows = rows,
        payments = payments
    )

    // Bình trả 60.000 cho cả Bình và Chi, nên Chi nợ Bình 30.000
    private val lunch = OnlineExpense(
        title = "Ăn trưa",
        amount = 60_000L,
        paidBy = "binh",
        participants = listOf("binh", "chi"),
        author = "binh"
    )

    @Test
    fun ownerCanRemoveSettledMember() {
        assertTrue(book().canRemove(group, "binh"))
    }

    @Test
    fun onlyOwnerCanRemoveAndNeverTheOwner() {
        assertFalse(book(uid = "binh").canRemove(group, "chi"))
        assertFalse(book().canRemove(group, "owner"))
        assertFalse(book().canRemove(group, "nguoi-la"))
    }

    @Test
    fun memberWithDebtCannotBeRemoved() {
        val withDebt = book(rows = listOf(lunch))

        assertFalse(withDebt.canRemove(group, "binh"))
        assertFalse(withDebt.canRemove(group, "chi"))
    }

    @Test
    fun voidedExpenseDoesNotBlockRemoval() {
        val voided = book(rows = listOf(lunch.copy(voided = true)))

        assertTrue(voided.canRemove(group, "chi"))
    }

    @Test
    fun confirmedPaymentSettlesDebt() {
        val paid = book(
            rows = listOf(lunch),
            payments = listOf(Payment("chi_0", Transfer("chi", "binh", 30_000L), "confirmed"))
        )

        assertTrue(paid.canRemove(group, "chi"))
        assertTrue(paid.canRemove(group, "binh"))
    }

    @Test
    fun pendingPaymentBlocksRemoval() {
        val pending = book(
            payments = listOf(Payment("chi_0", Transfer("chi", "binh", 10_000L), "pending"))
        )

        assertFalse(pending.canRemove(group, "chi"))
        assertFalse(pending.canRemove(group, "binh"))
    }
}
