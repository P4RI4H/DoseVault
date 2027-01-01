package com.dosevault.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import com.dosevault.app.navigation.AppNavGraph
import com.dosevault.app.ui.theme.LocalCustomTheme
import com.dosevault.app.ui.theme.MyApplicationTheme
import com.dosevault.app.viewmodel.MedicationViewModel

@Composable
fun DoseVaultApp(viewModel: MedicationViewModel) {
    val navController = rememberNavController()
    val activeThemeColors by viewModel.activeTheme.collectAsState()
    val termsAccepted by viewModel.termsAccepted.collectAsState()
    val peptideCalculatorEnabled by viewModel.peptideCalculatorEnabled.collectAsState()
    val showTermsOnLaunch by viewModel.showTermsOnLaunch.collectAsState()
    val warningScreenEnabled by viewModel.warningScreenEnabled.collectAsState()
    
    if (termsAccepted == null) {
        // Still loading preferences, show nothing or a splash
        return
    }

    MyApplicationTheme(customTheme = activeThemeColors) {
        val currentTheme = LocalCustomTheme.current
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route

        // Pop up terms every time the app is opened, if warningScreenEnabled is true
        androidx.compose.runtime.LaunchedEffect(showTermsOnLaunch, termsAccepted, warningScreenEnabled) {
            if (showTermsOnLaunch && warningScreenEnabled && currentRoute != "terms") {
                viewModel.consumeTermsLaunch()
                navController.navigate("terms") {
                    popUpTo(0)
                }
            }
        }

        Scaffold(
            bottomBar = {
                val primeRoutes = mutableListOf("dashboard", "medications", "calendar", "settings")
                if (peptideCalculatorEnabled) {
                    primeRoutes.add("calculator")
                }
                
                if (currentRoute in primeRoutes) {
                    NavigationBar(
                        containerColor = currentTheme.surface,
                        tonalElevation = 8.dp
                    ) {
                        NavigationBarItem(
                            selected = currentRoute == "dashboard",
                            onClick = { navController.navigate("dashboard") { launchSingleTop = true } },
                            icon = { Icon(Icons.Default.Dashboard, contentDescription = "Dues") },
                            label = { Text("Today", maxLines = 1) },
                            alwaysShowLabel = true,
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = currentTheme.primary.copy(alpha = 0.2f),
                                selectedIconColor = currentTheme.primary,
                                selectedTextColor = currentTheme.primary,
                                unselectedIconColor = currentTheme.text.copy(alpha = 0.5f),
                                unselectedTextColor = currentTheme.text.copy(alpha = 0.5f)
                            )
                        )
                        NavigationBarItem(
                            selected = currentRoute == "medications",
                            onClick = { navController.navigate("medications") { launchSingleTop = true } },
                            icon = { Icon(Icons.Default.Healing, contentDescription = "Meds") },
                            label = { Text("Meds", maxLines = 1) },
                            alwaysShowLabel = true,
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = currentTheme.primary.copy(alpha = 0.2f),
                                selectedIconColor = currentTheme.primary,
                                selectedTextColor = currentTheme.primary,
                                unselectedIconColor = currentTheme.text.copy(alpha = 0.5f),
                                unselectedTextColor = currentTheme.text.copy(alpha = 0.5f)
                            )
                        )
                        NavigationBarItem(
                            selected = currentRoute == "calendar",
                            onClick = { navController.navigate("calendar") { launchSingleTop = true } },
                            icon = { Icon(Icons.Default.CalendarMonth, contentDescription = "History") },
                            label = { Text("Calendar", maxLines = 1) },
                            alwaysShowLabel = true,
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = currentTheme.primary.copy(alpha = 0.2f),
                                selectedIconColor = currentTheme.primary,
                                selectedTextColor = currentTheme.primary,
                                unselectedIconColor = currentTheme.text.copy(alpha = 0.5f),
                                unselectedTextColor = currentTheme.text.copy(alpha = 0.5f)
                            )
                        )
                        if (peptideCalculatorEnabled) {
                            NavigationBarItem(
                                selected = currentRoute == "calculator",
                                onClick = { navController.navigate("calculator") { launchSingleTop = true } },
                                icon = { Icon(Icons.Default.Calculate, contentDescription = "Tools") },
                                label = { Text("Calculator", maxLines = 1) },
                                alwaysShowLabel = true,
                                colors = NavigationBarItemDefaults.colors(
                                    indicatorColor = currentTheme.primary.copy(alpha = 0.2f),
                                    selectedIconColor = currentTheme.primary,
                                    selectedTextColor = currentTheme.primary,
                                    unselectedIconColor = currentTheme.text.copy(alpha = 0.5f),
                                    unselectedTextColor = currentTheme.text.copy(alpha = 0.5f)
                                )
                            )
                        }
                        NavigationBarItem(
                            selected = currentRoute == "settings",
                            onClick = { navController.navigate("settings") { launchSingleTop = true } },
                            icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
                            label = { Text("Settings", maxLines = 1) },
                            alwaysShowLabel = true,
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = currentTheme.primary.copy(alpha = 0.2f),
                                selectedIconColor = currentTheme.primary,
                                selectedTextColor = currentTheme.primary,
                                unselectedIconColor = currentTheme.text.copy(alpha = 0.5f),
                                unselectedTextColor = currentTheme.text.copy(alpha = 0.5f)
                            )
                        )
                    }
                }
            },
            modifier = Modifier.fillMaxSize()
        ) { paddingValues ->
            Box(modifier = Modifier.padding(paddingValues)) {
                AppNavGraph(navController, viewModel)
            }
        }
    }
}
