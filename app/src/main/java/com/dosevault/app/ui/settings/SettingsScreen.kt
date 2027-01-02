package com.dosevault.app.ui.settings

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.dosevault.app.ui.theme.CustomThemeConfig
import com.dosevault.app.ui.theme.LocalCustomTheme
import com.dosevault.app.viewmodel.MedicationViewModel

@Composable
fun DataManagementCard(viewModel: MedicationViewModel, customTheme: CustomThemeConfig, timeFormat: String) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var includeLogsInBackup by remember { mutableStateOf(true) }
    var includeBiometricsInBackup by remember { mutableStateOf(true) }

    // File Creation for JSON Export
    val createJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let {
            coroutineScope.launch {
                val json = viewModel.exportDataToJson(includeLogsInBackup, includeBiometricsInBackup)
                if (json != null) {
                    try {
                        context.contentResolver.openOutputStream(it)?.use { outputStream ->
                            outputStream.write(json.toByteArray())
                        }
                        Toast.makeText(context, "Backup saved to file", Toast.LENGTH_SHORT).show()
                    } catch (e: Exception) {
                        Toast.makeText(context, "Failed to save file", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    // File Creation for Biometrics Separate JSON Export
    val createBiometricsJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let {
            coroutineScope.launch {
                val json = viewModel.exportBiometricsToJson()
                if (json != null) {
                    try {
                        context.contentResolver.openOutputStream(it)?.use { outputStream ->
                            outputStream.write(json.toByteArray())
                        }
                        Toast.makeText(context, "Biometrics backup saved to file", Toast.LENGTH_SHORT).show()
                    } catch (e: Exception) {
                        Toast.makeText(context, "Failed to save biometrics file", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    // File Creation for HTML Report
    val createHtmlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/html")
    ) { uri ->
        uri?.let {
            coroutineScope.launch {
                val html = viewModel.exportDoseLogsToHtml(context, timeFormat)
                try {
                    context.contentResolver.openOutputStream(it)?.use { outputStream ->
                        outputStream.write(html.toByteArray())
                    }
                    Toast.makeText(context, "Report saved to file", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(context, "Failed to save report", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // File Opening for Import
    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            try {
                val inputStream = context.contentResolver.openInputStream(it)
                val json = inputStream?.bufferedReader()?.use { reader -> reader.readText() }
                if (json != null) {
                    viewModel.importDataFromJson(json) { success ->
                        if (success) Toast.makeText(context, "Data Imported!", Toast.LENGTH_SHORT).show()
                        else Toast.makeText(context, "Import Failed: Invalid JSON", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Failed to read file", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = customTheme.surface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column {
            // EXPORT SECTION
            Text(
                "Export Options",
                style = MaterialTheme.typography.labelLarge,
                color = customTheme.primary,
                modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp)
            )

            // Include Logs Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = includeLogsInBackup,
                    onCheckedChange = { includeLogsInBackup = it },
                    colors = CheckboxDefaults.colors(checkedColor = customTheme.primary)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text("Include past logs in backup", color = customTheme.text, style = MaterialTheme.typography.bodyMedium)
                    Text("Uncheck for smaller file size", color = customTheme.text.copy(alpha = 0.5f), style = MaterialTheme.typography.bodySmall)
                }
            }

            // Include Biometrics Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = includeBiometricsInBackup,
                    onCheckedChange = { includeBiometricsInBackup = it },
                    colors = CheckboxDefaults.colors(checkedColor = customTheme.primary)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text("Include biometric data in backup", color = customTheme.text, style = MaterialTheme.typography.bodyMedium)
                    Text("Export weight, glucose, vitals, etc.", color = customTheme.text.copy(alpha = 0.5f), style = MaterialTheme.typography.bodySmall)
                }
            }
            
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        createJsonLauncher.launch("DoseVault_Backup_${System.currentTimeMillis()}.json")
                    }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Save, contentDescription = null, tint = customTheme.primary)
                Spacer(modifier = Modifier.width(16.dp))
                Text("Save Backup (JSON with options)", color = customTheme.text)
            }

            HorizontalDivider(color = customTheme.text.copy(alpha = 0.05f), modifier = Modifier.padding(horizontal = 16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        createBiometricsJsonLauncher.launch("DoseVault_Biometrics_${System.currentTimeMillis()}.json")
                    }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Favorite, contentDescription = null, tint = customTheme.primary)
                Spacer(modifier = Modifier.width(16.dp))
                Text("Export Biometric Data Separately (JSON)", color = customTheme.text)
            }

            HorizontalDivider(color = customTheme.text.copy(alpha = 0.05f), modifier = Modifier.padding(horizontal = 16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        createHtmlLauncher.launch("DoseVault_Logs_Report_${System.currentTimeMillis()}.html")
                    }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = customTheme.primary) // Using PDF icon as closest match for report
                Spacer(modifier = Modifier.width(16.dp))
                Text("Export Easy-Read Log Report (HTML)", color = customTheme.text)
            }
            
            HorizontalDivider(color = customTheme.text.copy(alpha = 0.05f), modifier = Modifier.padding(horizontal = 16.dp))
            
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        coroutineScope.launch {
                            val json = viewModel.exportDataToJson(includeLogsInBackup)
                            if (json != null) {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                val clip = android.content.ClipData.newPlainText("DoseVault Backup", json)
                                clipboard.setPrimaryClip(clip)
                                Toast.makeText(context, "Backup copied to clipboard", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = null, tint = customTheme.primary)
                Spacer(modifier = Modifier.width(16.dp))
                Text("Copy Backup to Clipboard", color = customTheme.text)
            }

            HorizontalDivider(color = customTheme.text.copy(alpha = 0.1f))

            // IMPORT SECTION
            Text(
                "Import Backup",
                style = MaterialTheme.typography.labelLarge,
                color = customTheme.secondary,
                modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        openDocumentLauncher.launch(arrayOf("application/json", "application/octet-stream", "*/*"))
                    }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.FolderOpen, contentDescription = null, tint = customTheme.secondary)
                Spacer(modifier = Modifier.width(16.dp))
                Text("Import Backup from File", color = customTheme.text)
            }

            HorizontalDivider(color = customTheme.text.copy(alpha = 0.05f), modifier = Modifier.padding(horizontal = 16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                        val json = clipboard.primaryClip?.getItemAt(0)?.text?.toString()
                        if (!json.isNullOrBlank()) {
                            viewModel.importDataFromJson(json) { success ->
                                if (success) Toast.makeText(context, "Data Imported!", Toast.LENGTH_SHORT).show()
                                else Toast.makeText(context, "Import Failed: Invalid JSON", Toast.LENGTH_SHORT).show()
                            }
                        } else {
                            Toast.makeText(context, "Copy backup JSON to clipboard first", Toast.LENGTH_LONG).show()
                        }
                    }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.ContentPaste, contentDescription = null, tint = customTheme.secondary)
                Spacer(modifier = Modifier.width(16.dp))
                Text("Import Backup from Clipboard", color = customTheme.text)
            }
        }
    }
}

@Composable
fun SettingsScreen(
    navController: NavController,
    viewModel: MedicationViewModel
) {
    val customTheme = LocalCustomTheme.current
    val themes by viewModel.themes.collectAsState()
    val peptideCalculatorEnabled by viewModel.peptideCalculatorEnabled.collectAsState()
    val timeFormat by viewModel.timeFormat.collectAsState()
    val context = LocalContext.current

    // Custom Theme Builder Editors inputs
    var themeName by remember { mutableStateOf("My Cosmic Theme") }
    var primaryColorHex by remember { mutableStateOf("#FF4081") }
    var secondaryColorHex by remember { mutableStateOf("#00E676") }
    var backgroundColorHex by remember { mutableStateOf("#111111") }
    var surfaceColorHex by remember { mutableStateOf("#222222") }
    var textColorHex by remember { mutableStateOf("#EEEEEE") }
    var takenColorHex by remember { mutableStateOf("#2E7D32") }
    var missedColorHex by remember { mutableStateOf("#C62828") }
    var skippedColorHex by remember { mutableStateOf("#EF6C00") }
    var selectedIconBgName by remember { mutableStateOf("Teal") }

    var importJsonText by remember { mutableStateOf("") }
    var showImportDialog by remember { mutableStateOf(false) }
    var exportedJsonToDisplay by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(customTheme) {
        themeName = customTheme.name
        primaryColorHex = CustomThemeConfig.colorToHex(customTheme.primary)
        secondaryColorHex = CustomThemeConfig.colorToHex(customTheme.secondary)
        backgroundColorHex = CustomThemeConfig.colorToHex(customTheme.background)
        surfaceColorHex = CustomThemeConfig.colorToHex(customTheme.surface)
        textColorHex = CustomThemeConfig.colorToHex(customTheme.text)
        takenColorHex = CustomThemeConfig.colorToHex(customTheme.taken)
        missedColorHex = CustomThemeConfig.colorToHex(customTheme.missed)
        skippedColorHex = CustomThemeConfig.colorToHex(customTheme.skipped)
        selectedIconBgName = customTheme.iconBackgroundName
    }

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
                text = "Settings",
                style = MaterialTheme.typography.headlineMedium,
                color = customTheme.text,
                fontWeight = FontWeight.Black
            )
            Text(
                text = "Control app preferences, themes, and legal information.",
                style = MaterialTheme.typography.bodyMedium,
                color = customTheme.text.copy(alpha = 0.6f)
            )
            Spacer(modifier = Modifier.height(10.dp))
        }

        // Section A: App Preferences
        item {
            Text(
                text = "App Preferences",
                style = MaterialTheme.typography.titleLarge,
                color = customTheme.text,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = customTheme.surface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Calculator",
                                style = MaterialTheme.typography.titleMedium,
                                color = customTheme.text,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Enable the mathematical peptide tool tab.",
                                style = MaterialTheme.typography.bodySmall,
                                color = customTheme.text.copy(alpha = 0.6f)
                            )
                        }
                        Switch(
                            checked = peptideCalculatorEnabled,
                            onCheckedChange = { viewModel.setPeptideCalculatorEnabled(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = customTheme.primary,
                                checkedTrackColor = customTheme.primary.copy(alpha = 0.3f)
                            )
                        )
                    }

                    HorizontalDivider(color = customTheme.text.copy(alpha = 0.05f), modifier = Modifier.padding(horizontal = 16.dp))

                    var showWarningDisableDialog by remember { mutableStateOf(false) }
                    var confirmInputText by remember { mutableStateOf("") }
                    val warningScreenEnabled by viewModel.warningScreenEnabled.collectAsState()

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Warning Screen on Startup",
                                style = MaterialTheme.typography.titleMedium,
                                color = customTheme.text,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Show the warning and agreement page on every app launch.",
                                style = MaterialTheme.typography.bodySmall,
                                color = customTheme.text.copy(alpha = 0.6f)
                            )
                        }
                        Switch(
                            checked = warningScreenEnabled,
                            onCheckedChange = { checked ->
                                if (!checked) {
                                    confirmInputText = ""
                                    showWarningDisableDialog = true
                                } else {
                                    viewModel.setWarningScreenEnabled(true)
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = customTheme.primary,
                                checkedTrackColor = customTheme.primary.copy(alpha = 0.3f)
                            )
                        )
                    }

                    if (showWarningDisableDialog) {
                        AlertDialog(
                            onDismissRequest = { showWarningDisableDialog = false },
                            title = { Text("Disable Warning Screen", fontWeight = FontWeight.Bold) },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        "You must have read the warning on the loading screen.\n\nTo disable the startup warning screen, please type \"CONFIRM\" below:",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = customTheme.text.copy(alpha = 0.8f)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    OutlinedTextField(
                                        value = confirmInputText,
                                        onValueChange = { confirmInputText = it },
                                        placeholder = { Text("Type CONFIRM") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        if (confirmInputText.trim() == "CONFIRM") {
                                            viewModel.setWarningScreenEnabled(false)
                                            showWarningDisableDialog = false
                                            Toast.makeText(context, "Startup warning disabled", Toast.LENGTH_SHORT).show()
                                        } else {
                                            Toast.makeText(context, "You must type \"CONFIRM\" to disable", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = customTheme.missed)
                                ) {
                                    Text("Disable")
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showWarningDisableDialog = false }) {
                                    Text("Cancel")
                                }
                            },
                            containerColor = customTheme.surface
                        )
                    }

                    HorizontalDivider(color = customTheme.text.copy(alpha = 0.05f), modifier = Modifier.padding(horizontal = 16.dp))

                    val showUpcomingCycles by viewModel.showUpcomingCycles.collectAsState()

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Show Upcoming Cycles",
                                style = MaterialTheme.typography.titleMedium,
                                color = customTheme.text,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Display upcoming cycles on the dashboard during off periods.",
                                style = MaterialTheme.typography.bodySmall,
                                color = customTheme.text.copy(alpha = 0.6f)
                            )
                        }
                        Switch(
                            checked = showUpcomingCycles,
                            onCheckedChange = { viewModel.setShowUpcomingCycles(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = customTheme.primary,
                                checkedTrackColor = customTheme.primary.copy(alpha = 0.3f)
                            )
                        )
                    }

                    HorizontalDivider(color = customTheme.text.copy(alpha = 0.05f), modifier = Modifier.padding(horizontal = 16.dp))

                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Time Format",
                            style = MaterialTheme.typography.titleMedium,
                            color = customTheme.text,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Choose between 12-hour and 24-hour display.",
                            style = MaterialTheme.typography.bodySmall,
                            color = customTheme.text.copy(alpha = 0.6f)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("SYSTEM" to "System", "12H" to "12-hour", "24H" to "24-hour").forEach { (value, label) ->
                                val isSelected = timeFormat == value
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { viewModel.setTimeFormat(value) },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = customTheme.primary,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section A.2: Data Management
        item {
            Text(
                text = "Data Management",
                style = MaterialTheme.typography.titleLarge,
                color = customTheme.text,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            DataManagementCard(viewModel, customTheme, timeFormat)
        }

        // Section B: Saved Themes Selector
        item {
            Text(
                text = "Themes Vault",
                style = MaterialTheme.typography.titleLarge,
                color = customTheme.text,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
        }

        items(themes, key = { it.id }) { themeItem ->
            val parsedColors = remember(themeItem) {
                CustomThemeConfig.fromJson(themeItem.jsonConfig)
            }

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (themeItem.isSelected) customTheme.primary.copy(alpha = 0.15f) else customTheme.surface
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        viewModel.selectTheme(themeItem.id)
                    },
                border = BorderStroke(
                    width = if (themeItem.isSelected) 2.dp else 1.dp,
                    color = if (themeItem.isSelected) customTheme.primary else customTheme.text.copy(alpha = 0.06f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .background(parsedColors.primary, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = themeItem.name,
                            fontWeight = FontWeight.Bold,
                            color = customTheme.text
                        )
                        Text(
                            text = "Primary: ${CustomThemeConfig.colorToHex(parsedColors.primary)} • Background: ${CustomThemeConfig.colorToHex(parsedColors.background)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = customTheme.text.copy(alpha = 0.5f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(onClick = {
                            exportedJsonToDisplay = themeItem.jsonConfig
                        }) {
                            Icon(Icons.Default.Share, contentDescription = "Export JSON", tint = customTheme.primary)
                        }

                        if (themes.size > 1) {
                            IconButton(onClick = {
                                viewModel.deleteTheme(themeItem.id)
                            }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = customTheme.missed)
                            }
                        }
                    }
                }
            }
        }

        // Import Theme trigger
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                OutlinedButton(
                    onClick = { showImportDialog = true },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = customTheme.secondary),
                    modifier = Modifier.testTag("import_theme_btn")
                ) {
                    Icon(Icons.Default.Input, contentDescription = "Import", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Import Theme JSON", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Section C: Theme Editor Screen Panel
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = customTheme.surface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Build Custom Style",
                        style = MaterialTheme.typography.titleMedium,
                        color = customTheme.text,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Enter raw HEX bounds (#AARRGGBB or #RRGGBB)",
                        style = MaterialTheme.typography.bodySmall,
                        color = customTheme.text.copy(alpha = 0.5f)
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = themeName,
                        onValueChange = { themeName = it },
                        label = { Text("Custom Theme Name") },
                        modifier = Modifier.fillMaxWidth().testTag("custom_theme_name_input"),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = customTheme.text, unfocusedTextColor = customTheme.text)
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    Row {
                        OutlinedTextField(
                            value = primaryColorHex,
                            onValueChange = { primaryColorHex = it },
                            label = { Text("Primary Hex") },
                            modifier = Modifier.weight(1f).padding(end = 4.dp).testTag("primary_hex_input"),
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = customTheme.text, unfocusedTextColor = customTheme.text)
                        )
                        OutlinedTextField(
                            value = secondaryColorHex,
                            onValueChange = { secondaryColorHex = it },
                            label = { Text("Secondary Hex") },
                            modifier = Modifier.weight(1f).padding(start = 4.dp),
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = customTheme.text, unfocusedTextColor = customTheme.text)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row {
                        OutlinedTextField(
                            value = backgroundColorHex,
                            onValueChange = { backgroundColorHex = it },
                            label = { Text("Background Hex") },
                            modifier = Modifier.weight(1f).padding(end = 4.dp),
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = customTheme.text, unfocusedTextColor = customTheme.text)
                        )
                        OutlinedTextField(
                            value = surfaceColorHex,
                            onValueChange = { surfaceColorHex = it },
                            label = { Text("Surface Hex") },
                            modifier = Modifier.weight(1f).padding(start = 4.dp),
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = customTheme.text, unfocusedTextColor = customTheme.text)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row {
                        OutlinedTextField(
                            value = takenColorHex,
                            onValueChange = { takenColorHex = it },
                            label = { Text("Taken Hex") },
                            modifier = Modifier.weight(1f).padding(end = 4.dp),
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = customTheme.text, unfocusedTextColor = customTheme.text)
                        )
                        OutlinedTextField(
                            value = missedColorHex,
                            onValueChange = { missedColorHex = it },
                            label = { Text("Missed Hex") },
                            modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = customTheme.text, unfocusedTextColor = customTheme.text)
                        )
                        OutlinedTextField(
                            value = skippedColorHex,
                            onValueChange = { skippedColorHex = it },
                            label = { Text("Skipped Hex") },
                            modifier = Modifier.weight(1f).padding(start = 4.dp),
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = customTheme.text, unfocusedTextColor = customTheme.text)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            try {
                                val customThemeColors = CustomThemeConfig(
                                    name = themeName.ifBlank { "Customized Theme" },
                                    primary = Color(android.graphics.Color.parseColor(primaryColorHex)),
                                    secondary = Color(android.graphics.Color.parseColor(secondaryColorHex)),
                                    background = Color(android.graphics.Color.parseColor(backgroundColorHex)),
                                    surface = Color(android.graphics.Color.parseColor(surfaceColorHex)),
                                    text = Color(android.graphics.Color.parseColor(textColorHex)),
                                    taken = Color(android.graphics.Color.parseColor(takenColorHex)),
                                    missed = Color(android.graphics.Color.parseColor(missedColorHex)),
                                    skipped = Color(android.graphics.Color.parseColor(skippedColorHex)),
                                    iconBackgroundName = "Dark"
                                )
                                viewModel.saveCustomTheme(customThemeColors.name, customThemeColors)
                                Toast.makeText(context, "Custom theme saved & active!", Toast.LENGTH_SHORT).show()
                            } catch (e: Exception) {
                                Toast.makeText(context, "Syntax Hex Error. Include leading '#' hash.", Toast.LENGTH_LONG).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = customTheme.primary, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_custom_theme_btn")
                    ) {
                        Icon(Icons.Default.Palette, contentDescription = "palette")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Apply & Save Customized Theme", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(32.dp))
            Text(
                text = "About the App & Creator",
                style = MaterialTheme.typography.titleLarge,
                color = customTheme.text,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = customTheme.surface),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
                    Text(
                        text = "DoseVault is 100% free, open source, and will never have ads.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = customTheme.text.copy(alpha = 0.8f)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Created by p4ri4h. If you enjoyed this app or found it useful, please consider supporting the creator!",
                        style = MaterialTheme.typography.bodySmall,
                        color = customTheme.text.copy(alpha = 0.6f)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { uriHandler.openUri("https://cash.app/\$p4ri4h") },
                        colors = ButtonDefaults.buttonColors(containerColor = customTheme.primary, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Favorite, contentDescription = "Donate")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Donate via Cash App (\$p4ri4h)", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(32.dp))
            Text(
                text = "Legal",
                style = MaterialTheme.typography.titleLarge,
                color = customTheme.text,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = customTheme.surface),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
                    
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { navController.navigate("terms_view") }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Gavel, contentDescription = null, tint = customTheme.primary)
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = "Disclaimer & Terms",
                            style = MaterialTheme.typography.bodyLarge,
                            color = customTheme.text
                        )
                    }
                    
                    Divider(color = customTheme.text.copy(alpha = 0.1f))
                    
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { uriHandler.openUri("https://sites.google.com/view/dosevault/home") }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Description, contentDescription = null, tint = customTheme.primary)
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = "Terms & Conditions and Privacy Policy",
                            style = MaterialTheme.typography.bodyLarge,
                            color = customTheme.text
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(40.dp))
        }
    }

    // JSON EXPORT REVEAL PANEL
    if (exportedJsonToDisplay != null) {
        AlertDialog(
            onDismissRequest = { exportedJsonToDisplay = null },
            title = { Text("Exported Theme JSON Specification") },
            text = {
                OutlinedTextField(
                    value = exportedJsonToDisplay ?: "",
                    onValueChange = {},
                    readOnly = true,
                    modifier = Modifier.fillMaxWidth().height(160.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = customTheme.text, unfocusedTextColor = customTheme.text)
                )
            },
            confirmButton = {
                Button(onClick = { exportedJsonToDisplay = null }) {
                    Text("Close Panel")
                }
            }
        )
    }

    // JSON IMPORT MODAL DIALOGUE
    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("Paste Theme JSON") },
            text = {
                OutlinedTextField(
                    value = importJsonText,
                    onValueChange = { importJsonText = it },
                    placeholder = { Text("Paste valid theme JSON format here...") },
                    modifier = Modifier.fillMaxWidth().height(160.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = customTheme.text, unfocusedTextColor = customTheme.text)
                )
            },
            confirmButton = {
                Button(onClick = {
                    val worked = viewModel.importThemeJson(importJsonText)
                    if (worked) {
                        showImportDialog = false
                        Toast.makeText(context, "Theme JSON imported successfully!", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Error raw format mapping. Verify keys.", Toast.LENGTH_SHORT).show()
                    }
                }) {
                    Text("Import & Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) {
                    Text("Dismiss")
                }
            }
        )
    }
}
