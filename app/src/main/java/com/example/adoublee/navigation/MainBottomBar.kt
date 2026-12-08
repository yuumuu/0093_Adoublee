package com.example.adoublee.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Troubleshoot
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.example.adoublee.R

data class BottomNavItem(
    val route: String,
    @param:StringRes val labelRes: Int,
    val icon: ImageVector
)

val mainBottomNavItems: List<BottomNavItem> = listOf(
    BottomNavItem(AdoubleeRoutes.HOME, R.string.nav_home, Icons.Outlined.Home),
    BottomNavItem(AdoubleeRoutes.SOURCES, R.string.nav_sources, Icons.Outlined.FolderOpen),
    BottomNavItem(AdoubleeRoutes.ANALYSES, R.string.nav_analyses, Icons.Outlined.Troubleshoot),
    BottomNavItem(AdoubleeRoutes.REPORTS, R.string.nav_reports, Icons.Outlined.Assessment),
    BottomNavItem(AdoubleeRoutes.PROFILE, R.string.nav_profile, Icons.Outlined.Person)
)

fun shouldShowBottomBar(currentRoute: String?): Boolean {
    return mainBottomNavItems.any { it.route == currentRoute }
}

@Composable
fun MainBottomBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        mainBottomNavItems.forEach { item ->
            val selected = currentRoute == item.route
            val label = stringResource(item.labelRes)
            NavigationBarItem(
                selected = selected,
                onClick = { if (!selected) onNavigate(item.route) },
                icon = {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = label
                    )
                },
                label = { Text(text = label, maxLines = 1) }
            )
        }
    }
}
