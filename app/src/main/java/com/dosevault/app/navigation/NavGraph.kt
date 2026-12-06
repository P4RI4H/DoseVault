package com.dosevault.app.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.dosevault.app.ui.calculator.CalculatorScreen
import com.dosevault.app.ui.calendar.CalendarScreen
import com.dosevault.app.ui.dashboard.DashboardScreen
import com.dosevault.app.ui.terms.TermsScreen
import com.dosevault.app.ui.medications.AddMedicationScreen
import com.dosevault.app.ui.medications.MedicationDetailScreen
import com.dosevault.app.ui.medications.MedicationListScreen
import com.dosevault.app.ui.settings.SettingsScreen
import com.dosevault.app.viewmodel.MedicationViewModel

@Composable
fun AppNavGraph(
    navController: NavHostController,
    viewModel: MedicationViewModel
) {
    NavHost(
        navController = navController,
        startDestination = "dashboard"
    ) {
        // Dashboard
        composable("dashboard") {
            DashboardScreen(navController, viewModel)
        }
        
        // List medications
        composable("medications") {
            MedicationListScreen(navController, viewModel)
        }
        
        // Add medication standard
        composable("add") {
            AddMedicationScreen(navController, viewModel)
        }
        
        // Add medication pre-populated from simulated scan
        composable(
            route = "add_scanned?name={name}&dose={dose}&unit={unit}&schedule={schedule}&instructions={instructions}&quantity={quantity}",
            arguments = listOf(
                navArgument("name") { nullable = true; defaultValue = null },
                navArgument("dose") { type = NavType.FloatType; defaultValue = 1.0f },
                navArgument("unit") { nullable = true; defaultValue = null },
                navArgument("schedule") { nullable = true; defaultValue = null },
                navArgument("instructions") { nullable = true; defaultValue = null },
                navArgument("quantity") { type = NavType.FloatType; defaultValue = 30.0f }
            )
        ) { backStackEntry ->
            AddMedicationScreen(
                navController = navController,
                viewModel = viewModel,
                scannedName = backStackEntry.arguments?.getString("name"),
                scannedDose = backStackEntry.arguments?.getFloat("dose")?.toDouble(),
                scannedUnit = backStackEntry.arguments?.getString("unit"),
                scannedSchedule = backStackEntry.arguments?.getString("schedule"),
                scannedInstructions = backStackEntry.arguments?.getString("instructions"),
                scannedQuantity = backStackEntry.arguments?.getFloat("quantity")?.toDouble()
            )
        }
        
        // Medication detailed specifications
        composable(
            route = "detail/{id}",
            arguments = listOf(navArgument("id") { type = NavType.IntType })
        ) { backStackEntry ->
            val medicationId = backStackEntry.arguments?.getInt("id") ?: 0
            MedicationDetailScreen(navController, viewModel, medicationId)
        }
        
        // Edit medication specifications
        composable(
            route = "edit/{id}",
            arguments = listOf(navArgument("id") { type = NavType.IntType })
        ) { backStackEntry ->
            val medicationId = backStackEntry.arguments?.getInt("id") ?: 0
            AddMedicationScreen(navController, viewModel, medicationId = medicationId)
        }
        
        // Monthly logs Heatmap
        composable("calendar") {
            CalendarScreen(navController, viewModel)
        }
        
        // Mathematical peptide tool
        composable("calculator") {
            CalculatorScreen(navController, viewModel)
        }

        
        // Configuration triggers & Theme customizers
        composable("settings") {
            SettingsScreen(navController, viewModel)
        }

        // Legal & First Run
        composable("terms") {
            TermsScreen(navController, viewModel)
        }

        composable("terms_view") {
            TermsScreen(navController, viewModel, showAsDialog = true)
        }
    }
}
