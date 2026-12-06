@file:OptIn(ExperimentalLayoutApi::class)
package com.dosevault.app.ui.medications

import android.net.Uri
import android.graphics.Bitmap
import android.content.Context
import android.Manifest
import android.widget.Toast
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.launch
import coil.compose.AsyncImage
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.animation.core.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.dosevault.app.data.local.DoseLog
import com.dosevault.app.data.local.Inventory
import com.dosevault.app.data.local.Medication
import com.dosevault.app.data.local.DoseReminder
import com.dosevault.app.ui.theme.LocalCustomTheme
import com.dosevault.app.viewmodel.MedicationViewModel
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.Executors

// ----------------------------------------------------
// 1. MEDICATION LIST SCREEN
// ----------------------------------------------------
@Composable
fun MedicationListScreen(
    navController: NavController,
    viewModel: MedicationViewModel
) {
    val medications by viewModel.medications.collectAsState()
    val inventories by viewModel.inventories.collectAsState()
    val allLogs by viewModel.allDoseLogs.collectAsState()
    val timeFormat by viewModel.timeFormat.collectAsState()
    val customTheme = LocalCustomTheme.current
    val context = LocalContext.current

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { navController.navigate("add") },
                containerColor = customTheme.secondary,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_med_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add")
            }
        },
        containerColor = customTheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Medications",
                style = MaterialTheme.typography.headlineMedium,
                color = customTheme.text,
                fontWeight = FontWeight.Black
            )
            Text(
                text = "Manage your local prescriptions and peptides.",
                style = MaterialTheme.typography.bodyMedium,
                color = customTheme.text.copy(alpha = 0.6f)
            )
            Spacer(modifier = Modifier.height(16.dp))

            if (medications.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Inventory,
                            contentDescription = "Empty",
                            tint = customTheme.primary.copy(alpha = 0.3f),
                            modifier = Modifier.size(72.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "No medications registered yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = customTheme.text,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap the '+' button below to start tracking your first medicine or custom peptide.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = customTheme.text.copy(alpha = 0.6f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                val sortedMeds = remember(medications) {
                    val nonPrn = medications.filter { it.scheduleType != "PRN" }.sortedBy { it.sortOrder }
                    val prn = medications.filter { it.scheduleType == "PRN" }.sortedBy { it.sortOrder }
                    nonPrn + prn
                }
                val localMeds = remember(sortedMeds) {
                    mutableStateListOf<Medication>().apply {
                        addAll(sortedMeds)
                    }
                }
                var draggedIndex by remember { mutableStateOf<Int?>(null) }
                var dragOffsetY by remember { mutableStateOf(0f) }

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    items(localMeds, key = { it.id }) { med ->
                        val inv = inventories.find { it.medicationId == med.id }
                        val isLowStock = inv != null && med.inventoryEnabled && inv.quantity <= inv.lowStockThreshold

                        val index = localMeds.indexOf(med)
                        val isDragging = draggedIndex == index
                        val cardOffset = if (isDragging) dragOffsetY.toInt() else 0

                        Card(
                            colors = CardDefaults.cardColors(containerColor = customTheme.surface),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .pointerInput(med.id) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = { offset ->
                                            draggedIndex = localMeds.indexOf(med)
                                            dragOffsetY = 0f
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            dragOffsetY += dragAmount.y * 0.4f
                                            
                                            val currentIndex = draggedIndex
                                            if (currentIndex != null && currentIndex >= 0 && currentIndex < localMeds.size) {
                                                if (dragOffsetY > 150f && currentIndex < localMeds.lastIndex) {
                                                    val temp = localMeds[currentIndex]
                                                    localMeds[currentIndex] = localMeds[currentIndex + 1]
                                                    localMeds[currentIndex + 1] = temp
                                                    draggedIndex = currentIndex + 1
                                                    dragOffsetY = 0f
                                                } else if (dragOffsetY < -150f && currentIndex > 0) {
                                                    val temp = localMeds[currentIndex]
                                                    localMeds[currentIndex] = localMeds[currentIndex - 1]
                                                    localMeds[currentIndex - 1] = temp
                                                    draggedIndex = currentIndex - 1
                                                    dragOffsetY = 0f
                                                }
                                            }
                                        },
                                        onDragEnd = {
                                            draggedIndex = null
                                            dragOffsetY = 0f
                                            viewModel.updateMedicationsOrder(localMeds)
                                        },
                                        onDragCancel = {
                                            draggedIndex = null
                                            dragOffsetY = 0f
                                        }
                                    )
                                }
                                .offset { IntOffset(0, cardOffset) }
                                .clickable {
                                    navController.navigate("detail/${med.id}")
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(16.dp)
                                    .fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .background(Color(android.graphics.Color.parseColor(med.color)).copy(alpha = 0.1f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = when (med.type) {
                                            "Peptide" -> Icons.Default.Science
                                            "Prescription" -> Icons.Default.ReceiptLong
                                            "OTC" -> Icons.Default.LocalPharmacy
                                            else -> Icons.Default.Vaccines
                                        },
                                        contentDescription = "Icon",
                                        tint = Color(android.graphics.Color.parseColor(med.color))
                                    )
                                }

                                Spacer(modifier = Modifier.width(16.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = med.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = customTheme.text,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Surface(
                                            color = customTheme.primary.copy(alpha = 0.15f),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = med.type,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = customTheme.primary,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${med.dosageAmount} ${med.unit} • ${med.scheduleType}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = customTheme.text.copy(alpha = 0.6f)
                                    )

                                    if (med.inventoryEnabled && inv != null) {
                                        Text(
                                            text = if (inv.stockType == "Vials") {
                                                "Stock: ${inv.quantity} mg (${inv.vialCount} vial${if (inv.vialCount > 1) "s" else ""})"
                                            } else {
                                                "Stock: ${inv.quantity} ${inv.stockType}"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (isLowStock) customTheme.missed else customTheme.text.copy(alpha = 0.5f),
                                            fontWeight = if (isLowStock) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }

                                    if (med.cycleEnabled) {
                                        val cycles = com.dosevault.app.util.TimeUtils.calculateMedicationCycles(med, allLogs)
                                        val upcoming = cycles.firstOrNull { it.actualStartDate == null }
                                        val cycleText = if (upcoming != null) {
                                            val dateStr = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(upcoming.suggestedStartDate))
                                            "Cycle completed • Suggested start date: $dateStr"
                                        } else {
                                            val cycleStatus = com.dosevault.app.util.TimeUtils.getCycleStatus(med.cycleStartDate, med.cycleDurationValue, med.cycleDurationUnit)
                                            if (cycleStatus != null) "Cycle: $cycleStatus" else null
                                        }

                                        if (cycleText != null) {
                                            Text(
                                                text = cycleText,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = customTheme.secondary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = "Details",
                                    tint = customTheme.text.copy(alpha = 0.3f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// HELPER FOR DETAILED VIAL & INVENTORY CALCULATIONS
// ----------------------------------------------------
data class VialConfig(val mgPerVial: Double, val count: Int)

object VialConfigHelper {
    fun serialize(vials: List<VialConfig>): String {
        return vials.joinToString(",") { "${it.mgPerVial}:${it.count}" }
    }

    fun deserialize(str: String?): List<VialConfig> {
        if (str.isNullOrBlank()) return emptyList()
        return try {
            str.split(",").mapNotNull {
                val parts = it.split(":")
                if (parts.size == 2) {
                    val mg = parts[0].toDoubleOrNull() ?: 0.0
                    val count = parts[1].toIntOrNull() ?: 0
                    VialConfig(mg, count)
                } else null
            }
        } catch (e: Exception) {
            emptyList()
        }
    }
}

fun calculateDaysFromDoses(totalDoses: Double, scheduleType: String, intervalHours: Int, weeklyDaysCount: Int, customIntervalDays: Int): Double {
    if (totalDoses <= 0.0) return 0.0
    return when (scheduleType) {
        "DAILY" -> totalDoses
        "HOURS" -> {
            val interval = if (intervalHours > 0) intervalHours else 24
            val dosesPerDay = 24.0 / interval
            totalDoses / dosesPerDay
        }
        "WEEKLY" -> {
            val daysCount = if (weeklyDaysCount > 0) weeklyDaysCount else 1
            val dosesPerDay = daysCount.toDouble() / 7.0
            totalDoses / dosesPerDay
        }
        "INTERVAL" -> {
            val interval = if (customIntervalDays > 0) customIntervalDays else 1
            totalDoses * interval
        }
        else -> totalDoses
    }
}

// ----------------------------------------------------
// 2. ADD / EDIT MEDICATION SCREEN
// ----------------------------------------------------
@Composable
fun AddMedicationScreen(
    navController: NavController,
    viewModel: MedicationViewModel,
    medicationId: Int? = null,
    scannedName: String? = null,
    scannedDose: Double? = null,
    scannedUnit: String? = null,
    scannedSchedule: String? = null,
    scannedInstructions: String? = null,
    scannedQuantity: Double? = null
) {
    val context = LocalContext.current
    val customTheme = LocalCustomTheme.current
    val timeFormat by viewModel.timeFormat.collectAsState()

    // Load initial medication if editing
    val medications by viewModel.medications.collectAsState()
    val inventories by viewModel.inventories.collectAsState()
    val editingMed = remember(medicationId, medications) {
        if (medicationId != null) medications.find { it.id == medicationId } else null
    }

    // Input States
    var name by remember { mutableStateOf(scannedName ?: "") }
    var type by remember { mutableStateOf("Prescription") }
    var dosageAmountStr by remember { mutableStateOf(scannedDose?.toString() ?: "") }
    var unit by remember { mutableStateOf(scannedUnit ?: "mg") }
    var scheduleType by remember { mutableStateOf(scannedSchedule ?: "DAILY") }
    var intervalHoursStr by remember { mutableStateOf("24") }
    var weeklyDays by remember { mutableStateOf(setOf<String>()) }
    var customIntervalDaysStr by remember { mutableStateOf("1") }
    var prnInstructions by remember { mutableStateOf(scannedInstructions ?: "") }
    var missedDoseInstructions by remember { mutableStateOf("") }
    var inventoryEnabled by remember { mutableStateOf(scannedQuantity != null) }
    var calendarSyncEnabled by remember { mutableStateOf(false) }
    var frequencyTimes by remember { mutableStateOf(1) }
    var extraInstructions by remember { mutableStateOf("") }
    var pillFrontImagePath by remember { mutableStateOf<String?>(null) }
    var pillBackImagePath by remember { mutableStateOf<String?>(null) }
    var notificationsEnabled by remember { mutableStateOf(false) }
    var notificationTime by remember { mutableStateOf("08:00") }
    var doseReminders by remember { mutableStateOf(listOf(DoseReminder("08:00", false))) }
    var selectedColor by remember { mutableStateOf("#00796B") }

    var cycleEnabled by remember { mutableStateOf(false) }
    var cycleStartDate by remember { mutableStateOf<Long?>(System.currentTimeMillis()) }
    var cycleWeeksOn by remember { mutableStateOf(4) }
    var cycleWeeksOff by remember { mutableStateOf(0) }

    var nameError by remember { mutableStateOf(false) }
    var dosageError by remember { mutableStateOf(false) }

    // Inventory levels if inventory enabled
    var initialStockStr by remember { mutableStateOf(scannedQuantity?.toString() ?: "30") }
    var lowStockThresholdStr by remember { mutableStateOf("10") }
    var stockType by remember { mutableStateOf("Doses") } // Doses, Pills, Vials
    val vialListState = remember { mutableStateListOf<VialConfig>() }

    // Dropdown selectors expansion states
    var typeDropdownExpanded by remember { mutableStateOf(false) }
    var unitDropdownExpanded by remember { mutableStateOf(false) }
    var freqDropdownExpanded by remember { mutableStateOf(false) }
    var cycleUnitDropdownExpanded by remember { mutableStateOf(false) }

    // Populate existing fields if Editing
    LaunchedEffect(editingMed, inventories) {
        editingMed?.let {
            name = it.name
            type = it.type
            dosageAmountStr = it.dosageAmount.toString()
            unit = it.unit
            scheduleType = it.scheduleType
            intervalHoursStr = it.intervalHours.toString()
            weeklyDays = it.weeklyDays.split(",").filter { d -> d.isNotBlank() }.toSet()
            customIntervalDaysStr = it.customIntervalDays.toString()
            prnInstructions = it.prnInstructions
            missedDoseInstructions = it.missedDoseInstructions ?: ""
            inventoryEnabled = it.inventoryEnabled
            calendarSyncEnabled = it.calendarSyncEnabled
            frequencyTimes = it.frequencyTimes
            extraInstructions = it.extraInstructions
            pillFrontImagePath = it.pillFrontImagePath
            pillBackImagePath = it.pillBackImagePath
            notificationsEnabled = it.notificationsEnabled
            notificationTime = it.notificationTime
            selectedColor = it.color
            cycleEnabled = it.cycleEnabled
            cycleStartDate = it.cycleStartDate ?: System.currentTimeMillis()
            cycleWeeksOn = if (it.cycleWeeksOn > 0) it.cycleWeeksOn else it.cycleDurationValue
            cycleWeeksOff = it.cycleWeeksOff
            doseReminders = try {
                val listType = object : com.google.gson.reflect.TypeToken<List<DoseReminder>>() {}.type
                val list = com.google.gson.Gson().fromJson<List<DoseReminder>>(it.notificationTimesJson, listType)
                if (list.isNullOrEmpty()) listOf(DoseReminder(it.notificationTime, it.notificationsEnabled)) else list
            } catch (e: Exception) {
                // Fallback for old simple string list
                try {
                    val listType = object : com.google.gson.reflect.TypeToken<List<String>>() {}.type
                    val strings = com.google.gson.Gson().fromJson<List<String>>(it.notificationTimesJson, listType)
                    strings.map { time -> DoseReminder(time, it.notificationsEnabled) }
                } catch (e2: Exception) {
                    listOf(DoseReminder(it.notificationTime, it.notificationsEnabled))
                }
            }

            // Obtain inventory fields directly
            val inv = inventories.find { inv -> inv.medicationId == it.id }
            inv?.let { info ->
                initialStockStr = info.quantity.toString()
                lowStockThresholdStr = info.lowStockThreshold.toString()
                stockType = info.stockType
                vialListState.clear()
                vialListState.addAll(VialConfigHelper.deserialize(info.vialsJson))
            }
        }
    }

    // OCR Logic
    var showLiveScanner by remember { mutableStateOf(false) }
    var showMiscStockDialog by remember { mutableStateOf(false) }

    if (showMiscStockDialog) {
        MiscStockEntryDialog(
            onDismiss = { showMiscStockDialog = false },
            onSave = { mName, qty, threshold ->
                viewModel.addMiscStock(mName, qty, threshold)
                showMiscStockDialog = false
                Toast.makeText(context, "Miscellaneous stock item added", Toast.LENGTH_SHORT).show()
            }
        )
    }

    if (showLiveScanner) {
        @OptIn(androidx.camera.core.ExperimentalGetImage::class)
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { showLiveScanner = false },
            properties = androidx.compose.ui.window.DialogProperties(
                usePlatformDefaultWidth = false,
                dismissOnBackPress = true,
                dismissOnClickOutside = false
            )
        ) {
            LiveLabelScanner(
                onDismiss = { showLiveScanner = false },
                onScanComplete = { aggregatedText ->
                    val result = parseExtractedText(aggregatedText)
                    val matchedName = com.dosevault.app.util.DrugListHelper.findClosestMatch(result.name)
                    name = matchedName ?: ""
                    dosageAmountStr = result.dosageAmount.toString()
                    unit = result.unit
                    scheduleType = result.scheduleType
                    prnInstructions = result.instructions
                    initialStockStr = result.totalQuantity.toString()
                    inventoryEnabled = true
                    showLiveScanner = false
                }
            )
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            showLiveScanner = true
        } else {
            Toast.makeText(context, "Camera permission needed to scan labels", Toast.LENGTH_SHORT).show()
        }
    }

    val typeOptions = listOf("Prescription", "OTC", "Peptide", "Supplement", "Custom")
    val unitOptions = listOf("mg", "mcg", "mL", "IU", "tablets", "capsules", "units")
    val freqOptions = listOf("DAILY", "HOURS", "WEEKLY", "INTERVAL", "PRN")
    val daysOfWeek = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
    
    val scheduleDisplayNames = mapOf(
        "DAILY" to "Daily",
        "HOURS" to "Hourly Interval",
        "WEEKLY" to "Weekly",
        "INTERVAL" to "Custom Interval",
        "PRN" to "As Needed (PRN)"
    )

    Scaffold(
        topBar = {
            @OptIn(ExperimentalMaterial3Api::class)
            TopAppBar(
                title = { Text(if (editingMed == null) "Add Medication" else "Edit Medication", fontWeight = FontWeight.Bold, color = customTheme.text) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = customTheme.primary)
                    }
                },
                actions = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (editingMed == null) {
                            IconButton(onClick = { showMiscStockDialog = true }) {
                                Icon(Icons.Default.Inventory, contentDescription = "Misc Stock", tint = customTheme.primary)
                            }
                            IconButton(onClick = {
                                if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                                    showLiveScanner = true
                                } else {
                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                }
                            }) {
                                Icon(Icons.Default.QrCodeScanner, contentDescription = "Scan Label", tint = customTheme.primary)
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = customTheme.background)
            )
        },
        containerColor = customTheme.background
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 50.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Core inputs
            item {
                Column {
                    Text(
                        text = "Medication Color",
                        style = MaterialTheme.typography.titleSmall,
                        color = customTheme.text,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    val colorOptions = listOf(
                        "#00796B", "#673AB7", "#3F51B5", "#2196F3", 
                        "#4CAF50", "#FF9800", "#F44336", "#E91E63", "#607D8B"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        colorOptions.forEach { colorHex ->
                            val color = Color(android.graphics.Color.parseColor(colorHex))
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(color, CircleShape)
                                    .border(
                                        width = if (selectedColor == colorHex) 3.dp else 1.dp,
                                        color = if (selectedColor == colorHex) customTheme.text else Color.Transparent,
                                        shape = CircleShape
                                    )
                                    .clickable { selectedColor = colorHex }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { 
                        name = it
                        if (it.isNotBlank()) nameError = false
                    },
                    label = { Text("Medication Name") },
                    isError = nameError,
                    modifier = Modifier.fillMaxWidth().testTag("med_name_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = customTheme.text,
                        unfocusedTextColor = customTheme.text,
                        focusedBorderColor = if (nameError) customTheme.missed else customTheme.primary,
                        unfocusedBorderColor = if (nameError) customTheme.missed else customTheme.text.copy(alpha = 0.5f),
                        errorBorderColor = customTheme.missed
                    ),
                    singleLine = true
                )
            }

            // Type selector
            item {
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = type,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Medication Type") },
                        modifier = Modifier.fillMaxWidth(),
                        trailingIcon = {
                            IconButton(onClick = { typeDropdownExpanded = true }) {
                                Icon(Icons.Default.ArrowDropDown, contentDescription = "Expand", tint = customTheme.primary)
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = customTheme.text,
                            unfocusedTextColor = customTheme.text,
                            focusedBorderColor = customTheme.primary,
                            unfocusedBorderColor = customTheme.text.copy(alpha = 0.5f)
                        )
                    )
                    DropdownMenu(
                        expanded = typeDropdownExpanded,
                        onDismissRequest = { typeDropdownExpanded = false },
                        modifier = Modifier.fillMaxWidth().background(customTheme.surface)
                    ) {
                        typeOptions.forEach { opt ->
                            DropdownMenuItem(
                                text = { Text(opt, color = customTheme.text) },
                                onClick = {
                                    type = opt
                                    typeDropdownExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            // Dosage and unit
            item {
                Row(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = dosageAmountStr,
                        onValueChange = { 
                            dosageAmountStr = it 
                            if ((it.toDoubleOrNull() ?: 0.0) > 0.0) dosageError = false
                        },
                        label = { Text("Dosage Amount") },
                        isError = dosageError,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f).padding(end = 6.dp).testTag("med_dosage_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = customTheme.text,
                            unfocusedTextColor = customTheme.text,
                            focusedBorderColor = if (dosageError) customTheme.missed else customTheme.primary,
                            unfocusedBorderColor = if (dosageError) customTheme.missed else customTheme.text.copy(alpha = 0.5f),
                            errorBorderColor = customTheme.missed
                        ),
                        singleLine = true
                    )

                    Box(modifier = Modifier.weight(1f).padding(start = 6.dp)) {
                        OutlinedTextField(
                            value = unit,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Unit") },
                            modifier = Modifier.fillMaxWidth(),
                            trailingIcon = {
                                IconButton(onClick = { unitDropdownExpanded = true }) {
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = "Expand", tint = customTheme.primary)
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = customTheme.text,
                                unfocusedTextColor = customTheme.text,
                                focusedBorderColor = customTheme.primary,
                                unfocusedBorderColor = customTheme.text.copy(alpha = 0.5f)
                            )
                        )
                        DropdownMenu(
                            expanded = unitDropdownExpanded,
                            onDismissRequest = { unitDropdownExpanded = false },
                            modifier = Modifier.fillMaxWidth().background(customTheme.surface)
                        ) {
                            unitOptions.forEach { opt ->
                                DropdownMenuItem(
                                    text = { Text(opt, color = customTheme.text) },
                                    onClick = {
                                        unit = opt
                                        unitDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Frequency and scheduling and times (e.g. 1X, 2X, 3X) in a Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left column: Frequency schedule dropdown
                    Box(modifier = Modifier.weight(1.8f)) {
                        OutlinedTextField(
                            value = scheduleDisplayNames[scheduleType] ?: scheduleType,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Frequency Schedule") },
                            modifier = Modifier.fillMaxWidth(),
                            trailingIcon = {
                                IconButton(onClick = { freqDropdownExpanded = true }) {
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = "Expand", tint = customTheme.primary)
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = customTheme.text,
                                unfocusedTextColor = customTheme.text,
                                focusedBorderColor = customTheme.primary,
                                unfocusedBorderColor = customTheme.text.copy(alpha = 0.5f)
                            )
                        )
                        DropdownMenu(
                            expanded = freqDropdownExpanded,
                            onDismissRequest = { freqDropdownExpanded = false },
                            modifier = Modifier.width(200.dp).background(customTheme.surface)
                        ) {
                            freqOptions.forEach { opt ->
                                DropdownMenuItem(
                                    text = { Text(scheduleDisplayNames[opt] ?: opt, color = customTheme.text) },
                                    onClick = {
                                        scheduleType = opt
                                        freqDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Right column: Dose times (1X, 2X, 3X, etc.)
                    if (scheduleType != "HOURS") {
                        Box(modifier = Modifier.weight(1f)) {
                            val freqLabel = when (scheduleType) {
                                "WEEKLY" -> "Times per Week"
                                "INTERVAL" -> "Times per Cycle"
                                else -> "Daily Times"
                            }
                            OutlinedTextField(
                                value = frequencyTimes.toString(),
                                onValueChange = { 
                                    val newVal = it.toIntOrNull() ?: 1
                                    frequencyTimes = newVal
                                    
                                    // Sync dose reminders count
                                    val newList = doseReminders.toMutableList()
                                    if (newList.size < newVal) {
                                        while (newList.size < newVal) {
                                            newList.add(DoseReminder("08:00", false))
                                        }
                                    } else if (newList.size > newVal) {
                                        while (newList.size > newVal) {
                                            newList.removeAt(newList.size - 1)
                                        }
                                    }
                                    doseReminders = newList
                                },
                                label = { Text(freqLabel) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth().testTag("med_frequency_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = customTheme.text,
                                    unfocusedTextColor = customTheme.text,
                                    focusedBorderColor = customTheme.primary,
                                    unfocusedBorderColor = customTheme.text.copy(alpha = 0.5f)
                                )
                            )
                        }
                    }
                }
            }

            // Blank Space Extra Instructions
            item {
                OutlinedTextField(
                    value = extraInstructions,
                    onValueChange = { extraInstructions = it },
                    label = { Text("Extra Schedule Notes") },
                    placeholder = { Text("example: in the morning / in the evening / etc.") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = customTheme.text,
                        unfocusedTextColor = customTheme.text,
                        focusedBorderColor = customTheme.primary,
                        unfocusedBorderColor = customTheme.text.copy(alpha = 0.5f)
                    ),
                    singleLine = true
                )
            }

            // Dynamic schedule parameters depending on selected type
            item {
                when (scheduleType) {
                    "HOURS" -> {
                        OutlinedTextField(
                            value = intervalHoursStr,
                            onValueChange = { intervalHoursStr = it },
                            label = { Text("Repeat Interval (Hours)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = customTheme.text,
                                unfocusedTextColor = customTheme.text,
                                focusedBorderColor = customTheme.primary,
                                unfocusedBorderColor = customTheme.text.copy(alpha = 0.5f)
                            ),
                            singleLine = true
                        )
                    }

                    "WEEKLY" -> {
                        Column {
                            Text("Select Active Days:", color = customTheme.text, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(modifier = Modifier.fillMaxWidth()) {
                                daysOfWeek.forEach { day ->
                                    val isSelected = weeklyDays.contains(day)
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = {
                                            weeklyDays = if (isSelected) weeklyDays - day else weeklyDays + day
                                        },
                                        label = { Text(day, color = if (isSelected) Color.White else customTheme.text) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = customTheme.primary,
                                            containerColor = customTheme.surface
                                        ),
                                        modifier = Modifier.padding(4.dp)
                                    )
                                }
                            }
                        }
                    }

                    "INTERVAL" -> {
                        OutlinedTextField(
                            value = customIntervalDaysStr,
                            onValueChange = { customIntervalDaysStr = it },
                            label = { Text("Repeat every X days") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = customTheme.text,
                                unfocusedTextColor = customTheme.text,
                                focusedBorderColor = customTheme.primary,
                                unfocusedBorderColor = customTheme.text.copy(alpha = 0.5f)
                            ),
                            singleLine = true
                        )
                    }

                    "PRN" -> {
                        OutlinedTextField(
                            value = prnInstructions,
                            onValueChange = { prnInstructions = it },
                            label = { Text("PRN Conditions (e.g. As needed for headache)") },
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = customTheme.text,
                                unfocusedTextColor = customTheme.text,
                                focusedBorderColor = customTheme.primary,
                                unfocusedBorderColor = customTheme.text.copy(alpha = 0.5f)
                            )
                        )
                    }
                }
            }

            // Missed Dose Instructions
            item {
                OutlinedTextField(
                    value = missedDoseInstructions,
                    onValueChange = { missedDoseInstructions = it },
                    label = { Text("Missed Dose Instructions (User entered text)") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = customTheme.text,
                        unfocusedTextColor = customTheme.text,
                        focusedBorderColor = customTheme.primary,
                        unfocusedBorderColor = customTheme.text.copy(alpha = 0.5f)
                    )
                )
            }

            // Pill Visual Reference (Optional)
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = customTheme.surface),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.PhotoCamera, contentDescription = "Camera", tint = customTheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    "Pill Reference Photos",
                                    color = customTheme.text,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    "Take front and back pictures of the pill to easily identify it later (optional)",
                                    color = customTheme.text.copy(alpha = 0.5f),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Pill Front photo slot
                            PillPhotoSelector(
                                label = "Pill Front",
                                imagePath = pillFrontImagePath,
                                onPhotoCaptured = { bitmap ->
                                    val filename = "pill_front_${System.currentTimeMillis()}.jpg"
                                    val path = saveBitmapToFile(context, bitmap, filename)
                                    pillFrontImagePath = path
                                },
                                onPhotoPicked = { uri ->
                                    val filename = "pill_front_${System.currentTimeMillis()}.jpg"
                                    val path = saveUriToFile(context, uri, filename)
                                    pillFrontImagePath = path
                                },
                                onClear = { pillFrontImagePath = null },
                                modifier = Modifier.weight(1f)
                            )
                            
                            // Pill Back photo slot
                            PillPhotoSelector(
                                label = "Pill Back",
                                imagePath = pillBackImagePath,
                                onPhotoCaptured = { bitmap ->
                                    val filename = "pill_back_${System.currentTimeMillis()}.jpg"
                                    val path = saveBitmapToFile(context, bitmap, filename)
                                    pillBackImagePath = path
                                },
                                onPhotoPicked = { uri ->
                                    val filename = "pill_back_${System.currentTimeMillis()}.jpg"
                                    val path = saveUriToFile(context, uri, filename)
                                    pillBackImagePath = path
                                },
                                onClear = { pillBackImagePath = null },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Dose Scheduling & Notifications Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = customTheme.surface),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = "Notifications",
                                tint = customTheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Dose Times & Reminders",
                                    color = customTheme.text,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Set the time for each dose and enable alerts",
                                    color = customTheme.text.copy(alpha = 0.5f),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        HorizontalDivider(color = customTheme.text.copy(alpha = 0.1f))
                        Spacer(modifier = Modifier.height(12.dp))

                        doseReminders.forEachIndexed { index, reminder ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Dose ${index + 1}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = customTheme.text,
                                    modifier = Modifier.width(60.dp),
                                    fontWeight = FontWeight.Bold
                                )

                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            val parts = reminder.time.split(":")
                                            val initialHour = parts.getOrNull(0)?.toIntOrNull() ?: 8
                                            val initialMinute = parts.getOrNull(1)?.toIntOrNull() ?: 0
                                            val is24Hour = android.text.format.DateFormat.is24HourFormat(context)
                                            android.app.TimePickerDialog(
                                                context,
                                                { _, hourOfDay, minute ->
                                                    val newTime = String.format("%02d:%02d", hourOfDay, minute)
                                                    val newList = doseReminders.toMutableList()
                                                    newList[index] = reminder.copy(time = newTime)
                                                    doseReminders = newList
                                                },
                                                initialHour,
                                                initialMinute,
                                                is24Hour
                                            ).show()
                                        },
                                    color = customTheme.background,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val displayTime = com.dosevault.app.util.TimeUtils.formatTime(context, reminder.time, timeFormat)
                                        Text(text = displayTime, color = customTheme.primary, fontWeight = FontWeight.Bold)
                                        Icon(Icons.Default.Schedule, contentDescription = null, tint = customTheme.primary, modifier = Modifier.size(18.dp))
                                    }
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Switch(
                                    checked = reminder.enabled,
                                    onCheckedChange = { isEnabled ->
                                        val newList = doseReminders.toMutableList()
                                        newList[index] = reminder.copy(enabled = isEnabled)
                                        doseReminders = newList
                                        
                                        // Also update master switch if any are enabled
                                        notificationsEnabled = newList.any { it.enabled }
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = customTheme.primary,
                                        uncheckedThumbColor = Color.Gray,
                                        uncheckedTrackColor = Color.LightGray
                                    )
                                )
                            }
                        }

                        if (scheduleType == "PRN") {
                            Text(
                                text = "Note: Scheduled reminders are typically disabled for PRN medications.",
                                color = customTheme.text.copy(alpha = 0.5f),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    }
                }
            }

            // Inventory toggle
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = customTheme.surface),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Inventory Tracking", color = customTheme.text, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                Text("Auto decrease count on consumption & flag alerts", color = customTheme.text.copy(alpha = 0.5f), style = MaterialTheme.typography.bodySmall)
                            }
                            Switch(
                                checked = inventoryEnabled,
                                onCheckedChange = { inventoryEnabled = it },
                                colors = SwitchDefaults.colors(checkedThumbColor = customTheme.secondary, checkedTrackColor = customTheme.primary)
                            )
                        }

                        if (inventoryEnabled) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Select Inventory Tracking Unit",
                                style = MaterialTheme.typography.titleSmall,
                                color = customTheme.text,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            
                            // Stock type choices
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("Doses", "Pills", "Vials").forEach { typeStr ->
                                    val isSelected = stockType == typeStr
                                    OutlinedButton(
                                        onClick = { stockType = typeStr },
                                        modifier = Modifier.weight(1f).height(44.dp).testTag("stock_unit_${typeStr.lowercase()}"),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = if (isSelected) customTheme.primary.copy(alpha = 0.12f) else Color.Transparent,
                                            contentColor = if (isSelected) customTheme.primary else customTheme.text.copy(alpha = 0.6f)
                                        ),
                                        border = BorderStroke(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) customTheme.primary else customTheme.text.copy(alpha = 0.12f)
                                        ),
                                        contentPadding = PaddingValues(0.dp)
                                    ) {
                                        Text(typeStr, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            if (stockType != "Vials") {
                                OutlinedTextField(
                                    value = initialStockStr,
                                    onValueChange = { initialStockStr = it },
                                    label = { Text("Current Stock (${stockType} Remaining)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.fillMaxWidth().testTag("stock_qty_input"),
                                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = customTheme.text, unfocusedTextColor = customTheme.text)
                                )

                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = lowStockThresholdStr,
                                    onValueChange = { lowStockThresholdStr = it },
                                    label = { Text("Low Stock Alert Level (${stockType})") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.fillMaxWidth().testTag("low_stock_input"),
                                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = customTheme.text, unfocusedTextColor = customTheme.text)
                                )

                                // Real-time Estimation
                                val quantityDouble = initialStockStr.toDoubleOrNull() ?: 0.0
                                val dosageDouble = dosageAmountStr.toDoubleOrNull() ?: 0.0
                                val dosesRemaining = if (stockType == "Doses") {
                                    quantityDouble
                                } else {
                                    if (dosageDouble > 0) quantityDouble / dosageDouble else 0.0
                                }

                                if (dosesRemaining > 0 && dosageDouble > 0) {
                                    val daysLeft = calculateDaysFromDoses(
                                        totalDoses = dosesRemaining,
                                        scheduleType = scheduleType,
                                        intervalHours = intervalHoursStr.toIntOrNull() ?: 24,
                                        weeklyDaysCount = weeklyDays.size,
                                        customIntervalDays = customIntervalDaysStr.toIntOrNull() ?: 1
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Surface(
                                        color = customTheme.primary.copy(alpha = 0.08f),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Default.Info, contentDescription = "Estimation", tint = customTheme.primary, modifier = Modifier.size(20.dp))
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(
                                                text = "Supply Estimation: %.1f doses remaining (~%.1f days left based on schedule)".format(dosesRemaining, daysLeft),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = customTheme.text,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            } else {
                                // VIALS Mode (Multiple Vials of different milligrams)
                                Text(
                                    text = "Vial Supplies Configuration",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = customTheme.text,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Enter each vial strength and quantity remaining.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = customTheme.text.copy(alpha = 0.5f)
                                )

                                if (vialListState.isEmpty()) {
                                    LaunchedEffect(Unit) {
                                        vialListState.add(VialConfig(mgPerVial = 10.0, count = 1))
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                vialListState.forEachIndexed { idx, config ->
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = customTheme.surface.copy(alpha = 0.5f)),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, customTheme.text.copy(alpha = 0.08f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(8.dp).fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            var mgStr by remember(config) { mutableStateOf(config.mgPerVial.toString()) }
                                            var countStr by remember(config) { mutableStateOf(config.count.toString()) }

                                            OutlinedTextField(
                                                value = mgStr,
                                                onValueChange = { newValue ->
                                                    mgStr = newValue
                                                    val doubleVal = newValue.toDoubleOrNull() ?: 0.0
                                                    if (idx < vialListState.size) {
                                                        vialListState[idx] = vialListState[idx].copy(mgPerVial = doubleVal)
                                                    }
                                                },
                                                label = { Text("mg per vial") },
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                modifier = Modifier.weight(1.5f).testTag("vial_mg_${idx}"),
                                                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = customTheme.text, unfocusedTextColor = customTheme.text)
                                            )

                                            OutlinedTextField(
                                                value = countStr,
                                                onValueChange = { newValue ->
                                                    countStr = newValue
                                                    val intVal = newValue.toIntOrNull() ?: 1
                                                    if (idx < vialListState.size) {
                                                        vialListState[idx] = vialListState[idx].copy(count = intVal)
                                                    }
                                                },
                                                label = { Text("vials left") },
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                modifier = Modifier.weight(1f).testTag("vial_count_${idx}"),
                                                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = customTheme.text, unfocusedTextColor = customTheme.text)
                                            )

                                            if (vialListState.size > 1) {
                                                IconButton(
                                                    onClick = { vialListState.removeAt(idx) },
                                                    modifier = Modifier.size(48.dp)
                                                ) {
                                                    Icon(Icons.Default.RemoveCircleOutline, contentDescription = "Remove Vial", tint = customTheme.missed)
                                                }
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                }

                                // Add new vial configuration button
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Start
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            vialListState.add(VialConfig(mgPerVial = 10.0, count = 1))
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = customTheme.secondary),
                                        modifier = Modifier.testTag("add_vial_config_btn")
                                    ) {
                                        Icon(Icons.Default.AddCircleOutline, contentDescription = "Add Vial", modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Add Another Vial Dosage Size", fontWeight = FontWeight.Bold)
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = lowStockThresholdStr,
                                    onValueChange = { lowStockThresholdStr = it },
                                    label = { Text("Low Stock Threshold Level (Active Substance mg)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.fillMaxWidth().testTag("low_stock_input_vial"),
                                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = customTheme.text, unfocusedTextColor = customTheme.text)
                                )

                                // Real-time Peptide Vial Supply Estimation
                                val totalSubstanceMg = vialListState.sumOf { it.mgPerVial * it.count }
                                val doseSizeNum = dosageAmountStr.toDoubleOrNull() ?: 0.0
                                val totalDoses = if (doseSizeNum > 0.0) totalSubstanceMg / doseSizeNum else 0.0

                                if (totalSubstanceMg > 0 && doseSizeNum > 0.0) {
                                    val daysLeft = calculateDaysFromDoses(
                                        totalDoses = totalDoses,
                                        scheduleType = scheduleType,
                                        intervalHours = intervalHoursStr.toIntOrNull() ?: 24,
                                        weeklyDaysCount = weeklyDays.size,
                                        customIntervalDays = customIntervalDaysStr.toIntOrNull() ?: 1
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Surface(
                                        color = customTheme.secondary.copy(alpha = 0.08f),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Default.Calculate, contentDescription = "Estimate", tint = customTheme.secondary, modifier = Modifier.size(24.dp))
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Text(
                                                    text = "Summary: ${vialListState.size} vial type(s), Total substance: ${totalSubstanceMg} mg",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = customTheme.text,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = "Provides %.1f total doses (~%.1f days left based on schedule)".format(totalDoses, daysLeft),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = customTheme.text.copy(alpha = 0.7f),
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Cycle / Duration Toggle
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = customTheme.surface),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Cycle / Duration", color = customTheme.text, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                Text("Track medication duration (e.g. 12 week cycle)", color = customTheme.text.copy(alpha = 0.5f), style = MaterialTheme.typography.bodySmall)
                            }
                            Switch(
                                checked = cycleEnabled,
                                onCheckedChange = { cycleEnabled = it },
                                colors = SwitchDefaults.colors(checkedThumbColor = customTheme.secondary, checkedTrackColor = customTheme.primary)
                            )
                        }

                        if (cycleEnabled) {
                            Spacer(modifier = Modifier.height(12.dp))
                            
                            // Start Date Selection
                            Text("Cycle Start Date", style = MaterialTheme.typography.titleSmall, color = customTheme.text, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(6.dp))
                            
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val cal = Calendar.getInstance().apply { timeInMillis = cycleStartDate ?: System.currentTimeMillis() }
                                        android.app.DatePickerDialog(
                                            context,
                                            { _, year, month, dayOfMonth ->
                                                val newCal = Calendar.getInstance().apply {
                                                    set(year, month, dayOfMonth)
                                                }
                                                cycleStartDate = newCal.timeInMillis
                                            },
                                            cal.get(Calendar.YEAR),
                                            cal.get(Calendar.MONTH),
                                            cal.get(Calendar.DAY_OF_MONTH)
                                        ).show()
                                    },
                                color = customTheme.background,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, customTheme.text.copy(alpha = 0.15f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val dateStr = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(cycleStartDate ?: System.currentTimeMillis()))
                                    Text(text = dateStr, color = customTheme.text, fontWeight = FontWeight.Medium)
                                    Icon(Icons.Default.CalendarToday, contentDescription = null, tint = customTheme.primary, modifier = Modifier.size(18.dp))
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Weeks On / Weeks Off inputs
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                OutlinedTextField(
                                    value = cycleWeeksOn.toString(),
                                    onValueChange = { cycleWeeksOn = it.toIntOrNull() ?: 4 },
                                    label = { Text("Weeks On") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f),
                                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = customTheme.text, unfocusedTextColor = customTheme.text)
                                )

                                OutlinedTextField(
                                    value = cycleWeeksOff.toString(),
                                    onValueChange = { cycleWeeksOff = it.toIntOrNull() ?: 0 },
                                    label = { Text("Weeks Off") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f),
                                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = customTheme.text, unfocusedTextColor = customTheme.text)
                                )
                            }
                            
                            // Visual Summary
                            val status = com.dosevault.app.util.TimeUtils.getCycleStatus(cycleStartDate, cycleWeeksOn, "Weeks")
                            if (status != null) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Surface(
                                    color = customTheme.primary.copy(alpha = 0.08f),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.Info, contentDescription = null, tint = customTheme.primary, modifier = Modifier.size(20.dp))
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = "Current Status: $status",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = customTheme.text,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Save actions
            item {
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = {
                        val dosageNum = dosageAmountStr.toDoubleOrNull() ?: 0.0
                        
                        nameError = name.isBlank()
                        dosageError = dosageNum <= 0.0
                        
                        if (nameError || dosageError) {
                            Toast.makeText(context, "Please enter a name and valid dosage", Toast.LENGTH_SHORT).show()
                            return@Button
                        }

                        val med = Medication(
                            id = editingMed?.id ?: 0,
                            name = name,
                            type = type,
                            dosageAmount = dosageNum,
                            unit = unit,
                            scheduleType = scheduleType,
                            intervalHours = intervalHoursStr.toIntOrNull() ?: 24,
                            weeklyDays = weeklyDays.joinToString(","),
                            customIntervalDays = customIntervalDaysStr.toIntOrNull() ?: 1,
                            prnInstructions = prnInstructions,
                            missedDoseInstructions = missedDoseInstructions.ifBlank { null },
                            inventoryEnabled = inventoryEnabled,
                            calendarSyncEnabled = calendarSyncEnabled,
                            frequencyTimes = frequencyTimes,
                            extraInstructions = extraInstructions,
                            sortOrder = editingMed?.sortOrder ?: 0,
                            pillFrontImagePath = pillFrontImagePath,
                            pillBackImagePath = pillBackImagePath,
                            notificationsEnabled = notificationsEnabled,
                            notificationTime = doseReminders.firstOrNull()?.time ?: "08:00",
                            notificationTimesJson = com.google.gson.Gson().toJson(doseReminders),
                            color = selectedColor,
                            cycleEnabled = cycleEnabled,
                            cycleStartDate = if (cycleEnabled) cycleStartDate else null,
                            cycleDurationValue = cycleWeeksOn,
                            cycleDurationUnit = "Weeks",
                            cycleWeeksOn = cycleWeeksOn,
                            cycleWeeksOff = cycleWeeksOff
                        )

                        val stock = if (stockType == "Vials") {
                            vialListState.sumOf { it.mgPerVial * it.count }
                        } else {
                            initialStockStr.toDoubleOrNull() ?: 0.0
                        }
                        val threshold = lowStockThresholdStr.toDoubleOrNull() ?: 10.0
                        val vials = if (stockType == "Vials") {
                            vialListState.sumOf { it.count }
                        } else {
                            1
                        }
                        val vialsJsonStr = if (stockType == "Vials") {
                            VialConfigHelper.serialize(vialListState)
                        } else {
                            null
                        }

                        if (editingMed == null) {
                            viewModel.addMedication(
                                context = context,
                                medication = med,
                                initStock = stock,
                                lowStock = threshold,
                                isVial = stockType == "Vials",
                                vialCount = vials,
                                stockType = stockType,
                                vialsJson = vialsJsonStr
                            )
                        } else {
                            viewModel.updateMedicationWithInventory(
                                context = context,
                                medication = med,
                                stock = stock,
                                lowThreshold = threshold,
                                isVial = stockType == "Vials",
                                vialsCount = vials,
                                stockType = stockType,
                                vialsJson = vialsJsonStr
                            )
                        }

                        navController.popBackStack()
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_med_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = customTheme.primary, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Save, contentDescription = "Save")
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save Medication", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                }

                if (editingMed != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            viewModel.deleteMedication(context, editingMed)
                            navController.popBackStack("medications", inclusive = false)
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = customTheme.missed),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Delete Medication", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// 3. MEDICATION DETAIL SCREEN (Tabs: History, Stock)
// ----------------------------------------------------
@Composable
fun MedicationDetailScreen(
    navController: NavController,
    viewModel: MedicationViewModel,
    medicationId: Int
) {
    val medications by viewModel.medications.collectAsState()
    val allLogs by viewModel.allDoseLogs.collectAsState()
    val inventories by viewModel.inventories.collectAsState()
    val timeFormat by viewModel.timeFormat.collectAsState()
    val customTheme = LocalCustomTheme.current
    val context = LocalContext.current

    val med = remember(medicationId, medications) {
        medications.find { it.id == medicationId }
    }

    if (med == null) {
        Box(modifier = Modifier.fillMaxSize().background(customTheme.background), contentAlignment = Alignment.Center) {
            Text("Medication not found", color = customTheme.text)
        }
        return
    }

    val medLogs = remember(medicationId, allLogs) {
        allLogs.filter { it.medicationId == medicationId }
    }

    val inv = remember(medicationId, inventories) {
        inventories.find { it.medicationId == medicationId }
    }

    // Calculations & stats
    val stats = remember(medLogs, inv, med, timeFormat) {
        val total = medLogs.size
        val taken = medLogs.count { it.status == "TAKEN" }
        val missed = medLogs.count { it.status == "MISSED" }
        val skipped = medLogs.count { it.status == "SKIPPED" }
        val lastTakenLog = medLogs.filter { it.status == "TAKEN" }.maxByOrNull { it.takenTime ?: 0L }
        val lastTakenString = if (lastTakenLog != null) {
            val datePart = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(lastTakenLog.takenTime ?: 0L))
            val timePart = com.dosevault.app.util.TimeUtils.formatTimestamp(context, lastTakenLog.takenTime ?: 0L, timeFormat)
            "$datePart at $timePart"
        } else "Never"

        val percent = if (total > 0) (taken * 100) / total else 100
        val daysRemaining = if (inv != null && med.inventoryEnabled && med.dosageAmount > 0) {
            val totalDoses = if (inv.stockType == "Vials") {
                inv.quantity / med.dosageAmount
            } else if (inv.stockType == "Doses") {
                inv.quantity
            } else {
                inv.quantity / med.dosageAmount
            }
            calculateDaysFromDoses(
                totalDoses = totalDoses,
                scheduleType = med.scheduleType,
                intervalHours = med.intervalHours,
                weeklyDaysCount = med.weeklyDays.split(",").filter { it.isNotBlank() }.size,
                customIntervalDays = med.customIntervalDays
            ).toInt()
        } else null

        AdherenceStats(percent, lastTakenString, missed, skipped, daysRemaining, total)
    }

    var selectedTab by remember { mutableStateOf(0) } // 0 = History Timeline, 1 = Stock / Inventory

    Scaffold(
        topBar = {
            @OptIn(ExperimentalMaterial3Api::class)
            TopAppBar(
                title = { Text(med.name, fontWeight = FontWeight.Bold, color = customTheme.text) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = customTheme.primary)
                    }
                },
                actions = {
                    IconButton(onClick = { navController.navigate("edit/${med.id}") }) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit", tint = customTheme.primary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = customTheme.background)
            )
        },
        containerColor = customTheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // General Info Card
            Card(
                colors = CardDefaults.cardColors(containerColor = customTheme.surface),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(customTheme.primary.copy(alpha = 0.15f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Info, contentDescription = "Info", tint = customTheme.primary, modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Prescription Specs",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = customTheme.text
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Type: ${med.type}", style = MaterialTheme.typography.bodyMedium, color = customTheme.text.copy(alpha = 0.7f))
                    Text("Dosage standard: ${med.dosageAmount} ${med.unit}", style = MaterialTheme.typography.bodyMedium, color = customTheme.text.copy(alpha = 0.7f))
                    Text("Frequency: ${med.scheduleType}", style = MaterialTheme.typography.bodyMedium, color = customTheme.text.copy(alpha = 0.7f))
                    Text(
                        text = "Notifications: ${if (med.notificationsEnabled) "🔔 Enabled at ${med.notificationTime}" else "🔕 Disabled"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (med.notificationsEnabled) customTheme.primary else customTheme.text.copy(alpha = 0.5f),
                        fontWeight = if (med.notificationsEnabled) FontWeight.Bold else FontWeight.Normal
                    )

                    if (med.cycleEnabled) {
                        val cycleStatus = com.dosevault.app.util.TimeUtils.getCycleStatus(med.cycleStartDate, med.cycleDurationValue, med.cycleDurationUnit)
                        val startStr = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(med.cycleStartDate ?: 0L))
                        Text(
                            text = "Cycle: ${med.cycleDurationValue} ${med.cycleDurationUnit} (Started $startStr)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = customTheme.text.copy(alpha = 0.7f)
                        )
                        if (cycleStatus != null) {
                            Text(
                                text = "Status: $cycleStatus",
                                style = MaterialTheme.typography.bodyMedium,
                                color = customTheme.secondary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    
                    med.missedDoseInstructions?.let {
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            color = customTheme.skipped.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(8.dp),
                            border = ButtonDefaults.outlinedButtonBorder
                        ) {
                            Column(modifier = Modifier.padding(10.dp).fillMaxWidth()) {
                                Text("Missed Dose Action:", style = MaterialTheme.typography.bodySmall, color = customTheme.skipped, fontWeight = FontWeight.Bold)
                                Text(it, style = MaterialTheme.typography.bodyMedium, color = customTheme.text)
                            }
                        }
                    }
                }
            }

            // Pill Reference Photos Card (Optional)
            if (med.pillFrontImagePath != null || med.pillBackImagePath != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = customTheme.surface),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(customTheme.primary.copy(alpha = 0.15f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.PhotoCamera, contentDescription = "Camera", tint = customTheme.primary, modifier = Modifier.size(20.dp))
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Pill Reference Photos",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = customTheme.text
                            )
                        }
                        
                        Spacer(modifier = Modifier.height(14.dp))
                        
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (med.pillFrontImagePath != null && java.io.File(med.pillFrontImagePath).exists()) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("Front", style = MaterialTheme.typography.labelMedium, color = customTheme.text, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    AsyncImage(
                                        model = java.io.File(med.pillFrontImagePath),
                                        contentDescription = "Pill Front",
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(115.dp)
                                            .clip(RoundedCornerShape(12.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                            }
                            
                            if (med.pillBackImagePath != null && java.io.File(med.pillBackImagePath).exists()) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("Back", style = MaterialTheme.typography.labelMedium, color = customTheme.text, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    AsyncImage(
                                        model = java.io.File(med.pillBackImagePath),
                                        contentDescription = "Pill Back",
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(115.dp)
                                            .clip(RoundedCornerShape(12.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Stat Cards Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .height(IntrinsicSize.Max), // Ensure row height matches the tallest child
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Card(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    colors = CardDefaults.cardColors(containerColor = customTheme.surface),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp).fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("Logs Saved", style = MaterialTheme.typography.bodySmall, color = customTheme.text.copy(alpha = 0.5f))
                        Text("${stats.totalCount}", style = MaterialTheme.typography.titleLarge, color = customTheme.primary, fontWeight = FontWeight.Black)
                        Text("tracked logs", style = MaterialTheme.typography.labelSmall, color = customTheme.text.copy(alpha = 0.4f))
                    }
                }

                Card(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    colors = CardDefaults.cardColors(containerColor = customTheme.surface),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp).fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("Last Consumption", style = MaterialTheme.typography.bodySmall, color = customTheme.text.copy(alpha = 0.5f))
                        Text(stats.lastTakenText, style = MaterialTheme.typography.bodySmall, color = customTheme.text, fontWeight = FontWeight.Bold, maxLines = 1, textAlign = TextAlign.Center)
                        Text("missed: ${stats.missedCount} / skipped: ${stats.skippedCount}", style = MaterialTheme.typography.labelSmall, color = customTheme.text.copy(alpha = 0.4f))
                    }
                }
            }

            // Tabs Selector
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = customTheme.background,
                contentColor = customTheme.primary,
                indicator = { tabPositions ->
                    TabRowDefaults.Indicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = customTheme.primary
                    )
                }
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("History Timeline", fontWeight = FontWeight.Bold, color = if (selectedTab == 0) customTheme.primary else customTheme.text.copy(alpha = 0.6f)) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Stock & Inventory", fontWeight = FontWeight.Bold, color = if (selectedTab == 1) customTheme.primary else customTheme.text.copy(alpha = 0.6f)) }
                )
            }

            // Tab Content
            when (selectedTab) {
                0 -> {
                    // History timeline tab
                    if (medLogs.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("No logged history for this medication.", color = customTheme.text.copy(alpha = 0.5f), style = MaterialTheme.typography.bodyMedium)
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                            contentPadding = PaddingValues(top = 12.dp, bottom = 40.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(medLogs) { log ->
                                val statusColor = when (log.status) {
                                    "TAKEN" -> customTheme.taken
                                    "MISSED" -> customTheme.missed
                                    "SKIPPED" -> customTheme.skipped
                                    else -> customTheme.text
                                }

                                Card(
                                    colors = CardDefaults.cardColors(containerColor = customTheme.surface.copy(alpha = 0.6f)),
                                    border = BorderStroke(1.dp, customTheme.text.copy(alpha = 0.05f)),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp).fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            val logDate = SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault()).format(Date(log.scheduledTime))
                                            val logTime = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(log.takenTime ?: log.scheduledTime))
                                            Text(logDate, style = MaterialTheme.typography.titleSmall, color = customTheme.text, fontWeight = FontWeight.Bold)
                                            val dosageInfo = if (log.actualDosage != null) " • Took ${log.actualDosage} ${med.unit}" else ""
                                            Text("Scheduled: $logTime$dosageInfo", style = MaterialTheme.typography.bodySmall, color = customTheme.text.copy(alpha = 0.5f))
                                        }

                                        Surface(
                                            color = statusColor.copy(alpha = 0.15f),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = log.status,
                                                color = statusColor,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // Stock and inventory tab
                    if (!med.inventoryEnabled) {
                        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.Inventory, contentDescription = "Empty", tint = customTheme.text.copy(alpha = 0.2f), modifier = Modifier.size(60.dp))
                                Spacer(modifier = Modifier.height(12.dp))
                                Text("Inventory Tracking is disabled for this medication.", color = customTheme.text.copy(alpha = 0.5f), textAlign = TextAlign.Center)
                                Spacer(modifier = Modifier.height(6.dp))
                                TextButton(onClick = { navController.navigate("edit/${med.id}") }) {
                                    Text("Enable Inventory Tracking in Settings", fontWeight = FontWeight.Bold, color = customTheme.primary)
                                }
                            }
                        }
                    } else if (inv != null) {
                        var stockInput by remember(inv) { mutableStateOf(inv.quantity.toString()) }
                        var thresholdInput by remember(inv) { mutableStateOf(inv.lowStockThreshold.toString()) }
                        val stockType = inv.stockType
                        val vialListState = remember(inv) {
                            mutableStateListOf<VialConfig>().apply {
                                addAll(VialConfigHelper.deserialize(inv.vialsJson))
                            }
                        }

                        LazyColumn(
                            modifier = Modifier.fillMaxSize().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            contentPadding = PaddingValues(bottom = 30.dp)
                        ) {
                            // Inventory status card
                            item {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = customTheme.surface),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
                                        Text("Current Stock Balance", style = MaterialTheme.typography.titleMedium, color = customTheme.text, fontWeight = FontWeight.Bold)
                                        Spacer(modifier = Modifier.height(8.dp))
                                        
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = if (stockType == "Vials") "${inv.quantity} mg" else "${inv.quantity} ${stockType}",
                                                style = MaterialTheme.typography.headlineLarge,
                                                color = if (inv.quantity <= inv.lowStockThreshold) customTheme.missed else customTheme.taken,
                                                fontWeight = FontWeight.Black
                                            )

                                            stats.daysRemaining?.let { days ->
                                                Surface(
                                                    color = (if (days <= 5) customTheme.missed else customTheme.secondary).copy(alpha = 0.15f),
                                                    shape = RoundedCornerShape(12.dp)
                                                ) {
                                                    Text(
                                                        text = "Est. $days days left",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = if (days <= 5) customTheme.missed else customTheme.secondary,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                                    )
                                                }
                                            }
                                        }

                                        if (stockType == "Vials") {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text(
                                                text = "Total physically remaining vials: ${inv.vialCount}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = customTheme.text.copy(alpha = 0.6f)
                                            )
                                        }
                                    }
                                }
                            }                            // Quick stock adjustment section
                            item {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = customTheme.surface.copy(alpha = 0.6f)),
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, customTheme.text.copy(alpha = 0.08f))
                                ) {
                                    Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
                                        Text(
                                            text = "Quick Stock Adjustment",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = customTheme.text
                                        )
                                        Text(
                                            text = "Easily adjust stock without re-typing remaining numbers.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = customTheme.text.copy(alpha = 0.5f)
                                        )
                                        Spacer(modifier = Modifier.height(12.dp))
                                        
                                        if (stockType == "Vials") {
                                            // Deductions
                                            Text("Deduction (Loss/Waste):", style = MaterialTheme.typography.bodySmall, color = customTheme.missed, fontWeight = FontWeight.Bold)
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                listOf(
                                                    "-1 Vial" to 1,
                                                    "-2 Vials" to 2
                                                ).forEach { (label, amt) ->
                                                    Button(
                                                        onClick = {
                                                            if (vialListState.isNotEmpty()) {
                                                                var remainingToDeduct = amt
                                                                for (i in vialListState.indices) {
                                                                    if (remainingToDeduct <= 0) break
                                                                    val config = vialListState[i]
                                                                    if (config.count > 0) {
                                                                        val deduction = minOf(config.count, remainingToDeduct)
                                                                        vialListState[i] = config.copy(count = config.count - deduction)
                                                                        remainingToDeduct -= deduction
                                                                    }
                                                                }
                                                                
                                                                val finalStock = vialListState.sumOf { it.mgPerVial * it.count }
                                                                val finalVialCount = vialListState.sumOf { it.count }
                                                                val finalVialsJson = VialConfigHelper.serialize(vialListState)
                                                                
                                                                viewModel.updateMedicationInventory(
                                                                    medicationId = med.id,
                                                                    stock = finalStock,
                                                                    lowThreshold = inv.lowStockThreshold,
                                                                    isVial = true,
                                                                    vialsCount = finalVialCount,
                                                                    stockType = "Vials",
                                                                    vialsJson = finalVialsJson
                                                                )
                                                                android.widget.Toast.makeText(context, "Deducted $amt vial(s) from stock!", android.widget.Toast.LENGTH_SHORT).show()
                                                            } else {
                                                                android.widget.Toast.makeText(context, "No vials configured to deduct!", android.widget.Toast.LENGTH_SHORT).show()
                                                            }
                                                        },
                                                        colors = ButtonDefaults.buttonColors(containerColor = customTheme.missed.copy(alpha = 0.1f), contentColor = customTheme.missed),
                                                        shape = RoundedCornerShape(10.dp),
                                                        modifier = Modifier.weight(1f).height(40.dp)
                                                    ) {
                                                        Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(10.dp))

                                            // Additions
                                            Text("Addition (Refill/Add):", style = MaterialTheme.typography.bodySmall, color = customTheme.taken, fontWeight = FontWeight.Bold)
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                listOf(
                                                    "+1 Vial" to 1,
                                                    "+2 Vials" to 2
                                                ).forEach { (label, amt) ->
                                                    Button(
                                                        onClick = {
                                                            if (vialListState.isNotEmpty()) {
                                                                vialListState[0] = vialListState[0].copy(count = vialListState[0].count + amt)
                                                            } else {
                                                                vialListState.add(VialConfig(mgPerVial = 10.0, count = amt))
                                                            }
                                                            val finalStock = vialListState.sumOf { it.mgPerVial * it.count }
                                                            val finalVialCount = vialListState.sumOf { it.count }
                                                            val finalVialsJson = VialConfigHelper.serialize(vialListState)
                                                            
                                                            viewModel.updateMedicationInventory(
                                                                medicationId = med.id,
                                                                stock = finalStock,
                                                                lowThreshold = inv.lowStockThreshold,
                                                                isVial = true,
                                                                vialsCount = finalVialCount,
                                                                stockType = "Vials",
                                                                vialsJson = finalVialsJson
                                                            )
                                                            android.widget.Toast.makeText(context, "Added $amt vial(s) to stock!", android.widget.Toast.LENGTH_SHORT).show()
                                                        },
                                                        colors = ButtonDefaults.buttonColors(containerColor = customTheme.taken.copy(alpha = 0.1f), contentColor = customTheme.taken),
                                                        shape = RoundedCornerShape(10.dp),
                                                        modifier = Modifier.weight(1f).height(40.dp)
                                                    ) {
                                                        Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }
                                        } else {
                                            val unitSingular = if (stockType == "Doses") "Dose" else "Pill"
                                            val unitPlural = if (stockType == "Doses") "Doses" else "Pills"
                                            
                                            // Deductions
                                            Text("Deduction (Loss/Waste):", style = MaterialTheme.typography.bodySmall, color = customTheme.missed, fontWeight = FontWeight.Bold)
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                listOf(
                                                    "-1 $unitSingular" to 1.0,
                                                    "-2 $unitPlural" to 2.0,
                                                    "-5 $unitPlural" to 5.0,
                                                    "-10 $unitPlural" to 10.0
                                                 ).forEach { (label, amt) ->
                                                    Button(
                                                        onClick = {
                                                            val currentQty = stockInput.toDoubleOrNull() ?: inv.quantity
                                                            val newQty = (currentQty - amt).coerceAtLeast(0.0)
                                                            stockInput = newQty.toString()
                                                            viewModel.updateMedicationInventory(
                                                                medicationId = med.id,
                                                                stock = newQty,
                                                                lowThreshold = inv.lowStockThreshold,
                                                                isVial = false,
                                                                vialsCount = 1,
                                                                stockType = stockType,
                                                                vialsJson = null
                                                            )
                                                            android.widget.Toast.makeText(context, "Deducted $amt $stockType from stock!", android.widget.Toast.LENGTH_SHORT).show()
                                                        },
                                                        colors = ButtonDefaults.buttonColors(containerColor = customTheme.missed.copy(alpha = 0.1f), contentColor = customTheme.missed),
                                                        shape = RoundedCornerShape(10.dp),
                                                        modifier = Modifier.weight(1f).height(40.dp),
                                                        contentPadding = PaddingValues(0.dp)
                                                    ) {
                                                        Text(label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(10.dp))

                                            // Additions
                                            Text("Addition (Refill/Add):", style = MaterialTheme.typography.bodySmall, color = customTheme.taken, fontWeight = FontWeight.Bold)
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                listOf(
                                                    "+1 $unitSingular" to 1.0,
                                                    "+2 $unitPlural" to 2.0,
                                                    "+5 $unitPlural" to 5.0,
                                                    "+10 $unitPlural" to 10.0
                                                 ).forEach { (label, amt) ->
                                                    Button(
                                                        onClick = {
                                                            val currentQty = stockInput.toDoubleOrNull() ?: inv.quantity
                                                            val newQty = currentQty + amt
                                                            stockInput = newQty.toString()
                                                            viewModel.updateMedicationInventory(
                                                                medicationId = med.id,
                                                                stock = newQty,
                                                                lowThreshold = inv.lowStockThreshold,
                                                                isVial = false,
                                                                vialsCount = 1,
                                                                stockType = stockType,
                                                                vialsJson = null
                                                            )
                                                            android.widget.Toast.makeText(context, "Added $amt $stockType to stock!", android.widget.Toast.LENGTH_SHORT).show()
                                                        },
                                                        colors = ButtonDefaults.buttonColors(containerColor = customTheme.taken.copy(alpha = 0.1f), contentColor = customTheme.taken),
                                                        shape = RoundedCornerShape(10.dp),
                                                        modifier = Modifier.weight(1f).height(40.dp),
                                                        contentPadding = PaddingValues(0.dp)
                                                    ) {
                                                        Text(label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Dynamic adjustment values
                            item {
                                Text("Refill & Adjustment", style = MaterialTheme.typography.titleMedium, color = customTheme.text, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(6.dp))

                                if (stockType != "Vials") {
                                    OutlinedTextField(
                                        value = stockInput,
                                        onValueChange = { stockInput = it },
                                        label = { Text("Remaining Stock (${stockType})") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = customTheme.text, unfocusedTextColor = customTheme.text)
                                    )

                                    Spacer(modifier = Modifier.height(10.dp))
                                    OutlinedTextField(
                                        value = thresholdInput,
                                        onValueChange = { thresholdInput = it },
                                        label = { Text("Low Stock Alert Level") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = customTheme.text, unfocusedTextColor = customTheme.text)
                                    )
                                } else {
                                    // Vials inline adjustment
                                    Text(
                                        text = "Vial inventory counts:",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = customTheme.text.copy(alpha = 0.6f)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))

                                    vialListState.forEachIndexed { idx, config ->
                                        Card(
                                            colors = CardDefaults.cardColors(containerColor = customTheme.surface.copy(alpha = 0.5f)),
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, customTheme.text.copy(alpha = 0.08f)),
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(8.dp).fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                var mgStr by remember(config) { mutableStateOf(config.mgPerVial.toString()) }
                                                var countStr by remember(config) { mutableStateOf(config.count.toString()) }

                                                OutlinedTextField(
                                                    value = mgStr,
                                                    onValueChange = { newValue ->
                                                        mgStr = newValue
                                                        val doubleVal = newValue.toDoubleOrNull() ?: 0.0
                                                        if (idx < vialListState.size) {
                                                            vialListState[idx] = vialListState[idx].copy(mgPerVial = doubleVal)
                                                        }
                                                    },
                                                    label = { Text("mg per vial") },
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                    modifier = Modifier.weight(1.5f),
                                                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = customTheme.text, unfocusedTextColor = customTheme.text)
                                                )

                                                OutlinedTextField(
                                                    value = countStr,
                                                    onValueChange = { newValue ->
                                                        countStr = newValue
                                                        val intVal = newValue.toIntOrNull() ?: 1
                                                        if (idx < vialListState.size) {
                                                            vialListState[idx] = vialListState[idx].copy(count = intVal)
                                                        }
                                                    },
                                                    label = { Text("vials left") },
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                    modifier = Modifier.weight(1f),
                                                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = customTheme.text, unfocusedTextColor = customTheme.text)
                                                )

                                                if (vialListState.size > 1) {
                                                    IconButton(onClick = { vialListState.removeAt(idx) }) {
                                                        Icon(Icons.Default.RemoveCircleOutline, contentDescription = "Remove Vial", tint = customTheme.missed)
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(4.dp))
                                    OutlinedButton(
                                        onClick = { vialListState.add(VialConfig(10.0, 1)) },
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = customTheme.secondary),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.AddCircleOutline, contentDescription = "Add Vial", modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Add Another Vial Size", fontWeight = FontWeight.Bold)
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))
                                    OutlinedTextField(
                                        value = thresholdInput,
                                        onValueChange = { thresholdInput = it },
                                        label = { Text("Low Stock Alert Level (mg)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = customTheme.text, unfocusedTextColor = customTheme.text)
                                    )
                                }

                                Spacer(modifier = Modifier.height(14.dp))
                                Button(
                                    onClick = {
                                        val finalStock = if (stockType == "Vials") {
                                            vialListState.sumOf { it.mgPerVial * it.count }
                                        } else {
                                            stockInput.toDoubleOrNull() ?: inv.quantity
                                        }
                                        val finalThreshold = thresholdInput.toDoubleOrNull() ?: inv.lowStockThreshold
                                        val finalVialCount = if (stockType == "Vials") {
                                            vialListState.sumOf { it.count }
                                        } else {
                                            1
                                        }
                                        val finalVialsJson = if (stockType == "Vials") {
                                            VialConfigHelper.serialize(vialListState)
                                        } else {
                                            null
                                        }

                                        viewModel.updateMedicationInventory(
                                            medicationId = med.id,
                                            stock = finalStock,
                                            lowThreshold = finalThreshold,
                                            isVial = stockType == "Vials",
                                            vialsCount = finalVialCount,
                                            stockType = stockType,
                                            vialsJson = finalVialsJson
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = customTheme.secondary, contentColor = Color.White),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = "Update")
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Apply stock adjustment", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

data class AdherenceStats(
    val percent: Int,
    val lastTakenText: String,
    val missedCount: Int,
    val skippedCount: Int,
    val daysRemaining: Int?,
    val totalCount: Int
)

fun saveUriToFile(context: Context, uri: Uri, filename: String): String? {
    return try {
        val file = java.io.File(context.filesDir, filename)
        context.contentResolver.openInputStream(uri)?.use { input ->
            file.outputStream().use { output ->
                input.copyTo(output)
            }
        }
        file.absolutePath
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}

fun saveBitmapToFile(context: Context, bitmap: Bitmap, filename: String): String? {
    return try {
        val file = java.io.File(context.filesDir, filename)
        file.outputStream().use { output ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, output)
        }
        file.absolutePath
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}

fun parseExtractedText(text: String): MedicationViewModel.ScannedLabelResult {
    val ignoreList = listOf(
        "pharmacy", "rx#", "doctor", "dr.", "address", "phone", "tel:", "store", "date",
        "walmart", "cvs", "walgreens", "rite aid", "kroger", "publix", "safeway", "costco", "target", "sam's club"
    )

    val rawLines = text.lines().map { it.trim() }.filter { it.isNotBlank() }
    val filteredLines = rawLines.filter { line ->
        val lower = line.lowercase()
        ignoreList.none { lower.contains(it) }
    }

    val fullText = filteredLines.joinToString(" ")
    
    // 1. Detect Dosage first as the anchor
    val dosageRegex = "(\\d+\\.?\\d*)\\s*(mg|mcg|mL|IU|units|g|kg)".toRegex(RegexOption.IGNORE_CASE)
    val dosageMatch = dosageRegex.find(fullText)
    val dosage = dosageMatch?.groupValues?.get(1)?.toDoubleOrNull() ?: 1.0
    val unit = dosageMatch?.groupValues?.get(2)?.lowercase() ?: "mg"

    // 2. Infer Name based on dosage proximity
    var detectedName = "Unknown Med"
    dosageMatch?.let { match ->
        val matchIndex = fullText.indexOf(match.value)
        val textBefore = fullText.substring(0, matchIndex).trim()
        val textAfter = fullText.substring(matchIndex + match.value.length).trim()

        // Look for the last word before the dosage
        val beforeWords = textBefore.split(" ").filter { it.length > 2 }
        val potentialName = beforeWords.lastOrNull() ?: textAfter.split(" ").firstOrNull()

        potentialName?.let { pName ->
            val cleanPName = pName.filter { it.isLetter() }
            val localMatch = com.dosevault.app.util.DrugListHelper.findClosestMatch(cleanPName)
            detectedName = localMatch ?: cleanPName
        }
    }

    // 3. Detect Frequency (Daily, Twice Daily, etc.)
    var schedule = "DAILY"
    val freqLower = fullText.lowercase()
    when {
        freqLower.contains("twice daily") || freqLower.contains("bid") || freqLower.contains("2 times") -> {
            schedule = "DAILY"
        }
        freqLower.contains("thrice daily") || freqLower.contains("tid") || freqLower.contains("3 times") -> {
            schedule = "DAILY"
        }
        freqLower.contains("weekly") -> schedule = "WEEKLY"
        freqLower.contains("as needed") || freqLower.contains("prn") -> schedule = "PRN"
    }

    // 4. Quantity
    val qtyRegex = "(?:qty|quantity|count|amount|total):?\\s*(\\d+\\.?\\d*)".toRegex(RegexOption.IGNORE_CASE)
    val tabletRegex = "(\\d+)\\s*(tablet|pill|capsule|softgel)".toRegex(RegexOption.IGNORE_CASE)
    val qtyMatch = qtyRegex.find(fullText) ?: tabletRegex.find(fullText)
    val qty = qtyMatch?.groupValues?.get(1)?.toDoubleOrNull() ?: 30.0

    return MedicationViewModel.ScannedLabelResult(
        name = detectedName,
        dosageAmount = dosage,
        unit = unit,
        scheduleType = schedule,
        instructions = fullText.take(150),
        totalQuantity = qty
    )
}

@androidx.camera.core.ExperimentalGetImage
@Composable
fun LiveLabelScanner(
    onDismiss: () -> Unit,
    onScanComplete: (String) -> Unit
) {
    val context = LocalContext.current
    val customTheme = LocalCustomTheme.current
    val lifecycleOwner = LocalLifecycleOwner.current
    
    val collectedTextLines = remember { mutableStateListOf<String>() }
    val recognizer = remember { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    var isScanning by remember { mutableStateOf(false) }

    val infiniteTransition = rememberInfiniteTransition()
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(3000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        )
    )

    Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.9f))) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .fillMaxHeight(0.6f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black)
            ) {
                if (isScanning) {
                    AndroidView(
                        factory = { ctx ->
                            val previewView = PreviewView(ctx)
                            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                            
                            cameraProviderFuture.addListener({
                                val cameraProvider = cameraProviderFuture.get()
                                val preview = Preview.Builder().build().also {
                                    it.setSurfaceProvider(previewView.surfaceProvider)
                                }
                                
                                val imageAnalysis = ImageAnalysis.Builder()
                                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                    .build()
                                
                                imageAnalysis.setAnalyzer(cameraExecutor) { imageProxy ->
                                    val mediaImage = imageProxy.image
                                    if (mediaImage != null) {
                                        val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
                                        recognizer.process(image)
                                            .addOnSuccessListener { visionText ->
                                                visionText.textBlocks.forEach { block ->
                                                    block.lines.forEach { line ->
                                                        val text = line.text.trim()
                                                        if (text.length > 3 && !collectedTextLines.contains(text)) {
                                                            collectedTextLines.add(text)
                                                        }
                                                    }
                                                }
                                            }
                                            .addOnCompleteListener {
                                                imageProxy.close()
                                            }
                                    } else {
                                        imageProxy.close()
                                    }
                                }
                                
                                try {
                                    cameraProvider.unbindAll()
                                    cameraProvider.bindToLifecycle(
                                        lifecycleOwner,
                                        CameraSelector.DEFAULT_BACK_CAMERA,
                                        preview,
                                        imageAnalysis
                                    )
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                }
                            }, ContextCompat.getMainExecutor(ctx))
                            
                            previewView
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Button(
                            onClick = { isScanning = true },
                            colors = ButtonDefaults.buttonColors(containerColor = customTheme.primary)
                        ) {
                            Icon(Icons.Default.PlayArrow, null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Start Scanner", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // UI Overlay Text and Progress
            Column(
                modifier = Modifier.fillMaxWidth(0.9f).padding(horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isScanning) {
                                    Icon(
                                        Icons.Default.RotateRight,
                                        contentDescription = null,
                                        tint = Color.Cyan,
                                        modifier = Modifier.size(24.dp).graphicsLayer(rotationZ = rotation)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                }
                                Text(
                                    text = if (isScanning) "Rotate the bottle slowly to scan the full label" else "Position your camera and press Start",
                                    color = Color.White,
                                    textAlign = TextAlign.Center,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                
                if (collectedTextLines.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        color = Color.Black.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.heightIn(max = 120.dp).fillMaxWidth()
                    ) {
                        LazyColumn(modifier = Modifier.padding(8.dp)) {
                            items(collectedTextLines.toList()) { line ->
                                Text(line, color = Color.Green.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(0.9f).padding(bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        onScanComplete(collectedTextLines.joinToString("\n"))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = customTheme.primary),
                    enabled = collectedTextLines.isNotEmpty(),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Done")
                }
            }
        }
    }
}

@Composable
fun MiscStockEntryDialog(
    onDismiss: () -> Unit,
    onSave: (String, Int, Int) -> Unit
) {
    val customTheme = LocalCustomTheme.current
    var itemName by remember { mutableStateOf("") }
    var quantityStr by remember { mutableStateOf("") }
    var thresholdStr by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Miscellaneous Stock Entry", color = customTheme.text, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = itemName,
                    onValueChange = { itemName = it },
                    label = { Text("Item Name (e.g. Alcohol Pads)") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = customTheme.text,
                        unfocusedTextColor = customTheme.text,
                        focusedBorderColor = customTheme.primary,
                        unfocusedBorderColor = customTheme.text.copy(alpha = 0.5f)
                    )
                )
                OutlinedTextField(
                    value = quantityStr,
                    onValueChange = { quantityStr = it },
                    label = { Text("Current Stock Number") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = customTheme.text,
                        unfocusedTextColor = customTheme.text,
                        focusedBorderColor = customTheme.primary,
                        unfocusedBorderColor = customTheme.text.copy(alpha = 0.5f)
                    )
                )
                OutlinedTextField(
                    value = thresholdStr,
                    onValueChange = { thresholdStr = it },
                    label = { Text("Stock Alert Threshold") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = customTheme.text,
                        unfocusedTextColor = customTheme.text,
                        focusedBorderColor = customTheme.primary,
                        unfocusedBorderColor = customTheme.text.copy(alpha = 0.5f)
                    )
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val q = quantityStr.toIntOrNull() ?: 0
                    val t = thresholdStr.toIntOrNull() ?: 0
                    if (itemName.isNotBlank()) {
                        onSave(itemName, q, t)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = customTheme.primary)
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = customTheme.primary)
            }
        },
        containerColor = customTheme.surface
    )
}


@Composable
fun PillPhotoSelector(
    label: String,
    imagePath: String?,
    onPhotoCaptured: (Bitmap) -> Unit,
    onPhotoPicked: (Uri) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val customTheme = LocalCustomTheme.current
    val context = LocalContext.current
    var showOptionsDialog by remember { mutableStateOf(false) }
    
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            onPhotoCaptured(bitmap)
        }
    }
    
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            onPhotoPicked(uri)
        }
    }
    
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            cameraLauncher.launch(null)
        } else {
            Toast.makeText(context, "Camera permission needed to take photos", Toast.LENGTH_SHORT).show()
        }
    }
    
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = customTheme.text,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
                .background(customTheme.background.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                .border(
                    width = 1.dp,
                    color = customTheme.text.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(12.dp)
                )
                .clickable { showOptionsDialog = true },
            contentAlignment = Alignment.Center
        ) {
            if (imagePath != null && java.io.File(imagePath).exists()) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AsyncImage(
                        model = java.io.File(imagePath),
                        contentDescription = label,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop
                    )
                    
                    // Clear button overlay
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .size(24.dp)
                            .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                            .clickable { onClear() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Clear",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AddAPhoto,
                        contentDescription = "Add",
                        tint = customTheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Add Photo",
                        style = MaterialTheme.typography.bodySmall,
                        color = customTheme.text.copy(alpha = 0.6f)
                    )
                }
            }
        }
    }
    
    // Simple AlertDialog for choosing Camera vs Gallery
    if (showOptionsDialog) {
        AlertDialog(
            onDismissRequest = { showOptionsDialog = false },
            title = { Text("Choose option for $label", color = customTheme.text, fontWeight = FontWeight.Bold) },
            text = { Text("Would you like to take a photo using the camera or select an existing one?", color = customTheme.text.copy(alpha = 0.7f)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showOptionsDialog = false
                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                            cameraLauncher.launch(null)
                        } else {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    }
                ) {
                    Text("Camera", color = customTheme.primary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showOptionsDialog = false
                        galleryLauncher.launch("image/*")
                    }
                ) {
                    Text("Gallery / Files", color = customTheme.primary)
                }
            },
            containerColor = customTheme.surface,
            titleContentColor = customTheme.text,
            textContentColor = customTheme.text
        )
    }
}
