package com.example.myapp.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.example.myapp.data.FinanceRepository
import com.example.myapp.data.TxType
import com.example.myapp.domain.Catalog
import com.example.myapp.domain.FinanceData
import com.example.myapp.domain.BudgetStatus
import com.example.myapp.data.Goal

class PlanViewModel(
    private val finance: FinanceRepository,
    showGoals: Boolean = false,
) : ViewModel() {
    val data = finance.data
    var segment by mutableIntStateOf(if (showGoals) 1 else 0)

    // ================= NGÂN SÁCH =================

    var budgetDialogOpen by mutableStateOf(false)
        private set

    var editingBudget by mutableStateOf<BudgetStatus?>(null)
        private set

    var deletingBudget by mutableStateOf<BudgetStatus?>(null)
        private set

    var budgetCategory by mutableStateOf("")
        private set

    var budgetLimit by mutableStateOf("")
        private set

    var budgetError by mutableStateOf<String?>(null)
        private set

    // Danh mục chi tiêu chưa có ngân sách
    fun freeCategories(d: FinanceData) =
        d.effectiveCategories.filter { category ->
            category.type == TxType.EXPENSE &&
                    d.budgets.none {
                        it.categoryId == category.id
                    }
        }

    // Mở form thêm ngân sách
    fun openAddBudget() {
        val firstCategory =
            freeCategories(data.value).firstOrNull() ?: return

        editingBudget = null
        budgetCategory = firstCategory.id
        budgetLimit = ""
        budgetError = null
        budgetDialogOpen = true
    }

    // Mở form sửa ngân sách
    fun openEditBudget(budget: BudgetStatus) {
        editingBudget = budget
        budgetCategory = budget.category.id
        budgetLimit = budget.limit.toString()
        budgetError = null
        budgetDialogOpen = true
    }

    // Đóng form và xóa dữ liệu tạm
    fun closeBudgetDialog() {
        budgetDialogOpen = false
        editingBudget = null
        budgetCategory = ""
        budgetLimit = ""
        budgetError = null
    }

    // Chọn danh mục
    fun selectBudgetCategory(categoryId: String) {
        if (editingBudget != null) return

        budgetCategory = categoryId
        budgetError = null
    }

    // Nhập hạn mức
    fun onBudgetLimit(value: String) {
        budgetLimit = value
        budgetError = null
    }

    // Lưu ngân sách
    suspend fun saveBudget(): Boolean {

        if (!budgetDialogOpen) return false

        if (budgetCategory.isBlank()) {
            budgetError = "Vui lòng chọn danh mục"
            return false
        }

        if (budgetLimit.isBlank()) {
            budgetError = "Vui lòng nhập hạn mức"
            return false
        }

        if (budgetLimit.any { it !in '0'..'9' }) {
            budgetError = "Hạn mức chỉ được chứa chữ số"
            return false
        }

        if (budgetLimit.length > 12) {
            budgetError = "Hạn mức tối đa 12 chữ số"
            return false
        }

        val limit = budgetLimit.toLongOrNull()

        if (limit == null || limit <= 0L) {
            budgetError = "Hạn mức phải lớn hơn 0"
            return false
        }

        val editing = editingBudget
        val categoryId = budgetCategory

        return try {

            finance.updateAndAwait { current ->

                if (editing == null) {

                    current.addBudget(
                        categoryId,
                        limit
                    )

                } else {

                    current.updateBudget(
                        editing.category.id,
                        limit
                    )
                }
            }

            closeBudgetDialog()
            true

        } catch (e: IllegalArgumentException) {

            budgetError = e.message
                ?: "Không thể lưu ngân sách"

            false
        }
    }

    // Yêu cầu xác nhận xóa
    fun requestDeleteBudget(budget: BudgetStatus) {
        deletingBudget = budget
    }

    // Hủy xóa
    fun cancelDeleteBudget() {
        deletingBudget = null
    }

    // Xác nhận xóa
    suspend fun confirmDeleteBudget() {
        val budget = deletingBudget ?: return

        finance.updateAndAwait {
            it.deleteBudget(budget.category.id)
        }

        deletingBudget = null
    }

    // ================= MỤC TIÊU TIẾT KIỆM =================

    // ================= TẠO MỤC TIÊU =================

    var goalDialogOpen by mutableStateOf(false)
        private set

    var goalName by mutableStateOf("")
        private set

    var goalTarget by mutableStateOf("")
        private set

    var goalNameError by mutableStateOf<String?>(null)
        private set

    var goalTargetError by mutableStateOf<String?>(null)
        private set

    // Mở form tạo mục tiêu
    fun openAddGoal() {
        goalName = ""
        goalTarget = ""
        goalNameError = null
        goalTargetError = null
        goalDialogOpen = true
    }

    // Đóng form
    fun closeGoalDialog() {
        goalDialogOpen = false
        goalName = ""
        goalTarget = ""
        goalNameError = null
        goalTargetError = null
    }

    // Nhập tên mục tiêu
    fun onGoalName(value: String) {
        goalName = value
        goalNameError = null
    }

    // Nhập số tiền mục tiêu
    fun onGoalTarget(value: String) {
        goalTarget = value
        goalTargetError = null
    }

    // Lưu mục tiêu
    suspend fun saveGoal(): Boolean {

        if (!goalDialogOpen) return false

        goalNameError = null
        goalTargetError = null

        if (goalName.isBlank()) {
            goalNameError = "Vui lòng nhập tên mục tiêu"
        }

        val target = goalTarget.toLongOrNull()

        goalTargetError = when {

            goalTarget.isBlank() ->
                "Vui lòng nhập số tiền mục tiêu"

            goalTarget.any { it !in '0'..'9' } ->
                "Số tiền chỉ được chứa chữ số"

            goalTarget.length > 12 ->
                "Số tiền tối đa 12 chữ số"

            target == null || target <= 0L ->
                "Số tiền phải lớn hơn 0"

            else -> null
        }

        if (
            goalNameError != null ||
            goalTargetError != null ||
            target == null
        ) {
            return false
        }

        val name = goalName.trim()

        return try {

            finance.updateAndAwait { current ->
                current.addGoal(
                    name = name,
                    target = target
                )
            }

            closeGoalDialog()

            true

        } catch (e: IllegalArgumentException) {

            goalTargetError = e.message
                ?: "Không thể tạo mục tiêu"

            false
        }
    }

    // true là rút tiền, false là nạp tiền
    var isWithdrawing by mutableStateOf(false)
        private set

    // Mục tiêu được chọn khi mở hộp thoại
    var selectedGoal by mutableStateOf<Goal?>(null)
        private set

    var depositIndex by mutableStateOf<Int?>(null)
        private set

    var depositAmount by mutableStateOf("")
        private set

    var depositWalletId by mutableStateOf("")
        private set

    var depositError by mutableStateOf<String?>(null)
        private set

    // Mở hộp thoại nạp tiền
    fun openDeposit(index: Int) {
        val goal = data.value.goals.getOrNull(index)
            ?: return

        if (goal.isCompleted) return

        selectedGoal = goal
        isWithdrawing = false

        depositIndex = index
        depositAmount = ""
        depositError = null

        depositWalletId =
            data.value.wallets.firstOrNull()?.id ?: ""
    }

    // Đóng hộp thoại
    fun closeDeposit() {
        depositIndex = null
        selectedGoal = null
        depositAmount = ""
        depositWalletId = ""
        depositError = null
        isWithdrawing = false
    }

    fun openWithdraw(index: Int) {
        val goal = data.value.goals.getOrNull(index)
            ?: return

        if (goal.saved <= 0L) return

        selectedGoal = goal
        isWithdrawing = true

        depositIndex = index
        depositAmount = ""
        depositError = null

        depositWalletId =
            data.value.wallets.firstOrNull()?.id ?: ""
    }

    // Chọn ví nguồn
    fun selectDepositWallet(walletId: String) {
        depositWalletId = walletId
        depositError = null
    }

    // Nhập số tiền
    fun onDepositAmount(value: String) {
        depositAmount = value
        depositError = null
    }

    // Xác nhận nạp tiền
    suspend fun saveDeposit(): Boolean {
        val index = depositIndex ?: return false

        if (depositWalletId.isBlank()) {
            depositError = "Vui lòng chọn ví"
            return false
        }

        if (depositAmount.isBlank()) {
            depositError = "Vui lòng nhập số tiền"
            return false
        }

        if (depositAmount.any { it !in '0'..'9' }) {
            depositError = "Số tiền chỉ được chứa chữ số"
            return false
        }

        if (depositAmount.length > 12) {
            depositError = "Số tiền tối đa 12 chữ số"
            return false
        }

        val amount = depositAmount.toLongOrNull()

        if (amount == null || amount <= 0L) {
            depositError = "Số tiền phải lớn hơn 0"
            return false
        }

        val walletId = depositWalletId
        val withdrawing = isWithdrawing
        val expectedGoal = selectedGoal ?: return false

        return try {
            finance.updateAndAwait { current ->
                require(
                    current.goals.getOrNull(index) === expectedGoal
                ) {
                    "Mục tiêu đã thay đổi, vui lòng mở lại"
                }

                if (withdrawing) {
                    current.withdrawGoal(
                        goalIndex = index,
                        walletId = walletId,
                        amount = amount
                    )
                } else {
                    current.deposit(
                        goalIndex = index,
                        walletId = walletId,
                        amount = amount
                    )
                }
            }
            closeDeposit()

            true
        } catch (e: IllegalArgumentException) {
            depositError = e.message
                ?: "Không thể thực hiện giao dịch"

            false
        }
    }
    // ================= XÓA MỤC TIÊU =================
    var deletingGoal by mutableStateOf<Goal?>(null)
        private set

    var deleteGoalError by mutableStateOf<String?>(null)
        private set

    fun requestDeleteGoal(goal: Goal) {
        deletingGoal = goal
        deleteGoalError = null
    }

    fun cancelDeleteGoal() {
        deletingGoal = null
        deleteGoalError = null
    }

    suspend fun confirmDeleteGoal(): Boolean {
        val goal = deletingGoal ?: return false

        return try {

            finance.updateAndAwait { current ->

                val index = current.goals.indexOfFirst {
                    it === goal
                }

                require(index >= 0) {
                    "Mục tiêu đã thay đổi, vui lòng mở lại"
                }

                current.deleteGoal(index)
            }

            cancelDeleteGoal()

            true

        } catch (e: IllegalArgumentException) {
            deleteGoalError = e.message
                ?: "Không thể xóa mục tiêu"

            false
        }
    }
}

class CategoriesViewModel(private val finance: FinanceRepository) : ViewModel() {
    val data = finance.data
    var segment by mutableIntStateOf(0)
    val type get() = if (segment == 0) TxType.EXPENSE else TxType.INCOME

    var dialogOpen by mutableStateOf(false)
        private set
    var editingCategory by mutableStateOf<com.example.myapp.data.Category?>(null)
        private set
    var categoryName by mutableStateOf("")
        private set
    var selectedIconKey by mutableStateOf("category")
        private set
    var dialogError by mutableStateOf<String?>(null)
        private set

    var deletingCategory by mutableStateOf<com.example.myapp.data.Category?>(null)
        private set
    var deleteError by mutableStateOf<String?>(null)
        private set

    fun openAdd() = openForm(null, "", if (type == TxType.EXPENSE) "food" else "salary")

    fun openEdit(cat: com.example.myapp.data.Category) =
        openForm(cat, cat.name, if (cat.iconKey != "category") cat.iconKey else cat.id)

    private fun openForm(cat: com.example.myapp.data.Category?, name: String, icon: String) {
        editingCategory = cat
        categoryName = name
        selectedIconKey = icon
        dialogError = null
        dialogOpen = true
    }

    fun closeDialog() {
        dialogOpen = false
        dialogError = null
    }

    fun onNameChange(value: String) {
        categoryName = value
        dialogError = null
    }

    fun selectIcon(key: String) {
        selectedIconKey = key
    }

    suspend fun saveCategory() {
        try {
            val editing = editingCategory
            finance.updateAndAwait {
                if (editing == null) it.addCategory(categoryName, type, selectedIconKey)
                else it.updateCategory(editing.id, categoryName, selectedIconKey, editing.colorHex)
            }
            closeDialog()
        } catch (e: IllegalArgumentException) {
            dialogError = e.message ?: "Không thể lưu danh mục"
        }
    }

    fun requestDelete(cat: com.example.myapp.data.Category) {
        deletingCategory = cat
        deleteError = null
    }

    fun cancelDelete() {
        deletingCategory = null
        deleteError = null
    }

    suspend fun confirmDelete() {
        val target = deletingCategory ?: return
        try {
            finance.updateAndAwait { it.deleteCategory(target.id) }
            cancelDelete()
        } catch (e: IllegalArgumentException) {
            deleteError = e.message ?: "Không thể xóa danh mục"
        }
    }
}
