package com.example.myapp.data

import android.util.Log
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Transaction
import com.google.firebase.firestore.snapshots
import java.security.SecureRandom
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.tasks.await

data class GroupInvite(
    val code: String,
    val groupId: String,
    val ownerUid: String,
    val createdAt: Timestamp,
    val requesterUid: String?,
    val requesterName: String?
)

data class InviteInbox(
    val uid: String = "",
    val invites: List<GroupInvite> = emptyList(),
    val error: String? = null
)

interface GroupInviteRepository {
    fun observeInbox(): Flow<InviteInbox>

    suspend fun issue(
        groupId: String
    ): String

    suspend fun request(
        code: String
    )

    suspend fun decide(
        invite: GroupInvite,
        approve: Boolean
    )
}

internal const val INVITE_TTL_MS = 600_000L

/** Thời điểm mã mời/yêu cầu này hết hiệu lực. */
internal fun GroupInvite.expiresAtMillis(): Long = createdAt.toDate().time + INVITE_TTL_MS

internal fun GroupInvite.isActiveAt(nowMillis: Long): Boolean = nowMillis < expiresAtMillis()

/** Số yêu cầu xin vào nhóm còn hiệu lực; không tính mã mời chưa ai dùng và các yêu cầu đã hết hạn. */
internal fun List<GroupInvite>.activeJoinRequests(groupId: String, nowMillis: Long): Int =
    count { it.groupId == groupId && it.requesterUid != null && it.isActiveAt(nowMillis) }

internal object InviteCode {
    private const val ALPHABET =
        "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    private val random = SecureRandom()

    fun generate(): String = buildString {

        repeat(6) {
            append(
                ALPHABET[
                    random.nextInt(ALPHABET.length)
                ]
            )
        }
    }

    fun valid(code: String): Boolean {
        return code.matches(
            Regex("[A-Z0-9]{6}")
        )
    }
}

internal data class InboxSnapshot(
    val fromCacheOrPending: Boolean,
    val invites: List<GroupInvite>
)

internal data class InviteGroupState(
    val ownerUid: String?,
    val activeInviteCode: String?,
    /** Chủ nhóm đã bắt đầu xóa nhóm: không mời, không nhận yêu cầu, không duyệt thêm người. */
    val deleting: Boolean = false
)

internal interface InviteTx {
    fun getInvite(code: String): GroupInvite?
    fun getGroup(groupId: String): InviteGroupState?
    fun createInvite(code: String, groupId: String, ownerUid: String)
    fun requestInvite(code: String, requesterUid: String, requesterName: String)
    fun deleteInvite(code: String)
    fun setActiveInviteCode(groupId: String, code: String)
    fun clearActiveInviteCode(groupId: String)
    fun approveMember(
        groupId: String,
        memberUid: String,
        lastInviteCode: String,
        clearActiveInviteCode: Boolean
    )
}

internal interface InviteStore {
    fun observeByOwner(ownerUid: String): Flow<InboxSnapshot>
    suspend fun <T> runTx(block: (InviteTx) -> T): T
}

internal fun readGroupInvite(doc: DocumentSnapshot): GroupInvite = GroupInvite(
    code = doc.id,
    groupId = requireNotNull(doc.getString("groupId")),
    ownerUid = requireNotNull(doc.getString("ownerUid")),
    createdAt = requireNotNull(doc.getTimestamp("createdAt")),
    requesterUid = doc.getString("requesterUid"),
    requesterName = doc.getString("requesterName")
)

private class FirestoreInviteStore(
    private val db: FirebaseFirestore
) : InviteStore {

    private val codes
        get() = db.collection("groupInvites")

    private val groups
        get() = db.collection("sharedGroups")

    override fun observeByOwner(ownerUid: String): Flow<InboxSnapshot> =
        codes
            .whereEqualTo("ownerUid", ownerUid)
            .snapshots(MetadataChanges.INCLUDE)
            .map { snapshot ->
                if (snapshot.metadata.isFromCache || snapshot.metadata.hasPendingWrites()) {
                    InboxSnapshot(fromCacheOrPending = true, invites = emptyList())
                } else {
                    InboxSnapshot(
                        fromCacheOrPending = false,
                        invites = snapshot.documents.map(::readGroupInvite)
                    )
                }
            }

    override suspend fun <T> runTx(block: (InviteTx) -> T): T =
        db.runTransaction { tx ->
            block(FirestoreInviteTx(tx))
        }.await()

    private inner class FirestoreInviteTx(
        private val tx: Transaction
    ) : InviteTx {

        override fun getInvite(code: String): GroupInvite? {
            val doc = tx.get(codes.document(code))
            return if (doc.exists()) readGroupInvite(doc) else null
        }

        override fun getGroup(groupId: String): InviteGroupState? {
            val doc = tx.get(groups.document(groupId))
            if (!doc.exists()) return null
            return InviteGroupState(
                ownerUid = doc.getString("ownerUid"),
                activeInviteCode = doc.getString("activeInviteCode"),
                deleting = doc.contains("deletingAt")
            )
        }

        override fun createInvite(code: String, groupId: String, ownerUid: String) {
            tx.set(
                codes.document(code),
                mapOf(
                    "groupId" to groupId,
                    "ownerUid" to ownerUid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
        }

        override fun requestInvite(code: String, requesterUid: String, requesterName: String) {
            tx.update(
                codes.document(code),
                mapOf<String, Any>(
                    "requesterUid" to requesterUid,
                    "requesterName" to requesterName
                )
            )
        }

        override fun deleteInvite(code: String) {
            tx.delete(codes.document(code))
        }

        override fun setActiveInviteCode(groupId: String, code: String) {
            tx.update(groups.document(groupId), "activeInviteCode", code)
        }

        override fun clearActiveInviteCode(groupId: String) {
            tx.update(groups.document(groupId), "activeInviteCode", FieldValue.delete())
        }

        override fun approveMember(
            groupId: String,
            memberUid: String,
            lastInviteCode: String,
            clearActiveInviteCode: Boolean
        ) {
            val updates = mutableMapOf<String, Any>(
                "memberUids" to FieldValue.arrayUnion(memberUid),
                "lastInviteCode" to lastInviteCode
            )
            if (clearActiveInviteCode) {
                updates["activeInviteCode"] = FieldValue.delete()
            }
            tx.update(groups.document(groupId), updates)
        }
    }
}

class FirestoreGroupInviteRepository internal constructor(
    private val store: InviteStore,
    private val auth: AuthRepository,
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val logWarn: (String, Throwable) -> Unit = { msg, e -> Log.w(TAG, msg, e) }
) : GroupInviteRepository {

    constructor(
        db: FirebaseFirestore,
        auth: AuthRepository
    ) : this(FirestoreInviteStore(db), auth)

    private companion object {
        const val TAG = "GroupInviteRepo"
    }

    internal suspend fun deleteExpired(expired: List<GroupInvite>) {
        for (invite in expired) {
            try {
                store.runTx { tx ->
                    val current = tx.getInvite(invite.code) ?: return@runTx
                    if (clock() - current.createdAt.toDate().time < INVITE_TTL_MS) {
                        return@runTx
                    }
                    val group = tx.getGroup(invite.groupId)
                    if (group != null && group.activeInviteCode == invite.code) {
                        tx.clearActiveInviteCode(invite.groupId)
                    }
                    tx.deleteInvite(invite.code)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logWarn("Chưa dọn được mã mời hết hạn ${invite.code}", e)
            }
        }
    }

    // Lấy phiên đăng nhập hiện tại
    private fun session(): Session =
        requireNotNull(
            auth.session.value?.takeIf {
                it.uid.isNotBlank()
            }
        ) {
            "Vui lòng đăng nhập lại"
        }

    // Theo dõi danh sách mã mời
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeInbox(): Flow<InviteInbox> =
        auth.session
            .map { it?.uid }
            .distinctUntilChanged()
            .flatMapLatest { uid ->

                if (uid.isNullOrBlank()) {
                    return@flatMapLatest flowOf(
                        InviteInbox()
                    )
                }

                store.observeByOwner(uid)

                    .map { snapshot ->

                        if (snapshot.fromCacheOrPending) {
                            InviteInbox()

                        } else {

                            val now = clock()
                            val (active, expired) = snapshot.invites
                                .partition { now - it.createdAt.toDate().time < INVITE_TTL_MS }

                            if (expired.isNotEmpty()) {
                                deleteExpired(expired)
                            }

                            val items = active.sortedByDescending {
                                it.createdAt
                            }

                            InviteInbox(uid, items)
                        }
                    }

                    .onStart {
                        emit(InviteInbox())
                    }

                    .catch {
                        emit(
                            InviteInbox(
                                error = "Chưa tải được mã mời. Kiểm tra kết nối và Rules."
                            )
                        )
                    }
            }

    // Tạo mã mời
    override suspend fun issue(
        groupId: String
    ): String {

        val uid = session().uid
        var issuedCode = ""

        store.runTx { tx ->

            val group = tx.getGroup(groupId)
            require(group != null) {
                "Không tìm thấy nhóm"
            }
            require(group.ownerUid == uid) {
                "Chỉ chủ nhóm được tạo mã mời"
            }
            require(!group.deleting) {
                "Nhóm đang được xóa, không tạo mã mời được"
            }

            val currentCode = group.activeInviteCode
            if (!currentCode.isNullOrBlank()) {
                val current = tx.getInvite(currentCode)
                if (current != null) {
                    val active = clock() - current.createdAt.toDate().time < INVITE_TTL_MS
                    require(!active) {
                        "Nhóm đã có mã mời đang hiệu lực"
                    }
                    tx.deleteInvite(currentCode)
                }
            }

            var code = InviteCode.generate()
            while (code == currentCode) {
                code = InviteCode.generate()
            }
            issuedCode = code

            tx.createInvite(code, groupId, uid)
            tx.setActiveInviteCode(groupId, code)

        }

        return issuedCode
    }

    // Gửi yêu cầu tham gia nhóm
    override suspend fun request(
        code: String
    ) {

        require(InviteCode.valid(code)) {
            "Mã không hợp lệ"
        }

        val user = session()
        val requesterName = user.name
            .trim()
            .ifBlank { "Thành viên" }
            .take(100)

        store.runTx { tx ->

            tx.requestInvite(code, user.uid, requesterName)

        }
    }

    // Duyệt hoặc từ chối yêu cầu
    override suspend fun decide(
        invite: GroupInvite,
        approve: Boolean
    ) {

        require(session().uid == invite.ownerUid) {
            "Chỉ chủ nhóm được xử lý mã"
        }

        store.runTx { tx ->

            val current = tx.getInvite(invite.code)

            require(
                current != null &&
                        current == invite
            ) {
                "Mã đã thay đổi. Hãy kiểm tra lại."
            }

            val group = tx.getGroup(invite.groupId)
            val clearsActive = group?.activeInviteCode == invite.code

            if (approve) {

                require(group?.deleting != true) {
                    "Nhóm đang được xóa, không duyệt thêm thành viên được"
                }

                val uid = requireNotNull(
                    invite.requesterUid
                ) {
                    "Chưa có yêu cầu"
                }

                tx.approveMember(
                    groupId = invite.groupId,
                    memberUid = uid,
                    lastInviteCode = invite.code,
                    clearActiveInviteCode = clearsActive
                )
            } else if (clearsActive) {
                tx.clearActiveInviteCode(invite.groupId)
            }

            tx.deleteInvite(invite.code)

        }
    }
}