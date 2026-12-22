package com.example.myapp.data

import com.google.firebase.Timestamp
import com.google.firebase.firestore.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.tasks.await
import java.util.UUID

// Khớp với validShares trong firestore.rules: Rules không có vòng lặp nên phải giới hạn số người.
const val MAX_CUSTOM_SHARES = 15

data class OnlineExpense(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val amount: Long = 0,
    val paidBy: String,
    val participants: List<String>,
    val author: String,
    val voided: Boolean = false,
    val categoryId: String? = null,
    // Phần của từng người khi chia theo số tiền; null là chia đều. Đang nhập thì có thể còn thiếu.
    val shares: Map<String, Long>? = null
) {
    // Người ghi hoặc chủ nhóm hủy được, và chỉ khi người trả cùng mọi người chia vẫn còn trong nhóm.
    // Nếu ai đó đã rời nhóm, hủy khoản chi sẽ làm phát sinh nợ mà họ không thanh toán được nữa.
    fun canVoid(
        group: SharedGroup,
        uid: String
    ): Boolean =
        (author == uid || group.isOwner(uid)) &&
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

        shares?.let { parts ->
            require(participants.size <= MAX_CUSTOM_SHARES) {
                "Chia theo số tiền chỉ hỗ trợ tối đa $MAX_CUSTOM_SHARES người"
            }

            sharesError(amount, participants, parts)?.let { throw IllegalArgumentException(it) }
        }

        categoryId?.let { id ->
            require(id.trim().length in 1..40) {
                "Danh mục không hợp lệ"
            }
        }
    }

    // Số tiền chưa chia cho ai; âm là các phần đã vượt khoản chi
    val sharesLeft: Long get() = amount - (shares?.values?.sum() ?: amount)

    // Chia đều, hoặc các phần đã đủ người và cộng đúng khoản chi
    val sharesReady: Boolean
        get() = shares == null ||
                (participants.size <= MAX_CUSTOM_SHARES && sharesError(amount, participants, shares) == null)

    fun toggleParticipant(who: String): OnlineExpense =
        if (who in participants) copy(participants = participants - who, shares = shares?.minus(who))
        else copy(participants = participants + who)

    fun withShare(who: String, value: Long): OnlineExpense {
        val old = shares.orEmpty()
        return copy(shares = if (value > 0L) old + (who to value) else old - who)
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
    private val db: FirebaseFirestore,
    private val marks: LedgerMarks = MemoryLedgerMarks(),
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
            ?.takeIf { it.isNotEmpty() },
        shares = (d.get("shares") as Map<*, *>?)
            ?.entries
            ?.associate { it.key as String to it.value as Long }
    )

    // Không tải tên hiển thị để tính nợ. Đọc cả hai tập song song sau khi chốt ledgerRev.
    private suspend fun loadBookFromServer(id: String, uid: String): ExpenseBook = coroutineScope {
        val ref = groupRef(id)
        val rows = async {
            ref.collection("expenses").get(Source.SERVER).await().documents.map(::readExpense)
        }
        val payments = async {
            ref.collection("payments").get(Source.SERVER).await().documents.map(::readPayment)
        }
        ExpenseBook(uid = uid, rows = rows.await(), payments = payments.await())
    }

    // Mọi lần ghi khoản chi hoặc thanh toán đều tăng bộ đếm sổ của nhóm trong cùng giao dịch
    private fun Transaction.bumpLedger(id: String) {
        update(groupRef(id), "ledgerRev", FieldValue.increment(1))
    }

    private fun DocumentSnapshot.micros(field: String): Long? =
        getTimestamp(field)?.let { LedgerSync.micros(it.seconds, it.nanoseconds) }

    private fun <T> DocumentSnapshot.ledger(changeField: String, read: (DocumentSnapshot) -> T): LedgerDoc<T> {
        val created = requireNotNull(micros("createdAt"))
        return LedgerDoc(id, read(this), created, maxOf(created, micros(changeField) ?: created))
    }

    private fun timestampOf(micros: Long) =
        Timestamp(Math.floorDiv(micros, 1_000_000L), (Math.floorMod(micros, 1_000_000L) * 1_000).toInt())

    private suspend fun ledgerRev(group: DocumentReference): Long =
        group.get(Source.SERVER).await().getLong("ledgerRev") ?: 0L

    /**
     * Kiểm tra bộ nhớ đệm + phần thay đổi từ mốc [since] có đủ cả tập không. Trả bộ đã gộp và mốc mới,
     * hoặc null nếu bộ nhớ đệm thiếu (khi đó đọc lại toàn bộ). Sổ đổi giữa chừng thì thử lại.
     */
    private suspend fun <T> verify(
        group: DocumentReference,
        col: CollectionReference,
        changeField: String,
        since: Long,
        read: (DocumentSnapshot) -> T,
    ): Pair<List<LedgerDoc<T>>, Long>? {
        val cached = col.get(Source.CACHE).await().documents
        if (cached.isEmpty() || cached.any { it.metadata.hasPendingWrites() }) return null
        val base = try {
            cached.map { it.ledger(changeField, read) }
        } catch (_: RuntimeException) {
            return null
        }
        val from = timestampOf(since)
        repeat(3) {
            val before = ledgerRev(group)
            val (created, changed, count) = coroutineScope {
                val created = async { col.whereGreaterThanOrEqualTo("createdAt", from).get(Source.SERVER).await().documents }
                val changed = async { col.whereGreaterThanOrEqualTo(changeField, from).get(Source.SERVER).await().documents }
                val count = async { col.count().get(AggregateSource.SERVER).await().count }
                Triple(created.await(), changed.await(), count.await())
            }
            val after = ledgerRev(group)
            val merged = LedgerSync.merge(
                base,
                created.map { it.ledger(changeField, read) },
                changed.map { it.ledger(changeField, read) },
            )
            if (LedgerSync.isComplete(before, after, count, merged.size)) {
                return merged to (LedgerSync.watermark(merged) ?: since)
            }
            if (before == after) return null
        }
        return null
    }

    /**
     * Một tập của sổ nhóm ("expenses" hoặc "payments"), mới tạo trước. Phát null khi chưa có dữ liệu xác nhận
     * từ máy chủ. Có mốc thì chỉ đọc phần thay đổi, không thì đọc cả tập rồi lưu mốc (xem [LedgerSync]).
     */
    private fun <T> ledger(
        id: String,
        uid: String,
        name: String,
        changeField: String,
        read: (DocumentSnapshot) -> T,
    ): Flow<List<T>?> {
        val group = groupRef(id)
        val col = group.collection(name)
        val key = "$uid/$id/$name"
        fun List<DocumentSnapshot>.docs() = map { it.ledger(changeField, read) }

        // Mỗi ảnh chụp từ máy chủ nhất quán tại một thời điểm, nên mốc lấy từ đó là an toàn.
        val full: Flow<List<T>?> = col.confirmed().map { snap ->
            snap?.docs()?.let { all ->
                LedgerSync.watermark(all)?.let { marks.put(key, it) }
                LedgerSync.merge(all).map { it.value }
            }
        }

        fun live(base: List<LedgerDoc<T>>, since: Long): Flow<List<T>?> {
            val from = timestampOf(since)
            val created = col.whereGreaterThanOrEqualTo("createdAt", from).confirmed()
            val changed = col.whereGreaterThanOrEqualTo(changeField, from).confirmed()
            return combine(created, changed) { a, b ->
                if (a == null || b == null) null
                else LedgerSync.merge(base, a.docs(), b.docs()).map { it.value }
            }
        }

        return flow {
            val since = marks.get(key) ?: return@flow emitAll(full)
            emit(null)
            var wait = 2_000L
            while (true) {
                val result = try {
                    verify(group, col, changeField, since, read)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: FirebaseFirestoreException) {
                    // Mất mạng: chờ rồi thử lại, không đọc lại toàn bộ chỉ vì mạng chập chờn.
                    if (e.code == FirebaseFirestoreException.Code.UNAVAILABLE ||
                        e.code == FirebaseFirestoreException.Code.DEADLINE_EXCEEDED
                    ) {
                        delay(wait)
                        wait = minOf(wait * 2, 30_000L)
                        continue
                    }
                    null
                }
                if (result == null) {
                    marks.remove(key)
                    return@flow emitAll(full)
                }
                val (base, mark) = result
                marks.put(key, mark)
                return@flow emitAll(live(base, mark))
            }
        }
    }

    fun observe(
        id: String,
        uid: String
    ): Flow<ExpenseBook> {
        val ref = groupRef(id)
        // Tách ánh xạ theo listener để đổi tên không giải mã lại toàn bộ khoản chi và thanh toán.
        val names = ref.collection("names").confirmed().map { docs ->
            docs?.associate { it.id to requireNotNull(it.getString("name")) }
        }.distinctUntilChanged()
        val expenses = ledger(id, uid, "expenses", "voidedAt", ::readExpense).distinctUntilChanged()
        val payments = ledger(id, uid, "payments", "resolvedAt", ::readPayment).distinctUntilChanged()
        return combine(names, expenses, payments) { profiles, rows, receipts ->
            if (profiles == null || rows == null || receipts == null) {
                ExpenseBook(error = "Đang chờ máy chủ xác nhận dữ liệu.")
            } else ExpenseBook(uid, profiles, rows, payments = receipts)
        }.distinctUntilChanged().flowOn(Dispatchers.Default)
    }

    suspend fun flag(groupId: String, reporter: String, type: String, target: String) {
        val ref = db.collection("moderationReports").document(reporter)
            .collection("groups").document(groupId).collection("flags").document(type + "_" + target)
        db.runTransaction { tx ->
            if (!tx.get(ref).exists()) {
                tx.set(ref, mapOf("type" to type, "target" to target, "createdAt" to FieldValue.serverTimestamp()))
            }
            Unit
        }.await()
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
            row.shares?.let { put("shares", it) }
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

    suspend fun removeMember(group: SharedGroup, uid: String, target: String) {
        require(group.isOwner(uid)) { "Chỉ chủ nhóm được mời thành viên ra" }
        removeSettledMember(group, uid, target)
    }

    suspend fun leave(group: SharedGroup, uid: String) = removeSettledMember(group, uid, uid)

    // Không dùng sổ do UI vừa hiển thị để quyết định thay đổi thành viên.
    // Rules buộc mỗi lần ghi chi/thanh toán phải tăng ledgerRev cùng lúc.
    private suspend fun removeSettledMember(group: SharedGroup, uid: String, target: String) {
        val ref = groupRef(group.id)
        val fresh = SharedGroup.fromDocument(group.id, requireNotNull(ref.get(Source.SERVER).await().data) {
            "Nhóm không còn tồn tại"
        })
        require(!fresh.deleting && fresh.isMember(uid) && fresh.isMember(target) && !fresh.isOwner(target)) {
            "Thành viên hoặc nhóm đã thay đổi."
        }
        val settled = withContext(Dispatchers.Default) {
            loadBookFromServer(group.id, uid).canExit(fresh, target)
        }
        require(settled) { "Cần tất toán công nợ và xử lý hết các yêu cầu thanh toán trước." }
        db.runTransaction { tx ->
            val current = SharedGroup.fromDocument(group.id, requireNotNull(tx.get(ref).data))
            require(current == fresh) { "Sổ nhóm vừa thay đổi. Hãy kiểm tra lại công nợ." }
            tx.update(ref, mapOf(
                "ledgerUids" to fresh.accountingOrder,
                "memberUids" to (fresh.memberUids - target)
            ))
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
}
