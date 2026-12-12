package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.ProductStockRow
import com.example.i18n.StrKey
import com.example.i18n.str

data class ColorOption(
    val name: String,
    val swatch: Color
)

object CatalogPresets {
    val DEFAULT_MOBILE_BRANDS: List<String> = listOf(
        "Itel",
        "Tecno",
        "Infinix",
        "Vivo",
        "Oppo",
        "Xiaomi",
        "Realme",
        "Walton",
        "Honor",
        "Samsung",
        "Symphony",
        "Nokia"
    )

    val DEFAULT_SUPPLIERS: List<String> = listOf(
        "Itel Distributor",
        "Tecno Distributor",
        "Infinix Distributor",
        "Vivo Distributor",
        "Oppo Distributor",
        "Xiaomi / Mi Distributor",
        "Realme Distributor",
        "Walton Plaza / HQ",
        "Honor Distributor",
        "Samsung Distributor"
    )

    val RAM_ROM_OPTIONS: List<String> = listOf(
        "2/32GB",
        "3/64GB",
        "4/64GB",
        "4/128GB",
        "6/128GB",
        "8/128GB",
        "8/256GB",
        "12/256GB",
        "12/512GB"
    )

    val COLOR_VARIATIONS: List<ColorOption> = listOf(
        ColorOption("Black", Color(0xFF1F2937)),
        ColorOption("Midnight Black", Color(0xFF0F172A)),
        ColorOption("Titanium Black", Color(0xFF334155)),
        ColorOption("Blue", Color(0xFF2563EB)),
        ColorOption("Ocean Blue", Color(0xFF0284C7)),
        ColorOption("Sky Blue", Color(0xFF38BDF8)),
        ColorOption("Green", Color(0xFF16A34A)),
        ColorOption("Mint Green", Color(0xFF34D399)),
        ColorOption("Emerald Green", Color(0xFF059669)),
        ColorOption("Silver", Color(0xFFCBD5E1)),
        ColorOption("White", Color(0xFFF8FAFC)),
        ColorOption("Pearl White", Color(0xFFE2E8F0)),
        ColorOption("Gold", Color(0xFFD97706)),
        ColorOption("Champagne Gold", Color(0xFFF59E0B)),
        ColorOption("Purple", Color(0xFF7C3AED)),
        ColorOption("Lavender", Color(0xFFA78BFA)),
        ColorOption("Grey", Color(0xFF6B7280)),
        ColorOption("Orange", Color(0xFFEA580C)),
        ColorOption("Red", Color(0xFFDC2626)),
        ColorOption("Starlight", Color(0xFFFEF3C7))
    )

    private val colorLookup: Map<String, Color> = COLOR_VARIATIONS.associate { it.name.lowercase() to it.swatch }

    fun swatchForColorName(colorName: String?): Color? {
        if (colorName.isNullOrBlank()) return null
        val lower = colorName.trim().lowercase()
        colorLookup[lower]?.let { return it }
        return COLOR_VARIATIONS.firstOrNull { lower.contains(it.name.lowercase()) }?.swatch
    }

    fun extractBrandFromName(productName: String): String? {
        val clean = productName.trim()
        if (clean.isEmpty()) return null
        DEFAULT_MOBILE_BRANDS.firstOrNull { brand ->
            clean.equals(brand, ignoreCase = true) || clean.startsWith("$brand ", ignoreCase = true)
        }?.let { return it }
        if (clean.startsWith("Redmi ", ignoreCase = true) || clean.startsWith("Poco ", ignoreCase = true)) {
            return "Xiaomi"
        }
        return null
    }

    fun stripBrandPrefix(productName: String, brand: String? = null): String {
        val clean = productName.trim()
        val matched = brand?.takeIf { it.isNotBlank() } ?: extractBrandFromName(clean) ?: return clean
        return if (clean.startsWith("$matched ", ignoreCase = true)) {
            clean.drop(matched.length).trim()
        } else if (clean.equals(matched, ignoreCase = true)) {
            ""
        } else {
            clean
        }
    }

    fun composeProductName(brand: String, modelName: String): String {
        val cleanBrand = brand.trim()
        val cleanModel = modelName.trim()
        return when {
            cleanBrand.isEmpty() -> cleanModel
            cleanModel.isEmpty() -> cleanBrand
            cleanModel.startsWith("$cleanBrand ", ignoreCase = true) || cleanModel.equals(cleanBrand, ignoreCase = true) -> cleanModel
            else -> "$cleanBrand $cleanModel"
        }
    }

    fun extractAllBrands(products: List<ProductStockRow>): List<String> {
        val result = linkedSetOf<String>()
        result.addAll(DEFAULT_MOBILE_BRANDS)
        products.forEach { p ->
            val detected = extractBrandFromName(p.name)
            if (detected != null) {
                result.add(detected)
            } else {
                val firstToken = p.name.trim().substringBefore(' ').trim()
                if (firstToken.length >= 2 && firstToken.any(Char::isLetter)) {
                    result.add(firstToken)
                }
            }
        }
        return result.toList()
    }

    fun productMatchesBrand(p: ProductStockRow, selectedBrand: String?): Boolean {
        if (selectedBrand.isNullOrBlank()) return true
        val clean = p.name.trim()
        if (clean.equals(selectedBrand, ignoreCase = true) ||
            clean.startsWith("$selectedBrand ", ignoreCase = true) ||
            clean.contains(selectedBrand, ignoreCase = true)
        ) {
            return true
        }
        if (selectedBrand.equals("Xiaomi", ignoreCase = true) &&
            (clean.contains("Redmi", ignoreCase = true) || clean.contains("Poco", ignoreCase = true))
        ) {
            return true
        }
        return false
    }

    fun extractColorsFromProducts(products: List<ProductStockRow>): List<String> {
        val found = linkedSetOf<String>()
        COLOR_VARIATIONS.forEach { opt ->
            if (products.any { p ->
                    p.model?.contains(opt.name, ignoreCase = true) == true ||
                        p.name.contains(opt.name, ignoreCase = true)
                }
            ) {
                found.add(opt.name)
            }
        }
        products.forEach { p ->
            val parts = p.model?.split("·", "•", "|", "/")?.map { it.trim() }.orEmpty()
            parts.forEach { token ->
                val known = COLOR_VARIATIONS.firstOrNull { it.name.equals(token, ignoreCase = true) }
                if (known != null) found.add(known.name)
            }
        }
        return if (found.isEmpty()) COLOR_VARIATIONS.map { it.name } else found.toList()
    }

    fun productMatchesColor(p: ProductStockRow, selectedColor: String?): Boolean {
        if (selectedColor.isNullOrBlank()) return true
        return p.model?.contains(selectedColor, ignoreCase = true) == true ||
            p.name.contains(selectedColor, ignoreCase = true)
    }

    fun buildVariantSpec(ramRom: String, color: String, extraCode: String = ""): String? {
        val parts = listOf(extraCode.trim(), ramRom.trim(), color.trim()).filter { it.isNotEmpty() }
        return parts.joinToString(" · ").ifBlank { null }
    }

    fun parseVariantSpec(spec: String?): Triple<String, String, String> {
        if (spec.isNullOrBlank()) return Triple("", "", "")
        val parts = spec.split("·", "•").map { it.trim() }.filter { it.isNotEmpty() }
        var ramRom = ""
        var color = ""
        val others = mutableListOf<String>()
        for (part in parts) {
            val isRam = part.contains("GB", ignoreCase = true) || Regex("^\\d+/\\d+").containsMatchIn(part)
            val isColor = COLOR_VARIATIONS.any { it.name.equals(part, ignoreCase = true) }
            when {
                ramRom.isEmpty() && isRam -> ramRom = part
                color.isEmpty() && isColor -> color = COLOR_VARIATIONS.first { it.name.equals(part, ignoreCase = true) }.name
                else -> others.add(part)
            }
        }
        return Triple(ramRom, color, others.joinToString(" · "))
    }

    fun mergeSuppliers(recentSuppliers: List<String>, ledgerSuppliers: List<String> = emptyList()): List<String> {
        val merged = linkedSetOf<String>()
        recentSuppliers.map { it.trim() }.filter { it.isNotEmpty() }.forEach { merged.add(it) }
        ledgerSuppliers.map { it.trim() }.filter { it.isNotEmpty() }.forEach { merged.add(it) }
        DEFAULT_SUPPLIERS.forEach { sup ->
            if (merged.none { it.equals(sup, ignoreCase = true) }) {
                merged.add(sup)
            }
        }
        return merged.toList()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> FirozaEntityDropdown(
    label: String,
    selectedText: String,
    items: List<T>,
    itemLabel: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    itemSubLabel: (@Composable (T) -> String?)? = null,
    isSelected: ((T) -> Boolean)? = null,
    searchable: Boolean = false,
    searchFilter: ((T, String) -> Boolean)? = null,
    enabled: Boolean = true,
    placeholder: String? = null
) {
    var expanded by remember { mutableStateOf(false) }
    var openSearchDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val useSearchModal = searchable && items.size > 7

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = {
            if (!enabled) return@ExposedDropdownMenuBox
            if (useSearchModal) {
                searchQuery = ""
                openSearchDialog = true
            } else {
                expanded = !expanded
            }
        },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = selectedText,
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            singleLine = true,
            shape = FirozaFieldShape,
            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            placeholder = placeholder?.let { { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
            leadingIcon = leadingIcon?.let { icon ->
                { Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp)) }
            },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded || openSearchDialog) },
            colors = firozaFieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
        )

        if (!useSearchModal) {
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.heightIn(max = 280.dp)
            ) {
                if (items.isEmpty()) {
                    DropdownMenuItem(
                        text = { Text(str(StrKey.noData)) },
                        onClick = { expanded = false },
                        enabled = false
                    )
                } else {
                    items.forEach { item ->
                        val title = itemLabel(item)
                        val sub = itemSubLabel?.invoke(item)
                        val checked = isSelected?.invoke(item) == true
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(
                                        text = title,
                                        fontWeight = if (checked) FontWeight.Bold else FontWeight.Normal,
                                        color = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (!sub.isNullOrBlank()) {
                                        Text(
                                            text = sub,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            },
                            trailingIcon = if (checked) {
                                { Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                            } else null,
                            onClick = {
                                onSelect(item)
                                expanded = false
                            }
                        )
                    }
                }
            }
        }
    }

    if (openSearchDialog) {
        val visibleItems = if (searchQuery.isBlank()) {
            items
        } else {
            val q = searchQuery.trim().lowercase()
            items.filter { item ->
                searchFilter?.invoke(item, q) ?: true
            }
        }

        FirozaFormDialog(
            title = label,
            onDismissRequest = { openSearchDialog = false },
            scrollableBody = false,
            actions = {
                TextButton(onClick = { openSearchDialog = false }) {
                    Text(str(StrKey.cancel))
                }
            }
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(str(StrKey.searchNamePhone)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = if (searchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = str(StrKey.clear))
                        }
                    }
                } else null,
                singleLine = true,
                shape = FirozaFieldShape,
                colors = firozaFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            if (visibleItems.isEmpty()) {
                EmptyStateBanner(message = str(StrKey.noData))
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(visibleItems) { item ->
                        val title = itemLabel(item)
                        val sub = itemSubLabel?.invoke(item)
                        val checked = isSelected?.invoke(item) == true
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (checked) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            border = BorderStroke(
                                1.dp,
                                if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onSelect(item)
                                    openSearchDialog = false
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium
                                    )
                                    if (!sub.isNullOrBlank()) {
                                        Text(
                                            text = sub,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (checked) {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FirozaComboDropdown(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    options: List<String>,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    placeholder: String? = null,
    optionSwatch: ((String) -> Color?)? = null,
    showSelectedSwatch: Boolean = false,
    enabled: Boolean = true
) {
    var expanded by remember { mutableStateOf(false) }
    var isFiltering by remember { mutableStateOf(false) }

    val displayedOptions = remember(options, value, isFiltering) {
        if (!isFiltering || value.isBlank()) {
            options
        } else {
            val q = value.trim().lowercase()
            val matches = options.filter { it.lowercase().contains(q) }
            if (matches.isEmpty()) options else matches
        }
    }

    val activeSwatch = if (showSelectedSwatch) {
        optionSwatch?.invoke(value) ?: CatalogPresets.swatchForColorName(value)
    } else null

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { next ->
            if (!enabled) return@ExposedDropdownMenuBox
            expanded = next
            if (next) {
                isFiltering = false
            }
        },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = {
                isFiltering = true
                expanded = true
                onValueChange(it)
            },
            enabled = enabled,
            singleLine = true,
            shape = FirozaFieldShape,
            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            placeholder = placeholder?.let { { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
            leadingIcon = when {
                activeSwatch != null -> {
                    {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(activeSwatch)
                                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                        )
                    }
                }
                leadingIcon != null -> {
                    { Icon(leadingIcon, contentDescription = null, modifier = Modifier.size(18.dp)) }
                }
                else -> null
            },
            trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
            },
            colors = firozaFieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryEditable)
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = {
                expanded = false
                isFiltering = false
            },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.heightIn(max = 280.dp)
        ) {
            if (value.isNotBlank()) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = str(StrKey.clear),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    onClick = {
                        onValueChange("")
                        isFiltering = false
                        expanded = false
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
            displayedOptions.forEach { opt ->
                val swatch = optionSwatch?.invoke(opt)
                val selected = value.equals(opt, ignoreCase = true)
                DropdownMenuItem(
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (swatch != null) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(swatch)
                                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                )
                            }
                            Text(
                                text = opt,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    trailingIcon = if (selected) {
                        {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else null,
                    onClick = {
                        onValueChange(opt)
                        isFiltering = false
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun BrandFilterDropdown(
    selectedBrand: String?,
    brands: List<String>,
    onSelectBrand: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val allOption = "__ALL__"
    val allLabel = str(StrKey.allBrands)
    val list = remember(brands) { listOf(allOption) + brands }

    FirozaEntityDropdown(
        label = str(StrKey.brand),
        selectedText = selectedBrand ?: allLabel,
        items = list,
        itemLabel = { if (it == allOption) allLabel else it },
        isSelected = { (it == allOption && selectedBrand == null) || it == selectedBrand },
        onSelect = { onSelectBrand(if (it == allOption) null else it) },
        modifier = modifier
    )
}

@Composable
fun ColorFilterDropdown(
    selectedColor: String?,
    colors: List<String>,
    onSelectColor: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val allOption = "__ALL__"
    val allLabel = str(StrKey.allColors)
    val list = remember(colors) { listOf(allOption) + colors }

    FirozaEntityDropdown(
        label = str(StrKey.colorVariation),
        selectedText = selectedColor ?: allLabel,
        items = list,
        itemLabel = { if (it == allOption) allLabel else it },
        isSelected = { (it == allOption && selectedColor == null) || it == selectedColor },
        onSelect = { onSelectColor(if (it == allOption) null else it) },
        modifier = modifier
    )
}

@Composable
fun ColorVariationDropdown(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String = str(StrKey.colorVariation)
) {
    val colorNames = remember { CatalogPresets.COLOR_VARIATIONS.map { it.name } }
    FirozaComboDropdown(
        value = value,
        onValueChange = onValueChange,
        label = label,
        options = colorNames,
        optionSwatch = { CatalogPresets.swatchForColorName(it) },
        showSelectedSwatch = true,
        modifier = modifier
    )
}
