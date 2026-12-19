package com.example.myapp

import com.example.myapp.data.AuthRepository
import com.example.myapp.data.FirestoreGroupInviteRepository
import com.example.myapp.data.GroupInvite
import com.example.myapp.data.INVITE_TTL_MS
import com.example.myapp.data.InboxSnapshot
import com.example.myapp.data.InviteGroupState
import com.example.myapp.data.InviteInbox
import com.example.myapp.data.InviteStore
import com.example.myapp.data.InviteTx
import com.example.myapp.data.activeJoinRequests
import com.example.myapp.data.Session
import com.google.firebase.Timestamp
import java.util.Date
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeAuthRepo(initial: Session?) : AuthRepository {
    override val session = MutableStateFlow(initial)
    override suspend fun register(name: String, email: String, pass: String): String? = null
    override suspend fun login(email: String, pass: String): String? = null
    override suspend fun resetPassword(email: String): String? = null
    override suspend fun logout() = Unit
}

private class InMemoryInviteStore(
    private val clock: () -> Long
) : InviteStore {

    data class GroupRecord(
        val ownerUid: String,
        val activeInviteCode: String? = null,
        val members: List<String> = listOf(ownerUid),
        val lastInviteCode: String? = null,
        val deleting: Boolean = false
    )

    val invites = linkedMapOf<String, GroupInvite>()
    val groups = linkedMapOf<String, GroupRecord>()
    val readInviteCodes = mutableListOf<String>()
    var failNextDeleteCode: String? = null
    private val version = MutableStateFlow(0)

    private fun notifyChanged() {
        version.value++
    }

    override fun observeByOwner(ownerUid: String): Flow<InboxSnapshot> =
        version.map {
            InboxSnapshot(
                fromCacheOrPending = false,
                invites = invites.values.filter { it.ownerUid == ownerUid }
            )
        }

    override suspend fun <T> runTx(block: (InviteTx) -> T): T {
        val stagedInvites = linkedMapOf<String, GroupInvite>().apply { putAll(invites) }
        val stagedGroups = linkedMapOf<String, GroupRecord>().apply { putAll(groups) }
        var didRead = false
        var didWrite = false

        val tx = object : InviteTx {
            override fun getInvite(code: String): GroupInvite? {
                check(!didWrite) { "Firestore yêu cầu mọi thao tác đọc trước khi ghi" }
                didRead = true
                readInviteCodes += code
                return stagedInvites[code]
            }

            override fun getGroup(groupId: String): InviteGroupState? {
                check(!didWrite) { "Firestore yêu cầu mọi thao tác đọc trước khi ghi" }
                didRead = true
                val g = stagedGroups[groupId] ?: return null
                return InviteGroupState(ownerUid = g.ownerUid, activeInviteCode = g.activeInviteCode, deleting = g.deleting)
            }

            override fun createInvite(code: String, groupId: String, ownerUid: String) {
                didWrite = true
                stagedInvites[code] = GroupInvite(
                    code = code,
                    groupId = groupId,
                    ownerUid = ownerUid,
                    createdAt = Timestamp(Date(clock())),
                    requesterUid = null,
                    requesterName = null
                )
            }

            override fun requestInvite(code: String, requesterUid: String, requesterName: String) {
                didWrite = true
                val existing = stagedInvites[code]
                    ?: throw IllegalStateException("Không tìm thấy mã mời $code")
                stagedInvites[code] = existing.copy(
                    requesterUid = requesterUid,
                    requesterName = requesterName
                )
            }

            override fun deleteInvite(code: String) {
                didWrite = true
                if (failNextDeleteCode == code) {
                    failNextDeleteCode = null
                    throw IllegalStateException("Lỗi mạng giả lập khi xóa $code")
                }
                stagedInvites.remove(code)
            }

            override fun setActiveInviteCode(groupId: String, code: String) {
                didWrite = true
                val group = stagedGroups[groupId] ?: error("Missing group")
                stagedGroups[groupId] = group.copy(activeInviteCode = code)
            }

            override fun clearActiveInviteCode(groupId: String) {
                didWrite = true
                val group = stagedGroups[groupId] ?: error("Missing group")
                stagedGroups[groupId] = group.copy(activeInviteCode = null)
            }

            override fun approveMember(
                groupId: String,
                memberUid: String,
                lastInviteCode: String,
                clearActiveInviteCode: Boolean
            ) {
                didWrite = true
                val group = stagedGroups[groupId] ?: error("Missing group")
                stagedGroups[groupId] = group.copy(
                    members = group.members + memberUid,
                    lastInviteCode = lastInviteCode,
                    activeInviteCode = if (clearActiveInviteCode) null else group.activeInviteCode
                )
            }
        }

        val result = block(tx)
        invites.clear()
        invites.putAll(stagedInvites)
        groups.clear()
        groups.putAll(stagedGroups)
        if (didWrite) {
            notifyChanged()
        }
        return result
    }
}

class GroupInviteRepositoryTest {

    @Test
    fun reissueSucceedsAfterExpiredInviteCleanedUp() = runBlocking {
        var now = 1_000_000L
        val store = InMemoryInviteStore { now }
        store.groups["g1"] = InMemoryInviteStore.GroupRecord(ownerUid = "owner-1")
        val warnings = mutableListOf<String>()
        val repo = FirestoreGroupInviteRepository(
            store = store,
            auth = FakeAuthRepo(Session("owner-1", "An", "an@example.com")),
            clock = { now },
            logWarn = { msg, _ -> warnings += msg }
        )

        val firstCode = repo.issue("g1")
        assertEquals(firstCode, store.groups.getValue("g1").activeInviteCode)
        assertTrue(store.invites.containsKey(firstCode))

        // Hết hạn mã cũ và để observeInbox() tự dọn trên store
        now += INVITE_TTL_MS
        val inbox = repo.observeInbox()
            .filter { it.uid == "owner-1" }
            .first()

        assertEquals(InviteInbox("owner-1", emptyList()), inbox)
        assertFalse(store.invites.containsKey(firstCode))
        assertNull(store.groups.getValue("g1").activeInviteCode)
        assertTrue(warnings.isEmpty())

        // Tạo lại mã mới sau khi mã cũ đã được dọn
        val secondCode = repo.issue("g1")
        assertNotEquals(firstCode, secondCode)
        assertEquals(secondCode, store.groups.getValue("g1").activeInviteCode)
        assertTrue(store.invites.containsKey(secondCode))
    }

    @Test
    fun deleteExpiredDoesNotClearNewerActiveInviteCode() = runBlocking {
        var now = 1_000_000L
        val store = InMemoryInviteStore { now }
        val expiredOld = GroupInvite(
            code = "OLD123",
            groupId = "g1",
            ownerUid = "owner-1",
            createdAt = Timestamp(Date(now)),
            requesterUid = null,
            requesterName = null
        )
        val activeNew = GroupInvite(
            code = "NEW456",
            groupId = "g1",
            ownerUid = "owner-1",
            createdAt = Timestamp(Date(now + INVITE_TTL_MS)),
            requesterUid = null,
            requesterName = null
        )
        store.invites["OLD123"] = expiredOld
        store.invites["NEW456"] = activeNew
        store.groups["g1"] = InMemoryInviteStore.GroupRecord(
            ownerUid = "owner-1",
            activeInviteCode = "NEW456"
        )

        now += INVITE_TTL_MS
        val repo = FirestoreGroupInviteRepository(
            store = store,
            auth = FakeAuthRepo(Session("owner-1", "An", "an@example.com")),
            clock = { now },
            logWarn = { _, _ -> }
        )

        repo.deleteExpired(listOf(expiredOld))

        assertFalse(store.invites.containsKey("OLD123"))
        assertTrue(store.invites.containsKey("NEW456"))
        assertEquals("NEW456", store.groups.getValue("g1").activeInviteCode)
    }

    @Test
    fun deleteExpiredLogsAndContinuesWhenOneTransactionFails() = runBlocking {
        var now = 1_000_000L
        val store = InMemoryInviteStore { now }
        val firstExpired = GroupInvite(
            code = "EXP111",
            groupId = "g1",
            ownerUid = "owner-1",
            createdAt = Timestamp(Date(now)),
            requesterUid = null,
            requesterName = null
        )
        val secondExpired = GroupInvite(
            code = "EXP222",
            groupId = "g2",
            ownerUid = "owner-1",
            createdAt = Timestamp(Date(now)),
            requesterUid = null,
            requesterName = null
        )
        store.invites["EXP111"] = firstExpired
        store.invites["EXP222"] = secondExpired
        store.groups["g1"] = InMemoryInviteStore.GroupRecord("owner-1", activeInviteCode = "EXP111")
        store.groups["g2"] = InMemoryInviteStore.GroupRecord("owner-1", activeInviteCode = "EXP222")
        store.failNextDeleteCode = "EXP111"

        now += INVITE_TTL_MS
        val warnings = mutableListOf<String>()
        val repo = FirestoreGroupInviteRepository(
            store = store,
            auth = FakeAuthRepo(Session("owner-1", "An", "an@example.com")),
            clock = { now },
            logWarn = { msg, _ -> warnings += msg }
        )

        repo.deleteExpired(listOf(firstExpired, secondExpired))

        assertEquals(1, warnings.size)
        assertTrue(store.invites.containsKey("EXP111"))
        assertEquals("EXP111", store.groups.getValue("g1").activeInviteCode)
        assertFalse(store.invites.containsKey("EXP222"))
        assertNull(store.groups.getValue("g2").activeInviteCode)
    }

    @Test
    fun issueRejectsWhileActiveAndReplacesExpiredInSameTransaction() = runBlocking {
        var now = 1_000_000L
        val store = InMemoryInviteStore { now }
        store.groups["g1"] = InMemoryInviteStore.GroupRecord(ownerUid = "owner-1")
        val repo = FirestoreGroupInviteRepository(
            store = store,
            auth = FakeAuthRepo(Session("owner-1", "An", "an@example.com")),
            clock = { now },
            logWarn = { _, _ -> }
        )

        val firstCode = repo.issue("g1")

        val rejected = runCatching { repo.issue("g1") }.exceptionOrNull()
        assertTrue(rejected is IllegalArgumentException)
        assertEquals(firstCode, store.groups.getValue("g1").activeInviteCode)

        now += INVITE_TTL_MS
        val secondCode = repo.issue("g1")
        assertNotEquals(firstCode, secondCode)
        assertFalse(store.invites.containsKey(firstCode))
        assertTrue(store.invites.containsKey(secondCode))
        assertEquals(secondCode, store.groups.getValue("g1").activeInviteCode)
    }

    @Test
    fun requestUpdatesDirectlyWithoutReadingInvite() = runBlocking {
        val now = 1_000_000L
        val store = InMemoryInviteStore { now }
        store.groups["g1"] = InMemoryInviteStore.GroupRecord(
            ownerUid = "owner-1",
            activeInviteCode = "ABC123"
        )
        store.invites["ABC123"] = GroupInvite(
            code = "ABC123",
            groupId = "g1",
            ownerUid = "owner-1",
            createdAt = Timestamp(Date(now)),
            requesterUid = null,
            requesterName = null
        )
        val repo = FirestoreGroupInviteRepository(
            store = store,
            auth = FakeAuthRepo(Session("guest-1", "Bình", "binh@example.com")),
            clock = { now },
            logWarn = { _, _ -> }
        )

        repo.request("ABC123")

        assertTrue(store.readInviteCodes.isEmpty())
        assertEquals("guest-1", store.invites.getValue("ABC123").requesterUid)
        assertEquals("Bình", store.invites.getValue("ABC123").requesterName)
    }

    private fun invite(code: String, groupId: String, createdAt: Long, requester: String?) = GroupInvite(
        code = code,
        groupId = groupId,
        ownerUid = "owner-1",
        createdAt = Timestamp(Date(createdAt)),
        requesterUid = requester,
        requesterName = requester
    )

    @Test
    fun activeJoinRequestsSkipsExpiredOnes() {
        val t0 = 1_000_000L
        val list = listOf(
            invite("A", "g1", t0, "u1"),
            invite("B", "g1", t0 + 300_000L, "u2")
        )
        assertEquals(2, list.activeJoinRequests("g1", t0 + INVITE_TTL_MS - 1))
        // u1 hết hạn đúng mốc 10 phút, u2 vẫn còn
        assertEquals(1, list.activeJoinRequests("g1", t0 + INVITE_TTL_MS))
        assertEquals(0, list.activeJoinRequests("g1", t0 + 300_000L + INVITE_TTL_MS))
    }

    @Test
    fun activeJoinRequestsOnlyCountsRequestsOfThatGroup() {
        val t0 = 1_000_000L
        val list = listOf(
            invite("A", "g1", t0, "u1"),
            invite("B", "g2", t0, "u2"),
            invite("C", "g1", t0, null) // mã mời chưa ai dùng, không phải yêu cầu
        )
        assertEquals(1, list.activeJoinRequests("g1", t0))
        assertEquals(1, list.activeJoinRequests("g2", t0))
        assertEquals(0, list.activeJoinRequests("g3", t0))
    }

    private fun ownerRepo(store: InMemoryInviteStore, now: Long) = FirestoreGroupInviteRepository(
        store = store,
        auth = FakeAuthRepo(Session("owner-1", "An", "an@example.com")),
        clock = { now },
        logWarn = { _, _ -> }
    )

    @Test
    fun issueRejectedWhileGroupIsBeingDeleted() = runBlocking {
        val now = 1_000_000L
        val store = InMemoryInviteStore { now }
        store.groups["g1"] = InMemoryInviteStore.GroupRecord(ownerUid = "owner-1", deleting = true)

        val rejected = runCatching { ownerRepo(store, now).issue("g1") }.exceptionOrNull()

        assertTrue(rejected is IllegalArgumentException)
        assertTrue(store.invites.isEmpty())
        assertNull(store.groups.getValue("g1").activeInviteCode)
    }

    @Test
    fun approveRejectedWhileGroupIsBeingDeleted() = runBlocking {
        val now = 1_000_000L
        val store = InMemoryInviteStore { now }
        store.groups["g1"] = InMemoryInviteStore.GroupRecord(
            ownerUid = "owner-1", activeInviteCode = "REQ111", deleting = true
        )
        val pending = invite("REQ111", "g1", now, "guest-1")
        store.invites["REQ111"] = pending

        val rejected = runCatching { ownerRepo(store, now).decide(pending, approve = true) }.exceptionOrNull()

        assertTrue(rejected is IllegalArgumentException)
        assertEquals(listOf("owner-1"), store.groups.getValue("g1").members)
        assertTrue(store.invites.containsKey("REQ111"))
    }

    @Test
    fun ownerCanStillDeclineRequestWhileGroupIsBeingDeleted() = runBlocking {
        val now = 1_000_000L
        val store = InMemoryInviteStore { now }
        store.groups["g1"] = InMemoryInviteStore.GroupRecord(
            ownerUid = "owner-1", activeInviteCode = "REQ111", deleting = true
        )
        val pending = invite("REQ111", "g1", now, "guest-1")
        store.invites["REQ111"] = pending

        ownerRepo(store, now).decide(pending, approve = false)

        assertFalse(store.invites.containsKey("REQ111"))
        assertNull(store.groups.getValue("g1").activeInviteCode)
        assertEquals(listOf("owner-1"), store.groups.getValue("g1").members)
    }

    @Test
    fun approveStillWorksWhenGroupIsNotBeingDeleted() = runBlocking {
        val now = 1_000_000L
        val store = InMemoryInviteStore { now }
        store.groups["g1"] = InMemoryInviteStore.GroupRecord(ownerUid = "owner-1", activeInviteCode = "REQ111")
        val pending = invite("REQ111", "g1", now, "guest-1")
        store.invites["REQ111"] = pending

        ownerRepo(store, now).decide(pending, approve = true)

        assertEquals(listOf("owner-1", "guest-1"), store.groups.getValue("g1").members)
        assertFalse(store.invites.containsKey("REQ111"))
    }
}
