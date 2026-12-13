package com.example

import android.app.Application
import com.example.data.local.AppPreferences
import com.example.data.local.FirozaDatabase
import com.example.data.repository.FirozaRepository
import com.example.util.AlertNotifier
import com.example.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class FirozaApplication : Application() {
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: FirozaDatabase by lazy { FirozaDatabase.getInstance(this) }
    val preferences: AppPreferences by lazy { AppPreferences(this) }
    val repository: FirozaRepository by lazy { FirozaRepository(database, preferences) }

    override fun onCreate() {
        super.onCreate()
        applicationScope.launch {
            repository.ensureSeededAccounts()
            WidgetUpdater.refreshAll(this@FirozaApplication)
            val alertsOn = runCatching { preferences.alertsEnabledFlow.first() }.getOrDefault(false)
            AlertNotifier.schedulePeriodicChecks(this@FirozaApplication, alertsOn)
        }
    }

    fun requestWidgetRefresh() {
        applicationScope.launch {
            WidgetUpdater.refreshAll(this@FirozaApplication)
        }
    }
}
