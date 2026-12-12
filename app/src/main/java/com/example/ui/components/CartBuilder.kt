package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.CartLine
import com.example.domain.ImeiCheckResult
import com.example.domain.ProductStockRow
import com.example.i18n.StrKey
import com.example.i18n.str
import com.example.util.Formatters

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CartBuilder(
    mode: String, // "issue" | "sale" | "return"
    salesmanId: String,
    products: List<ProductStockRow>,
    cart: List<CartLine>,
    onCartChange: (List<CartLine>) -> Unit,
    onValidateImei: suspend (imei: String, mode: String, salesmanId: String) -> ImeiCheckResult,
    editPrice: Boolean = false,
    onlyProductIds: Set<String>? = null,
    heldQtyByProduct: Map<String, Int>? = null,
    autoStartScan: Boolean = false,
    autoStartNonce: Int = 0
) {
    val alreadyImeis = remember(cart) { cart.flatMap { it.imeis }.toSet() }
    val buttonProducts = remember(products, onlyProductIds) {
        products.filter { !it.isSmartphone && (onlyProductIds == null || it.id in onlyProductIds) }
    }
    var selectedButtonProductId by remember(buttonProducts) {
        mutableStateOf(buttonProducts.firstOrNull()?.id ?: "")
    }
    var buttonDropdownExpanded by remember { mutableStateOf(false) }
    var buttonQtyText by remember { mutableStateOf("1") }

    val selectedButtonProduct = buttonProducts.find { it.id == selectedButtonProductId }
        ?: buttonProducts.firstOrNull()

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Smartphone IMEI section
        FirozaSectionCard(title = str(StrKey.smartphone)) {
            ImeiScannerPanel(
                mode = mode,
                salesmanId = salesmanId,
                alreadyInCart = alreadyImeis,
                onValidateImei = onValidateImei,
                autoStartScan = autoStartScan,
                autoStartNonce = autoStartNonce,
                onAccepted = { imei, productId, productName, sellingPrice ->
                    val existing = cart.find { it.productId == productId && it.isSmart }
                    val updated = if (existing != null) {
                        cart.map {
                            if (it.productId == productId && it.isSmart) {
                                val nextImeis = it.imeis + imei
                                it.copy(imeis = nextImeis, qty = nextImeis.size)
                            } else it
                        }
                    } else {
                        cart + CartLine(
                            productId = productId,
                            name = productName,
                            isSmart = true,
                            qty = 1,
                            unitPrice = sellingPrice,
                            imeis = listOf(imei)
                        )
                    }
                    onCartChange(updated)
                }
            )
        }

        // Button-phone quick add section
        if (buttonProducts.isNotEmpty()) {
            FirozaSectionCard(title = str(StrKey.buttonPhone)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { buttonDropdownExpanded = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("cart_button_product_dropdown")
                        ) {
                            val label = selectedButtonProduct?.let { p ->
                                val avail = heldQtyByProduct?.get(p.id) ?: p.stockQty
                                "${p.name}${if (!p.model.isNullOrBlank()) " (${p.model})" else ""} · ${str(StrKey.stock)}: $avail"
                            } ?: str(StrKey.selectProduct)
                            Text(label, modifier = Modifier.weight(1f))
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                        }
                        DropdownMenu(
                            expanded = buttonDropdownExpanded,
                            onDismissRequest = { buttonDropdownExpanded = false }
                        ) {
                            buttonProducts.forEach { p ->
                                val avail = heldQtyByProduct?.get(p.id) ?: p.stockQty
                                DropdownMenuItem(
                                    text = {
                                        Text("${p.name}${if (!p.model.isNullOrBlank()) " (${p.model})" else ""} · $avail · ${Formatters.money(p.sellingPrice)}")
                                    },
                                    onClick = {
                                        selectedButtonProductId = p.id
                                        buttonDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = buttonQtyText,
                            onValueChange = { buttonQtyText = it.filter { ch -> ch.isDigit() } },
                            label = { Text(str(StrKey.qty)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("cart_button_qty_input")
                        )
                        Button(
                            onClick = {
                                val p = selectedButtonProduct ?: return@Button
                                val qty = buttonQtyText.toIntOrNull() ?: 0
                                if (qty <= 0) return@Button
                                val existing = cart.find { it.productId == p.id && !it.isSmart }
                                val updated = if (existing != null) {
                                    cart.map {
                                        if (it.productId == p.id && !it.isSmart) {
                                            it.copy(qty = it.qty + qty)
                                        } else it
                                    }
                                } else {
                                    cart + CartLine(
                                        productId = p.id,
                                        name = p.name,
                                        isSmart = false,
                                        qty = qty,
                                        unitPrice = p.sellingPrice,
                                        imeis = emptyList()
                                    )
                                }
                                onCartChange(updated)
                                buttonQtyText = "1"
                            },
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("cart_button_add_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(str(StrKey.add))
                        }
                    }
                }
            }
        }

        // Cart lines summary
        if (cart.isNotEmpty()) {
            FirozaSectionCard(title = "${str(StrKey.items)} (${cart.sumOf { it.qty }})") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    cart.forEachIndexed { idx, line ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = line.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "${str(StrKey.qty)}: ${line.qty} × ${Formatters.money(line.unitPrice)} = ${Formatters.money(line.qty * line.unitPrice)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            onCartChange(cart.filterIndexed { i, _ -> i != idx })
                                        },
                                        modifier = Modifier.testTag("cart_remove_line_$idx")
                                    ) {
                                        Icon(
                                            Icons.Default.DeleteOutline,
                                            contentDescription = str(StrKey.remove),
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }

                                if (editPrice) {
                                    var priceStr by remember(line.productId, line.unitPrice) {
                                        mutableStateOf(
                                            if (line.unitPrice % 1.0 == 0.0) line.unitPrice.toLong().toString()
                                            else line.unitPrice.toString()
                                        )
                                    }
                                    OutlinedTextField(
                                        value = priceStr,
                                        onValueChange = { raw ->
                                            priceStr = raw
                                            val parsed = raw.toDoubleOrNull()
                                            if (parsed != null && parsed >= 0) {
                                                onCartChange(
                                                    cart.mapIndexed { i, item ->
                                                        if (i == idx) item.copy(unitPrice = parsed) else item
                                                    }
                                                )
                                            }
                                        },
                                        label = { Text(str(StrKey.price)) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("cart_price_input_$idx")
                                    )
                                }

                                if (line.imeis.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        line.imeis.forEach { im ->
                                            InputChip(
                                                selected = false,
                                                onClick = {
                                                    val nextImeis = line.imeis.filter { it != im }
                                                    if (nextImeis.isEmpty()) {
                                                        onCartChange(cart.filterIndexed { i, _ -> i != idx })
                                                    } else {
                                                        onCartChange(
                                                            cart.mapIndexed { i, item ->
                                                                if (i == idx) item.copy(imeis = nextImeis, qty = nextImeis.size)
                                                                else item
                                                            }
                                                        )
                                                    }
                                                },
                                                label = { Text(im, style = MaterialTheme.typography.labelSmall) },
                                                trailingIcon = {
                                                    Icon(
                                                        Icons.Default.Close,
                                                        contentDescription = str(StrKey.remove)
                                                    )
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = str(StrKey.total),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = Formatters.money(cart.sumOf { it.qty * it.unitPrice }),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}
