package com.example.widget

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class QuickOpsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = QuickOpsWidget()
}

class QuickOpsWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = withContext(Dispatchers.IO) {
            (context.applicationContext as FirozaApplication).repository.loadWidgetSnapshot()
        }
        provideContent {
            GlanceTheme {
                QuickOpsContent(context, snapshot)
            }
        }
    }
}

@Composable
private fun QuickOpsContent(context: Context, s: WidgetSnapshot) {
    val bn = s.lang == AppLang.BN
    val title = I18nDict.get(StrKey.quickActions, s.lang)
    val sub = if (s.signedIn) {
        val heldTxt = if (bn) "হাতে ${s.heldQty}" else "Held ${s.heldQty}"
        val lowTxt = if (bn) "কম স্টক ${s.lowStockCount}" else "Low ${s.lowStockCount}"
        if (s.isAdmin) "$heldTxt · $lowTxt" else "${s.userName} · $heldTxt"
    } else s.businessName

    FirozaWidgetShell(
        title = title,
        subtitle = sub,
        onHeaderClick = actionStartActivity(
            WidgetOverlayOps.overlayIntent(context, WidgetOverlayOps.OP_IMEI_LOOKUP, autoScan = true)
        )
    ) {
        if (!s.signedIn) {
            SignedOutWidgetState(context, s.lang)
            return@FirozaWidgetShell
        }

        Column(modifier = GlanceModifier.fillMaxSize()) {
            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .cornerRadius(14.dp)
                    .background(WidgetPalette.primary)
                    .clickable(
                        actionStartActivity(
                            WidgetOverlayOps.overlayIntent(
                                context,
                                WidgetOverlayOps.OP_QUICK_SALE,
                                autoScan = true
                            )
                        )
                    )
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_scanner),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(WidgetPalette.onPrimary),
                    modifier = GlanceModifier.size(18.dp)
                )
                Spacer(GlanceModifier.width(8.dp))
                Text(
                    text = if (bn) "IMEI স্ক্যান করে নতুন বিক্রি" else "Scan IMEI & New Sale",
                    maxLines = 1,
                    style = TextStyle(
                        color = WidgetPalette.onPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }

            Spacer(GlanceModifier.height(8.dp))

            Row(modifier = GlanceModifier.fillMaxWidth()) {
                if (s.isAdmin) {
                    QuickOpButton(
                        iconRes = R.drawable.ic_widget_shipping,
                        label = I18nDict.get(StrKey.stockIssue, s.lang),
                        modifier = GlanceModifier.defaultWeight(),
                        onClick = actionStartActivity(
                            WidgetOverlayOps.overlayIntent(
                                context,
                                WidgetOverlayOps.OP_STOCK_ISSUE,
                                autoScan = true
                            )
                        )
                    )
                } else {
                    QuickOpButton(
                        iconRes = R.drawable.ic_widget_shipping,
                        label = I18nDict.get(StrKey.returnGoods, s.lang),
                        modifier = GlanceModifier.defaultWeight(),
                        onClick = actionStartActivity(
                            WidgetOverlayOps.overlayIntent(context, WidgetOverlayOps.OP_RETURN_DAMAGE)
                        )
                    )
                }
                Spacer(GlanceModifier.width(6.dp))
                QuickOpButton(
                    iconRes = R.drawable.ic_widget_store,
                    label = I18nDict.get(StrKey.collectPayment, s.lang),
                    modifier = GlanceModifier.defaultWeight(),
                    onClick = actionStartActivity(
                        WidgetOverlayOps.overlayIntent(context, WidgetOverlayOps.OP_COLLECT_PAYMENT)
                    )
                )
                Spacer(GlanceModifier.width(6.dp))
                QuickOpButton(
                    iconRes = R.drawable.ic_widget_scanner,
                    label = "IMEI",
                    modifier = GlanceModifier.defaultWeight(),
                    onClick = actionStartActivity(
                        WidgetOverlayOps.overlayIntent(
                            context,
                            WidgetOverlayOps.OP_IMEI_LOOKUP,
                            autoScan = true
                        )
                    )
                )
                Spacer(GlanceModifier.width(6.dp))
                QuickOpButton(
                    iconRes = R.drawable.ic_widget_wallet,
                    label = if (s.isAdmin) I18nDict.get(StrKey.deposit, s.lang) else I18nDict.get(StrKey.sales, s.lang),
                    modifier = GlanceModifier.defaultWeight(),
                    onClick = actionStartActivity(
                        WidgetOverlayOps.overlayIntent(
                            context,
                            if (s.isAdmin) WidgetOverlayOps.OP_DEPOSIT else WidgetOverlayOps.OP_QUICK_SALE
                        )
                    )
                )
            }
        }
    }
}

@Composable
private fun QuickOpButton(
    @DrawableRes iconRes: Int,
    label: String,
    modifier: GlanceModifier = GlanceModifier,
    onClick: Action
) {
    Column(
        modifier = modifier
            .cornerRadius(12.dp)
            .background(WidgetPalette.card)
            .clickable(onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            provider = ImageProvider(iconRes),
            contentDescription = label,
            colorFilter = ColorFilter.tint(WidgetPalette.primary),
            modifier = GlanceModifier.size(18.dp)
        )
        Spacer(GlanceModifier.height(4.dp))
        Text(
            text = label,
            maxLines = 1,
            style = TextStyle(
                color = WidgetPalette.text,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium
            )
        )
    }
}
