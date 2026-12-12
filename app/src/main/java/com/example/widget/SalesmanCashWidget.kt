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

class SalesmanCashWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SalesmanCashWidget()
}

class SalesmanCashWidget : GlanceAppWidget() {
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
                SalesmanCashContent(context, snapshot, idx)
            }
        }
    }

    companion object {
        val KEY_INDEX = intPreferencesKey("salesman_cycle_index")
    }
}

@Composable
private fun SalesmanCashContent(
    context: Context,
    s: WidgetSnapshot,
    rawIndex: Int
) {
    val bn = s.lang == AppLang.BN
    val list = s.salesmenCash
    val title = I18nDict.get(StrKey.settlement, s.lang)

    FirozaWidgetShell(
        title = title,
        subtitle = if (s.signedIn && list.isNotEmpty()) {
            val pos = (rawIndex % list.size + list.size) % list.size
            "${pos + 1}/${list.size} · ${I18nDict.get(StrKey.salesmen, s.lang)}"
        } else s.businessName,
        onHeaderClick = actionStartActivity(
            WidgetOverlayOps.overlayIntent(
                context,
                if (s.isAdmin) WidgetOverlayOps.OP_DEPOSIT else WidgetOverlayOps.OP_RETURN_DAMAGE
            )
        )
    ) {
        if (!s.signedIn) {
            SignedOutWidgetState(context, s.lang)
            return@FirozaWidgetShell
        }

        if (list.isEmpty()) {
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
                    text = I18nDict.get(StrKey.noData, s.lang),
                    style = TextStyle(color = WidgetPalette.textMuted, fontSize = 12.sp)
                )
            }
            return@FirozaWidgetShell
        }

        val idx = (rawIndex % list.size + list.size) % list.size
        val person = list[idx]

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
                        text = person.fullName,
                        maxLines = 1,
                        style = TextStyle(
                            color = WidgetPalette.text,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = "${I18nDict.get(StrKey.inHand, s.lang)}: ${person.heldQty} · ${I18nDict.get(StrKey.deposited, s.lang)}: ${Formatters.money(person.deposited)}",
                        maxLines = 1,
                        style = TextStyle(
                            color = WidgetPalette.textMuted,
                            fontSize = 10.sp
                        )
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
                                actionRunCallback<CycleSalesmanWidgetAction>(
                                    actionParametersOf(CycleSalesmanWidgetAction.KEY_DELTA to -1)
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
                                actionRunCallback<CycleSalesmanWidgetAction>(
                                    actionParametersOf(CycleSalesmanWidgetAction.KEY_DELTA to 1)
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
                    label = I18nDict.get(StrKey.cashInHand, s.lang),
                    value = Formatters.money(person.cashInHand),
                    valueColor = if (person.cashInHand > 0.01) WidgetPalette.warning else WidgetPalette.success,
                    modifier = GlanceModifier.defaultWeight(),
                    onClick = actionStartActivity(
                        WidgetOverlayOps.overlayIntent(
                            context,
                            if (s.isAdmin) WidgetOverlayOps.OP_DEPOSIT else WidgetOverlayOps.OP_COLLECT_PAYMENT,
                            salesmanId = person.id
                        )
                    )
                )
                Spacer(GlanceModifier.width(8.dp))
                WidgetStatTile(
                    label = I18nDict.get(StrKey.sales, s.lang),
                    value = Formatters.money(person.salesTotal),
                    modifier = GlanceModifier.defaultWeight(),
                    onClick = actionStartActivity(
                        WidgetOverlayOps.overlayIntent(
                            context,
                            WidgetOverlayOps.OP_QUICK_SALE,
                            salesmanId = person.id
                        )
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
                                    if (s.isAdmin) WidgetOverlayOps.OP_DEPOSIT else WidgetOverlayOps.OP_RETURN_DAMAGE,
                                    salesmanId = person.id
                                )
                            )
                        )
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (s.isAdmin) I18nDict.get(StrKey.deposit, s.lang) else I18nDict.get(StrKey.returnGoods, s.lang),
                        maxLines = 1,
                        style = TextStyle(
                            color = WidgetPalette.onPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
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
                                WidgetOverlayOps.overlayIntent(
                                    context,
                                    if (s.isAdmin) WidgetOverlayOps.OP_STOCK_ISSUE else WidgetOverlayOps.OP_QUICK_SALE,
                                    salesmanId = person.id,
                                    autoScan = true
                                )
                            )
                        )
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (s.isAdmin) I18nDict.get(StrKey.stockIssue, s.lang) else I18nDict.get(StrKey.newSale, s.lang),
                        maxLines = 1,
                        style = TextStyle(
                            color = WidgetPalette.onPrimaryContainer,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }
}
