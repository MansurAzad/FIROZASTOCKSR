package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.BusinessInfo
import com.example.domain.CloudSyncStatus
import com.example.domain.CurrentUser
import com.example.domain.DashboardInsights
import com.example.domain.DealerRiskRow
import com.example.domain.SalesmanDashboardRow
import com.example.domain.SalesmanSummaryData
import com.example.domain.SrBrandSalesAnalyticsRow
import com.example.i18n.LocalAppLang
import com.example.i18n.StrKey
import com.example.i18n.str
import com.example.ui.components.DealerRiskSection
import com.example.ui.components.EmptyStateBanner
import com.example.ui.components.FirozaButtonShape
import com.example.ui.components.FirozaCardShape
import com.example.ui.components.FirozaSectionCard
import com.example.ui.components.QuickActionPill
import com.example.ui.components.SalesmanSummaryView
import com.example.ui.components.SrBrandSalesAnalyticsCard
import com.example.ui.components.StatCard
import com.example.ui.components.StatusPill
import com.example.ui.components.SupabaseSyncMonitorCard
import com.example.ui.theme.LocalSemanticColors
import com.example.util.Formatters
import com.example.util.PrintAndExport

private data class KpiTileSpec(
    val label: String,
    val value: String,
    val subtext: String? = null,
    val highlightColor: Color? = null,
    val icon: ImageVector? = null,
    val onClick: (() -> Unit)? = null
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    user: CurrentUser,
    businessInfo: BusinessInfo,
    insights: DashboardInsights?,
    salesmanRows: List<SalesmanDashboardRow>,
    selfSummary: SalesmanSummaryData?,
    dealerRisks: List<DealerRiskRow>,
    cloudSyncStatus: CloudSyncStatus = CloudSyncStatus(),
    srBrandAnalytics: List<SrBrandSalesAnalyticsRow> = emptyList(),
    busy: Boolean,
    onAssessRisk: () -> Unit,
    onSetDealerBlock: (String, Boolean) -> Unit,
    onNavigateToProducts: (lowOnly: Boolean) -> Unit,
    onNavigateToStockIssue: () -> Unit,
    onNavigateToSales: () -> Unit,
    onNavigateToRetailers: (retailerId: String?, dueOnly: Boolean) -> Unit,
    onNavigateToSalesmen: () -> Unit,
    onNavigateToSettlement: (salesmanId: String?) -> Unit,
    onNavigateToSupplierDues: () -> Unit,
    onNavigateToExpenses: () -> Unit = {},
    onOpenImeiTracker: () -> Unit = {},
    onSyncCloudNow: () -> Unit = {},
    onVerifyCloudTables: () -> Unit = {},
    onOpenSyncSettings: () -> Unit = {},
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLang.current
    val semantic = LocalSemanticColors.current

    val csvHeaders = listOf(str(StrKey.salesmen), str(StrKey.sales), str(StrKey.deposited), str(StrKey.cashInHand))
    val exportCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            val bytes = PrintAndExport.buildCsvBytes(
                headers = csvHeaders,
                rows = salesmanRows.map {
                    listOf(it.fullName, it.salesTotal.toString(), it.deposited.toString(), it.cashInHand.toString())
                }
            )
            PrintAndExport.writeBytesToUri(context, uri, bytes)
            onShowToast("CSV exported")
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val kpiColumns = when {
            maxWidth >= 880.dp -> 4
            maxWidth >= 560.dp -> 3
            maxWidth >= 300.dp -> 2
            else -> 1
        }
        val wrapQuickActions = maxWidth >= 600.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item(key = "quick_actions") {
                Box(modifier = Modifier.widthIn(max = 1120.dp).fillMaxWidth()) {
                    FirozaSectionCard(
                        title = str(StrKey.quickActions),
                        collapsible = true,
                        initialExpanded = true,
                        toggleTestTag = "dashboard_quick_actions_toggle"
                    ) {
                        val actionContent: @Composable () -> Unit = {
                            if (user.isAdmin) {
                                QuickActionPill(label = str(StrKey.newSale), icon = Icons.Default.PointOfSale, onClick = onNavigateToSales)
                                QuickActionPill(label = str(StrKey.stockIssue), icon = Icons.Default.LocalShipping, onClick = onNavigateToStockIssue)
                                QuickActionPill(label = str(StrKey.receiveStock), icon = Icons.Default.Inventory, onClick = { onNavigateToProducts(false) })
                                QuickActionPill(label = str(StrKey.collectPayment), icon = Icons.Default.Storefront, onClick = { onNavigateToRetailers(null, true) })
                                QuickActionPill(label = str(StrKey.supplierDues), icon = Icons.Default.ReceiptLong, onClick = onNavigateToSupplierDues)
                                QuickActionPill(label = str(StrKey.settlement), icon = Icons.Default.AccountBalanceWallet, onClick = { onNavigateToSettlement(null) })
                                QuickActionPill(label = str(StrKey.salesmen), icon = Icons.Default.Group, onClick = onNavigateToSalesmen)
                                QuickActionPill(label = str(StrKey.expenses), icon = Icons.Default.Receipt, onClick = onNavigateToExpenses)
                                QuickActionPill(label = str(StrKey.imeiTracker), icon = Icons.Default.QrCodeScanner, onClick = onOpenImeiTracker)
                            } else {
                                if (user.permissions.sales) {
                                    QuickActionPill(label = str(StrKey.newSale), icon = Icons.Default.PointOfSale, onClick = onNavigateToSales)
                                }
                                QuickActionPill(label = str(StrKey.collectPayment), icon = Icons.Default.Storefront, onClick = { onNavigateToRetailers(null, true) })
                                QuickActionPill(label = str(StrKey.settlement), icon = Icons.Default.AccountBalanceWallet, onClick = { onNavigateToSettlement(null) })
                                QuickActionPill(label = str(StrKey.expenses), icon = Icons.Default.Receipt, onClick = onNavigateToExpenses)
                                QuickActionPill(label = str(StrKey.imeiTracker), icon = Icons.Default.QrCodeScanner, onClick = onOpenImeiTracker)
                            }
                        }
                        if (wrapQuickActions) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                actionContent()
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                actionContent()
                            }
                        }
                    }
                }
            }

            if (insights == null) {
                item(key = "loading") {
                    Box(modifier = Modifier.widthIn(max = 1120.dp).fillMaxWidth()) {
                        EmptyStateBanner(message = str(StrKey.loading))
                    }
                }
                return@LazyColumn
            }

            item(key = "kpi_grid") {
                val errorColor = MaterialTheme.colorScheme.error
                val baseKpis = buildList {
                    add(
                        KpiTileSpec(
                            label = str(StrKey.todaySales),
                            value = Formatters.money(insights.todaySales),
                            icon = Icons.Default.TrendingUp,
                            onClick = onNavigateToSales
                        )
                    )
                    add(
                        KpiTileSpec(
                            label = str(StrKey.monthSales),
                            value = Formatters.money(insights.monthSales),
                            onClick = onNavigateToSales
                        )
                    )
                    add(
                        KpiTileSpec(
                            label = str(StrKey.totalCollected),
                            value = Formatters.money(insights.collected),
                            highlightColor = semantic.success,
                            onClick = { onNavigateToRetailers(null, false) }
                        )
                    )
                    add(
                        KpiTileSpec(
                            label = str(StrKey.cashInHand),
                            value = Formatters.money(insights.cashInHand),
                            highlightColor = if (insights.cashInHand > 0.01) semantic.warning else semantic.success,
                            icon = Icons.Default.AccountBalanceWallet,
                            onClick = { onNavigateToSettlement(null) }
                        )
                    )
                    add(
                        KpiTileSpec(
                            label = str(StrKey.retailerDue),
                            value = Formatters.money(insights.retailerDue),
                            highlightColor = if (insights.retailerDue > 0.01) errorColor else null,
                            onClick = { onNavigateToRetailers(null, true) }
                        )
                    )
                    add(
                        KpiTileSpec(
                            label = str(StrKey.knownGrossProfit),
                            value = Formatters.money(insights.knownGrossProfit),
                            subtext = if (insights.unknownCostSoldQty > 0) "${str(StrKey.unknownCostSold)}: ${insights.unknownCostSoldQty}" else null,
                            highlightColor = semantic.success,
                            onClick = { onNavigateToProducts(false) }
                        )
                    )
                    add(
                        KpiTileSpec(
                            label = str(StrKey.monthExpenses),
                            value = Formatters.money(insights.monthExpenses),
                            subtext = "${str(StrKey.totalExpenses)}: ${Formatters.money(insights.totalExpenses)}",
                            highlightColor = semantic.warning,
                            icon = Icons.Default.Receipt,
                            onClick = onNavigateToExpenses
                        )
                    )
                    if (user.isAdmin) {
                        add(
                            KpiTileSpec(
                                label = str(StrKey.netProfit),
                                value = Formatters.money(insights.netProfit),
                                highlightColor = if (insights.netProfit >= 0.0) semantic.success else errorColor,
                                icon = Icons.Default.TrendingUp,
                                onClick = onNavigateToExpenses
                            )
                        )
                        add(
                            KpiTileSpec(
                                label = str(StrKey.warehouseStock),
                                value = "${insights.warehouseQty ?: 0}",
                                subtext = "${str(StrKey.warehouseValue)}: ${Formatters.money(insights.warehouseValue)}",
                                icon = Icons.Default.Inventory,
                                onClick = { onNavigateToProducts(false) }
                            )
                        )
                        add(
                            KpiTileSpec(
                                label = str(StrKey.inHand),
                                value = "${insights.heldQty}",
                                subtext = "${str(StrKey.goodsValue)}: ${Formatters.money(insights.heldValue)}",
                                onClick = onNavigateToStockIssue
                            )
                        )
                        add(
                            KpiTileSpec(
                                label = str(StrKey.retailerCount),
                                value = "${insights.retailerCount}",
                                onClick = { onNavigateToRetailers(null, false) }
                            )
                        )
                        add(
                            KpiTileSpec(
                                label = str(StrKey.activeSalesmen),
                                value = "${insights.activeSalesmen}",
                                subtext = "${str(StrKey.invoiceCount)}: ${insights.invoiceCount}",
                                icon = Icons.Default.Group,
                                onClick = onNavigateToSalesmen
                            )
                        )
                    }
                }

                Box(modifier = Modifier.widthIn(max = 1120.dp).fillMaxWidth()) {
                    FirozaSectionCard(
                        title = str(StrKey.dashboard),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        collapsible = true,
                        initialExpanded = true,
                        toggleTestTag = "dashboard_kpi_toggle"
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            baseKpis.chunked(kpiColumns).forEach { rowSpecs ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowSpecs.forEach { spec ->
                                        StatCard(
                                            label = spec.label,
                                            value = spec.value,
                                            subtext = spec.subtext,
                                            highlightColor = spec.highlightColor,
                                            icon = spec.icon,
                                            onClick = spec.onClick,
                                            modifier = Modifier.weight(1f).fillMaxHeight()
                                        )
                                    }
                                    repeat(kpiColumns - rowSpecs.size) {
                                        Spacer(Modifier.weight(1f).fillMaxHeight())
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "overdue_section") {
                Column(modifier = Modifier.widthIn(max = 1120.dp).fillMaxWidth()) {
                    FirozaSectionCard(
                        title = "${str(StrKey.overdueRetailers)} (${insights.overdueDaysThreshold} ${str(StrKey.days)}+)",
                        collapsible = true,
                        initialExpanded = true,
                        toggleTestTag = "dashboard_overdue_toggle",
                        headerAction = if (insights.overdue.isNotEmpty()) {
                            {
                                OutlinedButton(
                                    onClick = {
                                        PrintAndExport.printOverdueRetailers(context, lang, businessInfo, insights.overdue)
                                    },
                                    shape = FirozaButtonShape,
                                    modifier = Modifier.heightIn(min = 44.dp).testTag("dashboard_print_overdue_btn")
                                ) {
                                    Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(str(StrKey.pdfExport))
                                }
                            }
                        } else null
                    ) {
                        if (insights.overdue.isEmpty()) {
                            Text(
                                text = str(StrKey.noOverdue),
                                style = MaterialTheme.typography.bodyMedium,
                                color = semantic.success
                            )
                        } else {
                            Text(
                                text = "${str(StrKey.overdueBalance)}: ${Formatters.money(insights.overdueTotal)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                insights.overdue.forEachIndexed { idx, r ->
                                    if (idx > 0) HorizontalDivider()
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { onNavigateToRetailers(r.id, false) }
                                            .padding(vertical = 6.dp, horizontal = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(r.name, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleSmall)
                                            val sub = listOfNotNull(r.salesmanName, r.phone).joinToString(" • ")
                                            if (sub.isNotBlank()) {
                                                Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                Formatters.money(r.overdueAmount),
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.error
                                            )
                                            Text(
                                                "${r.ageDays} ${str(StrKey.days)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                PrintAndExport.shareOverdueReminder(
                                                    context = context,
                                                    lang = lang,
                                                    business = businessInfo,
                                                    retailerName = r.name,
                                                    phone = r.phone,
                                                    totalDue = r.totalDue,
                                                    overdueAmount = r.overdueAmount,
                                                    ageDays = r.ageDays
                                                )
                                            },
                                            modifier = Modifier.testTag("dashboard_overdue_share_${r.id}")
                                        ) {
                                            Icon(
                                                Icons.Default.Share,
                                                contentDescription = str(StrKey.shareDueReminder),
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Icon(
                                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = str(StrKey.retailers),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            TextButton(onClick = { onNavigateToRetailers(null, true) }) {
                                Text(str(StrKey.retailers))
                            }
                        }
                    }
                }
            }

            if (user.isAdmin && insights.lowStock.isNotEmpty()) {
                item(key = "low_stock_alert") {
                    Column(modifier = Modifier.widthIn(max = 1120.dp).fillMaxWidth()) {
                        FirozaSectionCard(
                            title = str(StrKey.lowStockAlert),
                            containerColor = semantic.warningContainer.copy(alpha = 0.45f),
                            collapsible = true,
                            initialExpanded = true,
                            toggleTestTag = "dashboard_low_stock_toggle"
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                insights.lowStock.forEach { p ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { onNavigateToProducts(true) }
                                            .padding(vertical = 4.dp, horizontal = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            Icon(
                                                Icons.Default.Warning,
                                                contentDescription = null,
                                                tint = semantic.warning,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                "${p.name}${if (!p.model.isNullOrBlank()) " (${p.model})" else ""}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        StatusPill(
                                            text = "${p.qty} / ${p.lowStockThreshold}",
                                            containerColor = MaterialTheme.colorScheme.errorContainer,
                                            contentColor = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                                TextButton(onClick = { onNavigateToProducts(true) }) {
                                    Text(str(StrKey.products))
                                }
                            }
                        }
                    }
                }
            }

            if (user.isAdmin) {
                item(key = "supabase_sync_monitor") {
                    Column(modifier = Modifier.widthIn(max = 1120.dp).fillMaxWidth()) {
                        SupabaseSyncMonitorCard(
                            status = cloudSyncStatus,
                            busy = busy,
                            onSyncNow = onSyncCloudNow,
                            onVerifyTables = onVerifyCloudTables,
                            onOpenSyncSettings = onOpenSyncSettings
                        )
                    }
                }

                item(key = "sr_brand_analytics") {
                    Column(modifier = Modifier.widthIn(max = 1120.dp).fillMaxWidth()) {
                        SrBrandSalesAnalyticsCard(rows = srBrandAnalytics)
                    }
                }

                item(key = "dealer_risk") {
                    Column(modifier = Modifier.widthIn(max = 1120.dp).fillMaxWidth()) {
                        DealerRiskSection(
                            risks = dealerRisks,
                            businessInfo = businessInfo,
                            busy = busy,
                            onAssessRisk = onAssessRisk,
                            onSetBlock = onSetDealerBlock,
                            onOpenRetailers = { retId -> onNavigateToRetailers(retId, false) }
                        )
                    }
                }

                item(key = "salesmen_summary") {
                    Column(modifier = Modifier.widthIn(max = 1120.dp).fillMaxWidth()) {
                        FirozaSectionCard(
                            title = str(StrKey.salesmen),
                            collapsible = true,
                            initialExpanded = true,
                            toggleTestTag = "dashboard_salesmen_toggle",
                            headerAction = {
                                OutlinedButton(
                                    onClick = { exportCsvLauncher.launch("firoza_salesmen_summary.csv") },
                                    shape = FirozaButtonShape,
                                    modifier = Modifier.heightIn(min = 44.dp).testTag("dashboard_export_salesmen_btn")
                                ) {
                                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(str(StrKey.export))
                                }
                            }
                        ) {
                            if (salesmanRows.isEmpty()) {
                                EmptyStateBanner(message = str(StrKey.noData))
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    salesmanRows.forEach { s ->
                                        Card(
                                            shape = FirozaCardShape,
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(FirozaCardShape)
                                                .clickable { onNavigateToSettlement(s.salesmanId) }
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(s.fullName, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    Text(
                                                        "${str(StrKey.sales)}: ${Formatters.money(s.salesTotal)} • ${str(StrKey.deposited)}: ${Formatters.money(s.deposited)}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Column(horizontalAlignment = Alignment.End) {
                                                    Text(str(StrKey.cashInHand), style = MaterialTheme.typography.labelSmall)
                                                    Text(
                                                        Formatters.money(s.cashInHand),
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (s.cashInHand > 0.01) semantic.warning else semantic.success
                                                    )
                                                }
                                                Icon(
                                                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                    contentDescription = str(StrKey.settlement),
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                    TextButton(onClick = { onNavigateToSettlement(null) }) {
                                        Text(str(StrKey.settlement))
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (selfSummary != null) {
                item(key = "self_summary") {
                    Column(modifier = Modifier.widthIn(max = 1120.dp).fillMaxWidth()) {
                        SalesmanSummaryView(summary = selfSummary)
                    }
                }
            }

            item(key = "bottom_spacer") {
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}
