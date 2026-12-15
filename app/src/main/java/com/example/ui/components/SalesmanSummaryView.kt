package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.SalesmanSummaryData
import com.example.i18n.StrKey
import com.example.i18n.str
import com.example.ui.theme.LocalSemanticColors
import com.example.util.Formatters

@Composable
fun SalesmanSummaryView(
    summary: SalesmanSummaryData,
    modifier: Modifier = Modifier
) {
    val semantic = LocalSemanticColors.current
    val totalHeldValue = summary.products.sumOf { it.value }
    val totalUnknownHand = summary.products.sumOf { it.unknownCostHand }
    val totalProfit = summary.products.sumOf { it.knownGrossProfit }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val kpiCols = when {
            maxWidth >= 640.dp -> 3
            maxWidth >= 300.dp -> 2
            else -> 1
        }

        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val tiles = listOf(
                Triple(str(StrKey.sales), Formatters.money(summary.salesTotal), null to null),
                Triple(
                    str(StrKey.cashInHand),
                    Formatters.money(summary.cashInHand),
                    null to (if (summary.cashInHand > 0.01) semantic.warning else semantic.success)
                ),
                Triple(str(StrKey.deposited), Formatters.money(summary.deposited), null to semantic.success),
                Triple(
                    str(StrKey.retailerDue),
                    Formatters.money(summary.retailerDue),
                    null to (if (summary.retailerDue > 0.01) MaterialTheme.colorScheme.error else null)
                ),
                Triple(
                    str(StrKey.goodsValue),
                    Formatters.money(totalHeldValue),
                    (if (totalUnknownHand > 0) "${str(StrKey.unknownHeldCost)}: $totalUnknownHand" else null) to null
                ),
                Triple(
                    str(StrKey.knownGrossProfit),
                    Formatters.money(totalProfit),
                    (if (summary.unknownCostSoldQty > 0) "${str(StrKey.unknownCostSold)}: ${summary.unknownCostSoldQty}" else null) to semantic.success
                ),
                Triple(
                    str(StrKey.owesDealer),
                    Formatters.money(summary.owesDealer),
                    (if (summary.owesDealerUnknownQty > 0) "${str(StrKey.unknownCost)}: ${summary.owesDealerUnknownQty}" else null) to null
                )
            )
            tiles.chunked(kpiCols).forEach { rowTiles ->
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowTiles.forEach { (label, value, subHighlight) ->
                        StatCard(
                            label = label,
                            value = value,
                            subtext = subHighlight.first,
                            highlightColor = subHighlight.second,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                    }
                    repeat(kpiCols - rowTiles.size) {
                        Spacer(Modifier.weight(1f).fillMaxHeight())
                    }
                }
            }

            if (summary.monthlyTarget > 0.0 || summary.commissionRate > 0.0) {
                FirozaSectionCard(
                    title = str(StrKey.targetProgress),
                    collapsible = true,
                    initialExpanded = true,
                    toggleTestTag = "salesman_target_toggle"
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (summary.monthlyTarget > 0.0) {
                            val ratio = (summary.monthSales / summary.monthlyTarget).toFloat().coerceIn(0f, 1f)
                            val pct = ((summary.monthSales / summary.monthlyTarget) * 100.0).coerceAtMost(999.0).toInt()
                            @OptIn(ExperimentalLayoutApi::class)
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    "${str(StrKey.monthSales)}: ${Formatters.money(summary.monthSales)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    "${str(StrKey.monthlyTarget)}: ${Formatters.money(summary.monthlyTarget)} ($pct%)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            LinearProgressIndicator(
                                progress = { ratio },
                                modifier = Modifier.fillMaxWidth().height(8.dp)
                            )
                        }
                        if (summary.commissionRate > 0.0) {
                            @OptIn(ExperimentalLayoutApi::class)
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    "${str(StrKey.commissionRate)}: ${summary.commissionRate}%",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    "${str(StrKey.estimatedCommission)}: ${Formatters.money(summary.estimatedCommission)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = semantic.success
                                )
                            }
                        }
                    }
                }
            }

            if (summary.products.isNotEmpty()) {
                FirozaSectionCard(
                    title = str(StrKey.stockReport),
                    collapsible = true,
                    initialExpanded = true,
                    toggleTestTag = "salesman_stock_toggle"
                ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    summary.products.forEachIndexed { idx, p ->
                        if (idx > 0) HorizontalDivider()
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = p.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${str(StrKey.inHand)}: ${p.hand}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${str(StrKey.issued)}: ${p.issued} • ${str(StrKey.sold)}: ${p.sold} • ${str(StrKey.returned)}: ${p.returned} • ${str(StrKey.damaged)}: ${p.damaged}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${str(StrKey.knownCostValue)}: ${Formatters.money(p.value)} • ${str(StrKey.knownGrossProfit)}: ${Formatters.money(p.knownGrossProfit)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
        }
    }
}
