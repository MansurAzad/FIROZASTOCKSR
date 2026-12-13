package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.ImeiCheckResult
import com.example.domain.ImeiLifecycleReport
import com.example.i18n.AppLang
import com.example.i18n.LocalAppLang
import com.example.i18n.StrKey
import com.example.i18n.str
import com.example.ui.theme.LocalSemanticColors
import com.example.util.Formatters
import kotlinx.coroutines.launch

@Composable
fun ImeiTrackerDialog(
    initialImei: String = "",
    onLookupImei: suspend (String) -> ImeiLifecycleReport?,
    onDismiss: () -> Unit
) {
    val semantic = LocalSemanticColors.current
    val lang = LocalAppLang.current
    val scope = rememberCoroutineScope()
    var query by remember(initialImei) { mutableStateOf(initialImei) }
    var report by remember { mutableStateOf<ImeiLifecycleReport?>(null) }
    var searched by remember { mutableStateOf(false) }
    var showScanner by remember { mutableStateOf(false) }
    val invalidImeiMsg = str(StrKey.imeiWrong)

    fun performSearch(raw: String) {
        val clean = Formatters.extractImei(raw).ifBlank { raw.trim() }
        query = clean
        if (clean.isEmpty()) return
        scope.launch {
            report = onLookupImei(clean)
            searched = true
        }
    }

    FirozaFormDialog(
        title = str(StrKey.imeiTracker),
        onDismissRequest = onDismiss,
        actions = {
            TextButton(onClick = onDismiss, shape = FirozaButtonShape) {
                Text(str(StrKey.cancel))
            }
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it; searched = false },
                label = { Text(str(StrKey.typeImei)) },
                singleLine = true,
                shape = FirozaFieldShape,
                colors = firozaFieldColors(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f).testTag("imei_tracker_input")
            )
            OutlinedButton(
                onClick = { showScanner = !showScanner },
                shape = FirozaButtonShape,
                modifier = Modifier.heightIn(min = 52.dp).testTag("imei_tracker_scan_toggle")
            ) {
                Icon(Icons.Default.QrCodeScanner, contentDescription = str(StrKey.scan), modifier = Modifier.size(18.dp))
            }
        }

        if (showScanner) {
            ImeiScannerPanel(
                mode = "receive",
                salesmanId = "",
                alreadyInCart = emptySet(),
                autoStartScan = true,
                onValidateImei = { raw, _, _ ->
                    val clean = Formatters.extractImei(raw)
                    val ok = Formatters.isValidImeiFormat(clean)
                    ImeiCheckResult(
                        ok = ok,
                        message = if (ok) clean else invalidImeiMsg,
                        productId = if (ok) "track" else null,
                        productName = clean,
                        sellingPrice = 0.0
                    )
                },
                onAccepted = { imei, _, _, _ ->
                    showScanner = false
                    performSearch(imei)
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        Button(
            onClick = { performSearch(query) },
            enabled = query.isNotBlank(),
            shape = FirozaButtonShape,
            modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp).testTag("imei_tracker_search_btn")
        ) {
            Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (lang == AppLang.BN) "খুঁজুন" else "Search")
        }

        val r = report
        if (searched && r == null) {
            EmptyStateBanner(message = str(StrKey.noData))
        } else if (r != null) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(r.productName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                            if (!r.productModel.isNullOrBlank()) {
                                Text(r.productModel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        val (statusText, fg, bg) = when (r.status) {
                            "in_stock" -> Triple(str(StrKey.inStockStatus), semantic.success, semantic.successContainer)
                            "with_salesman" -> Triple(str(StrKey.withSalesmanStatus), MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
                            "sold" -> Triple(str(StrKey.soldStatus), MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.secondaryContainer)
                            "returned_supplier" -> Triple(str(StrKey.purchaseReturn), semantic.warning, semantic.warningContainer)
                            else -> Triple(str(StrKey.damagedStatus), MaterialTheme.colorScheme.error, MaterialTheme.colorScheme.errorContainer)
                        }
                        StatusPill(text = statusText, containerColor = bg, contentColor = fg)
                    }

                    Text(
                        text = r.imei,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    HorizontalDivider()

                    Text(
                        text = "${str(StrKey.sellingPrice)}: ${Formatters.money(r.sellingPrice)} · ${str(StrKey.unitCost)}: ${r.unitCost?.let { Formatters.money(it) } ?: "-"}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (!r.supplier.isNullOrBlank()) {
                        Text(
                            text = "${str(StrKey.supplier)}: ${r.supplier} (${r.purchaseReference ?: "-"} · ${r.receivedOn ?: "-"})",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    if (!r.salesmanName.isNullOrBlank()) {
                        Text(
                            text = "${str(StrKey.salesman)}: ${r.salesmanName}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    if (!r.retailerName.isNullOrBlank()) {
                        Text(
                            text = "${str(StrKey.customer)}: ${r.retailerName}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    if (r.soldAt != null) {
                        Text(
                            text = "${str(StrKey.soldAtLabel)}: ${Formatters.formatDateTime(r.soldAt)} (#${r.saleId?.take(8) ?: "-"})",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    r.warrantyExpiresAt?.let { exp ->
                        val active = System.currentTimeMillis() <= exp
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            Icon(
                                Icons.Default.VerifiedUser,
                                contentDescription = null,
                                tint = if (active) semantic.success else MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${str(StrKey.warrantyStatus)}: ${if (active) str(StrKey.warrantyActive) else str(StrKey.warrantyExpired)} (${Formatters.formatDate(exp)})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (active) semantic.success else MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    if (r.returnNotes.isNotEmpty()) {
                        HorizontalDivider()
                        r.returnNotes.forEach { rn ->
                            Text("• $rn", style = MaterialTheme.typography.bodySmall, color = semantic.warning)
                        }
                    }
                }
            }
        }
    }
}
