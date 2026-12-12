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

class QuickCollectWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = QuickCollectWidget()
}

class QuickCollectWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = withContext(Dispatchers.IO) {
            (context.applicationContext as FirozaApplication).repository.loadWidgetSnapshot()
        }
        provideContent {
            GlanceTheme {
                QuickCollectContent(context, snapshot)
            }
        }
    }
}

@Composable
private fun QuickCollectContent(context: Context, s: WidgetSnapshot) {
    val bn = s.lang == AppLang.BN
    val title = I18nDict.get(StrKey.quickCollectTitle, s.lang)

    FirozaWidgetShell(
        title = title,
        subtitle = "${I18nDict.get(StrKey.totalDue, s.lang)}: ${Formatters.money(s.totalRetailerDue)}",
        headerAction = {
            Box(
                modifier = GlanceModifier
                    .height(30.dp)
                    .cornerRadius(10.dp)
                    .background(WidgetPalette.primary)
                    .clickable(
                        actionStartActivity(
                            WidgetOverlayOps.overlayIntent(context, WidgetOverlayOps.OP_QUICK_SALE, autoScan = true)
                        )
                    )
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (bn) "+ বিক্রি" else "+ Sale",
                    maxLines = 1,
                    style = TextStyle(
                        color = WidgetPalette.onPrimary,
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

        if (s.dueRetailers.isEmpty()) {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .cornerRadius(14.dp)
                    .background(WidgetPalette.card)
                    .clickable(
                        actionStartActivity(
                            WidgetOverlayOps.overlayIntent(context, WidgetOverlayOps.OP_QUICK_SALE, autoScan = true)
                        )
                    )
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (bn) "কোনো দোকানের বাকি নেই · + বিক্রি করুন" else "No retailer dues · Tap to record sale",
                    style = TextStyle(color = WidgetPalette.success, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                )
            }
            return@FirozaWidgetShell
        }

        LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
            items(items = s.dueRetailers.take(8), itemId = { it.id.hashCode().toLong() }) { r ->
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
                                text = r.name,
                                maxLines = 1,
                                style = TextStyle(
                                    color = WidgetPalette.text,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = Formatters.money(r.due) +
                                    if (r.overdueAmount > 0.01) " (${r.ageDays}d)" else "",
                                maxLines = 1,
                                style = TextStyle(
                                    color = if (r.overdueAmount > 0.01) WidgetPalette.error else WidgetPalette.warning,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            )
                        }
                        if (!r.phone.isNullOrBlank()) {
                            Box(
                                modifier = GlanceModifier
                                    .size(28.dp)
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
                        Box(
                            modifier = GlanceModifier
                                .cornerRadius(9.dp)
                                .background(WidgetPalette.primaryContainer)
                                .clickable(
                                    actionStartActivity(
                                        WidgetOverlayOps.overlayIntent(
                                            context,
                                            WidgetOverlayOps.OP_COLLECT_PAYMENT,
                                            retailerId = r.id
                                        )
                                    )
                                )
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (bn) "আদায়" else "Collect",
                                style = TextStyle(
                                    color = WidgetPalette.onPrimaryContainer,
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
