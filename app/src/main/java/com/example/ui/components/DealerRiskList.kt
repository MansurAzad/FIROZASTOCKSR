package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.DealerRiskRow
import com.example.i18n.AppLang
import com.example.i18n.LocalAppLang
import com.example.i18n.StrKey
import com.example.i18n.str
import com.example.ui.theme.LocalSemanticColors
import com.example.util.Formatters

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DealerRiskSection(
    risks: List<DealerRiskRow>,
    busy: Boolean,
    onAssessRisk: () -> Unit,
    onSetBlock: (retailerId: String, blocked: Boolean) -> Unit,
    onOpenRetailers: (retailerId: String?) -> Unit
) {
    val lang = LocalAppLang.current
    val context = LocalContext.current
    val semantic = LocalSemanticColors.current
    var pendingBlockTarget by remember { mutableStateOf<DealerRiskRow?>(null) }

    FirozaSectionCard(
        title = str(StrKey.paymentRisk),
        headerAction = {
            Button(
                onClick = onAssessRisk,
                enabled = !busy && risks.isNotEmpty(),
                shape = FirozaButtonShape,
                modifier = Modifier.testTag("assess_dealer_risk_btn")
            ) {
                Icon(Icons.Default.Psychology, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (busy) str(StrKey.assessingRisk) else str(StrKey.assessRisk))
            }
        }
    ) {
        if (risks.isEmpty()) {
            EmptyStateBanner(message = str(StrKey.noData))
        } else {
            val topUnattributed = risks.firstOrNull()?.facts?.unattributedReturnCount ?: 0
            if (topUnattributed > 0) {
                StatusPill(
                    text = "${str(StrKey.returnHistoryGap)} ($topUnattributed)",
                    containerColor = semantic.warningContainer,
                    contentColor = semantic.warning,
                    modifier = Modifier.padding(bottom = 10.dp)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                risks.take(12).forEach { row ->
                    val score = row.score
                    val (badgeColor, badgeBg) = when {
                        score == null -> MaterialTheme.colorScheme.onSurfaceVariant to MaterialTheme.colorScheme.surfaceVariant
                        score >= 70 -> MaterialTheme.colorScheme.error to MaterialTheme.colorScheme.errorContainer
                        score >= 40 -> semantic.warning to semantic.warningContainer
                        else -> semantic.success to semantic.successContainer
                    }
                    val riskText = when {
                        score == null -> str(StrKey.noAssessment)
                        score >= 70 -> "${str(StrKey.highRisk)} · $score/100"
                        score >= 40 -> "${str(StrKey.mediumRisk)} · $score/100"
                        else -> "${str(StrKey.lowRisk)} · $score/100"
                    }

                    Card(
                        shape = FirozaCardShape,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenRetailers(row.facts.id) }
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = row.facts.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    val sub = listOfNotNull(
                                        row.facts.salesmanName,
                                        row.facts.phone
                                    ).joinToString(" • ")
                                    if (sub.isNotBlank()) {
                                        Text(
                                            text = sub,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                StatusPill(text = riskText, containerColor = badgeBg, contentColor = badgeColor)
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (row.facts.blocked) {
                                    StatusPill(
                                        text = str(StrKey.blocked),
                                        containerColor = MaterialTheme.colorScheme.errorContainer,
                                        contentColor = MaterialTheme.colorScheme.error
                                    )
                                }
                                if (row.stale) {
                                    StatusPill(
                                        text = str(StrKey.staleAssessment),
                                        containerColor = semantic.warningContainer,
                                        contentColor = semantic.warning
                                    )
                                }
                            }

                            Text(
                                text = "${str(StrKey.totalDue)}: ${Formatters.money(row.facts.totalDue)} | ${str(StrKey.overdueBalance)}: ${Formatters.money(row.facts.overdueAmount)} (${row.facts.ageDays} ${str(StrKey.days)})",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )

                            val reason = if (lang == AppLang.BN) row.reasonBn else row.reasonEn
                            val action = if (lang == AppLang.BN) row.actionBn else row.actionEn
                            if (!reason.isNullOrBlank()) {
                                Text(reason, style = MaterialTheme.typography.bodySmall)
                            }
                            if (!action.isNullOrBlank()) {
                                Text(
                                    action,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onOpenRetailers(row.facts.id) },
                                    shape = FirozaButtonShape,
                                    modifier = Modifier.heightIn(min = 44.dp).testTag("risk_ledger_${row.facts.id}")
                                ) {
                                    Icon(Icons.Default.Storefront, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(str(StrKey.ledger))
                                }
                                if (!row.facts.phone.isNullOrBlank()) {
                                    OutlinedButton(
                                        onClick = {
                                            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${row.facts.phone}"))
                                            context.startActivity(intent)
                                        },
                                        shape = FirozaButtonShape,
                                        modifier = Modifier.heightIn(min = 44.dp).testTag("risk_call_${row.facts.id}")
                                    ) {
                                        Icon(Icons.Default.Call, contentDescription = str(StrKey.phone), modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(row.facts.phone)
                                    }
                                }
                                OutlinedButton(
                                    onClick = { pendingBlockTarget = row },
                                    shape = FirozaButtonShape,
                                    colors = if (!row.facts.blocked) {
                                        ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                    } else {
                                        ButtonDefaults.outlinedButtonColors(contentColor = semantic.success)
                                    },
                                    modifier = Modifier.heightIn(min = 44.dp).testTag("risk_block_btn_${row.facts.id}")
                                ) {
                                    Icon(
                                        imageVector = if (row.facts.blocked) Icons.Default.CheckCircle else Icons.Default.Block,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (row.facts.blocked) str(StrKey.unblockDealer) else str(StrKey.blockDealer))
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.padding(top = 6.dp))
            TextButton(onClick = { onOpenRetailers(null) }) {
                Text(str(StrKey.retailers))
            }
        }
    }

    pendingBlockTarget?.let { target ->
        val nextBlocked = !target.facts.blocked
        AlertDialog(
            onDismissRequest = { pendingBlockTarget = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    if (nextBlocked) "${str(StrKey.blockDealer)}: ${target.facts.name}"
                    else "${str(StrKey.unblockDealer)}: ${target.facts.name}"
                )
            },
            text = {
                Text(if (nextBlocked) str(StrKey.blockConfirm) else str(StrKey.unblockConfirm))
            },
            confirmButton = {
                Button(
                    colors = if (nextBlocked) ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    else ButtonDefaults.buttonColors(),
                    shape = FirozaButtonShape,
                    onClick = {
                        onSetBlock(target.facts.id, nextBlocked)
                        pendingBlockTarget = null
                    },
                    modifier = Modifier.testTag("confirm_dealer_block_btn")
                ) {
                    Text(str(StrKey.confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingBlockTarget = null }, shape = FirozaButtonShape) {
                    Text(str(StrKey.cancel))
                }
            }
        )
    }
}
