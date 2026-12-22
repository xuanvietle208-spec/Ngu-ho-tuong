package com.example.myapp.di

import android.content.Context
import com.example.myapp.data.AuthRepository
import com.example.myapp.data.AndroidFinanceExporter
import com.example.myapp.data.FinanceExporter
import com.example.myapp.data.FinanceRepository
import com.example.myapp.data.FirebaseAuthRepository
import com.example.myapp.data.RoomFinanceRepository
import com.example.myapp.data.SettingsRepository
import com.google.firebase.firestore.FirebaseFirestore
import com.example.myapp.data.SharedGroupRepository
import com.example.myapp.data.FirestoreSharedGroupRepository
import com.example.myapp.data.GroupInviteRepository
import com.example.myapp.data.FirestoreGroupInviteRepository
import com.example.myapp.data.OnlineExpenseRepository
import com.example.myapp.data.BackupRepository
import com.example.myapp.data.FirestoreBackupRepository

class AppContainer(context: Context) {
    val finance: FinanceRepository = RoomFinanceRepository(context.applicationContext)
    val financeExporter: FinanceExporter = AndroidFinanceExporter(context.applicationContext)

    val auth: AuthRepository = FirebaseAuthRepository(finance)
    val settings = SettingsRepository(context)

    val firestore: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance()
    }

    val sharedGroups: SharedGroupRepository by lazy {

        FirestoreSharedGroupRepository(
            firestore = firestore,
            auth = auth
        )
    }

    val groupInvites: GroupInviteRepository by lazy {

        FirestoreGroupInviteRepository(
            db = firestore,
            auth = auth
        )
    }

    val accountRemoval by lazy {
        com.example.myapp.data.FirebaseAccountRemoval(context.applicationContext, auth, firestore)
    }

    val backup: BackupRepository by lazy {
        FirestoreBackupRepository(
            firestore = firestore,
            auth = auth
        )
    }

    val onlineExpenses by lazy {
        OnlineExpenseRepository(
            firestore,
            com.example.myapp.data.PrefsLedgerMarks(context)
        )
    }
}
