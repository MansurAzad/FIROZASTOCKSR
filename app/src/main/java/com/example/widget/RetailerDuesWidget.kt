package com.example.widget

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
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

class RetailerDuesWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = RetailerDuesWidget()
}

class RetailerDuesWidget : GlanceAppWidget() {
    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = withContext(Dispatchers.IO) {
            (context.applicationContext as FirozaApplication).repository.loadWidgetSnapshot()
        }
        provideContent {
            val prefs = currentState<Preferences>()
            val overdueOnly = prefs[KEY_OVERDUE_ONLY] ?: true
            GlanceTheme {
                RetailerDuesContent(context, snapshot, overdueOnly)
            }
        }
    }

    companion object {
        val KEY_OVERDUE_ONLY = booleanPreferencesKey("dues_overdue_only")
    }
}

@Composable
private fun RetailerDuesContent(
    context: Context,
    s: WidgetSnapshot,
    overdueOnly: Boolean
) {
    val bn = s.lang == AppLang.BN
    val title = I18nDict.get(StrKey.retailers, s.lang)
    val toggleText = if (overdueOnly) {
        if (bn) "৩০+ দিন (${s.overdueCount})" else "30+ Days (${s.overdueCount})"
    } else {
        if (bn) "সব বাকি (${s.dueRetailers.size})" else "All Dues (${s.dueRetailers.size})"
    }

    FirozaWidgetShell(
        title = title,
        subtitle = "${I18nDict.get(StrKey.totalDue, s.lang)}: ${Formatters.money(s.totalRetailerDue)}",
        headerAction = {
            Box(
                modifier = GlanceModifier
                    .height(30.dp)
                    .cornerRadius(10.dp)
                    .background(if (overdueOnly) WidgetPalette.errorContainer else WidgetPalette.primaryContainer)
                    .clickable(actionRunCallback<ToggleOverdueModeAction>())
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = toggleText,
                    maxLines = 1,
                    style = TextStyle(
                        color = if (overdueOnly) WidgetPalette.error else WidgetPalette.onPrimaryContainer,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        },
        onHeaderClick = actionStartActivity(
            WidgetOverlayOps.overlayIntent(context, WidgetOverlayOps.OP_COLLECT_PAYMENT)
        )
    ) {
        if (!s.signedIn) {
            SignedOutWidgetState(context, s.lang)
            return@FirozaWidgetShell
        }

        val list = if (overdueOnly) s.overdueRetailers else s.dueRetailers
        if (list.isEmpty()) {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .cornerRadius(14.dp)
                    .background(WidgetPalette.card)
                    .clickable(actionStartActivity(WidgetOverlayOps.overlayIntent(context, WidgetOverlayOps.OP_QUICK_SALE)))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (overdueOnly) I18nDict.get(StrKey.noOverdue, s.lang)
                    else I18nDict.get(StrKey.noData, s.lang),
                    style = TextStyle(
                        color = WidgetPalette.success,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
            }
        } else {
            LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
                items(items = list.take(8), itemId = { it.id.hashCode().toLong() }) { r ->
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
                                            WidgetOverlayOps.OP_COLLECT_PAYMENT,
                                            retailerId = r.id
                                        )
                                    )
                                )
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = GlanceModifier.defaultWeight()) {
                                Text(
                                    text = r.name + if (r.blocked) " [${I18nDict.get(StrKey.blocked, s.lang)}]" else "",
                                    maxLines = 1,
                                    style = TextStyle(
                                        color = WidgetPalette.text,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                )
                                val sub = buildString {
                                    if (r.ageDays > 0) append("${r.ageDays} ${I18nDict.get(StrKey.days, s.lang)}")
                                    if (!r.phone.isNullOrBlank()) {
                                        if (isNotEmpty()) append(" · ")
                                        append(r.phone)
                                    }
                                }
                                if (sub.isNotBlank()) {
                                    Text(
                                        text = sub,
                                        maxLines = 1,
                                        style = TextStyle(
                                            color = WidgetPalette.textMuted,
                                            fontSize = 10.sp
                                        )
                                    )
                                }
                            }
                            if (!r.phone.isNullOrBlank()) {
                                Spacer(GlanceModifier.width(4.dp))
                                Box(
                                    modifier = GlanceModifier
                                        .size(26.dp)
                                        .cornerRadius(8.dp)
                                        .background(WidgetPalette.primaryContainer)
                                        .clickable(
                                            actionStartActivity(
                                                Intent(Intent.ACTION_DIAL, Uri.parse("tel:${r.phone}")).apply {
                                                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                                }
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        provider = ImageProvider(R.drawable.ic_widget_call),
                                        contentDescription = "Call",
                                        colorFilter = ColorFilter.tint(WidgetPalette.onPrimaryContainer),
                                        modifier = GlanceModifier.size(14.dp)
                                    )
                                }
                            }
                            Spacer(GlanceModifier.width(6.dp))
                            Text(
                                text = Formatters.money(if (overdueOnly) r.overdueAmount else r.due),
                                maxLines = 1,
                                style = TextStyle(
                                    color = if (overdueOnly) WidgetPalette.error else WidgetPalette.warning,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                        Spacer(GlanceModifier.height(6.dp))
                    }
                }
            }
        }
    }
}
