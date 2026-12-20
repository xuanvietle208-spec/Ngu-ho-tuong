package com.example.myapp.data

import android.content.Context
import com.example.myapp.data.db.DataDatabase
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

interface AccountRemoval {
    suspend fun request(uid: String, password: String)
    suspend fun eraseLocal(uid: String): Boolean
}

class FirebaseAccountRemoval(
    private val context: Context,
    private val auth: AuthRepository,
    private val db: FirebaseFirestore,
) : AccountRemoval {
    override suspend fun request(uid: String, password: String) {
        val user = checkNotNull(FirebaseAuth.getInstance().currentUser)
        check(user.uid == uid && auth.session.value?.uid == uid)
        user.reauthenticate(EmailAuthProvider.getCredential(checkNotNull(user.email), password)).await()
        user.getIdToken(true).await()
        val ref = db.collection("accountDeletionRequests").document(uid)
        // Không lưu mật khẩu hay email. Chỉ báo đã nhận sau khi máy chủ xác nhận.
        db.runTransaction { tx ->
            val current = tx.get(ref)
            if (!current.exists()) {
                tx.set(ref, mapOf("requestedAt" to FieldValue.serverTimestamp(), "status" to "pending"))
            } else {
                check(current.getString("status") in listOf("pending", "processing"))
            }
            Unit
        }.await()
    }

    override suspend fun eraseLocal(uid: String): Boolean {
        check(auth.session.value?.uid == uid)
        return withContext(NonCancellable + Dispatchers.IO) {
            auth.logout()
            val file = DataDatabase.databaseName(uid)
            context.deleteDatabase(file) || !context.getDatabasePath(file).exists()
        }
    }
}
