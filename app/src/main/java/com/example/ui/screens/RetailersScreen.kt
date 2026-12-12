package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.RetailerPaymentEntity
import com.example.data.local.UserEntity
import com.example.domain.BusinessInfo
import com.example.domain.CurrentUser
import com.example.domain.ReceiptItemLine
import com.example.domain.RecordUpdateValues
import com.example.domain.RetailerBalanceRow
import com.example.domain.RetailerLedgerEntry
import com.example.i18n.LocalAppLang
import com.example.i18n.StrKey
import com.example.i18n.str
import com.example.ui.components.DateInputField
import com.example.ui.components.EmptyStateBanner
import com.example.ui.components.FirozaSectionCard
import com.example.ui.components.PermissionDisabledBanner
import com.example.ui.components.RecordActionDialog
import com.example.ui.components.RecordActionsInline
import com.example.ui.components.RecordEditKind
import com.example.ui.components.StatCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalSemanticColors
import com.example.util.Formatters
import com.example.util.PrintAndExport
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

@Composable
fun RetailersScreen(
    user: CurrentUser,
    businessInfo: BusinessInfo,
    retailers: List<RetailerBalanceRow>,
    users: List<UserEntity>,
    busy: Boolean,
    initialRetailerId: String? = null,
    initialDueOnly: Boolean = false,
    focusNonce: Int = 0,
    observeLedger: (retailerId: String, fromDate: String, toDate: String) -> Flow<List<RetailerLedgerEntry>>,
    onLoadSaleItems: suspend (String) -> List<ReceiptItemLine>,
    onAddRetailer: (name: String, phone: String?, address: String?, salesmanId: String) -> Unit,
    onCollectPayment: (retailerId: String, amount: Double, note: String?, onPaid: (RetailerPaymentEntity) -> Unit) -> Unit,
    onManageRecord: (table: String, id: String, action: String, values: RecordUpdateValues?, reason: String) -> Unit,
    onStartSale: (retailerId: String) -> Unit = {},
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLang.current
    val semantic = LocalSemanticColors.current
    val scope = rememberCoroutineScope()

    val salesmen = remember(users) { users.filter { it.role == "salesman" && it.active } }
    val userById = remember(users) { users.associateBy { it.id } }

    var search by remember { mutableStateOf("") }
    var dueOnly by remember { mutableStateOf(initialDueOnly) }
    var filterSalesmanId by remember { mutableStateOf<String?>(null) }
    var filterDropdownOpen by remember { mutableStateOf(false) }

    // Add Retailer form
    var newName by remember { mutableStateOf("") }
    var newPhone by remember { mutableStateOf("") }
    var newAddress by remember { mutableStateOf("") }
    var newSalesmanId by remember(salesmen, user) {
        mutableStateOf(if (user.isAdmin) (salesmen.firstOrNull()?.id ?: user.id) else user.id)
    }
    var newSalesmanDrop by remember { mutableStateOf(false) }

    var expandedId by remember { mutableStateOf<String?>(initialRetailerId) }

    LaunchedEffect(focusNonce, initialRetailerId, initialDueOnly) {
        if (focusNonce > 0) {
            dueOnly = initialDueOnly
            if (initialRetailerId != null) {
                expandedId = initialRetailerId
            }
        }
    }
    var editRetailer by remember { mutableStateOf<RetailerBalanceRow?>(null) }
    var deleteRetailer by remember { mutableStateOf<RetailerBalanceRow?>(null) }
    var editPayment by remember { mutableStateOf<RetailerLedgerEntry?>(null) }
    var deletePayment by remember { mutableStateOf<RetailerLedgerEntry?>(null) }
    var deleteSale by remember { mutableStateOf<RetailerLedgerEntry?>(null) }

    val filtered = remember(retailers, search, dueOnly, filterSalesmanId) {
        val q = search.trim().lowercase()
        retailers.filter { r ->
            val matchQ = q.isEmpty() || r.name.lowercase().contains(q) ||
                (r.phone?.lowercase()?.contains(q) == true) ||
                (r.address?.lowercase()?.contains(q) == true)
            val matchDue = !dueOnly || r.due > 0.01
            val matchSm = filterSalesmanId == null || r.salesmanId == filterSalesmanId
            matchQ && matchDue && matchSm
        }
    }

    val totalDue = remember(filtered) { filtered.sumOf { it.due } }

    val csvHeaders = listOf(str(StrKey.labelName), str(StrKey.phone), str(StrKey.address), str(StrKey.sales), str(StrKey.paid), str(StrKey.due))
    val exportCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            val bytes = PrintAndExport.buildCsvBytes(
                headers = csvHeaders,
                rows = filtered.map {
                    listOf(it.name, it.phone ?: "", it.address ?: "", it.salesTotal.toString(), it.paidTotal.toString(), it.due.toString())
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
        item(key = "total_due_card") {
            Box(modifier = Modifier.widthIn(max = 880.dp).fillMaxWidth()) {
                StatCard(
                    label = str(StrKey.totalDue),
                    value = Formatters.money(totalDue),
                    highlightColor = if (totalDue > 0.01) MaterialTheme.colorScheme.error else semantic.success
                )
            }
        }

        item(key = "add_retailer_card") {
            Box(modifier = Modifier.widthIn(max = 880.dp).fillMaxWidth()) {
                if (user.isAdmin || user.permissions.retailerManage) {
                    FirozaSectionCard(title = "${str(StrKey.add)} ${str(StrKey.retailers)}") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = newName,
                                onValueChange = { newName = it },
                                label = { Text(str(StrKey.labelName)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("retailer_name_input")
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = newPhone,
                                    onValueChange = { newPhone = it },
                                    label = { Text(str(StrKey.phone)) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    modifier = Modifier.weight(1f).testTag("retailer_phone_input")
                                )
                                OutlinedTextField(
                                    value = newAddress,
                                    onValueChange = { newAddress = it },
                                    label = { Text(str(StrKey.address)) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("retailer_address_input")
                                )
                            }
                            if (user.isAdmin && salesmen.isNotEmpty()) {
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = { newSalesmanDrop = true },
                                        modifier = Modifier.fillMaxWidth().height(48.dp)
                                    ) {
                                        val smName = salesmen.find { it.id == newSalesmanId }?.fullName ?: str(StrKey.selectSalesman)
                                        Text("${str(StrKey.salesmen)}: $smName", modifier = Modifier.weight(1f))
                                        Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                                    }
                                    DropdownMenu(expanded = newSalesmanDrop, onDismissRequest = { newSalesmanDrop = false }) {
                                        salesmen.forEach { s ->
                                            DropdownMenuItem(
                                                text = { Text(s.fullName) },
                                                onClick = {
                                                    newSalesmanId = s.id
                                                    newSalesmanDrop = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                            Button(
                                onClick = {
                                    onAddRetailer(newName, newPhone.ifBlank { null }, newAddress.ifBlank { null }, newSalesmanId)
                                    newName = ""
                                    newPhone = ""
                                    newAddress = ""
                                },
                                enabled = !busy && newName.isNotBlank(),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("add_retailer_btn")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(str(StrKey.add))
                            }
                        }
                    }
                } else {
                    PermissionDisabledBanner(modifier = Modifier.testTag("retailer_manage_disabled_banner"))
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
                        placeholder = { Text(str(StrKey.searchNamePhone)) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("retailer_search_input")
                    )
                    OutlinedButton(
                        onClick = { exportCsvLauncher.launch("firoza_retailers.csv") },
                        modifier = Modifier.height(52.dp).testTag("retailer_export_csv_btn")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = str(StrKey.export))
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = dueOnly,
                        onClick = { dueOnly = !dueOnly },
                        label = { Text(str(StrKey.dueOnly)) }
                    )
                    if (user.isAdmin && salesmen.isNotEmpty()) {
                        Box {
                            OutlinedButton(onClick = { filterDropdownOpen = true }) {
                                val label = filterSalesmanId?.let { userById[it]?.fullName } ?: str(StrKey.allSalesmen)
                                Text(label)
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                            }
                            DropdownMenu(expanded = filterDropdownOpen, onDismissRequest = { filterDropdownOpen = false }) {
                                DropdownMenuItem(
                                    text = { Text(str(StrKey.allSalesmen)) },
                                    onClick = { filterSalesmanId = null; filterDropdownOpen = false }
                                )
                                salesmen.forEach { s ->
                                    DropdownMenuItem(
                                        text = { Text(s.fullName) },
                                        onClick = { filterSalesmanId = s.id; filterDropdownOpen = false }
                                    )
                                }
                            }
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
            items(filtered, key = { it.id }) { r ->
                val isExpanded = expandedId == r.id
                var payAmountText by remember(r.id) { mutableStateOf("") }
                var payNoteText by remember(r.id) { mutableStateOf("") }
                var fromDate by remember(r.id) { mutableStateOf("") }
                var toDate by remember(r.id) { mutableStateOf("") }
                var page by remember(r.id) { mutableIntStateOf(0) }

                Card(
                    modifier = Modifier
                        .widthIn(max = 880.dp)
                        .fillMaxWidth()
                        .animateContentSize(
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(r.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            if (r.blocked) {
                                                StatusPill(
                                                    text = str(StrKey.blocked),
                                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                                    contentColor = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                        val sub = listOfNotNull(
                                            r.phone,
                                            r.address,
                                            userById[r.salesmanId]?.fullName
                                        ).joinToString(" • ")
                                        if (sub.isNotBlank()) {
                                            Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            Formatters.money(r.due),
                                            fontWeight = FontWeight.Bold,
                                            color = if (r.due > 0.01) MaterialTheme.colorScheme.error else semantic.success
                                        )
                                        Text(str(StrKey.due), style = MaterialTheme.typography.labelSmall)
                                    }
                                    IconButton(
                                        onClick = { expandedId = if (isExpanded) null else r.id },
                                        modifier = Modifier.testTag("retailer_expand_${r.id}")
                                    ) {
                                        Icon(
                                            imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            contentDescription = str(StrKey.ledger)
                                        )
                                    }
                                }

                                Text(
                                    "${str(StrKey.total)}: ${Formatters.money(r.salesTotal)} | ${str(StrKey.paid)}: ${Formatters.money(r.paidTotal)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                if (user.isAdmin || (user.permissions.retailerManage && r.salesmanId == user.id)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                        RecordActionsInline(
                                            canEdit = true,
                                            canDelete = true,
                                            onEditClick = { editRetailer = r },
                                            onDeleteClick = { deleteRetailer = r },
                                            tagPrefix = "retailer_${r.id}"
                                        )
                                    }
                                }

                                if (isExpanded) {
                                    HorizontalDivider()

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (!r.blocked && (user.isAdmin || user.permissions.sales)) {
                                            OutlinedButton(
                                                onClick = { onStartSale(r.id) },
                                                modifier = Modifier.weight(1f).testTag("retailer_new_sale_btn_${r.id}")
                                            ) {
                                                Icon(Icons.Default.PointOfSale, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(str(StrKey.newSale))
                                            }
                                        }
                                        if (!r.phone.isNullOrBlank()) {
                                            OutlinedButton(
                                                onClick = {
                                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${r.phone}")))
                                                }
                                            ) {
                                                Icon(Icons.Default.Call, contentDescription = str(StrKey.phone), modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(r.phone)
                                            }
                                        }
                                    }

                                    // Collect payment form (allowed even if retailer is blocked!)
                                    if (user.isAdmin || user.permissions.collectPayment) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(str(StrKey.collectPayment), fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleSmall)
                                            if (r.due > 0.005) {
                                                AssistChip(
                                                    onClick = {
                                                        payAmountText = if (r.due % 1.0 == 0.0) r.due.toLong().toString()
                                                        else String.format(java.util.Locale.US, "%.2f", r.due)
                                                    },
                                                    label = { Text("${str(StrKey.fullDueChip)} (${Formatters.money(r.due)})") }
                                                )
                                            }
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                            OutlinedTextField(
                                                value = payAmountText,
                                                onValueChange = { payAmountText = it },
                                                label = { Text(str(StrKey.amount)) },
                                                singleLine = true,
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                modifier = Modifier.weight(1f).testTag("retailer_pay_amount_${r.id}")
                                            )
                                            OutlinedTextField(
                                                value = payNoteText,
                                                onValueChange = { payNoteText = it },
                                                label = { Text(str(StrKey.note)) },
                                                singleLine = true,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        Button(
                                            onClick = {
                                                val amt = payAmountText.toDoubleOrNull() ?: 0.0
                                                if (amt <= 0) {
                                                    onShowToast("Positive amount required")
                                                    return@Button
                                                }
                                                onCollectPayment(r.id, amt, payNoteText.ifBlank { null }) {
                                                    payAmountText = ""
                                                    payNoteText = ""
                                                }
                                            },
                                            enabled = !busy && payAmountText.isNotBlank() && r.due > 0.005,
                                            modifier = Modifier.fillMaxWidth().testTag("retailer_collect_btn_${r.id}")
                                        ) {
                                            Text(str(StrKey.collectPayment))
                                        }
                                    } else {
                                        PermissionDisabledBanner(modifier = Modifier.testTag("collect_payment_disabled_banner"))
                                    }

                                    val ledger by remember(r.id, fromDate, toDate) {
                                        observeLedger(r.id, fromDate, toDate)
                                    }.collectAsState(initial = emptyList())

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(str(StrKey.ledger), fontWeight = FontWeight.SemiBold)
                                        OutlinedButton(
                                            onClick = {
                                                PrintAndExport.printRetailerLedger(
                                                    context, lang, businessInfo, r.name, r.phone,
                                                    r.salesTotal, r.paidTotal, r.due, ledger
                                                )
                                            },
                                            modifier = Modifier.testTag("retailer_print_ledger_${r.id}")
                                        ) {
                                            Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(str(StrKey.print))
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        DateInputField(
                                            value = fromDate,
                                            onValueChange = { fromDate = it; page = 0 },
                                            label = str(StrKey.dateFrom),
                                            modifier = Modifier.weight(1f)
                                        )
                                        DateInputField(
                                            value = toDate,
                                            onValueChange = { toDate = it; page = 0 },
                                            label = str(StrKey.dateTo),
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    if (ledger.isEmpty()) {
                                        Text(str(StrKey.noData), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    } else {
                                        val pageSize = 10
                                        val pageItems = ledger.drop(page * pageSize).take(pageSize)
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            pageItems.forEach { e ->
                                                Card(
                                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                                                ) {
                                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Column(modifier = Modifier.weight(1f)) {
                                                                Text(
                                                                    text = if (e.entryType == "sale") str(StrKey.sales) else str(StrKey.collectPayment),
                                                                    fontWeight = FontWeight.SemiBold,
                                                                    style = MaterialTheme.typography.bodyMedium
                                                                )
                                                                Text(
                                                                    Formatters.formatDateTime(e.createdAt),
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                                )
                                                            }
                                                            Text(
                                                                text = if (e.entryType == "sale") Formatters.money(e.total) else Formatters.money(e.amount),
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                        }
                                                        if (e.entryType == "sale") {
                                                            Text(
                                                                "${str(StrKey.paid)}: ${Formatters.money(e.paid)}",
                                                                style = MaterialTheme.typography.bodySmall
                                                            )
                                                        } else if (!e.note.isNullOrBlank()) {
                                                            Text(e.note, style = MaterialTheme.typography.bodySmall)
                                                        }
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            OutlinedButton(
                                                                onClick = {
                                                                    scope.launch {
                                                                        if (e.entryType == "sale") {
                                                                            val items = onLoadSaleItems(e.id)
                                                                            PrintAndExport.printSaleInvoice(
                                                                                context, lang, businessInfo, e.id, e.createdAt,
                                                                                r.name, r.phone, userById[r.salesmanId]?.fullName ?: "",
                                                                                items, e.total ?: 0.0, e.paid ?: 0.0
                                                                            )
                                                                        } else {
                                                                            PrintAndExport.printMoneyReceipt(
                                                                                context, lang, businessInfo, e.id, e.createdAt,
                                                                                r.name, userById[r.salesmanId]?.fullName ?: user.fullName,
                                                                                e.amount ?: 0.0, e.note
                                                                            )
                                                                        }
                                                                    }
                                                                }
                                                            ) {
                                                                Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                                                                Spacer(Modifier.width(4.dp))
                                                                Text(str(StrKey.receipt))
                                                            }
                                                            if (user.isAdmin) {
                                                                RecordActionsInline(
                                                                    canEdit = e.entryType == "payment",
                                                                    canDelete = true,
                                                                    onEditClick = { editPayment = e },
                                                                    onDeleteClick = {
                                                                        if (e.entryType == "payment") deletePayment = e
                                                                        else deleteSale = e
                                                                    },
                                                                    tagPrefix = "ret_entry_${e.id}"
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                            if (ledger.size > pageSize) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    OutlinedButton(
                                                        onClick = { if (page > 0) page-- },
                                                        enabled = page > 0
                                                    ) { Text(str(StrKey.previousPage)) }
                                                    OutlinedButton(
                                                        onClick = { if ((page + 1) * pageSize < ledger.size) page++ },
                                                        enabled = (page + 1) * pageSize < ledger.size
                                                    ) { Text(str(StrKey.nextPage)) }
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

    editRetailer?.let { r ->
        RecordActionDialog(
            isDelete = false,
            editKind = RecordEditKind.RETAILER,
            initialTitle = r.name,
            initialField1 = r.name,
            initialField2 = r.phone ?: "",
            initialField3 = r.address ?: "",
            onDismiss = { editRetailer = null },
            onConfirmEdit = { values, reason ->
                onManageRecord("retailers", r.id, "update", values, reason)
                editRetailer = null
            },
            onConfirmDelete = {}
        )
    }

    deleteRetailer?.let { r ->
        RecordActionDialog(
            isDelete = true,
            editKind = null,
            initialTitle = r.name,
            onDismiss = { deleteRetailer = null },
            onConfirmEdit = { _, _ -> },
            onConfirmDelete = { reason ->
                onManageRecord("retailers", r.id, "delete", null, reason)
                deleteRetailer = null
            }
        )
    }

    editPayment?.let { p ->
        RecordActionDialog(
            isDelete = false,
            editKind = RecordEditKind.AMOUNT_NOTE,
            initialTitle = Formatters.money(p.amount),
            initialField1 = p.amount?.toString() ?: "",
            initialField2 = p.note ?: "",
            onDismiss = { editPayment = null },
            onConfirmEdit = { values, reason ->
                onManageRecord("retailer_payments", p.id, "update", values, reason)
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
                onManageRecord("retailer_payments", p.id, "delete", null, reason)
                deletePayment = null
            }
        )
    }

    deleteSale?.let { s ->
        RecordActionDialog(
            isDelete = true,
            editKind = null,
            initialTitle = "${str(StrKey.saleInvoice)} (${Formatters.money(s.total)})",
            onDismiss = { deleteSale = null },
            onConfirmEdit = { _, _ -> },
            onConfirmDelete = { reason ->
                onManageRecord("sales", s.id, "delete", null, reason)
                deleteSale = null
            }
        )
    }
}
