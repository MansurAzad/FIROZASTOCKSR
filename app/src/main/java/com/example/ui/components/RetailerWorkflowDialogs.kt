package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AssignmentReturn
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.ImeiUnitEntity
import com.example.data.local.RetailerApprovalRequestEntity
import com.example.data.local.RetailerSalesmanAssignmentEntity
import com.example.data.local.SalesReturnEntity
import com.example.data.local.UserEntity
import com.example.domain.CurrentUser
import com.example.domain.ImeiCheckResult
import com.example.domain.ReceiptItemLine
import com.example.domain.RetailerAssignmentInput
import com.example.domain.RetailerBalanceRow
import com.example.domain.SaleHistoryRow
import com.example.i18n.StrKey
import com.example.i18n.str
import com.example.ui.theme.LocalSemanticColors
import com.example.util.Formatters

@Composable
fun RetailerAssignmentsDialog(
    retailer: RetailerBalanceRow,
    salesmen: List<UserEntity>,
    existingAssignments: List<RetailerSalesmanAssignmentEntity>,
    onDismiss: () -> Unit,
    onSave: (primarySalesmanId: String, assignments: List<RetailerAssignmentInput>, reason: String) -> Unit
) {
    var primarySalesmanId by remember(retailer.id) {
        mutableStateOf(retailer.salesmanId.ifBlank { salesmen.firstOrNull()?.id ?: "" })
    }
    val activeBySr = remember(retailer.id, existingAssignments) {
        mutableStateMapOf<String, Boolean>().apply {
            salesmen.forEach { sr ->
                val found = existingAssignments.firstOrNull { it.retailerId == retailer.id && it.salesmanId == sr.id && it.active }
                this[sr.id] = found != null || sr.id == retailer.salesmanId
            }
        }
    }
    val brandBySr = remember(retailer.id, existingAssignments) {
        mutableStateMapOf<String, String>().apply {
            salesmen.forEach { sr ->
                val found = existingAssignments.firstOrNull { it.retailerId == retailer.id && it.salesmanId == sr.id }
                this[sr.id] = found?.brandScope ?: ""
            }
        }
    }
    val limitBySr = remember(retailer.id, existingAssignments) {
        mutableStateMapOf<String, String>().apply {
            salesmen.forEach { sr ->
                val found = existingAssignments.firstOrNull { it.retailerId == retailer.id && it.salesmanId == sr.id }
                val lim = found?.creditLimit ?: 0.0
                this[sr.id] = if (lim > 0.0) Formatters.moneyInput(lim) else ""
            }
        }
    }
    val discBySr = remember(retailer.id, existingAssignments) {
        mutableStateMapOf<String, String>().apply {
            salesmen.forEach { sr ->
                val found = existingAssignments.firstOrNull { it.retailerId == retailer.id && it.salesmanId == sr.id }
                val d = found?.discountPercent ?: 0.0
                this[sr.id] = if (d > 0.0) Formatters.percent(d) else ""
            }
        }
    }
    val dueDaysBySr = remember(retailer.id, existingAssignments) {
        mutableStateMapOf<String, String>().apply {
            salesmen.forEach { sr ->
                val found = existingAssignments.firstOrNull { it.retailerId == retailer.id && it.salesmanId == sr.id }
                val days = found?.paymentDueDays?.takeIf { it > 0 } ?: retailer.paymentDueDays
                this[sr.id] = days.toString()
            }
        }
    }
    var reason by remember { mutableStateOf("Updated SR brand assignments") }
    var err by remember { mutableStateOf<String?>(null) }

    FirozaFormDialog(
        title = str(StrKey.assignSalesmen),
        subtitle = retailer.name,
        onDismissRequest = onDismiss,
        actions = {
            TextButton(onClick = onDismiss, shape = FirozaButtonShape) { Text(str(StrKey.cancel)) }
            Button(
                shape = FirozaButtonShape,
                enabled = salesmen.isNotEmpty(),
                onClick = {
                    if (reason.trim().length < 3) {
                        err = "Reason (>= 3 chars) required"
                        return@Button
                    }
                    val chosen = salesmen.filter { activeBySr[it.id] == true || it.id == primarySalesmanId }
                    val inputs = chosen.map { sr ->
                        val days = dueDaysBySr[sr.id].orEmpty().trim().toIntOrNull()?.takeIf { it > 0 }
                            ?: retailer.paymentDueDays
                        RetailerAssignmentInput(
                            salesmanId = sr.id,
                            brandScope = brandBySr[sr.id].orEmpty().trim(),
                            creditLimit = limitBySr[sr.id].orEmpty().trim().toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                            discountPercent = discBySr[sr.id].orEmpty().trim().toDoubleOrNull()?.coerceIn(0.0, 100.0) ?: 0.0,
                            paymentDueDays = days.coerceIn(1, 365)
                        )
                    }
                    onSave(primarySalesmanId, inputs, reason.trim())
                },
                modifier = Modifier.testTag("retailer_assign_save_btn")
            ) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(str(StrKey.save))
            }
        }
    ) {
        if (salesmen.isEmpty()) {
            EmptyStateBanner(message = str(StrKey.noData))
        } else {
            val primaryUser = salesmen.find { it.id == primarySalesmanId }
            FirozaEntityDropdown(
                label = str(StrKey.primarySalesman),
                selectedText = primaryUser?.fullName ?: "",
                items = salesmen,
                itemLabel = { it.fullName },
                itemSubLabel = { it.phone },
                isSelected = { it.id == primarySalesmanId },
                leadingIcon = Icons.Default.Person,
                onSelect = {
                    primarySalesmanId = it.id
                    activeBySr[it.id] = true
                },
                modifier = Modifier.fillMaxWidth().testTag("retailer_primary_sr_dropdown")
            )

            HorizontalDivider()

            salesmen.forEach { sr ->
                val isPrimary = sr.id == primarySalesmanId
                val checked = isPrimary || (activeBySr[sr.id] == true)
                Card(
                    shape = FirozaCardShape,
                    colors = CardDefaults.cardColors(
                        containerColor = if (checked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                        else MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (checked) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                        else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Checkbox(
                                    checked = checked,
                                    enabled = !isPrimary,
                                    onCheckedChange = { activeBySr[sr.id] = it },
                                    modifier = Modifier.testTag("retailer_assign_chk_${sr.id}")
                                )
                                Column {
                                    Text(sr.fullName, fontWeight = FontWeight.SemiBold)
                                    sr.phone?.let {
                                        Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                            if (isPrimary) {
                                StatusPill(
                                    text = str(StrKey.primarySalesman),
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }

                        if (checked) {
                            FirozaComboDropdown(
                                value = brandBySr[sr.id].orEmpty(),
                                onValueChange = { brandBySr[sr.id] = it },
                                label = str(StrKey.brandScope),
                                options = CatalogPresets.DEFAULT_MOBILE_BRANDS,
                                placeholder = "Itel / Tecno / Vivo...",
                                modifier = Modifier.fillMaxWidth().testTag("retailer_assign_brand_${sr.id}")
                            )
                            FirozaResponsivePair(
                                minTwoColumnWidth = 260.dp,
                                spacing = 8.dp,
                                first = { mod ->
                                    OutlinedTextField(
                                        value = limitBySr[sr.id].orEmpty(),
                                        onValueChange = { limitBySr[sr.id] = it },
                                        label = { Text(str(StrKey.creditLimit)) },
                                        singleLine = true,
                                        shape = FirozaFieldShape,
                                        colors = firozaFieldColors(),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = mod
                                    )
                                },
                                second = { mod ->
                                    OutlinedTextField(
                                        value = discBySr[sr.id].orEmpty(),
                                        onValueChange = { discBySr[sr.id] = it },
                                        label = { Text(str(StrKey.discountPercent)) },
                                        singleLine = true,
                                        shape = FirozaFieldShape,
                                        colors = firozaFieldColors(),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = mod
                                    )
                                }
                            )
                            OutlinedTextField(
                                value = dueDaysBySr[sr.id].orEmpty(),
                                onValueChange = { dueDaysBySr[sr.id] = it.filter(Char::isDigit) },
                                label = { Text(str(StrKey.paymentDueDays)) },
                                singleLine = true,
                                shape = FirozaFieldShape,
                                colors = firozaFieldColors(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth().testTag("retailer_assign_days_${sr.id}")
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = reason,
                onValueChange = { reason = it; err = null },
                label = { Text(str(StrKey.reason)) },
                singleLine = true,
                shape = FirozaFieldShape,
                colors = firozaFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            if (err != null) {
                Text(err!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
fun RetailerTermsRequestDialog(
    retailer: RetailerBalanceRow,
    onDismiss: () -> Unit,
    onSubmit: (creditLimit: Double, discountPercent: Double, paymentDueDays: Int, reason: String) -> Unit
) {
    var limitText by remember(retailer.id) {
        mutableStateOf(if (retailer.creditLimit > 0.0) Formatters.moneyInput(retailer.creditLimit) else "0")
    }
    var discountText by remember(retailer.id) {
        mutableStateOf(Formatters.percent(retailer.defaultDiscountPercent))
    }
    var dueDaysText by remember(retailer.id) {
        mutableStateOf(retailer.paymentDueDays.toString())
    }
    var reason by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    FirozaFormDialog(
        title = str(StrKey.requestTermsChange),
        subtitle = retailer.name,
        onDismissRequest = onDismiss,
        actions = {
            TextButton(onClick = onDismiss, shape = FirozaButtonShape) { Text(str(StrKey.cancel)) }
            Button(
                shape = FirozaButtonShape,
                onClick = {
                    val lim = limitText.trim().toDoubleOrNull()
                    val disc = discountText.trim().toDoubleOrNull()
                    val days = dueDaysText.trim().toIntOrNull()
                    if (lim == null || lim < 0.0) {
                        err = "Valid credit limit required"
                        return@Button
                    }
                    if (disc == null || disc < 0.0 || disc > 100.0) {
                        err = "Discount must be 0..100%"
                        return@Button
                    }
                    if (days == null || days !in 1..365) {
                        err = "Due days must be 1..365"
                        return@Button
                    }
                    if (reason.trim().length < 3) {
                        err = "Reason (>= 3 chars) required"
                        return@Button
                    }
                    onSubmit(lim, disc, days, reason.trim())
                },
                modifier = Modifier.testTag("terms_request_submit_btn")
            ) {
                Text(str(StrKey.submitForApproval))
            }
        }
    ) {
        Surface(
            shape = FirozaCardShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    "${str(StrKey.creditLimit)}: ${Formatters.money(retailer.creditLimit)}",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    "${str(StrKey.discountPercent)}: ${Formatters.percent(retailer.defaultDiscountPercent)}% · ${str(StrKey.paymentDueDays)}: ${retailer.paymentDueDays} ${str(StrKey.days)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        OutlinedTextField(
            value = limitText,
            onValueChange = { limitText = it; err = null },
            label = { Text(str(StrKey.creditLimit)) },
            supportingText = { Text(str(StrKey.creditLimitHint)) },
            singleLine = true,
            shape = FirozaFieldShape,
            colors = firozaFieldColors(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth().testTag("terms_req_limit_input")
        )
        FirozaResponsivePair(
            minTwoColumnWidth = 240.dp,
            spacing = 8.dp,
            first = { mod ->
                OutlinedTextField(
                    value = discountText,
                    onValueChange = { discountText = it; err = null },
                    label = { Text(str(StrKey.discountPercent)) },
                    singleLine = true,
                    shape = FirozaFieldShape,
                    colors = firozaFieldColors(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = mod.testTag("terms_req_discount_input")
                )
            },
            second = { mod ->
                OutlinedTextField(
                    value = dueDaysText,
                    onValueChange = { dueDaysText = it.filter(Char::isDigit); err = null },
                    label = { Text(str(StrKey.paymentDueDays)) },
                    singleLine = true,
                    shape = FirozaFieldShape,
                    colors = firozaFieldColors(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = mod.testTag("terms_req_due_days_input")
                )
            }
        )
        OutlinedTextField(
            value = reason,
            onValueChange = { reason = it; err = null },
            label = { Text(str(StrKey.reason)) },
            singleLine = true,
            shape = FirozaFieldShape,
            colors = firozaFieldColors(),
            modifier = Modifier.fillMaxWidth().testTag("terms_req_reason_input")
        )
        if (err != null) {
            Text(err!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun ApprovalReviewNoteDialog(
    request: RetailerApprovalRequestEntity,
    retailerName: String,
    approve: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (reviewNote: String?) -> Unit
) {
    var note by remember { mutableStateOf("") }
    val semantic = LocalSemanticColors.current
    FirozaFormDialog(
        title = if (approve) str(StrKey.approve) else str(StrKey.reject),
        subtitle = retailerName,
        onDismissRequest = onDismiss,
        actions = {
            TextButton(onClick = onDismiss, shape = FirozaButtonShape) { Text(str(StrKey.cancel)) }
            Button(
                shape = FirozaButtonShape,
                onClick = { onConfirm(note.trim().ifBlank { null }) },
                modifier = Modifier.testTag("approval_confirm_review_btn")
            ) {
                Text(if (approve) str(StrKey.approve) else str(StrKey.reject))
            }
        }
    ) {
        Text(
            text = "${str(StrKey.proposedTerms)}: ${Formatters.money(request.proposedCreditLimit)} | ${Formatters.percent(request.proposedDiscountPercent)}% | ${request.proposedPaymentDueDays} ${str(StrKey.days)}",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (approve) semantic.success else MaterialTheme.colorScheme.error
        )
        Text(
            text = "${str(StrKey.reason)}: ${request.reason}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text(str(StrKey.reviewNote)) },
            singleLine = true,
            shape = FirozaFieldShape,
            colors = firozaFieldColors(),
            modifier = Modifier.fillMaxWidth().testTag("approval_review_note_input")
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RetailerProductReturnDialog(
    retailer: RetailerBalanceRow,
    user: CurrentUser,
    saleHistoryRows: List<SaleHistoryRow>,
    existingReturns: List<SalesReturnEntity>,
    allImeis: List<ImeiUnitEntity>,
    onLoadSaleItems: suspend (String) -> List<ReceiptItemLine>,
    onDismiss: () -> Unit,
    onSubmit: (
        saleId: String,
        productId: String,
        imei: String?,
        qty: Int,
        refundAmount: Double,
        resolution: String,
        replacementImei: String?,
        note: String?
    ) -> Unit
) {
    val retailerSales = remember(retailer.id, user.id, user.canApproveRetailerTerms, saleHistoryRows) {
        saleHistoryRows.filter { s ->
            s.retailerId == retailer.id &&
                (user.canApproveRetailerTerms || s.salesmanId == user.id)
        }
    }
    var selectedSale by remember(retailerSales) { mutableStateOf(retailerSales.firstOrNull()) }
    var items by remember(selectedSale?.id) { mutableStateOf<List<ReceiptItemLine>?>(null) }
    LaunchedEffect(selectedSale?.id) {
        val sid = selectedSale?.id
        items = if (sid != null) onLoadSaleItems(sid) else emptyList()
    }

    val loaded = items
    var selectedItem by remember(selectedSale?.id, loaded) { mutableStateOf(loaded?.firstOrNull()) }
    val saleReturns = remember(existingReturns, selectedSale?.id) {
        existingReturns.filter { it.saleId == selectedSale?.id }
    }
    val returnedImeis = remember(saleReturns) { saleReturns.mapNotNull { it.imei }.toSet() }
    val availableReturnImeis = remember(selectedItem, returnedImeis) {
        selectedItem?.imeis?.filter { it !in returnedImeis }.orEmpty()
    }
    val returnedQtyForSelected = remember(selectedItem, saleReturns) {
        val pid = selectedItem?.productId ?: return@remember 0
        saleReturns.filter { it.productId == pid }.sumOf { it.qty }
    }

    var selectedImei by remember(selectedItem, availableReturnImeis) {
        mutableStateOf(availableReturnImeis.firstOrNull() ?: "")
    }
    var qtyText by remember(selectedItem) { mutableStateOf("1") }
    var resolution by remember(selectedItem) { mutableStateOf("refund_stock") }
    var replacementImei by remember(selectedSale?.id, selectedItem) { mutableStateOf("") }
    var showReplScanner by remember(selectedSale?.id, selectedItem) { mutableStateOf(false) }
    var refundText by remember(selectedItem) {
        mutableStateOf(selectedItem?.let { Formatters.moneyInput(it.unitPrice) } ?: "0")
    }
    var note by remember(selectedSale?.id, selectedItem) { mutableStateOf("") }
    var err by remember(selectedSale?.id, selectedItem) { mutableStateOf<String?>(null) }

    val availableReplImeis = remember(allImeis, selectedItem, selectedSale?.salesmanId) {
        val pid = selectedItem?.productId ?: return@remember emptyList()
        val smId = selectedSale?.salesmanId ?: return@remember emptyList()
        allImeis.filter {
            it.productId == pid && (it.status == "in_stock" || (it.status == "with_salesman" && it.salesmanId == smId))
        }.map { it.imei }
    }

    val alreadyProcessedMsg = str(StrKey.returnAlreadyProcessed)
    val imeiWrongMsg = str(StrKey.imeiWrong)

    FirozaFormDialog(
        title = str(StrKey.returnFromRetailer),
        subtitle = retailer.name,
        onDismissRequest = onDismiss,
        actions = {
            TextButton(onClick = onDismiss, shape = FirozaButtonShape) { Text(str(StrKey.cancel)) }
            Button(
                shape = FirozaButtonShape,
                enabled = selectedSale != null && selectedItem != null,
                onClick = {
                    val sale = selectedSale ?: return@Button
                    val item = selectedItem ?: return@Button
                    val pid = item.productId
                    if (pid.isBlank()) {
                        err = "Missing product reference"
                        return@Button
                    }
                    if (item.isSmartphone) {
                        if (selectedImei.isBlank()) {
                            err = alreadyProcessedMsg
                            return@Button
                        }
                        if (resolution == "replaced" && !Formatters.isValidImeiFormat(Formatters.extractImei(replacementImei))) {
                            err = imeiWrongMsg
                            return@Button
                        }
                    }
                    val q = if (item.isSmartphone) 1 else (qtyText.toIntOrNull() ?: 0)
                    val maxQ = (item.qty - returnedQtyForSelected).coerceAtLeast(0)
                    if (!item.isSmartphone && (q <= 0 || q > maxQ)) {
                        err = "Valid qty 1..$maxQ required"
                        return@Button
                    }
                    val refund = if (resolution == "replaced") 0.0 else (refundText.toDoubleOrNull() ?: -1.0)
                    if (refund < 0.0) {
                        err = "Valid refund amount required"
                        return@Button
                    }
                    onSubmit(
                        sale.id,
                        pid,
                        if (item.isSmartphone) selectedImei else null,
                        q,
                        refund,
                        resolution,
                        if (resolution == "replaced") Formatters.extractImei(replacementImei) else null,
                        note.ifBlank { null }
                    )
                },
                modifier = Modifier.testTag("retailer_return_confirm_btn")
            ) {
                Icon(Icons.Default.AssignmentReturn, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(str(StrKey.confirm))
            }
        }
    ) {
        if (retailerSales.isEmpty()) {
            EmptyStateBanner(message = str(StrKey.noInvoicesForReturn))
        } else {
            FirozaEntityDropdown(
                label = str(StrKey.selectInvoice),
                selectedText = selectedSale?.let {
                    "#${it.id.take(8)} · ${Formatters.formatDate(it.createdAt)} · ${Formatters.money(it.total)}"
                } ?: "",
                items = retailerSales,
                itemLabel = { "#${it.id.take(8)} · ${Formatters.formatDateTime(it.createdAt)}" },
                itemSubLabel = { "${it.salesmanName} · ${Formatters.money(it.total)} (${str(StrKey.due)}: ${Formatters.money(it.due)})" },
                isSelected = { it.id == selectedSale?.id },
                searchable = retailerSales.size > 5,
                searchFilter = { s, q ->
                    s.id.lowercase().contains(q) || s.salesmanName.lowercase().contains(q) || s.imeis.any { it.lowercase().contains(q) }
                },
                leadingIcon = Icons.Default.ReceiptLong,
                onSelect = { selectedSale = it; err = null },
                modifier = Modifier.fillMaxWidth().testTag("retailer_return_invoice_dropdown")
            )

            if (loaded == null) {
                Text(str(StrKey.loading))
            } else if (loaded.isEmpty()) {
                EmptyStateBanner(message = str(StrKey.noData))
            } else {
                FirozaEntityDropdown(
                    label = str(StrKey.selectProduct),
                    selectedText = selectedItem?.name ?: "",
                    items = loaded,
                    itemLabel = { it.name },
                    itemSubLabel = { "x${it.qty} · ${Formatters.money(it.unitPrice)}" },
                    isSelected = { it == selectedItem },
                    leadingIcon = Icons.Default.PhoneAndroid,
                    onSelect = {
                        selectedItem = it
                        resolution = "refund_stock"
                        refundText = Formatters.moneyInput(it.unitPrice)
                        err = null
                    },
                    modifier = Modifier.fillMaxWidth().testTag("retailer_return_item_dropdown")
                )

                selectedItem?.let { item ->
                    if (item.isSmartphone) {
                        if (availableReturnImeis.isEmpty()) {
                            Text(
                                text = str(StrKey.returnAlreadyProcessed),
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall
                            )
                        } else {
                            FirozaEntityDropdown(
                                label = "IMEI",
                                selectedText = selectedImei,
                                items = availableReturnImeis,
                                itemLabel = { it },
                                isSelected = { it == selectedImei },
                                onSelect = { selectedImei = it; err = null },
                                modifier = Modifier.fillMaxWidth().testTag("retailer_return_imei_dropdown")
                            )
                        }
                    } else {
                        val remaining = (item.qty - returnedQtyForSelected).coerceAtLeast(0)
                        OutlinedTextField(
                            value = qtyText,
                            onValueChange = {
                                qtyText = it.filter(Char::isDigit)
                                val q = qtyText.toIntOrNull() ?: 0
                                refundText = Formatters.moneyInput(item.unitPrice * q)
                                err = null
                            },
                            label = { Text("${str(StrKey.quantity)} (max $remaining)") },
                            singleLine = true,
                            shape = FirozaFieldShape,
                            colors = firozaFieldColors(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Text(str(StrKey.returnResolution), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    val resOptions = buildList {
                        add("refund_stock" to str(StrKey.refundToStock))
                        add("damaged_rma" to str(StrKey.damagedRma))
                        if (item.isSmartphone) {
                            add("replaced" to str(StrKey.warrantyReplace))
                        }
                    }
                    resOptions.forEach { (key, label) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = resolution == key,
                                onClick = { resolution = key; err = null }
                            )
                            Text(label, style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    if (resolution == "replaced") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = replacementImei,
                                onValueChange = { replacementImei = it.filter(Char::isDigit).take(15); err = null },
                                label = { Text(str(StrKey.replacementImei)) },
                                singleLine = true,
                                shape = FirozaFieldShape,
                                colors = firozaFieldColors(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = { showReplScanner = !showReplScanner },
                                shape = FirozaButtonShape,
                                modifier = Modifier.heightIn(min = 52.dp)
                            ) {
                                Icon(Icons.Default.QrCodeScanner, contentDescription = str(StrKey.scan))
                            }
                        }
                        if (availableReplImeis.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                availableReplImeis.take(8).forEach { avail ->
                                    AssistChip(
                                        onClick = { replacementImei = avail; err = null },
                                        label = { Text(avail.takeLast(6)) }
                                    )
                                }
                            }
                        }
                        if (showReplScanner) {
                            ImeiScannerPanel(
                                mode = "receive",
                                salesmanId = selectedSale?.salesmanId ?: user.id,
                                alreadyInCart = emptySet(),
                                autoStartScan = true,
                                onValidateImei = { raw, _, _ ->
                                    val clean = Formatters.extractImei(raw)
                                    val ok = Formatters.isValidImeiFormat(clean)
                                    ImeiCheckResult(ok, clean, if (ok) "ok" else null, clean, 0.0)
                                },
                                onAccepted = { imei, _, _, _ ->
                                    replacementImei = imei
                                    showReplScanner = false
                                }
                            )
                        }
                    } else {
                        OutlinedTextField(
                            value = refundText,
                            onValueChange = { refundText = it; err = null },
                            label = { Text(str(StrKey.returnAmountLabel)) },
                            singleLine = true,
                            shape = FirozaFieldShape,
                            colors = firozaFieldColors(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth().testTag("retailer_return_refund_input")
                        )
                    }

                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text(str(StrKey.note)) },
                        singleLine = true,
                        shape = FirozaFieldShape,
                        colors = firozaFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            if (err != null) {
                Text(err!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
