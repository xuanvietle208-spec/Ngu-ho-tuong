package com.example.myapp.data

/** Model thuần Kotlin (không phụ thuộc Android/Compose) và bất biến. */

enum class TxType(val label: String) { EXPENSE("Chi tiêu"), INCOME("Thu nhập"), TRANSFER("Chuyển ví") }

data class Category(
    val id: String,
    val name: String,
    val type: TxType,
    val iconKey: String = "category",
    val colorHex: Long = 0xFF4CAF50,
    val pos: Int = 0,
)

/** [iconKey]: "cash", "bank" hoặc "wallet"; tầng giao diện đổi sang biểu tượng. */
data class Wallet(val id: String, val name: String, val balance: Long, val iconKey: String)

data class Txn(
    val id: Long,
    val title: String,
    val categoryId: String,
    val walletId: String,
    val toWalletId: String? = null,
    val amount: Long,
    val type: TxType,
    val day: Int, // Ngày giao dịch theo định dạng YYYYMMDD
    val nextRepeatDay: Int? = null, // Chỉ giao dịch gốc giữ lịch lặp
)

data class Budget(val categoryId: String, val limit: Long)

data class Goal(
    val name: String,
    val target: Long,
    val saved: Long
) {

    // Số tiền còn thiếu
    val remaining: Long
        get() = (target - saved).coerceAtLeast(0L)

    // Đã hoàn thành hay chưa
    val isCompleted: Boolean
        get() = target > 0L && saved >= target

    // Tỷ lệ hoàn thành
    val progress: Float
        get() = if (target > 0L) {
            (saved.toFloat() / target.toFloat())
                .coerceIn(0f, 1f)
        } else {
            0f
        }

    // Phần trăm hoàn thành
    val percentage: Int
        get() = when {
            target <= 0L -> 0
            isCompleted -> 100
            else -> (saved.toDouble() * 100 / target)
                .toInt()
                .coerceIn(0, 99)
        }
}

data class Member(val id: String, val name: String)

data class GroupExpense(
    val id: Long,
    val title: String,
    val paidBy: String,
    val amount: Long,
    val participants: List<String>,
    // Phần của từng người khi chia theo số tiền; null là chia đều.
    val shares: Map<String, Long>? = null,
)

// Các phần chia riêng phải đủ người cùng chia, đều dương và cộng lại bằng khoản chi.
fun sharesError(amount: Long, participants: List<String>, shares: Map<String, Long>): String? {
    if (shares.keys != participants.toSet() || shares.values.any { it <= 0L }) {
        return "Nhập số tiền cho từng người cùng chia"
    }
    val left = amount - shares.values.sum()
    return when {
        left > 0L -> "Các phần còn thiếu ${left.vnd()} so với khoản chi"
        left < 0L -> "Các phần vượt ${(-left).vnd()} so với khoản chi"
        else -> null
    }
}

data class Transfer(val from: String, val to: String, val amount: Long)

data class Group(
    val id: String,
    val name: String,
    val members: List<Member>,
    val expenses: List<GroupExpense> = emptyList(),
    val paid: List<Transfer> = emptyList(),
) {
    val total: Long get() = expenses.sumOf { it.amount }

    fun memberName(id: String) = members.firstOrNull { it.id == id }?.name ?: "?"

    // Kiểm tra tính hợp lệ của dữ liệu nhóm
    fun dataError(): String? {
        val memberIds = members.map { it.id }.toSet()

        if (members.isEmpty()) {
            return "Nhóm chưa có thành viên"
        }

        if (members.any { it.id.isBlank() || it.name.isBlank() }) {
            return "Thông tin thành viên không hợp lệ"
        }

        if (memberIds.size != members.size) {
            return "ID thành viên bị trùng"
        }

        val expenseIds = mutableSetOf<Long>()

        for (expense in expenses) {

            if (!expenseIds.add(expense.id)) {
                return "ID khoản chi bị trùng"
            }

            if (expense.title.isBlank()) {
                return "Nội dung khoản chi không hợp lệ"
            }

            if (expense.amount <= 0L) {
                return "Số tiền khoản chi không hợp lệ"
            }

            if (expense.paidBy !in memberIds) {
                return "Người trả tiền không thuộc nhóm"
            }

            if (expense.participants.isEmpty()) {
                return "Khoản chi chưa có người tham gia"
            }

            if (
                expense.participants.distinct().size !=
                expense.participants.size
            ) {
                return "Thành viên tham gia bị trùng"
            }

            if (expense.participants.any { it !in memberIds }) {
                return "Người tham gia không thuộc nhóm"
            }

            expense.shares?.let { shares ->
                sharesError(expense.amount, expense.participants, shares)?.let { return it }
            }
        }

        for (transfer in paid) {

            if (transfer.amount <= 0L) {
                return "Số tiền thanh toán không hợp lệ"
            }

            if (transfer.from == transfer.to) {
                return "Không thể tự thanh toán cho chính mình"
            }

            if (
                transfer.from !in memberIds ||
                transfer.to !in memberIds
            ) {
                return "Thành viên thanh toán không thuộc nhóm"
            }
        }

        return null
    }

    // Chia đều tiền và phân bổ phần dư
    fun splitAmount(
        amount: Long,
        participants: List<String>
    ): Map<String, Long> {
        require(amount > 0L) {
            "Số tiền phải lớn hơn 0"
        }

        require(participants.isNotEmpty()) {
            "Phải có ít nhất một người tham gia"
        }

        val selectedIds = participants.toSet()

        require(selectedIds.size == participants.size) {
            "Thành viên tham gia bị trùng"
        }

        // Giữ thứ tự thành viên trong nhóm
        val orderedIds = members
            .map { it.id }
            .filter { it in selectedIds }

        require(orderedIds.size == selectedIds.size) {
            "Thành viên không tồn tại trong nhóm"
        }

        val count = orderedIds.size

        val base = amount / count
        val remainder = amount % count

        return orderedIds.mapIndexed { index, memberId ->

            val extra = if (index.toLong() < remainder) {
                1L
            } else {
                0L
            }

            memberId to (base + extra)

        }.toMap()
    }

    // Phần mỗi người phải chịu trong một khoản chi
    private fun sharesOf(expense: GroupExpense): Map<String, Long> =
        expense.shares ?: splitAmount(expense.amount, expense.participants)

    // Số dư từng người: dương = được nhận lại, âm = còn nợ
    fun balances(): Map<String, Long> = calculateBalances(null)

    internal fun calculateBalances(totals: MutableMap<String, Long>?): Map<String, Long> {

        // Khởi tạo số dư của từng thành viên
        val balances = members
            .associate { it.id to 0L }
            .toMutableMap()

        // Xử lý các khoản chi
        for (expense in expenses) {

            val shares = sharesOf(expense)

            // Người trả trước được ghi nhận số tiền đã ứng
            balances[expense.paidBy] =
                balances.getValue(expense.paidBy) +
                        expense.amount

            // Trừ phần chi phí của từng thành viên
            for ((memberId, share) in shares) {
                if (totals != null) totals[memberId] = (totals[memberId] ?: 0L) + share

                balances[memberId] =
                    balances.getValue(memberId) - share
            }
        }

        // Xử lý các khoản đã thanh toán
        for (transfer in paid) {

            balances[transfer.from] =
                balances.getValue(transfer.from) +
                        transfer.amount

            balances[transfer.to] =
                balances.getValue(transfer.to) -
                        transfer.amount
        }

        return balances
    }

    // Tổng chi phí thực tế của một thành viên
    fun shareOf(memberId: String): Long {

        return expenses.sumOf { expense -> sharesOf(expense)[memberId] ?: 0L }
    }

    // Gợi ý thanh toán tối thiểu số giao dịch
    fun suggestions(): List<Transfer> = suggestions(balances())

    internal fun suggestions(b: Map<String, Long>): List<Transfer> {
        val debtors = b.entries.filter { it.value < 0 }.sortedBy { it.value }.map { it.key to -it.value }.toMutableList()
        val creditors = b.entries.filter { it.value > 0 }.sortedByDescending { it.value }.map { it.key to it.value }.toMutableList()
        val res = mutableListOf<Transfer>()
        var i = 0
        var j = 0
        while (i < debtors.size && j < creditors.size) {
            val pay = minOf(debtors[i].second, creditors[j].second)
            if (pay > 0) res.add(Transfer(debtors[i].first, creditors[j].first, pay))
            debtors[i] = debtors[i].first to (debtors[i].second - pay)
            creditors[j] = creditors[j].first to (creditors[j].second - pay)
            if (debtors[i].second == 0L) i++
            if (creditors[j].second == 0L) j++
        }
        return res
    }
}

// Số dư giữ dấu âm. Dòng thu/chi dùng dấu riêng theo loại giao dịch.
fun Long.vnd() = (if (this < 0) "−" else "") + vndMagnitude()

fun Long.vndSigned(plus: Boolean) = (if (plus) "+" else "−") + vndMagnitude()

private fun Long.vndMagnitude(): String {
    val s = toString().removePrefix("-")
    val sb = StringBuilder()
    s.reversed().forEachIndexed { i, ch ->
        if (i > 0 && i % 3 == 0) sb.append('.')
        sb.append(ch)
    }
    return sb.reverse().toString() + " đ"
}
