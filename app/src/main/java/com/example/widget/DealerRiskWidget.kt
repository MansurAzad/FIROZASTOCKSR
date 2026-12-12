package com.example.widget

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

class DealerRiskWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DealerRiskWidget()
}

class DealerRiskWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = withContext(Dispatchers.IO) {
            (context.applicationContext as FirozaApplication).repository.loadWidgetSnapshot()
        }
        provideContent {
            GlanceTheme {
                DealerRiskContent(context, snapshot)
            }
        }
    }
}

@Composable
private fun DealerRiskContent(context: Context, s: WidgetSnapshot) {
    val bn = s.lang == AppLang.BN
    val title = I18nDict.get(StrKey.dealerRiskWidgetTitle, s.lang)

    FirozaWidgetShell(
        title = title,
        subtitle = if (s.signedIn) {
            if (bn) "ঝুঁকিপূর্ণ ডিলার: ${s.dealerRisks.size}" else "Risk dealers: ${s.dealerRisks.size}"
        } else s.businessName,
        headerAction = if (s.signedIn && s.isAdmin) {
            {
                Box(
                    modifier = GlanceModifier
                        .height(30.dp)
                        .cornerRadius(10.dp)
                        .background(WidgetPalette.primaryContainer)
                        .clickable(actionRunCallback<AssessRiskWidgetAction>())
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = I18nDict.get(StrKey.runRiskScan, s.lang),
                        maxLines = 1,
                        style = TextStyle(
                            color = WidgetPalette.onPrimaryContainer,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        } else null,
        onHeaderClick = actionStartActivity(
            WidgetOverlayOps.overlayIntent(
                context,
                if (s.isAdmin) WidgetOverlayOps.OP_DEALER_BLOCK else WidgetOverlayOps.OP_COLLECT_PAYMENT
            )
        )
    ) {
        if (!s.signedIn) {
            SignedOutWidgetState(context, s.lang)
            return@FirozaWidgetShell
        }

        if (s.dealerRisks.isEmpty()) {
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
                    text = if (bn) "এই মুহূর্তে ঝুঁকিপূর্ণ ডিলার নেই" else "No high-risk dealers right now",
                    style = TextStyle(color = WidgetPalette.success, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                )
            }
            return@FirozaWidgetShell
        }

        LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
            items(items = s.dealerRisks.take(8), itemId = { it.retailerId.hashCode().toLong() }) { r ->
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
                                        if (s.isAdmin) WidgetOverlayOps.OP_DEALER_BLOCK else WidgetOverlayOps.OP_COLLECT_PAYMENT,
                                        retailerId = r.retailerId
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
                                style = TextStyle(color = WidgetPalette.text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "${I18nDict.get(StrKey.due, s.lang)}: ${Formatters.money(r.totalDue)}" +
                                    if (r.ageDays > 0) " (${r.ageDays}d)" else "",
                                maxLines = 1,
                                style = TextStyle(color = WidgetPalette.textMuted, fontSize = 10.sp)
                            )
                        }
                        if (!r.phone.isNullOrBlank()) {
                            Box(
                                modifier = GlanceModifier
                                    .size(26.dp)
                                    .cornerRadius(8.dp)
                                    .background(WidgetPalette.cardAlt)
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
                                    colorFilter = ColorFilter.tint(WidgetPalette.primary),
                                    modifier = GlanceModifier.size(14.dp)
                                )
                            }
                            Spacer(GlanceModifier.width(4.dp))
                        }
                        val score = r.riskScore
                        Box(
                            modifier = GlanceModifier
                                .cornerRadius(9.dp)
                                .background(
                                    when {
                                        r.blocked || (score ?: 0) >= 70 -> WidgetPalette.errorContainer
                                        (score ?: 0) >= 40 -> WidgetPalette.cardAlt
                                        else -> WidgetPalette.primaryContainer
                                    }
                                )
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = score?.let { "$it/100" } ?: if (r.blocked) "BLOCK" else "DUE",
                                maxLines = 1,
                                style = TextStyle(
                                    color = when {
                                        r.blocked || (score ?: 0) >= 70 -> WidgetPalette.error
                                        (score ?: 0) >= 40 -> WidgetPalette.warning
                                        else -> WidgetPalette.onPrimaryContainer
                                    },
                                    fontSize = 10.sp,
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
