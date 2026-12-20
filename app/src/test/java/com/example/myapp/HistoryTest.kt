package com.example.myapp

import com.example.myapp.data.TxType
import com.example.myapp.data.Txn
import com.example.myapp.domain.FinanceData
import org.junit.Assert.assertEquals
import org.junit.Test

class HistoryTest {
    @Test fun previewsKeepDateAndIdOrderWithMixedTypes() {
        val rows = List(1000) {
            Txn(it.toLong(), "T", "food", "w", amount = it + 1L, type = TxType.entries[it % 3], day = 20240501 + it % 28)
        }
        val d = FinanceData(txns = rows)
        for (type in TxType.entries + null) {
            assertEquals(d.recentFirst.filter { type == null || it.type == type }.take(5), d.latest(5, type))
        }
        assertEquals(rows.filter { it.type == TxType.EXPENSE }.sumOf { it.amount }, d.spent("food"))
        assertEquals(0L, d.copy(txns = emptyList()).spent("food"))
    }
}
