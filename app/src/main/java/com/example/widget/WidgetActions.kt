package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import com.example.FirozaApplication
import com.example.i18n.AppLang
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

object WidgetUpdater {
    suspend fun refreshAll(context: Context) {
        withContext(Dispatchers.IO) {
            runCatching { DailySummaryWidget().updateAll(context) }
            runCatching { QuickOpsWidget().updateAll(context) }
            runCatching { RetailerDuesWidget().updateAll(context) }
            runCatching { WarehouseStockWidget().updateAll(context) }
            runCatching { SalesmanCashWidget().updateAll(context) }
            runCatching { QuickCollectWidget().updateAll(context) }
            runCatching { SupplierDuesWidget().updateAll(context) }
            runCatching { ImeiLookupWidget().updateAll(context) }
            runCatching { ProfitPulseWidget().updateAll(context) }
            runCatching { DealerRiskWidget().updateAll(context) }
        }
    }

    fun requestPinWidget(context: Context, receiverClass: Class<out GlanceAppWidgetReceiver>): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val mgr = AppWidgetManager.getInstance(context) ?: return false
        if (!mgr.isRequestPinAppWidgetSupported) return false
        return mgr.requestPinAppWidget(ComponentName(context, receiverClass), null, null)
    }
}

class RefreshWidgetsAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        WidgetUpdater.refreshAll(context)
    }
}

class ToggleLangWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val repo = (context.applicationContext as FirozaApplication).repository
        val current = repo.langFlow.first()
        repo.setLang(if (current == AppLang.BN) AppLang.EN else AppLang.BN)
        WidgetUpdater.refreshAll(context)
    }
}

class ToggleOverdueModeAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        updateAppWidgetState(context, glanceId) { prefs ->
            val current = prefs[RetailerDuesWidget.KEY_OVERDUE_ONLY] ?: true
            prefs[RetailerDuesWidget.KEY_OVERDUE_ONLY] = !current
        }
        RetailerDuesWidget().update(context, glanceId)
    }
}

class ToggleStockModeAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        updateAppWidgetState(context, glanceId) { prefs ->
            val current = prefs[WarehouseStockWidget.KEY_LOW_ONLY] ?: true
            prefs[WarehouseStockWidget.KEY_LOW_ONLY] = !current
        }
        WarehouseStockWidget().update(context, glanceId)
    }
}

class CycleSalesmanWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val delta = parameters[KEY_DELTA] ?: 1
        updateAppWidgetState(context, glanceId) { prefs ->
            val current = prefs[SalesmanCashWidget.KEY_INDEX] ?: 0
            prefs[SalesmanCashWidget.KEY_INDEX] = (current + delta).coerceAtLeast(0)
        }
        SalesmanCashWidget().update(context, glanceId)
    }

    companion object {
        val KEY_DELTA = ActionParameters.Key<Int>("delta")
    }
}

class CycleSupplierWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val delta = parameters[KEY_DELTA] ?: 1
        updateAppWidgetState(context, glanceId) { prefs ->
            val current = prefs[SupplierDuesWidget.KEY_INDEX] ?: 0
            prefs[SupplierDuesWidget.KEY_INDEX] = (current + delta).coerceAtLeast(0)
        }
        SupplierDuesWidget().update(context, glanceId)
    }

    companion object {
        val KEY_DELTA = ActionParameters.Key<Int>("supplier_delta")
    }
}

class ToggleProfitPeriodAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        updateAppWidgetState(context, glanceId) { prefs ->
            val current = prefs[ProfitPulseWidget.KEY_TODAY_ONLY] ?: true
            prefs[ProfitPulseWidget.KEY_TODAY_ONLY] = !current
        }
        ProfitPulseWidget().update(context, glanceId)
    }
}

class AssessRiskWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val repo = (context.applicationContext as FirozaApplication).repository
        val user = repo.getCurrentActiveUser()
        if (user != null && user.isAdmin) {
            runCatching { repo.assessDealerRisk(user.id) }
            WidgetUpdater.refreshAll(context)
        }
    }
}
