package com.example.ui.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entities.Assets
import com.example.ui.components.BranchIpLastOctetInput
import com.example.ui.components.ModernRtlDialog
import com.example.ui.components.RequiredFieldLabel
import com.example.ui.components.SearchableEmployeePicker
import com.example.ui.theme.*
import com.example.utils.BranchPresets
import com.example.utils.DateUtils
import com.example.viewmodel.AppViewModel

@Composable
fun AssetEditDialog(
    initialAsset: Assets,
    viewModel: AppViewModel,
    onDismiss: () -> Unit
) {
    val activeBranch by viewModel.activeBranch.collectAsStateWithLifecycle()
    val allEmployees by viewModel.allEmployees.collectAsStateWithLifecycle()
    val allLocations by viewModel.allLocations.collectAsStateWithLifecycle()
    val allNodes by viewModel.allBranchNodes.collectAsStateWithLifecycle()
    val allOptions by viewModel.allOptions.collectAsStateWithLifecycle()

    val isNew = initialAsset.id == 0L
    val branchCodeDigits = remember(activeBranch?.branchCode) {
        DateUtils.toEnglishDigits(activeBranch?.branchCode.orEmpty()).filter { it.isDigit() }.take(4)
    }

    // Default Social Security branch asset code prefix: <branchCode>/ (e.g. 6810/), fully editable if asset has another code
    val defaultCodePrefix = remember(branchCodeDigits) {
        if (branchCodeDigits.isNotEmpty()) "$branchCodeDigits/" else ""
    }

    var hasAssetTag by remember(initialAsset.id, initialAsset.hasAssetTag) {
        mutableStateOf(initialAsset.hasAssetTag)
    }

    var assetCode by remember(initialAsset.id, initialAsset.assetCode) {
        mutableStateOf(
            if (initialAsset.assetCode.isNotBlank()) initialAsset.assetCode else if (initialAsset.hasAssetTag) defaultCodePrefix else ""
        )
    }

    LaunchedEffect(defaultCodePrefix, hasAssetTag) {
        if (isNew && hasAssetTag && assetCode.isBlank() && defaultCodePrefix.isNotEmpty()) {
            assetCode = defaultCodePrefix
        }
    }

    var category by remember { mutableStateOf(initialAsset.category.ifBlank { "کامپیوتر" }) }
    var subType by remember {
        mutableStateOf(
            initialAsset.computerType.ifBlank {
                BranchPresets.subTypesForCategory(initialAsset.category.ifBlank { "کامپیوتر" }).firstOrNull().orEmpty()
            }
        )
    }
    var brand by remember { mutableStateOf(initialAsset.brand) }
    var model by remember { mutableStateOf(initialAsset.model) }
    var serialNumber by remember { mutableStateOf(initialAsset.serialNumber) }

    // Camera scanner target state (null = closed)
    var activeCameraScanTarget by remember { mutableStateOf<CameraScanTarget?>(null) }

    // Hardware & category-specific fields (#14, #15)
    var screenSize by remember { mutableStateOf(initialAsset.screenSize) }
    var cpuType by remember { mutableStateOf(initialAsset.cpuType) }
    var cpuSeries by remember { mutableStateOf(initialAsset.cpuSeries) }
    var ramSize by remember { mutableStateOf(initialAsset.ramSize) }
    var storageDetails by remember { mutableStateOf(initialAsset.storageDetails) }
    var motherboard by remember { mutableStateOf(initialAsset.motherboard) }
    var caseName by remember { mutableStateOf(initialAsset.caseName) }
    var powerRating by remember { mutableStateOf(initialAsset.powerRating) }
    var voipExtension by remember { mutableStateOf(initialAsset.voipExtension) }

    // Network fields
    var isNetworkEnabled by remember {
        mutableStateOf(
            initialAsset.isNetworkEnabled ||
                initialAsset.ipAddress.isNotBlank() ||
                initialAsset.secondaryIpAddress.isNotBlank() ||
                initialAsset.networkNode.isNotBlank() ||
                (isNew && initialAsset.category in listOf("کامپیوتر", "چاپگر", "تلفن VoIP", "تجهیزات شبکه", "تبلت و لپ‌تاپ"))
        )
    }
    var networkNode by remember { mutableStateOf(initialAsset.networkNode) }
    var ipAddress by remember { mutableStateOf(initialAsset.ipAddress) }
    var secondaryIpAddress by remember { mutableStateOf(initialAsset.secondaryIpAddress) }
    var macAddress by remember { mutableStateOf(initialAsset.macAddress) }

    // Assignment & Status
    var status by remember { mutableStateOf(initialAsset.status.ifBlank { "موجود در انبار" }) }
    var selectedEmployeeId by remember { mutableStateOf(initialAsset.currentEmployeeId) }
    var selectedEmployeeName by remember { mutableStateOf(initialAsset.currentEmployeeName) }
    var selectedLocation by remember {
        mutableStateOf(
            initialAsset.currentLocationName.ifBlank {
                allLocations.firstOrNull()?.name ?: "فناوری اطلاعات"
            }
        )
    }
    var notes by remember { mutableStateOf(initialAsset.notes) }

    // #14: Special PC Case mode -> hide Brand & Model, capture Motherboard + Case Name + CPU/RAM/Storage
    val isPcCase = category == "کامپیوتر" && subType == "کیس"
    val canHaveSecondaryIp = BranchPresets.supportsDualIp(category, subType)
    val branchSecondarySubnet = activeBranch?.secondarySubnetPrefix.orEmpty().trim()
    val showSecondaryIpField = canHaveSecondaryIp && (branchSecondarySubnet.isNotBlank() || secondaryIpAddress.isNotBlank())

    val availableFreeNodes = remember(allNodes, initialAsset.networkNode) {
        allNodes.filter { it.status == "idle" || it.nodeCode == initialAsset.networkNode }
    }

    // Dynamic options from ConfigOptionEntity (#2, #9, #10, #15)
    val suggestedBrands = remember(allOptions, category, subType) {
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
        if (dbSubBrands.isNotEmpty()) {
            val prioritized = preferredOrder.filter { pref -> dbSubBrands.any { it.equals(pref, ignoreCase = true) } }
            val remaining = dbSubBrands.filter { db -> prioritized.none { it.equals(db, ignoreCase = true) } }
            (prioritized + remaining).distinctBy { it.trim().lowercase() }
        } else if (category == "تجهیزات شبکه" && subType.isNotBlank()) {
            val allDefaultNetBrands = BranchPresets.brandsForCategory("تجهیزات شبکه")
            val customUserBrands = dbBrands.filter { db ->
                allDefaultNetBrands.none { it.equals(db, ignoreCase = true) }
            }
            (preferredOrder + customUserBrands).distinctBy { it.trim().lowercase() }
        } else if (dbBrands.isNotEmpty()) {
            val prioritized = preferredOrder.filter { pref ->
                dbBrands.any { it.equals(pref, ignoreCase = true) }
            }
            val remaining = dbBrands.filter { db ->
                prioritized.none { it.equals(db, ignoreCase = true) }
            }
            prioritized + remaining
        } else {
            preferredOrder
        }
    }

    val suggestedModels = remember(allOptions, category, brand, subType) {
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

            if (category == "تجهیزات شبکه" && subType.isNotBlank()) {
                if (dbSubModels.isNotEmpty()) {
                    dbSubModels
                } else {
                    val subSpecific = BranchPresets.modelsForBrand(category, cleanBrand, subType)
                    val allDefaultForBrand = BranchPresets.modelsForBrand(category, cleanBrand, "")
                    val customUserModels = dbModels.filter { db ->
                        allDefaultForBrand.none { it.equals(db, ignoreCase = true) }
                    }
                    if (subSpecific.isNotEmpty()) {
                        (subSpecific + customUserModels).distinctBy { it.trim().lowercase() }
                    } else {
                        dbModels.ifEmpty { allDefaultForBrand }
                    }
                }
            } else if (dbModels.isNotEmpty()) {
                dbModels
            } else {
                BranchPresets.modelsForBrand(category, cleanBrand, subType)
            }
        }
    }

    val suggestedSubTypes = remember(category) {
        BranchPresets.subTypesForCategory(category)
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
    val upsRatingOptions = remember(allOptions) { hwOptions(BranchPresets.HW_UPS_RATING, BranchPresets.upsRatings) }

    val hasManualAssetCode = remember(assetCode, defaultCodePrefix) {
        val cleaned = DateUtils.toEnglishDigits(assetCode).trim()
        cleaned.isNotBlank() && cleaned != defaultCodePrefix && !cleaned.endsWith("/")
    }

    val themeExtras = LocalThemeExtras.current

    ModernRtlDialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 600.dp)
                .fillMaxHeight(0.93f),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(themeExtras.palette.headerStart)
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isNew) "ثبت تجهیز جدید در شعبه" else "ویرایش مشخصات تجهیز",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "${activeBranch?.branchName ?: ""} | ثبت تجهیزات با برچسب یا فاقد برچسب اموال",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandTealContainer
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "بستن", tint = Color.White)
                    }
                }

                // Scrollable Form
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // #13: Smart Label Scanner CTA right at the top of Asset Registration!
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "اسکن هوشمند برچسب تجهیز",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "خوانش برند، مدل، شماره سریال و آدرس MAC از برچسب دستگاه با دوربین",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = { activeCameraScanTarget = CameraScanTarget.SMART_LABEL },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandTealSecondary),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier.testTag("smart_label_scan_btn")
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("اسکن هوشمند", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // 1. Category 1-Tap Chips (#18: clears irrelevant fields when switching category!)
                    item {
                        AssetSectionLabel("۱. نوع تجهیز")
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(BranchPresets.assetCategories) { cat ->
                                FilterChip(
                                    selected = category == cat,
                                    onClick = {
                                        if (category != cat) {
                                            category = cat
                                            subType = BranchPresets.subTypesForCategory(cat).firstOrNull().orEmpty()
                                            // Clear cross-category stale fields (#18)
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
                                            voipExtension = ""
                                            if (!BranchPresets.supportsDualIp(cat, subType)) {
                                                secondaryIpAddress = ""
                                            }
                                            isNetworkEnabled = cat in listOf("کامپیوتر", "چاپگر", "تلفن VoIP", "تجهیزات شبکه", "تبلت و لپ‌تاپ")
                                        }
                                    },
                                    label = { Text(cat, style = MaterialTheme.typography.labelMedium) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = BrandNavyPrimary,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                    }

                    // 2. Unlabeled Equipment Toggle + Optional Asset Code (6810/1234 format)
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (!hasAssetTag) StatusWarningContainer.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    1.dp,
                                    if (!hasAssetTag) StatusWarning.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "فاقد برچسب اموال",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (!hasAssetTag) StatusWarning else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "برای تجهیزات بدون پلاک اموال؛ شناسه داخلی خودکار صادر می‌شود",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Switch(
                                        checked = !hasAssetTag,
                                        onCheckedChange = { isUnlabeled ->
                                            hasAssetTag = !isUnlabeled
                                            if (!isUnlabeled) {
                                                if (assetCode.isBlank() || assetCode.startsWith("NT-", ignoreCase = true)) {
                                                    assetCode = defaultCodePrefix
                                                }
                                            }
                                        },
                                        modifier = Modifier.testTag("asset_no_tag_switch")
                                    )
                                }
                            }

                            if (hasAssetTag) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    OutlinedTextField(
                                        value = assetCode,
                                        onValueChange = { input ->
                                            assetCode = CameraCodeParser.normalizePersianAndPlateDigits(input)
                                                .replace(" ", "")
                                        },
                                        label = {
                                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                                Text("کد برچسب اموال شعبه (اختیاری)")
                                            }
                                        },
                                        placeholder = {
                                            Text(
                                                text = if (defaultCodePrefix.isNotEmpty()) "${defaultCodePrefix}1234" else "6810/1234",
                                                fontFamily = JetBrainsMonoFontFamily,
                                                textAlign = TextAlign.Left
                                            )
                                        },
                                        textStyle = TextStyle(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 17.sp,
                                            textAlign = TextAlign.Left,
                                            color = BrandNavyPrimary
                                        ),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("asset_code_input"),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "اگر خالی بماند، به‌صورت خودکار به عنوان «فاقد برچسب اموال» ثبت می‌شود",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (defaultCodePrefix.isNotEmpty() && !assetCode.startsWith(defaultCodePrefix)) {
                                        TextButton(
                                            onClick = { assetCode = defaultCodePrefix },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                        ) {
                                            Text(
                                                text = "درج $defaultCodePrefix",
                                                fontFamily = JetBrainsMonoFontFamily,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = BrandTealSecondary
                                            )
                                        }
                                    }
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = StatusInfoContainer.copy(alpha = 0.65f),
                                    border = BorderStroke(1.dp, StatusInfo.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Info,
                                            contentDescription = null,
                                            tint = StatusInfo,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = if (!isNew && initialAsset.assetCode.startsWith("NT-", ignoreCase = true)) {
                                                "شناسه پیگیری داخلی: ${initialAsset.assetCode} | قابل تخصیص به پرسنل، واحد یا انبار شعبه"
                                            } else {
                                                "شناسه داخلی یکتا (NT-${branchCodeDigits.ifBlank { "0000" }}-...) پس از ثبت به‌صورت خودکار ایجاد می‌شود و قابل تخصیص به پرسنل یا انبار است."
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3. Subtype Chips
                    if (suggestedSubTypes.isNotEmpty()) {
                        item {
                            AssetSectionLabel("زیرگروه تجهیز")
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(suggestedSubTypes) { st ->
                                    FilterChip(
                                        selected = subType == st,
                                        onClick = {
                                            subType = st
                                            if (category == "کامپیوتر" && st == "کیس") {
                                                brand = ""
                                                model = ""
                                            }
                                            if (!BranchPresets.supportsDualIp(category, st)) {
                                                secondaryIpAddress = ""
                                            }
                                        },
                                        label = { Text(st, style = MaterialTheme.typography.labelMedium) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = BrandTealSecondary,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // 4. Brand & Model (HIDDEN for Computer -> Case per #14; English & brand-scoped per #9, #10!)
                    if (!isPcCase) {
                        item {
                            AssetSectionLabel("۲. برند و مدل")
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(suggestedBrands) { b ->
                                    FilterChip(
                                        selected = brand.equals(b, ignoreCase = true),
                                        onClick = {
                                            if (!brand.equals(b, ignoreCase = true)) {
                                                brand = b
                                                model = ""
                                            }
                                        },
                                        label = { Text(b, style = MaterialTheme.typography.labelMedium) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = BrandTealSecondary,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = brand,
                                    onValueChange = { brand = it },
                                    label = { RequiredFieldLabel("برند") },
                                    placeholder = { Text("مثلاً HP") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("asset_brand_input"),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                OutlinedTextField(
                                    value = model,
                                    onValueChange = { model = it },
                                    label = { Text("مدل") },
                                    placeholder = { Text("انتخاب یا تایپ") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("asset_model_input"),
                                    shape = RoundedCornerShape(12.dp)
                                )
                            }
                            if (brand.isNotBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                if (suggestedModels.isNotEmpty()) {
                                    Text(
                                        text = "مدل‌های پیشنهادی برند $brand:",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = LightOnSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(suggestedModels) { m ->
                                            FilterChip(
                                                selected = model.equals(m, ignoreCase = true),
                                                onClick = { model = m },
                                                label = { Text(m, style = MaterialTheme.typography.labelSmall) }
                                            )
                                        }
                                    }
                                } else {
                                    Text(
                                        text = "مدل را تایپ کنید؛ پس از ذخیره خودکار به لیست انتخاب سریع برند $brand اضافه می‌شود.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = BrandTealSecondary
                                    )
                                }
                            }
                        }
                    }

                    // Serial Number with Camera Scan Button (LTR input)
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                OutlinedTextField(
                                    value = serialNumber,
                                    onValueChange = { serialNumber = DateUtils.toEnglishDigits(it).uppercase() },
                                    label = {
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                            Text("شماره سریال")
                                        }
                                    },
                                    textStyle = TextStyle(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        textAlign = TextAlign.Left,
                                        fontSize = 15.sp
                                    ),
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("asset_serial_input"),
                                    shape = RoundedCornerShape(12.dp)
                                )
                            }
                            FilledTonalButton(
                                onClick = { activeCameraScanTarget = CameraScanTarget.SERIAL_NUMBER },
                                modifier = Modifier
                                    .height(56.dp)
                                    .testTag("scan_serial_camera_btn"),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp)
                            ) {
                                Icon(Icons.Rounded.CameraAlt, contentDescription = "اسکن سریال با دوربین", modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("اسکن", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    // 5. Category-Specific Technical Specs (#14, #15)
                    if (category == "کامپیوتر" || category == "تبلت و لپ‌تاپ") {
                        item {
                            AssetSectionLabel(
                                if (isPcCase) "۲. مشخصات سخت‌افزاری کیس"
                                else "مشخصات سخت‌افزاری"
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (isPcCase) {
                                    Text("نام / مدل کیس:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(caseNameOptions) { cn ->
                                            FilterChip(
                                                selected = caseName.equals(cn, ignoreCase = true),
                                                onClick = { caseName = cn },
                                                label = { Text(cn, style = MaterialTheme.typography.labelSmall) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = BrandTealSecondary,
                                                    selectedLabelColor = Color.White
                                                )
                                            )
                                        }
                                    }
                                    OutlinedTextField(
                                        value = caseName,
                                        onValueChange = { caseName = it },
                                        label = { RequiredFieldLabel("نام کیس") },
                                        placeholder = { Text("مثلاً: Green Ava یا Master Tech T300") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("asset_case_name_input"),
                                        shape = RoundedCornerShape(12.dp)
                                    )

                                    Text("مادربورد:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(motherboardOptions) { mb ->
                                            FilterChip(
                                                selected = motherboard.equals(mb, ignoreCase = true),
                                                onClick = { motherboard = mb },
                                                label = { Text(mb, style = MaterialTheme.typography.labelSmall) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = BrandNavyPrimary,
                                                    selectedLabelColor = Color.White
                                                )
                                            )
                                        }
                                    }
                                    OutlinedTextField(
                                        value = motherboard,
                                        onValueChange = { motherboard = it },
                                        label = { Text("مدل مادربورد") },
                                        placeholder = { Text("مثلاً: Asus H610M-K") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("asset_motherboard_input"),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                }

                                Text("پردازنده:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(cpuTypeOptions) { c ->
                                        FilterChip(
                                            selected = cpuType == c,
                                            onClick = { cpuType = if (cpuType == c) "" else c },
                                            label = { Text(c) }
                                        )
                                    }
                                }
                                Text("نسل پردازنده:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(cpuSeriesOptions) { s ->
                                        FilterChip(
                                            selected = cpuSeries == s,
                                            onClick = { cpuSeries = if (cpuSeries == s) "" else s },
                                            label = { Text(s) }
                                        )
                                    }
                                }
                                Text("حافظه رم:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(ramOptions) { r ->
                                        FilterChip(
                                            selected = ramSize == r,
                                            onClick = { ramSize = if (ramSize == r) "" else r },
                                            label = { Text("RAM $r") }
                                        )
                                    }
                                }
                                Text("هارد / SSD:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(storageListOptions) { st ->
                                        FilterChip(
                                            selected = storageDetails == st,
                                            onClick = { storageDetails = if (storageDetails == st) "" else st },
                                            label = { Text(st) }
                                        )
                                    }
                                }
                            }
                        }
                    } else if (category == "مانیتور") {
                        item {
                            AssetSectionLabel("سایز صفحه نمایش")
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(monitorSizeOptions) { sz ->
                                    FilterChip(
                                        selected = screenSize == sz,
                                        onClick = { screenSize = if (screenSize == sz) "" else sz },
                                        label = { Text(sz) }
                                    )
                                }
                            }
                        }
                    } else if (category == "UPS") {
                        item {
                            AssetSectionLabel("توان UPS")
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(upsRatingOptions) { p ->
                                    FilterChip(
                                        selected = powerRating == p,
                                        onClick = { powerRating = if (powerRating == p) "" else p },
                                        label = { Text(p) }
                                    )
                                }
                            }
                        }
                    } else if (category == "تلفن VoIP") {
                        item {
                            OutlinedTextField(
                                value = voipExtension,
                                onValueChange = { voipExtension = DateUtils.toEnglishDigits(it) },
                                label = { Text("شماره داخلی VoIP") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                    }

                    // 6. Network Integration (#16: Prominent teal LTR prefix + compact numeric last-octet box!)
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.Lan, contentDescription = null, tint = BrandTealSecondary)
                                        Text("متصل به شبکه شعبه", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    }
                                    Switch(checked = isNetworkEnabled, onCheckedChange = { isNetworkEnabled = it })
                                }

                                if (isNetworkEnabled) {
                                    val primaryIpTitle = when {
                                        showSecondaryIpField -> "آدرس IP اول شعبه | عدد آخر را وارد کنید:"
                                        category == "تلفن VoIP" -> "آدرس IP تلفن VoIP (شعبه اصلی) | عدد آخر را وارد کنید:"
                                        category == "چاپگر" -> "آدرس IP چاپگر شبکه (شعبه اصلی) | عدد آخر را وارد کنید:"
                                        else -> "آدرس IP شعبه | عدد آخر را وارد کنید:"
                                    }
                                    BranchIpLastOctetInput(
                                        subnetPrefix = activeBranch?.subnetPrefix ?: "172.31.",
                                        ipAddress = ipAddress,
                                        onIpAddressChange = { ipAddress = it },
                                        titleLabel = primaryIpTitle
                                    )

                                    if ((category == "تلفن VoIP" || category == "چاپگر") && branchSecondarySubnet.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = StatusInfoContainer.copy(alpha = 0.6f),
                                            border = BorderStroke(1.dp, StatusInfo.copy(alpha = 0.3f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "برای تلفن‌های VoIP و چاپگرهای تحت شبکه فقط آدرس IP شعبه اصلی ذخیره می‌شود و نیازی به رنج شعبه ادغامی نیست.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                            )
                                        }
                                    }

                                    if (showSecondaryIpField) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                                        BranchIpLastOctetInput(
                                            subnetPrefix = branchSecondarySubnet.ifBlank { activeBranch?.subnetPrefix ?: "172.31." },
                                            ipAddress = secondaryIpAddress,
                                            onIpAddressChange = { secondaryIpAddress = it },
                                            titleLabel = "آدرس IP دوم ویندوز | عدد آخر را وارد کنید:",
                                            fullIpTitleLabel = "آدرس کامل IP دوم:",
                                            isSecondary = true,
                                            inputTestTag = "secondary_ip_last_octet_input"
                                        )
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = networkNode,
                                            onValueChange = { networkNode = DateUtils.toEnglishDigits(it).uppercase() },
                                            label = { Text("کد نود / پچ‌پنل") },
                                            placeholder = { Text("مثلاً A05") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        OutlinedTextField(
                                            value = macAddress,
                                            onValueChange = { macAddress = DateUtils.toEnglishDigits(it).uppercase() },
                                            label = { Text("آدرس MAC") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                    }

                                    if (availableFreeNodes.isNotEmpty()) {
                                        Text(
                                            text = "پورت‌های آزاد پچ‌پنل شعبه:",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            items(availableFreeNodes.take(20)) { freeNode ->
                                                FilterChip(
                                                    selected = networkNode == freeNode.nodeCode,
                                                    onClick = { networkNode = freeNode.nodeCode },
                                                    label = {
                                                        Text(
                                                            freeNode.nodeCode,
                                                            fontFamily = JetBrainsMonoFontFamily,
                                                            style = MaterialTheme.typography.labelSmall
                                                        )
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 7. Status, Searchable Custodian Picker (#12), & Location
                    item {
                        AssetSectionLabel("۳. وضعیت، تحویل‌گیرنده و واحد استقرار")
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(BranchPresets.assetStatuses) { st ->
                                FilterChip(
                                    selected = status == st,
                                    onClick = {
                                        status = st
                                        if (st.contains("انبار") || st.contains("اسقاط")) {
                                            selectedEmployeeId = null
                                            selectedEmployeeName = ""
                                        }
                                    },
                                    label = { Text(st, style = MaterialTheme.typography.labelMedium) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = BrandNavyPrimary,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                    }

                    // #12: Searchable Employee Picker built for 200+ personnel!
                    if (allEmployees.isNotEmpty()) {
                        item {
                            Text(
                                text = "تحویل‌گیرنده | ${DateUtils.formatNumber(allEmployees.size)} همکار:",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            SearchableEmployeePicker(
                                employees = allEmployees,
                                selectedEmployeeId = selectedEmployeeId,
                                selectedEmployeeName = selectedEmployeeName,
                                onEmployeeSelected = { emp ->
                                    if (emp == null) {
                                        selectedEmployeeId = null
                                        selectedEmployeeName = ""
                                        if (status.startsWith("فعال")) status = "موجود در انبار"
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
                    }

                    if (allLocations.isNotEmpty()) {
                        item {
                            Text("واحد استقرار:", style = MaterialTheme.typography.labelMedium, color = LightOnSurfaceVariant)
                            Spacer(modifier = Modifier.height(4.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(allLocations) { loc ->
                                    FilterChip(
                                        selected = selectedLocation == loc.name,
                                        onClick = { selectedLocation = loc.name },
                                        label = { Text(loc.name, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = selectedLocation,
                            onValueChange = { selectedLocation = it },
                            label = { RequiredFieldLabel("نام واحد / اتاق استقرار") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    item {
                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("یادداشت فنی") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }

                // Footer Buttons
                HorizontalDivider(color = LightOutlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("انصراف")
                    }
                    val isComputerFamily = category == "کامپیوتر" || category == "تبلت و لپ‌تاپ"
                    Button(
                        onClick = {
                            val effectiveHasAssetTag = hasAssetTag && hasManualAssetCode
                            val resolvedAssetCode = if (effectiveHasAssetTag) {
                                CameraCodeParser.normalizeCode(
                                    assetCode,
                                    CameraScanTarget.ASSET_CODE,
                                    branchCodeDigits
                                )
                            } else if (!isNew && initialAsset.assetCode.startsWith("NT-", ignoreCase = true)) {
                                initialAsset.assetCode
                            } else {
                                ""
                            }
                            // #14 & #18: Strictly sanitize category-specific specs before saving!
                            val sanitizedBrand = if (isPcCase) "" else brand.trim()
                            val sanitizedModel = if (isPcCase) "" else model.trim()
                            viewModel.saveAsset(
                                initialAsset.copy(
                                    branchId = activeBranch?.id ?: initialAsset.branchId,
                                    assetCode = resolvedAssetCode,
                                    hasAssetTag = effectiveHasAssetTag,
                                    category = category,
                                    computerType = subType,
                                    brand = sanitizedBrand,
                                    model = sanitizedModel,
                                    screenSize = if (category == "مانیتور") screenSize else "",
                                    cpuType = if (isComputerFamily) cpuType else "",
                                    cpuSeries = if (isComputerFamily) cpuSeries else "",
                                    ramSize = if (isComputerFamily) ramSize else "",
                                    storageDetails = if (isComputerFamily) storageDetails else "",
                                    motherboard = if (isPcCase) motherboard.trim() else "",
                                    caseName = if (isPcCase) caseName.trim() else "",
                                    powerRating = if (category == "UPS") powerRating else "",
                                    serialNumber = serialNumber.trim(),
                                    networkNode = if (isNetworkEnabled) networkNode.trim() else "",
                                    ipAddress = if (isNetworkEnabled) ipAddress.trim() else "",
                                    secondaryIpAddress = if (isNetworkEnabled && canHaveSecondaryIp) secondaryIpAddress.trim() else "",
                                    macAddress = if (isNetworkEnabled) macAddress.trim() else "",
                                    voipExtension = if (category == "تلفن VoIP") voipExtension.trim() else "",
                                    isNetworkEnabled = isNetworkEnabled,
                                    status = status,
                                    currentEmployeeId = selectedEmployeeId,
                                    currentEmployeeName = selectedEmployeeName,
                                    currentLocationName = selectedLocation.trim().ifBlank { "فناوری اطلاعات" },
                                    notes = notes.trim()
                                )
                            )
                        },
                        enabled = true,
                        modifier = Modifier
                            .weight(1.4f)
                            .heightIn(min = 48.dp)
                            .testTag("save_asset_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandNavyPrimary)
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isNew) "ثبت تجهیز" else "ذخیره تغییرات", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    // Real Camera Scanner Modal (Smart Label OR Serial Barcode)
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
                    if (result.macAddress.isNotBlank()) {
                        macAddress = result.macAddress
                        isNetworkEnabled = true
                    }
                    if (!isPcCase) {
                        if (result.brand.isNotBlank()) brand = result.brand
                        if (result.model.isNotBlank()) model = result.model
                        if (result.brand.isNotBlank()) {
                            viewModel.ensureBrandAndModelOption(category, result.brand, result.model)
                        }
                    }
                    val summary = listOfNotNull(
                        result.brand.takeIf { it.isNotBlank() }?.let { "برند $it" },
                        result.model.takeIf { it.isNotBlank() }?.let { "مدل $it" },
                        result.serialNumber.takeIf { it.isNotBlank() }?.let { "سریال $it" },
                        result.macAddress.takeIf { it.isNotBlank() }?.let { "MAC $it" }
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

@Composable
private fun AssetSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(bottom = 4.dp)
    )
}
