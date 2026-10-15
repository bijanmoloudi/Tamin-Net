package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BrandTealSecondary
import com.example.viewmodel.AppViewModel
import com.example.viewmodel.ScreenTab

@Composable
fun MoreMenuScreen(
    viewModel: AppViewModel,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    Column {
                        Text(
                            text = "سامانه نگهداری و تعمیرات نت تأمین",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "سازمان تأمین اجتماعی • شعبه ۱۴ اداری",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "بخش‌های مدیریتی",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
            )
        }

        item {
            MoreMenuItemCard(
                title = "مدیریت کارمندان و صورتجلسات تحویل",
                subtitle = "ثبت نام، کد پرسنلی، کد ملی و مشاهده اموال اختصاص یافته به هر همکار",
                icon = Icons.Default.People,
                iconColor = MaterialTheme.colorScheme.primary,
                onClick = { viewModel.navigateTo(ScreenTab.Employees) }
            )
        }

        item {
            MoreMenuItemCard(
                title = "محل‌های استقرار و اتاق‌ها",
                subtitle = "مدیریت ۱۷ واحد سازمانی پیش‌فرض، انبار خدمات، انبار راکد و اتاق سرور",
                icon = Icons.Default.MeetingRoom,
                iconColor = BrandTealSecondary,
                onClick = { viewModel.navigateTo(ScreenTab.Locations) }
            )
        }

        item {
            MoreMenuItemCard(
                title = "گزارش‌گیری تخصصی و خروجی اکسل",
                subtitle = "خروجی جامع اموال اداره، اموال کارمند X، لیست مانیتورها و تیکت‌ها با فرمت CSV/Excel",
                icon = Icons.Default.Assessment,
                iconColor = Color(0xFFD97706),
                onClick = { viewModel.navigateTo(ScreenTab.Reports) }
            )
        }

        item {
            MoreMenuItemCard(
                title = "تنظیمات، گزینه‌ها و پشتیبان‌گیری",
                subtitle = "افزودن و ویرایش برندها، مدل‌ها، پردازنده‌ها، اطلاعات شعبه و بازنشانی دیتابیس",
                icon = Icons.Default.Settings,
                iconColor = MaterialTheme.colorScheme.outline,
                onClick = { viewModel.navigateTo(ScreenTab.Settings) }
            )
        }
    }
}

@Composable
fun MoreMenuItemCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconColor: Color,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color.White),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.5.dp, pressedElevation = 6.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, com.example.ui.theme.CardBorderStroke),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = iconColor.copy(alpha = 0.12f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            Icon(
                imageVector = Icons.Default.ChevronLeft,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.outline
            )
        }
    }
}
