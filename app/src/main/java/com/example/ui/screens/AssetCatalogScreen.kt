package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entities.AssetEntity
import com.example.ui.theme.*
import com.example.utils.DateUtils
import com.example.viewmodel.AppViewModel

@Composable
fun AssetCatalogScreen(
    viewModel: AppViewModel,
    modifier: Modifier = Modifier
) {
    val assets by viewModel.filteredAssets.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedCategory by viewModel.selectedCategoryFilter.collectAsState()
    val selectedStatus by viewModel.selectedStatusFilter.collectAsState()

    val categories = listOf("همه", "رایانه‌ها", "مانیتورها", "پرینترها", "تجهیزات پسیو")
    val statuses = listOf("همه", "تحویل‌شده", "در انبار", "در تعمیر")
    var assetToDelete by remember { mutableStateOf<AssetEntity?>(null) }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Search Bar with Barcode Trigger Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(18.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    border = BorderStroke(1.dp, CardBorderStroke)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = BrandNavyPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        TextField(
                            value = searchQuery,
                            onValueChange = { viewModel.setSearchQuery(it) },
                            placeholder = {
                                Text(
                                    text = "جستجوی کد اموال، مدل، نود یا نام همکار...",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                )
                            },
                            singleLine = true,
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("asset_search_input")
                        )

                        IconButton(
                            onClick = { viewModel.showBarcodeScanModal.value = true },
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFEBF3FC)),
                        ) {
                            Icon(
                                imageVector = Icons.Default.QrCodeScanner,
                                contentDescription = "Scan",
                                tint = BrandNavyPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // 2. Category Filter Pills with Tactile Elevation
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        val isSelected = selectedCategory == cat
                        Surface(
                            onClick = { viewModel.setCategoryFilter(cat) },
                            color = if (isSelected) BrandNavyPrimary else Color.White,
                            contentColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                            shape = RoundedCornerShape(14.dp),
                            shadowElevation = if (isSelected) 3.dp else 1.dp,
                            border = if (!isSelected) BorderStroke(1.dp, CardBorderStroke) else null,
                            modifier = Modifier.testTag("cat_filter_$cat")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = cat,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                                if (cat == "همه") {
                                    Surface(
                                        color = if (isSelected) Color.White.copy(alpha = 0.2f) else Color(0xFFF1F5F9),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = DateUtils.formatNumber(assets.size),
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Status Filter Pills
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    statuses.forEach { st ->
                        val isSelected = selectedStatus == st
                        Surface(
                            onClick = { viewModel.setStatusFilter(st) },
                            color = if (isSelected) BrandTealSecondary else Color.White,
                            contentColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            shadowElevation = if (isSelected) 2.dp else 0.5.dp,
                            border = if (!isSelected) BorderStroke(1.dp, CardBorderStroke) else null
                        ) {
                            Text(
                                text = st,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // 4. Results Count Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${DateUtils.formatNumber(assets.size)} قلم تجهیزات نمایش داده شده",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                    Surface(
                        onClick = { viewModel.showToast("فهرست بر اساس کد اموال مرتب شد.") },
                        color = Color.White,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, CardBorderStroke)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.SwapVert,
                                contentDescription = "Sort",
                                tint = BrandNavyPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "مرتب‌سازی",
                                fontSize = 11.sp,
                                color = BrandNavyPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // 5. Asset List Cards
            if (assets.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, CardBorderStroke),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 24.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(36.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFF1F5F9)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SearchOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "موردی با این مشخصات یافت نشد",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "فیلترها را تغییر داده یا از اسکنر بارکد استفاده کنید.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(assets, key = { it.id }) { asset ->
                    ModernAssetCard(
                        asset = asset,
                        onDetailsClick = { viewModel.showAssetDetailDialog.value = asset },
                        onTransferClick = { viewModel.showTransferDialog.value = asset },
                        onRepairClick = { viewModel.showAddTicketDialog.value = asset },
                        onEditClick = { viewModel.showAddEditAssetDialog.value = asset },
                        onDeleteClick = { assetToDelete = asset }
                    )
                }
            }
        }

        // Floating Bottom Actions Bar (Scan Barcode & Add Asset)
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = { viewModel.showBarcodeScanModal.value = true },
                colors = ButtonDefaults.buttonColors(containerColor = BrandNavyPrimary),
                shape = RoundedCornerShape(24.dp),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp, pressedElevation = 8.dp),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                modifier = Modifier.testTag("fab_scan_barcode")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.QrCodeScanner,
                        contentDescription = "Scan",
                        modifier = Modifier.size(20.dp)
                    )
                    Text(text = "اسکن بارکد", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            Button(
                onClick = {
                    viewModel.showAddEditAssetDialog.value = AssetEntity(
                        assetCode = "SSA-PC-${(1000..9999).random()}",
                        category = "کامپیوتر",
                        computerType = "کیس",
                        brand = "Master Tech",
                        model = "MP600",
                        status = "فعال - تحویل",
                        currentLocationName = "فناوری اطلاعات"
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrandNavyPrimary,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(24.dp),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp, pressedElevation = 8.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                modifier = Modifier.testTag("fab_add_asset")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(text = "ثبت دارایی جدید", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (assetToDelete != null) {
            val toDelete = assetToDelete!!
            AlertDialog(
                onDismissRequest = { assetToDelete = null },
                title = { Text("حذف دارایی", fontWeight = FontWeight.Bold) },
                text = { Text("آیا از حذف دارایی «${toDelete.brand} ${toDelete.model}» با کد اموال ${toDelete.assetCode} اطمینان دارید؟") },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.deleteAsset(toDelete)
                            assetToDelete = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("حذف")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { assetToDelete = null }) {
                        Text("انصراف")
                    }
                }
            )
        }
    }
}

@Composable
fun ModernAssetCard(
    asset: AssetEntity,
    onDetailsClick: () -> Unit,
    onTransferClick: () -> Unit,
    onRepairClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(22.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.5.dp, pressedElevation = 6.dp),
        border = BorderStroke(1.dp, CardBorderStroke),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onDetailsClick() }
            .testTag("asset_card_${asset.assetCode}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header: Category Icon + Title & Specs + Status Badge + Quick Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    // Category Icon Avatar
                    val (catIcon, catBg, catTint) = when (asset.category) {
                        "کامپیوتر" -> Triple(Icons.Default.Computer, Color(0xFFE2EDFC), BrandNavyPrimary)
                        "مانیتور" -> Triple(Icons.Default.Monitor, Color(0xFFD4F7F2), BrandTealSecondary)
                        "چاپگر" -> Triple(Icons.Default.Print, Color(0xFFF3E8FF), Color(0xFF7E22CE))
                        "اسکنر" -> Triple(Icons.Default.DocumentScanner, Color(0xFFFEF3C7), Color(0xFFB45309))
                        "تلفن" -> Triple(Icons.Default.PhoneInTalk, Color(0xFFE0F2FE), Color(0xFF0369A1))
                        else -> Triple(Icons.Default.Devices, Color(0xFFF1F5F9), Color(0xFF475569))
                    }

                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(catBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = catIcon,
                            contentDescription = asset.category,
                            tint = catTint,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Column {
                        val titlePrefix = when (asset.category) {
                            "کامپیوتر" -> if (asset.computerType == "مینی پی سی") "مینی‌پی‌سی" else "کیس کامپیوتر"
                            "مانیتور" -> "مانیتور"
                            "چاپگر" -> "پرینتر"
                            else -> asset.category
                        }
                        Text(
                            text = "$titlePrefix ${asset.brand} ${asset.model}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        // Specs text
                        val specsText = buildString {
                            if (asset.screenSize.isNotBlank()) append("${asset.screenSize} · IPS Panel")
                            if (asset.cpuType.isNotBlank()) append("${asset.cpuType} ${asset.cpuSeries}")
                            if (asset.ramSize.isNotBlank()) append(" · ${asset.ramSize}")
                            if (asset.storageDetails.isNotBlank()) append(" · ${asset.storageDetails}")
                            if (asset.status.contains("تعمیر")) append("نقص فنی فیوزینگ · تیکت فنی")
                        }
                        if (specsText.isNotBlank()) {
                            Text(
                                text = specsText,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (asset.status.contains("تعمیر")) Color(0xFFB45309) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Actions Column: Status Badge + Edit & Delete
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val (badgeBg, badgeText, badgeColor) = when {
                        asset.status.contains("فعال") -> Triple(Color(0xFFECFDF5), "فعال", Color(0xFF047857))
                        asset.status.contains("تعمیر") -> Triple(Color(0xFFFEF3C7), "در تعمیر", Color(0xFFB45309))
                        asset.status.contains("انبار") -> Triple(Color(0xFFCCFBF1), "در انبار", Color(0xFF0F766E))
                        else -> Triple(Color(0xFFF1F5F9), asset.status, MaterialTheme.colorScheme.onSurface)
                    }

                    Surface(
                        color = badgeBg,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(badgeColor)
                            )
                            Text(
                                text = badgeText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = badgeColor
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(
                            onClick = onEditClick,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "ویرایش",
                                tint = BrandNavyPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        IconButton(
                            onClick = onDeleteClick,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "حذف",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Network Telemetry & S/N Module Card (Replacing boring plain lines)
            Surface(
                color = Color(0xFFF8FAFC),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (asset.networkNode.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(text = "Node:", fontSize = 10.sp, color = MaterialTheme.colorScheme.outline)
                            Surface(
                                color = BrandNavyPrimary.copy(alpha = 0.1f),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = asset.networkNode,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BrandNavyPrimary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }

                    if (asset.ipBranch1.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(text = "IP:", fontSize = 10.sp, color = MaterialTheme.colorScheme.outline)
                            Text(
                                text = asset.ipBranch1,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = BrandTealSecondary
                            )
                        }
                    }

                    if (asset.serialNumber.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(text = "S/N:", fontSize = 10.sp, color = MaterialTheme.colorScheme.outline)
                            Text(
                                text = asset.serialNumber,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Footer Row: Asset Code Pill, User/Location & Action Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = Color(0xFFEBF3FC),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Color(0xFFCCE1F8))
                    ) {
                        Text(
                            text = asset.assetCode,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = BrandNavyPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }

                    Text(
                        text = if (asset.currentEmployeeName.isNotBlank()) {
                            "${asset.currentEmployeeName} (${asset.currentLocationName})"
                        } else {
                            asset.currentLocationName
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // CTA Action Button with shadow
                when {
                    asset.status.contains("تعمیر") -> {
                        Button(
                            onClick = onRepairClick,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                        ) {
                            Text(text = "سوابق", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                    asset.status.contains("انبار") -> {
                        Button(
                            onClick = onTransferClick,
                            colors = ButtonDefaults.buttonColors(containerColor = BrandTealSecondary),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                        ) {
                            Text(text = "تخصیص", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                    else -> {
                        Surface(
                            onClick = onDetailsClick,
                            color = Color(0xFFF1F5F9),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "جزئیات",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BrandNavyPrimary
                                )
                                Icon(
                                    imageVector = Icons.Default.ChevronLeft,
                                    contentDescription = null,
                                    tint = BrandNavyPrimary,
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
