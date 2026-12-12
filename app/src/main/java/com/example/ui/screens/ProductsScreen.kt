package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.StockReceiptEntity
import com.example.domain.BusinessInfo
import com.example.domain.CurrentUser
import com.example.domain.ImeiCheckResult
import com.example.domain.ProductStockRow
import com.example.domain.RecordUpdateValues
import com.example.i18n.LocalAppLang
import com.example.i18n.StrKey
import com.example.i18n.str
import com.example.ui.components.DateInputField
import com.example.ui.components.EmptyStateBanner
import com.example.ui.components.FirozaSectionCard
import com.example.ui.components.ImeiScannerPanel
import com.example.ui.components.RecordActionDialog
import com.example.ui.components.RecordActionsInline
import com.example.ui.components.RecordEditKind
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalSemanticColors
import com.example.util.Formatters
import com.example.util.PrintAndExport

@Composable
fun ProductsScreen(
    user: CurrentUser,
    businessInfo: BusinessInfo,
    products: List<ProductStockRow>,
    busy: Boolean,
    initialLowStockOnly: Boolean = false,
    focusNonce: Int = 0,
    onAddProduct: (name: String, model: String?, price: Double, isSmartphone: Boolean) -> Unit,
    onUpdateThreshold: (productId: String, threshold: Int) -> Unit,
    onValidateImei: suspend (imei: String, mode: String, salesmanId: String) -> ImeiCheckResult = { imei, _, _ ->
        val clean = Formatters.extractImei(imei)
        ImeiCheckResult(Formatters.isValidImeiFormat(clean), clean, "receive", clean, 0.0)
    },
    onReceiveStock: (
        productId: String,
        imeis: List<String>,
        qty: Int,
        supplier: String,
        purchaseRef: String,
        batchRef: String?,
        unitCost: Double,
        receivedOn: String,
        note: String?
    ) -> Unit,
    onLoadReceipts: suspend (productId: String) -> List<StockReceiptEntity>,
    onManageRecord: (table: String, id: String, action: String, values: RecordUpdateValues?, reason: String) -> Unit,
    onNavigateToStockIssue: () -> Unit = {},
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLang.current
    val semantic = LocalSemanticColors.current

    var search by remember { mutableStateOf("") }
    var lowStockOnly by remember { mutableStateOf(initialLowStockOnly) }

    LaunchedEffect(focusNonce) {
        if (focusNonce > 0) {
            lowStockOnly = initialLowStockOnly
        }
    }

    var newName by remember { mutableStateOf("") }
    var newModel by remember { mutableStateOf("") }
    var newPrice by remember { mutableStateOf("") }
    var newIsSmart by remember { mutableStateOf(true) }

    var receiveTarget by remember { mutableStateOf<ProductStockRow?>(null) }
    var historyTarget by remember { mutableStateOf<ProductStockRow?>(null) }
    var thresholdTarget by remember { mutableStateOf<ProductStockRow?>(null) }
    var editTarget by remember { mutableStateOf<ProductStockRow?>(null) }
    var deleteTarget by remember { mutableStateOf<ProductStockRow?>(null) }

    val filtered = remember(products, search, lowStockOnly) {
        val q = search.trim().lowercase()
        products.filter { p ->
            val matchesQ = q.isEmpty() || p.name.lowercase().contains(q) || (p.model?.lowercase()?.contains(q) == true)
            val isLow = p.lowStockThreshold > 0 && p.stockQty < p.lowStockThreshold
            matchesQ && (!lowStockOnly || isLow)
        }
    }

    val csvHeaders = listOf(str(StrKey.labelName), str(StrKey.model), str(StrKey.stock), str(StrKey.sellingPrice), str(StrKey.latestPurchaseCost))
    val exportCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            val bytes = PrintAndExport.buildCsvBytes(
                headers = csvHeaders,
                rows = filtered.map {
                    listOf(it.name, it.model ?: "", it.stockQty.toString(), it.sellingPrice.toString(), it.costPrice?.toString() ?: "")
                }
            )
            PrintAndExport.writeBytesToUri(context, uri, bytes)
            onShowToast("CSV exported")
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (user.isAdmin) {
            item(key = "add_product_card") {
                Box(modifier = Modifier.widthIn(max = 880.dp).fillMaxWidth()) {
                    FirozaSectionCard(title = "${str(StrKey.add)} ${str(StrKey.products)}") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = newName,
                                onValueChange = { newName = it },
                                label = { Text(str(StrKey.labelName)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("product_name_input")
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = newModel,
                                    onValueChange = { newModel = it },
                                    label = { Text(str(StrKey.model)) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("product_model_input")
                                )
                                OutlinedTextField(
                                    value = newPrice,
                                    onValueChange = { newPrice = it },
                                    label = { Text(str(StrKey.sellingPrice)) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f).testTag("product_price_input")
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (newIsSmart) str(StrKey.smartphone) else str(StrKey.buttonPhone),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Switch(
                                    checked = newIsSmart,
                                    onCheckedChange = { newIsSmart = it },
                                    modifier = Modifier.testTag("product_smartphone_switch")
                                )
                            }
                            Button(
                                onClick = {
                                    val price = newPrice.toDoubleOrNull() ?: -1.0
                                    if (newName.isBlank() || price < 0) {
                                        onShowToast("Enter product name and valid selling price")
                                        return@Button
                                    }
                                    onAddProduct(newName, newModel.ifBlank { null }, price, newIsSmart)
                                    newName = ""
                                    newModel = ""
                                    newPrice = ""
                                },
                                enabled = !busy && newName.isNotBlank() && newPrice.isNotBlank(),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("add_product_btn")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(str(StrKey.add))
                            }
                        }
                    }
                }
            }
        }

        item(key = "filter_bar") {
            Column(
                modifier = Modifier.widthIn(max = 880.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text(str(StrKey.searchProduct)) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("product_search_input")
                    )
                    OutlinedButton(
                        onClick = { exportCsvLauncher.launch("firoza_products.csv") },
                        modifier = Modifier.height(52.dp).testTag("product_export_csv_btn")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = str(StrKey.export))
                    }
                    OutlinedButton(
                        onClick = { PrintAndExport.printStockReport(context, lang, businessInfo, filtered) },
                        modifier = Modifier.height(52.dp).testTag("product_print_pdf_btn")
                    ) {
                        Icon(Icons.Default.Print, contentDescription = str(StrKey.stockReport))
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = lowStockOnly,
                        onClick = { lowStockOnly = !lowStockOnly },
                        label = { Text(str(StrKey.lowStockOnly)) },
                        modifier = Modifier.testTag("product_low_stock_chip")
                    )
                    if (user.isAdmin) {
                        OutlinedButton(
                            onClick = onNavigateToStockIssue,
                            modifier = Modifier.testTag("product_goto_issue_btn")
                        ) {
                            Icon(Icons.Default.LocalShipping, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(str(StrKey.stockIssue))
                        }
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item(key = "empty") {
                Box(modifier = Modifier.widthIn(max = 880.dp).fillMaxWidth()) {
                    EmptyStateBanner(message = str(StrKey.noData))
                }
            }
        } else {
            items(filtered, key = { it.id }) { p ->
                val isLow = p.lowStockThreshold > 0 && p.stockQty < p.lowStockThreshold
                Card(
                    modifier = Modifier
                        .widthIn(max = 880.dp)
                        .fillMaxWidth()
                        .animateContentSize(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isLow) MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                    )
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = p.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                val sub = listOfNotNull(
                                    p.model,
                                    if (p.isSmartphone) str(StrKey.smartphone) else str(StrKey.buttonPhone)
                                ).joinToString(" • ")
                                Text(
                                    text = sub,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(
                                text = "${str(StrKey.stock)}: ${p.stockQty}",
                                containerColor = if (isLow) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
                                contentColor = if (isLow) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${str(StrKey.sellingPrice)}: ${Formatters.money(p.sellingPrice)}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (p.costPrice != null) "${str(StrKey.latestPurchaseCost)}: ${Formatters.money(p.costPrice)}"
                                else str(StrKey.unknownCost),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (p.costPrice != null) MaterialTheme.colorScheme.onSurfaceVariant else semantic.warning
                            )
                        }

                        if (user.isAdmin) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = { thresholdTarget = p },
                                    modifier = Modifier.testTag("product_threshold_btn_${p.id}")
                                ) {
                                    Text(
                                        if (p.lowStockThreshold > 0) "${str(StrKey.stockThreshold)}: ${p.lowStockThreshold}"
                                        else str(StrKey.thresholdUnset)
                                    )
                                }
                                RecordActionsInline(
                                    canEdit = true,
                                    canDelete = true,
                                    onEditClick = { editTarget = p },
                                    onDeleteClick = { deleteTarget = p },
                                    tagPrefix = "product_${p.id}"
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { receiveTarget = p },
                                    modifier = Modifier.weight(1f).testTag("product_receive_btn_${p.id}")
                                ) {
                                    Icon(Icons.Default.Inventory, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(str(StrKey.receiveStock))
                                }
                                OutlinedButton(
                                    onClick = { historyTarget = p },
                                    modifier = Modifier.weight(1f).testTag("product_history_btn_${p.id}")
                                ) {
                                    Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(str(StrKey.receiptHistory))
                                }
                            }
                        }
                    }
                }
            }
        }
        item(key = "bottom_spacer") {
            Spacer(Modifier.height(12.dp))
        }
    }

    receiveTarget?.let { p ->
        ReceiveStockDialog(
            product = p,
            onValidateImei = onValidateImei,
            onDismiss = { receiveTarget = null },
            onSubmit = { imeis, qty, supplier, purRef, batchRef, cost, date, note ->
                onReceiveStock(p.id, imeis, qty, supplier, purRef, batchRef, cost, date, note)
                receiveTarget = null
            }
        )
    }

    historyTarget?.let { p ->
        ReceiptHistoryDialog(
            product = p,
            canDelete = user.isAdmin,
            busy = busy,
            onLoadReceipts = onLoadReceipts,
            onDeleteReceipt = { receipt, reason ->
                onManageRecord("stock_receipts", receipt.id, "delete", null, reason)
            },
            onDismiss = { historyTarget = null }
        )
    }

    thresholdTarget?.let { p ->
        var thText by remember(p.id) { mutableStateOf(p.lowStockThreshold.toString()) }
        var thErr by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { thresholdTarget = null },
            title = { Text("${str(StrKey.stockThreshold)} · ${p.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = thText,
                        onValueChange = { thText = it.filter { ch -> ch.isDigit() }; thErr = null },
                        label = { Text(str(StrKey.stockThreshold)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (thErr != null) {
                        Text(thErr!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val v = thText.toIntOrNull()
                    if (v == null || v < 0) {
                        thErr = "Non-negative whole number required"
                    } else {
                        onUpdateThreshold(p.id, v)
                        thresholdTarget = null
                    }
                }) { Text(str(StrKey.save)) }
            },
            dismissButton = {
                TextButton(onClick = { thresholdTarget = null }) { Text(str(StrKey.cancel)) }
            }
        )
    }

    editTarget?.let { p ->
        RecordActionDialog(
            isDelete = false,
            editKind = RecordEditKind.PRODUCT,
            initialTitle = p.name,
            initialField1 = p.name,
            initialField2 = p.model ?: "",
            initialField3 = p.sellingPrice.toString(),
            onDismiss = { editTarget = null },
            onConfirmEdit = { values, reason ->
                onManageRecord("products", p.id, "update", values, reason)
                editTarget = null
            },
            onConfirmDelete = {}
        )
    }

    deleteTarget?.let { p ->
        RecordActionDialog(
            isDelete = true,
            editKind = null,
            initialTitle = p.name,
            onDismiss = { deleteTarget = null },
            onConfirmEdit = { _, _ -> },
            onConfirmDelete = { reason ->
                onManageRecord("products", p.id, "delete", null, reason)
                deleteTarget = null
            }
        )
    }
}

@Composable
private fun ReceiveStockDialog(
    product: ProductStockRow,
    onValidateImei: suspend (imei: String, mode: String, salesmanId: String) -> ImeiCheckResult,
    onDismiss: () -> Unit,
    onSubmit: (
        imeis: List<String>,
        qty: Int,
        supplier: String,
        purchaseRef: String,
        batchRef: String?,
        unitCost: Double,
        receivedOn: String,
        note: String?
    ) -> Unit
) {
    var supplier by remember { mutableStateOf("") }
    var purchaseRef by remember { mutableStateOf("") }
    var batchRef by remember { mutableStateOf("") }
    var unitCost by remember { mutableStateOf("") }
    var receivedOn by remember { mutableStateOf(Formatters.todayIsoDhaka()) }
    var note by remember { mutableStateOf("") }
    var qtyText by remember { mutableStateOf("1") }
    var imeiLines by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    val invalidReceiptMsg = str(StrKey.invalidReceipt)
    val dupImeiMsg = str(StrKey.duplicateImei)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${str(StrKey.receiveStock)} · ${product.name}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = supplier,
                    onValueChange = { supplier = it; err = null },
                    label = { Text(str(StrKey.supplier)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("receive_supplier_input")
                )
                OutlinedTextField(
                    value = purchaseRef,
                    onValueChange = { purchaseRef = it; err = null },
                    label = { Text(str(StrKey.purchaseReference)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("receive_pur_ref_input")
                )
                OutlinedTextField(
                    value = batchRef,
                    onValueChange = { batchRef = it },
                    label = { Text(str(StrKey.batchReference)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = unitCost,
                        onValueChange = { unitCost = it; err = null },
                        label = { Text(str(StrKey.unitCost)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f).testTag("receive_cost_input")
                    )
                    DateInputField(
                        value = receivedOn,
                        onValueChange = { receivedOn = it; err = null },
                        label = str(StrKey.receivedOn),
                        allowClear = false,
                        modifier = Modifier.weight(1f).testTag("receive_date_input")
                    )
                }
                if (product.isSmartphone) {
                    val currentImeis = remember(imeiLines) {
                        imeiLines.lines().map { Formatters.extractImei(it) }.filter { it.isNotEmpty() }.toSet()
                    }
                    ImeiScannerPanel(
                        mode = "receive",
                        salesmanId = "",
                        alreadyInCart = currentImeis,
                        onValidateImei = onValidateImei,
                        onAccepted = { imei, _, _, _ ->
                            val clean = Formatters.extractImei(imei)
                            if (clean.isNotEmpty() && clean !in currentImeis) {
                                imeiLines = if (imeiLines.isBlank()) clean else "${imeiLines.trimEnd()}\n$clean"
                                err = null
                            }
                        }
                    )
                    OutlinedTextField(
                        value = imeiLines,
                        onValueChange = { imeiLines = it; err = null },
                        label = { Text(str(StrKey.imeiList)) },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth().testTag("receive_imei_list_input")
                    )
                } else {
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it.filter { ch -> ch.isDigit() }; err = null },
                        label = { Text(str(StrKey.quantity)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().testTag("receive_qty_input")
                    )
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(str(StrKey.note)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (err != null) {
                    Text(err!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cost = unitCost.toDoubleOrNull()
                    if (supplier.isBlank() || purchaseRef.isBlank() || cost == null || cost < 0 || Formatters.parseLocalDateStartMillis(receivedOn) == null) {
                        err = invalidReceiptMsg
                        return@Button
                    }
                    if (product.isSmartphone) {
                        val list = imeiLines.lines()
                            .map { Formatters.extractImei(it) }
                            .filter { it.isNotEmpty() }
                        if (list.isEmpty()) {
                            err = invalidReceiptMsg
                            return@Button
                        }
                        if (list.toSet().size != list.size) {
                            err = dupImeiMsg
                            return@Button
                        }
                        val bad = list.firstOrNull { !Formatters.isValidImeiFormat(it) }
                        if (bad != null) {
                            err = "Invalid Luhn IMEI: $bad"
                            return@Button
                        }
                        onSubmit(list, list.size, supplier, purchaseRef, batchRef.ifBlank { null }, cost, receivedOn, note.ifBlank { null })
                    } else {
                        val qty = qtyText.toIntOrNull() ?: 0
                        if (qty <= 0) {
                            err = invalidReceiptMsg
                            return@Button
                        }
                        onSubmit(emptyList(), qty, supplier, purchaseRef, batchRef.ifBlank { null }, cost, receivedOn, note.ifBlank { null })
                    }
                },
                modifier = Modifier.testTag("receive_confirm_btn")
            ) {
                Text(str(StrKey.confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(str(StrKey.cancel)) }
        }
    )
}

@Composable
private fun ReceiptHistoryDialog(
    product: ProductStockRow,
    canDelete: Boolean,
    busy: Boolean,
    onLoadReceipts: suspend (String) -> List<StockReceiptEntity>,
    onDeleteReceipt: (StockReceiptEntity, String) -> Unit,
    onDismiss: () -> Unit
) {
    var receipts by remember(product.id) { mutableStateOf<List<StockReceiptEntity>?>(null) }
    var deleteTarget by remember { mutableStateOf<StockReceiptEntity?>(null) }

    LaunchedEffect(product.id, busy) {
        if (!busy) {
            receipts = onLoadReceipts(product.id)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${str(StrKey.receiptHistory)} · ${product.name}") },
        text = {
            val list = receipts
            if (list == null) {
                Text(str(StrKey.loading))
            } else if (list.isEmpty()) {
                Text(str(StrKey.noReceipts))
            } else {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    list.forEachIndexed { idx, r ->
                        if (idx > 0) HorizontalDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${r.supplier} · ${r.receivedOn}", fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${str(StrKey.quantityReceived)}: ${r.quantityReceived} | ${str(StrKey.quantityRemaining)}: ${r.quantityRemaining} | ${str(StrKey.unitCost)}: ${Formatters.money(r.unitCost)}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                if (!r.purchaseReference.isNullOrBlank()) {
                                    Text("Ref: ${r.purchaseReference}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if (canDelete && r.quantityRemaining == r.quantityReceived) {
                                IconButton(
                                    onClick = { deleteTarget = r },
                                    modifier = Modifier.testTag("receipt_delete_btn_${r.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = str(StrKey.remove),
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(str(StrKey.cancel)) }
        }
    )

    deleteTarget?.let { target ->
        RecordActionDialog(
            isDelete = true,
            editKind = null,
            initialTitle = "${target.supplier} · ${target.receivedOn}",
            onDismiss = { deleteTarget = null },
            onConfirmEdit = { _, _ -> },
            onConfirmDelete = { reason ->
                onDeleteReceipt(target, reason)
                deleteTarget = null
            }
        )
    }
}
