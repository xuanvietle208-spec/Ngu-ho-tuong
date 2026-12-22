package com.example.myapp

import com.example.myapp.data.SampleData
import com.example.myapp.data.TxType
import com.example.myapp.data.Wallet
import com.example.myapp.domain.FinanceData
import org.junit.Assert.assertEquals
import org.junit.Test

class WalletOpsTest {
    private val data = SampleData

    @Test fun renameKeepsBalance() {
        val d = data.renameWallet("momo", "Ví MoMo")
        assertEquals("Ví MoMo", d.wallets.first { it.id == "momo" }.name)
        assertEquals(data.totalBalance, d.totalBalance)
    }

    @Test fun walletWithTransactionsIsNotDeleted() {
        assertEquals(data, data.deleteWallet("cash"))
    }

    @Test fun openingBalanceCannotBeLostByDeletingAnUnusedWallet() {
        val d = data.addWallet("Ví mới", 100_000, "cash")
        assertEquals(d, d.deleteWallet(d.wallets.last().id))
    }

    @Test fun deletingOverdrawnWalletCannotTurnSavingsIntoExtraAssets() {
        val funded = FinanceData(wallets = listOf(Wallet("cash", "Tiền mặt", 0, "cash")))
            .addTxn("Lương", 100_000, TxType.INCOME, "salary", "cash")
            .addGoal("Du lịch", 200_000)
            .deposit(0, "cash", 80_000)
        val overdrawn = funded.deleteTxn(funded.txns.single())
        assertEquals(0, overdrawn.walletTxnCount("cash"))
        assertEquals(-80_000L, overdrawn.totalBalance)
        assertEquals(80_000L, overdrawn.totalSaved)
        assertEquals(0L, overdrawn.totalAssets)

        val result = overdrawn.deleteWallet("cash")
        assertEquals(0L, result.totalAssets)
        assertEquals(overdrawn, result)
    }

    @Test fun zeroBalanceDoesNotAllowDeletingEitherSideOfATransfer() {
        val d = FinanceData(wallets = listOf(Wallet("a", "A", 100_000, "bank"), Wallet("b", "B", 0, "cash")))
            .addTxn("Chuyển", 100_000, TxType.TRANSFER, "transfer", "a", "b")
            .addGoal("Du lịch", 200_000)
            .deposit(0, "b", 100_000)
        assertEquals(0L, d.totalBalance)
        assertEquals(d, d.deleteWallet("a"))
        assertEquals(d, d.deleteWallet("b"))
    }

    @Test fun newEmptyWalletCanBeDeleted() {
        val added = data.addWallet("ZaloPay", 0, "wallet")
        val id = added.wallets.last().id
        val removed = added.deleteWallet(id)
        // Nội dung trở về như cũ; bộ đếm id không lùi để id ví vừa xóa không bị cấp lại.
        assertEquals(data, removed.copy(lastId = data.lastId))
        assertEquals(id, "w${removed.lastId}")
    }

    @Test fun topUpFromAnotherWalletKeepsTotal() {
        val d = data.addTxn("Nạp MoMo", 300_000, TxType.TRANSFER, "transfer", "vcb", "momo")
        assertEquals(data.totalBalance, d.totalBalance)
        assertEquals(data.wallets.first { it.id == "momo" }.balance + 300_000, d.wallets.first { it.id == "momo" }.balance)
    }
}
