package com.example.myapp.data

import com.example.myapp.domain.Catalog
import com.example.myapp.domain.FinanceData
import com.example.myapp.domain.FinanceDate

/**
 * Sao lưu dữ liệu tài chính cá nhân (ví, giao dịch, ngân sách, mục tiêu, danh mục) lên cloud.
 * Nhóm chia tiền đã nằm sẵn trên Firestore nên không được sao lưu ở đây.
 */
interface BackupRepository {
    /** Bản sao lưu hoàn chỉnh mới nhất; `null` nếu chưa có. */
    suspend fun latest(): Result<BackupInfo?>

    /**
     * Sao lưu toàn bộ [data], thay thế các bản sao lưu cũ.
     *
     * [replacing] là id bản mới nhất mà người dùng đã thấy và đồng ý thay thế (`null` nếu chưa có bản nào).
     * Nếu trên cloud đã có bản khác (ví dụ thiết bị khác vừa sao lưu) thì từ chối, không ghi gì.
     */
    suspend fun backup(data: FinanceData, replacing: String?): Result<BackupInfo>

    /**
     * Đọc đúng bản sao lưu [backupId] (không tự chọn bản khác); chỉ trả về khi đọc đủ và hợp lệ.
     * Chưa ghi gì vào máy.
     */
    suspend fun restore(backupId: String): Result<FinanceData>
}

/** Lỗi có thông báo tiếng Việt, hiển thị thẳng cho người dùng. */
class BackupException(message: String, cause: Throwable? = null) : Exception(message, cause)

data class BackupCounts(
    val wallets: Int = 0,
    val txns: Int = 0,
    val budgets: Int = 0,
    val goals: Int = 0,
    val categories: Int = 0,
) {
    val total: Int get() = wallets + txns + budgets + goals + categories
}

/** Số lượng từng loại dữ liệu đang có trên máy. */
fun FinanceData.backupCounts() = BackupCounts(wallets.size, txns.size, budgets.size, goals.size, categories.size)

data class BackupInfo(
    val id: String,
    val createdAtMillis: Long,
    val counts: BackupCounts,
)

/** Một phần tử đã chuyển sang dạng Map để ghi vào Firestore. */
class BackupItem(val fields: Map<String, Any?>)

/** Dữ liệu sao lưu tách theo loại; mỗi loại là một subcollection trên Firestore. */
class BackupPayload(
    val wallets: List<BackupItem> = emptyList(),
    val txns: List<BackupItem> = emptyList(),
    val budgets: List<BackupItem> = emptyList(),
    val goals: List<BackupItem> = emptyList(),
    val categories: List<BackupItem> = emptyList(),
) {
    val counts: BackupCounts
        get() = BackupCounts(wallets.size, txns.size, budgets.size, goals.size, categories.size)
}

/**
 * Chuyển [FinanceData] ↔ [BackupPayload]. Là hàm thuần nên kiểm thử được mà không cần Firebase.
 *
 * Mỗi phần tử có trường `pos` (vị trí trong danh sách) để khôi phục đúng thứ tự.
 * Phần tử không dùng id làm khóa tài liệu, vì id có thể chứa ký tự Firestore không cho phép.
 */
object BackupCodec {
    /** Phiên bản định dạng; tăng khi đổi cấu trúc trường. */
    const val SCHEMA = 2

    /**
     * Chuyển dữ liệu trên máy thành bản sao lưu. Kiểm tra như khi khôi phục, để dữ liệu hỏng
     * trên máy không bao giờ được đẩy lên thay thế một bản sao lưu đang tốt.
     * @throws IllegalArgumentException nếu dữ liệu trên máy không hợp lệ.
     */
    fun encode(data: FinanceData): BackupPayload = encodeValidated(data.also(::validate))

    private fun encodeValidated(data: FinanceData): BackupPayload = BackupPayload(
        wallets = data.wallets.mapIndexed { i, w ->
            BackupItem(mapOf("pos" to i, "id" to w.id, "name" to w.name, "balance" to w.balance, "iconKey" to w.iconKey))
        },
        txns = data.txns.mapIndexed { i, t ->
            BackupItem(
                buildMap {
                    put("pos", i)
                    put("id", t.id)
                    put("title", t.title)
                    put("categoryId", t.categoryId)
                    put("walletId", t.walletId)
                    t.toWalletId?.let { put("toWalletId", it) }
                    put("amount", t.amount)
                    put("type", t.type.name)
                    put("day", t.day)
                    t.nextRepeatDay?.let { put("nextRepeatDay", it) }
                },
            )
        },
        budgets = data.budgets.mapIndexed { i, b ->
            BackupItem(mapOf("pos" to i, "categoryId" to b.categoryId, "limit" to b.limit))
        },
        goals = data.goals.mapIndexed { i, g ->
            BackupItem(mapOf("pos" to i, "name" to g.name, "target" to g.target, "saved" to g.saved))
        },
        categories = data.categories.mapIndexed { i, c ->
            BackupItem(
                mapOf(
                    "pos" to i, "id" to c.id, "name" to c.name, "type" to c.type.name,
                    "iconKey" to c.iconKey, "colorHex" to c.colorHex, "sort" to c.pos,
                ),
            )
        },
    )

    /**
     * Đọc và kiểm tra toàn bộ bản sao lưu: trường, kiểu, id trùng, tham chiếu ví và ngày giao dịch.
     * @throws IllegalArgumentException nếu có gì không hợp lệ; khi đó không được ghi gì vào máy.
     */
    fun decode(payload: BackupPayload): FinanceData = build(payload).also(::validate)

    private fun build(payload: BackupPayload): FinanceData = FinanceData(
        wallets = payload.wallets.ordered().map {
            Wallet(it.str("id"), it.str("name"), it.long("balance"), it.str("iconKey"))
        },
        txns = payload.txns.ordered().map {
            Txn(
                id = it.long("id"),
                title = it.str("title"),
                categoryId = it.str("categoryId"),
                walletId = it.str("walletId"),
                toWalletId = it.optionalStr("toWalletId"),
                amount = it.long("amount"),
                type = it.enum("type"),
                day = it.int("day"),
                nextRepeatDay = if ("nextRepeatDay" in it) it.int("nextRepeatDay") else null,
            )
        },
        budgets = payload.budgets.ordered().map { Budget(it.str("categoryId"), it.long("limit")) },
        goals = payload.goals.ordered().map { Goal(it.str("name"), it.long("target"), it.long("saved")) },
        categories = payload.categories.ordered().map {
            Category(
                id = it.str("id"),
                name = it.str("name"),
                type = it.enum("type"),
                iconKey = it.str("iconKey"),
                colorHex = it.long("colorHex"),
                pos = it.int("sort"),
            )
        },
    )

    /** Mô tả vấn đề đầu tiên của [data], hoặc `null` nếu hợp lệ. */
    fun problemOf(data: FinanceData): String? = try {
        validate(data)
        null
    } catch (e: IllegalArgumentException) {
        e.message
    }

    /** @throws IllegalArgumentException với mô tả vấn đề đầu tiên tìm thấy. */
    fun validate(d: FinanceData) {
        requireUnique("ví", d.wallets.map { it.id })
        requireUnique("giao dịch", d.txns.map { it.id.toString() })
        requireUnique("ngân sách", d.budgets.map { it.categoryId })
        requireUnique("danh mục", d.categories.map { it.id })

        // Ví trống cuối cùng có thể được xóa trong khi vẫn còn mục tiêu hoặc danh mục riêng.
        require(d.wallets.isNotEmpty() || d.goals.isNotEmpty() || d.budgets.isNotEmpty() ||
            d.categories.isNotEmpty()) { "bản sao lưu trống" }
        require(d.wallets.all { it.id.isNotBlank() && it.name.isNotBlank() }) { "ví thiếu tên hoặc mã" }
        val types = (Catalog.categories + d.categories).associate { it.id to it.type }
        require(d.categories.all { it.id.isNotBlank() && it.name.isNotBlank() }) { "danh mục không hợp lệ" }
        for (b in d.budgets) {
            require(b.limit > 0 && types[b.categoryId] == TxType.EXPENSE) { "ngân sách không hợp lệ" }
        }
        for (g in d.goals) {
            require(g.name.isNotBlank() && g.target > 0 && g.saved in 0..g.target) {
                "mục tiêu tiết kiệm không hợp lệ"
            }
        }

        val walletIds = d.wallets.map { it.id }.toSet()
        for (t in d.txns) {
            require(t.amount > 0) { "số tiền giao dịch phải dương" }
            require(t.id in 1 until Long.MAX_VALUE) { "mã giao dịch không hợp lệ" }
            require(types[t.categoryId] == t.type) { "danh mục giao dịch không hợp lệ" }
            require(t.type == TxType.TRANSFER || t.toWalletId == null) { "giao dịch có ví đích không hợp lệ" }
            require(t.walletId in walletIds) { "giao dịch ${t.id} dùng ví '${t.walletId}' không tồn tại" }
            t.toWalletId?.let {
                require(it in walletIds) { "giao dịch ${t.id} chuyển tới ví '$it' không tồn tại" }
            }
            require(FinanceDate.isValid(t.day)) { "giao dịch ${t.id} có ngày không hợp lệ (${t.day})" }
            t.nextRepeatDay?.let { due ->
                require(t.amount > 0 && FinanceDate.isValid(due) && due > t.day) {
                    "Lịch lặp của giao dịch ${t.id} không hợp lệ"
                }
            }
            if (t.type == TxType.TRANSFER) {
                require(t.toWalletId != null) { "giao dịch chuyển ví ${t.id} thiếu ví đích" }
                require(t.toWalletId != t.walletId) {
                    "giao dịch chuyển ví ${t.id} có ví nguồn và ví đích trùng nhau ('${t.walletId}')"
                }
            }
        }
    }

    private fun requireUnique(what: String, ids: List<String>) {
        val dup = ids.groupingBy { it }.eachCount().entries.firstOrNull { it.value > 1 }?.key
        require(dup == null) { "$what bị trùng id '$dup'" }
    }

    private fun List<BackupItem>.ordered(): List<Map<String, Any?>> =
        map { it.fields }.sortedBy { it.int("pos") }.also { rows ->
            rows.forEachIndexed { i, row ->
                val pos = row.int("pos")
                require(pos >= 0 && (i == 0 || rows[i - 1].int("pos") != pos)) { "vị trí pos không hợp lệ" }
            }
        }

    private fun bad(key: String): Nothing =
        throw IllegalArgumentException("thiếu hoặc sai trường '$key'")

    private fun Map<String, Any?>.str(key: String): String = this[key] as? String ?: bad(key)
    private fun Map<String, Any?>.optionalStr(key: String): String? =
        if (this[key] == null) null else this[key] as? String ?: bad(key)

    private fun Map<String, Any?>.long(key: String): Long = when (val n = this[key]) {
        is Long -> n
        is Int -> n.toLong()
        else -> bad(key)
    }

    private fun Map<String, Any?>.int(key: String): Int {
        val v = long(key)
        if (v < Int.MIN_VALUE || v > Int.MAX_VALUE) bad(key)
        return v.toInt()
    }

    private inline fun <reified E : Enum<E>> Map<String, Any?>.enum(key: String): E =
        enumValues<E>().firstOrNull { it.name == this[key] } ?: bad(key)
}
