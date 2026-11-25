package com.example.ui.dialogs

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.components.ModernRtlDialog
import com.example.ui.theme.*
import com.example.utils.BranchPresets
import com.example.utils.DateUtils
import com.example.utils.PersianPlateOcrEngine
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

enum class CameraScanTarget {
    ASSET_CODE,
    SERIAL_NUMBER,
    SMART_LABEL,
    ANY
}

enum class CameraScanMode(val label: String) {
    SMART_LABEL("اسکن هوشمند"),
    OCR("پلاک فارسی"),
    BARCODE("بارکد / QR")
}

enum class SmartFieldSlot(val label: String) {
    ASSET_CODE("کد اموال"),
    BRAND("برند"),
    MODEL("مدل"),
    SERIAL("سریال"),
    MAC("آدرس MAC")
}

data class SmartLabelResult(
    val assetCode: String = "",
    val serialNumber: String = "",
    val brand: String = "",
    val model: String = "",
    val macAddress: String = "",
    val detectedTokens: List<String> = emptyList(),
    val rawText: String = ""
) {
    val hasAnyData: Boolean
        get() = assetCode.isNotBlank() ||
            serialNumber.isNotBlank() ||
            brand.isNotBlank() ||
            model.isNotBlank() ||
            macAddress.isNotBlank() ||
            detectedTokens.isNotEmpty()
}

object CameraCodeParser {
    private val assetCodeRegex = Regex("""\b\d{4}\s*[/\\\-|I]\s*\d{4,}\b""")
    private val serialLabeledRegex = Regex("""(?i)(?:S/?N|SERIAL(?:\s*NO\.?)?|SER\.?\s*NO\.?|TAG)\s*[:#\-]?\s*([A-Z0-9\-/]{5,24})""")
    private val modelLabeledRegex = Regex("""(?i)(?:MODEL(?:\s*NO\.?)?|M/?N|PRODUCT(?:\s*NAME)?|TYPE)\s*[:#\-]?\s*([A-Z0-9][A-Z0-9\-\s/\.]{2,28})""")
    private val macAddressRegex = Regex("""\b([0-9A-Fa-f]{2}[:-]){5}[0-9A-Fa-f]{2}\b""")
    private val genericCodeTokenRegex = Regex("""\b[A-Z0-9][A-Z0-9\-/\.]{3,24}\b""")

    private val noiseWords = setOf(
        "INPUT", "OUTPUT", "MADE", "CHINA", "TAIWAN", "VIETNAM", "IRAN", "VOLTAGE",
        "POWER", "CLASS", "MODEL", "SERIAL", "NUMBER", "DATE", "WARNING", "CAUTION",
        "DC", "AC", "HZ", "MA", "VOLT", "FCC", "CE", "ROHS", "MANUFACTURED", "WWW", "HTTP", "HTTPS"
    )

    private val allKnownEnglishBrands: List<String> by lazy {
        BranchPresets.assetCategories
            .flatMap { BranchPresets.brandsForCategory(it) }
            .filter { !it.equals("Other", ignoreCase = true) }
            .distinct()
            .sortedByDescending { it.length }
    }

    fun normalizePersianAndPlateDigits(raw: String): String {
        return DateUtils.toEnglishDigits(raw)
            .replace('٫', '/')
            .replace('؍', '/')
            .replace('،', '/')
            .replace('\\', '/')
            .replace('–', '-')
            .replace('—', '-')
    }

    fun formatBranchCode4Digits(branchCode: String): String {
        val digits = normalizePersianAndPlateDigits(branchCode).filter { it.isDigit() }
        return when {
            digits.length >= 4 -> digits.take(4)
            digits.isNotEmpty() -> digits.padStart(4, '0')
            else -> ""
        }
    }

    fun defaultAssetCodePrefix(branchCode: String): String {
        val fourDigits = formatBranchCode4Digits(branchCode)
        return if (fourDigits.length == 4) "$fourDigits/" else ""
    }

    fun normalizeManualAssetCode(raw: String): String {
        return normalizePersianAndPlateDigits(raw)
            .trim()
            .replace(" ", "")
            .uppercase()
    }

    fun normalizeCode(raw: String, target: CameraScanTarget, branchCodeHint: String = ""): String {
        val ascii = normalizePersianAndPlateDigits(raw).trim()
        return when (target) {
            CameraScanTarget.ASSET_CODE -> {
                val clean = ascii.replace(" ", "")
                val matched = assetCodeRegex.find(clean)?.value
                    ?.replace("-", "/")
                    ?.replace("|", "/")
                    ?.replace("I", "/")
                    ?.replace(" ", "")
                if (matched != null) {
                    matched
                } else {
                    val digitsOnly = clean.filter { it.isDigit() }
                    val cleanBranch = normalizePersianAndPlateDigits(branchCodeHint).filter { it.isDigit() }.take(4)
                    if (!clean.contains("/") && cleanBranch.length == 4 && digitsOnly.startsWith(cleanBranch) && digitsOnly.length >= 8) {
                        "${digitsOnly.take(4)}/${digitsOnly.drop(4)}"
                    } else {
                        clean.uppercase()
                    }
                }
            }
            CameraScanTarget.SERIAL_NUMBER -> ascii.replace(" ", "").uppercase()
            CameraScanTarget.SMART_LABEL, CameraScanTarget.ANY -> ascii.replace(" ", "").uppercase()
        }
    }

    fun extractOcrCandidates(fullText: String, target: CameraScanTarget, branchCodeHint: String = ""): List<String> {
        val ascii = normalizePersianAndPlateDigits(fullText)
        val results = LinkedHashSet<String>()

        if (target == CameraScanTarget.ASSET_CODE || target == CameraScanTarget.ANY || target == CameraScanTarget.SMART_LABEL) {
            PersianPlateOcrEngine.extractPersianPlateCandidates(fullText, branchCodeHint).forEach {
                results.add(it)
            }
            assetCodeRegex.findAll(ascii).forEach { m ->
                val formatted = m.value
                    .replace(" ", "")
                    .replace("-", "/")
                    .replace("|", "/")
                    .replace("I", "/")
                results.add(formatted)
            }
            val cleanBranch = normalizePersianAndPlateDigits(branchCodeHint).filter { it.isDigit() }.take(4)
            if (cleanBranch.length == 4) {
                Regex("""\b${cleanBranch}\d{4,}\b""").findAll(ascii).forEach { m ->
                    val d = m.value
                    results.add("${d.take(4)}/${d.drop(4)}")
                }
            }
        }

        if (target == CameraScanTarget.SERIAL_NUMBER || target == CameraScanTarget.ANY || target == CameraScanTarget.SMART_LABEL) {
            serialLabeledRegex.findAll(ascii).forEach { m ->
                val value = m.groupValues.getOrNull(1)?.trim()?.uppercase()
                if (!value.isNullOrBlank()) results.add(value)
            }
        }

        genericCodeTokenRegex.findAll(ascii.uppercase()).forEach { m ->
            val token = m.value.trim()
            val hasDigit = token.any { it.isDigit() }
            if (hasDigit && token.length >= 5) {
                results.add(token)
            }
        }

        return results.take(8).toList()
    }

    /**
     * Extracts clean, deduplicated text snippets from dense device labels so the user
     * can interactively tap any snippet to assign it to any field with 1 tap!
     */
    fun extractInteractiveLabelTokens(
        latinText: String,
        persianPlateCandidates: List<String> = emptyList(),
        extraKnownBrands: List<String> = emptyList()
    ): List<String> {
        val tokens = LinkedHashSet<String>()

        // 1. Highest priority: Persian plate codes (e.g. 8670/3533)
        persianPlateCandidates.forEach { if (it.isNotBlank()) tokens.add(it) }

        val normalized = normalizePersianAndPlateDigits(latinText)

        // 2. MAC addresses
        macAddressRegex.findAll(normalized).forEach { tokens.add(it.value.uppercase()) }

        // 3. Explicit labeled values (Model / S/N)
        serialLabeledRegex.findAll(normalized).forEach { m ->
            m.groupValues.getOrNull(1)?.trim()?.uppercase()?.takeIf { it.length >= 4 }?.let { tokens.add(it) }
        }
        modelLabeledRegex.findAll(normalized).forEach { m ->
            m.groupValues.getOrNull(1)?.trim()?.take(28)?.takeIf { it.length >= 2 }?.let { tokens.add(it) }
        }

        // 4. Detected known brands
        val combinedBrands = (extraKnownBrands + allKnownEnglishBrands)
            .filter { it.isNotBlank() && !it.equals("Other", ignoreCase = true) }
            .distinctBy { it.lowercase() }
        combinedBrands.forEach { brand ->
            if (Regex("""(?i)\b${Regex.escape(brand)}\b""").containsMatchIn(normalized)) {
                tokens.add(brand)
            }
        }

        // 5. Meaningful clean lines & code tokens (filtering electrical specs like 220V / 50Hz / MADE IN CHINA)
        normalized.lines().forEach { rawLine ->
            val cleaned = rawLine.trim()
                .replace(Regex("""(?i)^(?:MODEL|M/?N|S/?N|SERIAL|PRODUCT|TYPE|P/?N|MAC)\s*[:#\-]?\s*"""), "")
                .trim()
            if (cleaned.length in 3..34 && !isElectricalOrNoiseLine(cleaned)) {
                tokens.add(cleaned)
            }
        }

        genericCodeTokenRegex.findAll(normalized.uppercase()).forEach { m ->
            val t = m.value.trim()
            if (t.length in 4..24 && t !in noiseWords && !isElectricalOrNoiseLine(t)) {
                tokens.add(t)
            }
        }

        return tokens.take(18).toList()
    }

    private fun isElectricalOrNoiseLine(text: String): Boolean {
        val upper = text.uppercase()
        if (upper in noiseWords) return true
        if (Regex("""^\d+(?:\.\d+)?\s*(?:V|VAC|VDC|A|MA|W|HZ|KW)$""").matches(upper)) return true
        if (upper.startsWith("MADE IN ") || upper.startsWith("INPUT:") || upper.startsWith("OUTPUT:")) return true
        if (upper.contains("100-240") || upper.contains("50/60HZ")) return true
        return false
    }

    /**
     * Smart Device Label Extractor combining ML Kit Latin OCR + Offline Persian Plate OCR.
     * Auto-fills confident fields AND preserves all detectedTokens for 1-tap user reassignment.
     */
    fun parseSmartDeviceLabel(
        fullText: String,
        branchCodeHint: String = "",
        extraKnownBrands: List<String> = emptyList(),
        persianPlateCandidates: List<String> = emptyList()
    ): SmartLabelResult {
        val normalized = normalizePersianAndPlateDigits(fullText)
        val lines = normalized.lines().map { it.trim() }.filter { it.isNotBlank() }

        // 1. Asset Code (Persian OCR candidates first, then Latin regex / branchCode match)
        val cleanBranch = normalizePersianAndPlateDigits(branchCodeHint).filter { it.isDigit() }.take(4)
        var detectedAssetCode = persianPlateCandidates.firstOrNull { it.contains("/") }.orEmpty()

        if (detectedAssetCode.isBlank()) {
            detectedAssetCode = assetCodeRegex.find(normalized)?.value
                ?.replace(" ", "")
                ?.replace("-", "/")
                ?.replace("|", "/")
                ?.replace("I", "/")
                .orEmpty()
        }
        if (detectedAssetCode.isBlank() && cleanBranch.length == 4) {
            val match = Regex("""\b${cleanBranch}\d{4,}\b""").find(normalized)?.value
            if (match != null) {
                detectedAssetCode = "${match.take(4)}/${match.drop(4)}"
            }
        }
        if (detectedAssetCode.isBlank()) {
            detectedAssetCode = persianPlateCandidates.firstOrNull().orEmpty()
        }

        // 2. MAC Address
        val detectedMac = macAddressRegex.find(normalized)?.value?.uppercase().orEmpty()

        // 3. Serial Number (labeled first)
        var detectedSerial = serialLabeledRegex.find(normalized)?.groupValues?.getOrNull(1)?.trim()?.uppercase().orEmpty()

        // 4. Brand detection
        val combinedBrands = (extraKnownBrands + allKnownEnglishBrands)
            .filter { it.isNotBlank() && !it.equals("Other", ignoreCase = true) }
            .distinctBy { it.lowercase() }
            .sortedByDescending { it.length }

        var detectedBrand = ""
        for (brand in combinedBrands) {
            val brandRegex = Regex("""(?i)\b${Regex.escape(brand)}\b""")
            if (brandRegex.containsMatchIn(normalized)) {
                detectedBrand = brand
                break
            }
        }

        // 5. Model detection
        var detectedModel = ""
        val modelMatch = modelLabeledRegex.find(normalized)?.groupValues?.getOrNull(1)?.trim()
        if (!modelMatch.isNullOrBlank()) {
            detectedModel = modelMatch
                .replace(Regex("""(?i)\b(?:S/?N|SERIAL|REV|MADE IN).*"""), "")
                .trim()
                .take(28)
        } else if (detectedBrand.isNotBlank()) {
            val brandLine = lines.firstOrNull { line ->
                line.contains(detectedBrand, ignoreCase = true)
            }
            if (brandLine != null) {
                val idx = brandLine.indexOf(detectedBrand, ignoreCase = true)
                val afterBrand = if (idx >= 0) brandLine.substring(idx + detectedBrand.length) else ""
                val candidate = Regex("""([A-Za-z0-9][A-Za-z0-9\-/\.\s]{1,22})""")
                    .find(afterBrand.trim(' ', ':', '-', '|', '/'))?.value?.trim()
                if (!candidate.isNullOrBlank() && candidate.any { it.isDigit() } && !isElectricalOrNoiseLine(candidate)) {
                    detectedModel = candidate
                }
            }
        }

        // Fallback serial only if high-confidence alphanumeric token (len >= 8, mixed letters + digits, not noise)
        if (detectedSerial.isBlank()) {
            val tokens = genericCodeTokenRegex.findAll(normalized.uppercase()).map { it.value }.toList()
            detectedSerial = tokens.firstOrNull { token ->
                token.length >= 8 &&
                    token.any { it.isDigit() } &&
                    token.any { it.isLetter() } &&
                    !isElectricalOrNoiseLine(token) &&
                    token != detectedAssetCode &&
                    token != detectedMac &&
                    !detectedModel.contains(token, ignoreCase = true) &&
                    !token.equals(detectedBrand, ignoreCase = true)
            }.orEmpty()
        }

        val allTokens = extractInteractiveLabelTokens(
            latinText = fullText,
            persianPlateCandidates = persianPlateCandidates,
            extraKnownBrands = extraKnownBrands
        )

        return SmartLabelResult(
            assetCode = detectedAssetCode,
            serialNumber = detectedSerial,
            brand = detectedBrand,
            model = detectedModel,
            macAddress = detectedMac,
            detectedTokens = allTokens,
            rawText = normalized.take(300)
        )
    }
}

@androidx.annotation.OptIn(ExperimentalGetImage::class)
@kotlin.OptIn(ExperimentalLayoutApi::class)
@Composable
fun CameraCodeScannerDialog(
    title: String,
    scanTarget: CameraScanTarget,
    branchCodeHint: String = "",
    extraKnownBrands: List<String> = emptyList(),
    initialMode: CameraScanMode = when (scanTarget) {
        CameraScanTarget.SMART_LABEL -> CameraScanMode.SMART_LABEL
        CameraScanTarget.ASSET_CODE -> CameraScanMode.OCR
        else -> CameraScanMode.BARCODE
    },
    onCodeScanned: (String) -> Unit = {},
    onSmartLabelScanned: ((SmartLabelResult) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val themeExtras = LocalThemeExtras.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var scanMode by remember { mutableStateOf(initialMode) }
    var torchEnabled by remember { mutableStateOf(false) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var ocrCandidates by remember { mutableStateOf<List<String>>(emptyList()) }
    var smartResult by remember { mutableStateOf(SmartLabelResult()) }
    var isReviewingSmartScan by remember { mutableStateOf(false) }
    var activeFieldSlot by remember { mutableStateOf(SmartFieldSlot.ASSET_CODE) }
    var isAnalyzingFrame by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf<String?>(null) }

    val delivered = remember { AtomicBoolean(false) }
    val captureRequested = remember { AtomicBoolean(false) }
    val lastPersianOcrTs = remember { AtomicLong(0L) }
    val currentModeRef = rememberUpdatedState(scanMode)
    val isReviewingRef = rememberUpdatedState(isReviewingSmartScan)
    val onCodeScannedRef = rememberUpdatedState(onCodeScanned)
    val onSmartLabelRef = rememberUpdatedState(onSmartLabelScanned)

    val barcodeScanner = remember { BarcodeScanning.getClient() }
    val textRecognizer = remember { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }
    val persianOcrEngine = remember(context) { PersianPlateOcrEngine(context) }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose {
            try {
                barcodeScanner.close()
                textRecognizer.close()
                persianOcrEngine.release()
                analysisExecutor.shutdown()
            } catch (_: Exception) {
            }
        }
    }

    val visibleModes = remember(onSmartLabelScanned) {
        if (onSmartLabelScanned != null) {
            listOf(CameraScanMode.SMART_LABEL, CameraScanMode.OCR, CameraScanMode.BARCODE)
        } else {
            listOf(CameraScanMode.OCR, CameraScanMode.BARCODE)
        }
    }

    fun assignTokenToSlot(slot: SmartFieldSlot, token: String) {
        val clean = token.trim()
        smartResult = when (slot) {
            SmartFieldSlot.ASSET_CODE -> smartResult.copy(
                assetCode = CameraCodeParser.normalizeCode(clean, CameraScanTarget.ASSET_CODE, branchCodeHint)
            )
            SmartFieldSlot.BRAND -> smartResult.copy(brand = clean)
            SmartFieldSlot.MODEL -> smartResult.copy(model = clean)
            SmartFieldSlot.SERIAL -> smartResult.copy(serialNumber = clean.replace(" ", "").uppercase())
            SmartFieldSlot.MAC -> smartResult.copy(macAddress = clean.replace(" ", "").uppercase())
        }
        // Auto-advance to the next empty slot for super fast workflow!
        val nextEmpty = SmartFieldSlot.entries.firstOrNull { candidateSlot ->
            when (candidateSlot) {
                SmartFieldSlot.ASSET_CODE -> smartResult.assetCode.isBlank()
                SmartFieldSlot.BRAND -> smartResult.brand.isBlank()
                SmartFieldSlot.MODEL -> smartResult.model.isBlank()
                SmartFieldSlot.SERIAL -> smartResult.serialNumber.isBlank()
                SmartFieldSlot.MAC -> false
            }
        }
        if (nextEmpty != null) activeFieldSlot = nextEmpty
    }

    ModernRtlDialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .widthIn(max = 580.dp)
                .fillMaxHeight(0.90f)
                .testTag("camera_scanner_dialog"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF071626))
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(themeExtras.palette.headerStart)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = BrandTealContainer)
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (hasCameraPermission && boundCamera?.cameraInfo?.hasFlashUnit() == true) {
                            IconButton(
                                onClick = {
                                    torchEnabled = !torchEnabled
                                    boundCamera?.cameraControl?.enableTorch(torchEnabled)
                                }
                            ) {
                                Icon(
                                    imageVector = if (torchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                                    contentDescription = "چراغ قوه دوربین",
                                    tint = if (torchEnabled) Color(0xFFFBBF24) else Color.White
                                )
                            }
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "بستن دوربین", tint = Color.White)
                        }
                    }
                }

                // Mode Switcher Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0A2239))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    visibleModes.forEach { mode ->
                        val selected = scanMode == mode
                        FilterChip(
                            selected = selected,
                            onClick = {
                                scanMode = mode
                                isReviewingSmartScan = false
                                ocrCandidates = emptyList()
                            },
                            label = {
                                Text(
                                    mode.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = when (mode) {
                                        CameraScanMode.SMART_LABEL -> Icons.Rounded.AutoAwesome
                                        CameraScanMode.BARCODE -> Icons.Rounded.QrCodeScanner
                                        CameraScanMode.OCR -> Icons.Rounded.DocumentScanner
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = Color.White.copy(alpha = 0.08f),
                                labelColor = Color.White.copy(alpha = 0.85f),
                                iconColor = BrandTealContainer,
                                selectedContainerColor = BrandTealSecondary,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (isReviewingSmartScan && onSmartLabelScanned != null) {
                    // ==================== INTERACTIVE FIELD MAPPING REVIEW PANEL ====================
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.background),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.TouchApp,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "فیلد مورد نظر را لمس کنید و سپس روی متن درست از لیست زیر بزنید تا دقیق پر شود.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        // 5 Interactive Target Field Cards
                        item {
                            Text(
                                text = "فیلدهای آماده ثبت در فرم:",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                SmartFieldSlot.entries.forEach { slot ->
                                    val value = when (slot) {
                                        SmartFieldSlot.ASSET_CODE -> smartResult.assetCode
                                        SmartFieldSlot.BRAND -> smartResult.brand
                                        SmartFieldSlot.MODEL -> smartResult.model
                                        SmartFieldSlot.SERIAL -> smartResult.serialNumber
                                        SmartFieldSlot.MAC -> smartResult.macAddress
                                    }
                                    val isSelected = activeFieldSlot == slot
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { activeFieldSlot = slot }
                                            .testTag("smart_slot_${slot.name.lowercase()}")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (value.isNotBlank()) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                                    contentDescription = null,
                                                    tint = if (value.isNotBlank()) StatusSuccess else MaterialTheme.colorScheme.outline,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = slot.label,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                                    Text(
                                                        text = value.ifBlank { "انتخاب نشده" },
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontFamily = if (value.isNotBlank()) JetBrainsMonoFontFamily else VazirmatnFontFamily,
                                                        fontWeight = if (value.isNotBlank()) FontWeight.Bold else FontWeight.Normal,
                                                        color = if (value.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                if (value.isNotBlank()) {
                                                    IconButton(
                                                        onClick = {
                                                            smartResult = when (slot) {
                                                                SmartFieldSlot.ASSET_CODE -> smartResult.copy(assetCode = "")
                                                                SmartFieldSlot.BRAND -> smartResult.copy(brand = "")
                                                                SmartFieldSlot.MODEL -> smartResult.copy(model = "")
                                                                SmartFieldSlot.SERIAL -> smartResult.copy(serialNumber = "")
                                                                SmartFieldSlot.MAC -> smartResult.copy(macAddress = "")
                                                            }
                                                            activeFieldSlot = slot
                                                        },
                                                        modifier = Modifier.size(28.dp)
                                                    ) {
                                                        Icon(
                                                            Icons.Rounded.Close,
                                                            contentDescription = "پاک کردن",
                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // All Detected Text Snippets for 1-Tap Assignment
                        item {
                            Text(
                                text = "متن‌های خوانده‌شده | لمس کنید تا در «${activeFieldSlot.label}» قرار گیرد:",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            if (smartResult.detectedTokens.isEmpty()) {
                                Text(
                                    text = "متنی از تصویر استخراج نشد. دکمه «اسکن مجدد» را لمس کنید.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        smartResult.detectedTokens.forEach { token ->
                                            val alreadyAssigned = token.equals(smartResult.assetCode, ignoreCase = true) ||
                                                token.equals(smartResult.brand, ignoreCase = true) ||
                                                token.equals(smartResult.model, ignoreCase = true) ||
                                                token.equals(smartResult.serialNumber, ignoreCase = true) ||
                                                token.equals(smartResult.macAddress, ignoreCase = true)
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (alreadyAssigned) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (alreadyAssigned) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                                                ),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable { assignTokenToSlot(activeFieldSlot, token) }
                                            ) {
                                                Text(
                                                    text = token,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Bottom Action Bar for Review Mode
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { isReviewingSmartScan = false },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("اسکن برچسب دیگر", style = MaterialTheme.typography.labelMedium)
                            }
                            Button(
                                onClick = {
                                    if (delivered.compareAndSet(false, true)) {
                                        onSmartLabelScanned(smartResult)
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .weight(1.2f)
                                    .heightIn(min = 48.dp)
                                    .testTag("confirm_smart_scan_btn")
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("ثبت در فرم تجهیز", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    // ==================== LIVE CAMERA PREVIEW AREA ====================
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .background(Color.Black),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!hasCameraPermission) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NoPhotography,
                                    contentDescription = null,
                                    tint = BrandTealContainer,
                                    modifier = Modifier.size(52.dp)
                                )
                                Text(
                                    text = "دسترسی دوربین برای اسکن برچسب، بارکد و پلاک اموال نیاز است",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    textAlign = TextAlign.Center,
                                    fontWeight = FontWeight.Bold
                                )
                                Button(
                                    onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandTealSecondary)
                                ) {
                                    Icon(Icons.Rounded.CameraAlt, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("اعطای دسترسی دوربین")
                                }
                            }
                        } else if (cameraError != null) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = StatusWarning, modifier = Modifier.size(44.dp))
                                Text(
                                    text = cameraError ?: "خطا در راه‌اندازی دوربین",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White,
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            AndroidView(
                                modifier = Modifier.fillMaxSize(),
                                factory = { ctx ->
                                    val previewView = PreviewView(ctx).apply {
                                        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                                    }
                                    val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                                    cameraProviderFuture.addListener({
                                        try {
                                            val cameraProvider = cameraProviderFuture.get()
                                            val preview = Preview.Builder().build().also {
                                                it.surfaceProvider = previewView.surfaceProvider
                                            }
                                            val imageAnalysis = ImageAnalysis.Builder()
                                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                                .build()

                                            imageAnalysis.setAnalyzer(analysisExecutor) { imageProxy ->
                                                val mediaImage = imageProxy.image
                                                if (mediaImage == null || delivered.get() || isReviewingRef.value) {
                                                    imageProxy.close()
                                                    return@setAnalyzer
                                                }
                                                val rotation = imageProxy.imageInfo.rotationDegrees
                                                val inputImage = InputImage.fromMediaImage(mediaImage, rotation)
                                                val manualCapture = captureRequested.getAndSet(false)

                                                when (currentModeRef.value) {
                                                    CameraScanMode.BARCODE -> {
                                                        barcodeScanner.process(inputImage)
                                                            .addOnSuccessListener { barcodes ->
                                                                val raw = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue
                                                                if (!raw.isNullOrBlank()) {
                                                                    val normalized = CameraCodeParser.normalizeCode(raw, scanTarget, branchCodeHint)
                                                                    if (onSmartLabelRef.value != null && scanTarget == CameraScanTarget.SMART_LABEL) {
                                                                        ContextCompat.getMainExecutor(ctx).execute {
                                                                            smartResult = smartResult.copy(
                                                                                assetCode = if (normalized.contains("/")) normalized else smartResult.assetCode,
                                                                                serialNumber = if (!normalized.contains("/")) normalized else smartResult.serialNumber,
                                                                                detectedTokens = (listOf(normalized) + smartResult.detectedTokens).distinct()
                                                                            )
                                                                            isReviewingSmartScan = true
                                                                        }
                                                                    } else if (delivered.compareAndSet(false, true)) {
                                                                        ContextCompat.getMainExecutor(ctx).execute {
                                                                            onCodeScannedRef.value(normalized)
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                            .addOnCompleteListener { imageProxy.close() }
                                                    }

                                                    CameraScanMode.OCR -> {
                                                        // Dual Engine: Offline Persian Tesseract OCR (for green/black Persian plates!) + ML Kit Latin fallback
                                                        val now = System.currentTimeMillis()
                                                        val shouldRunPersian = manualCapture || (now - lastPersianOcrTs.get() >= 550L)
                                                        var persianCandidates = emptyList<String>()
                                                        if (shouldRunPersian) {
                                                            lastPersianOcrTs.set(now)
                                                            val frameBitmap: Bitmap? = try {
                                                                imageProxy.toBitmap()
                                                            } catch (_: Throwable) {
                                                                null
                                                            }
                                                            if (frameBitmap != null) {
                                                                persianCandidates = persianOcrEngine.recognizePersianPlate(
                                                                    frameBitmap = frameBitmap,
                                                                    rotationDegrees = rotation,
                                                                    branchCodeHint = branchCodeHint,
                                                                    wideSmartMode = false
                                                                ).plateCandidates
                                                                frameBitmap.recycle()
                                                            }
                                                        }

                                                        textRecognizer.process(inputImage)
                                                            .addOnSuccessListener { visionText ->
                                                                val latinCandidates = CameraCodeParser.extractOcrCandidates(
                                                                    visionText.text,
                                                                    scanTarget,
                                                                    branchCodeHint
                                                                )
                                                                val merged = (persianCandidates + latinCandidates).distinct().take(6)
                                                                if (merged.isNotEmpty()) {
                                                                    ContextCompat.getMainExecutor(ctx).execute {
                                                                        ocrCandidates = merged
                                                                        isAnalyzingFrame = false
                                                                    }
                                                                } else if (manualCapture) {
                                                                    ContextCompat.getMainExecutor(ctx).execute {
                                                                        isAnalyzingFrame = false
                                                                    }
                                                                }
                                                            }
                                                            .addOnCompleteListener { imageProxy.close() }
                                                    }

                                                    CameraScanMode.SMART_LABEL -> {
                                                        // On manual capture OR throttled interval, run BOTH Persian Plate OCR & ML Kit Latin OCR
                                                        val now = System.currentTimeMillis()
                                                        val runFullPass = manualCapture || (now - lastPersianOcrTs.get() >= 900L)
                                                        if (!runFullPass) {
                                                            imageProxy.close()
                                                            return@setAnalyzer
                                                        }
                                                        lastPersianOcrTs.set(now)

                                                        val frameBitmap: Bitmap? = try {
                                                            imageProxy.toBitmap()
                                                        } catch (_: Throwable) {
                                                            null
                                                        }
                                                        val persianCandidates = if (frameBitmap != null) {
                                                            val res = persianOcrEngine.recognizePersianPlate(
                                                                frameBitmap = frameBitmap,
                                                                rotationDegrees = rotation,
                                                                branchCodeHint = branchCodeHint,
                                                                wideSmartMode = true
                                                            ).plateCandidates
                                                            frameBitmap.recycle()
                                                            res
                                                        } else {
                                                            emptyList()
                                                        }

                                                        textRecognizer.process(inputImage)
                                                            .addOnSuccessListener { visionText ->
                                                                val parsed = CameraCodeParser.parseSmartDeviceLabel(
                                                                    fullText = visionText.text,
                                                                    branchCodeHint = branchCodeHint,
                                                                    extraKnownBrands = extraKnownBrands,
                                                                    persianPlateCandidates = persianCandidates
                                                                )
                                                                if (parsed.hasAnyData || manualCapture) {
                                                                    ContextCompat.getMainExecutor(ctx).execute {
                                                                        val mergedTokens = (parsed.detectedTokens + smartResult.detectedTokens).distinct().take(20)
                                                                        smartResult = SmartLabelResult(
                                                                            assetCode = smartResult.assetCode.ifBlank { parsed.assetCode },
                                                                            serialNumber = smartResult.serialNumber.ifBlank { parsed.serialNumber },
                                                                            brand = smartResult.brand.ifBlank { parsed.brand },
                                                                            model = smartResult.model.ifBlank { parsed.model },
                                                                            macAddress = smartResult.macAddress.ifBlank { parsed.macAddress },
                                                                            detectedTokens = mergedTokens,
                                                                            rawText = parsed.rawText.ifBlank { smartResult.rawText }
                                                                        )
                                                                        isAnalyzingFrame = false
                                                                        if (manualCapture) {
                                                                            isReviewingSmartScan = true
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                            .addOnCompleteListener { imageProxy.close() }
                                                    }
                                                }
                                            }

                                            cameraProvider.unbindAll()
                                            boundCamera = cameraProvider.bindToLifecycle(
                                                lifecycleOwner,
                                                CameraSelector.DEFAULT_BACK_CAMERA,
                                                preview,
                                                imageAnalysis
                                            )
                                        } catch (e: Exception) {
                                            Log.e("CameraScanner", "Camera bind failed", e)
                                            cameraError = "دوربین در این دستگاه در دسترس نیست یا توسط برنامه دیگری اشغال شده است."
                                        }
                                    }, ContextCompat.getMainExecutor(ctx))
                                    previewView
                                }
                            )

                            // Scanning Target Reticle Overlay
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.88f)
                                    .height(if (scanMode == CameraScanMode.SMART_LABEL) 210.dp else 128.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .border(2.5.dp, BrandTealContainer, RoundedCornerShape(18.dp))
                                    .background(Color.Transparent)
                            )

                            if (isAnalyzingFrame) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color.Black.copy(alpha = 0.72f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            color = BrandTealContainer,
                                            strokeWidth = 2.dp
                                        )
                                        Text(
                                            text = "در حال تحلیل تصویر و خوانش ارقام فارسی...",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Bottom Guidance & Controls Panel
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF0A2239))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (scanMode == CameraScanMode.SMART_LABEL && onSmartLabelScanned != null) {
                            if (smartResult.hasAnyData) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (smartResult.assetCode.isNotBlank()) item { SmartTagPill("کد اموال", smartResult.assetCode) }
                                        if (smartResult.brand.isNotBlank()) item { SmartTagPill("برند", smartResult.brand) }
                                        if (smartResult.model.isNotBlank()) item { SmartTagPill("مدل", smartResult.model) }
                                        if (smartResult.serialNumber.isNotBlank()) item { SmartTagPill("سریال", smartResult.serialNumber) }
                                        if (smartResult.macAddress.isNotBlank()) item { SmartTagPill("MAC", smartResult.macAddress) }
                                    }
                                }
                            } else {
                                Text(
                                    text = "پلاک فارسی یا برچسب مشخصات دستگاه را داخل کادر قرار دهید و دکمه «ثبت و انتخاب فیلدها» را بزنید.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.88f),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        isAnalyzingFrame = true
                                        captureRequested.set(true)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandTealSecondary),
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .heightIn(min = 48.dp)
                                        .testTag("capture_smart_frame_btn")
                                ) {
                                    Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("ثبت و انتخاب فیلدها", fontWeight = FontWeight.Bold)
                                }
                                if (smartResult.hasAnyData) {
                                    OutlinedButton(
                                        onClick = { isReviewingSmartScan = true },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, BrandTealContainer),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                        modifier = Modifier
                                            .weight(0.9f)
                                            .heightIn(min = 48.dp)
                                    ) {
                                        Text("تخصیص دستی", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        } else if (scanMode == CameraScanMode.OCR) {
                            if (ocrCandidates.isNotEmpty()) {
                                Text(
                                    text = "کد پلاک شناسایی‌شده | برای ثبت لمس کنید:",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = BrandTealContainer,
                                    fontWeight = FontWeight.Bold
                                )
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(ocrCandidates) { candidate ->
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = BrandTealSecondary,
                                                border = BorderStroke(1.dp, BrandTealContainer),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable {
                                                        if (delivered.compareAndSet(false, true)) {
                                                            onCodeScanned(
                                                                CameraCodeParser.normalizeCode(candidate, scanTarget, branchCodeHint)
                                                            )
                                                        }
                                                    }
                                            ) {
                                                Text(
                                                    text = candidate,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White,
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                Text(
                                    text = "پلاک اموال با اعداد فارسی یا انگلیسی را افقی داخل کادر بگیرید تا با موتور OCR فارسی خوانده شود.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.88f),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Button(
                                onClick = {
                                    isAnalyzingFrame = true
                                    captureRequested.set(true)
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = BrandTealSecondary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 46.dp)
                            ) {
                                Icon(Icons.Rounded.DocumentScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("خوانش فوری پلاک فارسی", fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Text(
                                text = "دوربین را مقابل بارکد پلاک اموال یا بارکد شماره سریال قرار دهید تا خودکار خوانده شود.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.88f),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SmartTagPill(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = BrandTealSecondary.copy(alpha = 0.28f),
        border = BorderStroke(1.dp, BrandTealContainer.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$label:",
                style = MaterialTheme.typography.labelSmall,
                color = BrandTealContainer
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}
