package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.local.BusinessAuditEntity
import com.example.data.local.DepositEntity
import com.example.data.local.ImeiUnitEntity
import com.example.data.local.RetailerPaymentEntity
import com.example.data.local.SaleEntity
import com.example.data.local.StockMovementEntity
import com.example.data.local.StockReceiptEntity
import com.example.data.local.SupplierPaymentEntity
import com.example.data.repository.FirozaRepository
import com.example.domain.BackupSummary
import com.example.domain.BusinessInfo
import com.example.domain.CurrentUser
import com.example.domain.RecordUpdateValues
import com.example.i18n.AppLang
import com.example.i18n.LocalAppLang
import com.example.i18n.StrKey
import com.example.i18n.str
import com.example.ui.components.EmptyStateBanner
import com.example.ui.components.FirozaSectionCard
import com.example.ui.components.RecordActionDialog
import com.example.ui.components.RecordActionsInline
import com.example.ui.components.RecordEditKind
import com.example.ui.theme.LocalSemanticColors
import com.example.R
import com.example.util.Formatters
import com.example.util.PrintAndExport
import com.example.widget.DailySummaryWidgetReceiver
import com.example.widget.DealerRiskWidgetReceiver
import com.example.widget.ImeiLookupWidgetReceiver
import com.example.widget.ProfitPulseWidgetReceiver
import com.example.widget.QuickCollectWidgetReceiver
import com.example.widget.QuickOpsWidgetReceiver
import com.example.widget.RetailerDuesWidgetReceiver
import com.example.widget.SalesmanCashWidgetReceiver
import com.example.widget.SupplierDuesWidgetReceiver
import com.example.widget.WarehouseStockWidgetReceiver
import com.example.widget.WidgetUpdater

@Composable
fun SettingsScreen(
    user: CurrentUser,
    businessInfo: BusinessInfo,
    lastBackupSummary: BackupSummary?,
    sales: List<SaleEntity>,
    movements: List<StockMovementEntity>,
    retailerPayments: List<RetailerPaymentEntity>,
    deposits: List<DepositEntity>,
    supplierPayments: List<SupplierPaymentEntity>,
    stockReceipts: List<StockReceiptEntity>,
    imeis: List<ImeiUnitEntity>,
    auditLogs: List<BusinessAuditEntity>,
    busy: Boolean,
    onSetLang: (AppLang) -> Unit,
    onSaveBusinessInfo: (BusinessInfo) -> Unit,
    onUpdatePassword: (String) -> Unit,
    onCreateBackupSnapshot: ((BackupSummary) -> Unit) -> Unit,
    onRestoreBackup: (confirmation: String, jsonText: String, onDone: () -> Unit) -> Unit,
    onResetAll: (confirmation: String, onDone: () -> Unit) -> Unit,
    onManageRecord: (table: String, id: String, action: String, values: RecordUpdateValues?, reason: String) -> Unit,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLang.current
    val semantic = LocalSemanticColors.current

    var newPassword by remember { mutableStateOf("") }
    var bizName by remember(businessInfo) { mutableStateOf(businessInfo.name) }
    var bizAddr by remember(businessInfo) { mutableStateOf(businessInfo.address) }
    var bizPhone by remember(businessInfo) { mutableStateOf(businessInfo.phone) }

    var pendingBackupJson by remember { mutableStateOf<String?>(null) }
    var loadedRestoreJson by remember { mutableStateOf("") }
    var loadedRestoreName by remember { mutableStateOf("") }
    var restorePhrase by remember { mutableStateOf("") }
    var resetPhrase by remember { mutableStateOf("") }

    var activeCorrTab by remember { mutableStateOf("sales") }
    var deleteDialogTarget by remember { mutableStateOf<Pair<String, Pair<String, String>>?>(null) }
    var editAmountTarget by remember { mutableStateOf<Triple<String, String, Pair<Double, String?>>?>(null) }

    val saveBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val json = pendingBackupJson
        if (uri != null && json != null) {
            PrintAndExport.writeBytesToUri(context, uri, json.toByteArray(Charsets.UTF_8))
            onShowToast("Backup JSON saved")
        }
        pendingBackupJson = null
    }

    val openBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            loadedRestoreJson = PrintAndExport.readTextFromUri(context, uri)
            loadedRestoreName = uri.lastPathSegment ?: "backup.json"
        }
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
            // Account & Language
            FirozaSectionCard(title = str(StrKey.account)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${user.fullName} (${user.email})", fontWeight = FontWeight.SemiBold)
                    Text(
                        "${str(StrKey.role)}: ${if (user.isAdmin) str(StrKey.ownerRole) else str(StrKey.salesmanRole)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    HorizontalDivider()
                    Text(str(StrKey.language), fontWeight = FontWeight.SemiBold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = lang == AppLang.BN, onClick = { onSetLang(AppLang.BN) })
                        Text("বাংলা")
                        Spacer(Modifier.width(16.dp))
                        RadioButton(selected = lang == AppLang.EN, onClick = { onSetLang(AppLang.EN) })
                        Text("English")
                    }

                    HorizontalDivider()
                    Text(str(StrKey.changePassword), fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = newPassword,
                        onValueChange = { newPassword = it },
                        label = { Text(str(StrKey.newPassword)) },
                        supportingText = { Text(str(StrKey.passwordGuidance)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth().testTag("settings_new_password_input")
                    )
                    Button(
                        onClick = {
                            onUpdatePassword(newPassword)
                            newPassword = ""
                        },
                        enabled = !busy && newPassword.length >= 12,
                        modifier = Modifier.fillMaxWidth().testTag("settings_update_password_btn")
                    ) {
                        Text(str(StrKey.changePassword))
                    }
                }
            }

            // Local storage status
            FirozaSectionCard(title = str(StrKey.localData)) {
                Text(
                    text = str(StrKey.localStorageNotice),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 5 Home Screen Widgets
            val widgetPinnedMsg = str(StrKey.widgetPinnedHint)
            FirozaSectionCard(title = str(StrKey.homeWidgets)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = str(StrKey.homeWidgetsDesc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val widgetEntries = listOf(
                        Triple(
                            context.getString(R.string.widget_daily_label),
                            context.getString(R.string.widget_daily_desc),
                            DailySummaryWidgetReceiver::class.java
                        ),
                        Triple(
                            context.getString(R.string.widget_quick_label),
                            context.getString(R.string.widget_quick_desc),
                            QuickOpsWidgetReceiver::class.java
                        ),
                        Triple(
                            context.getString(R.string.widget_dues_label),
                            context.getString(R.string.widget_dues_desc),
                            RetailerDuesWidgetReceiver::class.java
                        ),
                        Triple(
                            context.getString(R.string.widget_stock_label),
                            context.getString(R.string.widget_stock_desc),
                            WarehouseStockWidgetReceiver::class.java
                        ),
                        Triple(
                            context.getString(R.string.widget_salesman_label),
                            context.getString(R.string.widget_salesman_desc),
                            SalesmanCashWidgetReceiver::class.java
                        ),
                        Triple(
                            context.getString(R.string.widget_collect_label),
                            context.getString(R.string.widget_collect_desc),
                            QuickCollectWidgetReceiver::class.java
                        ),
                        Triple(
                            context.getString(R.string.widget_supplier_label),
                            context.getString(R.string.widget_supplier_desc),
                            SupplierDuesWidgetReceiver::class.java
                        ),
                        Triple(
                            context.getString(R.string.widget_imei_label),
                            context.getString(R.string.widget_imei_desc),
                            ImeiLookupWidgetReceiver::class.java
                        ),
                        Triple(
                            context.getString(R.string.widget_profit_label),
                            context.getString(R.string.widget_profit_desc),
                            ProfitPulseWidgetReceiver::class.java
                        ),
                        Triple(
                            context.getString(R.string.widget_risk_label),
                            context.getString(R.string.widget_risk_desc),
                            DealerRiskWidgetReceiver::class.java
                        )
                    )
                    widgetEntries.forEachIndexed { idx, (label, desc, receiverClass) ->
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.Widgets,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(label, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                    Text(desc, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Spacer(Modifier.width(8.dp))
                                OutlinedButton(
                                    onClick = {
                                        val ok = WidgetUpdater.requestPinWidget(context, receiverClass)
                                        onShowToast(
                                            if (ok) widgetPinnedMsg
                                            else if (lang == AppLang.BN) "হোম স্ক্রিনে লং-প্রেস করে Widgets থেকে যোগ করুন" else "Long-press home screen > Widgets to place"
                                        )
                                    },
                                    modifier = Modifier.testTag("settings_pin_widget_$idx")
                                ) {
                                    Icon(Icons.Default.AddToHomeScreen, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(str(StrKey.addToHomeScreen))
                                }
                            }
                        }
                    }
                }
            }

            // Business Letterhead Settings
            FirozaSectionCard(title = str(StrKey.businessInfo)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = bizName,
                        onValueChange = { bizName = it },
                        label = { Text(str(StrKey.labelName)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("settings_biz_name_input")
                    )
                    OutlinedTextField(
                        value = bizAddr,
                        onValueChange = { bizAddr = it },
                        label = { Text(str(StrKey.address)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bizPhone,
                        onValueChange = { bizPhone = it },
                        label = { Text(str(StrKey.phone)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onSaveBusinessInfo(
                                BusinessInfo(
                                    name = bizName.trim().ifBlank { BusinessInfo.DEFAULT.name },
                                    address = bizAddr.trim().ifBlank { BusinessInfo.DEFAULT.address },
                                    phone = bizPhone.trim().ifBlank { BusinessInfo.DEFAULT.phone }
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth().testTag("settings_save_biz_btn")
                    ) {
                        Text(str(StrKey.save))
                    }
                }
            }

            // Owner-only Backup, Restore, Reset, Account Corrections & Audit Log
            if (user.isAdmin) {
                FirozaSectionCard(title = str(StrKey.backup)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(str(StrKey.backupScope), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Button(
                            onClick = {
                                onCreateBackupSnapshot { summary ->
                                    pendingBackupJson = summary.json
                                    saveBackupLauncher.launch("firoza-backup-${Formatters.todayIsoDhaka()}.json")
                                }
                            },
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth().testTag("settings_export_backup_btn")
                        ) {
                            Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(str(StrKey.downloadBackup))
                        }
                        if (lastBackupSummary != null) {
                            Text(
                                text = "${str(StrKey.downloadComplete)}: ${Formatters.formatDateTime(lastBackupSummary.exportedAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = semantic.success
                            )
                        }
                    }
                }

                FirozaSectionCard(title = str(StrKey.restore)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(str(StrKey.restoreScope), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(str(StrKey.safetyBackup), style = MaterialTheme.typography.bodySmall, color = semantic.warning)
                        OutlinedButton(
                            onClick = { openBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                            modifier = Modifier.fillMaxWidth().testTag("settings_choose_restore_btn")
                        ) {
                            Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (loadedRestoreName.isBlank()) str(StrKey.chooseFile) else loadedRestoreName)
                        }
                        OutlinedTextField(
                            value = restorePhrase,
                            onValueChange = { restorePhrase = it },
                            label = { Text("${str(StrKey.confirmText)} (${FirozaRepository.RESTORE_PHRASE})") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("settings_restore_phrase_input")
                        )
                        Button(
                            onClick = {
                                onRestoreBackup(restorePhrase, loadedRestoreJson) {
                                    restorePhrase = ""
                                    loadedRestoreJson = ""
                                    loadedRestoreName = ""
                                }
                            },
                            enabled = !busy && loadedRestoreJson.isNotBlank() && restorePhrase == FirozaRepository.RESTORE_PHRASE,
                            modifier = Modifier.fillMaxWidth().testTag("settings_restore_confirm_btn")
                        ) {
                            Text(str(StrKey.restore))
                        }
                    }
                }

                FirozaSectionCard(
                    title = str(StrKey.resetAll),
                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(str(StrKey.resetWarning), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        Text(str(StrKey.safetyBackup), style = MaterialTheme.typography.bodySmall, color = semantic.warning)
                        OutlinedTextField(
                            value = resetPhrase,
                            onValueChange = { resetPhrase = it },
                            label = { Text("${str(StrKey.confirmText)} (${FirozaRepository.RESET_PHRASE})") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("settings_reset_phrase_input")
                        )
                        Button(
                            onClick = {
                                onResetAll(resetPhrase) {
                                    resetPhrase = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            enabled = !busy && resetPhrase == FirozaRepository.RESET_PHRASE,
                            modifier = Modifier.fillMaxWidth().testTag("settings_reset_confirm_btn")
                        ) {
                            Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(str(StrKey.resetAll))
                        }
                    }
                }

                // Transaction Controls / Account Corrections
                FirozaSectionCard(title = str(StrKey.transactionControls)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(str(StrKey.transactionSafety), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            listOf(
                                "sales" to str(StrKey.sales),
                                "movements" to str(StrKey.stock),
                                "payments" to str(StrKey.collectPayment),
                                "receipts" to str(StrKey.receipts),
                                "imeis" to "IMEI"
                            ).forEach { (key, label) ->
                                OutlinedButton(
                                    onClick = { activeCorrTab = key },
                                    border = if (activeCorrTab == key) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
                                ) { Text(label) }
                            }
                        }

                        when (activeCorrTab) {
                            "sales" -> {
                                if (sales.isEmpty()) EmptyStateBanner(str(StrKey.noData))
                                else sales.take(15).forEach { s ->
                                    CorrectionRow(
                                        title = "${str(StrKey.saleInvoice)} · ${Formatters.money(s.total)}",
                                        subtitle = "${Formatters.formatDateTime(s.createdAt)} · ${str(StrKey.paid)}: ${Formatters.money(s.paid)}",
                                        canEdit = false,
                                        onEdit = {},
                                        onDelete = { deleteDialogTarget = "sales" to (s.id to Formatters.money(s.total)) }
                                    )
                                }
                            }
                            "movements" -> {
                                val nonSale = movements.filter { it.kind != "sale" }
                                if (nonSale.isEmpty()) EmptyStateBanner(str(StrKey.noData))
                                else nonSale.take(15).forEach { m ->
                                    CorrectionRow(
                                        title = "${m.kind.uppercase()} x ${m.qty}${m.imei?.let { " ($it)" } ?: ""}",
                                        subtitle = Formatters.formatDateTime(m.createdAt),
                                        canEdit = false,
                                        onEdit = {},
                                        onDelete = { deleteDialogTarget = "stock_movements" to (m.id to "${m.kind} x ${m.qty}") }
                                    )
                                }
                            }
                            "payments" -> {
                                if (retailerPayments.isEmpty() && deposits.isEmpty() && supplierPayments.isEmpty()) {
                                    EmptyStateBanner(str(StrKey.noData))
                                } else {
                                    retailerPayments.take(10).forEach { p ->
                                        CorrectionRow(
                                            title = "${str(StrKey.collectPayment)} · ${Formatters.money(p.amount)}",
                                            subtitle = Formatters.formatDateTime(p.createdAt),
                                            canEdit = true,
                                            onEdit = { editAmountTarget = Triple("retailer_payments", p.id, p.amount to p.note) },
                                            onDelete = { deleteDialogTarget = "retailer_payments" to (p.id to Formatters.money(p.amount)) }
                                        )
                                    }
                                    deposits.take(10).forEach { d ->
                                        CorrectionRow(
                                            title = "${str(StrKey.deposit)} · ${Formatters.money(d.amount)}",
                                            subtitle = Formatters.formatDateTime(d.createdAt) + (d.note?.let { " · $it" } ?: ""),
                                            canEdit = true,
                                            onEdit = { editAmountTarget = Triple("deposits", d.id, d.amount to d.note) },
                                            onDelete = { deleteDialogTarget = "deposits" to (d.id to Formatters.money(d.amount)) }
                                        )
                                    }
                                    supplierPayments.take(10).forEach { sp ->
                                        CorrectionRow(
                                            title = "${str(StrKey.paySupplier)} (${sp.supplier}) · ${Formatters.money(sp.amount)}",
                                            subtitle = Formatters.formatDateTime(sp.createdAt) + (sp.note?.let { " · $it" } ?: ""),
                                            canEdit = true,
                                            onEdit = { editAmountTarget = Triple("supplier_payments", sp.id, sp.amount to sp.note) },
                                            onDelete = { deleteDialogTarget = "supplier_payments" to (sp.id to "${sp.supplier} · ${Formatters.money(sp.amount)}") }
                                        )
                                    }
                                }
                            }
                            "receipts" -> {
                                val unusedReceipts = stockReceipts.filter { it.quantityRemaining == it.quantityReceived }
                                if (unusedReceipts.isEmpty()) EmptyStateBanner(str(StrKey.noReceipts))
                                else unusedReceipts.take(15).forEach { r ->
                                    CorrectionRow(
                                        title = "${r.supplier} · ${r.receivedOn} (x${r.quantityReceived})",
                                        subtitle = "${str(StrKey.unitCost)}: ${Formatters.money(r.unitCost)}" + (r.purchaseReference?.let { " · $it" } ?: ""),
                                        canEdit = false,
                                        onEdit = {},
                                        onDelete = { deleteDialogTarget = "stock_receipts" to (r.id to "${r.supplier} · ${r.receivedOn}") }
                                    )
                                }
                            }
                            "imeis" -> {
                                val inStockImeis = imeis.filter { it.status == "in_stock" }
                                if (inStockImeis.isEmpty()) EmptyStateBanner(str(StrKey.noData))
                                else inStockImeis.take(20).forEach { u ->
                                    CorrectionRow(
                                        title = u.imei,
                                        subtitle = "${u.status} · ${Formatters.formatDate(u.createdAt)}",
                                        canEdit = false,
                                        onEdit = {},
                                        onDelete = { deleteDialogTarget = "imei_units" to (u.id to u.imei) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Audit Log
                FirozaSectionCard(title = str(StrKey.auditLog)) {
                    if (auditLogs.isEmpty()) {
                        EmptyStateBanner(str(StrKey.noData))
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            auditLogs.take(20).forEachIndexed { idx, a ->
                                if (idx > 0) HorizontalDivider()
                                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                    Text("${a.action.uppercase()} ${a.entity ?: ""}", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                                    if (!a.reason.isNullOrBlank()) {
                                        Text(a.reason, style = MaterialTheme.typography.bodySmall)
                                    }
                                    Text(
                                        Formatters.formatDateTime(a.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }

    deleteDialogTarget?.let { (table, idTitle) ->
        RecordActionDialog(
            isDelete = true,
            editKind = null,
            initialTitle = idTitle.second,
            onDismiss = { deleteDialogTarget = null },
            onConfirmEdit = { _, _ -> },
            onConfirmDelete = { reason ->
                onManageRecord(table, idTitle.first, "delete", null, reason)
                deleteDialogTarget = null
            }
        )
    }

    editAmountTarget?.let { (table, id, amtNote) ->
        RecordActionDialog(
            isDelete = false,
            editKind = RecordEditKind.AMOUNT_NOTE,
            initialTitle = Formatters.money(amtNote.first),
            initialField1 = amtNote.first.toString(),
            initialField2 = amtNote.second ?: "",
            onDismiss = { editAmountTarget = null },
            onConfirmEdit = { values, reason ->
                onManageRecord(table, id, "update", values, reason)
                editAmountTarget = null
            },
            onConfirmDelete = {}
        )
    }
}

@Composable
private fun CorrectionRow(
    title: String,
    subtitle: String,
    canEdit: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            RecordActionsInline(
                canEdit = canEdit,
                canDelete = true,
                onEditClick = onEdit,
                onDeleteClick = onDelete,
                tagPrefix = "corr"
            )
        }
    }
}
