package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Rect
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Size
import android.view.MotionEvent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.TorchState
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.domain.ImeiCheckResult
import com.example.i18n.StrKey
import com.example.i18n.str
import com.example.ui.theme.LocalSemanticColors
import com.example.util.Formatters
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.ZoomSuggestionOptions
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.math.hypot
import kotlin.math.roundToInt

private data class DetectedOverlayBox(
    val rect: Rect,
    val isValidImei: Boolean,
    val isPotentialOnly: Boolean = false
)

private data class FrameDetectionPayload(
    val distinctImeis: List<String>,
    val numericFallback: String?,
    val hasUnreadPotentialCompanion: Boolean,
    val boxes: List<DetectedOverlayBox>
)

@Composable
fun ImeiScannerPanel(
    mode: String, // "issue" | "sale" | "return" | "receive"
    salesmanId: String,
    alreadyInCart: Set<String>,
    onValidateImei: suspend (imei: String, mode: String, salesmanId: String) -> ImeiCheckResult,
    onAccepted: (imei: String, productId: String, productName: String, sellingPrice: Double) -> Unit,
    autoStartScan: Boolean = false,
    autoStartNonce: Int = 0,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val semantic = LocalSemanticColors.current

    var scanning by remember { mutableStateOf(false) }
    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionDeniedPrompt by remember { mutableStateOf(false) }
    var manualInput by remember { mutableStateOf("") }
    var statusOk by remember { mutableStateOf<Boolean?>(null) }
    var statusMessage by remember { mutableStateOf("") }
    var lastScanTime by remember { mutableLongStateOf(0L) }
    var lastScannedCode by remember { mutableStateOf("") }
    var scanCount by remember { mutableIntStateOf(0) }

    // On-screen multi-IMEI chooser state (when 2+ distinct IMEIs are visible at the same time)
    var pendingMultiImeis by remember { mutableStateOf<List<String>>(emptyList()) }
    var lastMultiSignature by remember { mutableStateOf("") }
    var lastMultiHandledAt by remember { mutableLongStateOf(0L) }
    var potentialHoldSinceMs by remember { mutableLongStateOf(0L) }

    val okLabel = str(StrKey.imeiOk)
    val wrongLabel = str(StrKey.imeiWrong)
    val dupLabel = str(StrKey.duplicateImei)

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPerm = granted
        if (granted) {
            permissionDeniedPrompt = false
            scanning = true
        } else {
            permissionDeniedPrompt = true
            scanning = false
        }
    }

    LaunchedEffect(autoStartScan, autoStartNonce) {
        if (autoStartScan) {
            if (hasCameraPerm) {
                scanning = true
            } else {
                permLauncher.launch(Manifest.permission.CAMERA)
            }
        }
    }

    fun vibrateSuccess() {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.getSystemService(android.content.Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(android.content.Context.VIBRATOR_SERVICE) as? Vibrator
            }
            vibrator?.vibrate(VibrationEffect.createOneShot(40L, VibrationEffect.DEFAULT_AMPLITUDE))
        } catch (_: Exception) {
        }
    }

    fun submitSingleImei(imei: String, showErrors: Boolean = true) {
        if (!Formatters.isValidImeiFormat(imei)) {
            if (showErrors) {
                statusOk = false
                statusMessage = "$wrongLabel (15-digit Luhn IMEI required)"
                Formatters.vibrateError(context)
            }
            return
        }
        if (imei in alreadyInCart) {
            if (showErrors) {
                statusOk = false
                statusMessage = "$wrongLabel $dupLabel"
                Formatters.vibrateError(context)
            }
            return
        }
        scope.launch {
            val res = onValidateImei(imei, mode, salesmanId)
            if (res.ok && res.productId != null) {
                statusOk = true
                scanCount++
                statusMessage = "$okLabel · ${res.productName.orEmpty()} ($imei)"
                manualInput = ""
                vibrateSuccess()
                onAccepted(imei, res.productId, res.productName ?: "", res.sellingPrice)
            } else if (showErrors) {
                statusOk = false
                statusMessage = "$wrongLabel ${res.message}"
                Formatters.vibrateError(context)
            }
        }
    }

    fun submitMultipleImeisBatch(imeis: List<String>) {
        scope.launch {
            var added = 0
            var lastProductName = ""
            var lastError = ""
            for (imei in imeis) {
                if (imei in alreadyInCart) continue
                val res = onValidateImei(imei, mode, salesmanId)
                if (res.ok && res.productId != null) {
                    added++
                    scanCount++
                    lastProductName = res.productName.orEmpty()
                    onAccepted(imei, res.productId, res.productName ?: "", res.sellingPrice)
                } else {
                    lastError = res.message
                }
            }
            if (added > 0) {
                statusOk = true
                statusMessage = "$okLabel · $lastProductName (+$added IMEI)"
                vibrateSuccess()
            } else if (lastError.isNotBlank()) {
                statusOk = false
                statusMessage = "$wrongLabel $lastError"
                Formatters.vibrateError(context)
            }
        }
    }

    fun submitManualInput(raw: String) {
        val validList = Formatters.extractAllValidImeis(raw)
        when {
            validList.size == 1 -> submitSingleImei(validList.first(), showErrors = true)
            validList.size > 1 -> pendingMultiImeis = validList
            else -> submitSingleImei(Formatters.extractImei(raw), showErrors = true)
        }
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = manualInput,
                onValueChange = { next ->
                    val digits = next.filter { it.isDigit() }.take(15)
                    manualInput = digits
                },
                label = { Text(str(StrKey.typeImei), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                placeholder = { Text("15-digit IMEI") },
                singleLine = true,
                shape = FirozaFieldShape,
                colors = firozaFieldColors(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = {
                    if (manualInput.isNotBlank()) submitManualInput(manualInput)
                }),
                modifier = Modifier
                    .weight(1f)
                    .testTag("imei_manual_input")
            )
            Button(
                onClick = { submitManualInput(manualInput) },
                enabled = manualInput.length >= 15,
                shape = FirozaButtonShape,
                modifier = Modifier
                    .padding(top = 6.dp)
                    .height(54.dp)
                    .testTag("imei_add_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = str(StrKey.add))
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!scanning) {
                OutlinedButton(
                    onClick = {
                        pendingMultiImeis = emptyList()
                        if (hasCameraPerm) {
                            scanning = true
                        } else {
                            permLauncher.launch(Manifest.permission.CAMERA)
                        }
                    },
                    shape = FirozaButtonShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("imei_scan_toggle_btn")
                ) {
                    Icon(Icons.Default.QrCodeScanner, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(str(StrKey.scan))
                }
            } else {
                Button(
                    onClick = {
                        scanning = false
                        pendingMultiImeis = emptyList()
                    },
                    shape = FirozaButtonShape,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("imei_stop_scan_btn")
                ) {
                    Icon(Icons.Default.Stop, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("${str(StrKey.stopScan)}${if (scanCount > 0) " ($scanCount)" else ""}")
                }
            }
        }

        if (permissionDeniedPrompt && !hasCameraPerm) {
            Surface(
                color = semantic.warningContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = str(StrKey.cameraPermissionNeeded),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    OutlinedButton(
                        onClick = { permLauncher.launch(Manifest.permission.CAMERA) },
                        modifier = Modifier.testTag("grant_camera_perm_btn")
                    ) {
                        Text(str(StrKey.grantCameraPermission))
                    }
                }
            }
        }

        AnimatedVisibility(visible = scanning && hasCameraPerm) {
            CameraBarcodePreview(
                lifecycleOwner = lifecycleOwner,
                alreadyInCart = alreadyInCart,
                pendingMultiImeis = pendingMultiImeis,
                onPickOne = { chosen ->
                    val sig = pendingMultiImeis.sorted().joinToString(",")
                    lastMultiSignature = sig
                    lastMultiHandledAt = System.currentTimeMillis()
                    lastScannedCode = chosen
                    lastScanTime = System.currentTimeMillis()
                    pendingMultiImeis = emptyList()
                    submitSingleImei(chosen, showErrors = true)
                },
                onPickAll = { remaining ->
                    val sig = pendingMultiImeis.sorted().joinToString(",")
                    lastMultiSignature = sig
                    lastMultiHandledAt = System.currentTimeMillis()
                    lastScannedCode = sig
                    lastScanTime = System.currentTimeMillis()
                    pendingMultiImeis = emptyList()
                    submitMultipleImeisBatch(remaining)
                },
                onDismissRescan = {
                    lastMultiSignature = pendingMultiImeis.sorted().joinToString(",")
                    lastMultiHandledAt = System.currentTimeMillis()
                    pendingMultiImeis = emptyList()
                },
                onFrameDetected = { payload ->
                    if (pendingMultiImeis.isNotEmpty()) return@CameraBarcodePreview
                    val now = System.currentTimeMillis()
                    val imeis = payload.distinctImeis

                    when {
                        // 2+ distinct valid IMEIs in view -> pause and let user choose right on screen
                        imeis.size > 1 -> {
                            potentialHoldSinceMs = 0L
                            val sig = imeis.sorted().joinToString(",")
                            val allInCart = imeis.all { it in alreadyInCart }
                            if (sig == lastMultiSignature && now - lastMultiHandledAt < 1800L) {
                                return@CameraBarcodePreview
                            }
                            if (allInCart) {
                                if (sig != lastScannedCode || now - lastScanTime > 1200L) {
                                    lastScannedCode = sig
                                    lastScanTime = now
                                    statusOk = false
                                    statusMessage = "$wrongLabel $dupLabel"
                                    Formatters.vibrateError(context)
                                }
                            } else {
                                pendingMultiImeis = imeis
                                vibrateSuccess()
                            }
                        }

                        // Exactly 1 distinct IMEI (single barcode OR multiple identical IMEI barcodes)
                        imeis.size == 1 -> {
                            // Brief 110ms grace window ONLY if another unreadable potential barcode is also in frame
                            if (payload.hasUnreadPotentialCompanion) {
                                if (potentialHoldSinceMs == 0L) {
                                    potentialHoldSinceMs = now
                                    return@CameraBarcodePreview
                                }
                                if (now - potentialHoldSinceMs < 110L) {
                                    return@CameraBarcodePreview
                                }
                            }
                            potentialHoldSinceMs = 0L
                            val onlyImei = imeis.first()
                            if (onlyImei != lastScannedCode || now - lastScanTime > 1100L) {
                                lastScannedCode = onlyImei
                                lastScanTime = now
                                submitSingleImei(onlyImei, showErrors = true)
                            }
                        }

                        else -> {
                            potentialHoldSinceMs = 0L
                            val fb = payload.numericFallback
                            if (fb != null && (fb != lastScannedCode || now - lastScanTime > 1400L)) {
                                lastScannedCode = fb
                                lastScanTime = now
                                submitSingleImei(fb, showErrors = false)
                            }
                        }
                    }
                }
            )
        }

        if (statusOk != null && statusMessage.isNotBlank()) {
            val ok = statusOk == true
            Surface(
                color = if (ok) semantic.successContainer else MaterialTheme.colorScheme.errorContainer,
                border = BorderStroke(
                    1.dp,
                    if (ok) semantic.success else MaterialTheme.colorScheme.error
                ),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (ok) Icons.Default.CheckCircle else Icons.Default.Error,
                        contentDescription = null,
                        tint = if (ok) semantic.success else MaterialTheme.colorScheme.error
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = statusMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = if (ok) semantic.success else MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun MultiImeiPickerCard(
    imeis: List<String>,
    alreadyInCart: Set<String>,
    onPickOne: (String) -> Unit,
    onPickAll: (List<String>) -> Unit,
    onDismissRescan: () -> Unit
) {
    val semantic = LocalSemanticColors.current
    val remaining = remember(imeis, alreadyInCart) { imeis.filter { it !in alreadyInCart } }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
        tonalElevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("multi_imei_picker_card")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = str(StrKey.multipleImeisFound),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismissRescan,
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("scanner_multi_rescan_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = str(StrKey.rescan),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            imeis.forEachIndexed { idx, imei ->
                val inCart = imei in alreadyInCart
                val formatted = if (imei.length == 15) {
                    "${imei.substring(0, 6)} ${imei.substring(6, 12)} ${imei.substring(12)}"
                } else {
                    imei
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (inCart) {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    } else {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (inCart) MaterialTheme.colorScheme.outlineVariant
                        else MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = !inCart) { onPickOne(imei) }
                        .testTag("multi_imei_option_$idx")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "IMEI ${idx + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (inCart) MaterialTheme.colorScheme.onSurfaceVariant
                                else MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = formatted,
                                style = MaterialTheme.typography.titleSmall,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.SemiBold,
                                color = if (inCart) MaterialTheme.colorScheme.onSurfaceVariant
                                else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        if (inCart) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = semantic.successContainer
                            ) {
                                Text(
                                    text = str(StrKey.alreadyAddedShort),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = semantic.success,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Text(
                                    text = str(StrKey.selectImeiAction),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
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
                    onClick = onDismissRescan,
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .testTag("scanner_multi_cancel_btn")
                ) {
                    Text(str(StrKey.rescan))
                }
                if (remaining.size >= 2) {
                    FilledTonalButton(
                        onClick = { onPickAll(remaining) },
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .testTag("scanner_multi_add_all_btn")
                    ) {
                        Text("${str(StrKey.addAllImeis)} (${remaining.size})")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalGetImage::class)
@Composable
private fun CameraBarcodePreview(
    lifecycleOwner: androidx.lifecycle.LifecycleOwner,
    alreadyInCart: Set<String>,
    pendingMultiImeis: List<String>,
    onPickOne: (String) -> Unit,
    onPickAll: (List<String>) -> Unit,
    onDismissRescan: () -> Unit,
    onFrameDetected: (FrameDetectionPayload) -> Unit
) {
    val context = LocalContext.current
    val semantic = LocalSemanticColors.current
    val pausedForSelection = pendingMultiImeis.isNotEmpty()
    val latestPaused by rememberUpdatedState(pausedForSelection)
    val latestCallback by rememberUpdatedState(onFrameDetected)

    var torchEnabled by remember { mutableStateOf(false) }
    var autoZoomEnabled by remember { mutableStateOf(true) }
    var zoomRatio by remember { mutableFloatStateOf(1.25f) }
    var minZoom by remember { mutableFloatStateOf(1.0f) }
    var maxZoom by remember { mutableFloatStateOf(4.0f) }
    var hasFlash by remember { mutableStateOf(false) }
    var lastAutoZoomApplyMs by remember { mutableLongStateOf(0L) }
    var viewSize by remember { mutableStateOf(IntSize.Zero) }
    var detectedBoxes by remember { mutableStateOf<List<DetectedOverlayBox>>(emptyList()) }
    var focusPulsePoint by remember { mutableStateOf<Offset?>(null) }

    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val previewViewHolder = remember { mutableStateOf<PreviewView?>(null) }

    val controller = remember {
        LifecycleCameraController(context).apply {
            setEnabledUseCases(CameraController.IMAGE_ANALYSIS)
            isPinchToZoomEnabled = true
            isTapToFocusEnabled = true
            imageAnalysisBackpressureStrategy = ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST
            imageAnalysisResolutionSelector = ResolutionSelector.Builder()
                .setAspectRatioStrategy(AspectRatioStrategy.RATIO_16_9_FALLBACK_AUTO_STRATEGY)
                .setResolutionStrategy(
                    ResolutionStrategy(
                        Size(1920, 1080),
                        ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                    )
                )
                .build()
        }
    }

    val scanner = remember {
        val zoomOptions = ZoomSuggestionOptions.Builder { suggestedRatio ->
            val now = System.currentTimeMillis()
            if (autoZoomEnabled && !latestPaused && now - lastAutoZoomApplyMs > 280L) {
                lastAutoZoomApplyMs = now
                val target = suggestedRatio.coerceIn(minZoom, maxZoom.coerceAtMost(4.5f))
                if (target > zoomRatio + 0.14f) {
                    controller.setZoomRatio(target)
                }
                true
            } else {
                false
            }
        }
            .setMaxSupportedZoomRatio(4.5f)
            .build()

        // Focus on the real phone/logistics 1D & 2D barcode formats for maximum frame speed
        val opts = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(
                Barcode.FORMAT_CODE_128,
                Barcode.FORMAT_CODE_39,
                Barcode.FORMAT_CODE_93,
                Barcode.FORMAT_EAN_13,
                Barcode.FORMAT_EAN_8,
                Barcode.FORMAT_UPC_A,
                Barcode.FORMAT_UPC_E,
                Barcode.FORMAT_ITF,
                Barcode.FORMAT_CODABAR,
                Barcode.FORMAT_QR_CODE,
                Barcode.FORMAT_DATA_MATRIX
            )
            .enableAllPotentialBarcodes()
            .setZoomSuggestionOptions(zoomOptions)
            .build()
        BarcodeScanning.getClient(opts)
    }

    fun triggerCenterFocus() {
        val pv = previewViewHolder.value ?: return
        if (pv.width <= 0 || pv.height <= 0) return
        val cx = pv.width / 2f
        val cy = pv.height / 2f
        val point = pv.meteringPointFactory.createPoint(cx, cy, 0.14f)
        val action = FocusMeteringAction.Builder(
            point,
            FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE
        )
            .setAutoCancelDuration(3, TimeUnit.SECONDS)
            .build()
        controller.cameraControl?.startFocusAndMetering(action)
        focusPulsePoint = Offset(cx, cy)
    }

    LaunchedEffect(focusPulsePoint) {
        if (focusPulsePoint != null) {
            delay(800L)
            focusPulsePoint = null
        }
    }

    LaunchedEffect(lifecycleOwner) {
        delay(350L)
        controller.setZoomRatio(1.25f.coerceIn(minZoom, maxZoom))
        triggerCenterFocus()
        while (true) {
            delay(2400L)
            if (detectedBoxes.isEmpty() && !latestPaused) {
                triggerCenterFocus()
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val mainExecutor = ContextCompat.getMainExecutor(context)

        val zoomObserver = androidx.lifecycle.Observer<androidx.camera.core.ZoomState> { zs ->
            minZoom = zs.minZoomRatio
            maxZoom = zs.maxZoomRatio.coerceAtMost(6.0f)
            zoomRatio = zs.zoomRatio
        }
        val torchObserver = androidx.lifecycle.Observer<Int> { ts ->
            torchEnabled = (ts == TorchState.ON)
        }
        controller.zoomState.observe(lifecycleOwner, zoomObserver)
        controller.torchState.observe(lifecycleOwner, torchObserver)

        var frameCounter = 0

        val analyzer = ImageAnalysis.Analyzer { imageProxy: ImageProxy ->
            try {
                if (latestPaused) return@Analyzer
                val mediaImage = imageProxy.image ?: return@Analyzer

                val baseRot = imageProxy.imageInfo.rotationDegrees
                val imgW = imageProxy.width
                val imgH = imageProxy.height
                val uprightW = if (baseRot % 180 == 0) imgW.toFloat() else imgH.toFloat()
                val uprightH = if (baseRot % 180 == 0) imgH.toFloat() else imgW.toFloat()

                fun detectAt(rot: Int): List<Barcode> {
                    return try {
                        val input = InputImage.fromMediaImage(mediaImage, rot)
                        Tasks.await(scanner.process(input), 320L, TimeUnit.MILLISECONDS).orEmpty()
                    } catch (_: Exception) {
                        emptyList()
                    }
                }

                fun hasAnyValidImei(list: List<Barcode>): Boolean {
                    return list.any { b ->
                        val raw = b.rawValue
                        !raw.isNullOrBlank() && Formatters.extractAllValidImeis(raw).isNotEmpty()
                    }
                }

                // Pass 1: upright sensor orientation
                var winningRot = baseRot
                var winningList = detectAt(baseRot)

                // Pass 2 & 3: automatically handle upside-down (180°) and sideways (90°/270°) barcodes
                if (!hasAnyValidImei(winningList)) {
                    val rot180 = (baseRot + 180) % 360
                    val list180 = detectAt(rot180)
                    if (hasAnyValidImei(list180)) {
                        winningRot = rot180
                        winningList = list180
                    } else {
                        val sideRot = if (frameCounter % 2 == 0) {
                            (baseRot + 90) % 360
                        } else {
                            (baseRot + 270) % 360
                        }
                        val listSide = detectAt(sideRot)
                        if (hasAnyValidImei(listSide)) {
                            winningRot = sideRot
                            winningList = listSide
                        } else if (winningList.isEmpty() && list180.isNotEmpty()) {
                            winningRot = rot180
                            winningList = list180
                        } else if (winningList.isEmpty() && listSide.isNotEmpty()) {
                            winningRot = sideRot
                            winningList = listSide
                        }
                    }
                }
                frameCounter++

                val curViewW = viewSize.width.toFloat()
                val curViewH = viewSize.height.toFloat()
                val delta = (winningRot - baseRot + 360) % 360

                fun mapRectToView(src: Rect): Rect? {
                    if (curViewW <= 0f || curViewH <= 0f || uprightW <= 0f || uprightH <= 0f) return null
                    val l = src.left.toFloat()
                    val t = src.top.toFloat()
                    val r = src.right.toFloat()
                    val b = src.bottom.toFloat()
                    val (uL, uT, uR, uB) = when (delta) {
                        90 -> floatArrayOf(t, uprightH - r, b, uprightH - l)
                        180 -> floatArrayOf(uprightW - r, uprightH - b, uprightW - l, uprightH - t)
                        270 -> floatArrayOf(uprightW - b, l, uprightW - t, r)
                        else -> floatArrayOf(l, t, r, b)
                    }
                    val left = minOf(uL, uR)
                    val right = maxOf(uL, uR)
                    val top = minOf(uT, uB)
                    val bottom = maxOf(uT, uB)

                    val scale = maxOf(curViewW / uprightW, curViewH / uprightH)
                    val dx = (curViewW - uprightW * scale) / 2f
                    val dy = (curViewH - uprightH * scale) / 2f
                    return Rect(
                        (left * scale + dx).roundToInt(),
                        (top * scale + dy).roundToInt(),
                        (right * scale + dx).roundToInt(),
                        (bottom * scale + dy).roundToInt()
                    )
                }

                data class DecodedItem(
                    val raw: String,
                    val imeis: List<String>,
                    val mappedRect: Rect?,
                    val distFromCenter: Float
                )

                val centerX = curViewW / 2f
                val centerY = curViewH / 2f
                val decodedItems = mutableListOf<DecodedItem>()
                val boxes = mutableListOf<DetectedOverlayBox>()
                var hasUnreadPotentialCompanion = false

                for (barcode in winningList) {
                    val mapped = barcode.boundingBox?.let { mapRectToView(it) }
                    val raw = barcode.rawValue?.takeIf { it.isNotBlank() }
                    if (raw == null) {
                        if (mapped != null) {
                            hasUnreadPotentialCompanion = true
                            boxes.add(DetectedOverlayBox(rect = mapped, isValidImei = false, isPotentialOnly = true))
                        }
                        continue
                    }

                    val imeis = Formatters.extractAllValidImeis(raw)
                    if (mapped != null) {
                        boxes.add(DetectedOverlayBox(rect = mapped, isValidImei = imeis.isNotEmpty()))
                    }
                    val dist = if (mapped != null && curViewW > 0f && curViewH > 0f) {
                        hypot(mapped.exactCenterX() - centerX, mapped.exactCenterY() - centerY)
                    } else {
                        0f
                    }
                    decodedItems.add(
                        DecodedItem(
                            raw = raw,
                            imeis = imeis,
                            mappedRect = mapped,
                            distFromCenter = dist
                        )
                    )
                }

                // Order top-to-bottom (for predictable IMEI 1, IMEI 2 order) when multiple exist,
                // or closest to center for single-target preference.
                val distinctImeis = linkedSetOf<String>()
                decodedItems
                    .filter { it.imeis.isNotEmpty() }
                    .sortedWith(
                        compareBy<DecodedItem> { it.mappedRect?.top ?: Int.MAX_VALUE }
                            .thenBy { it.distFromCenter }
                    )
                    .forEach { item ->
                        distinctImeis.addAll(item.imeis)
                    }

                val numericFallback = if (distinctImeis.isEmpty()) {
                    decodedItems
                        .filter { it.raw.count(Char::isDigit) >= 13 }
                        .minByOrNull { it.distFromCenter }
                        ?.raw
                } else {
                    null
                }

                val payload = FrameDetectionPayload(
                    distinctImeis = distinctImeis.toList(),
                    numericFallback = numericFallback,
                    hasUnreadPotentialCompanion = hasUnreadPotentialCompanion,
                    boxes = boxes
                )

                mainExecutor.execute {
                    hasFlash = controller.cameraInfo?.hasFlashUnit() == true
                    if (boxes.isNotEmpty() || detectedBoxes.isNotEmpty()) {
                        detectedBoxes = boxes
                    }
                    latestCallback(payload)
                }
            } finally {
                imageProxy.close()
            }
        }

        controller.setImageAnalysisAnalyzer(analysisExecutor, analyzer)
        controller.bindToLifecycle(lifecycleOwner)
        onDispose {
            controller.zoomState.removeObserver(zoomObserver)
            controller.torchState.removeObserver(torchObserver)
            controller.clearImageAnalysisAnalyzer()
            controller.unbind()
            scanner.close()
            analysisExecutor.shutdown()
        }
    }

    val infinite = rememberInfiniteTransition(label = "scan_beam")
    val beamProgress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "beam_y"
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (pausedForSelection) Modifier.heightIn(min = 255.dp, max = 420.dp)
                    else Modifier.height(255.dp)
                )
                .clip(RoundedCornerShape(16.dp))
                .background(Color.Black)
                .onSizeChanged { viewSize = it }
        ) {
            AndroidView(
                factory = { ctx ->
                    PreviewView(ctx).apply {
                        this.controller = controller
                        this.scaleType = PreviewView.ScaleType.FILL_CENTER
                        this.implementationMode = PreviewView.ImplementationMode.PERFORMANCE
                        setOnTouchListener { v, event ->
                            if (event.action == MotionEvent.ACTION_UP) {
                                val pt = meteringPointFactory.createPoint(event.x, event.y, 0.12f)
                                val action = FocusMeteringAction.Builder(pt)
                                    .setAutoCancelDuration(3, TimeUnit.SECONDS)
                                    .build()
                                controller.cameraControl?.startFocusAndMetering(action)
                                focusPulsePoint = Offset(event.x, event.y)
                                v.performClick()
                            }
                            false
                        }
                        previewViewHolder.value = this
                    }
                },
                modifier = Modifier.matchParentSize()
            )

            val primaryColor = MaterialTheme.colorScheme.primary
            val successColor = semantic.success
            val warningColor = semantic.warning
            Canvas(modifier = Modifier.matchParentSize()) {
                val frameW = size.width * 0.80f
                val frameH = size.height * 0.48f
                val left = (size.width - frameW) / 2f
                val top = (size.height - frameH) / 2f
                val right = left + frameW
                val bottom = top + frameH

                drawRect(Color.Black.copy(alpha = 0.25f), Offset.Zero, androidx.compose.ui.geometry.Size(size.width, top))
                drawRect(Color.Black.copy(alpha = 0.25f), Offset(0f, bottom), androidx.compose.ui.geometry.Size(size.width, size.height - bottom))
                drawRect(Color.Black.copy(alpha = 0.25f), Offset(0f, top), androidx.compose.ui.geometry.Size(left, frameH))
                drawRect(Color.Black.copy(alpha = 0.25f), Offset(right, top), androidx.compose.ui.geometry.Size(size.width - right, frameH))

                drawRoundRect(
                    color = Color.White.copy(alpha = 0.55f),
                    topLeft = Offset(left, top),
                    size = androidx.compose.ui.geometry.Size(frameW, frameH),
                    cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                    style = Stroke(
                        width = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                    )
                )

                val bracketLen = 22.dp.toPx()
                val strokeW = 3.dp.toPx()
                drawLine(primaryColor, Offset(left, top), Offset(left + bracketLen, top), strokeW)
                drawLine(primaryColor, Offset(left, top), Offset(left, top + bracketLen), strokeW)
                drawLine(primaryColor, Offset(right, top), Offset(right - bracketLen, top), strokeW)
                drawLine(primaryColor, Offset(right, top), Offset(right, top + bracketLen), strokeW)
                drawLine(primaryColor, Offset(left, bottom), Offset(left + bracketLen, bottom), strokeW)
                drawLine(primaryColor, Offset(left, bottom), Offset(left, bottom - bracketLen), strokeW)
                drawLine(primaryColor, Offset(right, bottom), Offset(right - bracketLen, bottom), strokeW)
                drawLine(primaryColor, Offset(right, bottom), Offset(right, bottom - bracketLen), strokeW)

                if (!pausedForSelection) {
                    val beamY = top + 8.dp.toPx() + (frameH - 16.dp.toPx()) * beamProgress
                    drawLine(
                        color = Color(0xFF38BDF8).copy(alpha = 0.85f),
                        start = Offset(left + 10.dp.toPx(), beamY),
                        end = Offset(right - 10.dp.toPx(), beamY),
                        strokeWidth = 2.dp.toPx()
                    )
                }

                detectedBoxes.forEach { box ->
                    val r = box.rect
                    val boxColor = when {
                        box.isValidImei -> successColor
                        box.isPotentialOnly -> Color(0xFF38BDF8).copy(alpha = 0.7f)
                        else -> warningColor
                    }
                    drawRoundRect(
                        color = boxColor,
                        topLeft = Offset(r.left.toFloat(), r.top.toFloat()),
                        size = androidx.compose.ui.geometry.Size(r.width().toFloat(), r.height().toFloat()),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                        style = Stroke(width = if (box.isValidImei) 2.5.dp.toPx() else 1.5.dp.toPx())
                    )
                }

                focusPulsePoint?.let { pt ->
                    drawCircle(
                        color = Color.White,
                        radius = 22.dp.toPx(),
                        center = pt,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }

            // Top overlay controls: Auto-zoom + Macro Focus + Torch
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.Black.copy(alpha = 0.58f)
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { autoZoomEnabled = !autoZoomEnabled }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Default.ZoomIn,
                            contentDescription = null,
                            tint = if (autoZoomEnabled) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.65f),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${str(StrKey.autoZoom)} ${((zoomRatio * 10f).roundToInt() / 10f)}x",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.58f),
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .clickable { triggerCenterFocus() }
                            .testTag("scanner_macro_focus_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.CenterFocusStrong,
                                contentDescription = "Focus",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    if (hasFlash) {
                        Surface(
                            shape = CircleShape,
                            color = if (torchEnabled) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.58f),
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .clickable { controller.enableTorch(!torchEnabled) }
                                .testTag("scanner_torch_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (torchEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                                    contentDescription = str(StrKey.torch),
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Bottom quick zoom presets inside viewfinder
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(1.0f, 1.5f, 2.0f, 3.0f).filter { it <= maxZoom + 0.05f }.forEach { preset ->
                    val active = kotlin.math.abs(zoomRatio - preset) < 0.22f
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.58f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                autoZoomEnabled = false
                                controller.setZoomRatio(preset.coerceIn(minZoom, maxZoom))
                            }
                            .testTag("scanner_zoom_${preset}x")
                    ) {
                        Text(
                            text = if (preset % 1.0f == 0f) "${preset.toInt()}x" else "${preset}x",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // On-screen Multi-IMEI selector overlay directly inside the scanner viewport
            if (pausedForSelection) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 255.dp, max = 420.dp)
                        .background(Color.Black.copy(alpha = 0.72f))
                        .verticalScroll(rememberScrollState())
                        .padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    MultiImeiPickerCard(
                        imeis = pendingMultiImeis,
                        alreadyInCart = alreadyInCart,
                        onPickOne = onPickOne,
                        onPickAll = onPickAll,
                        onDismissRescan = onDismissRescan
                    )
                }
            }
        }

        if (maxZoom > minZoom + 0.2f) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "1x",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Slider(
                    value = zoomRatio.coerceIn(minZoom, maxZoom),
                    onValueChange = { next ->
                        autoZoomEnabled = false
                        controller.setZoomRatio(next)
                    },
                    valueRange = minZoom..maxZoom,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.weight(1f).height(28.dp)
                )
                Text(
                    text = "${maxZoom.toInt()}x",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Text(
            text = str(StrKey.tapToFocusHint),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
