package com.example.myapp

import com.example.myapp.data.ExpenseBook
import com.example.myapp.data.OnlineExpense
import com.example.myapp.data.Payment
import com.example.myapp.data.SharedGroup
import com.example.myapp.data.Transfer
import com.example.myapp.data.canRemove
import com.example.myapp.data.canExit
import com.example.myapp.data.summary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// Chặn công nợ phát sinh quanh việc mời thành viên ra khỏi nhóm, và nhóm đang xóa dở
class LedgerGuardTest {
    private val group = SharedGroup(
        id = "s1",
        name = "Nhóm phòng",
        ownerUid = "owner",
        memberUids = listOf("owner", "binh", "chi")
    )

    private fun book(
        rows: List<OnlineExpense> = emptyList(),
        payments: List<Payment> = emptyList()
    ) = ExpenseBook(uid = "owner", rows = rows, payments = payments)

    // Bình trả 60.000 chia cho Bình và Chi: Chi nợ Bình 30.000
    private val lunch = OnlineExpense(
        title = "Ăn trưa",
        amount = 60_000L,
        paidBy = "binh",
        participants = listOf("binh", "chi"),
        author = "binh"
    )

    // Chi đã trả đủ 30.000 và Bình đã xác nhận
    private val settled = Payment(
        id = "chi_0",
        transfer = Transfer("chi", "binh", 30_000L),
        status = "confirmed"
    )

    @Test fun leavingUsesFreshLedgerEvenIfTheOldViewWasSettled() {
        val before = book().copy(uid = "chi")
        val after = before.copy(rows = listOf(lunch))
        assertTrue(before.canExit(group, "chi"))
        assertFalse(after.canExit(group, "chi"))
        assertFalse(after.canExit(group, "binh"))
        assertEquals(30_000L, after.summary(group)!!.shares["chi"])
        assertFalse(after.copy(payments = listOf(settled.copy(status = "undo"))).canExit(group, "chi"))
        assertTrue(after.copy(payments = listOf(settled)).canExit(group, "chi"))
        assertFalse(before.canExit(group.copy(deleting = true), "chi"))
        assertFalse(book().canExit(group, "owner"))
    }

    @Test
    fun groupDocumentReadsLedgerRevAndDeletingFlag() {
        val base = mapOf(
            "name" to "Nhóm phòng",
            "ownerUid" to "owner",
            "memberUids" to listOf("owner", "binh")
        )

        val plain = SharedGroup.fromDocument("s1", base)
        assertEquals(0L, plain.ledgerRev)
        assertFalse(plain.deleting)

        // Firestore trả số nguyên dưới dạng Long (đôi khi Int)
        assertEquals(7L, SharedGroup.fromDocument("s1", base + ("ledgerRev" to 7L)).ledgerRev)
        assertEquals(3L, SharedGroup.fromDocument("s1", base + ("ledgerRev" to 3)).ledgerRev)

        assertTrue(SharedGroup.fromDocument("s1", base + ("deletingAt" to Any())).deleting)
    }

    @Test
    fun ledgerRevChangeMakesGroupsDifferent() {
        // Giao dịch mời ra so sánh nhóm vừa kiểm tra với nhóm trên máy chủ: bộ đếm đổi là phát hiện được
        assertNotEquals(group, group.copy(ledgerRev = 1L))
        assertEquals(group, group.copy())
    }

    @Test
    fun newExpenseBeforeKickBlocksRemoval() {
        // Sổ cũ chưa có khoản chi nào, nên Chi mời ra được
        assertTrue(book().canRemove(group, "chi"))

        // Ngay trước khi mời, Bình ghi thêm khoản chi có Chi: sổ mới nhất không cho mời nữa
        assertFalse(book(rows = listOf(lunch)).canRemove(group, "chi"))
        assertFalse(book(rows = listOf(lunch)).canRemove(group, "binh"))
    }

    @Test
    fun pendingPaymentBeforeKickBlocksRemoval() {
        val pending = settled.copy(status = "pending")

        assertFalse(book(rows = listOf(lunch), payments = listOf(pending)).canRemove(group, "chi"))
    }

    @Test
    fun settledMemberCanBeRemoved() {
        assertTrue(book(rows = listOf(lunch), payments = listOf(settled)).canRemove(group, "chi"))
    }

    @Test
    fun expenseOfAMemberWhoLeftCannotBeVoided() {
        // Sau khi Chi bị mời ra, Chi vẫn nằm trong ledgerUids nhưng không còn là thành viên
        val afterKick = group.copy(
            memberUids = listOf("owner", "binh"),
            ledgerUids = listOf("owner", "binh", "chi")
        )

        assertTrue(lunch.canVoid(group, "binh"))
        assertFalse(lunch.canVoid(afterKick, "binh"))
    }

    @Test
    fun expenseWhosePayerLeftCannotBeVoided() {
        val afterKick = group.copy(memberUids = listOf("owner", "chi"))

        assertFalse(lunch.canVoid(afterKick, "binh"))
    }

    @Test
    fun voidingNeedsTheAuthorOrOwnerAndAnActiveExpense() {
        assertFalse(lunch.canVoid(group, "chi"))
        assertFalse(lunch.copy(voided = true).canVoid(group, "binh"))

        // Khoản chi không dính tới người đã rời vẫn hủy được
        val afterKick = group.copy(memberUids = listOf("owner", "binh"))
        val solo = lunch.copy(participants = listOf("binh"))
        assertTrue(solo.canVoid(afterKick, "binh"))
    }

    @Test
    fun ownerCanVoidAnExpenseRecordedByAMember() {
        assertTrue(lunch.canVoid(group, "owner"))
        assertFalse(lunch.copy(voided = true).canVoid(group, "owner"))

        // Có người đã rời nhóm thì chủ nhóm cũng không hủy được
        val afterKick = group.copy(memberUids = listOf("owner", "binh"))
        assertFalse(lunch.canVoid(afterKick, "owner"))
    }
}
