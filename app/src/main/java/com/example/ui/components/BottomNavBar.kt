package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BrandNavyPrimary
import com.example.ui.theme.BrandTealSecondary
import com.example.viewmodel.ScreenTab

data class NavItem(
    val tab: ScreenTab,
    val icon: ImageVector,
    val label: String
)

@Composable
fun BottomNavBar(
    currentTab: ScreenTab,
    onTabSelected: (ScreenTab) -> Unit
) {
    val items = listOf(
        NavItem(ScreenTab.Dashboard, Icons.Default.Dashboard, "داشبورد"),
        NavItem(ScreenTab.AssetCatalog, Icons.Default.Inventory2, "اموال"),
        NavItem(ScreenTab.NetworkAndNodes, Icons.Default.Lan, "شبکه و نود"),
        NavItem(ScreenTab.Maintenance, Icons.Default.BuildCircle, "تعمیرات"),
        NavItem(ScreenTab.MoreMenu, Icons.Default.MenuOpen, "بیشتر")
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(elevation = 12.dp, shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp), spotColor = Color(0x22002444))
            .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
    ) {
        NavigationBar(
            containerColor = Color.White,
            tonalElevation = 0.dp
        ) {
            items.forEach { item ->
                val isSelected = currentTab == item.tab ||
                        (item.tab == ScreenTab.MoreMenu && currentTab in listOf(
                            ScreenTab.Employees,
                            ScreenTab.Locations,
                            ScreenTab.Reports,
                            ScreenTab.Settings
                        ))

                NavigationBarItem(
                    selected = isSelected,
                    onClick = { onTabSelected(item.tab) },
                    icon = {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            modifier = Modifier.size(24.dp)
                        )
                    },
                    label = {
                        Text(
                            text = item.label,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = BrandNavyPrimary,
                        selectedTextColor = BrandNavyPrimary,
                        indicatorColor = Color(0xFFE2EDFC),
                        unselectedIconColor = Color(0xFF64748B),
                        unselectedTextColor = Color(0xFF64748B)
                    ),
                    modifier = Modifier.testTag("nav_item_${item.tab.route}")
                )
            }
        }
    }
}
