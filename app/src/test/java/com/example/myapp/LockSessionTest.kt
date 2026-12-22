package com.example.myapp

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LockSessionTest {
    // Android giữ ViewModelStore khi tạo lại Activity và xóa nó khi Activity kết thúc.
    private val store = ViewModelStore()
    private fun session() =
        ViewModelProvider(store, ViewModelProvider.NewInstanceFactory())[LockSession::class.java]

    @Test fun startsLocked() = assertTrue(session().locked)

    @Test fun staysUnlockedWhenActivityIsRecreated() {
        session().unlock()
        assertFalse(session().locked)
    }

    @Test fun staysLockedWhenRecreatedAfterGoingToBackground() {
        session().unlock()
        session().lock()
        assertTrue(session().locked)
    }

    @Test fun newSessionIsLockedAgain() {
        session().unlock()
        store.clear()
        assertTrue(session().locked)
    }
}
