package com.example.myapp

import com.example.myapp.data.SampleData
import com.example.myapp.data.toDb
import com.example.myapp.data.toModel
import org.junit.Assert.assertEquals
import org.junit.Test
import com.example.myapp.data.Goal
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse

class GoalTest {
    private val data = SampleData

    @Test
    fun depositSuccessfully() {

        val result = data.deposit(
            0,
            "cash",
            500_000
        )

        assertEquals(
            data.goals[0].saved + 500_000,
            result.goals[0].saved
        )

        assertEquals(
            data.totalBalance - 500_000,
            result.totalBalance
        )
    }

    @Test
    fun depositDeductsCorrectWallet() {

        val result = data.deposit(
            0,
            "vcb",
            1_000_000
        )

        val oldWallet = data.wallets.first {
            it.id == "vcb"
        }

        val newWallet = result.wallets.first {
            it.id == "vcb"
        }

        assertEquals(
            oldWallet.balance - 1_000_000,
            newWallet.balance
        )

        assertEquals(
            data.wallets.filter { it.id != "vcb" },
            result.wallets.filter { it.id != "vcb" }
        )
    }

    @Test
    fun depositKeepsTotalAssets() {

        val result = data.deposit(
            0,
            "cash",
            500_000
        )

        assertEquals(
            data.totalAssets,
            result.totalAssets
        )
    }

    @Test
    fun depositDoesNotChangeReports() {

        val result = data.deposit(
            0,
            "cash",
            500_000
        )

        assertEquals(data.txns, result.txns)

        assertEquals(
            data.totalExpense,
            result.totalExpense
        )

        assertEquals(
            data.totalIncome,
            result.totalIncome
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectZeroDeposit() {
        data.deposit(0, "cash", 0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectNegativeDeposit() {
        data.deposit(0, "cash", -100_000)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectInsufficientBalance() {
        data.deposit(0, "cash", 3_000_000)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectUnknownWallet() {
        data.deposit(0, "unknown", 100_000)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectUnknownGoal() {
        data.deposit(99, "cash", 100_000)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectDepositExceedingTarget() {

        val goal = data.goals[0]

        val remaining = goal.target - goal.saved

        data.deposit(
            0,
            "vcb",
            remaining + 1
        )
    }

    @Test
    fun completeGoalSuccessfully() {

        val goal = data.goals[0]

        val remaining = goal.target - goal.saved

        val result = data.deposit(
            0,
            "vcb",
            remaining
        )

        assertEquals(
            goal.target,
            result.goals[0].saved
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectDepositIntoCompletedGoal() {

        val goal = data.goals[0]

        val remaining = goal.target - goal.saved

        val completed = data.deposit(
            0,
            "vcb",
            remaining
        )

        completed.deposit(
            0,
            "cash",
            100_000
        )
    }

    @Test
    fun depositKeepsOtherGoalsUnchanged() {

        val result = data.deposit(
            0,
            "cash",
            100_000
        )

        assertEquals(
            data.goals[1],
            result.goals[1]
        )
    }

    @Test
    fun databaseMappingKeepsDeposit() {

        val updated = data.deposit(
            0,
            "cash",
            500_000
        )

        val restored = updated.toDb().toModel()

        assertEquals(updated.wallets, restored.wallets)
        assertEquals(updated.goals, restored.goals)
        assertEquals(updated.totalAssets, restored.totalAssets)
    }

    @Test
    fun createGoalSuccessfully() {

        val result = data.addGoal(
            "Mua điện thoại",
            15_000_000
        )

        val goal = result.goals.last()

        assertEquals("Mua điện thoại", goal.name)
        assertEquals(15_000_000L, goal.target)
        assertEquals(0L, goal.saved)

        assertEquals(
            data.goals.size + 1,
            result.goals.size
        )
    }

    @Test
    fun createGoalKeepsTotalAssets() {

        val result = data.addGoal(
            "Du lịch",
            5_000_000
        )

        assertEquals(data.totalAssets, result.totalAssets)
        assertEquals(data.wallets, result.wallets)
        assertEquals(data.txns, result.txns)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectBlankGoalName() {
        data.addGoal("    ", 1_000_000)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectZeroGoalTarget() {
        data.addGoal("Laptop", 0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectNegativeGoalTarget() {
        data.addGoal("Laptop", -1_000_000)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectTooLargeGoalTarget() {
        data.addGoal("Laptop", 1_000_000_000_000L)
    }

    @Test
    fun calculateGoalProgress() {
        val goal = Goal(
            "Laptop",
            20_000_000,
            5_000_000
        )
        assertEquals(15_000_000L, goal.remaining)
        assertEquals(25, goal.percentage)
        assertEquals(0.25f, goal.progress, 0.001f)
        assertFalse(goal.isCompleted)
    }

    @Test
    fun completedGoalStatus() {
        val goal = Goal(
            "Laptop",
            20_000_000,
            20_000_000
        )
        assertEquals(0L, goal.remaining)
        assertEquals(100, goal.percentage)
        assertEquals(1f, goal.progress, 0.001f)
        assertTrue(goal.isCompleted)
    }

    @Test
    fun databaseMappingKeepsNewGoal() {
        val updated = data.addGoal(
            "Mua xe",
            30_000_000
        )
        val restored = updated.toDb().toModel()
        assertEquals(
            updated.goals,
            restored.goals
        )
    }

    @Test
    fun withdrawGoalSuccessfully() {

        val result = data.withdrawGoal(
            0,
            "cash",
            500_000
        )

        assertEquals(
            data.goals[0].saved - 500_000,
            result.goals[0].saved
        )

        assertEquals(
            data.totalBalance + 500_000,
            result.totalBalance
        )
    }

    @Test
    fun withdrawKeepsTotalAssets() {

        val result = data.withdrawGoal(
            0,
            "vcb",
            1_000_000
        )

        assertEquals(
            data.totalAssets,
            result.totalAssets
        )
    }

    @Test
    fun withdrawDoesNotChangeReports() {

        val result = data.withdrawGoal(
            0,
            "cash",
            500_000
        )

        assertEquals(data.txns, result.txns)
        assertEquals(data.totalIncome, result.totalIncome)
        assertEquals(data.totalExpense, result.totalExpense)
    }

    @Test
    fun withdrawAllSavings() {

        val result = data.withdrawGoal(
            0,
            "cash",
            data.goals[0].saved
        )

        assertEquals(0L, result.goals[0].saved)
        assertEquals(0, result.goals[0].percentage)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectWithdrawExceedingSavings() {

        data.withdrawGoal(
            0,
            "cash",
            data.goals[0].saved + 1
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectZeroWithdraw() {
        data.withdrawGoal(0, "cash", 0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectNegativeWithdraw() {
        data.withdrawGoal(0, "cash", -100_000)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectUnknownWithdrawWallet() {
        data.withdrawGoal(0, "unknown", 100_000)
    }

    @Test
    fun depositThenWithdrawRestoresData() {
        val result = data
            .deposit(0, "cash", 500_000)
            .withdrawGoal(0, "cash", 500_000)

        assertEquals(data, result)
    }

    @Test
    fun deleteEmptyGoalSuccessfully() {
        val updated = data.addGoal(
            "Mua xe",
            30_000_000
        )

        val result = updated.deleteGoal(
            updated.goals.lastIndex
        )

        assertEquals(data, result)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectDeleteGoalWithMoney() {
        data.deleteGoal(0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectDeleteUnknownGoal() {
        data.deleteGoal(999)
    }

    @Test
    fun withdrawThenDeleteKeepsAssets() {
        val result = data
            .withdrawGoal(
                0,
                "cash",
                data.goals[0].saved
            )
            .deleteGoal(0)

        assertEquals(
            data.totalAssets,
            result.totalAssets
        )

        assertEquals(
            data.goals.size - 1,
            result.goals.size
        )

        assertEquals(data.txns, result.txns)
    }


    // ---- Thao tác theo đúng mục tiêu, không theo vị trí ----

    @Test
    fun depositByGoalFollowsTheGoalAfterReorder() {
        val laptop = data.goals[1]
        val reordered = data.copy(goals = data.goals.reversed()) // "Mua laptop" giờ ở vị trí 0

        val result = reordered.deposit(laptop, "cash", 100_000)

        assertEquals(laptop.saved + 100_000, result.goals.first { it.name == "Mua laptop" }.saved)
        assertEquals(data.goals[0].saved, result.goals.first { it.name == "Quỹ du lịch Nhật" }.saved)
    }

    @Test
    fun withdrawByGoalFollowsTheGoalAfterReorder() {
        val travel = data.goals[0]
        val reordered = data.copy(goals = data.goals.reversed())

        val result = reordered.withdrawGoal(travel, "cash", 500_000)

        assertEquals(travel.saved - 500_000, result.goals.first { it.name == "Quỹ du lịch Nhật" }.saved)
        assertEquals(data.goals[1].saved, result.goals.first { it.name == "Mua laptop" }.saved)
    }

    @Test
    fun staleGoalIsRefusedInsteadOfHittingAnotherGoal() {
        val travel = data.goals[0]
        // Mục tiêu bị xóa: một mục tiêu khác đang nằm ở vị trí 0.
        val withoutTravel = data.copy(goals = listOf(data.goals[1]))
        for (op in listOf<() -> Unit>(
            { withoutTravel.deposit(travel, "cash", 1) },
            { withoutTravel.withdrawGoal(travel, "cash", 1) },
            { withoutTravel.deleteGoal(travel) },
        )) {
            try {
                op()
                org.junit.Assert.fail("phải từ chối mục tiêu không còn")
            } catch (e: IllegalArgumentException) {
                assertEquals("Mục tiêu đã thay đổi, vui lòng mở lại", e.message)
            }
        }
    }

    @Test
    fun equalButDifferentGoalIsNotConfusedWithTheChosenOne() {
        // Hai mục tiêu giống hệt nhau: chỉ đúng đối tượng đã chọn mới được nạp.
        val a = Goal("Quỹ", 1_000_000, 0)
        val b = Goal("Quỹ", 1_000_000, 0)
        val d = data.copy(goals = listOf(a, b))

        val result = d.deposit(b, "cash", 100_000)

        assertEquals(0L, result.goals[0].saved)
        assertEquals(100_000L, result.goals[1].saved)
    }

    @Test
    fun deleteByGoalRemovesOnlyThatGoal() {
        val empty = Goal("Trống", 1_000_000, 0)
        val d = data.copy(goals = listOf(empty) + data.goals)

        val result = d.deleteGoal(empty)

        assertEquals(data.goals, result.goals)
    }
}
