package com.example.myapp.domain

import com.example.myapp.data.Budget
import com.example.myapp.data.Category
import com.example.myapp.data.Goal
import com.example.myapp.data.Group
import com.example.myapp.data.GroupExpense
import com.example.myapp.data.Transfer
import com.example.myapp.data.TxType
import com.example.myapp.data.Txn
import com.example.myapp.data.Wallet
import com.example.myapp.data.Member

private val newestFirst = compareByDescending<Txn> { it.day }.thenByDescending { it.id }

/** Danh mục và hằng số dùng chung. */
object Catalog {
    const val ME = "m1"

    val categories = listOf(
        Category("food", "Ăn uống", TxType.EXPENSE),
        Category("transport", "Đi lại", TxType.EXPENSE),
        Category("shopping", "Mua sắm", TxType.EXPENSE),
        Category("bills", "Hóa đơn", TxType.EXPENSE),
        Category("health", "Sức khỏe", TxType.EXPENSE),
        Category("edu", "Học tập", TxType.EXPENSE),
        Category("salary", "Lương", TxType.INCOME),
        Category("gift", "Quà tặng", TxType.INCOME),
        Category("transfer", "Chuyển ví", TxType.TRANSFER),
    )

    fun category(id: String) = categories.firstOrNull { it.id == id } ?: categories.first()

    fun dayLabel(day: Int): String {
        return FinanceDate.label(day)
    }
}

enum class BudgetLevel {
    NORMAL,
    WARNING,
    REACHED,
    EXCEEDED
}

/** Ví bị trừ khi hoàn tác, nếu số dư sau khi xóa sẽ âm. */
data class TxnDeletion(val txn: Txn, val deficitWallet: Wallet?)

data class BudgetStatus(
    val category: Category,
    val limit: Long,
    val used: Long
) {

    // Số tiền còn lại
    val remaining: Long
        get() = (limit - used).coerceAtLeast(0L)

    // Số tiền vượt ngân sách
    val exceededAmount: Long
        get() = (used - limit).coerceAtLeast(0L)

    // Tỷ lệ sử dụng ngân sách
    val ratio: Float
        get() = if (limit > 0L) {
            used.toFloat() / limit.toFloat()
        } else {
            0f
        }

    // Phần trăm đã sử dụng
    val percentage: Int
        get() = if (limit > 0L) {
            (used.toDouble() * 100 / limit).toInt()
        } else {
            0
        }

    // Trạng thái ngân sách
    val level: BudgetLevel
        get() = when {
            used > limit -> BudgetLevel.EXCEEDED

            used == limit -> BudgetLevel.REACHED

            used >= limit - limit / 5 ->
                BudgetLevel.WARNING

            else -> BudgetLevel.NORMAL
        }
}

/**
 * Toàn bộ dữ liệu tài chính của một người dùng.
 * Mọi thao tác là hàm thuần: trả về bản mới, nên kiểm thử được mà không cần Android.
 */
data class FinanceData(
    val wallets: List<Wallet> = emptyList(),
    val txns: List<Txn> = emptyList(),
    val budgets: List<Budget> = emptyList(),
    val goals: List<Goal> = emptyList(),
    val groups: List<Group> = emptyList(),
    val categories: List<Category> = emptyList(),
    /** Id lớn nhất từng cấp cho giao dịch hoặc ví. Không giảm khi xóa, được lưu trong Room. */
    val lastId: Long = 0L,
) {
    val effectiveCategories: List<Category>
        get() = categories.ifEmpty { Catalog.categories }

    // ---- Tính toán ----
    val totalBalance: Long get() = wallets.sumOf { it.balance }

    // Tổng tiền đã tiết kiệm
    val totalSaved: Long
        get() = goals.sumOf { it.saved }

    // Tổng tài sản gồm tiền trong ví và tiền tiết kiệm
    val totalAssets: Long
        get() = totalBalance + totalSaved

    // FinanceData là ảnh chụp bất biến. Mỗi lần đổi dữ liệu sẽ có bộ tổng mới.
    private val totals by lazy {
        var income = 0L
        var expense = 0L
        val byCategory = mutableMapOf<String, Long>()
        for (t in txns) when (t.type) {
            TxType.INCOME -> income += t.amount
            TxType.EXPENSE -> {
                expense += t.amount
                byCategory[t.categoryId] = (byCategory[t.categoryId] ?: 0L) + t.amount
            }
            TxType.TRANSFER -> Unit
        }
        Totals(income, expense, byCategory)
    }

    private class Totals(val income: Long, val expense: Long, val byCategory: Map<String, Long>)

    val totalIncome get() = totals.income
    val totalExpense get() = totals.expense

    val netIncome: Long
        get() = totalIncome - totalExpense

    // Giữ tương thích với các màn hình hiện tại
    val monthIncome: Long
        get() = totalIncome

    val monthExpense: Long
        get() = totalExpense
    val recentFirst: List<Txn> by lazy { txns.sortedWith(newestFirst) }

    // Các thẻ xem trước chỉ cần 3–5 dòng, không sắp xếp toàn bộ lịch sử.
    fun latest(limit: Int, type: TxType? = null): List<Txn> {
        if (limit <= 0) return emptyList()
        val top = ArrayList<Txn>(minOf(txns.size, limit))
        for (t in txns) {
            if (type != null && t.type != type) continue
            if (top.size == limit && newestFirst.compare(t, top.last()) >= 0) continue
            if (top.size == limit) top.removeAt(top.lastIndex)
            val index = top.indexOfFirst { newestFirst.compare(t, it) < 0 }
            top.add(if (index < 0) top.size else index, t)
        }
        return top
    }

    fun category(id: String): Category =
        effectiveCategories.firstOrNull { it.id == id } ?: Catalog.category(id)

    fun forMonth(
        date: Int = FinanceDate.today()
    ): FinanceData {
        return forPeriod(
            period = ReportPeriod.MONTH,
            date = date
        )
    }

    fun forRange(range: DateRange): FinanceData {

        val filteredTxns = txns.filter {
            range.containsDate(it.day)
        }

        return copy(txns = filteredTxns)
    }

    fun forPeriod(
        period: ReportPeriod,
        date: Int = FinanceDate.today(),
        offset: Int = 0
    ): FinanceData {

        val range = ReportDateUtils.getRange(
            period = period,
            date = date,
            offset = offset
        )

        return forRange(range)
    }

    fun walletName(id: String) = wallets.firstOrNull { it.id == id }?.name ?: "?"
    fun group(id: String) = groups.firstOrNull { it.id == id }

    fun spent(categoryId: String): Long = totals.byCategory[categoryId] ?: 0L

    fun budgetStatuses(): List<BudgetStatus> =
        budgets.map { BudgetStatus(category(it.categoryId), it.limit, spent(it.categoryId)) }

    fun expenseByCategory(): List<Pair<Category, Long>> =
        effectiveCategories.filter { it.type == TxType.EXPENSE }
            .map { it to spent(it.id) }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }

    // ---- Thao tác ----
    /**
     * Id mới, không trùng id đang có và không lấy lại id của giao dịch/ví đã xóa.
     *
     * Chỉ lấy "id lớn nhất + 1" thì xóa giao dịch mới nhất rồi thêm giao dịch khác sẽ nhận lại đúng
     * id cũ, dễ gây nhầm ở chỗ còn giữ id (hoàn tác, lịch lặp). Vì vậy dùng bộ đếm [lastId] chỉ tăng,
     * được lưu cùng dữ liệu; không phụ thuộc đồng hồ máy. Dữ liệu cũ chưa có bộ đếm thì bắt đầu từ
     * id lớn nhất đang có. Nơi cấp id phải ghi lại [lastId] = id vừa cấp.
     */
    private fun nextId(): Long = maxOf(99L, lastId, highestId) + 1

    /** Id lớn nhất đang dùng bởi giao dịch hoặc ví (id ví có dạng "w<số>"). */
    val highestId: Long
        get() {
            val maxTxn = txns.maxOfOrNull { it.id } ?: 0L
            val maxWallet = wallets.mapNotNull { it.id.removePrefix("w").toLongOrNull() }.maxOrNull() ?: 0L
            return maxOf(maxTxn, maxWallet)
        }

    /**
     * Đưa bộ đếm lên ít nhất bằng id lớn nhất đang có. Dùng khi nạp dữ liệu chưa có bộ đếm (nâng cấp từ
     * bản cũ) hoặc dữ liệu từ nơi khác (khôi phục bản sao lưu): nếu không, xóa giao dịch có id lớn nhất
     * rồi thêm mới sẽ nhận lại đúng id đó.
     */
    fun withIdFloor(): FinanceData = if (lastId >= highestId) this else copy(lastId = highestId)

    /**
     * Bộ đếm ít nhất bằng [other] (thường là bộ đếm của máy khi nhận dữ liệu từ bản sao lưu) và bằng id lớn
     * nhất đang có. Gọi trước mọi thao tác cấp id trên dữ liệu đó (như ghi bù giao dịch lặp).
     */
    fun withCounterAtLeast(other: Long): FinanceData = copy(lastId = maxOf(lastId, other)).withIdFloor()

    private fun List<Wallet>.adjust(walletId: String, delta: Long) =
        map { if (it.id == walletId) it.copy(balance = it.balance + delta) else it }

    fun addTxn(
        title: String,
        amount: Long,
        type: TxType,
        categoryId: String,
        walletId: String,
        toWalletId: String? = null,
        day: Int = FinanceDate.today(),
        recurring: Boolean = false
    ): FinanceData {
        val error = FinanceDate.transactionDayError(day)
        require(error == null) { error.orEmpty() }

        // Ví không tồn tại thì không ghi gì: nếu không, giao dịch vẫn được lưu mà số dư không đổi,
        // và bản sao lưu sau đó sẽ bị từ chối vì tham chiếu tới ví không có.
        require(wallets.any { it.id == walletId }) {
            if (type == TxType.TRANSFER) "Ví nguồn không tồn tại" else "Ví không tồn tại"
        }

        val t = Txn(
            id = nextId(),
            title = title,
            categoryId = categoryId,
            walletId = walletId,
            toWalletId = toWalletId,
            amount = amount,
            type = type,
            day = day,
            nextRepeatDay = if (recurring) firstRepeat(day, FinanceDate.today()) else null
        )

        val w = when (type) {
            TxType.EXPENSE ->
                wallets.adjust(walletId, -amount)

            TxType.INCOME ->
                wallets.adjust(walletId, amount)

            TxType.TRANSFER -> {
                requireNotNull(toWalletId) {
                    "Chưa chọn ví đích"
                }

                require(walletId != toWalletId) {
                    "Ví nguồn và ví đích phải khác nhau"
                }

                require(wallets.any { it.id == toWalletId }) {
                    "Ví đích không tồn tại"
                }

                require(wallets.any { it.id == walletId }) {
                    "Ví nguồn không tồn tại"
                }

                wallets
                    .adjust(walletId, -amount)
                    .adjust(toWalletId, amount)
            }
        }

        return copy(
            txns = listOf(t) + txns,
            wallets = w,
            lastId = t.id,
        )
    }

    /** Cập nhật ngày của một giao dịch đã có. */
    fun updateTxnDay(txnId: Long, day: Int): FinanceData {
        val error = FinanceDate.transactionDayError(day)
        require(error == null) { error.orEmpty() }

        return copy(
            txns = txns.map {
                if (it.id != txnId || it.day == day) it
                else it.copy(
                    day = day,
                    nextRepeatDay = it.nextRepeatDay?.let { firstRepeat(day, FinanceDate.today()) }
                )
            }
        )
    }

    /**
     * Sửa toàn bộ nội dung của giao dịch [original]: hoàn lại số dư theo bản cũ rồi áp dụng bản mới.
     * Giữ nguyên id và vị trí. Giao dịch gốc của lịch lặp: các kỳ sau dùng nội dung mới; đổi ngày thì
     * đặt lại lịch như [updateTxnDay]; [recurring] = false thì dừng lặp, true thì bắt đầu lặp.
     *
     * [original] phải còn đúng như lúc người dùng mở để sửa. Nếu lịch lặp vừa đổi giao dịch thì từ chối,
     * tránh ghi đè lên dữ liệu người dùng chưa thấy.
     */
    fun updateTxn(
        original: Txn,
        title: String,
        amount: Long,
        type: TxType,
        categoryId: String,
        walletId: String,
        toWalletId: String? = null,
        day: Int,
        recurring: Boolean = original.nextRepeatDay != null,
    ): FinanceData {
        val index = txns.indexOfFirst { it.id == original.id }
        require(index >= 0) { "Giao dịch không còn tồn tại" }
        require(txns[index] == original) { "Giao dịch vừa thay đổi, vui lòng mở lại" }
        val error = FinanceDate.transactionDayError(day)
        require(error == null) { error.orEmpty() }
        require(amount in 1L..999_999_999_999L) { "Số tiền phải từ 1 đến 12 chữ số" }
        require(wallets.any { it.id == walletId }) {
            if (type == TxType.TRANSFER) "Ví nguồn không tồn tại" else "Ví không tồn tại"
        }
        val target = if (type == TxType.TRANSFER) {
            requireNotNull(toWalletId) { "Chưa chọn ví đích" }
            require(walletId != toWalletId) { "Ví nguồn và ví đích phải khác nhau" }
            require(wallets.any { it.id == toWalletId }) { "Ví đích không tồn tại" }
            toWalletId
        } else null

        val updated = original.copy(
            title = title,
            amount = amount,
            type = type,
            categoryId = if (type == TxType.TRANSFER) "transfer" else categoryId,
            walletId = walletId,
            toWalletId = target,
            day = day,
            nextRepeatDay = when {
                !recurring -> null
                original.nextRepeatDay == null || original.day != day -> firstRepeat(day, FinanceDate.today())
                else -> original.nextRepeatDay
            },
        )
        if (updated == original) return this
        val restored = walletsAfterDeletion(original)
        val w = when (type) {
            TxType.EXPENSE -> restored.adjust(walletId, -amount)
            TxType.INCOME -> restored.adjust(walletId, amount)
            TxType.TRANSFER -> restored.adjust(walletId, -amount).adjust(checkNotNull(target), amount)
        }
        return copy(txns = txns.toMutableList().also { it[index] = updated }, wallets = w)
    }

    /** Số dư các ví nếu bỏ giao dịch [t] (như khi xóa nó). */
    internal fun walletsAfterDeletion(t: Txn): List<Wallet> =
        when (t.type) {
            TxType.EXPENSE -> wallets.adjust(t.walletId, t.amount)
            TxType.INCOME -> wallets.adjust(t.walletId, -t.amount)
            TxType.TRANSFER -> wallets.adjust(t.walletId, t.amount).let { l -> t.toWalletId?.let { l.adjust(it, -t.amount) } ?: l }
        }

    fun previewDeletion(txnId: Long): TxnDeletion? {
        val txn = txns.firstOrNull { it.id == txnId } ?: return null
        val debitedId = when (txn.type) {
            TxType.INCOME -> txn.walletId
            TxType.TRANSFER -> txn.toWalletId
            TxType.EXPENSE -> null
        }
        val deficit = debitedId?.let { id ->
            walletsAfterDeletion(txn).firstOrNull { it.id == id && it.balance < 0 }
        }
        return TxnDeletion(txn, deficit)
    }

    /** Xóa giao dịch và hoàn lại số dư ví. */
    fun deleteTxn(t: Txn): FinanceData {
        if (t !in txns) return this
        return copy(txns = txns - t, wallets = walletsAfterDeletion(t))
    }

    fun addWallet(name: String, balance: Long, iconKey: String = "wallet"): FinanceData {
        val id = nextId()
        return copy(wallets = wallets + Wallet("w$id", name, balance, iconKey), lastId = id)
    }

    fun renameWallet(id: String, name: String) = copy(wallets = wallets.map { if (it.id == id) it.copy(name = name) else it })

    /** Số giao dịch có dùng ví này (làm ví nguồn hoặc ví đích). */
    fun walletTxnCount(id: String) = txns.count { it.walletId == id || it.toWalletId == id }

    /** Số dư ban đầu và tiền gửi vào mục tiêu có thể làm thay đổi số dư mà không tạo giao dịch. */
    fun canDeleteWallet(id: String) =
        wallets.firstOrNull { it.id == id }?.balance == 0L && walletTxnCount(id) == 0

    fun deleteWallet(id: String): FinanceData {
        if (!canDeleteWallet(id)) return this
        return copy(wallets = wallets.filterNot { it.id == id })
    }

    fun addCategory(
        name: String,
        type: TxType,
        iconKey: String = "category",
        colorHex: Long = 0xFF4CAF50
    ): FinanceData {
        val trimmedName = name.trim()
        require(trimmedName.isNotEmpty()) { "Tên danh mục không được để trống" }
        require(type != TxType.TRANSFER) { "Không thể tạo danh mục chuyển ví" }

        val current = effectiveCategories
        require(current.none { it.type == type && it.name.equals(trimmedName, ignoreCase = true) }) {
            "Danh mục '$trimmedName' đã tồn tại"
        }

        val newCat = Category(
            id = "cat_${System.currentTimeMillis()}",
            name = trimmedName,
            type = type,
            iconKey = iconKey,
            colorHex = colorHex,
            pos = current.size
        )
        return copy(categories = current + newCat)
    }

    fun updateCategory(
        id: String,
        newName: String,
        newIconKey: String,
        newColorHex: Long
    ): FinanceData {
        val trimmedName = newName.trim()
        require(trimmedName.isNotEmpty()) { "Tên danh mục không được để trống" }

        val current = effectiveCategories
        val target = requireNotNull(current.firstOrNull { it.id == id }) { "Không tìm thấy danh mục" }

        require(current.none { it.id != id && it.type == target.type && it.name.equals(trimmedName, ignoreCase = true) }) {
            "Tên danh mục đã bị trùng"
        }

        val updated = current.map {
            if (it.id == id) it.copy(name = trimmedName, iconKey = newIconKey, colorHex = newColorHex) else it
        }
        return copy(categories = updated)
    }

    fun categoryTxnCount(id: String) = txns.count { it.categoryId == id }

    fun deleteCategory(id: String): FinanceData {
        val current = effectiveCategories
        val target = requireNotNull(current.firstOrNull { it.id == id }) { "Không tìm thấy danh mục" }
        require(target.type != TxType.TRANSFER) { "Không thể xóa danh mục hệ thống" }

        val txnCount = categoryTxnCount(id)
        require(txnCount == 0) {
            "Danh mục '${target.name}' đang có $txnCount giao dịch, không thể xóa"
        }

        require(budgets.none { it.categoryId == id }) {
            "Danh mục '${target.name}' đang có ngân sách, hãy xóa ngân sách trước"
        }

        val sameTypeRemaining = current.filter { it.id != id && it.type == target.type }
        require(sameTypeRemaining.isNotEmpty()) {
            "Phải giữ lại ít nhất một danh mục ${target.type.label.lowercase()}"
        }

        return copy(categories = current.filterNot { it.id == id })
    }

    fun addBudget(
        categoryId: String,
        limit: Long
    ): FinanceData {

        require(limit > 0L) {
            "Hạn mức phải lớn hơn 0"
        }

        require(
            effectiveCategories.any {
                it.id == categoryId && it.type == TxType.EXPENSE
            }
        ) {
            "Danh mục chi tiêu không hợp lệ"
        }

        require(
            budgets.none {
                it.categoryId == categoryId
            }
        ) {
            "Danh mục này đã có ngân sách"
        }

        val newBudget = Budget(
            categoryId = categoryId,
            limit = limit
        )

        return copy(
            budgets = budgets + newBudget
        )
    }

    fun updateBudget(
        categoryId: String,
        newLimit: Long
    ): FinanceData {

        require(newLimit > 0L) {
            "Hạn mức mới phải lớn hơn 0"
        }

        require(
            budgets.any {
                it.categoryId == categoryId
            }
        ) {
            "Không tìm thấy ngân sách"
        }

        val updatedBudgets = budgets.map { budget ->

            if (budget.categoryId == categoryId) {

                budget.copy(
                    limit = newLimit
                )

            } else {

                budget
            }
        }

        return copy(
            budgets = updatedBudgets
        )
    }

    fun deleteBudget(
        categoryId: String
    ): FinanceData {

        val updatedBudgets = budgets.filterNot {
            it.categoryId == categoryId
        }

        return copy(
            budgets = updatedBudgets
        )
    }

    fun addGoal(
        name: String,
        target: Long
    ): FinanceData {
        val trimmedName = name.trim()

        require(trimmedName.isNotEmpty()) {
            "Tên mục tiêu không được để trống"
        }

        require(target > 0L) {
            "Số tiền mục tiêu phải lớn hơn 0"
        }

        require(target <= 999_999_999_999L) {
            "Số tiền mục tiêu tối đa 12 chữ số"
        }

        val newGoal = Goal(
            name = trimmedName,
            target = target,
            saved = 0L
        )

        return copy(
            goals = goals + newGoal
        )
    }

    /**
     * Vị trí của đúng mục tiêu [goal] (so sánh cùng đối tượng, không so giá trị).
     * Mục tiêu đã bị sửa, xóa hoặc dữ liệu được nạp lại thì không còn khớp, nên thao tác bị từ chối
     * thay vì rơi vào mục tiêu khác đang nằm ở vị trí cũ.
     */
    private fun indexOfGoal(goal: Goal): Int {
        val index = goals.indexOfFirst { it === goal }
        require(index >= 0) { "Mục tiêu đã thay đổi, vui lòng mở lại" }
        return index
    }

    /** Nạp tiền vào đúng mục tiêu người dùng đã chọn. */
    fun deposit(goal: Goal, walletId: String, amount: Long): FinanceData =
        deposit(indexOfGoal(goal), walletId, amount)

    /** Rút tiền từ đúng mục tiêu người dùng đã chọn. */
    fun withdrawGoal(goal: Goal, walletId: String, amount: Long): FinanceData =
        withdrawGoal(indexOfGoal(goal), walletId, amount)

    /** Xóa đúng mục tiêu người dùng đã chọn. */
    fun deleteGoal(goal: Goal): FinanceData = deleteGoal(indexOfGoal(goal))

    fun deposit(
        goalIndex: Int,
        walletId: String,
        amount: Long
    ): FinanceData {
        require(amount > 0L) {
            "Số tiền phải lớn hơn 0"
        }

        require(goalIndex in goals.indices) {
            "Mục tiêu tiết kiệm không tồn tại"
        }

        val goal = goals[goalIndex]

        val wallet = requireNotNull(
            wallets.firstOrNull { it.id == walletId }
        ) {
            "Ví không tồn tại"
        }

        require(wallet.balance >= amount) {
            "Số dư ví không đủ"
        }

        require(!goal.isCompleted) {
            "Mục tiêu đã hoàn thành"
        }

        require(amount <= goal.remaining) {
            "Số tiền vượt quá số tiền còn thiếu"
        }

        // Trừ tiền từ ví nguồn
        val updatedWallets = wallets.adjust(
            walletId,
            -amount
        )

        // Cộng tiền vào mục tiêu tiết kiệm
        val updatedGoals = goals.mapIndexed { index, currentGoal ->

            if (index == goalIndex) {

                currentGoal.copy(
                    saved = currentGoal.saved + amount
                )

            } else {

                currentGoal
            }
        }

        return copy(
            wallets = updatedWallets,
            goals = updatedGoals
        )
    }

    fun withdrawGoal(
        goalIndex: Int,
        walletId: String,
        amount: Long
    ): FinanceData {

        require(amount > 0L) {
            "Số tiền phải lớn hơn 0"
        }

        require(goalIndex in goals.indices) {
            "Mục tiêu tiết kiệm không tồn tại"
        }

        val goal = goals[goalIndex]

        val wallet = requireNotNull(
            wallets.firstOrNull { it.id == walletId }
        ) {
            "Ví nhận tiền không tồn tại"
        }

        require(goal.saved >= amount) {
            "Số tiền tiết kiệm không đủ"
        }

        require(wallet.balance <= Long.MAX_VALUE - amount) {
            "Số dư ví vượt giới hạn cho phép"
        }

        // Cộng tiền vào ví nhận
        val updatedWallets = wallets.adjust(
            walletId,
            amount
        )

        // Trừ tiền từ mục tiêu
        val updatedGoals = goals.mapIndexed { index, currentGoal ->

            if (index == goalIndex) {

                currentGoal.copy(
                    saved = currentGoal.saved - amount
                )

            } else {

                currentGoal
            }
        }

        return copy(
            wallets = updatedWallets,
            goals = updatedGoals
        )
    }

    fun deleteGoal(
        goalIndex: Int
    ): FinanceData {

        require(goalIndex in goals.indices) {
            "Mục tiêu không tồn tại"
        }

        val goal = goals[goalIndex]

        require(goal.saved == 0L) {
            "Vui lòng rút hết tiền trước khi xóa mục tiêu"
        }

        val updatedGoals = goals.filterIndexed { index, _ ->
            index != goalIndex
        }

        return copy(
            goals = updatedGoals
        )
    }

    fun createLocalGroup(
        groupId: String,
        groupName: String,
        ownerName: String,
        memberNames: List<String>
    ): FinanceData {
        val trimmedName = groupName.trim()
        val trimmedOwner = ownerName.trim()

        require(groupId.isNotBlank()) {
            "ID nhóm không hợp lệ"
        }

        require(groups.none { it.id == groupId }) {
            "ID nhóm đã tồn tại"
        }

        require(trimmedName.isNotEmpty()) {
            "Tên nhóm không được để trống"
        }

        require(trimmedOwner.isNotEmpty()) {
            "Tên người tạo nhóm không hợp lệ"
        }

        val cleanedNames = memberNames
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        // Người tạo nhóm
        val owner = Member(
            id = Catalog.ME,
            name = trimmedOwner
        )

        // Các thành viên còn lại
        val otherMembers = cleanedNames.mapIndexed { index, name ->

            Member(
                id = "n${index + 1}",
                name = name
            )
        }

        val newGroup = Group(
            id = groupId,
            name = trimmedName,
            members = listOf(owner) + otherMembers,
            expenses = emptyList(),
            paid = emptyList()
        )

        val error = newGroup.dataError()

        require(error == null) {
            error ?: "Dữ liệu nhóm không hợp lệ"
        }

        return copy(
            groups = groups + newGroup
        )
    }

    private fun updateGroup(
        id: String,
        change: (Group) -> Group
    ): FinanceData {
        val currentGroup = requireNotNull(
            groups.firstOrNull { it.id == id }
        ) {
            "Nhóm không tồn tại"
        }

        val error = currentGroup.dataError()

        require(error == null) {
            error ?: "Dữ liệu nhóm không hợp lệ"
        }

        val updatedGroup = change(currentGroup)

        val updatedError = updatedGroup.dataError()

        require(updatedError == null) {
            updatedError ?: "Dữ liệu cập nhật không hợp lệ"
        }

        return copy(
            groups = groups.map { group ->

                if (group.id == id) {
                    updatedGroup
                } else {
                    group
                }
            }
        )
    }

    // Đổi tên nhóm trên máy, giữ nguyên thành viên và khoản chi
    fun renameLocalGroup(
        groupId: String,
        groupName: String
    ): FinanceData {
        val trimmedName = groupName.trim()

        require(trimmedName.isNotEmpty()) {
            "Tên nhóm không được để trống"
        }

        require(trimmedName.length <= 100) {
            "Tên nhóm tối đa 100 ký tự"
        }

        return updateGroup(groupId) { group ->
            group.copy(name = trimmedName)
        }
    }

    // Xóa nhóm trên máy cùng toàn bộ khoản chi và lịch sử thanh toán của nhóm
    fun deleteLocalGroup(
        groupId: String
    ): FinanceData {
        require(groups.any { it.id == groupId }) {
            "Nhóm không tồn tại"
        }

        return copy(
            groups = groups.filterNot { it.id == groupId }
        )
    }

    fun addGroupExpense(
        groupId: String,
        expense: GroupExpense
    ): FinanceData {
        return updateGroup(groupId) { group ->
            require(expense.title.isNotBlank()) {
                "Vui lòng nhập nội dung khoản chi"
            }

            require(expense.amount > 0L) {
                "Số tiền phải lớn hơn 0"
            }

            require(expense.amount <= 999_999_999_999L) {
                "Số tiền tối đa 12 chữ số"
            }

            require(
                group.members.any {
                    it.id == expense.paidBy
                }
            ) {
                "Người trả tiền không thuộc nhóm"
            }

            require(
                group.expenses.none {
                    it.id == expense.id
                }
            ) {
                "Khoản chi đã tồn tại"
            }

            // Bảng nhóm trên máy không có cột lưu phần chia riêng
            require(expense.shares == null) {
                "Nhóm trên máy chỉ hỗ trợ chia đều"
            }

            group.splitAmount(
                amount = expense.amount,
                participants = expense.participants
            )

            val newExpense = expense.copy(
                title = expense.title.trim()
            )

            group.copy(
                expenses = group.expenses + newExpense
            )
        }
    }

    fun markPaid(
        groupId: String,
        transfer: Transfer
    ): FinanceData {
        return updateGroup(groupId) { group ->
            require(transfer.amount > 0L) {
                "Số tiền thanh toán phải lớn hơn 0"
            }

            require(transfer.from != transfer.to) {
                "Không thể thanh toán cho chính mình"
            }

            val balances = group.balances()

            val senderBalance = requireNotNull(
                balances[transfer.from]
            ) {
                "Người trả không tồn tại"
            }

            val receiverBalance = requireNotNull(
                balances[transfer.to]
            ) {
                "Người nhận không tồn tại"
            }

            require(senderBalance < 0L) {
                "Người trả không còn nợ"
            }

            require(receiverBalance > 0L) {
                "Người nhận không còn khoản phải thu"
            }

            require(transfer.amount <= -senderBalance) {
                "Số tiền vượt quá khoản nợ"
            }

            require(transfer.amount <= receiverBalance) {
                "Số tiền vượt quá khoản phải thu"
            }

            group.copy(
                paid = group.paid + transfer
            )
        }
    }
}
