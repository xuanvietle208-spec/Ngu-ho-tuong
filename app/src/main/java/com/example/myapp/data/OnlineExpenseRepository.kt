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
    // Chỉ người ghi mới hủy được, và chỉ khi người trả cùng mọi người chia vẫn còn trong nhóm.
    // Nếu ai đó đã rời nhóm, hủy khoản chi sẽ làm phát sinh nợ mà họ không thanh toán được nữa.
    fun canVoid(
        group: SharedGroup,
        uid: String
    ): Boolean =
        author == uid &&
                !voided &&
                group.isMember(uid) &&
                group.isMember(paidBy) &&
                participants.all(group::isMember)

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

    private fun readExpense(d: DocumentSnapshot) = OnlineExpense(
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

    private fun buildBook(
        uid: String,
        profiles: List<DocumentSnapshot>,
        docs: List<DocumentSnapshot>,
        receipts: List<DocumentSnapshot>
    ) = ExpenseBook(
        uid,
        profiles.associate {
            it.id to requireNotNull(
                it.getString("name")
            )
        },
        docs.map(::readExpense),
        payments = receipts.map(::readPayment)
    )

    // Đọc sổ mới nhất thẳng từ máy chủ, không dùng bộ nhớ đệm; dùng ngay trước khi mời ai đó ra
    private suspend fun loadBookFromServer(
        id: String,
        uid: String
    ): ExpenseBook {
        val ref = groupRef(id)

        val profiles = ref.collection("names").get(Source.SERVER).await().documents
        val docs = ref.collection("expenses").orderBy("createdAt", DESCENDING).get(Source.SERVER).await().documents
        val receipts = ref.collection("payments").orderBy("createdAt", DESCENDING).get(Source.SERVER).await().documents

        return buildBook(uid, profiles, docs, receipts)
    }

    // Mọi lần ghi khoản chi hoặc thanh toán đều tăng bộ đếm sổ của nhóm trong cùng giao dịch
    private fun Transaction.bumpLedger(id: String) {
        update(groupRef(id), "ledgerRev", FieldValue.increment(1))
    }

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

            buildBook(uid, profiles, docs, receipts)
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
            tx.bumpLedger(group.id)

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
            tx.bumpLedger(id)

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
            tx.bumpLedger(id)

            Unit

        }.await()
    }

    suspend fun voidExpense(
        group: SharedGroup,
        uid: String,
        row: OnlineExpense
    ) {
        require(row.canVoid(group, uid)) {
            "Không thể hủy khoản chi này. Có thể người trả hoặc người chia đã rời nhóm."
        }

        val id = group.id

        val ref = groupRef(id)
            .collection("expenses")
            .document(row.id)

        db.runTransaction { tx ->
            tx.update(
                ref,
                "voidedAt",
                FieldValue.serverTimestamp()
            )
            tx.bumpLedger(id)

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
    //
    // Công nợ được kiểm tra lại trên dữ liệu mới nhất từ máy chủ, rồi giao dịch chỉ ghi khi
    // nhóm (kể cả bộ đếm sổ ledgerRev) không đổi kể từ lúc kiểm tra. Mọi khoản chi hoặc thanh
    // toán ghi chen vào giữa đều làm tăng ledgerRev nên giao dịch bị từ chối.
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

        val fresh = SharedGroup.fromDocument(
            group.id,
            requireNotNull(ref.get(Source.SERVER).await().data) {
                "Nhóm không còn tồn tại"
            }
        )

        require(!fresh.deleting) {
            "Nhóm đang được xóa"
        }

        require(loadBookFromServer(group.id, uid).canRemove(fresh, target)) {
            "Thành viên cần tất toán và xử lý xong yêu cầu trước khi bị mời ra."
        }

        db.runTransaction { tx ->
            val data = requireNotNull(
                tx.get(ref).data
            )
            require(SharedGroup.fromDocument(group.id, data) == fresh) {
                "Sổ nhóm vừa thay đổi. Hãy kiểm tra lại công nợ."
            }

            tx.update(
                ref,
                mapOf<String, Any>(
                    "ledgerUids" to fresh.accountingOrder,
                    "memberUids" to (fresh.memberUids - target)
                )
            )

            Unit

        }.await()
    }

    // Chủ nhóm xóa hẳn nhóm. Việc xóa gồm nhiều lần ghi nên làm theo thứ tự có thể chạy lại:
    //  1. đánh dấu nhóm "đang xóa": từ đây không ghi thêm được và thành viên không còn thấy nhóm;
    //  2. xóa khoản chi, thanh toán, tên hiển thị, mã mời;
    //  3. xóa tài liệu nhóm sau cùng (Rules cần nó để biết ai là chủ nhóm khi xóa tài liệu con).
    // Nếu bị gián đoạn, gọi lại hàm này sẽ làm tiếp từ chỗ dở dang.
    suspend fun deleteGroup(
        group: SharedGroup,
        uid: String
    ) {
        require(group.isOwner(uid)) {
            "Chỉ chủ nhóm được xóa nhóm"
        }

        val ref = groupRef(group.id)

        db.runTransaction { tx ->
            val data = requireNotNull(
                tx.get(ref).data
            ) {
                "Nhóm không còn tồn tại"
            }

            require(SharedGroup.fromDocument(group.id, data).isOwner(uid)) {
                "Chỉ chủ nhóm được xóa nhóm"
            }

            if (data["deletingAt"] == null) {
                tx.update(ref, "deletingAt", FieldValue.serverTimestamp())
            }

            Unit

        }.await()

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

        // Mỗi lần ghi tối đa 500 thao tác.
        for (chunk in (children + invites).chunked(400)) {
            db.runBatch { batch ->
                chunk.forEach(batch::delete)
            }.await()
        }

        db.runTransaction { tx ->
            val data = tx.get(ref).data ?: return@runTransaction Unit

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