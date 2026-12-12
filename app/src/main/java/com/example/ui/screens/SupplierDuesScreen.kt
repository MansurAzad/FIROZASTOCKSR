package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.AssistChip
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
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
import com.example.data.local.SupplierPaymentEntity
import com.example.domain.BusinessInfo
import com.example.domain.CurrentUser
import com.example.domain.RecordUpdateValues
import com.example.domain.SupplierBalanceRow
import com.example.domain.SupplierLedgerEntry
import com.example.i18n.LocalAppLang
import com.example.i18n.StrKey
import com.example.i18n.str
import com.example.ui.components.DateInputField
import com.example.ui.components.EmptyStateBanner
import com.example.ui.components.FirozaButtonShape
import com.example.ui.components.FirozaCardShape
import com.example.ui.components.FirozaEntityDropdown
import com.example.ui.components.FirozaFieldShape
import com.example.ui.components.FirozaResponsivePair
import com.example.ui.components.FirozaSectionCard
import com.example.ui.components.RecordActionDialog
import com.example.ui.components.RecordActionsInline
import com.example.ui.components.RecordEditKind
import com.example.ui.components.StatCard
import com.example.ui.components.firozaFieldColors
import com.example.ui.theme.LocalSemanticColors
import com.example.util.Formatters
import com.example.util.PrintAndExport
import kotlinx.coroutines.flow.Flow

@Composable
fun SupplierDuesScreen(
    user: CurrentUser,
    businessInfo: BusinessInfo,
    busy: Boolean,
    observeBalances: (fromDate: String, toDate: String) -> Flow<List<SupplierBalanceRow>>,
    observeLedger: (supplier: String, fromDate: String, toDate: String) -> Flow<List<SupplierLedgerEntry>>,
    onPaySupplier: (supplier: String, amount: Double, note: String?, onPaid: (SupplierPaymentEntity) -> Unit) -> Unit,
    onManageRecord: (table: String, id: String, action: String, values: RecordUpdateValues?, reason: String) -> Unit,
    onNavigateToProducts: () -> Unit = {},
    onNavigateToPurchase: (String) -> Unit = { onNavigateToProducts() },
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLang.current
    val semantic = LocalSemanticColors.current

    var search by remember { mutableStateOf("") }
    var dueOnly by remember { mutableStateOf(false) }
    var fromDate by remember { mutableStateOf("") }
    var toDate by remember { mutableStateOf("") }
    var expandedSupplier by remember { mutableStateOf<String?>(null) }

    var editPayment by remember { mutableStateOf<SupplierLedgerEntry?>(null) }
    var deletePayment by remember { mutableStateOf<SupplierLedgerEntry?>(null) }

    val balances by remember(fromDate, toDate) {
        observeBalances(fromDate, toDate)
    }.collectAsState(initial = emptyList())

    val filtered = remember(balances, search, dueOnly) {
        val q = search.trim().lowercase()
        balances.filter { b ->
            val matchQ = q.isEmpty() || b.supplier.lowercase().contains(q)
            val matchDue = !dueOnly || b.due > 0.01
            matchQ && matchDue
        }
    }

    val totalPurchases = remember(filtered) { filtered.sumOf { it.purchaseTotal } }
    val totalPaid = remember(filtered) { filtered.sumOf { it.paidTotal } }
    val totalDue = remember(filtered) { filtered.sumOf { it.due } }

    val exceedsDueMsg = str(StrKey.paymentExceedsDue)

    val csvHeaders = listOf(str(StrKey.supplier), str(StrKey.purchases), str(StrKey.paidToSupplier), str(StrKey.supplierDue))
    val exportCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            val bytes = PrintAndExport.buildCsvBytes(
                headers = csvHeaders,
                rows = filtered.map {
                    listOf(it.supplier, it.purchaseTotal.toString(), it.paidTotal.toString(), it.due.toString())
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
        item(key = "kpi_header") {
            Column(
                modifier = Modifier.widthIn(max = 880.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard(label = str(StrKey.purchases), value = Formatters.money(totalPurchases), modifier = Modifier.weight(1f).fillMaxHeight())
                    StatCard(label = str(StrKey.paidToSupplier), value = Formatters.money(totalPaid), highlightColor = semantic.success, modifier = Modifier.weight(1f).fillMaxHeight())
                }
                StatCard(
                    label = str(StrKey.supplierDue),
                    value = Formatters.money(totalDue),
                    highlightColor = if (totalDue > 0.01) MaterialTheme.colorScheme.error else semantic.success,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (balances.any { it.due > 0.005 }) {
            item(key = "quick_pay_supplier") {
                val dueSuppliers = remember(balances) {
                    balances.filter { it.due > 0.005 }.sortedByDescending { it.due }
                }
                var quickSupName by remember(dueSuppliers) {
                    mutableStateOf(dueSuppliers.firstOrNull()?.supplier ?: "")
                }
                val quickSup = dueSuppliers.find { it.supplier == quickSupName } ?: dueSuppliers.firstOrNull()
                var quickPayAmt by remember(quickSup?.supplier) { mutableStateOf("") }
                var quickPayNote by remember(quickSup?.supplier) { mutableStateOf("") }

                Box(modifier = Modifier.widthIn(max = 880.dp).fillMaxWidth()) {
                    FirozaSectionCard(
                        title = str(StrKey.quickPaySupplier),
                        headerAction = quickSup?.let { qs ->
                            {
                                AssistChip(
                                    onClick = { quickPayAmt = Formatters.moneyInput(qs.due) },
                                    label = { Text("${str(StrKey.fullDueChip)} (${Formatters.money(qs.due)})") }
                                )
                            }
                        }
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            FirozaEntityDropdown(
                                label = str(StrKey.supplier),
                                selectedText = quickSup?.let {
                                    "${it.supplier} · ${str(StrKey.due)}: ${Formatters.money(it.due)}"
                                } ?: "",
                                items = dueSuppliers,
                                itemLabel = { it.supplier },
                                itemSubLabel = {
                                    "${str(StrKey.purchases)}: ${Formatters.money(it.purchaseTotal)} · ${str(StrKey.due)}: ${Formatters.money(it.due)}"
                                },
                                isSelected = { it.supplier == quickSup?.supplier },
                                searchable = dueSuppliers.size > 6,
                                searchFilter = { s, q -> s.supplier.lowercase().contains(q) },
                                leadingIcon = Icons.Default.Store,
                                onSelect = { quickSupName = it.supplier },
                                modifier = Modifier.fillMaxWidth().testTag("supplier_quick_pay_dropdown")
                            )
                            FirozaResponsivePair(
                                minTwoColumnWidth = 280.dp,
                                spacing = 8.dp,
                                first = { mod ->
                                    OutlinedTextField(
                                        value = quickPayAmt,
                                        onValueChange = { quickPayAmt = it },
                                        label = { Text(str(StrKey.amount)) },
                                        singleLine = true,
                                        shape = FirozaFieldShape,
                                        colors = firozaFieldColors(),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = mod
                                    )
                                },
                                second = { mod ->
                                    OutlinedTextField(
                                        value = quickPayNote,
                                        onValueChange = { quickPayNote = it },
                                        label = { Text(str(StrKey.note)) },
                                        singleLine = true,
                                        shape = FirozaFieldShape,
                                        colors = firozaFieldColors(),
                                        modifier = mod
                                    )
                                }
                            )
                            FirozaResponsivePair(
                                minTwoColumnWidth = 280.dp,
                                spacing = 8.dp,
                                first = { mod ->
                                    Button(
                                        onClick = {
                                            val target = quickSup ?: return@Button
                                            val amt = quickPayAmt.toDoubleOrNull() ?: 0.0
                                            if (amt <= 0) {
                                                onShowToast("Positive amount required")
                                                return@Button
                                            }
                                            if (amt > target.due + 0.005) {
                                                onShowToast(exceedsDueMsg)
                                                return@Button
                                            }
                                            onPaySupplier(target.supplier, amt, quickPayNote.ifBlank { null }) {
                                                quickPayAmt = ""
                                                quickPayNote = ""
                                            }
                                        },
                                        enabled = !busy && quickSup != null && quickPayAmt.isNotBlank(),
                                        shape = FirozaButtonShape,
                                        modifier = mod.heightIn(min = 48.dp)
                                    ) {
                                        Text(str(StrKey.paySupplier))
                                    }
                                },
                                second = { mod ->
                                    quickSup?.let { qs ->
                                        OutlinedButton(
                                            onClick = { onNavigateToPurchase(qs.supplier) },
                                            shape = FirozaButtonShape,
                                            modifier = mod.heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Default.Inventory, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(str(StrKey.receiveStock))
                                        }
                                    }
                                }
                            )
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
                        placeholder = { Text(str(StrKey.searchSupplier)) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        shape = FirozaFieldShape,
                        colors = firozaFieldColors(),
                        modifier = Modifier.weight(1f).testTag("supplier_search_input")
                    )
                    OutlinedButton(
                        onClick = { exportCsvLauncher.launch("firoza_suppliers.csv") },
                        shape = FirozaButtonShape,
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        modifier = Modifier.height(56.dp)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = str(StrKey.export))
                    }
                }

                FirozaResponsivePair(
                    minTwoColumnWidth = 300.dp,
                    spacing = 8.dp,
                    first = { mod ->
                        DateInputField(
                            value = fromDate,
                            onValueChange = { fromDate = it },
                            label = str(StrKey.dateFrom),
                            modifier = mod
                        )
                    },
                    second = { mod ->
                        DateInputField(
                            value = toDate,
                            onValueChange = { toDate = it },
                            label = str(StrKey.dateTo),
                            modifier = mod
                        )
                    }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = dueOnly,
                        onClick = { dueOnly = !dueOnly },
                        label = { Text(str(StrKey.dueOnly)) }
                    )
                    OutlinedButton(onClick = onNavigateToProducts, shape = FirozaButtonShape, modifier = Modifier.heightIn(min = 44.dp)) {
                        Icon(Icons.Default.Inventory, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(str(StrKey.receiveStock))
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item(key = "empty") {
                Box(modifier = Modifier.widthIn(max = 880.dp).fillMaxWidth()) {
                    EmptyStateBanner(message = str(StrKey.noSupplierDue))
                }
            }
        } else {
            items(filtered, key = { it.supplier }) { sup ->
                val isExpanded = expandedSupplier == sup.supplier
                var payAmt by remember(sup.supplier) { mutableStateOf("") }
                var payNote by remember(sup.supplier) { mutableStateOf("") }

                Card(
                    modifier = Modifier
                        .widthIn(max = 880.dp)
                        .fillMaxWidth(),
                    shape = FirozaCardShape,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f))
                ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(sup.supplier, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${str(StrKey.purchases)}: ${Formatters.money(sup.purchaseTotal)} | ${str(StrKey.paid)}: ${Formatters.money(sup.paidTotal)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            "${str(StrKey.periodPurchases)}: ${Formatters.money(sup.periodPurchases)} (${sup.receiptCount}) | ${str(StrKey.periodPayments)}: ${Formatters.money(sup.periodPaid)} (${sup.paymentCount})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            Formatters.money(sup.due),
                                            fontWeight = FontWeight.Bold,
                                            color = if (sup.due > 0.01) MaterialTheme.colorScheme.error else semantic.success
                                        )
                                        Text(str(StrKey.supplierDue), style = MaterialTheme.typography.labelSmall)
                                    }
                                    IconButton(onClick = { expandedSupplier = if (isExpanded) null else sup.supplier }) {
                                        Icon(
                                            imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            contentDescription = str(StrKey.ledger)
                                        )
                                    }
                                }

                                if (isExpanded) {
                                    HorizontalDivider()

                                    OutlinedButton(
                                        onClick = { onNavigateToPurchase(sup.supplier) },
                                        shape = FirozaButtonShape,
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)
                                    ) {
                                        Icon(Icons.Default.Inventory, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("${str(StrKey.quickPurchase)} (${sup.supplier})")
                                    }

                                    if (sup.due > 0.005) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(str(StrKey.paySupplier), fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleSmall)
                                            AssistChip(
                                                onClick = {
                                                    payAmt = if (sup.due % 1.0 == 0.0) sup.due.toLong().toString()
                                                    else String.format(java.util.Locale.US, "%.2f", sup.due)
                                                },
                                                label = { Text("${str(StrKey.fullDueChip)} (${Formatters.money(sup.due)})") }
                                            )
                                        }
                                        FirozaResponsivePair(
                                            minTwoColumnWidth = 280.dp,
                                            spacing = 8.dp,
                                            first = { mod ->
                                                OutlinedTextField(
                                                    value = payAmt,
                                                    onValueChange = { payAmt = it },
                                                    label = { Text(str(StrKey.amount)) },
                                                    singleLine = true,
                                                    shape = FirozaFieldShape,
                                                    colors = firozaFieldColors(),
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                    modifier = mod.testTag("supplier_pay_amt_${sup.supplier}")
                                                )
                                            },
                                            second = { mod ->
                                                OutlinedTextField(
                                                    value = payNote,
                                                    onValueChange = { payNote = it },
                                                    label = { Text(str(StrKey.note)) },
                                                    singleLine = true,
                                                    shape = FirozaFieldShape,
                                                    colors = firozaFieldColors(),
                                                    modifier = mod
                                                )
                                            }
                                        )
                                        Button(
                                            onClick = {
                                                val amt = payAmt.toDoubleOrNull() ?: 0.0
                                                if (amt <= 0) {
                                                    onShowToast("Positive amount required")
                                                    return@Button
                                                }
                                                if (amt > sup.due + 0.005) {
                                                    onShowToast(exceedsDueMsg)
                                                    return@Button
                                                }
                                                onPaySupplier(sup.supplier, amt, payNote.ifBlank { null }) {
                                                    payAmt = ""
                                                    payNote = ""
                                                }
                                            },
                                            enabled = !busy && payAmt.isNotBlank(),
                                            shape = FirozaButtonShape,
                                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("supplier_pay_btn_${sup.supplier}")
                                        ) {
                                            Text(str(StrKey.paySupplier))
                                        }
                                    }

                                    val ledger by remember(sup.supplier, fromDate, toDate) {
                                        observeLedger(sup.supplier, fromDate, toDate)
                                    }.collectAsState(initial = emptyList())

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(str(StrKey.ledger), fontWeight = FontWeight.SemiBold)
                                        OutlinedButton(
                                            onClick = {
                                                PrintAndExport.printSupplierLedger(
                                                    context, lang, businessInfo, sup, ledger
                                                )
                                            },
                                            shape = FirozaButtonShape,
                                            modifier = Modifier.heightIn(min = 42.dp).testTag("supplier_print_ledger_${sup.supplier}")
                                        ) {
                                            Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(str(StrKey.print))
                                        }
                                    }

                                    if (ledger.isEmpty()) {
                                        Text(str(StrKey.noData), style = MaterialTheme.typography.bodySmall)
                                    } else {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            ledger.forEach { entry ->
                                                Card(
                                                    shape = FirozaCardShape,
                                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                                ) {
                                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Column(modifier = Modifier.weight(1f)) {
                                                                Text(
                                                                    text = if (entry.entryType == "receipt") {
                                                                        "${entry.productName ?: str(StrKey.receiveStock)} (x${entry.quantity ?: 0})"
                                                                    } else str(StrKey.paySupplier),
                                                                    fontWeight = FontWeight.SemiBold
                                                                )
                                                                Text(
                                                                    Formatters.formatDate(entry.createdAt) +
                                                                        (entry.reference?.let { " · $it" } ?: ""),
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                                )
                                                            }
                                                            Text(Formatters.money(entry.amount), fontWeight = FontWeight.Bold)
                                                        }
                                                        if (!entry.note.isNullOrBlank()) {
                                                            Text(entry.note, style = MaterialTheme.typography.bodySmall)
                                                        }
                                                        if (entry.entryType == "payment") {
                                                            Row(
                                                                modifier = Modifier.fillMaxWidth(),
                                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                                verticalAlignment = Alignment.CenterVertically
                                                            ) {
                                                                OutlinedButton(
                                                                    onClick = {
                                                                        PrintAndExport.printPaymentVoucher(
                                                                            context, lang, businessInfo, entry.id,
                                                                            entry.createdAt, entry.supplier, user.fullName,
                                                                            entry.amount, entry.note
                                                                        )
                                                                    },
                                                                    shape = FirozaButtonShape
                                                                ) {
                                                                    Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                                                                    Spacer(Modifier.width(4.dp))
                                                                    Text(str(StrKey.paymentVoucher))
                                                                }
                                                                RecordActionsInline(
                                                                    canEdit = true,
                                                                    canDelete = true,
                                                                    onEditClick = { editPayment = entry },
                                                                    onDeleteClick = { deletePayment = entry },
                                                                    tagPrefix = "sup_pay_${entry.id}"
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
        item(key = "bottom_spacer") {
            Spacer(Modifier.height(12.dp))
        }
    }

    editPayment?.let { p ->
        RecordActionDialog(
            isDelete = false,
            editKind = RecordEditKind.AMOUNT_NOTE,
            initialTitle = Formatters.money(p.amount),
            initialField1 = p.amount.toString(),
            initialField2 = p.note ?: "",
            onDismiss = { editPayment = null },
            onConfirmEdit = { values, reason ->
                onManageRecord("supplier_payments", p.id, "update", values, reason)
                editPayment = null
            },
            onConfirmDelete = {}
        )
    }

    deletePayment?.let { p ->
        RecordActionDialog(
            isDelete = true,
            editKind = null,
            initialTitle = Formatters.money(p.amount),
            onDismiss = { deletePayment = null },
            onConfirmEdit = { _, _ -> },
            onConfirmDelete = { reason ->
                onManageRecord("supplier_payments", p.id, "delete", null, reason)
                deletePayment = null
            }
        )
    }
}
