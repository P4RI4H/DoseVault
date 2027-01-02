package com.dosevault.app.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.*
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.dosevault.app.data.local.DoseLog
import com.dosevault.app.data.local.Medication
import com.dosevault.app.ui.theme.LocalCustomTheme
import com.dosevault.app.viewmodel.MedicationViewModel
import java.text.SimpleDateFormat
import java.util.*
import com.dosevault.app.ui.ActionButton
import com.dosevault.app.ui.StatusLegendItem

@OptIn(ExperimentalAnimationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    navController: NavController,
    viewModel: MedicationViewModel
) {
    val medications by viewModel.medications.collectAsState()
    val allLogs by viewModel.allDoseLogs.collectAsState()
    val inventories by viewModel.inventories.collectAsState()
    val timeFormat by viewModel.timeFormat.collectAsState()
    val customTheme = LocalCustomTheme.current
    val context = LocalContext.current

    var selectedMedForNote by remember { mutableStateOf<Pair<Medication, Int>?>(null) }
    var noteStatus by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }
    var dosageText by remember { mutableStateOf("") }

    LaunchedEffect(selectedMedForNote) {
        selectedMedForNote?.let {
            dosageText = it.first.dosageAmount.toString()
        }
    }

    // Set today bounds
    val calendar = Calendar.getInstance()
    calendar.set(Calendar.HOUR_OF_DAY, 0)
    calendar.set(Calendar.MINUTE, 0)
    calendar.set(Calendar.SECOND, 0)
    calendar.set(Calendar.MILLISECOND, 0)
    val startOfToday = calendar.timeInMillis

    calendar.set(Calendar.HOUR_OF_DAY, 23)
    calendar.set(Calendar.MINUTE, 59)
    calendar.set(Calendar.SECOND, 59)
    val endOfToday = calendar.timeInMillis

    // Today's Day-of-week name (e.g. "Monday")
    val todayDayOfWeekName = SimpleDateFormat("EEEE", Locale.US).format(Date())

    // Filter medications that are active today (excluding PRN!)
    val todayMeds = remember(medications, todayDayOfWeekName) {
        medications.filter { med ->
            if (med.scheduleType == "PRN") return@filter false
            when (med.scheduleType) {
                "DAILY" -> true
                "HOURS" -> true
                "WEEKLY" -> {
                    med.weeklyDays.split(",").any { it.trim().equals(todayDayOfWeekName, ignoreCase = true) }
                }
                "INTERVAL" -> {
                    // Simulating valid interval
                    true
                }
                else -> true
            }
        }
    }

    val prnMeds = remember(medications) {
        medications.filter { it.scheduleType == "PRN" }
    }

    val showUpcomingCycles by viewModel.showUpcomingCycles.collectAsState()

    val upcomingCycleMeds = remember(medications, allLogs, showUpcomingCycles) {
        if (!showUpcomingCycles) return@remember emptyList()
        val now = System.currentTimeMillis()
        medications.filter { med ->
            if (!med.cycleEnabled) return@filter false
            val cycles = com.dosevault.app.util.TimeUtils.calculateMedicationCycles(med, allLogs)
            // Check if currently inside any active cycle's window (on part)
            val isInActiveCycle = cycles.any { cycle ->
                cycle.actualStartDate != null && cycle.activeEndDate != null && now in cycle.actualStartDate..cycle.activeEndDate
            }
            // Only show upcoming cycles when NOT in active cycle (on the off part), and there is an upcoming/suggested cycle
            val hasUpcoming = cycles.any { it.actualStartDate == null }
            !isInActiveCycle && hasUpcoming
        }
    }

    val activeTodayMeds = remember(todayMeds, upcomingCycleMeds) {
        val upcomingIds = upcomingCycleMeds.map { it.id }.toSet()
        todayMeds.filter { it.id !in upcomingIds }
    }

    val localTodayMeds = remember(activeTodayMeds) {
        mutableStateListOf<Medication>().apply {
            addAll(activeTodayMeds)
        }
    }

    val miscStock by viewModel.miscStock.collectAsState()
    var draggedIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffsetY by remember { mutableStateOf(0f) }

    val localPrnMeds = remember(prnMeds) {
        mutableStateListOf<Medication>().apply {
            addAll(prnMeds)
        }
    }

    // Filter logs created today
    val todayLogs = remember(allLogs, startOfToday, endOfToday) {
        allLogs.filter { log ->
            log.scheduledTime in startOfToday..endOfToday || 
            (log.takenTime != null && log.takenTime in startOfToday..endOfToday)
        }
    }

    if (selectedMedForNote != null) {
        AlertDialog(
            onDismissRequest = { selectedMedForNote = null },
            title = { Text("Log Dose: ${selectedMedForNote!!.first.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = dosageText,
                            onValueChange = { dosageText = it },
                            label = { Text("Dosage Taken") },
                            modifier = Modifier.weight(1f),
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(selectedMedForNote!!.first.unit, color = customTheme.text, fontWeight = FontWeight.Bold)
                    }

                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text("Notes (e.g., Stomach upset)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val med = selectedMedForNote!!.first
                    viewModel.logDose(
                        medicationId = med.id,
                        scheduledTime = System.currentTimeMillis(),
                        status = noteStatus,
                        doseNumber = selectedMedForNote!!.second,
                        notes = noteText.ifBlank { null },
                        actualDosage = dosageText.toDoubleOrNull()
                    )
                    if (med.calendarSyncEnabled && noteStatus == "TAKEN") {
                        viewModel.syncMedicationDoseToCalendar(
                            context = context,
                            medicationName = med.name,
                            dueTimeInMillis = System.currentTimeMillis()
                        )
                    }
                    selectedMedForNote = null
                    noteText = ""
                }) {
                    Text("Save & Log")
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedMedForNote = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(customTheme.background)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 80.dp)
    ) {
        item {
            // Header Card
            Card(
                colors = CardDefaults.cardColors(containerColor = customTheme.surface),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .padding(20.dp)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Welcome to DoseVault",
                            style = MaterialTheme.typography.titleMedium,
                            color = customTheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        val formattedDate = SimpleDateFormat("EEEE, MMMM dd", Locale.getDefault()).format(Date())
                        Text(
                            text = formattedDate,
                            style = MaterialTheme.typography.headlineSmall,
                            color = customTheme.text,
                            fontWeight = FontWeight.Black
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .background(customTheme.primary.copy(alpha = 0.15f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.MedicalServices,
                            contentDescription = "Medical",
                            tint = customTheme.primary
                        )
                    }
                }
            }
        }

        if (upcomingCycleMeds.isNotEmpty()) {
            item {
                Column(modifier = Modifier.padding(top = 16.dp, bottom = 4.dp)) {
                    Text(
                        text = "Upcoming Cycles",
                        style = MaterialTheme.typography.titleLarge,
                        color = customTheme.text,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            items(upcomingCycleMeds, key = { "upcoming_${it.id}" }) { med ->
                val cycles = com.dosevault.app.util.TimeUtils.calculateMedicationCycles(med, allLogs)
                val upcoming = cycles.firstOrNull { it.actualStartDate == null }
                val medColor = try { Color(android.graphics.Color.parseColor(med.color)) } catch(e:Exception){ customTheme.primary }

                Card(
                    colors = CardDefaults.cardColors(containerColor = customTheme.surface),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    border = BorderStroke(1.dp, medColor.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .background(medColor, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = med.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = customTheme.text,
                                fontWeight = FontWeight.Bold
                            )
                            if (upcoming != null) {
                                val dateStr = SimpleDateFormat("MMMM dd, yyyy", Locale.getDefault()).format(Date(upcoming.suggestedStartDate))
                                Text(
                                    text = "Cycle ${upcoming.cycleNumber} - Suggested start date: $dateStr",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = customTheme.secondary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        IconButton(onClick = { navController.navigate("detail/${med.id}") }) {
                            Icon(Icons.Default.ChevronRight, null, tint = customTheme.text.copy(alpha = 0.5f))
                        }
                    }
                }
            }
        }

        // Checklist of dues
        item {
            Column(modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)) {
                Text(
                    text = "Today's Schedule",
                    style = MaterialTheme.typography.titleLarge,
                    color = customTheme.text,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (todayMeds.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = customTheme.surface),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .padding(24.dp)
                            .fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Empty",
                            tint = customTheme.secondary,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No medications scheduled for today!",
                            style = MaterialTheme.typography.titleMedium,
                            color = customTheme.text,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap the Medications tab at the bottom to register some.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = customTheme.text.copy(alpha = 0.6f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(localTodayMeds, key = { it.id }) { med ->
                // Filter today's logs for this specific med
                val logsForMedToday = todayLogs.filter { it.medicationId == med.id }
                val inv = inventories.find { it.medicationId == med.id }
                val inventoryLow = inv != null && med.inventoryEnabled && inv.quantity <= inv.lowStockThreshold

                val index = localTodayMeds.indexOf(med)
                val isDragging = draggedIndex == index
                val cardOffset = if (isDragging) dragOffsetY.toInt() else 0

                Card(
                    colors = CardDefaults.cardColors(containerColor = customTheme.surface),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .pointerInput(med.id) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { offset ->
                                    draggedIndex = localTodayMeds.indexOf(med)
                                    dragOffsetY = 0f
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    dragOffsetY += dragAmount.y * 0.4f
                                    
                                    val currentIndex = draggedIndex
                                    if (currentIndex != null && currentIndex >= 0 && currentIndex < localTodayMeds.size) {
                                        if (dragOffsetY > 150f && currentIndex < localTodayMeds.lastIndex) {
                                            val temp = localTodayMeds[currentIndex]
                                            localTodayMeds[currentIndex] = localTodayMeds[currentIndex + 1]
                                            localTodayMeds[currentIndex + 1] = temp
                                            draggedIndex = currentIndex + 1
                                            dragOffsetY = 0f
                                        } else if (dragOffsetY < -150f && currentIndex > 0) {
                                            val temp = localTodayMeds[currentIndex]
                                            localTodayMeds[currentIndex] = localTodayMeds[currentIndex - 1]
                                            localTodayMeds[currentIndex - 1] = temp
                                            draggedIndex = currentIndex - 1
                                            dragOffsetY = 0f
                                        }
                                    }
                                },
                                onDragEnd = {
                                    draggedIndex = null
                                    dragOffsetY = 0f
                                    viewModel.updateMedicationsOrder(localTodayMeds)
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
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(Color(android.graphics.Color.parseColor(med.color)).copy(alpha = 0.12f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = when (med.type) {
                                        "Peptide" -> Icons.Default.Science
                                        "Prescription" -> Icons.Default.ReceiptLong
                                        "OTC" -> Icons.Default.LocalPharmacy
                                        else -> Icons.Default.Vaccines
                                    },
                                    contentDescription = "Type",
                                    tint = Color(android.graphics.Color.parseColor(med.color))
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = med.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = customTheme.text,
                                    fontWeight = FontWeight.Bold
                                )
                                val freqText = when(med.scheduleType) {
                                    "DAILY" -> "${med.frequencyTimes}x Daily"
                                    "WEEKLY" -> "Weekly (${med.weeklyDays})"
                                    "INTERVAL" -> "Every ${med.customIntervalDays} days"
                                    "HOURS" -> "Every ${med.intervalHours} hours"
                                    "PRN" -> "As Needed"
                                    else -> "${med.frequencyTimes}x Daily"
                                }
                                Text(
                                    text = "${med.dosageAmount} ${med.unit} • $freqText",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = customTheme.text.copy(alpha = 0.6f)
                                )
                            }
                        }

                        if (inventoryLow && inv != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                color = customTheme.missed.copy(alpha = 0.1f),
                                border = BorderStroke(1.dp, customTheme.missed.copy(alpha = 0.2f)),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Warning, "Alert", tint = customTheme.missed, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Low Stock: ${inv.quantity} ${inv.unit} left!", style = MaterialTheme.typography.bodySmall, color = customTheme.missed, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        if (med.cycleEnabled) {
                            val cycles = com.dosevault.app.util.TimeUtils.calculateMedicationCycles(med, allLogs)
                            val upcomingCycle = cycles.firstOrNull { it.actualStartDate == null }
                            val cycleStatus = com.dosevault.app.util.TimeUtils.getCycleStatus(med.cycleStartDate, med.cycleDurationValue, med.cycleDurationUnit)
                            
                            val displayMsg = if (upcomingCycle != null) {
                                val dateStr = SimpleDateFormat("MMMM dd, yyyy", Locale.getDefault()).format(Date(upcomingCycle.suggestedStartDate))
                                "Cycle ${upcomingCycle.cycleNumber} - Suggested start date of $dateStr"
                            } else if (cycleStatus == "Last Week" || cycleStatus == "Last Dose" || cycleStatus == "Cycle Completed") {
                                if (cycleStatus == "Last Dose") "Final Day of Cycle! 🏁" else "Cycle Status: $cycleStatus"
                            } else null

                            if (displayMsg != null) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Surface(
                                    color = customTheme.secondary.copy(alpha = 0.1f),
                                    border = BorderStroke(1.dp, customTheme.secondary.copy(alpha = 0.2f)),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.Info, "Cycle", tint = customTheme.secondary, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = displayMsg,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = customTheme.secondary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Divider(color = customTheme.text.copy(alpha = 0.1f))
                        Spacer(modifier = Modifier.height(8.dp))

                        // Show each dose instance
                        val reminders = try {
                            com.google.gson.Gson().fromJson<List<com.dosevault.app.data.local.DoseReminder>>(
                                med.notificationTimesJson,
                                object : com.google.gson.reflect.TypeToken<List<com.dosevault.app.data.local.DoseReminder>>() {}.type
                            )
                        } catch (e: Exception) {
                            emptyList<com.dosevault.app.data.local.DoseReminder>()
                        }

                        val dosesToShow = if (med.scheduleType == "WEEKLY") {
                            val selectedDays = med.weeklyDays.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                            val dayIndex = selectedDays.indexOfFirst { it.equals(todayDayOfWeekName, ignoreCase = true) }
                            if (dayIndex != -1) {
                                val dosesPerDay = med.frequencyTimes / selectedDays.size
                                val remainder = med.frequencyTimes % selectedDays.size
                                
                                // Simple distribution: first 'remainder' days get 'dosesPerDay + 1' doses
                                val startDose = dayIndex * dosesPerDay + minOf(dayIndex, remainder) + 1
                                val numDosesToday = dosesPerDay + if (dayIndex < remainder) 1 else 0
                                (startDose until startDose + numDosesToday).toList()
                            } else {
                                emptyList()
                            }
                        } else {
                            (1..med.frequencyTimes).toList()
                        }

                        for (i in dosesToShow) {
                            val logForThisDose = logsForMedToday.find { it.doseNumber == i }
                            val reminderTime = reminders.getOrNull(i-1)?.time ?: ""
                            val displayTime = if (reminderTime.isNotEmpty()) {
                                com.dosevault.app.util.TimeUtils.formatTime(context, reminderTime, timeFormat)
                            } else ""
                            
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Dose $i${if (displayTime.isNotEmpty()) " ($displayTime)" else ""}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = customTheme.text.copy(alpha = 0.7f),
                                    modifier = Modifier.width(100.dp)
                                )

                                if (logForThisDose == null) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        ActionButton(
                                            icon = Icons.Default.Check,
                                            label = "Taken",
                                            color = customTheme.taken,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            noteStatus = "TAKEN"
                                            selectedMedForNote = med to i
                                        }
                                        ActionButton(
                                            icon = Icons.Default.PriorityHigh,
                                            label = "Missed",
                                            color = customTheme.missed,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            noteStatus = "MISSED"
                                            selectedMedForNote = med to i
                                        }
                                        ActionButton(
                                            icon = Icons.Default.Close,
                                            label = "Skipped",
                                            color = customTheme.skipped,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            noteStatus = "SKIPPED"
                                            selectedMedForNote = med to i
                                        }
                                    }
                                } else {
                                    val statusColor = when (logForThisDose.status) {
                                        "TAKEN" -> customTheme.taken
                                        "MISSED" -> customTheme.missed
                                        "SKIPPED" -> customTheme.skipped
                                        else -> customTheme.primary
                                    }
                                    Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                                        Surface(
                                            color = statusColor.copy(alpha = 0.15f),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = logForThisDose.status,
                                                color = statusColor,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                        if (!logForThisDose.notes.isNullOrBlank()) {
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Icon(Icons.AutoMirrored.Filled.Notes, "Notes", tint = customTheme.text.copy(alpha = 0.4f), modifier = Modifier.size(14.dp))
                                        }
                                        Spacer(modifier = Modifier.weight(1f))
                                        IconButton(onClick = { viewModel.deleteDoseLog(logForThisDose.id) }, modifier = Modifier.size(24.dp)) {
                                            Icon(Icons.Default.Refresh, "Undo", tint = customTheme.text.copy(alpha = 0.3f), modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Additional Actions for As Needed (PRN) Medications at the Bottom
        if (localPrnMeds.isEmpty()) {
            item {
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = "As-Needed (PRN) Medications",
                    style = MaterialTheme.typography.titleMedium,
                    color = customTheme.text,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = customTheme.surface.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No PRN medications registered. Register them under 'Add Medication' choosing schedule 'PRN'.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = customTheme.text.copy(alpha = 0.5f),
                        modifier = Modifier.padding(16.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            item {
                Spacer(modifier = Modifier.height(28.dp))
                Text(
                    text = "As-Needed (PRN) Medications",
                    style = MaterialTheme.typography.titleLarge,
                    color = customTheme.text,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Tap a medication card for details, or click '+' to log an as-needed dose.",
                    style = MaterialTheme.typography.bodySmall,
                    color = customTheme.text.copy(alpha = 0.5f),
                    modifier = Modifier.padding(bottom = 12.dp)
                )
            }

            items(localPrnMeds, key = { "prn_${it.id}" }) { med ->
                val inv = inventories.find { it.medicationId == med.id }

                Card(
                    colors = CardDefaults.cardColors(containerColor = customTheme.surface),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .clickable {
                            navController.navigate("detail/${med.id}")
                        }
                        .testTag("prn_card_${med.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .padding(16.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(Color(android.graphics.Color.parseColor(med.color)).copy(alpha = 0.12f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when (med.type) {
                                    "Peptide" -> Icons.Default.Science
                                    "Prescription" -> Icons.Default.ReceiptLong
                                    "OTC" -> Icons.Default.LocalPharmacy
                                    else -> Icons.Default.Vaccines
                                },
                                contentDescription = "Type",
                                tint = Color(android.graphics.Color.parseColor(med.color))
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = med.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = customTheme.text,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${med.dosageAmount} ${med.unit}${if (med.prnInstructions.isNotBlank()) " • Instructions: " + med.prnInstructions else ""}",
                                style = MaterialTheme.typography.bodySmall,
                                color = customTheme.text.copy(alpha = 0.6f)
                            )
                            if (inv != null && med.inventoryEnabled) {
                                Text(
                                    text = "Stock: ${inv.quantity} ${inv.stockType}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (inv.quantity <= inv.lowStockThreshold) customTheme.missed else customTheme.text.copy(alpha = 0.4f),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (med.cycleEnabled) {
                                val cycles = com.dosevault.app.util.TimeUtils.calculateMedicationCycles(med, allLogs)
                                val upcomingCycle = cycles.firstOrNull { it.actualStartDate == null }
                                val cycleStatus = com.dosevault.app.util.TimeUtils.getCycleStatus(med.cycleStartDate, med.cycleDurationValue, med.cycleDurationUnit)
                                val cycleText = if (upcomingCycle != null) {
                                    val dateStr = SimpleDateFormat("MMM dd", Locale.getDefault()).format(Date(upcomingCycle.suggestedStartDate))
                                    "Cycle ${upcomingCycle.cycleNumber}: Start $dateStr"
                                } else if (cycleStatus != null) {
                                    "Cycle: $cycleStatus"
                                } else null

                                if (cycleText != null) {
                                    Text(
                                        text = cycleText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = customTheme.secondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = {
                                noteStatus = "TAKEN"
                                selectedMedForNote = med to 1
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Log PRN Dose",
                                tint = customTheme.secondary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            }
        }

        if (miscStock.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = "Miscellaneous Stock",
                    style = MaterialTheme.typography.titleLarge,
                    color = customTheme.text,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            items(miscStock, key = { "misc_${it.id}" }) { item ->
                val isLow = item.quantity <= item.threshold
                Card(
                    colors = CardDefaults.cardColors(containerColor = customTheme.surface),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = customTheme.text,
                                    fontWeight = FontWeight.Bold
                                )
                                if (isLow) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(Icons.Default.Warning, "Low Stock", tint = customTheme.missed, modifier = Modifier.size(16.dp))
                                }
                            }
                            Text(
                                text = "Current: ${item.quantity} (Alert at ${item.threshold})",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isLow) customTheme.missed else customTheme.text.copy(alpha = 0.6f)
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { viewModel.adjustMiscStock(item, -1) }) {
                                Icon(Icons.Default.RemoveCircleOutline, "Decrease", tint = customTheme.primary)
                            }
                            Text(
                                text = item.quantity.toString(),
                                style = MaterialTheme.typography.titleMedium,
                                color = customTheme.text,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                            IconButton(onClick = { viewModel.adjustMiscStock(item, 1) }) {
                                Icon(Icons.Default.AddCircleOutline, "Increase", tint = customTheme.primary)
                            }
                            
                            IconButton(onClick = { viewModel.deleteMiscStock(item) }) {
                                Icon(Icons.Default.Delete, "Delete", tint = customTheme.missed.copy(alpha = 0.6f), modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(80.dp)) }
    }
}
