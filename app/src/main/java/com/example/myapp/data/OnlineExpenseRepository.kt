package com.example.myapp.data

import com.google.firebase.firestore.*
import com.google.firebase.firestore.Query.Direction.DESCENDING
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.tasks.await
import java.util.UUID

data class OnlineExpense(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val amount: Long = 0,
    val paidBy: String,
    val participants: List<String>,
    val author: String,
    val voided: Boolean = false,
    val categoryId: String? = null
) {
    fun validate(
        group: SharedGroup,
        uid: String
    ) {
        require(
            author == uid && group.isMember(uid)
        ) {
            "Tài khoản không hợp lệ"
        }

        require(title.trim().length in 1..100) {
            "Nhập nội dung từ 1 đến 100 ký tự"
        }

        require(amount in 1L..999_999_999_999L) {
            "Nhập số tiền dương, tối đa 12 chữ số"
        }

        require(group.isMember(paidBy)) {
            "Người trả không thuộc nhóm"
        }

        require(
            participants.isNotEmpty()
                    && participants.all(group::isMember)
                    && participants.distinct().size == participants.size
        ) {
            "Kiểm tra người cùng chia"
        }

        categoryId?.let { id ->
            require(id.trim().length in 1..40) {
                "Danh mục không hợp lệ"
            }
        }
    }
}

data class ExpenseBook(
    val uid: String = "",
    val names: Map<String, String> = emptyMap(),
    val rows: List<OnlineExpense> = emptyList(),
    val error: String? = null,
    val payments: List<Payment> = emptyList()
) {
    fun label(id: String): String {
        if (id == uid) return "Bạn"
        return (names[id] ?: "Thành viên") + " · " + id.takeLast(6)
    }
}

class OnlineExpenseRepository(
    private val db: FirebaseFirestore
) {
    private fun groupRef(id: String) = db.collection("sharedGroups").document(id)

    private fun Query.confirmed() =
        snapshots(MetadataChanges.INCLUDE)
            .filter { !it.metadata.hasPendingWrites() }
            .map {
                if (it.metadata.isFromCache) {
                    null
                } else {
                    it.documents
                }
            }

    private fun readPayment(
        doc: DocumentSnapshot
    ) = Payment(
        id = doc.id,
        transfer = Transfer(
            requireNotNull(
                doc.getString("sender")
            ),

            requireNotNull(
                doc.getString("receiver")
            ),

            requireNotNull(
                doc.getLong("amount")
            )
        ),
        status = requireNotNull(
            doc.getString("status")
        )
    )

    fun observe(
        id: String,
        uid: String
    ): Flow<ExpenseBook> {
        val ref = groupRef(id)
        return combine(
            ref.collection("names")
                .confirmed(),

            ref.collection("expenses")
                .orderBy("createdAt", DESCENDING)
                .confirmed(),

            ref.collection("payments")
                .orderBy("createdAt", DESCENDING)
                .confirmed()

        ) { profiles, docs, receipts ->
            if (
                profiles == null ||
                docs == null ||
                receipts == null
            ) {
                return@combine ExpenseBook(
                    error = "Đang chờ máy chủ xác nhận dữ liệu."
                )
            }

            val names = profiles.associate {
                it.id to requireNotNull(
                    it.getString("name")
                )
            }

            val rows = docs.map { d ->
                OnlineExpense(
                    id = d.id,
                    voided = d.contains("voidedAt"),
                    title = requireNotNull(
                        d.getString("title")
                    ),
                    amount = requireNotNull(
                        d.getLong("amount")
                    ),
                    paidBy = requireNotNull(
                        d.getString("paidBy")
                    ),
                    participants =
                        (d.get("participants") as List<*>)
                            .map { it as String },
                    author = requireNotNull(
                        d.getString("author")
                    ),
                    categoryId = d.getString("categoryId")
                        ?.trim()
                        ?.takeIf { it.isNotEmpty() }
                )
            }

            ExpenseBook(
                uid,
                names,
                rows,
                payments = receipts.map(::readPayment)
            )
        }.flowOn(kotlinx.coroutines.Dispatchers.Default)
    }

    suspend fun rename(
        id: String,
        uid: String,
        name: String
    ) {
        require(name.trim().length in 1..40) {
            "Tên cần từ 1 đến 40 ký tự"
        }

        val ref = groupRef(id).collection("names").document(uid)

        db.runTransaction { tx ->
            tx.set(ref, mapOf("name" to name.trim()))

            Unit

        }.await()
    }

    suspend fun add(
        group: SharedGroup,
        uid: String,
        row: OnlineExpense
    ) {
        row.validate(group, uid)
        val ref = groupRef(group.id).collection("expenses").document(row.id)

        val payload = buildMap<String, Any> {
            put("title", row.title.trim())
            put("amount", row.amount)
            put("paidBy", row.paidBy)
            put("participants", row.participants)
            put("author", uid)
            put("createdAt", FieldValue.serverTimestamp())
            row.categoryId?.trim()?.takeIf { it.isNotEmpty() }?.let {
                put("categoryId", it)
            }
        }

        db.runTransaction { tx ->
            tx.set(ref, payload)

            Unit

        }.await()
    }

    suspend fun report(
        id: String,
        uid: String,
        book: ExpenseBook,
        t: Transfer
    ) {
        require(uid == book.uid && uid == t.from) {
            "Sai người gửi"
        }

        val mine = book.payments.filter { it.transfer.from == uid }

        require(
            mine.none { it.status == "pending" }
        ) {
            "Đang chờ xác nhận"
        }

        val seq = mine.size

        val ref = groupRef(id)
            .collection("payments")
            .document("${uid}_$seq")

        db.runTransaction { tx ->
            require(!tx.get(ref).exists()) {
                "Đã ghi nhận. Hãy kiểm tra lại."
            }

            tx.set(
                ref,
                mapOf(
                    "sender" to uid,
                    "receiver" to t.to,
                    "amount" to t.amount,
                    "seq" to seq,
                    "status" to "pending",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )

            Unit

        }.await()
    }

    suspend fun resolve(
        id: String,
        uid: String,
        p: Payment,
        status: String
    ) {
        require(p.allows(uid, status)) {
            "Bạn không được thực hiện thao tác này"
        }

        val ref = groupRef(id)
            .collection("payments")
            .document(p.id)

        db.runTransaction { tx ->
            val doc = tx.get(ref)

            require(doc.exists() && readPayment(doc) == p) {
                "Yêu cầu đã thay đổi"
            }

            tx.update(
                ref,

                mapOf<String, Any>(
                    "status" to status,
                    "resolvedAt" to FieldValue.serverTimestamp()
                )
            )

            Unit

        }.await()
    }

    suspend fun voidExpense(
        id: String,
        uid: String,
        row: OnlineExpense
    ) {
        require(row.author == uid && !row.voided) {
            "Không thể hủy khoản chi này"
        }

        val ref = groupRef(id)
            .collection("expenses")
            .document(row.id)

        db.runTransaction { tx ->
            tx.update(
                ref,
                "voidedAt",
                FieldValue.serverTimestamp()
            )

            Unit

        }.await()
    }

    // Chủ nhóm đổi tên nhóm
    suspend fun renameGroup(
        group: SharedGroup,
        uid: String,
        name: String
    ) {
        val clean = name.trim()

        require(group.isOwner(uid)) {
            "Chỉ chủ nhóm được đổi tên nhóm"
        }

        require(clean.length in 1..100) {
            "Tên nhóm cần từ 1 đến 100 ký tự"
        }

        val ref = groupRef(group.id)

        db.runTransaction { tx ->
            tx.update(ref, "name", clean)

            Unit

        }.await()
    }

    // Chủ nhóm mời một thành viên ra. Người đó vẫn nằm trong sổ (ledgerUids)
    // để lịch sử khoản chi và công nợ cũ còn đọc được, giống khi tự rời nhóm.
    suspend fun removeMember(
        group: SharedGroup,
        uid: String,
        target: String
    ) {
        require(group.isOwner(uid)) {
            "Chỉ chủ nhóm được mời thành viên ra"
        }

        require(target != group.ownerUid && group.isMember(target)) {
            "Không thể mời người này ra khỏi nhóm"
        }

        val ref = groupRef(group.id)

        db.runTransaction { tx ->
            val data = requireNotNull(
                tx.get(ref).data
            )
            require(SharedGroup.fromDocument(group.id, data) == group) {
                "Nhóm vừa thay đổi. Hãy kiểm tra lại."
            }

            tx.update(
                ref,
                mapOf<String, Any>(
                    "ledgerUids" to group.accountingOrder,
                    "memberUids" to (group.memberUids - target)
                )
            )

            Unit

        }.await()
    }

    // Chủ nhóm xóa hẳn nhóm: khoản chi, thanh toán, tên hiển thị, mã mời rồi
    // tới tài liệu nhóm. Tài liệu nhóm bị xóa sau cùng vì Rules cần đọc nó để
    // biết ai là chủ nhóm khi xóa các tài liệu con.
    suspend fun deleteGroup(
        group: SharedGroup,
        uid: String
    ) {
        require(group.isOwner(uid)) {
            "Chỉ chủ nhóm được xóa nhóm"
        }

        val ref = groupRef(group.id)

        val children = listOf("expenses", "payments", "names").flatMap { name ->
            ref.collection(name)
                .get(Source.SERVER)
                .await()
                .documents
                .map { it.reference }
        }

        val invites = db.collection("groupInvites")
            .whereEqualTo("ownerUid", uid)
            .whereEqualTo("groupId", group.id)
            .get(Source.SERVER)
            .await()
            .documents
            .map { it.reference }

        // Mỗi lần ghi tối đa 500 thao tác; chừa chỗ cho tài liệu nhóm ở lượt cuối.
        val chunks = (children + invites).chunked(400)

        for (chunk in chunks) {
            db.runBatch { batch ->
                chunk.forEach(batch::delete)
            }.await()
        }

        db.runTransaction { tx ->
            val data = requireNotNull(
                tx.get(ref).data
            ) {
                "Nhóm không còn tồn tại"
            }

            require(SharedGroup.fromDocument(group.id, data).isOwner(uid)) {
                "Chỉ chủ nhóm được xóa nhóm"
            }

            tx.delete(ref)

            Unit

        }.await()
    }

    suspend fun leave(
        group: SharedGroup,
        uid: String
    ) {
        val ref = groupRef(group.id)

        db.runTransaction { tx ->
            val data = requireNotNull(
                tx.get(ref).data
            )
            require(SharedGroup.fromDocument(group.id, data) == group) {
                "Nhóm vừa thay đổi. Hãy kiểm tra lại."
            }

            tx.update(
                ref,
                mapOf<String, Any>(
                    "ledgerUids" to group.accountingOrder,
                    "memberUids" to (group.memberUids - uid)
                )
            )

            Unit

        }.await()
    }
}