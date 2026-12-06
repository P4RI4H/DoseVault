package com.dosevault.app.ui.terms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.dosevault.app.ui.theme.LocalCustomTheme
import com.dosevault.app.viewmodel.MedicationViewModel

@Composable
fun TermsScreen(
    navController: NavController,
    viewModel: MedicationViewModel,
    showAsDialog: Boolean = false
) {
    val customTheme = LocalCustomTheme.current
    val termsAcceptedState by viewModel.termsAccepted.collectAsState()
    val isFirstTime = termsAcceptedState == false && !showAsDialog

    var timeLeft by remember { mutableStateOf(if (isFirstTime) 15 else 3) }
    var accepted by remember { mutableStateOf(!isFirstTime) }

    LaunchedEffect(isFirstTime) {
        while (timeLeft > 0) {
            kotlinx.coroutines.delay(1000L)
            timeLeft--
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(customTheme.background)
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (!showAsDialog) {
            Spacer(modifier = Modifier.height(40.dp))
        }

        Text(
            text = "Before You Use DoseVault",
            style = MaterialTheme.typography.headlineMedium,
            color = customTheme.text,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "DoseVault is a medication organization and tracking tool only.",
            style = MaterialTheme.typography.bodyLarge,
            color = customTheme.text,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "It does not provide medical advice, diagnosis, or treatment and should never be used as a substitute for guidance from a licensed healthcare professional.\n\n" +
                    "Medication reminders, schedules, and any automatically generated information may be inaccurate and must always be verified with your doctor, pharmacist, or medication labeling.\n\n" +
                    "If you are experiencing a medical emergency, contact emergency services immediately.",
            style = MaterialTheme.typography.bodyMedium,
            color = customTheme.text.copy(alpha = 0.8f),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "By continuing, you acknowledge that:",
            style = MaterialTheme.typography.bodyMedium,
            color = customTheme.text,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        val points = listOf(
            "You understand DoseVault is not a medical provider",
            "You will not rely on it for medical decisions",
            "You are solely responsible for verifying all medication information"
        )

        points.forEach { point ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.Top
            ) {
                Text("•", color = customTheme.primary, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = point,
                    style = MaterialTheme.typography.bodyMedium,
                    color = customTheme.text.copy(alpha = 0.8f)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Donation notice at the bottom of the list of agreements
        Surface(
            color = customTheme.primary.copy(alpha = 0.1f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "If you enjoyed this app or found this app useful, please consider donating to the creator. The app will always be free and open source and never have ads.",
                style = MaterialTheme.typography.bodyMedium,
                color = customTheme.text,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(16.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        if (isFirstTime) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Checkbox(
                    checked = accepted,
                    onCheckedChange = { accepted = it },
                    colors = CheckboxDefaults.colors(
                        checkedColor = customTheme.primary,
                        uncheckedColor = customTheme.text.copy(alpha = 0.5f)
                    )
                )
                Text(
                    text = "I understand and agree to these terms",
                    style = MaterialTheme.typography.bodyMedium,
                    color = customTheme.text,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
        }

        val isEnabled = if (isFirstTime) (timeLeft == 0 && accepted) else (timeLeft == 0)
        val buttonText = if (timeLeft > 0) "Please wait... (${timeLeft}s)" else "Continue"

        Button(
            onClick = {
                if (!showAsDialog) {
                    if (isFirstTime) {
                        viewModel.setTermsAccepted(true)
                    }
                    navController.navigate("dashboard") {
                        popUpTo("terms") { inclusive = true }
                    }
                } else {
                    navController.popBackStack()
                }
            },
            enabled = isEnabled,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = customTheme.primary,
                disabledContainerColor = customTheme.primary.copy(alpha = 0.5f)
            )
        ) {
            Text(buttonText, color = Color.White, fontWeight = FontWeight.Bold)
        }

        if (showAsDialog) {
            TextButton(onClick = { navController.popBackStack() }) {
                Text("Close", color = customTheme.primary)
            }
        }
    }
}
