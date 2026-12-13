package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.local.UserEntity
import com.example.domain.RecordUpdateValues
import com.example.domain.SalesmanSummaryData
import com.example.i18n.StrKey
import com.example.i18n.str
import com.example.ui.components.EmptyStateBanner
import com.example.ui.components.FirozaButtonShape
import com.example.ui.components.FirozaCardShape
import com.example.ui.components.FirozaFieldShape
import com.example.ui.components.FirozaResponsivePair
import com.example.ui.components.FirozaSectionCard
import com.example.ui.components.RecordActionDialog
import com.example.ui.components.RecordActionsInline
import com.example.ui.components.RecordEditKind
import com.example.ui.components.SalesmanSummaryView
import com.example.ui.components.StatusPill
import com.example.ui.components.firozaFieldColors
import com.example.ui.theme.LocalSemanticColors
import com.example.util.Formatters
import kotlinx.coroutines.flow.Flow

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SalesmenScreen(
    users: List<UserEntity>,
    busy: Boolean,
    observeSummary: (String) -> Flow<SalesmanSummaryData>,
    onCreateSalesman: (fullName: String, phone: String?, email: String, password: String) -> Unit,
    onManageRecord: (table: String, id: String, action: String, values: RecordUpdateValues?, reason: String) -> Unit,
    onNavigateToUserAccess: () -> Unit,
    onNavigateToSettlement: (String) -> Unit = {},
    onNavigateToStockIssue: (String) -> Unit = {},
    onNavigateToSales: (String) -> Unit = {},
    onShowToast: (String) -> Unit
) {
    val semantic = LocalSemanticColors.current

    var fullName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var search by remember { mutableStateOf("") }
    var expandedId by remember { mutableStateOf<String?>(null) }
    var editTarget by remember { mutableStateOf<UserEntity?>(null) }

    val salesmen = remember(users, search) {
        val q = search.trim().lowercase()
        users.filter { u ->
            u.role == "salesman" && (q.isEmpty() || u.fullName.lowercase().contains(q) || (u.phone?.lowercase()?.contains(q) == true))
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item(key = "add_salesman") {
            Box(modifier = Modifier.widthIn(max = 880.dp).fillMaxWidth()) {
                FirozaSectionCard(title = str(StrKey.newSalesman)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = fullName,
                            onValueChange = { fullName = it },
                            label = { Text(str(StrKey.fullName)) },
                            singleLine = true,
                            shape = FirozaFieldShape,
                            colors = firozaFieldColors(),
                            modifier = Modifier.fillMaxWidth().testTag("salesman_name_input")
                        )
                        FirozaResponsivePair(
                            minTwoColumnWidth = 280.dp,
                            spacing = 8.dp,
                            first = { mod ->
                                OutlinedTextField(
                                    value = phone,
                                    onValueChange = { phone = it },
                                    label = { Text(str(StrKey.phone)) },
                                    singleLine = true,
                                    shape = FirozaFieldShape,
                                    colors = firozaFieldColors(),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    modifier = mod.testTag("salesman_phone_input")
                                )
                            },
                            second = { mod ->
                                OutlinedTextField(
                                    value = email,
                                    onValueChange = { email = it },
                                    label = { Text(str(StrKey.email)) },
                                    singleLine = true,
                                    shape = FirozaFieldShape,
                                    colors = firozaFieldColors(),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                    modifier = mod.testTag("salesman_email_input")
                                )
                            }
                        )
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text(str(StrKey.password)) },
                            supportingText = { Text(str(StrKey.passwordGuidance)) },
                            singleLine = true,
                            shape = FirozaFieldShape,
                            colors = firozaFieldColors(),
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth().testTag("salesman_password_input")
                        )
                        Button(
                            onClick = {
                                if (password.length < 12) {
                                    onShowToast("Password must be at least 12 characters")
                                    return@Button
                                }
                                onCreateSalesman(fullName, phone.ifBlank { null }, email, password)
                                fullName = ""
                                phone = ""
                                email = ""
                                password = ""
                            },
                            enabled = !busy && fullName.isNotBlank() && email.isNotBlank() && password.length >= 12,
                            shape = FirozaButtonShape,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("create_salesman_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(str(StrKey.add))
                        }
                    }
                }
            }
        }

        item(key = "search_bar") {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text(str(StrKey.searchSalesman)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = FirozaFieldShape,
                colors = firozaFieldColors(),
                modifier = Modifier.widthIn(max = 880.dp).fillMaxWidth().testTag("salesman_search_input")
            )
        }

        if (salesmen.isEmpty()) {
            item(key = "empty") {
                Box(modifier = Modifier.widthIn(max = 880.dp).fillMaxWidth()) {
                    EmptyStateBanner(message = str(StrKey.noData))
                }
            }
        } else {
            items(salesmen, key = { it.id }) { s ->
                val isExpanded = expandedId == s.id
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
                                Text(s.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    listOfNotNull(s.email, s.phone).joinToString(" • "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (s.monthlyTarget > 0.0 || s.commissionRate > 0.0) {
                                    Text(
                                        buildString {
                                            if (s.monthlyTarget > 0.0) append("${str(StrKey.monthlyTarget)}: ${Formatters.money(s.monthlyTarget)}")
                                            if (s.monthlyTarget > 0.0 && s.commissionRate > 0.0) append(" • ")
                                            if (s.commissionRate > 0.0) append("${str(StrKey.commissionRate)}: ${s.commissionRate}%")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            StatusPill(
                                text = if (s.active) str(StrKey.active) else str(StrKey.inactive),
                                containerColor = if (s.active) semantic.successContainer else MaterialTheme.colorScheme.errorContainer,
                                contentColor = if (s.active) semantic.success else MaterialTheme.colorScheme.error
                            )
                            IconButton(onClick = { expandedId = if (isExpanded) null else s.id }) {
                                Icon(
                                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = str(StrKey.stockReport)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FlowRow(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                TextButton(onClick = { onNavigateToSettlement(s.id) }) {
                                    Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(str(StrKey.settlement))
                                }
                                if (s.active) {
                                    TextButton(onClick = { onNavigateToStockIssue(s.id) }) {
                                        Icon(Icons.Default.LocalShipping, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(str(StrKey.stockIssue))
                                    }
                                    TextButton(onClick = { onNavigateToSales(s.id) }) {
                                        Icon(Icons.Default.PointOfSale, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(str(StrKey.newSale))
                                    }
                                }
                                TextButton(onClick = onNavigateToUserAccess) {
                                    Icon(Icons.Default.ManageAccounts, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(str(StrKey.userAccess))
                                }
                            }
                            RecordActionsInline(
                                canEdit = true,
                                canDelete = false,
                                onEditClick = { editTarget = s },
                                onDeleteClick = {},
                                tagPrefix = "salesman_${s.id}"
                            )
                        }

                        if (isExpanded) {
                            HorizontalDivider()
                            val summary by remember(s.id) { observeSummary(s.id) }.collectAsState(initial = null)
                            summary?.let { SalesmanSummaryView(summary = it) }
                        }
                    }
                }
            }
        }
        item(key = "bottom_spacer") {
            Spacer(Modifier.height(12.dp))
        }
    }

    editTarget?.let { s ->
        RecordActionDialog(
            isDelete = false,
            editKind = RecordEditKind.PROFILE,
            initialTitle = s.fullName,
            initialField1 = s.fullName,
            initialField2 = s.phone ?: "",
            initialExtra1 = if (s.monthlyTarget > 0.0) Formatters.moneyInput(s.monthlyTarget) else "",
            initialExtra2 = if (s.commissionRate > 0.0) Formatters.moneyInput(s.commissionRate) else "",
            onDismiss = { editTarget = null },
            onConfirmEdit = { values, reason ->
                onManageRecord("profiles", s.id, "update", values, reason)
                editTarget = null
            },
            onConfirmDelete = {}
        )
    }
}
