package com.example.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.NewProductDraft
import com.example.i18n.StrKey
import com.example.i18n.str
import com.example.util.Formatters

private data class SmartphoneVariantRowState(
    val id: Int,
    val spec: String = "",
    val price: String = ""
)

private data class ButtonModelRowState(
    val id: Int,
    val name: String = "",
    val model: String = "",
    val price: String = ""
)

private val RAM_ROM_PRESETS = listOf("4/64GB", "4/128GB", "6/128GB", "8/128GB", "8/256GB", "12/256GB")
private val COLOR_PRESETS = listOf("Black", "Blue", "Green", "Silver", "Gold", "Purple")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProductAddComposer(
    busy: Boolean,
    onAddBatch: (List<NewProductDraft>) -> Unit,
    onShowToast: (String) -> Unit
) {
    // 0 = Smartphone with Variants, 1 = Button Phone multi-model list
    var tabIndex by remember { mutableIntStateOf(0) }
    var nextRowId by remember { mutableIntStateOf(100) }

    // Smartphone with variants state
    var smartName by remember { mutableStateOf("") }
    var smartThreshold by remember { mutableStateOf("") }
    val smartVariants = remember {
        mutableStateListOf(
            SmartphoneVariantRowState(id = 1),
            SmartphoneVariantRowState(id = 2)
        )
    }

    // Button phone sequential list state (no variants)
    val buttonRows = remember {
        mutableStateListOf(
            ButtonModelRowState(id = 51),
            ButtonModelRowState(id = 52)
        )
    }

    // Shared batch queue so owner can mix multiple smartphone families + button models and save all together
    val queuedDrafts = remember { mutableStateListOf<NewProductDraft>() }

    fun extractActiveSmartDrafts(): List<NewProductDraft> {
        val cleanName = smartName.trim()
        if (cleanName.isEmpty()) return emptyList()
        val th = smartThreshold.toIntOrNull()?.coerceAtLeast(0) ?: 0
        val nonEmptyRows = smartVariants.count { it.spec.isNotBlank() || it.price.isNotBlank() }
        return smartVariants.mapNotNull { row ->
            val p = row.price.trim().toDoubleOrNull()
            val spec = row.spec.trim().ifBlank { null }
            if (p != null && p >= 0 && (spec != null || nonEmptyRows == 1)) {
                NewProductDraft(
                    name = cleanName,
                    model = spec,
                    sellingPrice = p,
                    isSmartphone = true,
                    lowStockThreshold = th
                )
            } else {
                null
            }
        }
    }

    fun extractActiveButtonDrafts(): List<NewProductDraft> {
        return buttonRows.mapNotNull { row ->
            val cleanName = row.name.trim()
            val p = row.price.trim().toDoubleOrNull()
            if (cleanName.isNotEmpty() && p != null && p >= 0) {
                NewProductDraft(
                    name = cleanName,
                    model = row.model.trim().ifBlank { null },
                    sellingPrice = p,
                    isSmartphone = false,
                    lowStockThreshold = 0
                )
            } else {
                null
            }
        }
    }

    fun clearSmartForm() {
        smartName = ""
        smartThreshold = ""
        smartVariants.clear()
        smartVariants.add(SmartphoneVariantRowState(id = nextRowId++))
        smartVariants.add(SmartphoneVariantRowState(id = nextRowId++))
    }

    fun clearButtonRows() {
        buttonRows.clear()
        buttonRows.add(ButtonModelRowState(id = nextRowId++))
        buttonRows.add(ButtonModelRowState(id = nextRowId++))
    }

    val activeValidCount = if (tabIndex == 0) {
        extractActiveSmartDrafts().size
    } else {
        extractActiveButtonDrafts().size
    }
    val totalReadyCount = queuedDrafts.size + activeValidCount

    FirozaSectionCard(title = "${str(StrKey.add)} ${str(StrKey.products)}") {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = tabIndex == 0,
                    onClick = { tabIndex = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    icon = {
                        Icon(
                            Icons.Default.Smartphone,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.testTag("product_mode_smart_btn")
                ) {
                    Text(
                        text = str(StrKey.smartphoneWithVariants),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                SegmentedButton(
                    selected = tabIndex == 1,
                    onClick = { tabIndex = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    icon = {
                        Icon(
                            Icons.Default.Dialpad,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.testTag("product_mode_button_btn")
                ) {
                    Text(
                        text = str(StrKey.buttonPhoneList),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            if (tabIndex == 0) {
                // SMARTPHONE WITH MULTIPLE VARIANTS
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = smartName,
                        onValueChange = { smartName = it },
                        label = { Text("${str(StrKey.labelName)} (e.g. Samsung A15)") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1.7f)
                            .testTag("product_name_input")
                    )
                    OutlinedTextField(
                        value = smartThreshold,
                        onValueChange = { smartThreshold = it.filter(Char::isDigit) },
                        label = { Text(str(StrKey.stockThreshold)) },
                        placeholder = { Text("0") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.9f)
                    )
                }

                // Quick RAM/ROM chips
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = str(StrKey.quickPresets),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        RAM_ROM_PRESETS.forEach { preset ->
                            SuggestionChip(
                                onClick = {
                                    val blankIdx = smartVariants.indexOfFirst { it.spec.isBlank() }
                                    if (blankIdx >= 0) {
                                        smartVariants[blankIdx] = smartVariants[blankIdx].copy(spec = preset)
                                    } else {
                                        val lastPrice = smartVariants.lastOrNull()?.price ?: ""
                                        smartVariants.add(
                                            SmartphoneVariantRowState(
                                                id = nextRowId++,
                                                spec = preset,
                                                price = lastPrice
                                            )
                                        )
                                    }
                                },
                                label = { Text(preset, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    Text(
                        text = str(StrKey.quickColors),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        COLOR_PRESETS.forEach { clr ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    // Append color to the last row if it doesn't already have one;
                                    // otherwise duplicate its storage prefix with the new color as a new row
                                    val lastIdx = smartVariants.lastIndex
                                    if (lastIdx < 0) {
                                        smartVariants.add(SmartphoneVariantRowState(id = nextRowId++, spec = clr))
                                    } else {
                                        val cur = smartVariants[lastIdx]
                                        val curSpec = cur.spec.trim()
                                        val hasKnownColor = COLOR_PRESETS.any { curSpec.contains(it, ignoreCase = true) }
                                        when {
                                            curSpec.isEmpty() -> smartVariants[lastIdx] = cur.copy(spec = clr)
                                            !hasKnownColor -> smartVariants[lastIdx] = cur.copy(spec = "$curSpec · $clr")
                                            else -> {
                                                val baseStorage = curSpec.substringBefore("·").trim()
                                                val nextSpec = if (baseStorage.isNotEmpty() && !COLOR_PRESETS.any { it.equals(baseStorage, ignoreCase = true) }) {
                                                    "$baseStorage · $clr"
                                                } else {
                                                    clr
                                                }
                                                smartVariants.add(
                                                    SmartphoneVariantRowState(
                                                        id = nextRowId++,
                                                        spec = nextSpec,
                                                        price = cur.price
                                                    )
                                                )
                                            }
                                        }
                                    }
                                },
                                label = { Text(clr, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }

                // Variant rows list
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    smartVariants.forEachIndexed { idx, row ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = row.spec,
                                    onValueChange = { next ->
                                        smartVariants[idx] = row.copy(spec = next)
                                    },
                                    label = { Text(str(StrKey.variantSpecHint)) },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1.4f)
                                        .testTag(if (idx == 0) "product_model_input" else "product_variant_spec_$idx")
                                )
                                OutlinedTextField(
                                    value = row.price,
                                    onValueChange = { next ->
                                        smartVariants[idx] = row.copy(price = next)
                                    },
                                    label = { Text(str(StrKey.sellingPrice)) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier
                                        .weight(0.95f)
                                        .testTag(if (idx == 0) "product_price_input" else "product_variant_price_$idx")
                                )
                                if (smartVariants.size > 1) {
                                    IconButton(
                                        onClick = { smartVariants.removeAt(idx) },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = str(StrKey.remove),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val lastPrice = smartVariants.lastOrNull()?.price ?: ""
                            smartVariants.add(SmartphoneVariantRowState(id = nextRowId++, price = lastPrice))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("add_variant_row_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(str(StrKey.addVariantRow), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    FilledTonalButton(
                        onClick = {
                            val drafts = extractActiveSmartDrafts()
                            if (drafts.isEmpty()) {
                                onShowToast("Enter product name, variant, and valid price")
                                return@FilledTonalButton
                            }
                            queuedDrafts.addAll(drafts)
                            clearSmartForm()
                        },
                        enabled = activeValidCount > 0,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("queue_smart_variants_btn")
                    ) {
                        Icon(Icons.Default.PlaylistAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(str(StrKey.queueVariantsAndNext), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            } else {
                // BUTTON PHONE: SEQUENTIAL MULTI-MODEL LIST (NO VARIANTS)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    buttonRows.forEachIndexed { idx, row ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "#${idx + 1} · ${str(StrKey.buttonPhone)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = {
                                                // Duplicate row brand/price so adding multiple models from same brand is instant
                                                buttonRows.add(
                                                    idx + 1,
                                                    ButtonModelRowState(
                                                        id = nextRowId++,
                                                        name = row.name,
                                                        model = "",
                                                        price = row.price
                                                    )
                                                )
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.ContentCopy,
                                                contentDescription = "Duplicate row",
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        if (buttonRows.size > 1) {
                                            IconButton(
                                                onClick = { buttonRows.removeAt(idx) },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.Close,
                                                    contentDescription = str(StrKey.remove),
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    OutlinedTextField(
                                        value = row.name,
                                        onValueChange = { buttonRows[idx] = row.copy(name = it) },
                                        label = { Text(str(StrKey.labelName)) },
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1.2f)
                                            .testTag("button_row_name_$idx")
                                    )
                                    OutlinedTextField(
                                        value = row.model,
                                        onValueChange = { buttonRows[idx] = row.copy(model = it) },
                                        label = { Text(str(StrKey.model)) },
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(0.9f)
                                            .testTag("button_row_model_$idx")
                                    )
                                    OutlinedTextField(
                                        value = row.price,
                                        onValueChange = { buttonRows[idx] = row.copy(price = it) },
                                        label = { Text(str(StrKey.price)) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier
                                            .weight(0.9f)
                                            .testTag("button_row_price_$idx")
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { buttonRows.add(ButtonModelRowState(id = nextRowId++)) },
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("add_button_model_row_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(str(StrKey.addButtonModelRow), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }

                        FilledTonalButton(
                            onClick = {
                                val drafts = extractActiveButtonDrafts()
                                if (drafts.isEmpty()) {
                                    onShowToast("Enter at least one button phone name and valid price")
                                    return@FilledTonalButton
                                }
                                queuedDrafts.addAll(drafts)
                                clearButtonRows()
                            },
                            enabled = activeValidCount > 0,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("queue_button_models_btn")
                        ) {
                            Icon(Icons.Default.PlaylistAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(str(StrKey.queueVariantsAndNext), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            // Shared batch queue preview
            if (queuedDrafts.isNotEmpty()) {
                HorizontalDivider()
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${str(StrKey.pendingBatchQueue)} (${queuedDrafts.size})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        queuedDrafts.forEachIndexed { qIdx, item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = buildString {
                                        append(item.name)
                                        if (!item.model.isNullOrBlank()) append(" (${item.model})")
                                        append(" · ")
                                        append(if (item.isSmartphone) str(StrKey.smartphone) else str(StrKey.buttonPhone))
                                        append(" · ")
                                        append(Formatters.money(item.sellingPrice))
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                IconButton(
                                    onClick = { queuedDrafts.removeAt(qIdx) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = str(StrKey.remove),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Primary Save All CTA
            Button(
                onClick = {
                    val active = if (tabIndex == 0) extractActiveSmartDrafts() else extractActiveButtonDrafts()
                    val all = (queuedDrafts.toList() + active)
                    if (all.isEmpty()) {
                        onShowToast("Enter product name, variant/model and valid price")
                        return@Button
                    }
                    onAddBatch(all)
                    queuedDrafts.clear()
                    clearSmartForm()
                    clearButtonRows()
                },
                enabled = !busy && totalReadyCount > 0,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("add_product_btn")
            ) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    if (totalReadyCount > 0) "${str(StrKey.saveAllProducts)} ($totalReadyCount)"
                    else str(StrKey.saveAllProducts)
                )
            }
        }
    }
}
