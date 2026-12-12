package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.domain.BackupPreviewInfo
import com.example.domain.BackupSummary
import com.example.domain.BusinessInfo
import com.example.domain.CurrentUser
import com.example.domain.LastBackupMeta
import com.example.domain.RecordUpdateValues
import com.example.domain.ResetMode
import com.example.domain.RestoreOptions
import com.example.domain.SafetySnapshotMeta
import com.example.i18n.AppLang
import com.example.i18n.LocalAppLang
import com.example.i18n.StrKey
import com.example.i18n.str
import com.example.ui.components.EmptyStateBanner
import com.example.ui.components.FirozaButtonShape
import com.example.ui.components.FirozaCardShape
import com.example.ui.components.FirozaFieldShape
import com.example.ui.components.FirozaFormDialog
import com.example.ui.components.FirozaResponsivePair
import com.example.ui.components.FirozaSectionCard
import com.example.ui.components.RecordActionDialog
import com.example.ui.components.RecordActionsInline
import com.example.ui.components.RecordEditKind
import com.example.ui.components.StatusPill
import com.example.ui.components.firozaFieldColors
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    user: CurrentUser,
    businessInfo: BusinessInfo,
    lastBackupSummary: BackupSummary?,
    lastBackupMeta: LastBackupMeta?,
    safetySnapshotMeta: SafetySnapshotMeta?,
    productCount: Int,
    retailerCount: Int,
    userCount: Int,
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
    onExportSafetySnapshot: ((BackupSummary) -> Unit) -> Unit,
    onInspectBackupJson: (String) -> BackupPreviewInfo,
    onRestoreBackup: (confirmation: String, jsonText: String, options: RestoreOptions, onDone: () -> Unit) -> Unit,
    onResetAll: (confirmation: String, mode: ResetMode, onDone: () -> Unit) -> Unit,
    onRollbackSafety: (onDone: () -> Unit) -> Unit,
    onManageRecord: (table: String, id: String, action: String, values: RecordUpdateValues?, reason: String) -> Unit,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLang.current
    val semantic = LocalSemanticColors.current
    val bn = lang == AppLang.BN

    var newPassword by remember { mutableStateOf("") }
    var bizName by remember(businessInfo) { mutableStateOf(businessInfo.name) }
    var bizAddr by remember(businessInfo) { mutableStateOf(businessInfo.address) }
    var bizPhone by remember(businessInfo) { mutableStateOf(businessInfo.phone) }

    var pendingBackupJson by remember { mutableStateOf<String?>(null) }
    var loadedRestoreJson by remember { mutableStateOf("") }
    var loadedRestoreName by remember { mutableStateOf("") }
    var restorePhrase by remember { mutableStateOf("") }
    var restoreUsersOpt by remember { mutableStateOf(true) }
    var restoreSettingsOpt by remember { mutableStateOf(true) }
    var restoreRisksOpt by remember { mutableStateOf(true) }
    var restoreAuditOpt by remember { mutableStateOf(true) }
    var showRestoreConfirmDialog by remember { mutableStateOf(false) }

    var resetMode by remember { mutableStateOf(ResetMode.BUSINESS_ONLY) }
    var resetPhrase by remember { mutableStateOf("") }
    var showResetConfirmDialog by remember { mutableStateOf(false) }
    var showRollbackConfirmDialog by remember { mutableStateOf(false) }

    var activeCorrTab by remember { mutableStateOf("sales") }
    var deleteDialogTarget by remember { mutableStateOf<Pair<String, Pair<String, String>>?>(null) }
    var editAmountTarget by remember { mutableStateOf<Triple<String, String, Pair<Double, String?>>?>(null) }

    val saveBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val json = pendingBackupJson
        if (uri != null && json != null) {
            PrintAndExport.writeBytesToUri(context, uri, json.toByteArray(Charsets.UTF_8))
            onShowToast(if (bn) "ব্যাকআপ ফাইল সংরক্ষিত হয়েছে" else "Backup file saved")
        }
        pendingBackupJson = null
    }

    val openBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            loadedRestoreJson = PrintAndExport.readTextFromUri(context, uri)
            loadedRestoreName = uri.lastPathSegment?.substringAfterLast('/') ?: "backup.json"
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
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSetLang(AppLang.BN) }
                                .padding(end = 10.dp)
                        ) {
                            RadioButton(selected = lang == AppLang.BN, onClick = { onSetLang(AppLang.BN) })
                            Text("বাংলা")
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSetLang(AppLang.EN) }
                                .padding(end = 10.dp)
                        ) {
                            RadioButton(selected = lang == AppLang.EN, onClick = { onSetLang(AppLang.EN) })
                            Text("English")
                        }
                    }

                    HorizontalDivider()
                    Text(str(StrKey.changePassword), fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = newPassword,
                        onValueChange = { newPassword = it },
                        label = { Text(str(StrKey.newPassword)) },
                        supportingText = { Text(str(StrKey.passwordGuidance)) },
                        singleLine = true,
                        shape = FirozaFieldShape,
                        colors = firozaFieldColors(),
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth().testTag("settings_new_password_input")
                    )
                    Button(
                        onClick = {
                            onUpdatePassword(newPassword)
                            newPassword = ""
                        },
                        enabled = !busy && newPassword.length >= 12,
                        shape = FirozaButtonShape,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_update_password_btn")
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
                            shape = FirozaCardShape,
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                if (maxWidth >= 430.dp) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Default.Widgets,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(label, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                            Text(desc, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        OutlinedButton(
                                            onClick = {
                                                val ok = WidgetUpdater.requestPinWidget(context, receiverClass)
                                                onShowToast(
                                                    if (ok) widgetPinnedMsg
                                                    else if (lang == AppLang.BN) "হোম স্ক্রিনে লং-প্রেস করে Widgets থেকে যোগ করুন" else "Long-press home screen > Widgets to place"
                                                )
                                            },
                                            shape = FirozaButtonShape,
                                            modifier = Modifier.heightIn(min = 44.dp).testTag("settings_pin_widget_$idx")
                                        ) {
                                            Icon(Icons.Default.AddToHomeScreen, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(str(StrKey.addToHomeScreen), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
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
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val ok = WidgetUpdater.requestPinWidget(context, receiverClass)
                                                onShowToast(
                                                    if (ok) widgetPinnedMsg
                                                    else if (lang == AppLang.BN) "হোম স্ক্রিনে লং-প্রেস করে Widgets থেকে যোগ করুন" else "Long-press home screen > Widgets to place"
                                                )
                                            },
                                            shape = FirozaButtonShape,
                                            modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp).testTag("settings_pin_widget_$idx")
                                        ) {
                                            Icon(Icons.Default.AddToHomeScreen, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(str(StrKey.addToHomeScreen), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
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
                        shape = FirozaFieldShape,
                        colors = firozaFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("settings_biz_name_input")
                    )
                    OutlinedTextField(
                        value = bizAddr,
                        onValueChange = { bizAddr = it },
                        label = { Text(str(StrKey.address)) },
                        singleLine = true,
                        shape = FirozaFieldShape,
                        colors = firozaFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bizPhone,
                        onValueChange = { bizPhone = it },
                        label = { Text(str(StrKey.phone)) },
                        singleLine = true,
                        shape = FirozaFieldShape,
                        colors = firozaFieldColors(),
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
                        shape = FirozaButtonShape,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_save_biz_btn")
                    ) {
                        Text(str(StrKey.save))
                    }
                }
            }

            // Owner-only 360° Backup, Auto-Safety Rollback, Restore, Reset, Account Corrections & Audit Log
            if (user.isAdmin) {
                val restorePreview = remember(loadedRestoreJson) {
                    if (loadedRestoreJson.isBlank()) null else onInspectBackupJson(loadedRestoreJson)
                }

                // 1. 360° Full Backup Card
                FirozaSectionCard(title = str(StrKey.backup)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = str(StrKey.backupScope),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Live Database Summary Overview
                        Surface(
                            shape = FirozaCardShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = str(StrKey.liveDataOverview),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    BackupCountBadge(if (bn) "প্রোডাক্ট" else "Products", productCount)
                                    BackupCountBadge("IMEI", imeis.size)
                                    BackupCountBadge(if (bn) "ডিলার" else "Retailers", retailerCount)
                                    BackupCountBadge(if (bn) "রসিদ" else "Receipts", stockReceipts.size)
                                    BackupCountBadge(if (bn) "বিক্রি" else "Sales", sales.size)
                                    BackupCountBadge(if (bn) "মুভমেন্ট" else "Movements", movements.size)
                                    BackupCountBadge(
                                        if (bn) "আদায় ও জমা" else "Payments",
                                        retailerPayments.size + deposits.size + supplierPayments.size
                                    )
                                    BackupCountBadge(if (bn) "ইউজার" else "Users", userCount)
                                    BackupCountBadge(if (bn) "অডিট লগ" else "Audit Logs", auditLogs.size)
                                }
                            }
                        }

                        FirozaResponsivePair(
                            spacing = 8.dp,
                            first = { mod ->
                                Button(
                                    onClick = {
                                        onCreateBackupSnapshot { summary ->
                                            pendingBackupJson = summary.json
                                            saveBackupLauncher.launch("firoza-backup-${Formatters.todayIsoDhaka()}.json")
                                        }
                                    },
                                    enabled = !busy,
                                    shape = FirozaButtonShape,
                                    modifier = mod.height(48.dp).testTag("settings_export_backup_btn")
                                ) {
                                    Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(str(StrKey.downloadBackup), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            },
                            second = { mod ->
                                OutlinedButton(
                                    onClick = {
                                        onCreateBackupSnapshot { summary ->
                                            PrintAndExport.shareBackupJson(
                                                context = context,
                                                fileName = "firoza-backup-${Formatters.todayIsoDhaka()}.json",
                                                jsonText = summary.json
                                            )
                                        }
                                    },
                                    enabled = !busy,
                                    shape = FirozaButtonShape,
                                    modifier = mod.height(48.dp).testTag("settings_share_backup_btn")
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(str(StrKey.shareBackup), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        )

                        val lastExportAt = lastBackupSummary?.exportedAt ?: lastBackupMeta?.exportedAt
                        val lastTotal = lastBackupSummary?.counts?.values?.sum() ?: lastBackupMeta?.totalRecords
                        if (lastExportAt != null) {
                            Surface(
                                shape = FirozaFieldShape,
                                color = semantic.successContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = semantic.success, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = "${str(StrKey.lastSavedBackup)}: ${Formatters.formatDateTime(lastExportAt)}" +
                                            (lastTotal?.let { " ($it ${if (bn) "রেকর্ড" else "records"})" } ?: ""),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = semantic.success,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Auto-Safety Rollback Banner (when a pre-restore / pre-reset snapshot is stored)
                if (safetySnapshotMeta != null) {
                    FirozaSectionCard(
                        title = str(StrKey.safetyRollbackTitle),
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = str(StrKey.safetyRollbackDesc),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = Formatters.formatDateTime(safetySnapshotMeta.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            FirozaResponsivePair(
                                spacing = 8.dp,
                                first = { mod ->
                                    Button(
                                        onClick = { showRollbackConfirmDialog = true },
                                        enabled = !busy,
                                        shape = FirozaButtonShape,
                                        modifier = mod.heightIn(min = 44.dp).testTag("settings_rollback_safety_btn")
                                    ) {
                                        Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(str(StrKey.rollbackNow), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                },
                                second = { mod ->
                                    OutlinedButton(
                                        onClick = {
                                            onExportSafetySnapshot { summary ->
                                                pendingBackupJson = summary.json
                                                saveBackupLauncher.launch("firoza-safety-snapshot-${Formatters.todayIsoDhaka()}.json")
                                            }
                                        },
                                        enabled = !busy,
                                        shape = FirozaButtonShape,
                                        modifier = mod.heightIn(min = 44.dp)
                                    ) {
                                        Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(str(StrKey.saveSafetyFile), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            )
                        }
                    }
                }

                // 3. 360° Restore Card
                FirozaSectionCard(title = str(StrKey.restore)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(str(StrKey.restoreScope), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(str(StrKey.safetyBackup), style = MaterialTheme.typography.bodySmall, color = semantic.warning)
                        OutlinedButton(
                            onClick = { openBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                            shape = FirozaButtonShape,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_choose_restore_btn")
                        ) {
                            Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (loadedRestoreName.isBlank()) str(StrKey.chooseFile) else loadedRestoreName,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (restorePreview != null) {
                            Card(
                                shape = FirozaCardShape,
                                colors = CardDefaults.cardColors(
                                    containerColor = if (restorePreview.valid) MaterialTheme.colorScheme.surfaceContainerLow
                                    else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                                ),
                                border = BorderStroke(
                                    1.dp,
                                    if (restorePreview.valid) MaterialTheme.colorScheme.outlineVariant
                                    else MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${str(StrKey.backupPreview)} (v${restorePreview.version})",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        when (restorePreview.checksumStatus) {
                                            "verified" -> StatusPill(
                                                text = str(StrKey.integrityVerified),
                                                containerColor = semantic.successContainer,
                                                contentColor = semantic.success
                                            )
                                            "legacy" -> StatusPill(
                                                text = str(StrKey.legacyBackup),
                                                containerColor = semantic.warningContainer,
                                                contentColor = semantic.warning
                                            )
                                            else -> StatusPill(
                                                text = str(StrKey.integrityCorrupted),
                                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                                contentColor = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }

                                    if (!restorePreview.valid) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                            Text(
                                                text = restorePreview.errorMessage ?: "Invalid backup file",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    } else {
                                        if (!restorePreview.businessName.isNullOrBlank() || restorePreview.exportedAtIso.isNotBlank()) {
                                            Text(
                                                text = listOfNotNull(
                                                    restorePreview.businessName,
                                                    restorePreview.exportedAtIso.takeIf { it.isNotBlank() }?.take(19)?.replace('T', ' ')
                                                ).joinToString(" · "),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            BackupCountBadge(if (bn) "প্রোডাক্ট" else "Products", restorePreview.counts["products"] ?: 0)
                                            BackupCountBadge("IMEI", restorePreview.counts["imei_units"] ?: 0)
                                            BackupCountBadge(if (bn) "ডিলার" else "Retailers", restorePreview.counts["retailers"] ?: 0)
                                            BackupCountBadge(if (bn) "রসিদ" else "Receipts", restorePreview.counts["stock_receipts"] ?: 0)
                                            BackupCountBadge(if (bn) "বিক্রি" else "Sales", restorePreview.counts["sales"] ?: 0)
                                            BackupCountBadge(
                                                if (bn) "আদায়/জমা" else "Payments",
                                                (restorePreview.counts["retailer_payments"] ?: 0) +
                                                    (restorePreview.counts["deposits"] ?: 0) +
                                                    (restorePreview.counts["supplier_payments"] ?: 0)
                                            )
                                            if (restorePreview.hasUsers) {
                                                BackupCountBadge(if (bn) "ইউজার" else "Users", restorePreview.counts["users"] ?: 0)
                                            }
                                            if (restorePreview.hasAuditLogs) {
                                                BackupCountBadge(if (bn) "অডিট" else "Audit", restorePreview.counts["business_audit"] ?: 0)
                                            }
                                        }

                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                                        if (restorePreview.hasUsers) {
                                            RestoreOptionRow(
                                                label = str(StrKey.restoreUsersOption),
                                                checked = restoreUsersOpt,
                                                onToggle = { restoreUsersOpt = it }
                                            )
                                        }
                                        if (restorePreview.hasBusinessInfo) {
                                            RestoreOptionRow(
                                                label = str(StrKey.restoreSettingsOption),
                                                checked = restoreSettingsOpt,
                                                onToggle = { restoreSettingsOpt = it }
                                            )
                                        }
                                        if (restorePreview.hasRiskAndBlocks) {
                                            RestoreOptionRow(
                                                label = str(StrKey.restoreRiskOption),
                                                checked = restoreRisksOpt,
                                                onToggle = { restoreRisksOpt = it }
                                            )
                                        }
                                        if (restorePreview.hasAuditLogs) {
                                            RestoreOptionRow(
                                                label = str(StrKey.restoreAuditOption),
                                                checked = restoreAuditOpt,
                                                onToggle = { restoreAuditOpt = it }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = restorePhrase,
                            onValueChange = { restorePhrase = it },
                            label = { Text("${str(StrKey.confirmText)} (${FirozaRepository.RESTORE_PHRASE})") },
                            singleLine = true,
                            shape = FirozaFieldShape,
                            colors = firozaFieldColors(),
                            modifier = Modifier.fillMaxWidth().testTag("settings_restore_phrase_input")
                        )
                        Button(
                            onClick = { showRestoreConfirmDialog = true },
                            enabled = !busy && restorePreview?.valid == true && restorePhrase == FirozaRepository.RESTORE_PHRASE,
                            shape = FirozaButtonShape,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_restore_confirm_btn")
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(str(StrKey.restore))
                        }
                    }
                }

                // 4. 360° Reset Card (Business Reset vs Factory Full Reset)
                FirozaSectionCard(
                    title = str(StrKey.resetAll),
                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.22f)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        FirozaResponsivePair(
                            spacing = 8.dp,
                            first = { mod ->
                                ResetModeOptionCard(
                                    selected = resetMode == ResetMode.BUSINESS_ONLY,
                                    title = str(StrKey.resetModeBusiness),
                                    description = str(StrKey.resetBusinessDesc),
                                    onClick = { resetMode = ResetMode.BUSINESS_ONLY },
                                    modifier = mod
                                )
                            },
                            second = { mod ->
                                ResetModeOptionCard(
                                    selected = resetMode == ResetMode.FACTORY_FULL,
                                    title = str(StrKey.resetModeFactory),
                                    description = str(StrKey.resetFactoryDesc),
                                    isDanger = true,
                                    onClick = { resetMode = ResetMode.FACTORY_FULL },
                                    modifier = mod
                                )
                            }
                        )

                        Text(str(StrKey.resetWarning), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        OutlinedTextField(
                            value = resetPhrase,
                            onValueChange = { resetPhrase = it },
                            label = { Text("${str(StrKey.confirmText)} (${FirozaRepository.RESET_PHRASE})") },
                            singleLine = true,
                            shape = FirozaFieldShape,
                            colors = firozaFieldColors(),
                            modifier = Modifier.fillMaxWidth().testTag("settings_reset_phrase_input")
                        )
                        Button(
                            onClick = { showResetConfirmDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            enabled = !busy && resetPhrase == FirozaRepository.RESET_PHRASE,
                            shape = FirozaButtonShape,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_reset_confirm_btn")
                        ) {
                            Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (resetMode == ResetMode.FACTORY_FULL) str(StrKey.resetModeFactory) else str(StrKey.resetModeBusiness))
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
                                    shape = FirozaButtonShape,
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

    if (showRestoreConfirmDialog) {
        FirozaFormDialog(
            title = str(StrKey.confirmRestoreTitle),
            onDismissRequest = { showRestoreConfirmDialog = false },
            actions = {
                TextButton(
                    onClick = { showRestoreConfirmDialog = false },
                    shape = FirozaButtonShape
                ) {
                    Text(str(StrKey.cancel))
                }
                Button(
                    onClick = {
                        showRestoreConfirmDialog = false
                        onRestoreBackup(
                            restorePhrase,
                            loadedRestoreJson,
                            RestoreOptions(
                                restoreUsersAndAccess = restoreUsersOpt,
                                restoreBusinessInfoAndLang = restoreSettingsOpt,
                                restoreRiskAndBlocks = restoreRisksOpt,
                                restoreAuditLogs = restoreAuditOpt
                            )
                        ) {
                            restorePhrase = ""
                            loadedRestoreJson = ""
                            loadedRestoreName = ""
                        }
                    },
                    shape = FirozaButtonShape
                ) {
                    Text(str(StrKey.confirm))
                }
            }
        ) {
            Text(
                text = if (bn) "নির্বাচিত ব্যাকআপ ফাইল ($loadedRestoreName) থেকে ডাটা রিস্টোর করা হবে। রিস্টোর শুরুর আগে বর্তমান অবস্থার অটো-সেফটি ব্যাকআপ রাখা হবে।"
                else "Data will be restored from ($loadedRestoreName). An auto-safety snapshot of current data will be captured first.",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }

    if (showResetConfirmDialog) {
        FirozaFormDialog(
            title = str(StrKey.confirmResetTitle),
            onDismissRequest = { showResetConfirmDialog = false },
            actions = {
                TextButton(
                    onClick = { showResetConfirmDialog = false },
                    shape = FirozaButtonShape
                ) {
                    Text(str(StrKey.cancel))
                }
                Button(
                    onClick = {
                        showResetConfirmDialog = false
                        onResetAll(resetPhrase, resetMode) {
                            resetPhrase = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    shape = FirozaButtonShape
                ) {
                    Text(str(StrKey.confirm))
                }
            }
        ) {
            Text(
                text = if (resetMode == ResetMode.FACTORY_FULL) str(StrKey.resetFactoryDesc) else str(StrKey.resetBusinessDesc),
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = str(StrKey.resetWarning),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }

    if (showRollbackConfirmDialog) {
        FirozaFormDialog(
            title = str(StrKey.safetyRollbackTitle),
            onDismissRequest = { showRollbackConfirmDialog = false },
            actions = {
                TextButton(
                    onClick = { showRollbackConfirmDialog = false },
                    shape = FirozaButtonShape
                ) {
                    Text(str(StrKey.cancel))
                }
                Button(
                    onClick = {
                        showRollbackConfirmDialog = false
                        onRollbackSafety {}
                    },
                    shape = FirozaButtonShape
                ) {
                    Text(str(StrKey.rollbackNow))
                }
            }
        ) {
            Text(
                text = str(StrKey.safetyRollbackDesc),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun BackupCountBadge(label: String, count: Int) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun RestoreOptionRow(
    label: String,
    checked: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { onToggle(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = onToggle)
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ResetModeOptionCard(
    selected: Boolean,
    title: String,
    description: String,
    isDanger: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = when {
        selected && isDanger -> MaterialTheme.colorScheme.error
        selected -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    val containerColor = when {
        selected && isDanger -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
        selected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
        else -> MaterialTheme.colorScheme.surface
    }
    Card(
        shape = FirozaCardShape,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
        modifier = modifier
            .clip(FirozaCardShape)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RadioButton(selected = selected, onClick = onClick)
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isDanger && selected) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = description,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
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
        shape = FirozaCardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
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
