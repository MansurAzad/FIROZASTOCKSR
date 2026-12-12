package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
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
import androidx.compose.ui.unit.dp
import com.example.data.local.UserEntity
import com.example.domain.CartLine
import com.example.domain.ImeiCheckResult
import com.example.domain.ProductStockRow
import com.example.i18n.StrKey
import com.example.i18n.str
import com.example.ui.components.CartBuilder
import com.example.ui.components.EmptyStateBanner
import com.example.ui.components.FirozaSectionCard

@Composable
fun StockIssueScreen(
    users: List<UserEntity>,
    products: List<ProductStockRow>,
    busy: Boolean,
    initialSalesmanId: String? = null,
    autoStartScan: Boolean = false,
    focusNonce: Int = 0,
    onValidateImei: suspend (imei: String, mode: String, salesmanId: String) -> ImeiCheckResult,
    onConfirmIssue: (salesmanId: String, cart: List<CartLine>, onSuccess: () -> Unit) -> Unit
) {
    val activeSalesmen = remember(users) {
        users.filter { it.role == "salesman" && it.active }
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
    var dropdownOpen by remember { mutableStateOf(false) }
    var cart by remember { mutableStateOf<List<CartLine>>(emptyList()) }

    val selectedSalesman = activeSalesmen.find { it.id == selectedSalesmanId }
        ?: activeSalesmen.firstOrNull()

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

            FirozaSectionCard(title = str(StrKey.selectSalesman)) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { dropdownOpen = true },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("issue_salesman_dropdown")
                    ) {
                        val label = selectedSalesman?.let {
                            "${it.fullName}${if (!it.phone.isNullOrBlank()) " (${it.phone})" else ""}"
                        } ?: str(StrKey.selectSalesman)
                        Text(label, modifier = Modifier.weight(1f))
                        Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                    }
                    DropdownMenu(expanded = dropdownOpen, onDismissRequest = { dropdownOpen = false }) {
                        activeSalesmen.forEach { s ->
                            DropdownMenuItem(
                                text = { Text("${s.fullName}${if (!s.phone.isNullOrBlank()) " (${s.phone})" else ""}") },
                                onClick = {
                                    selectedSalesmanId = s.id
                                    dropdownOpen = false
                                }
                            )
                        }
                    }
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
                    autoStartScan = autoStartScan,
                    autoStartNonce = focusNonce
                )

                Button(
                    onClick = {
                        onConfirmIssue(selectedSalesman.id, cart) {
                            cart = emptyList()
                        }
                    },
                    enabled = !busy && cart.isNotEmpty(),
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
