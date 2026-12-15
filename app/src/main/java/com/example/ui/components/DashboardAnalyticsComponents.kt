package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.CloudSyncStatus
import com.example.domain.SrBrandSalesAnalyticsRow
import com.example.i18n.StrKey
import com.example.i18n.str
import com.example.ui.theme.LocalSemanticColors
import com.example.util.Formatters

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SupabaseSyncMonitorCard(
    status: CloudSyncStatus,
    busy: Boolean,
    onSyncNow: () -> Unit,
    onVerifyTables: () -> Unit,
    onOpenSyncSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = LocalSemanticColors.current
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    FirozaSectionCard(
        title = str(StrKey.syncMonitorTitle),
        modifier = modifier,
        collapsible = true,
        initialExpanded = true,
        toggleTestTag = "dashboard_sync_monitor_toggle",
        headerAction = {
            val pillColor = when {
                !status.configured -> semantic.warning
                status.realtimeConnected -> semantic.success
                status.online -> MaterialTheme.colorScheme.primary
                else -> semantic.warning
            }
            val pillText = when {
                !status.configured -> str(StrKey.secretMissingHint)
                status.realtimeConnected -> str(StrKey.realtimeConnected)
                status.online -> str(StrKey.onlineStandby)
                else -> str(StrKey.offlineQueued)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .surfaceColorOrTint(pillColor.copy(alpha = if (status.realtimeConnected) pulseAlpha else 1f))
                )
                StatusPill(
                    text = pillText,
                    containerColor = pillColor.copy(alpha = 0.15f),
                    contentColor = pillColor
                )
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Column {
                    Text(
                        text = "${str(StrKey.syncQueueLabel)}: ${status.pendingCount}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    val lastStr = if (status.lastSyncAt != null) {
                        Formatters.formatDateTime(status.lastSyncAt)
                    } else str(StrKey.neverSynced)
                    Text(
                        text = "${str(StrKey.lastSynced)}: $lastStr",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (status.remoteTablesReady == true) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = semantic.success, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(str(StrKey.tablesReady), style = MaterialTheme.typography.labelSmall, color = semantic.success)
                    }
                } else if (status.remoteTablesReady == false) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(str(StrKey.tablesMissing), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            if (!status.lastError.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = status.lastError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onSyncNow,
                    enabled = !busy && status.configured,
                    shape = FirozaButtonShape,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("dashboard_sync_now_btn")
                ) {
                    Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(str(StrKey.pushToCloud))
                }

                OutlinedButton(
                    onClick = onVerifyTables,
                    enabled = !busy,
                    shape = FirozaButtonShape,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("dashboard_verify_tables_btn")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(str(StrKey.verifyCloudSchema))
                }

                OutlinedButton(
                    onClick = onOpenSyncSettings,
                    shape = FirozaButtonShape,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("dashboard_open_sync_settings_btn")
                ) {
                    Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(str(StrKey.openSyncSettings))
                }
            }
        }
    }
}

private fun Modifier.surfaceColorOrTint(color: Color): Modifier = this.then(
    Modifier.background(color, CircleShape)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SrBrandSalesAnalyticsCard(
    rows: List<SrBrandSalesAnalyticsRow>,
    modifier: Modifier = Modifier
) {
    val semantic = LocalSemanticColors.current
    val chartColors = semantic.chartSeries.ifEmpty {
        listOf(
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.secondary,
            MaterialTheme.colorScheme.tertiary,
            MaterialTheme.colorScheme.error,
            Color(0xFF8B5CF6),
            Color(0xFFEC4899),
            Color(0xFF3B82F6),
            Color(0xFF10B981)
        )
    }

    var activeTab by remember { mutableStateOf(0) } // 0 = Brand Mix, 1 = Collections
    var selectedSrId by remember { mutableStateOf<String?>(null) }

    val totalSalesAll = rows.sumOf { it.totalSales }
    val totalCollectedAll = rows.sumOf { it.totalCollected }
    val totalUnitsAll = rows.sumOf { it.totalUnitsSold }
    val globalCollectionRate = if (totalSalesAll > 0.01) (totalCollectedAll / totalSalesAll) * 100.0 else 0.0

    val allBrands = remember(rows) {
        val set = linkedSetOf<String>()
        rows.forEach { r -> set.addAll(r.brandSales.keys) }
        if (set.isEmpty()) listOf("Itel", "Tecno", "Infinix", "Vivo", "Oppo", "Xiaomi/Realme", "Walton")
        else set.toList()
    }

    FirozaSectionCard(
        title = str(StrKey.srBrandAnalyticsTitle),
        modifier = modifier,
        collapsible = true,
        initialExpanded = true,
        toggleTestTag = "dashboard_sr_analytics_toggle"
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { activeTab = 0 },
                    shape = FirozaButtonShape,
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (activeTab == 0) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                        contentColor = if (activeTab == 0) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("analytics_mode_brand_btn")
                ) {
                    Text(str(StrKey.brandMixTab))
                }
                OutlinedButton(
                    onClick = { activeTab = 1 },
                    shape = FirozaButtonShape,
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (activeTab == 1) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                        contentColor = if (activeTab == 1) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("analytics_mode_collection_btn")
                ) {
                    Text(str(StrKey.collectionsTab))
                }
            }

            ResponsiveSummaryMetricsRow(
                metrics = listOf(
                    Triple(str(StrKey.sales), Formatters.money(totalSalesAll), MaterialTheme.colorScheme.onSurface),
                    Triple(str(StrKey.totalCollected), Formatters.money(totalCollectedAll), semantic.success),
                    Triple(str(StrKey.collectionRateLabel), "${Formatters.percent(globalCollectionRate)}%", MaterialTheme.colorScheme.onSurface),
                    Triple(str(StrKey.unitsSoldLabel), "$totalUnitsAll", MaterialTheme.colorScheme.primary)
                )
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            if (rows.isEmpty()) {
                EmptyStateBanner(message = str(StrKey.noData))
            } else {
                if (activeTab == 0) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        allBrands.forEachIndexed { idx, brand ->
                            val color = chartColors[idx % chartColors.size]
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = color.copy(alpha = 0.15f),
                                border = BorderStroke(1.dp, color.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).surfaceColorOrTint(color))
                                    Text(brand, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }

                val maxVal = if (activeTab == 0) {
                    rows.maxOfOrNull { it.totalSales }?.coerceAtLeast(1.0) ?: 1.0
                } else {
                    rows.maxOfOrNull { maxOf(it.totalSales, it.totalCollected, it.deposited) }?.coerceAtLeast(1.0) ?: 1.0
                }

                val chartHeight = 220.dp
                val lineColor = MaterialTheme.colorScheme.outlineVariant
                val successColor = semantic.success
                val tertiaryColor = MaterialTheme.colorScheme.tertiary
                val primaryColor = chartColors.firstOrNull() ?: MaterialTheme.colorScheme.primary

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(chartHeight)
                        .clip(RoundedCornerShape(12.dp))
                        .surfaceColorOrTint(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(12.dp)
                ) {
                    val canvasWidth = maxOf(maxWidth, (rows.size * 62).dp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(chartHeight - 24.dp)
                            .horizontalScroll(rememberScrollState())
                    ) {
                        Canvas(
                            modifier = Modifier
                                .width(canvasWidth)
                                .height(chartHeight - 24.dp)
                        ) {
                            val w = size.width
                            val h = size.height
                            val padBottom = 28f
                            val padLeft = 12f
                            val graphH = h - padBottom

                            for (i in 0..3) {
                                val y = graphH * (i / 3f)
                                drawLine(
                                    color = lineColor.copy(alpha = 0.4f),
                                    start = Offset(padLeft, y),
                                    end = Offset(w - padLeft, y),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                                )
                            }

                            if (rows.isNotEmpty()) {
                                val colWidth = (w - (padLeft * 2)) / rows.size.toFloat()
                                val barW = (colWidth * 0.65f).coerceIn(14f, 52f)

                                rows.forEachIndexed { index, sr ->
                                    val x = padLeft + (index * colWidth) + (colWidth - barW) / 2f
                                    if (activeTab == 0) {
                                        var currentY = graphH
                                        allBrands.forEachIndexed { bIdx, brand ->
                                            val amt = sr.brandSales[brand] ?: 0.0
                                            if (amt > 0.0) {
                                                val barH = (amt / maxVal).toFloat() * graphH
                                                val topY = (currentY - barH).coerceAtLeast(0f)
                                                val color = chartColors[bIdx % chartColors.size]
                                                drawRect(
                                                    color = color,
                                                    topLeft = Offset(x, topY),
                                                    size = Size(barW, currentY - topY)
                                                )
                                                currentY = topY
                                            }
                                        }
                                    } else {
                                        val subBarW = (barW / 3f).coerceIn(5f, 18f)
                                        val salesH = (sr.totalSales / maxVal).toFloat() * graphH
                                        val collH = (sr.totalCollected / maxVal).toFloat() * graphH
                                        val depH = (sr.deposited / maxVal).toFloat() * graphH

                                        drawRect(
                                            color = primaryColor,
                                            topLeft = Offset(x, graphH - salesH),
                                            size = Size(subBarW, salesH)
                                        )
                                        drawRect(
                                            color = successColor,
                                            topLeft = Offset(x + subBarW + 2f, graphH - collH),
                                            size = Size(subBarW, collH)
                                        )
                                        drawRect(
                                            color = tertiaryColor,
                                            topLeft = Offset(x + (subBarW * 2) + 4f, graphH - depH),
                                            size = Size(subBarW, depH)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rows.forEach { sr ->
                        val isSelected = selectedSrId == sr.salesmanId
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    selectedSrId = if (selectedSrId == sr.salesmanId) null else sr.salesmanId
                                }
                                .testTag("analytics_sr_pill_${sr.salesmanId}")
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Text(sr.salesmanName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                                Text("${Formatters.money(sr.totalSales)} • ${sr.totalUnitsSold} ${str(StrKey.unitsSoldLabel)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                val activeSr = rows.find { it.salesmanId == selectedSrId } ?: rows.firstOrNull()
                if (activeSr != null) {
                    Card(
                        shape = FirozaCardShape,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${activeSr.salesmanName} — ${str(StrKey.srBrandAnalyticsTitle)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                StatusPill(
                                    text = "${activeSr.totalUnitsSold} ${str(StrKey.unitsSoldLabel)}",
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }

                            ResponsiveSummaryMetricsRow(
                                metrics = listOf(
                                    Triple(str(StrKey.sales), Formatters.money(activeSr.totalSales), MaterialTheme.colorScheme.onSurface),
                                    Triple(str(StrKey.totalCollected), Formatters.money(activeSr.totalCollected), semantic.success),
                                    Triple(str(StrKey.deposited), Formatters.money(activeSr.deposited), MaterialTheme.colorScheme.onSurface),
                                    Triple(
                                        str(StrKey.cashInHand),
                                        Formatters.money(activeSr.cashInHand),
                                        if (activeSr.cashInHand > 0.01) semantic.warning else semantic.success
                                    )
                                )
                            )

                            if (activeSr.brandSales.isNotEmpty()) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                Text(str(StrKey.brand), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    activeSr.brandSales.forEach { (brand, amt) ->
                                        if (amt > 0.0) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                                            ) {
                                                Text(
                                                    text = "$brand: ${Formatters.money(amt)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResponsiveSummaryMetricsRow(
    metrics: List<Triple<String, String, Color>>,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val cols = if (maxWidth >= 560.dp) 4 else 2
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            metrics.chunked(cols).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { (label, value, color) ->
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = value,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = color
                            )
                        }
                    }
                    repeat(cols - rowItems.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
