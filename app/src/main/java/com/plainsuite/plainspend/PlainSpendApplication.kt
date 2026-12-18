package com.plainsuite.plainspend

import android.app.Application
import android.content.Context
import com.plainsuite.plainspend.data.local.PlainSpendDatabase
import com.plainsuite.plainspend.data.preferences.PreferencesRepository
import com.plainsuite.plainspend.data.repository.SpendRepository

class AppContainer(context: Context) {
    val database: PlainSpendDatabase = PlainSpendDatabase.getInstance(context)
    val preferencesRepository: PreferencesRepository = PreferencesRepository(context)
    val spendRepository: SpendRepository = SpendRepository(
        database = database,
        expenseDao = database.expenseDao(),
        savingsBucketDao = database.savingsBucketDao(),
        savingsTransactionDao = database.savingsTransactionDao()
    )
}

class PlainSpendApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
