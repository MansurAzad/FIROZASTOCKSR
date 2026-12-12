package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.BusinessInfo
import com.example.domain.RecordUpdateValues
import com.example.i18n.StrKey
import com.example.i18n.str
import com.example.ui.theme.LocalSemanticColors

@Composable
fun StatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    subtext: String? = null,
    highlightColor: Color? = null,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null
) {
    val accent = highlightColor ?: MaterialTheme.colorScheme.primary
    Card(
        modifier = if (onClick != null) modifier.clickable(onClick = onClick) else modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (icon != null) {
                    Spacer(Modifier.width(6.dp))
                    Surface(
                        color = accent.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.padding(6.dp).size(16.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = highlightColor ?: MaterialTheme.colorScheme.onSurface
            )
            if (!subtext.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtext,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun QuickActionPill(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(1.dp, contentColor.copy(alpha = 0.14f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun FirozaSectionCard(
    title: String? = null,
    modifier: Modifier = Modifier,
    headerAction: (@Composable () -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (title != null || headerAction != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (title != null) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (headerAction != null) {
                        headerAction()
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            content()
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = containerColor,
        contentColor = contentColor,
        shape = MaterialTheme.shapes.small
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun EmptyStateBanner(
    message: String,
    icon: ImageVector = Icons.Default.Inventory2,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(36.dp)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun RecordActionsInline(
    canEdit: Boolean,
    canDelete: Boolean,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    tagPrefix: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (canEdit) {
            IconButton(
                onClick = onEditClick,
                modifier = Modifier.testTag("${tagPrefix}_edit_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = str(StrKey.edit),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
        if (canDelete) {
            IconButton(
                onClick = onDeleteClick,
                modifier = Modifier.testTag("${tagPrefix}_delete_btn")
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

enum class RecordEditKind {
    PRODUCT, RETAILER, PROFILE, AMOUNT_NOTE
}

@Composable
fun RecordActionDialog(
    isDelete: Boolean,
    editKind: RecordEditKind?,
    initialTitle: String,
    initialField1: String = "",
    initialField2: String = "",
    initialField3: String = "",
    onDismiss: () -> Unit,
    onConfirmEdit: (RecordUpdateValues, String) -> Unit,
    onConfirmDelete: (String) -> Unit
) {
    var field1 by remember { mutableStateOf(initialField1) }
    var field2 by remember { mutableStateOf(initialField2) }
    var field3 by remember { mutableStateOf(initialField3) }
    var reason by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = if (isDelete) {
            { Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error) }
        } else null,
        title = {
            Text(
                if (isDelete) "${str(StrKey.remove)}: $initialTitle"
                else "${str(StrKey.edit)}: $initialTitle"
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (isDelete) {
                    Text(
                        text = str(StrKey.deleteWarning),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                } else {
                    when (editKind) {
                        RecordEditKind.PRODUCT -> {
                            OutlinedTextField(
                                value = field1,
                                onValueChange = { field1 = it },
                                label = { Text(str(StrKey.labelName)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = field2,
                                onValueChange = { field2 = it },
                                label = { Text(str(StrKey.model)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = field3,
                                onValueChange = { field3 = it },
                                label = { Text(str(StrKey.sellingPrice)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        RecordEditKind.RETAILER -> {
                            OutlinedTextField(
                                value = field1,
                                onValueChange = { field1 = it },
                                label = { Text(str(StrKey.labelName)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = field2,
                                onValueChange = { field2 = it },
                                label = { Text(str(StrKey.phone)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = field3,
                                onValueChange = { field3 = it },
                                label = { Text(str(StrKey.address)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        RecordEditKind.PROFILE -> {
                            OutlinedTextField(
                                value = field1,
                                onValueChange = { field1 = it },
                                label = { Text(str(StrKey.fullName)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = field2,
                                onValueChange = { field2 = it },
                                label = { Text(str(StrKey.phone)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        RecordEditKind.AMOUNT_NOTE -> {
                            OutlinedTextField(
                                value = field1,
                                onValueChange = { field1 = it },
                                label = { Text(str(StrKey.amount)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = field2,
                                onValueChange = { field2 = it },
                                label = { Text(str(StrKey.note)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        null -> {}
                    }
                }
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it; localError = null },
                    label = { Text(str(StrKey.reason)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("record_action_reason_input")
                )
                if (localError != null) {
                    Text(
                        text = localError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                colors = if (isDelete) {
                    ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                } else ButtonDefaults.buttonColors(),
                modifier = Modifier.testTag("record_action_confirm_btn"),
                onClick = {
                    val cleanReason = reason.trim()
                    if (cleanReason.length < 3) {
                        localError = "Reason must be at least 3 characters"
                        return@Button
                    }
                    if (isDelete) {
                        onConfirmDelete(cleanReason)
                    } else {
                        val values: RecordUpdateValues? = when (editKind) {
                            RecordEditKind.PRODUCT -> {
                                val price = field3.toDoubleOrNull()
                                if (field1.isBlank() || price == null || price < 0) {
                                    localError = "Valid name & price required"
                                    null
                                } else RecordUpdateValues.ProductValues(field1, field2.ifBlank { null }, price)
                            }
                            RecordEditKind.RETAILER -> {
                                if (field1.isBlank()) {
                                    localError = "Name required"
                                    null
                                } else RecordUpdateValues.RetailerValues(field1, field2.ifBlank { null }, field3.ifBlank { null })
                            }
                            RecordEditKind.PROFILE -> {
                                if (field1.isBlank()) {
                                    localError = "Full name required"
                                    null
                                } else RecordUpdateValues.ProfileValues(field1, field2.ifBlank { null })
                            }
                            RecordEditKind.AMOUNT_NOTE -> {
                                val amt = field1.toDoubleOrNull()
                                if (amt == null || amt <= 0) {
                                    localError = "Positive amount required"
                                    null
                                } else RecordUpdateValues.AmountNoteValues(amt, field2.ifBlank { null })
                            }
                            null -> null
                        }
                        if (values != null) {
                            onConfirmEdit(values, cleanReason)
                        }
                    }
                }
            ) {
                Text(if (isDelete) str(StrKey.remove) else str(StrKey.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(str(StrKey.cancel))
            }
        }
    )
}

@Composable
fun BusinessInfoDialog(
    initial: BusinessInfo,
    onDismiss: () -> Unit,
    onSave: (BusinessInfo) -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var address by remember { mutableStateOf(initial.address) }
    var phone by remember { mutableStateOf(initial.phone) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(str(StrKey.businessInfo)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(str(StrKey.labelName)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text(str(StrKey.address)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(str(StrKey.phone)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        BusinessInfo(
                            name = name.trim().ifBlank { BusinessInfo.DEFAULT.name },
                            address = address.trim().ifBlank { BusinessInfo.DEFAULT.address },
                            phone = phone.trim().ifBlank { BusinessInfo.DEFAULT.phone }
                        )
                    )
                },
                modifier = Modifier.testTag("business_info_save_btn")
            ) {
                Text(str(StrKey.save))
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text(str(StrKey.cancel)) }
        }
    )
}

@Composable
fun PermissionDisabledBanner(
    message: String = str(StrKey.permissionDisabledBanner),
    modifier: Modifier = Modifier
) {
    val semantic = LocalSemanticColors.current
    Surface(
        color = semantic.warningContainer,
        border = BorderStroke(1.dp, semantic.warning),
        shape = MaterialTheme.shapes.medium,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Block,
                contentDescription = null,
                tint = semantic.warning
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    allowClear: Boolean = true
) {
    var openPicker by remember { mutableStateOf(false) }

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text("YYYY-MM-DD") },
        singleLine = true,
        trailingIcon = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (allowClear && value.isNotEmpty()) {
                    IconButton(onClick = { onValueChange("") }) {
                        Icon(Icons.Default.Close, contentDescription = str(StrKey.clear))
                    }
                }
                IconButton(onClick = { openPicker = true }) {
                    Icon(Icons.Default.CalendarToday, contentDescription = str(StrKey.date))
                }
            }
        },
        modifier = modifier
    )

    if (openPicker) {
        val initialMillis = remember(value) {
            runCatching {
                if (value.isBlank()) null
                else java.time.LocalDate.parse(value.trim())
                    .atStartOfDay(java.time.ZoneOffset.UTC)
                    .toInstant()
                    .toEpochMilli()
            }.getOrNull()
        }
        val state = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { openPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val ms = state.selectedDateMillis
                        if (ms != null) {
                            val localDate = java.time.Instant.ofEpochMilli(ms)
                                .atZone(java.time.ZoneOffset.UTC)
                                .toLocalDate()
                            onValueChange(localDate.toString())
                        }
                        openPicker = false
                    }
                ) { Text(str(StrKey.confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { openPicker = false }) { Text(str(StrKey.cancel)) }
            }
        ) {
            DatePicker(state = state)
        }
    }
}
