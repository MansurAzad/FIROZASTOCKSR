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
import com.example.util.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ProfitPulseWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ProfitPulseWidget()
}

class ProfitPulseWidget : GlanceAppWidget() {
    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = withContext(Dispatchers.IO) {
            (context.applicationContext as FirozaApplication).repository.loadWidgetSnapshot()
        }
        provideContent {
            val prefs = currentState<Preferences>()
            val todayOnly = prefs[KEY_TODAY_ONLY] ?: true
            GlanceTheme {
                ProfitPulseContent(context, snapshot, todayOnly)
            }
        }
    }

    companion object {
        val KEY_TODAY_ONLY = booleanPreferencesKey("profit_today_only")
    }
}

@Composable
private fun ProfitPulseContent(
    context: Context,
    s: WidgetSnapshot,
    todayOnly: Boolean
) {
    val bn = s.lang == AppLang.BN
    val title = I18nDict.get(StrKey.profitPulseTitle, s.lang)
    val periodChip = if (todayOnly) I18nDict.get(StrKey.todayLabel, s.lang) else I18nDict.get(StrKey.allTimeLabel, s.lang)

    FirozaWidgetShell(
        title = title,
        subtitle = s.businessName,
        headerAction = {
            Box(
                modifier = GlanceModifier
                    .height(30.dp)
                    .cornerRadius(10.dp)
                    .background(WidgetPalette.primaryContainer)
                    .clickable(actionRunCallback<ToggleProfitPeriodAction>())
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = periodChip,
                    maxLines = 1,
                    style = TextStyle(
                        color = WidgetPalette.onPrimaryContainer,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        },
        onHeaderClick = actionStartActivity(
            WidgetOverlayOps.overlayIntent(context, WidgetOverlayOps.OP_QUICK_SALE)
        )
    ) {
        if (!s.signedIn) {
            SignedOutWidgetState(context, s.lang)
            return@FirozaWidgetShell
        }

        Column(modifier = GlanceModifier.fillMaxSize()) {
            Row(modifier = GlanceModifier.fillMaxWidth()) {
                WidgetStatTile(
                    label = I18nDict.get(StrKey.knownGrossProfit, s.lang),
                    value = Formatters.money(if (todayOnly) s.todayGrossProfit else s.knownGrossProfit),
                    valueColor = WidgetPalette.success,
                    modifier = GlanceModifier.defaultWeight(),
                    onClick = actionStartActivity(
                        WidgetOverlayOps.overlayIntent(context, WidgetOverlayOps.OP_QUICK_SALE, autoScan = true)
                    )
                )
                Spacer(GlanceModifier.width(8.dp))
                WidgetStatTile(
                    label = I18nDict.get(StrKey.totalCollected, s.lang),
                    value = Formatters.money(if (todayOnly) s.todayCollected else s.totalCollected),
                    valueColor = WidgetPalette.primary,
                    modifier = GlanceModifier.defaultWeight(),
                    onClick = actionStartActivity(
                        WidgetOverlayOps.overlayIntent(context, WidgetOverlayOps.OP_COLLECT_PAYMENT)
                    )
                )
            }

            Spacer(GlanceModifier.height(8.dp))

            Row(modifier = GlanceModifier.fillMaxWidth()) {
                WidgetStatTile(
                    label = if (todayOnly) I18nDict.get(StrKey.todaySales, s.lang) else I18nDict.get(StrKey.monthSales, s.lang),
                    value = Formatters.money(if (todayOnly) s.todaySales else s.monthSales),
                    modifier = GlanceModifier.defaultWeight(),
                    onClick = actionStartActivity(
                        WidgetOverlayOps.overlayIntent(context, WidgetOverlayOps.OP_QUICK_SALE)
                    )
                )
                Spacer(GlanceModifier.width(8.dp))
                WidgetStatTile(
                    label = "${I18nDict.get(StrKey.returned, s.lang)}/${I18nDict.get(StrKey.damaged, s.lang)}",
                    value = "${s.returnedQty} / ${s.damagedQty}",
                    valueColor = if (s.damagedQty > 0) WidgetPalette.error else WidgetPalette.text,
                    modifier = GlanceModifier.defaultWeight(),
                    onClick = actionStartActivity(
                        WidgetOverlayOps.overlayIntent(context, WidgetOverlayOps.OP_RETURN_DAMAGE)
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
                                WidgetOverlayOps.overlayIntent(context, WidgetOverlayOps.OP_RETURN_DAMAGE)
                            )
                        )
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (bn) "ফেরত / ড্যামেজ" else "Return / Damage",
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
                                WidgetOverlayOps.overlayIntent(
                                    context,
                                    if (s.isAdmin) WidgetOverlayOps.OP_DEPOSIT else WidgetOverlayOps.OP_COLLECT_PAYMENT
                                )
                            )
                        )
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (s.isAdmin) I18nDict.get(StrKey.deposit, s.lang) else I18nDict.get(StrKey.collectPayment, s.lang),
                        maxLines = 1,
                        style = TextStyle(color = WidgetPalette.onPrimaryContainer, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}
