package com.example.widget

import android.content.Context
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.color.ColorProvider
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
import androidx.glance.unit.ColorProvider as GlanceColorProvider
import com.example.R
import com.example.i18n.AppLang

object WidgetPalette {
    val bg = ColorProvider(Color(0xFFF4F7F9), Color(0xFF0F172A))
    val card = ColorProvider(Color(0xFFFFFFFF), Color(0xFF1E293B))
    val cardAlt = ColorProvider(Color(0xFFEFF6FF), Color(0xFF253247))
    val primary = ColorProvider(Color(0xFF0F766E), Color(0xFF2DD4BF))
    val primaryContainer = ColorProvider(Color(0xFFCCFBF1), Color(0xFF134E4A))
    val onPrimaryContainer = ColorProvider(Color(0xFF115E59), Color(0xFF99F6E4))
    val onPrimary = ColorProvider(Color(0xFFFFFFFF), Color(0xFF042F2E))
    val text = ColorProvider(Color(0xFF0F172A), Color(0xFFF8FAFC))
    val textMuted = ColorProvider(Color(0xFF475569), Color(0xFF94A3B8))
    val success = ColorProvider(Color(0xFF15803D), Color(0xFF4ADE80))
    val warning = ColorProvider(Color(0xFFB45309), Color(0xFFFBBF24))
    val error = ColorProvider(Color(0xFFDC2626), Color(0xFFF87171))
    val errorContainer = ColorProvider(Color(0xFFFEE2E2), Color(0xFF450A0A))
}

@Composable
fun GlanceModifier.widgetOuterRadius(): GlanceModifier {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        this.cornerRadius(android.R.dimen.system_app_widget_background_radius)
    } else {
        this.cornerRadius(20.dp)
    }
}

@Composable
fun FirozaWidgetShell(
    title: String,
    subtitle: String? = null,
    headerAction: (@Composable () -> Unit)? = null,
    onHeaderClick: Action,
    content: @Composable () -> Unit
) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .widgetOuterRadius()
            .background(WidgetPalette.bg)
            .padding(12.dp)
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = GlanceModifier
                    .defaultWeight()
                    .clickable(onHeaderClick),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    provider = ImageProvider(R.drawable.firoza_logo),
                    contentDescription = title,
                    modifier = GlanceModifier.size(22.dp).cornerRadius(6.dp)
                )
                Spacer(GlanceModifier.width(8.dp))
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Text(
                        text = title,
                        maxLines = 1,
                        style = TextStyle(
                            color = WidgetPalette.text,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            maxLines = 1,
                            style = TextStyle(
                                color = WidgetPalette.primary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }
                }
            }
            if (headerAction != null) {
                headerAction()
                Spacer(GlanceModifier.width(4.dp))
            }
            Box(
                modifier = GlanceModifier
                    .size(30.dp)
                    .cornerRadius(10.dp)
                    .background(WidgetPalette.card)
                    .clickable(actionRunCallback<RefreshWidgetsAction>()),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_refresh),
                    contentDescription = "Refresh",
                    colorFilter = ColorFilter.tint(WidgetPalette.primary),
                    modifier = GlanceModifier.size(16.dp)
                )
            }
        }
        Spacer(GlanceModifier.height(8.dp))
        content()
    }
}

@Composable
fun SignedOutWidgetState(context: Context, lang: AppLang) {
    val msg = if (lang == AppLang.BN) "লাইভ হিসাব ও কাজ করতে সাইন ইন করুন" else "Sign in to operate live distribution tools"
    val btnText = if (lang == AppLang.BN) "সাইন ইন" else "Sign In"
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
            text = msg,
            maxLines = 2,
            style = TextStyle(
                color = WidgetPalette.textMuted,
                fontSize = 12.sp
            )
        )
        Spacer(GlanceModifier.height(8.dp))
        Box(
            modifier = GlanceModifier
                .cornerRadius(12.dp)
                .background(WidgetPalette.primary)
                .clickable(actionStartActivity(WidgetOverlayOps.overlayIntent(context, WidgetOverlayOps.OP_QUICK_SALE)))
                .padding(horizontal = 14.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = btnText,
                style = TextStyle(
                    color = WidgetPalette.onPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }
}

@Composable
fun WidgetStatTile(
    label: String,
    value: String,
    valueColor: GlanceColorProvider = WidgetPalette.text,
    modifier: GlanceModifier = GlanceModifier,
    onClick: Action? = null
) {
    val mod = modifier
        .cornerRadius(12.dp)
        .background(WidgetPalette.card)
        .padding(horizontal = 10.dp, vertical = 8.dp)
        .let { if (onClick != null) it.clickable(onClick) else it }

    Column(modifier = mod) {
        Text(
            text = label,
            maxLines = 1,
            style = TextStyle(
                color = WidgetPalette.textMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium
            )
        )
        Spacer(GlanceModifier.height(2.dp))
        Text(
            text = value,
            maxLines = 1,
            style = TextStyle(
                color = valueColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        )
    }
}
