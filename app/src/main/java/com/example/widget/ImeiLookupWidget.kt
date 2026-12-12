package com.example.widget

import android.content.Context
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

class ImeiLookupWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ImeiLookupWidget()
}

class ImeiLookupWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = withContext(Dispatchers.IO) {
            (context.applicationContext as FirozaApplication).repository.loadWidgetSnapshot()
        }
        provideContent {
            GlanceTheme {
                ImeiLookupContent(context, snapshot)
            }
        }
    }
}

@Composable
private fun ImeiLookupContent(context: Context, s: WidgetSnapshot) {
    val bn = s.lang == AppLang.BN
    val title = I18nDict.get(StrKey.imeiLookupTitle, s.lang)
    val totalImeis = s.imeiInStockCount + s.imeiWithSalesmanCount + s.imeiSoldCount + s.imeiDamagedCount

    FirozaWidgetShell(
        title = title,
        subtitle = if (s.signedIn) "${I18nDict.get(StrKey.products, s.lang)}: $totalImeis" else s.businessName,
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
                    .height(38.dp)
                    .cornerRadius(12.dp)
                    .background(WidgetPalette.primary)
                    .clickable(
                        actionStartActivity(
                            WidgetOverlayOps.overlayIntent(context, WidgetOverlayOps.OP_IMEI_LOOKUP, autoScan = true)
                        )
                    )
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_scanner),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(WidgetPalette.onPrimary),
                    modifier = GlanceModifier.size(16.dp)
                )
                Spacer(GlanceModifier.width(6.dp))
                Text(
                    text = if (bn) "IMEI স্ক্যান ও যাচাই করুন" else "Scan & Check IMEI",
                    maxLines = 1,
                    style = TextStyle(color = WidgetPalette.onPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                )
            }

            Spacer(GlanceModifier.height(6.dp))

            Row(modifier = GlanceModifier.fillMaxWidth()) {
                WidgetStatTile(
                    label = I18nDict.get(StrKey.inStockStatus, s.lang),
                    value = s.imeiInStockCount.toString(),
                    valueColor = WidgetPalette.primary,
                    modifier = GlanceModifier.defaultWeight(),
                    onClick = actionStartActivity(
                        WidgetOverlayOps.overlayIntent(
                            context,
                            if (s.isAdmin) WidgetOverlayOps.OP_STOCK_ISSUE else WidgetOverlayOps.OP_IMEI_LOOKUP
                        )
                    )
                )
                Spacer(GlanceModifier.width(6.dp))
                WidgetStatTile(
                    label = I18nDict.get(StrKey.withSalesmanStatus, s.lang),
                    value = s.imeiWithSalesmanCount.toString(),
                    valueColor = WidgetPalette.warning,
                    modifier = GlanceModifier.defaultWeight(),
                    onClick = actionStartActivity(
                        WidgetOverlayOps.overlayIntent(context, WidgetOverlayOps.OP_QUICK_SALE, autoScan = true)
                    )
                )
            }

            Spacer(GlanceModifier.height(6.dp))

            Row(modifier = GlanceModifier.fillMaxWidth()) {
                WidgetStatTile(
                    label = I18nDict.get(StrKey.soldStatus, s.lang),
                    value = s.imeiSoldCount.toString(),
                    valueColor = WidgetPalette.success,
                    modifier = GlanceModifier.defaultWeight(),
                    onClick = actionStartActivity(
                        WidgetOverlayOps.overlayIntent(
                            context,
                            WidgetOverlayOps.OP_IMEI_LOOKUP,
                            imei = s.recentImeis.firstOrNull { it.status == "sold" }?.imei
                        )
                    )
                )
                Spacer(GlanceModifier.width(6.dp))
                WidgetStatTile(
                    label = I18nDict.get(StrKey.damagedStatus, s.lang),
                    value = s.imeiDamagedCount.toString(),
                    valueColor = if (s.imeiDamagedCount > 0) WidgetPalette.error else WidgetPalette.textMuted,
                    modifier = GlanceModifier.defaultWeight(),
                    onClick = actionStartActivity(
                        WidgetOverlayOps.overlayIntent(context, WidgetOverlayOps.OP_RETURN_DAMAGE)
                    )
                )
            }
        }
    }
}
