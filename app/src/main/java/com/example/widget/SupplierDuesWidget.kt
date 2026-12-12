package com.example.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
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
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.example.FirozaApplication
import com.example.R
import com.example.i18n.AppLang
import com.example.i18n.I18nDict
import com.example.i18n.StrKey
import com.example.util.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SupplierDuesWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SupplierDuesWidget()
}

class SupplierDuesWidget : GlanceAppWidget() {
    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = withContext(Dispatchers.IO) {
            (context.applicationContext as FirozaApplication).repository.loadWidgetSnapshot()
        }
        provideContent {
            val prefs = currentState<Preferences>()
            val idx = prefs[KEY_INDEX] ?: 0
            GlanceTheme {
                SupplierDuesContent(context, snapshot, idx)
            }
        }
    }

    companion object {
        val KEY_INDEX = intPreferencesKey("supplier_cycle_index")
    }
}

@Composable
private fun SupplierDuesContent(
    context: Context,
    s: WidgetSnapshot,
    rawIndex: Int
) {
    val bn = s.lang == AppLang.BN
    val list = s.supplierDues
    val title = I18nDict.get(StrKey.supplierDues, s.lang)

    FirozaWidgetShell(
        title = title,
        subtitle = if (s.signedIn && s.isAdmin) {
            "${I18nDict.get(StrKey.due, s.lang)}: ${Formatters.money(s.totalSupplierDue)}"
        } else s.businessName,
        onHeaderClick = actionStartActivity(
            WidgetOverlayOps.overlayIntent(
                context,
                if (s.isAdmin) WidgetOverlayOps.OP_PAY_SUPPLIER else WidgetOverlayOps.OP_QUICK_SALE
            )
        )
    ) {
        if (!s.signedIn) {
            SignedOutWidgetState(context, s.lang)
            return@FirozaWidgetShell
        }

        if (!s.isAdmin) {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .cornerRadius(14.dp)
                    .background(WidgetPalette.card)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (bn) "শুধুমাত্র মালিকের জন্য" else "Owner access only",
                    style = TextStyle(color = WidgetPalette.textMuted, fontSize = 12.sp)
                )
            }
            return@FirozaWidgetShell
        }

        if (list.isEmpty()) {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .cornerRadius(14.dp)
                    .background(WidgetPalette.card)
                    .clickable(
                        actionStartActivity(
                            WidgetOverlayOps.overlayIntent(context, WidgetOverlayOps.OP_RECEIVE_STOCK)
                        )
                    )
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = I18nDict.get(StrKey.noSupplierDue, s.lang),
                    style = TextStyle(color = WidgetPalette.success, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                )
                Spacer(GlanceModifier.height(6.dp))
                Text(
                    text = "+ ${I18nDict.get(StrKey.receiveStock, s.lang)}",
                    style = TextStyle(color = WidgetPalette.primary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                )
            }
            return@FirozaWidgetShell
        }

        val idx = (rawIndex % list.size + list.size) % list.size
        val item = list[idx]

        Column(modifier = GlanceModifier.fillMaxSize()) {
            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .cornerRadius(14.dp)
                    .background(WidgetPalette.card)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Text(
                        text = item.supplier,
                        maxLines = 1,
                        style = TextStyle(color = WidgetPalette.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "${idx + 1}/${list.size} · ${I18nDict.get(StrKey.receipts, s.lang)}: ${item.receiptCount}",
                        maxLines = 1,
                        style = TextStyle(color = WidgetPalette.textMuted, fontSize = 10.sp)
                    )
                }
                if (list.size > 1) {
                    Spacer(GlanceModifier.width(4.dp))
                    Box(
                        modifier = GlanceModifier
                            .size(28.dp)
                            .cornerRadius(8.dp)
                            .background(WidgetPalette.primaryContainer)
                            .clickable(
                                actionRunCallback<CycleSupplierWidgetAction>(
                                    actionParametersOf(CycleSupplierWidgetAction.KEY_DELTA to -1)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            provider = ImageProvider(R.drawable.ic_widget_prev),
                            contentDescription = "Prev",
                            colorFilter = ColorFilter.tint(WidgetPalette.onPrimaryContainer),
                            modifier = GlanceModifier.size(16.dp)
                        )
                    }
                    Spacer(GlanceModifier.width(4.dp))
                    Box(
                        modifier = GlanceModifier
                            .size(28.dp)
                            .cornerRadius(8.dp)
                            .background(WidgetPalette.primaryContainer)
                            .clickable(
                                actionRunCallback<CycleSupplierWidgetAction>(
                                    actionParametersOf(CycleSupplierWidgetAction.KEY_DELTA to 1)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            provider = ImageProvider(R.drawable.ic_widget_next),
                            contentDescription = "Next",
                            colorFilter = ColorFilter.tint(WidgetPalette.onPrimaryContainer),
                            modifier = GlanceModifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(GlanceModifier.height(8.dp))

            Row(modifier = GlanceModifier.fillMaxWidth()) {
                WidgetStatTile(
                    label = I18nDict.get(StrKey.due, s.lang),
                    value = Formatters.money(item.due),
                    valueColor = if (item.due > 0.01) WidgetPalette.error else WidgetPalette.success,
                    modifier = GlanceModifier.defaultWeight(),
                    onClick = actionStartActivity(
                        WidgetOverlayOps.overlayIntent(
                            context,
                            WidgetOverlayOps.OP_PAY_SUPPLIER,
                            supplier = item.supplier
                        )
                    )
                )
                Spacer(GlanceModifier.width(8.dp))
                WidgetStatTile(
                    label = I18nDict.get(StrKey.totalPurchases, s.lang),
                    value = Formatters.money(item.purchaseTotal),
                    modifier = GlanceModifier.defaultWeight(),
                    onClick = actionStartActivity(
                        WidgetOverlayOps.overlayIntent(context, WidgetOverlayOps.OP_RECEIVE_STOCK)
                    )
                )
            }

            Spacer(GlanceModifier.height(8.dp))

            Row(modifier = GlanceModifier.fillMaxWidth()) {
                Row(
                    modifier = GlanceModifier
                        .defaultWeight()
                        .height(34.dp)
                        .cornerRadius(12.dp)
                        .background(WidgetPalette.primary)
                        .clickable(
                            actionStartActivity(
                                WidgetOverlayOps.overlayIntent(
                                    context,
                                    WidgetOverlayOps.OP_PAY_SUPPLIER,
                                    supplier = item.supplier
                                )
                            )
                        )
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = I18nDict.get(StrKey.paySupplier, s.lang),
                        maxLines = 1,
                        style = TextStyle(color = WidgetPalette.onPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    )
                }
                Spacer(GlanceModifier.width(8.dp))
                Row(
                    modifier = GlanceModifier
                        .defaultWeight()
                        .height(34.dp)
                        .cornerRadius(12.dp)
                        .background(WidgetPalette.primaryContainer)
                        .clickable(
                            actionStartActivity(
                                WidgetOverlayOps.overlayIntent(context, WidgetOverlayOps.OP_RECEIVE_STOCK)
                            )
                        )
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = I18nDict.get(StrKey.receiveStock, s.lang),
                        maxLines = 1,
                        style = TextStyle(color = WidgetPalette.onPrimaryContainer, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}
