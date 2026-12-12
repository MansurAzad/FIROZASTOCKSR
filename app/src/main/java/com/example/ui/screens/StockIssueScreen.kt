package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ImeiUnitEntity
import com.example.data.local.UserEntity
import com.example.domain.CartLine
import com.example.domain.ImeiCheckResult
import com.example.domain.ProductStockRow
import com.example.i18n.StrKey
import com.example.i18n.str
import com.example.ui.components.CartBuilder
import com.example.ui.components.EmptyStateBanner
import com.example.ui.components.FirozaButtonShape
import com.example.ui.components.FirozaCardShape
import com.example.ui.components.FirozaEntityDropdown
import com.example.ui.components.FirozaSectionCard
import com.example.ui.theme.LocalSemanticColors

private data class CompletedIssueBanner(
    val salesmanId: String,
    val salesmanName: String,
    val totalQty: Int
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StockIssueScreen(
    users: List<UserEntity>,
    products: List<ProductStockRow>,
    imeis: List<ImeiUnitEntity> = emptyList(),
    busy: Boolean,
    initialSalesmanId: String? = null,
    autoStartScan: Boolean = false,
    focusNonce: Int = 0,
    onValidateImei: suspend (imei: String, mode: String, salesmanId: String) -> ImeiCheckResult,
    onConfirmIssue: (salesmanId: String, cart: List<CartLine>, onSuccess: () -> Unit) -> Unit,
    onNavigateToProducts: () -> Unit = {},
    onNavigateToSales: (String) -> Unit = {},
    onNavigateToSettlement: (String) -> Unit = {}
) {
    val semantic = LocalSemanticColors.current
    val activeSalesmen = remember(users) {
        users.filter { it.role == "salesman" && it.active }
    }
    val warehouseImeisByProduct = remember(imeis) {
        imeis.filter { it.status == "in_stock" }.groupBy({ it.productId }, { it.imei })
    }
    var selectedSalesmanId by remember(activeSalesmen) {
        mutableStateOf(
            initialSalesmanId?.takeIf { sid -> activeSalesmen.any { it.id == sid } }
                ?: activeSalesmen.firstOrNull()?.id
                ?: ""
        )
    }
    LaunchedEffect(focusNonce, initialSalesmanId) {
        if (focusNonce > 0 && initialSalesmanId != null && activeSalesmen.any { it.id == initialSalesmanId }) {
            selectedSalesmanId = initialSalesmanId
        }
    }
    var cart by remember { mutableStateOf<List<CartLine>>(emptyList()) }
    var lastIssued by remember { mutableStateOf<CompletedIssueBanner?>(null) }

    val selectedSalesman = activeSalesmen.find { it.id == selectedSalesmanId }
        ?: activeSalesmen.firstOrNull()
    val hasWarehouseStock = remember(products, imeis) {
        products.any { it.stockQty > 0 } || imeis.any { it.status == "in_stock" }
    }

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
            if (activeSalesmen.isEmpty()) {
                EmptyStateBanner(message = str(StrKey.noData))
                return@Column
            }

            lastIssued?.let { issued ->
                Card(
                    shape = FirozaCardShape,
                    colors = CardDefaults.cardColors(containerColor = semantic.successContainer),
                    border = BorderStroke(1.dp, semantic.success)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = semantic.success)
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(str(StrKey.done), fontWeight = FontWeight.Bold, color = semantic.success)
                                Text(
                                    "${issued.salesmanName} · ${issued.totalQty} ${str(StrKey.items)}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = { onNavigateToSales(issued.salesmanId) }, shape = FirozaButtonShape, modifier = Modifier.heightIn(min = 44.dp)) {
                                Icon(Icons.Default.PointOfSale, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(str(StrKey.newSale))
                            }
                            OutlinedButton(onClick = { onNavigateToSettlement(issued.salesmanId) }, shape = FirozaButtonShape, modifier = Modifier.heightIn(min = 44.dp)) {
                                Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(str(StrKey.settlement))
                            }
                        }
                    }
                }
            }

            FirozaSectionCard(
                title = str(StrKey.selectSalesman),
                headerAction = {
                    OutlinedButton(onClick = onNavigateToProducts, shape = FirozaButtonShape, modifier = Modifier.heightIn(min = 44.dp)) {
                        Icon(Icons.Default.Inventory, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(str(StrKey.receiveStock))
                    }
                }
            ) {
                FirozaEntityDropdown(
                    label = str(StrKey.salesman),
                    selectedText = selectedSalesman?.let {
                        "${it.fullName}${if (!it.phone.isNullOrBlank()) " (${it.phone})" else ""}"
                    } ?: "",
                    items = activeSalesmen,
                    itemLabel = { it.fullName },
                    itemSubLabel = { it.phone },
                    isSelected = { it.id == selectedSalesmanId },
                    searchable = activeSalesmen.size > 5,
                    searchFilter = { s, q ->
                        s.fullName.lowercase().contains(q) || (s.phone?.lowercase()?.contains(q) == true)
                    },
                    leadingIcon = Icons.Default.Person,
                    onSelect = { selectedSalesmanId = it.id },
                    modifier = Modifier.fillMaxWidth().testTag("issue_salesman_dropdown")
                )
            }

            if (!hasWarehouseStock) {
                EmptyStateBanner(message = str(StrKey.noData))
                OutlinedButton(
                    onClick = onNavigateToProducts,
                    shape = FirozaButtonShape,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Default.Inventory, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(str(StrKey.receiveStock))
                }
            }

            if (selectedSalesman != null) {
                CartBuilder(
                    mode = "issue",
                    salesmanId = selectedSalesman.id,
                    products = products,
                    cart = cart,
                    onCartChange = { cart = it },
                    onValidateImei = onValidateImei,
                    editPrice = false,
                    availableImeisByProduct = warehouseImeisByProduct,
                    autoStartScan = autoStartScan,
                    autoStartNonce = focusNonce
                )

                Button(
                    onClick = {
                        val smSnap = selectedSalesman
                        val qtySnap = cart.sumOf { it.qty }
                        onConfirmIssue(smSnap.id, cart) {
                            lastIssued = CompletedIssueBanner(smSnap.id, smSnap.fullName, qtySnap)
                            cart = emptyList()
                        }
                    },
                    enabled = !busy && cart.isNotEmpty(),
                    shape = FirozaButtonShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("issue_confirm_btn")
                ) {
                    Text(str(StrKey.confirm))
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

