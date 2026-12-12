package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import com.example.data.local.ImeiUnitEntity
import com.example.data.local.UserEntity
import com.example.domain.BusinessInfo
import com.example.domain.CartLine
import com.example.domain.CurrentUser
import com.example.domain.ImeiCheckResult
import com.example.domain.ProductStockRow
import com.example.domain.ReceiptItemLine
import com.example.domain.RetailerBalanceRow
import com.example.domain.SalesmanSummaryData
import com.example.i18n.LocalAppLang
import com.example.i18n.StrKey
import com.example.i18n.str
import com.example.ui.components.CartBuilder
import com.example.ui.components.EmptyStateBanner
import com.example.ui.components.FirozaSectionCard
import com.example.ui.components.PermissionDisabledBanner
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalSemanticColors
import com.example.util.Formatters
import com.example.util.PrintAndExport
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

private data class CompletedSaleReceipt(
    val saleId: String,
    val retailerId: String,
    val retailerName: String,
    val retailerPhone: String?,
    val salesmanName: String,
    val total: Double,
    val paid: Double,
    val createdAt: Long
)

@Composable
fun SalesScreen(
    user: CurrentUser,
    businessInfo: BusinessInfo,
    retailers: List<RetailerBalanceRow>,
    users: List<UserEntity>,
    products: List<ProductStockRow>,
    imeis: List<ImeiUnitEntity> = emptyList(),
    busy: Boolean,
    initialRetailerId: String? = null,
    initialSalesmanId: String? = null,
    autoStartScan: Boolean = false,
    focusNonce: Int = 0,
    observeSummary: (String) -> Flow<SalesmanSummaryData>,
    onValidateImei: suspend (imei: String, mode: String, salesmanId: String) -> ImeiCheckResult,
    onLoadSaleItems: suspend (String) -> List<ReceiptItemLine>,
    onConfirmSale: (retailerId: String, salesmanId: String?, cart: List<CartLine>, paid: Double, onCreated: (String) -> Unit) -> Unit,
    onNavigateToStockIssue: (String) -> Unit = {},
    onNavigateToRetailers: (retailerId: String?, dueOnly: Boolean) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val lang = LocalAppLang.current
    val semantic = LocalSemanticColors.current
    val scope = rememberCoroutineScope()

    val activeSalesmen = remember(users) { users.filter { it.role == "salesman" && it.active } }

    var retailerSearch by remember { mutableStateOf("") }
    val filteredRetailers = remember(retailers, retailerSearch) {
        val q = retailerSearch.trim().lowercase()
        if (q.isEmpty()) retailers
        else retailers.filter {
            it.name.lowercase().contains(q) ||
                (it.phone?.lowercase()?.contains(q) == true) ||
                (it.address?.lowercase()?.contains(q) == true)
        }
    }

    var selectedRetailerId by remember(retailers) {
        mutableStateOf(
            initialRetailerId?.takeIf { rid -> retailers.any { it.id == rid } }
                ?: retailers.firstOrNull()?.id
                ?: ""
        )
    }
    val selectedRetailer = retailers.find { it.id == selectedRetailerId }
        ?: filteredRetailers.firstOrNull()
        ?: retailers.firstOrNull()

    var selectedSalesmanId by remember(user.id, activeSalesmen) {
        mutableStateOf(
            if (user.isAdmin) {
                initialSalesmanId?.takeIf { sid -> activeSalesmen.any { it.id == sid } }
                    ?: selectedRetailer?.salesmanId?.takeIf { sid -> activeSalesmen.any { it.id == sid } }
                    ?: activeSalesmen.firstOrNull()?.id
                    ?: user.id
            } else user.id
        )
    }

    LaunchedEffect(focusNonce, initialRetailerId, initialSalesmanId) {
        if (focusNonce > 0) {
            if (initialRetailerId != null && retailers.any { it.id == initialRetailerId }) {
                selectedRetailerId = initialRetailerId
                val ret = retailers.find { it.id == initialRetailerId }
                if (user.isAdmin && ret != null && activeSalesmen.any { it.id == ret.salesmanId }) {
                    selectedSalesmanId = ret.salesmanId
                }
            }
            if (user.isAdmin && initialSalesmanId != null && activeSalesmen.any { it.id == initialSalesmanId }) {
                selectedSalesmanId = initialSalesmanId
            }
        }
    }
    var salesmanDropdownOpen by remember { mutableStateOf(false) }
    var dropdownOpen by remember { mutableStateOf(false) }

    val effectiveSalesmanId = if (user.isAdmin) selectedSalesmanId else user.id
    val effectiveSalesmanName = if (user.isAdmin) {
        activeSalesmen.find { it.id == effectiveSalesmanId }?.fullName ?: user.fullName
    } else user.fullName

    val actorSummary by remember(effectiveSalesmanId) {
        observeSummary(effectiveSalesmanId)
    }.collectAsState(initial = null)

    var cart by remember(effectiveSalesmanId) { mutableStateOf<List<CartLine>>(emptyList()) }
    var paidText by remember { mutableStateOf("0") }
    var lastReceipt by remember { mutableStateOf<CompletedSaleReceipt?>(null) }

    val heldQtyByProduct = remember(actorSummary) {
        actorSummary?.products?.associate { it.productId to it.hand } ?: emptyMap()
    }
    val heldImeisByProduct = remember(imeis, effectiveSalesmanId) {
        imeis.filter { it.status == "with_salesman" && it.salesmanId == effectiveSalesmanId }
            .groupBy({ it.productId }, { it.imei })
    }
    val onlyHeldIds = remember(heldQtyByProduct) {
        heldQtyByProduct.filterValues { it > 0 }.keys
    }

    val cartTotal = remember(cart) { cart.sumOf { it.qty * it.unitPrice } }
    val paidAmount = paidText.toDoubleOrNull() ?: 0.0
    val dueAmount = (cartTotal - paidAmount).coerceAtLeast(0.0)
    val canSell = user.isAdmin || user.permissions.sales

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 840.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!canSell) {
                PermissionDisabledBanner(modifier = Modifier.testTag("sales_permission_disabled_banner"))
            }

            lastReceipt?.let { rec ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = semantic.successContainer),
                    border = BorderStroke(1.dp, semantic.success)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = semantic.success)
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(str(StrKey.done), fontWeight = FontWeight.Bold, color = semantic.success)
                                    Text(
                                        "${rec.retailerName} · ${Formatters.money(rec.total)}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    scope.launch {
                                        val items = onLoadSaleItems(rec.saleId)
                                        PrintAndExport.printSaleInvoice(
                                            context = context,
                                            lang = lang,
                                            business = businessInfo,
                                            invoiceId = rec.saleId,
                                            dateMillis = rec.createdAt,
                                            retailerName = rec.retailerName,
                                            retailerPhone = rec.retailerPhone,
                                            salesmanName = rec.salesmanName,
                                            items = items,
                                            total = rec.total,
                                            paid = rec.paid
                                        )
                                    }
                                },
                                modifier = Modifier.testTag("sale_print_receipt_btn")
                            ) {
                                Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(str(StrKey.printReceipt))
                            }
                        }
                        OutlinedButton(
                            onClick = { onNavigateToRetailers(rec.retailerId, false) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Storefront, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("${str(StrKey.ledger)} · ${rec.retailerName}")
                        }
                    }
                }
            }

            if (retailers.isEmpty()) {
                EmptyStateBanner(message = str(StrKey.noData))
                return@Column
            }

            if (user.isAdmin && activeSalesmen.isNotEmpty()) {
                FirozaSectionCard(title = str(StrKey.selectSalesman)) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { salesmanDropdownOpen = true },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sale_salesman_dropdown")
                        ) {
                            Text(effectiveSalesmanName, modifier = Modifier.weight(1f))
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                        }
                        DropdownMenu(expanded = salesmanDropdownOpen, onDismissRequest = { salesmanDropdownOpen = false }) {
                            activeSalesmen.forEach { s ->
                                DropdownMenuItem(
                                    text = { Text("${s.fullName}${s.phone?.let { " ($it)" } ?: ""}") },
                                    onClick = {
                                        if (selectedSalesmanId != s.id) {
                                            selectedSalesmanId = s.id
                                            cart = emptyList()
                                        }
                                        salesmanDropdownOpen = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            FirozaSectionCard(title = str(StrKey.selectRetailer)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = retailerSearch,
                        onValueChange = { retailerSearch = it },
                        placeholder = { Text(str(StrKey.searchNamePhone)) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("sale_retailer_search_input")
                    )
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { dropdownOpen = true },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sale_retailer_dropdown")
                        ) {
                            val label = selectedRetailer?.let {
                                "${it.name}${if (!it.phone.isNullOrBlank()) " (${it.phone})" else ""}"
                            } ?: str(StrKey.selectRetailer)
                            Text(label, modifier = Modifier.weight(1f))
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                        }
                        DropdownMenu(expanded = dropdownOpen, onDismissRequest = { dropdownOpen = false }) {
                            filteredRetailers.forEach { r ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            "${r.name}${if (r.blocked) " [${str(StrKey.blocked)}]" else ""} · ${str(StrKey.due)}: ${Formatters.money(r.due)}"
                                        )
                                    },
                                    onClick = {
                                        selectedRetailerId = r.id
                                        if (user.isAdmin && activeSalesmen.any { it.id == r.salesmanId } && selectedSalesmanId != r.salesmanId) {
                                            selectedSalesmanId = r.salesmanId
                                            cart = emptyList()
                                        }
                                        dropdownOpen = false
                                    }
                                )
                            }
                        }
                    }

                    selectedRetailer?.let { r ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${str(StrKey.due)}: ${Formatters.money(r.due)}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (r.due > 0.01) MaterialTheme.colorScheme.error else semantic.success
                            )
                            OutlinedButton(
                                onClick = { onNavigateToRetailers(r.id, false) },
                                modifier = Modifier.testTag("sale_retailer_ledger_btn")
                            ) {
                                Icon(Icons.Default.Storefront, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(str(StrKey.ledger))
                            }
                        }
                        if (r.blocked) {
                            StatusPill(
                                text = str(StrKey.blockConfirm),
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.error
                            )
                            Button(
                                onClick = { onNavigateToRetailers(r.id, false) },
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(str(StrKey.collectPayment))
                            }
                        }
                    }
                }
            }

            if (canSell && selectedRetailer != null && !selectedRetailer.blocked) {
                if (onlyHeldIds.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().animateContentSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PermissionDisabledBanner(
                            message = str(StrKey.noHeldStock),
                            modifier = Modifier.testTag("sales_no_held_stock_banner")
                        )
                        if (user.isAdmin) {
                            OutlinedButton(
                                onClick = { onNavigateToStockIssue(effectiveSalesmanId) },
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sales_goto_stock_issue_btn")
                            ) {
                                Icon(Icons.Default.LocalShipping, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(str(StrKey.stockIssue))
                            }
                        }
                    }
                } else {
                    CartBuilder(
                        mode = "sale",
                        salesmanId = effectiveSalesmanId,
                        products = products,
                        cart = cart,
                        onCartChange = { cart = it },
                        onValidateImei = onValidateImei,
                        editPrice = true,
                        onlyProductIds = onlyHeldIds,
                        heldQtyByProduct = heldQtyByProduct,
                        availableImeisByProduct = heldImeisByProduct,
                        autoStartScan = autoStartScan,
                        autoStartNonce = focusNonce
                    )

                    FirozaSectionCard {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = paidText,
                                onValueChange = { paidText = it },
                                label = { Text(str(StrKey.paid)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth().testTag("sale_paid_input")
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AssistChip(
                                    onClick = {
                                        paidText = if (cartTotal % 1.0 == 0.0) cartTotal.toLong().toString()
                                        else String.format(java.util.Locale.US, "%.2f", cartTotal)
                                    },
                                    label = { Text("${str(StrKey.quickPayAllChip)} (${Formatters.money(cartTotal)})") }
                                )
                                AssistChip(
                                    onClick = { paidText = "0" },
                                    label = { Text(str(StrKey.creditSaleChip)) }
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(str(StrKey.due), style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = Formatters.money(dueAmount),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (dueAmount > 0.01) MaterialTheme.colorScheme.error else semantic.success
                                )
                            }

                            Button(
                                onClick = {
                                    val r = selectedRetailer
                                    val totalSnap = cartTotal
                                    val paidSnap = paidAmount
                                    val smNameSnap = effectiveSalesmanName
                                    onConfirmSale(r.id, if (user.isAdmin) effectiveSalesmanId else null, cart, paidSnap) { saleId ->
                                        lastReceipt = CompletedSaleReceipt(
                                            saleId = saleId,
                                            retailerId = r.id,
                                            retailerName = r.name,
                                            retailerPhone = r.phone,
                                            salesmanName = smNameSnap,
                                            total = totalSnap,
                                            paid = paidSnap,
                                            createdAt = System.currentTimeMillis()
                                        )
                                        cart = emptyList()
                                        paidText = "0"
                                    }
                                },
                                enabled = !busy && cart.isNotEmpty() && canSell,
                                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("sale_confirm_btn")
                            ) {
                                Text(str(StrKey.confirm))
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}
