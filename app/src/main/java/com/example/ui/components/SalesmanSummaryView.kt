package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard(
                label = str(StrKey.sales),
                value = Formatters.money(summary.salesTotal),
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            StatCard(
                label = str(StrKey.cashInHand),
                value = Formatters.money(summary.cashInHand),
                highlightColor = if (summary.cashInHand > 0.01) semantic.warning else semantic.success,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }
        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard(
                label = str(StrKey.deposited),
                value = Formatters.money(summary.deposited),
                highlightColor = semantic.success,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            StatCard(
                label = str(StrKey.retailerDue),
                value = Formatters.money(summary.retailerDue),
                highlightColor = if (summary.retailerDue > 0.01) MaterialTheme.colorScheme.error else null,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }
        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard(
                label = str(StrKey.goodsValue),
                value = Formatters.money(totalHeldValue),
                subtext = if (totalUnknownHand > 0) "${str(StrKey.unknownHeldCost)}: $totalUnknownHand" else null,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            StatCard(
                label = str(StrKey.knownGrossProfit),
                value = Formatters.money(totalProfit),
                subtext = if (summary.unknownCostSoldQty > 0) "${str(StrKey.unknownCostSold)}: ${summary.unknownCostSoldQty}" else null,
                highlightColor = semantic.success,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }
        StatCard(
            label = str(StrKey.owesDealer),
            value = Formatters.money(summary.owesDealer),
            subtext = if (summary.owesDealerUnknownQty > 0) "${str(StrKey.unknownCost)}: ${summary.owesDealerUnknownQty}" else null,
            modifier = Modifier.fillMaxWidth()
        )

        if (summary.monthlyTarget > 0.0 || summary.commissionRate > 0.0) {
            FirozaSectionCard(title = str(StrKey.targetProgress)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (summary.monthlyTarget > 0.0) {
                        val ratio = (summary.monthSales / summary.monthlyTarget).toFloat().coerceIn(0f, 1f)
                        val pct = ((summary.monthSales / summary.monthlyTarget) * 100.0).coerceAtMost(999.0).toInt()
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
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
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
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
            FirozaSectionCard(title = str(StrKey.stockReport)) {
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
