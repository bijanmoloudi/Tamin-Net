package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.LocalThemeExtras
import com.example.utils.DateUtils
import com.example.viewmodel.ScreenTab

data class NavItem(
    val tab: ScreenTab,
    val icon: ImageVector,
    val label: String
)

private val primaryNavItems = listOf(
    NavItem(ScreenTab.Dashboard, Icons.Rounded.Dashboard, "داشبورد"),
    NavItem(ScreenTab.AssetCatalog, Icons.Rounded.Inventory2, "تجهیزات"),
    NavItem(ScreenTab.NetworkAndNodes, Icons.Rounded.Lan, "شبکه"),
    NavItem(ScreenTab.Maintenance, Icons.Rounded.BuildCircle, "تعمیرات"),
    NavItem(ScreenTab.MoreMenu, Icons.Rounded.Apps, "بیشتر")
)

private fun isNavItemSelected(itemTab: ScreenTab, currentTab: ScreenTab): Boolean {
    return currentTab == itemTab || (
        itemTab == ScreenTab.MoreMenu && currentTab in listOf(
            ScreenTab.Employees,
            ScreenTab.Locations,
            ScreenTab.Consumables,
            ScreenTab.Reports,
            ScreenTab.PresetsManager,
            ScreenTab.UsbSync,
            ScreenTab.Branches,
            ScreenTab.Settings
        )
    )
}

/**
 * Slim modern UniFi / Linear-style Bottom Bar with crisp top accent line indicator on the active tab,
 * saving ~18dp of vertical screen height compared to standard tall M3 NavigationBar.
 */
@Composable
fun BottomNavBar(
    currentTab: ScreenTab,
    openTicketCount: Int = 0,
    onTabSelected: (ScreenTab) -> Unit
) {
    val extras = LocalThemeExtras.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = if (extras.isDark) 0.dp else 6.dp,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            HorizontalDivider(
                thickness = 0.75.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (extras.isDark) 0.9f else 0.65f)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                primaryNavItems.forEach { item ->
                    val isSelected = isNavItemSelected(item.tab, currentTab)
                    val activeColor = MaterialTheme.colorScheme.primary
                    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(bounded = true, color = activeColor.copy(alpha = 0.16f)),
                                onClick = { onTabSelected(item.tab) }
                            )
                            .testTag("nav_item_${item.tab.route}"),
                        contentAlignment = Alignment.Center
                    ) {
                        // Crisp top active bar indicator (UniFi / Linear dock signature)
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .width(30.dp)
                                    .height(2.75.dp)
                                    .clip(RoundedCornerShape(bottomStart = 3.dp, bottomEnd = 3.dp))
                                    .background(activeColor)
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.label,
                                    tint = if (isSelected) activeColor else inactiveColor,
                                    modifier = Modifier.size(21.dp)
                                )
                                if (item.tab == ScreenTab.Maintenance && openTicketCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .offset(x = 7.dp, y = (-4).dp)
                                            .defaultMinSize(minWidth = 15.dp, minHeight = 15.dp)
                                            .clip(CircleShape)
                                            .background(extras.error)
                                            .padding(horizontal = 3.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = DateUtils.formatNumber(openTicketCount),
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                            Text(
                                text = item.label,
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (isSelected) activeColor else inactiveColor,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Adaptive NavigationRail for Tablets & Wide/Landscape Screens.
 */
@Composable
fun SideNavRail(
    currentTab: ScreenTab,
    openTicketCount: Int = 0,
    onTabSelected: (ScreenTab) -> Unit
) {
    val extras = LocalThemeExtras.current
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        tonalElevation = 0.dp,
        modifier = Modifier.fillMaxHeight()
    ) {
        NavigationRail(
            containerColor = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(vertical = 12.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_nettamin_icon_art),
                contentDescription = "تأمین نت",
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(11.dp))
            )

            Spacer(modifier = Modifier.height(14.dp))

            primaryNavItems.forEach { item ->
                val isSelected = isNavItemSelected(item.tab, currentTab)
                NavigationRailItem(
                    selected = isSelected,
                    onClick = { onTabSelected(item.tab) },
                    icon = {
                        BadgedBox(
                            badge = {
                                if (item.tab == ScreenTab.Maintenance && openTicketCount > 0) {
                                    Badge(containerColor = extras.error) {
                                        Text(
                                            text = DateUtils.formatNumber(openTicketCount),
                                            fontSize = 9.sp,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    },
                    label = {
                        Text(
                            text = item.label,
                            fontSize = 10.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    colors = NavigationRailItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier
                        .padding(vertical = 2.dp)
                        .testTag("rail_item_${item.tab.route}")
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            HorizontalDivider(
                modifier = Modifier
                    .width(40.dp)
                    .padding(vertical = 8.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            )

            val quickSubItems = listOf(
                NavItem(ScreenTab.Employees, Icons.Rounded.Groups, "پرسنل"),
                NavItem(ScreenTab.Consumables, Icons.Rounded.Inventory, "مصرفی"),
                NavItem(ScreenTab.Reports, Icons.Rounded.Assessment, "گزارش")
            )
            quickSubItems.forEach { sub ->
                val isSelected = currentTab == sub.tab
                NavigationRailItem(
                    selected = isSelected,
                    onClick = { onTabSelected(sub.tab) },
                    icon = {
                        Icon(
                            imageVector = sub.icon,
                            contentDescription = sub.label,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    label = {
                        Text(
                            text = sub.label,
                            fontSize = 10.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    colors = NavigationRailItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.secondary,
                        selectedTextColor = MaterialTheme.colorScheme.secondary,
                        indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier.testTag("rail_sub_${sub.tab.route}")
                )
            }
        }
    }
}
