@file:OptIn(ExperimentalMaterial3Api::class)
package com.dosevault.app.ui.calculator

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.dosevault.app.ui.theme.LocalCustomTheme
import com.dosevault.app.viewmodel.MedicationViewModel

@Composable
fun CalculatorScreen(
    navController: NavController,
    viewModel: MedicationViewModel
) {
    val customTheme = LocalCustomTheme.current
    var selectedCalculatorMode by remember { mutableStateOf(0) } // 0 = Concentration, 1 = Dilution, 2 = Dose Volume, 3 = Units to Draw

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(customTheme.background)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Calculator",
                style = MaterialTheme.typography.headlineMedium,
                color = customTheme.text,
                fontWeight = FontWeight.Black
            )
            Text(
                text = "Strictly formulas. NO recommended dosages or medical advice.",
                style = MaterialTheme.typography.bodyMedium,
                color = customTheme.text.copy(alpha = 0.6f)
            )
        }

        // Segmented Tabs
        item {
            ScrollableTabRow(
                selectedTabIndex = selectedCalculatorMode,
                containerColor = customTheme.background,
                contentColor = customTheme.primary,
                edgePadding = 0.dp,
                divider = {}
            ) {
                Tab(
                    selected = selectedCalculatorMode == 0,
                    onClick = { selectedCalculatorMode = 0 },
                    text = { Text("Concentration", fontWeight = FontWeight.Bold, color = if (selectedCalculatorMode == 0) customTheme.primary else customTheme.text.copy(alpha = 0.6f)) }
                )
                Tab(
                    selected = selectedCalculatorMode == 1,
                    onClick = { selectedCalculatorMode = 1 },
                    text = { Text("Dilution", fontWeight = FontWeight.Bold, color = if (selectedCalculatorMode == 1) customTheme.primary else customTheme.text.copy(alpha = 0.6f)) }
                )
                Tab(
                    selected = selectedCalculatorMode == 2,
                    onClick = { selectedCalculatorMode = 2 },
                    text = { Text("Dose Volume", fontWeight = FontWeight.Bold, color = if (selectedCalculatorMode == 2) customTheme.primary else customTheme.text.copy(alpha = 0.6f)) }
                )
                Tab(
                    selected = selectedCalculatorMode == 3,
                    onClick = { selectedCalculatorMode = 3 },
                    text = { Text("Units to Draw", fontWeight = FontWeight.Bold, color = if (selectedCalculatorMode == 3) customTheme.primary else customTheme.text.copy(alpha = 0.6f)) }
                )
            }
        }

        // Active Mode calculations container
        item {
            when (selectedCalculatorMode) {
                0 -> ConcentrationCalculator(viewModel)
                1 -> DilutionCalculator(viewModel)
                2 -> DoseVolumeCalculator(viewModel)
                3 -> UnitsToDrawCalculator(viewModel)
            }
        }

        // Quick Conversion Chart
        item {
            ConversionChart()
        }

        // Mandatory medical disclaimer warning
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = customTheme.surface),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Warning",
                        tint = customTheme.skipped,
                        modifier = Modifier.size(20.dp).padding(top = 2.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Mathematical Tool Disclaimer",
                            style = MaterialTheme.typography.titleSmall,
                            color = customTheme.text,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "This screen acts strictly as a mathematical calculator for user-supplied ratios. DoseVault does NOT recommend or endorse specific therapeutic dosages default levels, nor does it provide biological context. Always verify measurements yourself.",
                            style = MaterialTheme.typography.bodySmall,
                            color = customTheme.text.copy(alpha = 0.5f)
                        )
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// D. UNITS TO DRAW CALCULATOR (total mg + total mL + desired dose -> Units)
// ----------------------------------------------------
@Composable
fun UnitsToDrawCalculator(viewModel: MedicationViewModel) {
    val customTheme = LocalCustomTheme.current
    var totalMgInput by remember { mutableStateOf("10") }
    var totalMlInput by remember { mutableStateOf("1") }
    var desiredDoseInput by remember { mutableStateOf("1") }
    var doseUnit by remember { mutableStateOf("mg") } // mg or mcg

    val totalMg = totalMgInput.toDoubleOrNull() ?: 0.0
    val totalMl = totalMlInput.toDoubleOrNull() ?: 0.0
    var desiredDose = desiredDoseInput.toDoubleOrNull() ?: 0.0
    
    // Convert to mg if input is in mcg for calculation
    val desiredDoseMg = if (doseUnit == "mcg") desiredDose / 1000.0 else desiredDose
    
    val unitsOutput = viewModel.calculateUnitsToDraw(totalMg, totalMl, desiredDoseMg)

    Card(
        colors = CardDefaults.cardColors(containerColor = customTheme.surface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Mode D: Units to Draw (Insulin Syringe)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = customTheme.text)
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = totalMgInput,
                onValueChange = { totalMgInput = it },
                label = { Text("Total Peptide in Vial (mg)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = customTheme.text, unfocusedTextColor = customTheme.text)
            )

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = totalMlInput,
                onValueChange = { totalMlInput = it },
                label = { Text("Volume of Bacteriostatic Water (mL)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = customTheme.text, unfocusedTextColor = customTheme.text)
            )

            Spacer(modifier = Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = desiredDoseInput,
                    onValueChange = { desiredDoseInput = it },
                    label = { Text("Target Desired Dose") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = customTheme.text, unfocusedTextColor = customTheme.text)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = doseUnit == "mg",
                        onClick = { doseUnit = "mg" },
                        colors = RadioButtonDefaults.colors(selectedColor = customTheme.primary)
                    )
                    Text("mg", color = customTheme.text)
                    RadioButton(
                        selected = doseUnit == "mcg",
                        onClick = { doseUnit = "mcg" },
                        colors = RadioButtonDefaults.colors(selectedColor = customTheme.primary)
                    )
                    Text("mcg", color = customTheme.text)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Divider(color = customTheme.text.copy(alpha = 0.1f))
            Spacer(modifier = Modifier.height(12.dp))

            Text("Mathematical Output", style = MaterialTheme.typography.labelSmall, color = customTheme.primary, fontWeight = FontWeight.Bold)
            Text(
                text = String.format("%.1f Units", unitsOutput),
                style = MaterialTheme.typography.headlineMedium,
                color = customTheme.secondary,
                fontWeight = FontWeight.Black
            )

            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                color = customTheme.text.copy(alpha = 0.04f),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Calculation based on U-100 syringe (100 units = 1mL)",
                    style = MaterialTheme.typography.bodySmall,
                    color = customTheme.text.copy(alpha=0.4f),
                    modifier = Modifier.padding(8.dp)
                )
            }
        }
    }
}

// ----------------------------------------------------
// QUICK CONVERSION CHART
// ----------------------------------------------------
@Composable
fun ConversionChart() {
    val customTheme = LocalCustomTheme.current
    Card(
        colors = CardDefaults.cardColors(containerColor = customTheme.surface.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, customTheme.text.copy(alpha = 0.1f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Quick mg ↔ mcg Conversion",
                style = MaterialTheme.typography.titleSmall,
                color = customTheme.text,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            
            val rows = listOf(
                "2 mg" to "2000 mcg",
                "1 mg" to "1000 mcg",
                "0.5 mg" to "500 mcg",
                "0.25 mg" to "250 mcg"
            )
            
            rows.forEach { (mg, mcg) ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(mg, style = MaterialTheme.typography.bodyMedium, color = customTheme.text, fontWeight = FontWeight.Bold)
                    Text("=", style = MaterialTheme.typography.bodyMedium, color = customTheme.text.copy(alpha = 0.3f))
                    Text(mcg, style = MaterialTheme.typography.bodyMedium, color = customTheme.primary, fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

// ----------------------------------------------------
// A. CONCENTRATION CALCULATOR (total mg + total mL)
// ----------------------------------------------------
@Composable
fun ConcentrationCalculator(viewModel: MedicationViewModel) {
    val customTheme = LocalCustomTheme.current
    var totalMgInput by remember { mutableStateOf("5") }
    var totalMlInput by remember { mutableStateOf("2") }

    val totalMg = totalMgInput.toDoubleOrNull() ?: 0.0
    val totalMl = totalMlInput.toDoubleOrNull() ?: 0.0
    val output = viewModel.calculateConcentration(totalMg, totalMl)

    Card(
        colors = CardDefaults.cardColors(containerColor = customTheme.surface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Mode A: Convert mg & mL into Concentration Ratio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = customTheme.text)
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = totalMgInput,
                onValueChange = { totalMgInput = it },
                label = { Text("Total Peptide Amount (mg)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = customTheme.text, unfocusedTextColor = customTheme.text)
            )

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = totalMlInput,
                onValueChange = { totalMlInput = it },
                label = { Text("Total Water/Diluent Volume (mL)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = customTheme.text, unfocusedTextColor = customTheme.text)
            )

            Spacer(modifier = Modifier.height(16.dp))
            Divider(color = customTheme.text.copy(alpha = 0.1f))
            Spacer(modifier = Modifier.height(12.dp))

            Text("Mathematical Output", style = MaterialTheme.typography.labelSmall, color = customTheme.primary, fontWeight = FontWeight.Bold)
            Text(
                text = String.format("%.3f mg/mL", output),
                style = MaterialTheme.typography.headlineMedium,
                color = customTheme.secondary,
                fontWeight = FontWeight.Black
            )

            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                color = customTheme.text.copy(alpha = 0.04f),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Formula: Concentration = $totalMg mg / $totalMl mL",
                    style = MaterialTheme.typography.bodySmall,
                    color = customTheme.text.copy(alpha=0.4f),
                    modifier = Modifier.padding(8.dp)
                )
            }
        }
    }
}

// ----------------------------------------------------
// B. DILUTION CALCULATOR (mg + desired mg/mL)
// ----------------------------------------------------
@Composable
fun DilutionCalculator(viewModel: MedicationViewModel) {
    val customTheme = LocalCustomTheme.current
    var totalMgInput by remember { mutableStateOf("10") }
    var desiredStrengthInput by remember { mutableStateOf("2.5") }

    val totalMg = totalMgInput.toDoubleOrNull() ?: 0.0
    val desiredStrength = desiredStrengthInput.toDoubleOrNull() ?: 0.0
    val output = viewModel.calculateDilution(totalMg, desiredStrength)

    Card(
        colors = CardDefaults.cardColors(containerColor = customTheme.surface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Mode B: Find Diluent Volume needed", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = customTheme.text)
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = totalMgInput,
                onValueChange = { totalMgInput = it },
                label = { Text("Total Peptide Amount (mg)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = customTheme.text, unfocusedTextColor = customTheme.text)
            )

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = desiredStrengthInput,
                onValueChange = { desiredStrengthInput = it },
                label = { Text("Desired Final Concentration Strength (mg/mL)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = customTheme.text, unfocusedTextColor = customTheme.text)
            )

            Spacer(modifier = Modifier.height(16.dp))
            Divider(color = customTheme.text.copy(alpha = 0.1f))
            Spacer(modifier = Modifier.height(12.dp))

            Text("Mathematical Output", style = MaterialTheme.typography.labelSmall, color = customTheme.primary, fontWeight = FontWeight.Bold)
            Text(
                text = String.format("%.3f mL required", output),
                style = MaterialTheme.typography.headlineMedium,
                color = customTheme.secondary,
                fontWeight = FontWeight.Black
            )

            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                color = customTheme.text.copy(alpha = 0.04f),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Formula: Diluent Vol = $totalMg mg / $desiredStrength mg/mL",
                    style = MaterialTheme.typography.bodySmall,
                    color = customTheme.text.copy(alpha=0.4f),
                    modifier = Modifier.padding(8.dp)
                )
            }
        }
    }
}

// ----------------------------------------------------
// C. DOSE VOLUME CALCULATOR (total mg + total mL + desired dose)
// ----------------------------------------------------
@Composable
fun DoseVolumeCalculator(viewModel: MedicationViewModel) {
    val customTheme = LocalCustomTheme.current
    var totalMgInput by remember { mutableStateOf("5") }
    var totalMlInput by remember { mutableStateOf("2") }
    var desiredDoseInput by remember { mutableStateOf("0.25") } // desired dose mg

    val totalMg = totalMgInput.toDoubleOrNull() ?: 0.0
    val totalMl = totalMlInput.toDoubleOrNull() ?: 0.0
    val desiredDose = desiredDoseInput.toDoubleOrNull() ?: 0.0
    val output = viewModel.calculateVolumeToDraw(totalMg, totalMl, desiredDose)

    Card(
        colors = CardDefaults.cardColors(containerColor = customTheme.surface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Mode C: Find precise Pull Volume from solution", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = customTheme.text)
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = totalMgInput,
                onValueChange = { totalMgInput = it },
                label = { Text("Total Vial Peptide (mg)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = customTheme.text, unfocusedTextColor = customTheme.text)
            )

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = totalMlInput,
                onValueChange = { totalMlInput = it },
                label = { Text("Diluent Liquid reconstitute volume (mL)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = customTheme.text, unfocusedTextColor = customTheme.text)
            )

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = desiredDoseInput,
                onValueChange = { desiredDoseInput = it },
                label = { Text("Target Desired Dose Value (mg)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = customTheme.text, unfocusedTextColor = customTheme.text)
            )

            Spacer(modifier = Modifier.height(16.dp))
            Divider(color = customTheme.text.copy(alpha = 0.1f))
            Spacer(modifier = Modifier.height(12.dp))

            Text("Mathematical Output", style = MaterialTheme.typography.labelSmall, color = customTheme.primary, fontWeight = FontWeight.Bold)
            Text(
                text = String.format("%.4f mL to draw", output),
                style = MaterialTheme.typography.headlineMedium,
                color = customTheme.secondary,
                fontWeight = FontWeight.Black
            )

            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                color = customTheme.text.copy(alpha = 0.04f),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val concentrationVal = if (totalMl > 0) totalMg / totalMl else 0.0
                Text(
                    text = "Formula: Pull Vol = Desired Dose ($desiredDose mg) / Concentration (${String.format("%.3f", concentrationVal)} mg/mL)",
                    style = MaterialTheme.typography.bodySmall,
                    color = customTheme.text.copy(alpha=0.4f),
                    modifier = Modifier.padding(8.dp)
                )
            }
        }
    }
}
