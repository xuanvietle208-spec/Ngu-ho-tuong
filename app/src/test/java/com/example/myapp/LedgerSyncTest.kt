package com.example.myapp

import com.example.myapp.data.LedgerDoc
import com.example.myapp.data.LedgerSync
import com.example.myapp.data.MemoryLedgerMarks
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LedgerSyncTest {
    private fun doc(id: String, value: String, created: Long, changed: Long = created) = LedgerDoc(id, value, created, changed)

    @Test fun mergeKeepsTheLatestVersionOfEachDocument() {
        val cached = listOf(doc("a", "chưa hủy", 10), doc("b", "chờ xác nhận", 20))
        val created = listOf(doc("c", "mới", 30))
        val changed = listOf(doc("a", "đã hủy", 10, changed = 35), doc("b", "đã xác nhận", 20, changed = 25))
        val merged = LedgerSync.merge(cached, created, changed)
        assertEquals(listOf("c" to "mới", "b" to "đã xác nhận", "a" to "đã hủy"), merged.map { it.id to it.value })
    }

    @Test fun olderVersionNeverOverwritesNewerOneWhateverTheOrder() {
        // Thanh toán đổi trạng thái nhiều lần (confirmed -> undo -> reversed): luôn giữ lần đổi muộn nhất.
        val reversed = doc("p", "reversed", 10, changed = 50)
        val undo = doc("p", "undo", 10, changed = 40)
        assertEquals("reversed", LedgerSync.merge(listOf(reversed), listOf(undo)).single().value)
        assertEquals("reversed", LedgerSync.merge(listOf(undo), listOf(reversed)).single().value)
    }

    @Test fun mergeOrdersNewestFirstLikeTheOldQuery() {
        val merged = LedgerSync.merge(listOf(doc("x", "1", 5), doc("y", "2", 9), doc("w", "3", 9)))
        assertEquals(listOf("w", "y", "x"), merged.map { it.id })
    }

    @Test fun watermarkIsTheLatestWriteSeen() {
        assertNull(LedgerSync.watermark(emptyList()))
        assertEquals(35L, LedgerSync.watermark(listOf(doc("a", "", 10, 35), doc("b", "", 30))))
    }

    @Test fun completeOnlyWhenLedgerDidNotMoveAndCountsMatch() {
        assertTrue(LedgerSync.isComplete(revBefore = 7, revAfter = 7, serverCount = 3, merged = 3))
        // Bộ nhớ đệm bị dọn mất một khoản chi cũ không đổi sau mốc: phải đọc lại toàn bộ.
        assertFalse(LedgerSync.isComplete(7, 7, serverCount = 4, merged = 3))
        // Có người ghi thêm trong lúc kiểm tra: số có thể khớp nhầm, nên không tin.
        assertFalse(LedgerSync.isComplete(7, 8, serverCount = 3, merged = 3))
    }

    @Test fun microsKeepsMicrosecondPrecision() {
        assertEquals(1_700_000_000_123_456L, LedgerSync.micros(1_700_000_000, 123_456_789))
    }

    @Test fun marksAreStoredPerKey() = runTest {
        val marks = MemoryLedgerMarks()
        assertNull(marks.get("u/g/expenses"))
        marks.put("u/g/expenses", 42)
        assertEquals(42L, marks.get("u/g/expenses"))
        assertNull(marks.get("u/g/payments"))
        marks.remove("u/g/expenses")
        assertNull(marks.get("u/g/expenses"))
    }
}
