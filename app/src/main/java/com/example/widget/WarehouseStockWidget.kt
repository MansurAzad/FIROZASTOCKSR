package com.example.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.example.FirozaApplication
import com.example.i18n.AppLang
import com.example.i18n.I18nDict
import com.example.i18n.StrKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class WarehouseStockWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WarehouseStockWidget()
}

class WarehouseStockWidget : GlanceAppWidget() {
    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = withContext(Dispatchers.IO) {
            (context.applicationContext as FirozaApplication).repository.loadWidgetSnapshot()
        }
        provideContent {
            val prefs = currentState<Preferences>()
            val lowOnly = prefs[KEY_LOW_ONLY] ?: true
            GlanceTheme {
                WarehouseStockContent(context, snapshot, lowOnly)
            }
        }
    }

    companion object {
        val KEY_LOW_ONLY = booleanPreferencesKey("stock_low_only")
    }
}

@Composable
private fun WarehouseStockContent(
    context: Context,
    s: WidgetSnapshot,
    lowOnly: Boolean
) {
    val bn = s.lang == AppLang.BN
    val title = I18nDict.get(StrKey.products, s.lang)
    val sub = if (bn) "গুদাম: ${s.warehouseQty} · হাতে: ${s.heldQty}" else "Warehouse: ${s.warehouseQty} · Held: ${s.heldQty}"
    val chipLabel = if (lowOnly) {
        if (bn) "কম স্টক (${s.lowStockCount})" else "Low (${s.lowStockCount})"
    } else {
        if (bn) "সব স্টক (${s.stockItems.size})" else "All (${s.stockItems.size})"
    }

    FirozaWidgetShell(
        title = title,
        subtitle = sub,
        headerAction = {
            Box(
                modifier = GlanceModifier
                    .height(30.dp)
                    .cornerRadius(10.dp)
                    .background(if (lowOnly && s.lowStockCount > 0) WidgetPalette.errorContainer else WidgetPalette.primaryContainer)
                    .clickable(actionRunCallback<ToggleStockModeAction>())
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = chipLabel,
                    maxLines = 1,
                    style = TextStyle(
                        color = if (lowOnly && s.lowStockCount > 0) WidgetPalette.error else WidgetPalette.onPrimaryContainer,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        },
        onHeaderClick = actionStartActivity(
            WidgetOverlayOps.overlayIntent(
                context,
                if (s.isAdmin) WidgetOverlayOps.OP_RECEIVE_STOCK else WidgetOverlayOps.OP_QUICK_SALE
            )
        )
    ) {
        if (!s.signedIn) {
            SignedOutWidgetState(context, s.lang)
            return@FirozaWidgetShell
        }

        val itemsToShow = if (lowOnly && s.lowStockItems.isNotEmpty()) {
            s.lowStockItems
        } else if (lowOnly) {
            emptyList()
        } else {
            s.stockItems
        }

        if (itemsToShow.isEmpty()) {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .cornerRadius(14.dp)
                    .background(WidgetPalette.card)
                    .clickable(
                        actionStartActivity(
                            WidgetOverlayOps.overlayIntent(
                                context,
                                if (s.isAdmin) WidgetOverlayOps.OP_RECEIVE_STOCK else WidgetOverlayOps.OP_QUICK_SALE
                            )
                        )
                    )
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (lowOnly) {
                        if (bn) "কোনো কম স্টক নেই" else "All stock levels healthy"
                    } else I18nDict.get(StrKey.noData, s.lang),
                    style = TextStyle(
                        color = WidgetPalette.success,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
            }
        } else {
            LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
                items(items = itemsToShow.take(8), itemId = { it.id.hashCode().toLong() }) { item ->
                    Column(modifier = GlanceModifier.fillMaxWidth()) {
                        Row(
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .cornerRadius(12.dp)
                                .background(WidgetPalette.card)
                                .clickable(
                                    actionStartActivity(
                                        WidgetOverlayOps.overlayIntent(
                                            context,
                                            if (s.isAdmin) WidgetOverlayOps.OP_RECEIVE_STOCK else WidgetOverlayOps.OP_QUICK_SALE,
                                            productId = item.id
                                        )
                                    )
                                )
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = GlanceModifier.defaultWeight()) {
                                Text(
                                    text = item.name,
                                    maxLines = 1,
                                    style = TextStyle(
                                        color = WidgetPalette.text,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                )
                                if (!item.model.isNullOrBlank()) {
                                    Text(
                                        text = item.model,
                                        maxLines = 1,
                                        style = TextStyle(
                                            color = WidgetPalette.textMuted,
                                            fontSize = 10.sp
                                        )
                                    )
                                }
                            }
                            Spacer(GlanceModifier.width(6.dp))
                            Box(
                                modifier = GlanceModifier
                                    .cornerRadius(10.dp)
                                    .background(if (item.isLow) WidgetPalette.errorContainer else WidgetPalette.primaryContainer)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                val qtyText = if (item.threshold > 0) "${item.qty}/${item.threshold}" else "${item.qty}"
                                Text(
                                    text = qtyText,
                                    maxLines = 1,
                                    style = TextStyle(
                                        color = if (item.isLow) WidgetPalette.error else WidgetPalette.onPrimaryContainer,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                        Spacer(GlanceModifier.height(6.dp))
                    }
                }
            }
        }
    }
}
