package com.example.ui.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entities.Assets
import com.example.data.local.entities.LocationEntity
import com.example.ui.components.CategoryGridPickerField
import com.example.ui.components.CompactAutocompleteField
import com.example.ui.components.CompactFieldLabel
import com.example.ui.components.CompactFormCard
import com.example.ui.components.CompactIpModeAndHostNameSection
import com.example.ui.components.CompactPickerField
import com.example.ui.components.CompactTextField
import com.example.ui.components.CompactWrapChipGroup
import com.example.ui.components.ModernFullScreenModal
import com.example.ui.components.PatchPanelPortPickerField
import com.example.ui.components.PickerOptionItem
import com.example.ui.components.SearchableEmployeePicker
import com.example.ui.components.SearchablePickerSheet
import com.example.ui.components.SubTypeGridPickerField
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalThemeExtras
import com.example.utils.BranchPresets
import com.example.utils.DateUtils
import com.example.viewmodel.AppViewModel

private data class HardwareSpecSheetSpec(
    val title: String,
    val hwGroup: String,
    val options: List<String>,
    val selectedValue: String,
    val quickAddLabel: String,
    val onSelect: (String) -> Unit
)

private enum class AssetFormStep(
    val index: Int,
    val numberFa: String,
    val label: String
) {
    IDENTIFICATION(0, "۱", "شناسایی"),
    SPECS(1, "۲", "فنی"),
    SERIAL_NETWORK(2, "۳", "شبکه"),
    CUSTODY(3, "۴", "تحویل")
}

@Composable
fun AssetEditDialog(
    initialAsset: Assets,
    viewModel: AppViewModel,
    onDismiss: () -> Unit
) {
    val activeBranch by viewModel.activeBranch.collectAsStateWithLifecycle()
    val allAssets by viewModel.allAssets.collectAsStateWithLifecycle()
    val allEmployees by viewModel.allEmployees.collectAsStateWithLifecycle()
    val allLocations by viewModel.allLocations.collectAsStateWithLifecycle()
    val allNodes by viewModel.allBranchNodes.collectAsStateWithLifecycle()
    val allOptions by viewModel.allOptions.collectAsStateWithLifecycle()
    val extras = LocalThemeExtras.current

    val isNew = initialAsset.id == 0L
    val branchCodeDigits = remember(activeBranch?.branchCode) {
        DateUtils.toEnglishDigits(activeBranch?.branchCode.orEmpty()).filter { it.isDigit() }.take(4)
    }
    val secondaryBranchCodeDigits = remember(activeBranch?.secondaryBranchCode) {
        DateUtils.toEnglishDigits(activeBranch?.secondaryBranchCode.orEmpty()).filter { it.isDigit() }.take(4)
    }

    val (normalizedInitCategory, normalizedInitSubType) = remember(initialAsset.id, initialAsset.category, initialAsset.computerType) {
        val rawCat = initialAsset.category.ifBlank { "کامپیوتر" }
        val (c, s) = BranchPresets.normalizeCategoryAndSubType(rawCat, initialAsset.computerType)
        val finalCat = c.ifBlank { "کامپیوتر" }
        val finalSub = s.ifBlank { BranchPresets.subTypesForCategory(finalCat).firstOrNull().orEmpty() }
        finalCat to finalSub
    }

    var hasAssetTag by remember(initialAsset.id, initialAsset.hasAssetTag) {
        mutableStateOf(initialAsset.hasAssetTag)
    }

    val (initPrefix, initSuffix) = remember(initialAsset.id, initialAsset.assetCode, branchCodeDigits) {
        val cleaned = CameraCodeParser.normalizePersianAndPlateDigits(initialAsset.assetCode).replace(" ", "")
        when {
            cleaned.isBlank() || cleaned.startsWith("NT-", ignoreCase = true) -> branchCodeDigits to ""
            cleaned.contains("/") -> {
                val p = cleaned.substringBefore("/").filter { it.isDigit() }.take(4)
                val s = cleaned.substringAfter("/")
                p.ifBlank { branchCodeDigits } to s
            }
            cleaned.length >= 4 && cleaned.take(4).all { it.isDigit() } -> {
                cleaned.take(4) to cleaned.drop(4)
            }
            else -> branchCodeDigits to cleaned
        }
    }
    var assetCodePrefix by remember(initialAsset.id, initialAsset.assetCode) {
        mutableStateOf(initPrefix)
    }
    var assetCodeSuffix by remember(initialAsset.id, initialAsset.assetCode) {
        mutableStateOf(initSuffix)
    }
    val suffixFocusRequester = remember { FocusRequester() }

    LaunchedEffect(branchCodeDigits, hasAssetTag) {
        if (isNew && hasAssetTag && assetCodePrefix.isBlank() && branchCodeDigits.isNotEmpty()) {
            assetCodePrefix = branchCodeDigits
        }
    }

    var category by remember { mutableStateOf(normalizedInitCategory) }
    var subType by remember { mutableStateOf(normalizedInitSubType) }
    var brand by remember { mutableStateOf(initialAsset.brand) }
    var model by remember { mutableStateOf(initialAsset.model) }
    var serialNumber by remember { mutableStateOf(initialAsset.serialNumber) }

    var activeCameraScanTarget by remember { mutableStateOf<CameraScanTarget?>(null) }

    // Hardware & category-specific fields
    var screenSize by remember { mutableStateOf(initialAsset.screenSize) }
    var cpuType by remember { mutableStateOf(initialAsset.cpuType) }
    var cpuSeries by remember { mutableStateOf(initialAsset.cpuSeries) }
    var ramSize by remember { mutableStateOf(initialAsset.ramSize) }
    var storageDetails by remember { mutableStateOf(initialAsset.storageDetails) }
    var motherboard by remember { mutableStateOf(initialAsset.motherboard) }
    var caseName by remember { mutableStateOf(initialAsset.caseName) }
    var powerRating by remember { mutableStateOf(initialAsset.powerRating) }

    val branchSecondarySubnet = activeBranch?.secondarySubnetPrefix.orEmpty().trim()
    val initialDefaultDhcp = remember(initialAsset.id) {
        if (!isNew) {
            BranchPresets.isDhcpMode(initialAsset.ipMode, initialAsset.ipAddress)
        } else if (initialAsset.ipAddress.isNotBlank()) {
            BranchPresets.isDhcpMode(initialAsset.ipMode, initialAsset.ipAddress)
        } else {
            BranchPresets.defaultIpModeForAsset(normalizedInitCategory, normalizedInitSubType) == BranchPresets.IP_MODE_DHCP
        }
    }

    // Network fields
    var isNetworkEnabled by remember {
        mutableStateOf(
            initialAsset.isNetworkEnabled ||
                initialAsset.ipAddress.isNotBlank() ||
                initialAsset.secondaryIpAddress.isNotBlank() ||
                initialAsset.networkNode.isNotBlank() ||
                initialAsset.hostName.isNotBlank() ||
                (isNew && BranchPresets.isNetworkDefaultCategory(normalizedInitCategory, normalizedInitSubType))
        )
    }
    var isDhcpMode by remember { mutableStateOf(initialDefaultDhcp) }
    var networkNode by remember { mutableStateOf(initialAsset.networkNode) }
    var hostName by remember { mutableStateOf(initialAsset.hostName) }
    var ipAddress by remember {
        mutableStateOf(
            if (initialAsset.ipAddress.isNotBlank()) BranchPresets.normalizeIpValue(initialAsset.ipAddress)
            else if (initialDefaultDhcp) BranchPresets.DHCP_IP_VALUE
            else ""
        )
    }
    var secondaryIpAddress by remember { mutableStateOf(initialAsset.secondaryIpAddress) }
    var macAddress by remember { mutableStateOf(initialAsset.macAddress) }

    // Assignment & Status
    var status by remember { mutableStateOf(initialAsset.status.ifBlank { "موجود در انبار" }) }
    var selectedEmployeeId by remember { mutableStateOf(initialAsset.currentEmployeeId) }
    var selectedEmployeeName by remember { mutableStateOf(initialAsset.currentEmployeeName) }
    val selectedEmployee = remember(selectedEmployeeId, allEmployees) {
        allEmployees.find { it.id == selectedEmployeeId }
    }
    var selectedLocation by remember {
        mutableStateOf(
            initialAsset.currentLocationName.ifBlank {
                allLocations.firstOrNull()?.name ?: "فناوری اطلاعات"
            }
        )
    }
    var showLocationSheet by remember { mutableStateOf(false) }
    var showStatusSheet by remember { mutableStateOf(false) }
    var activeHardwareSheet by remember { mutableStateOf<HardwareSpecSheetSpec?>(null) }
    var notes by remember { mutableStateOf(initialAsset.notes) }

    // Category / subtype flags (v1.6 11-category standard)
    val isPcCase = category == "کامپیوتر" && subType == "کیس"
    val isServer = category == "کامپیوتر" && subType == "سرور"
    val isVoip = BranchPresets.isVoipPhone(category, subType)
    val isTv = category == "نظارتی" && subType == "تلویزیون"
    val isStorageCat = category == "ذخیره‌ساز"
    val isUpsCat = category == "یو‌پی‌اس"
    val canHaveSecondaryIp = BranchPresets.supportsDualIp(category, subType)
    val canHaveHostName = BranchPresets.supportsHostName(category, subType)
    val showSecondaryIpField = canHaveSecondaryIp && !isDhcpMode && (branchSecondarySubnet.isNotBlank() || secondaryIpAddress.isNotBlank())

    // Build list of free nodes + Pass-Through shareable nodes (PC <-> VoIP Phone)
    val assetsByNodeCode = remember(allAssets, initialAsset.id) {
        allAssets
            .filter { it.id != initialAsset.id && it.networkNode.isNotBlank() }
            .groupBy { it.networkNode.trim().uppercase() }
    }
    val selectableNodes = remember(allNodes, assetsByNodeCode, initialAsset.networkNode, category, subType) {
        val currentIsVoip = BranchPresets.isVoipPhone(category, subType)
        val currentSupportsPassThrough = BranchPresets.supportsVoipPassThrough(category)
        allNodes.mapNotNull { node ->
            val code = node.nodeCode.trim().uppercase()
            val others = assetsByNodeCode[code].orEmpty()
            val isOwnCurrent = code.equals(initialAsset.networkNode.trim(), ignoreCase = true)
            when {
                node.status == "idle" && others.isEmpty() -> node to ""
                isOwnCurrent -> {
                    val partnerTag = when {
                        others.any { BranchPresets.isVoipPhone(it.category, it.computerType) } -> "VoIP"
                        others.any { BranchPresets.supportsVoipPassThrough(it.category) } -> "PC"
                        else -> ""
                    }
                    node to partnerTag
                }
                currentIsVoip && others.size == 1 && BranchPresets.supportsVoipPassThrough(others.first().category) ->
                    node to "PC"
                currentSupportsPassThrough && others.size == 1 && BranchPresets.isVoipPhone(others.first().category, others.first().computerType) ->
                    node to "VoIP"
                else -> null
            }
        }
    }
    val selectedNodePassThroughPartner = remember(networkNode, assetsByNodeCode, category, subType) {
        val code = networkNode.trim().uppercase()
        if (code.isBlank()) null else {
            val others = assetsByNodeCode[code].orEmpty()
            when {
                BranchPresets.isVoipPhone(category, subType) ->
                    others.firstOrNull { BranchPresets.supportsVoipPassThrough(it.category) }
                BranchPresets.supportsVoipPassThrough(category) ->
                    others.firstOrNull { BranchPresets.isVoipPhone(it.category, it.computerType) }
                else -> null
            }
        }
    }

    // Dynamic subtypes from DB merged with standard defaults
    val suggestedSubTypes = remember(allOptions, category) {
        val dbSubTypes = allOptions
            .filter { it.category == BranchPresets.OPT_ASSET_SUBTYPE && it.itemGroup == category }
            .map { it.optionValue }
            .distinctBy { it.trim().lowercase() }
        val defaults = BranchPresets.subTypesForCategory(category)
        if (dbSubTypes.isNotEmpty()) {
            val prioritized = defaults.filter { def -> dbSubTypes.any { it.equals(def, ignoreCase = true) } }
            val extra = dbSubTypes.filter { db -> prioritized.none { it.equals(db, ignoreCase = true) } }
            prioritized + extra
        } else {
            defaults
        }
    }

    // Dynamic brands
    val suggestedBrands = remember(allOptions, category, subType, isServer) {
        val subGroupKey = if (subType.isNotBlank()) "$category | $subType" else ""
        val dbSubBrands = if (subGroupKey.isNotBlank()) {
            allOptions
                .filter { it.category == BranchPresets.OPT_BRAND && it.itemGroup == subGroupKey }
                .map { it.optionValue }
                .filter { !it.equals("Other", ignoreCase = true) }
                .distinctBy { it.trim().lowercase() }
        } else emptyList()
        val dbBrands = allOptions
            .filter { it.category == BranchPresets.OPT_BRAND && it.itemGroup == category }
            .map { it.optionValue }
            .filter { !it.equals("Other", ignoreCase = true) }
            .distinctBy { it.trim().lowercase() }
        val preferredOrder = BranchPresets.brandsForCategory(category, subType)
        when {
            dbSubBrands.isNotEmpty() -> {
                val prioritized = preferredOrder.filter { pref -> dbSubBrands.any { it.equals(pref, ignoreCase = true) } }
                val remaining = dbSubBrands.filter { db -> prioritized.none { it.equals(db, ignoreCase = true) } }
                (prioritized + remaining).distinctBy { it.trim().lowercase() }
            }
            subType.isNotBlank() && category in listOf("شبکه", "تلفن", "ذخیره‌ساز", "نظارتی", "کامپیوتر") -> {
                val allDefaultBrands = BranchPresets.brandsForCategory(category)
                val customUserBrands = dbBrands.filter { db ->
                    allDefaultBrands.none { it.equals(db, ignoreCase = true) }
                }
                (preferredOrder + customUserBrands).distinctBy { it.trim().lowercase() }
            }
            dbBrands.isNotEmpty() -> {
                val prioritized = preferredOrder.filter { pref -> dbBrands.any { it.equals(pref, ignoreCase = true) } }
                val remaining = dbBrands.filter { db -> prioritized.none { it.equals(db, ignoreCase = true) } }
                prioritized + remaining
            }
            else -> preferredOrder
        }
    }

    val suggestedModels = remember(allOptions, category, brand, subType, isServer) {
        if (brand.isBlank()) {
            emptyList()
        } else {
            val cleanBrand = brand.trim()
            val spacedGroupKey = "$category | $cleanBrand"
            val legacyGroupKey = "$category|$cleanBrand"
            val subSpacedKey = if (subType.isNotBlank()) "$subType | $cleanBrand" else ""
            val subLegacyKey = if (subType.isNotBlank()) "$subType|$cleanBrand" else ""

            val dbSubModels = if (subSpacedKey.isNotBlank()) {
                allOptions
                    .filter {
                        it.category == BranchPresets.OPT_MODEL &&
                            (it.itemGroup.equals(subSpacedKey, ignoreCase = true) ||
                                it.itemGroup.equals(subLegacyKey, ignoreCase = true))
                    }
                    .map { it.optionValue }
                    .distinctBy { it.trim().lowercase() }
            } else emptyList()

            val dbModels = allOptions
                .filter {
                    it.category == BranchPresets.OPT_MODEL &&
                        (it.itemGroup.equals(spacedGroupKey, ignoreCase = true) ||
                            it.itemGroup.equals(legacyGroupKey, ignoreCase = true))
                }
                .map { it.optionValue }
                .distinctBy { it.trim().lowercase() }

            if (dbSubModels.isNotEmpty()) {
                dbSubModels
            } else {
                val subSpecific = BranchPresets.modelsForBrand(category, cleanBrand, subType)
                val allDefaultForBrand = BranchPresets.modelsForBrand(category, cleanBrand, "")
                val customUserModels = dbModels.filter { db ->
                    allDefaultForBrand.none { it.equals(db, ignoreCase = true) }
                }
                when {
                    subSpecific.isNotEmpty() && subType.isNotBlank() && category in listOf("شبکه", "تلفن", "ذخیره‌ساز", "نظارتی", "کامپیوتر") ->
                        (subSpecific + customUserModels).distinctBy { it.trim().lowercase() }
                    dbModels.isNotEmpty() -> dbModels
                    else -> subSpecific.ifEmpty { allDefaultForBrand }
                }
            }
        }
    }

    fun hwOptions(group: String, fallback: List<String>): List<String> {
        val dbList = allOptions
            .filter { it.category == BranchPresets.OPT_HARDWARE && it.itemGroup == group }
            .map { it.optionValue }
            .distinctBy { it.trim().lowercase() }
        return if (dbList.isNotEmpty()) dbList else fallback
    }

    val cpuTypeOptions = remember(allOptions) { hwOptions(BranchPresets.HW_CPU_TYPE, BranchPresets.cpuTypes) }
    val cpuSeriesOptions = remember(allOptions) { hwOptions(BranchPresets.HW_CPU_SERIES, BranchPresets.cpuSeriesList) }
    val ramOptions = remember(allOptions) { hwOptions(BranchPresets.HW_RAM_SIZE, BranchPresets.ramSizes) }
    val storageListOptions = remember(allOptions) { hwOptions(BranchPresets.HW_STORAGE, BranchPresets.storageOptions) }
    val motherboardOptions = remember(allOptions) { hwOptions(BranchPresets.HW_MOTHERBOARD, BranchPresets.motherboardPresets) }
    val caseNameOptions = remember(allOptions) { hwOptions(BranchPresets.HW_CASE_NAME, BranchPresets.caseNamePresets) }
    val monitorSizeOptions = remember(allOptions) { hwOptions(BranchPresets.HW_MONITOR_SIZE, BranchPresets.monitorSizes) }
    val tvSizeOptions = remember(allOptions) { hwOptions(BranchPresets.HW_TV_SIZE, BranchPresets.tvSizes) }
    val externalCapacityOptions = remember(allOptions) { hwOptions(BranchPresets.HW_EXTERNAL_CAPACITY, BranchPresets.externalCapacities) }
    val upsRatingOptions = remember(allOptions) { hwOptions(BranchPresets.HW_UPS_RATING, BranchPresets.upsRatings) }

    val hasManualAssetCode = remember(assetCodePrefix, assetCodeSuffix) {
        assetCodePrefix.length == 4 && assetCodePrefix.all { it.isDigit() } && assetCodeSuffix.trim().isNotBlank()
    }

    var validationError by remember { mutableStateOf<String?>(null) }
    var currentStep by remember { mutableIntStateOf(AssetFormStep.IDENTIFICATION.index) }
    var visitedSteps by remember(initialAsset.id) {
        mutableStateOf(if (isNew) setOf(0) else setOf(0, 1, 2, 3))
    }
    val formListState = rememberLazyListState()

    LaunchedEffect(currentStep) {
        visitedSteps = visitedSteps + currentStep
        formListState.scrollToItem(0)
    }

    val isTechnicalLocationSelected = remember(selectedLocation, allLocations) {
        allLocations
            .firstOrNull { it.name.equals(selectedLocation.trim(), ignoreCase = true) }
            ?.let { it.locationType == "technical" || BranchPresets.inferLocationType(it.name, it.isStorage) == "technical" }
            ?: (BranchPresets.inferLocationType(selectedLocation, isStorage = false) == "technical")
    }

    val stepCompleted = remember(
        visitedSteps,
        hasAssetTag,
        hasManualAssetCode,
        category,
        isPcCase,
        caseName,
        brand,
        serialNumber,
        isNetworkEnabled,
        ipAddress,
        networkNode,
        selectedLocation,
        status,
        selectedEmployeeId,
        selectedEmployeeName,
        isTechnicalLocationSelected
    ) {
        listOf(
            (0 in visitedSteps) && (!hasAssetTag || hasManualAssetCode) && category.isNotBlank(),
            (1 in visitedSteps) && (if (isPcCase) caseName.isNotBlank() else brand.isNotBlank()),
            (2 in visitedSteps) && (serialNumber.isNotBlank() || !isNetworkEnabled || ipAddress.isNotBlank() || networkNode.isNotBlank()),
            (3 in visitedSteps) && selectedLocation.isNotBlank() &&
                (status != "فعال - تحویل" || selectedEmployeeId != null || selectedEmployeeName.isNotBlank() || isTechnicalLocationSelected)
        )
    }

    fun validateAndSave() {
        val isComputeFamily = category == "کامپیوتر" || category == "موبایل و تبلت"
        if (hasAssetTag && !hasManualAssetCode) {
            val msg = "کد اموال را کامل وارد کنید یا گزینه فاقد برچسب را فعال کنید."
            currentStep = AssetFormStep.IDENTIFICATION.index
            validationError = msg
            viewModel.showToast(msg)
            return
        }
        if (!isPcCase && brand.isBlank()) {
            val msg = "لطفاً برند تجهیز را انتخاب یا وارد کنید."
            currentStep = AssetFormStep.SPECS.index
            validationError = msg
            viewModel.showToast(msg)
            return
        }
        if (isPcCase && caseName.isBlank()) {
            val msg = "لطفاً برند کیس را انتخاب یا وارد کنید."
            currentStep = AssetFormStep.SPECS.index
            validationError = msg
            viewModel.showToast(msg)
            return
        }
        if (selectedLocation.isBlank()) {
            val msg = "لطفاً نام واحد / اتاق استقرار را انتخاب یا وارد کنید."
            currentStep = AssetFormStep.CUSTODY.index
            validationError = msg
            viewModel.showToast(msg)
            return
        }
        if (status == "فعال - تحویل" && selectedEmployeeId == null && selectedEmployeeName.isBlank() && !isTechnicalLocationSelected) {
            val msg = "برای وضعیت «فعال - تحویل»، انتخاب تحویل‌گیرنده (یا اتاق فنی) الزامی است."
            currentStep = AssetFormStep.CUSTODY.index
            validationError = msg
            viewModel.showToast(msg)
            return
        }
        if (isNetworkEnabled && networkNode.isNotBlank() &&
            !BranchPresets.canAssetConnectToNetworkNode(status, selectedEmployeeId, selectedEmployeeName, selectedLocation)
        ) {
            val msg = "برای اتصال به نود شبکه، انتخاب همکار تحویل‌گیرنده یا واحد فنی و وضعیت غیرانبار/غیراسقاط الزامی است."
            currentStep = AssetFormStep.CUSTODY.index
            validationError = msg
            viewModel.showToast(msg)
            return
        }
        validationError = null

        val effectiveHasAssetTag = hasAssetTag
        val combinedAssetCode = "${assetCodePrefix.trim()}/${assetCodeSuffix.trim()}"
        val resolvedAssetCode = if (effectiveHasAssetTag) {
            CameraCodeParser.normalizeCode(
                combinedAssetCode,
                CameraScanTarget.ASSET_CODE,
                branchCodeDigits
            )
        } else if (!isNew && initialAsset.assetCode.startsWith("NT-", ignoreCase = true)) {
            initialAsset.assetCode
        } else {
            ""
        }
        val sanitizedBrand = if (isPcCase) "" else brand.trim()
        val sanitizedModel = if (isPcCase) "" else model.trim()
        val finalIpMode = if (!isNetworkEnabled) {
            BranchPresets.IP_MODE_STATIC
        } else if (isDhcpMode) {
            BranchPresets.IP_MODE_DHCP
        } else {
            BranchPresets.IP_MODE_STATIC
        }
        val finalIp = if (!isNetworkEnabled) "" else {
            if (isDhcpMode) BranchPresets.composeDhcpIp(BranchPresets.extractDhcpOptionalIp(ipAddress))
            else ipAddress.trim()
        }
        val finalSecondaryIp = if (isNetworkEnabled && canHaveSecondaryIp && !isDhcpMode) {
            secondaryIpAddress.trim()
        } else ""
        val finalHostName = if (isNetworkEnabled && canHaveHostName) {
            BranchPresets.normalizeHostName(hostName)
        } else ""
        val sanitizedScreenSize = when {
            category == "مانیتور" || isTv -> screenSize
            else -> ""
        }
        val sanitizedStorage = when {
            isComputeFamily || isStorageCat -> storageDetails
            else -> ""
        }
        viewModel.saveAsset(
            initialAsset.copy(
                branchId = activeBranch?.id ?: initialAsset.branchId,
                assetCode = resolvedAssetCode,
                hasAssetTag = effectiveHasAssetTag,
                category = category,
                computerType = subType,
                brand = sanitizedBrand,
                model = sanitizedModel,
                screenSize = sanitizedScreenSize,
                cpuType = if (isComputeFamily) cpuType else "",
                cpuSeries = if (isComputeFamily) cpuSeries else "",
                ramSize = if (isComputeFamily) ramSize else "",
                storageDetails = sanitizedStorage,
                motherboard = if (category == "کامپیوتر") motherboard.trim() else "",
                caseName = if (isPcCase) caseName.trim() else "",
                powerRating = if (isUpsCat) powerRating else "",
                serialNumber = serialNumber.trim(),
                networkNode = if (isNetworkEnabled) networkNode.trim().uppercase() else "",
                hostName = finalHostName,
                ipMode = finalIpMode,
                ipAddress = finalIp,
                secondaryIpAddress = finalSecondaryIp,
                macAddress = macAddress.trim(),
                voipExtension = "",
                isNetworkEnabled = isNetworkEnabled,
                status = status,
                currentEmployeeId = selectedEmployeeId,
                currentEmployeeName = selectedEmployeeName,
                currentLocationName = selectedLocation.trim().ifBlank { "فناوری اطلاعات" },
                notes = notes.trim()
            )
        )
    }

    ModernFullScreenModal(
        onDismissRequest = onDismiss,
        title = if (isNew) "ثبت تجهیز جدید" else "ویرایش مشخصات تجهیز",
        subtitle = BranchPresets.formatBranchTitle(activeBranch?.branchName),
        navigationIcon = Icons.Rounded.Close,
        navigationContentDescription = "انصراف",
        actions = {
            if (currentStep < AssetFormStep.CUSTODY.index) {
                TextButton(
                    onClick = { validateAndSave() },
                    modifier = Modifier.testTag("save_asset_btn")
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = if (isNew) "ثبت" else "ذخیره",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp
            ) {
                Column(modifier = Modifier.navigationBarsPadding()) {
                    validationError?.let { errText ->
                        Surface(
                            color = extras.errorContainer,
                            border = BorderStroke(0.75.dp, extras.error.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(11.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                .testTag("asset_validation_error_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = extras.error, modifier = Modifier.size(17.dp))
                                Text(
                                    text = errText,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = extras.error
                                )
                            }
                        }
                    }
                    HorizontalDivider(
                        thickness = 0.65.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (currentStep > 0) {
                                    currentStep -= 1
                                    validationError = null
                                } else {
                                    onDismiss()
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 46.dp)
                                .testTag("asset_step_prev_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = if (currentStep > 0) "قبلی" else "انصراف",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        if (currentStep < AssetFormStep.CUSTODY.index) {
                            Button(
                                onClick = {
                                    currentStep += 1
                                    validationError = null
                                },
                                modifier = Modifier
                                    .weight(1.45f)
                                    .heightIn(min = 46.dp)
                                    .testTag("asset_step_next_btn"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = "مرحله بعدی",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else {
                            Button(
                                onClick = { validateAndSave() },
                                modifier = Modifier
                                    .weight(1.5f)
                                    .heightIn(min = 46.dp)
                                    .testTag("save_asset_btn"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isNew) "ثبت تجهیز" else "ذخیره تغییرات",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
        ) {
            // Compact Modern 4-Step Segmented Pill Strip
            Surface(
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("asset_form_stepper_bar")
            ) {
                Column {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AssetFormStep.entries.forEach { step ->
                                val isActive = currentStep == step.index
                                val isDone = stepCompleted[step.index] && !isActive
                                Surface(
                                    shape = RoundedCornerShape(9.dp),
                                    color = if (isActive) MaterialTheme.colorScheme.surface else Color.Transparent,
                                    shadowElevation = if (isActive) 1.dp else 0.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(36.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .clickable {
                                            currentStep = step.index
                                            validationError = null
                                        }
                                        .testTag("asset_step_${step.index}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(17.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    when {
                                                        isActive -> MaterialTheme.colorScheme.primary
                                                        isDone -> extras.success
                                                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                                    }
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isDone) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(11.dp)
                                                )
                                            } else {
                                                Text(
                                                    text = step.numberFa,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isActive) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = step.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 11.sp,
                                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                            color = when {
                                                isActive -> MaterialTheme.colorScheme.primary
                                                isDone -> extras.success
                                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                    HorizontalDivider(
                        thickness = 0.65.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                }
            }

            // Scrollable Compact Form Body
            LazyColumn(
                state = formListState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (currentStep) {
                    // ==================== STEP 1: IDENTIFICATION & CLASSIFICATION ====================
                    AssetFormStep.IDENTIFICATION.index -> {
                        // Slim Smart Label Scanner CTA bar
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { activeCameraScanTarget = CameraScanTarget.SMART_LABEL }
                                    .testTag("smart_label_scan_btn")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.secondary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(1.dp)
                                    ) {
                                        Text(
                                            text = "اسکن هوشمند برچسب تجهیز",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "استخراج خودکار برند، مدل و سریال با دوربین",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronLeft,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        // Card 1: Sleek Asset Tag Code (Unified 42dp Segmented Bar)
                        item {
                            CompactFormCard(
                                title = "شناسه و برچسب اموال",
                                icon = Icons.Rounded.QrCode2,
                                trailing = {
                                    // Compact "فاقد برچسب" toggle pill in card header
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (!hasAssetTag) extras.warningContainer
                                        else MaterialTheme.colorScheme.surfaceContainer,
                                        border = BorderStroke(
                                            width = 0.75.dp,
                                            color = if (!hasAssetTag) extras.warning.copy(alpha = 0.65f)
                                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                        ),
                                        modifier = Modifier
                                            .height(30.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                val nextUnlabeled = hasAssetTag
                                                hasAssetTag = !nextUnlabeled
                                                if (!nextUnlabeled && assetCodePrefix.isBlank()) {
                                                    assetCodePrefix = branchCodeDigits
                                                }
                                            }
                                            .testTag("asset_no_tag_switch")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(14.dp)
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(
                                                        if (!hasAssetTag) extras.warning
                                                        else Color.Transparent
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (!hasAssetTag) {
                                                    Icon(
                                                        Icons.Rounded.Check,
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(10.dp)
                                                    )
                                                } else {
                                                    Surface(
                                                        shape = RoundedCornerShape(4.dp),
                                                        color = Color.Transparent,
                                                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline),
                                                        modifier = Modifier.fillMaxSize()
                                                    ) {}
                                                }
                                            }
                                            Text(
                                                text = "فاقد برچسب",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (!hasAssetTag) extras.warning else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("asset_code_highlight_row")
                            ) {
                                if (hasAssetTag) {
                                    // Sleek unified 42dp LTR segmented [ 6810  | / |  0189 ] input bar
                                    var isPrefixFocused by remember { mutableStateOf(false) }
                                    var isSuffixFocused by remember { mutableStateOf(false) }
                                    val anyFocused = isPrefixFocused || isSuffixFocused

                                    CompactFieldLabel(text = "کد اموال (پیشوند شعبه / شماره اموال)", required = true)

                                    Surface(
                                        shape = RoundedCornerShape(11.dp),
                                        color = if (anyFocused) MaterialTheme.colorScheme.surface
                                        else MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(
                                            width = if (anyFocused) 1.4.dp else 0.85.dp,
                                            color = if (anyFocused) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (extras.isDark) 0.85f else 0.7f)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(42.dp)
                                    ) {
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            Row(
                                                modifier = Modifier.fillMaxSize(),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                // Prefix Segment (4 digits)
                                                Box(
                                                    modifier = Modifier
                                                        .width(86.dp)
                                                        .fillMaxHeight()
                                                        .background(
                                                            MaterialTheme.colorScheme.primaryContainer.copy(
                                                                alpha = if (extras.isDark) 0.35f else 0.48f
                                                            )
                                                        )
                                                        .padding(horizontal = 8.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    if (assetCodePrefix.isEmpty()) {
                                                        Text(
                                                            text = branchCodeDigits.ifBlank { "6810" },
                                                            fontFamily = JetBrainsMonoFontFamily,
                                                            fontSize = 13.5.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                                                            textAlign = TextAlign.Center
                                                        )
                                                    }
                                                    BasicTextField(
                                                        value = assetCodePrefix,
                                                        onValueChange = { raw ->
                                                            val digits = DateUtils.toEnglishDigits(raw).filter { it.isDigit() }.take(4)
                                                            assetCodePrefix = digits
                                                            if (digits.length == 4) {
                                                                suffixFocusRequester.requestFocus()
                                                            }
                                                        },
                                                        singleLine = true,
                                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                        textStyle = TextStyle(
                                                            fontFamily = JetBrainsMonoFontFamily,
                                                            fontSize = 14.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            textAlign = TextAlign.Center,
                                                            color = MaterialTheme.colorScheme.primary
                                                        ),
                                                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .onFocusChanged { isPrefixFocused = it.isFocused }
                                                            .testTag("asset_code_prefix_input")
                                                    )
                                                }

                                                // Crisp slash separator
                                                Box(
                                                    modifier = Modifier
                                                        .width(24.dp)
                                                        .fillMaxHeight()
                                                        .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.5f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = "/",
                                                        fontFamily = JetBrainsMonoFontFamily,
                                                        fontSize = 15.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }

                                                // Suffix Segment (Asset number)
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .fillMaxHeight()
                                                        .padding(horizontal = 12.dp),
                                                    contentAlignment = Alignment.CenterStart
                                                ) {
                                                    if (assetCodeSuffix.isEmpty()) {
                                                        Text(
                                                            text = "0189",
                                                            fontFamily = JetBrainsMonoFontFamily,
                                                            fontSize = 13.5.sp,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                                        )
                                                    }
                                                    BasicTextField(
                                                        value = assetCodeSuffix,
                                                        onValueChange = { raw ->
                                                            assetCodeSuffix = DateUtils.toEnglishDigits(raw)
                                                                .filter { it.isLetterOrDigit() || it == '-' }
                                                                .uppercase()
                                                                .take(10)
                                                        },
                                                        singleLine = true,
                                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                        textStyle = TextStyle(
                                                            fontFamily = JetBrainsMonoFontFamily,
                                                            fontSize = 14.5.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            textAlign = TextAlign.Left,
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        ),
                                                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .focusRequester(suffixFocusRequester)
                                                            .onFocusChanged { isSuffixFocused = it.isFocused }
                                                            .testTag("asset_code_input")
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // Suggested prefixes using CompactWrapChipGroup (zero horizontal scroll)
                                    val suggestedPrefixes = remember(branchCodeDigits, secondaryBranchCodeDigits) {
                                        buildList {
                                            if (branchCodeDigits.length == 4) {
                                                add(Triple(branchCodeDigits, "اصلی", "prefix_chip_primary"))
                                            }
                                            if (secondaryBranchCodeDigits.length == 4 && secondaryBranchCodeDigits != branchCodeDigits) {
                                                add(Triple(secondaryBranchCodeDigits, "ادغامی", "prefix_chip_secondary"))
                                            }
                                            if (none { it.first == "8670" }) {
                                                add(Triple("8670", "اداره کل", "prefix_chip_hq"))
                                            }
                                        }
                                    }
                                    CompactWrapChipGroup(
                                        items = suggestedPrefixes,
                                        selectedItem = suggestedPrefixes.find { it.first == assetCodePrefix },
                                        onSelect = { (code, _, _) ->
                                            assetCodePrefix = code
                                            suffixFocusRequester.requestFocus()
                                        },
                                        labelProvider = { (code, roleLabel, _) ->
                                            "${BranchPresets.isolateLtr(code)} | $roleLabel"
                                        },
                                        selectedColor = { MaterialTheme.colorScheme.secondary },
                                        selectedContentColor = { MaterialTheme.colorScheme.onSecondary },
                                        testTagProvider = { it.third }
                                    )
                                } else {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = extras.warningContainer,
                                        border = BorderStroke(0.75.dp, extras.warning.copy(alpha = 0.4f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Info,
                                                contentDescription = null,
                                                tint = extras.warning,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = if (!isNew && initialAsset.assetCode.startsWith("NT-", ignoreCase = true)) {
                                                    "شناسه داخلی: ${initialAsset.assetCode}"
                                                } else {
                                                    "شناسه داخلی NT-... به‌صورت خودکار صادر می‌شود."
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Card 2: Classification & Status (Zero Horizontal Scroll)
                        item {
                            CompactFormCard(
                                title = "دسته‌بندی و وضعیت تجهیز",
                                icon = Icons.Rounded.Category
                            ) {
                                // Visual 3-column Grid Sheet for 11 Categories
                                CategoryGridPickerField(
                                    selectedCategory = category,
                                    categories = BranchPresets.assetCategories,
                                    onCategorySelected = { cat ->
                                        if (category != cat) {
                                            category = cat
                                            val dbSubs = allOptions
                                                .filter { it.category == BranchPresets.OPT_ASSET_SUBTYPE && it.itemGroup == cat }
                                                .map { it.optionValue }
                                            val nextSub = BranchPresets.subTypesForCategory(cat).firstOrNull()
                                                ?: dbSubs.firstOrNull().orEmpty()
                                            subType = nextSub
                                            brand = ""
                                            model = ""
                                            cpuType = ""
                                            cpuSeries = ""
                                            ramSize = ""
                                            storageDetails = ""
                                            motherboard = ""
                                            caseName = ""
                                            screenSize = ""
                                            powerRating = ""
                                            if (!BranchPresets.supportsDualIp(cat, nextSub)) {
                                                secondaryIpAddress = ""
                                            }
                                            if (!BranchPresets.supportsHostName(cat, nextSub)) {
                                                hostName = ""
                                            }
                                            isNetworkEnabled = BranchPresets.isNetworkDefaultCategory(cat, nextSub)
                                            if (isNew) {
                                                val defDhcp = BranchPresets.defaultIpModeForAsset(cat, nextSub) == BranchPresets.IP_MODE_DHCP
                                                isDhcpMode = defDhcp
                                                ipAddress = if (defDhcp) BranchPresets.DHCP_IP_VALUE else ""
                                            }
                                        }
                                    }
                                )

                                // SubType Grid Picker (Matches Category style + supports instant quick-add)
                                if (suggestedSubTypes.isNotEmpty()) {
                                    SubTypeGridPickerField(
                                        selectedSubType = subType,
                                        categoryName = category,
                                        subTypes = suggestedSubTypes,
                                        onQuickAddSubType = { newSub ->
                                            viewModel.addConfigOption(BranchPresets.OPT_ASSET_SUBTYPE, category, newSub)
                                        },
                                        onSubTypeSelected = { st ->
                                            if (subType != st) {
                                                val wasServer = category == "کامپیوتر" && subType == "سرور"
                                                val willBeServer = category == "کامپیوتر" && st == "سرور"
                                                subType = st
                                                if (category == "کامپیوتر" && st == "کیس") {
                                                    brand = ""
                                                    model = ""
                                                } else if (wasServer != willBeServer) {
                                                    brand = ""
                                                    model = ""
                                                }
                                                if (category == "تلفن") {
                                                    brand = ""
                                                    model = ""
                                                    isNetworkEnabled = BranchPresets.isNetworkDefaultCategory(category, st)
                                                    if (BranchPresets.isVoipPhone(category, st)) {
                                                        isDhcpMode = true
                                                        if (ipAddress.isBlank()) ipAddress = BranchPresets.DHCP_IP_VALUE
                                                    } else {
                                                        isDhcpMode = false
                                                        ipAddress = ""
                                                        networkNode = ""
                                                    }
                                                }
                                                if (category == "ذخیره‌ساز" || category == "نظارتی") {
                                                    isNetworkEnabled = BranchPresets.isNetworkDefaultCategory(category, st)
                                                }
                                                if (!BranchPresets.supportsDualIp(category, st)) {
                                                    secondaryIpAddress = ""
                                                }
                                                if (!BranchPresets.supportsHostName(category, st)) {
                                                    hostName = ""
                                                }
                                                if (isNew && (ipAddress.isBlank() || ipAddress == BranchPresets.DHCP_IP_VALUE)) {
                                                    val defDhcp = BranchPresets.defaultIpModeForAsset(category, st) == BranchPresets.IP_MODE_DHCP
                                                    isDhcpMode = defDhcp
                                                    ipAddress = if (defDhcp) BranchPresets.DHCP_IP_VALUE else ""
                                                }
                                            }
                                        }
                                    )
                                }

                                HorizontalDivider(
                                    thickness = 0.65.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                )

                                // Prominent Color-Accented Status Picker (Impossible to miss!)
                                val statusAccent = when {
                                    status.startsWith("فعال") -> extras.success
                                    status.contains("انبار") -> extras.info
                                    status.contains("تعمیر") -> extras.warning
                                    else -> extras.error
                                }
                                val statusDescription = when {
                                    status.startsWith("فعال") -> "در اختیار همکار یا اتاق فنی شعبه"
                                    status.contains("انبار") -> "آماده تحویل در انبار فناوری اطلاعات"
                                    status == "در انتظار تعمیر" -> "خراب | ثبت‌شده در صف بررسی و تعمیر"
                                    status == "در حال تعمیر" -> "در دست تعمیرگاه یا واحد فناوری اطلاعات"
                                    else -> "خارج از رده و غیرقابل بهره‌برداری"
                                }
                                CompactPickerField(
                                    value = status,
                                    subtitle = statusDescription,
                                    placeholder = "انتخاب وضعیت تجهیز",
                                    onClick = { showStatusSheet = true },
                                    label = "وضعیت فعلی تجهیز",
                                    required = true,
                                    statusAccentColor = statusAccent,
                                    actionBadgeText = "تغییر وضعیت",
                                    testTagName = "asset_status_picker_btn"
                                )
                            }
                        }
                    }

                    // ==================== STEP 2: TECHNICAL SPECS ====================
                    AssetFormStep.SPECS.index -> {
                        // Brand & Model Card (Hidden for Computer -> Case)
                        if (!isPcCase) {
                            item {
                                CompactFormCard(
                                    title = "برند و مدل",
                                    subtitle = if (subType.isNotBlank()) "$category | $subType" else category,
                                    icon = Icons.Rounded.Devices
                                ) {
                                    val brandSaveGroup = if (subType.isNotBlank() && category in listOf("کامپیوتر", "شبکه", "تلفن", "ذخیره‌ساز", "نظارتی")) {
                                        "$category | $subType"
                                    } else category

                                    CompactAutocompleteField(
                                        value = brand,
                                        onValueChange = { brand = it },
                                        onOptionSelected = { picked ->
                                            if (!brand.equals(picked, ignoreCase = true)) {
                                                model = ""
                                            }
                                            brand = picked
                                        },
                                        allowQuickAddLabel = "افزودن فوری برند",
                                        onQuickAddOption = { newBrand ->
                                            viewModel.addConfigOption(BranchPresets.OPT_BRAND, brandSaveGroup, newBrand)
                                        },
                                        suggestions = suggestedBrands,
                                        label = "برند",
                                        required = true,
                                        placeholder = "HP",
                                        sheetTitle = "انتخاب برند ($category)",
                                        inputTestTag = "asset_brand_input"
                                    )

                                    CompactAutocompleteField(
                                        value = model,
                                        onValueChange = { model = it },
                                        suggestions = suggestedModels,
                                        label = "مدل",
                                        placeholder = "انتخاب یا تایپ مدل دستگاه",
                                        sheetTitle = if (brand.isNotBlank()) "مدل‌های برند $brand" else "مدل تجهیز",
                                        allowQuickAddLabel = "افزودن فوری مدل",
                                        onQuickAddOption = { newModel ->
                                            if (brand.isNotBlank()) {
                                                val targetGroup = if (subType.isNotBlank() && category in listOf("شبکه", "تلفن", "ذخیره‌ساز", "نظارتی")) {
                                                    "$subType | ${brand.trim()}"
                                                } else {
                                                    "$category | ${brand.trim()}"
                                                }
                                                viewModel.addConfigOption(BranchPresets.OPT_MODEL, targetGroup, newModel)
                                            }
                                        },
                                        inputTestTag = "asset_model_input"
                                    )

                                    if (brand.isNotBlank() && suggestedModels.isEmpty()) {
                                        Text(
                                            text = "مدل را تایپ کنید یا از دکمه فهرست اضافه کنید؛ خودکار به فهرست برند $brand اضافه می‌شود.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                            }
                        }

                        // Category-Specific Technical Specs Card (All Clean Searchable Lists + Instant Quick-Add!)
                        if (category == "کامپیوتر" || category == "موبایل و تبلت") {
                            item {
                                CompactFormCard(
                                    title = when {
                                        isServer -> "مشخصات سخت‌افزاری سرور"
                                        isPcCase -> "مشخصات سخت‌افزاری کیس"
                                        else -> "مشخصات سخت‌افزاری"
                                    },
                                    icon = Icons.Rounded.Memory
                                ) {
                                    if (isPcCase) {
                                        CompactAutocompleteField(
                                            value = caseName,
                                            onValueChange = { caseName = it },
                                            suggestions = caseNameOptions,
                                            label = "برند کیس",
                                            required = true,
                                            placeholder = "Green Ava Plus",
                                            sheetTitle = "انتخاب برند کیس",
                                            allowQuickAddLabel = "افزودن فوری برند کیس",
                                            onQuickAddOption = { newCase ->
                                                viewModel.addConfigOption(BranchPresets.OPT_HARDWARE, BranchPresets.HW_CASE_NAME, newCase)
                                            },
                                            inputTestTag = "asset_case_name_input"
                                        )
                                    }

                                    if (category == "کامپیوتر") {
                                        CompactAutocompleteField(
                                            value = motherboard,
                                            onValueChange = { motherboard = it },
                                            suggestions = motherboardOptions,
                                            label = "مدل مادربورد",
                                            placeholder = if (isServer) "HP ProLiant G8" else "ASUS PRIME H610",
                                            sheetTitle = "انتخاب مادربورد",
                                            allowQuickAddLabel = "افزودن فوری مادربورد",
                                            onQuickAddOption = { newMb ->
                                                viewModel.addConfigOption(BranchPresets.OPT_HARDWARE, BranchPresets.HW_MOTHERBOARD, newMb)
                                            },
                                            inputTestTag = "asset_motherboard_input"
                                        )
                                    }

                                    CompactPickerField(
                                        value = cpuType,
                                        placeholder = "انتخاب پردازنده (CPU)",
                                        onClick = {
                                            activeHardwareSheet = HardwareSpecSheetSpec(
                                                title = "انتخاب پردازنده (CPU)",
                                                hwGroup = BranchPresets.HW_CPU_TYPE,
                                                options = cpuTypeOptions,
                                                selectedValue = cpuType,
                                                quickAddLabel = "افزودن فوری پردازنده",
                                                onSelect = { cpuType = it }
                                            )
                                        },
                                        label = "پردازنده (CPU)",
                                        isLtr = true,
                                        isMonospace = true,
                                        isHighlighted = cpuType.isNotBlank(),
                                        onClear = { cpuType = "" },
                                        testTagName = "asset_cpu_picker_btn"
                                    )

                                    CompactPickerField(
                                        value = cpuSeries,
                                        placeholder = "انتخاب نسل پردازنده",
                                        onClick = {
                                            activeHardwareSheet = HardwareSpecSheetSpec(
                                                title = "انتخاب نسل پردازنده",
                                                hwGroup = BranchPresets.HW_CPU_SERIES,
                                                options = cpuSeriesOptions,
                                                selectedValue = cpuSeries,
                                                quickAddLabel = "افزودن فوری نسل پردازنده",
                                                onSelect = { cpuSeries = it }
                                            )
                                        },
                                        label = "نسل پردازنده",
                                        isLtr = true,
                                        isHighlighted = cpuSeries.isNotBlank(),
                                        onClear = { cpuSeries = "" },
                                        testTagName = "asset_cpu_series_picker_btn"
                                    )

                                    CompactPickerField(
                                        value = if (ramSize.isNotBlank()) "RAM $ramSize" else "",
                                        placeholder = "انتخاب ظرفیت حافظه رم",
                                        onClick = {
                                            activeHardwareSheet = HardwareSpecSheetSpec(
                                                title = "انتخاب حافظه رم (RAM)",
                                                hwGroup = BranchPresets.HW_RAM_SIZE,
                                                options = ramOptions,
                                                selectedValue = ramSize,
                                                quickAddLabel = "افزودن فوری ظرفیت رم",
                                                onSelect = { ramSize = it }
                                            )
                                        },
                                        label = "حافظه رم (RAM)",
                                        isLtr = true,
                                        isMonospace = true,
                                        isHighlighted = ramSize.isNotBlank(),
                                        onClear = { ramSize = "" },
                                        testTagName = "asset_ram_picker_btn"
                                    )

                                    CompactPickerField(
                                        value = storageDetails,
                                        placeholder = "انتخاب حافظه ذخیره‌سازی (SSD / HDD)",
                                        onClick = {
                                            activeHardwareSheet = HardwareSpecSheetSpec(
                                                title = "انتخاب حافظه ذخیره‌سازی",
                                                hwGroup = BranchPresets.HW_STORAGE,
                                                options = storageListOptions,
                                                selectedValue = storageDetails,
                                                quickAddLabel = "افزودن فوری حافظه ذخیره‌سازی",
                                                onSelect = { storageDetails = it }
                                            )
                                        },
                                        label = "حافظه ذخیره‌سازی",
                                        isLtr = true,
                                        isMonospace = true,
                                        isHighlighted = storageDetails.isNotBlank(),
                                        onClear = { storageDetails = "" },
                                        testTagName = "asset_storage_picker_btn"
                                    )
                                }
                            }
                        } else if (category == "مانیتور") {
                            item {
                                CompactFormCard(title = "سایز نمایشگر", icon = Icons.Rounded.Monitor) {
                                    CompactPickerField(
                                        value = screenSize,
                                        placeholder = "انتخاب سایز نمایشگر",
                                        onClick = {
                                            activeHardwareSheet = HardwareSpecSheetSpec(
                                                title = "انتخاب سایز نمایشگر",
                                                hwGroup = BranchPresets.HW_MONITOR_SIZE,
                                                options = monitorSizeOptions,
                                                selectedValue = screenSize,
                                                quickAddLabel = "افزودن فوری سایز نمایشگر",
                                                onSelect = { screenSize = it }
                                            )
                                        },
                                        label = "اندازه صفحه نمایش",
                                        isLtr = true,
                                        isMonospace = true,
                                        isHighlighted = screenSize.isNotBlank(),
                                        onClear = { screenSize = "" },
                                        testTagName = "asset_monitor_size_picker_btn"
                                    )
                                }
                            }
                        } else if (isTv) {
                            item {
                                CompactFormCard(title = "سایز تلویزیون", icon = Icons.Rounded.Monitor) {
                                    CompactPickerField(
                                        value = screenSize,
                                        placeholder = "انتخاب سایز تلویزیون",
                                        onClick = {
                                            activeHardwareSheet = HardwareSpecSheetSpec(
                                                title = "انتخاب سایز تلویزیون",
                                                hwGroup = BranchPresets.HW_TV_SIZE,
                                                options = tvSizeOptions,
                                                selectedValue = screenSize,
                                                quickAddLabel = "افزودن فوری سایز تلویزیون",
                                                onSelect = { screenSize = it }
                                            )
                                        },
                                        label = "اندازه تلویزیون",
                                        isLtr = true,
                                        isMonospace = true,
                                        isHighlighted = screenSize.isNotBlank(),
                                        onClear = { screenSize = "" },
                                        testTagName = "asset_tv_size_picker_btn"
                                    )
                                }
                            }
                        } else if (isStorageCat) {
                            item {
                                CompactFormCard(title = "ظرفیت ذخیره‌ساز", icon = Icons.Rounded.Dns) {
                                    CompactPickerField(
                                        value = storageDetails,
                                        placeholder = "انتخاب ظرفیت ذخیره‌ساز",
                                        onClick = {
                                            activeHardwareSheet = HardwareSpecSheetSpec(
                                                title = "انتخاب ظرفیت ذخیره‌ساز",
                                                hwGroup = BranchPresets.HW_EXTERNAL_CAPACITY,
                                                options = externalCapacityOptions,
                                                selectedValue = storageDetails,
                                                quickAddLabel = "افزودن فوری ظرفیت",
                                                onSelect = { storageDetails = it }
                                            )
                                        },
                                        label = "ظرفیت ذخیره‌سازی",
                                        isLtr = true,
                                        isMonospace = true,
                                        isHighlighted = storageDetails.isNotBlank(),
                                        onClear = { storageDetails = "" },
                                        testTagName = "asset_ext_capacity_picker_btn"
                                    )
                                }
                            }
                        } else if (isUpsCat) {
                            item {
                                CompactFormCard(title = "توان یو‌پی‌اس", icon = Icons.Rounded.BatteryChargingFull) {
                                    CompactPickerField(
                                        value = powerRating,
                                        placeholder = "انتخاب توان یو‌پی‌اس",
                                        onClick = {
                                            activeHardwareSheet = HardwareSpecSheetSpec(
                                                title = "انتخاب توان یو‌پی‌اس",
                                                hwGroup = BranchPresets.HW_UPS_RATING,
                                                options = upsRatingOptions,
                                                selectedValue = powerRating,
                                                quickAddLabel = "افزودن فوری توان یو‌پی‌اس",
                                                onSelect = { powerRating = it }
                                            )
                                        },
                                        label = "توان (VA / KVA)",
                                        isLtr = true,
                                        isMonospace = true,
                                        isHighlighted = powerRating.isNotBlank(),
                                        onClear = { powerRating = "" },
                                        testTagName = "asset_ups_rating_picker_btn"
                                    )
                                }
                            }
                        }
                    }

                    // ==================== STEP 3: SERIAL NUMBER & NETWORK ====================
                    AssetFormStep.SERIAL_NETWORK.index -> {
                        // Card 1: Slim Serial Number with Inline Camera Scan Pill
                        item {
                            CompactFormCard(
                                title = "شماره سریال دستگاه",
                                icon = Icons.Rounded.QrCodeScanner
                            ) {
                                CompactTextField(
                                    value = serialNumber,
                                    onValueChange = { serialNumber = DateUtils.toEnglishDigits(it).uppercase() },
                                    label = "شماره سریال (S/N)",
                                    placeholder = "SN123456789",
                                    isLtr = true,
                                    isMonospace = true,
                                    inputTestTag = "asset_serial_input",
                                    trailingContent = {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { activeCameraScanTarget = CameraScanTarget.SERIAL_NUMBER }
                                                .testTag("scan_serial_camera_btn")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CameraAlt,
                                                    contentDescription = "اسکن سریال با دوربین",
                                                    tint = MaterialTheme.colorScheme.secondary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                                    Text(
                                                        text = "اسکن",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontSize = 10.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.secondary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                )
                            }
                        }

                        if (isVoip) {
                            item {
                                val empExt = selectedEmployee?.extensionNumber?.trim().orEmpty()
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f),
                                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("voip_extension_readonly_banner")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Call,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = when {
                                                    selectedEmployee == null -> "داخلی VoIP پس از انتخاب همکار از پروفایل او خوانده می‌شود."
                                                    empExt.isNotBlank() -> "داخلی فعال از پروفایل همکار: ${DateUtils.toPersianDigits(empExt)}"
                                                    else -> "داخلی در پروفایل همکار ثبت نشده (از بخش پرسنل قابل ثبت است)."
                                                },
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "همگام‌سازی خودکار با پروفایل پرسنلی",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Card 2: Network Connection Card
                        item {
                            CompactFormCard(
                                title = "متصل به شبکه شعبه",
                                subtitle = if (isNetworkEnabled) "تنظیمات IP، نام دامنه و پچ‌پنل" else "دستگاه آفلاین / بدون اتصال شبکه",
                                icon = Icons.Rounded.Lan,
                                trailing = {
                                    Switch(
                                        checked = isNetworkEnabled,
                                        onCheckedChange = { isNetworkEnabled = it }
                                    )
                                }
                            ) {
                                if (isNetworkEnabled) {
                                    CompactIpModeAndHostNameSection(
                                        subnetPrefix = activeBranch?.subnetPrefix ?: "172.31.",
                                        ipAddress = ipAddress,
                                        onIpAddressChange = { ipAddress = it },
                                        isDhcpMode = isDhcpMode,
                                        onDhcpModeChange = { isDhcpMode = it },
                                        showHostName = canHaveHostName,
                                        hostName = hostName,
                                        onHostNameChange = { hostName = it },
                                        onCopyFeedback = { msg -> viewModel.showToast(msg) },
                                        secondarySubnetPrefix = branchSecondarySubnet,
                                        secondaryIpAddress = secondaryIpAddress,
                                        onSecondaryIpAddressChange = { secondaryIpAddress = it },
                                        showSecondaryIp = showSecondaryIpField,
                                        primaryIpTestTag = "ip_last_octet_input",
                                        secondaryIpTestTag = "secondary_ip_last_octet_input",
                                        hostNameTestTag = "asset_hostname_input",
                                        onAutoFillHostName = {
                                            val emp = selectedEmployee ?: allEmployees.find {
                                                selectedEmployeeName.isNotBlank() &&
                                                    it.fullName.equals(selectedEmployeeName.trim(), ignoreCase = true)
                                            }
                                            when {
                                                emp == null -> viewModel.showToast("ابتدا در مرحله ۴ همکار تحویل‌گیرنده را انتخاب کنید.")
                                                DateUtils.toEnglishDigits(emp.nationalCode).filter { it.isDigit() }.isBlank() ->
                                                    viewModel.showToast("برای این همکار کد ملی ثبت نشده است.")
                                                else -> {
                                                    val digits = DateUtils.toEnglishDigits(emp.nationalCode).filter { it.isDigit() }
                                                    hostName = "WS-$digits"
                                                }
                                            }
                                        }
                                    )

                                    if ((isVoip || category == "چاپگر") && branchSecondarySubnet.isNotBlank() && !isDhcpMode) {
                                        Surface(
                                            shape = RoundedCornerShape(9.dp),
                                            color = extras.infoContainer,
                                            border = BorderStroke(0.65.dp, extras.info.copy(alpha = 0.3f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "برای تلفن‌های VoIP و چاپگرهای تحت شبکه فقط آدرس IP شعبه اصلی ذخیره می‌شود.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                            )
                                        }
                                    }

                                    HorizontalDivider(
                                        thickness = 0.65.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                    )

                                    // Visual Port Matrix Picker replacing horizontal 24-chip LazyRow
                                    PatchPanelPortPickerField(
                                        portCode = networkNode,
                                        onPortCodeChange = { next ->
                                            networkNode = next
                                            if (next.isNotBlank() && status == "موجود در انبار") {
                                                status = "فعال - تحویل"
                                            }
                                        },
                                        selectableNodes = selectableNodes,
                                        label = "نود پچ‌پنل",
                                        allowDisconnectOption = true,
                                        inputTestTag = "asset_network_node_input"
                                    )

                                    if (selectedNodePassThroughPartner != null) {
                                        val partner = selectedNodePassThroughPartner
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(Icons.Rounded.Lan, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                                                Text(
                                                    text = "اتصال مشترک عبوری (Pass-Through) همراه با ${partner.category} ${partner.brand} ${partner.model} (${partner.assetCode})",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // ==================== STEP 4: CUSTODY & LOCATION ====================
                    else -> {
                        item {
                            CompactFormCard(
                                title = "تحویل‌گیرنده و واحد استقرار",
                                icon = Icons.Rounded.Person
                            ) {
                                if (allEmployees.isNotEmpty()) {
                                    val nodeRequiresRecipient = isNetworkEnabled && networkNode.isNotBlank() &&
                                        BranchPresets.inferLocationType(selectedLocation, isStorage = false) != "technical"
                                    CompactFieldLabel(
                                        text = "همکار تحویل‌گیرنده (${DateUtils.formatNumber(allEmployees.size)} همکار)",
                                        required = nodeRequiresRecipient
                                    )
                                    if (nodeRequiresRecipient) {
                                        Text(
                                            text = "برای اتصال به نود شبکه، انتخاب همکار تحویل‌گیرنده یا واحد فنی الزامی است.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = extras.warning,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    SearchableEmployeePicker(
                                        employees = allEmployees,
                                        selectedEmployeeId = selectedEmployeeId,
                                        selectedEmployeeName = selectedEmployeeName,
                                        onEmployeeSelected = { emp ->
                                            if (emp == null) {
                                                selectedEmployeeId = null
                                                selectedEmployeeName = ""
                                                if (BranchPresets.inferLocationType(selectedLocation, isStorage = false) != "technical") {
                                                    networkNode = ""
                                                    if (status.startsWith("فعال")) status = "موجود در انبار"
                                                }
                                            } else {
                                                selectedEmployeeId = emp.id
                                                selectedEmployeeName = emp.fullName
                                                if (emp.defaultLocation.isNotBlank()) {
                                                    selectedLocation = emp.defaultLocation
                                                }
                                                status = "فعال - تحویل"
                                            }
                                        }
                                    )
                                }

                                // Single-line Searchable Picker for Location / Unit (with custom entry)
                                CompactPickerField(
                                    value = selectedLocation,
                                    placeholder = "انتخاب یا وارد کردن واحد / اتاق استقرار",
                                    onClick = { showLocationSheet = true },
                                    label = "واحد / اتاق استقرار",
                                    required = true,
                                    leadingIcon = Icons.Rounded.MeetingRoom,
                                    leadingTint = MaterialTheme.colorScheme.secondary,
                                    isHighlighted = selectedLocation.isNotBlank(),
                                    testTagName = "asset_location_picker_btn"
                                )
                            }
                        }

                        item {
                            CompactFormCard(
                                title = "یادداشت فنی",
                                icon = Icons.Rounded.Description
                            ) {
                                CompactTextField(
                                    value = notes,
                                    onValueChange = { notes = it },
                                    placeholder = "توضیحات، وضعیت ظاهری، متعلقات...",
                                    singleLine = false,
                                    minLines = 2,
                                    maxLines = 4
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showStatusSheet) {
        SearchablePickerSheet(
            title = "انتخاب وضعیت تجهیز",
            subtitle = "وضعیت بهره‌برداری یا انبارش دستگاه را مشخص کنید",
            options = BranchPresets.assetStatuses.map { st ->
                val dot = when {
                    st.startsWith("فعال") -> extras.success
                    st.contains("انبار") -> extras.info
                    st.contains("تعمیر") -> extras.warning
                    else -> extras.error
                }
                val desc = when {
                    st.startsWith("فعال") -> "تحویل به همکار یا مستقر در اتاق فنی"
                    st.contains("انبار") -> "موجود در انبار و آماده تخصیص (قطع خودکار از همکار و پورت)"
                    st == "در انتظار تعمیر" -> "دارای ایراد و در صف رسیدگی"
                    st == "در حال تعمیر" -> "ارسال‌شده به تعمیرگاه یا در حال بررسی فنی"
                    else -> "خارج از رده و غیرقابل استفاده (قطع خودکار از همکار و پورت)"
                }
                PickerOptionItem(
                    id = st,
                    title = st,
                    subtitle = desc,
                    dotColor = dot
                )
            },
            selectedId = status,
            onSelect = { opt ->
                val st = opt.title
                status = st
                if (st.contains("انبار") || st.contains("اسقاط")) {
                    selectedEmployeeId = null
                    selectedEmployeeName = ""
                    networkNode = ""
                }
            },
            onDismiss = { showStatusSheet = false }
        )
    }

    activeHardwareSheet?.let { spec ->
        SearchablePickerSheet(
            title = spec.title,
            subtitle = "${DateUtils.formatNumber(spec.options.size)} گزینه تعریف‌شده",
            options = spec.options.map { optVal ->
                PickerOptionItem(id = optVal, title = optVal)
            },
            selectedId = spec.selectedValue.takeIf { it.isNotBlank() },
            clearOptionLabel = "بدون مقدار (پاک کردن)",
            onClearSelect = { spec.onSelect("") },
            onSelect = { opt -> spec.onSelect(opt.title) },
            onDismiss = { activeHardwareSheet = null },
            searchPlaceholder = "جستجو یا تایپ مقدار جدید...",
            allowCustomEntryLabel = spec.quickAddLabel,
            onCustomEntry = { newVal ->
                viewModel.addConfigOption(BranchPresets.OPT_HARDWARE, spec.hwGroup, newVal)
                spec.onSelect(newVal)
            }
        )
    }

    if (showLocationSheet) {
        SearchablePickerSheet(
            title = "انتخاب واحد / اتاق استقرار",
            subtitle = "${DateUtils.formatNumber(allLocations.size)} واحد ثبت‌شده",
            options = allLocations.map { loc ->
                PickerOptionItem(
                    id = loc.name,
                    title = loc.name,
                    subtitle = listOfNotNull(
                        loc.floor.takeIf { it.isNotBlank() },
                        loc.building.takeIf { it.isNotBlank() }
                    ).joinToString(" | ").ifBlank { null },
                    badge = when (loc.locationType) {
                        "technical" -> "فنی"
                        "storage" -> "انبار"
                        else -> null
                    }
                )
            },
            selectedId = selectedLocation.takeIf { it.isNotBlank() },
            onSelect = { opt -> selectedLocation = opt.title },
            onDismiss = { showLocationSheet = false },
            searchPlaceholder = "جستجو یا تایپ نام واحد جدید...",
            allowCustomEntryLabel = "ایجاد سریع واحد",
            onCustomEntry = { custom ->
                selectedLocation = custom
                val branchId = activeBranch?.id ?: initialAsset.branchId
                if (branchId > 0L && allLocations.none { it.name.trim().equals(custom, ignoreCase = true) }) {
                    viewModel.saveLocation(
                        LocationEntity(
                            branchId = branchId,
                            name = custom,
                            floor = "همکف",
                            building = "ساختمان مرکزی"
                        )
                    )
                }
            }
        )
    }

    activeCameraScanTarget?.let { target ->
        CameraCodeScannerDialog(
            title = when (target) {
                CameraScanTarget.SMART_LABEL -> "اسکن هوشمند برچسب تجهیز"
                else -> "اسکن بارکد شماره سریال دستگاه"
            },
            scanTarget = target,
            branchCodeHint = branchCodeDigits,
            extraKnownBrands = suggestedBrands,
            initialMode = when (target) {
                CameraScanTarget.SMART_LABEL -> CameraScanMode.SMART_LABEL
                else -> CameraScanMode.BARCODE
            },
            onCodeScanned = { scanned ->
                serialNumber = scanned
                activeCameraScanTarget = null
            },
            onSmartLabelScanned = if (target == CameraScanTarget.SMART_LABEL) {
                { result ->
                    if (result.serialNumber.isNotBlank()) serialNumber = result.serialNumber
                    if (!isPcCase) {
                        if (result.brand.isNotBlank()) brand = result.brand
                        if (result.model.isNotBlank()) model = result.model
                        if (result.brand.isNotBlank()) {
                            viewModel.ensureBrandAndModelOption(category, result.brand, result.model)
                        }
                    }
                    val summary = listOfNotNull(
                        result.brand.takeIf { !isPcCase && it.isNotBlank() }?.let { "برند $it" },
                        result.model.takeIf { !isPcCase && it.isNotBlank() }?.let { "مدل $it" },
                        result.serialNumber.takeIf { it.isNotBlank() }?.let { "سریال $it" }
                    ).joinToString(" | ")
                    if (summary.isNotBlank()) {
                        viewModel.showToast("اطلاعات ثبت شد: $summary")
                    }
                    activeCameraScanTarget = null
                }
            } else null,
            onDismiss = { activeCameraScanTarget = null }
        )
    }
}
