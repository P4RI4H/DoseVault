package com.dosevault.app.ui.calendar

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.dosevault.app.data.local.BiometricEntry
import com.dosevault.app.data.local.DoseLog
import com.dosevault.app.data.local.Medication
import com.dosevault.app.ui.ActionButton
import com.dosevault.app.ui.theme.LocalCustomTheme
import com.dosevault.app.viewmodel.MedicationViewModel
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun CalendarScreen(
    navController: NavController,
    viewModel: MedicationViewModel
) {
    val allLogs by viewModel.allDoseLogs.collectAsState()
    val allBiometrics by viewModel.allBiometrics.collectAsState()
    val medications by viewModel.medications.collectAsState()
    val timeFormat by viewModel.timeFormat.collectAsState()
    val customTheme = LocalCustomTheme.current
    val context = LocalContext.current

    var selectedNoteToView by remember { mutableStateOf<String?>(null) }
    var selectedMedForNote by remember { mutableStateOf<Triple<Medication, Int, Long>?>(null) } // Triple(Med, doseNumber, scheduledTime)
    var noteStatus by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }
    var dosageText by remember { mutableStateOf("") }

    var showBiometricDialog by remember { mutableStateOf(false) }
    var showGraphDialog by remember { mutableStateOf(false) }

    LaunchedEffect(selectedMedForNote) {
        selectedMedForNote?.let {
            dosageText = it.first.dosageAmount.toString()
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
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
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
                    viewModel.logDose(
                        medicationId = selectedMedForNote!!.first.id,
                        scheduledTime = selectedMedForNote!!.third,
                        status = noteStatus,
                        doseNumber = selectedMedForNote!!.second,
                        notes = noteText.ifBlank { null },
                        takenTime = selectedMedForNote!!.third, // Log it as taken at the scheduled time for past entries
                        actualDosage = dosageText.toDoubleOrNull()
                    )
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

    if (selectedNoteToView != null) {
        AlertDialog(
            onDismissRequest = { selectedNoteToView = null },
            title = { Text("Dose Note", fontWeight = FontWeight.Bold, color = customTheme.text) },
            text = { Text(selectedNoteToView!!, color = customTheme.text) },
            confirmButton = {
                TextButton(onClick = { selectedNoteToView = null }) {
                    Text("Close", color = customTheme.primary)
                }
            },
            containerColor = customTheme.surface
        )
    }

    // Calendar month offset state
    var currentMonthCalendar by remember { mutableStateOf(Calendar.getInstance()) }
    var selectedDayCalendar by remember { mutableStateOf(Calendar.getInstance()) }

    // Re-trigger calculations when month offset changes
    val daysInMonth = remember(currentMonthCalendar) {
        val cal = currentMonthCalendar.clone() as Calendar
        cal.set(Calendar.DAY_OF_MONTH, 1)
        val maxDays = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) - 1 // 0 = Sun, 1 = Mon...
        Pair(maxDays, firstDayOfWeek)
    }

    val monthName = remember(currentMonthCalendar) {
        SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(currentMonthCalendar.time)
    }

    // Filtered logs for selected day
    val selectedDayLogs = remember(allLogs, selectedDayCalendar) {
        val startOfSelected = selectedDayCalendar.clone() as Calendar
        startOfSelected.set(Calendar.HOUR_OF_DAY, 0)
        startOfSelected.set(Calendar.MINUTE, 0)
        startOfSelected.set(Calendar.SECOND, 0)
        startOfSelected.set(Calendar.MILLISECOND, 0)
        val sTime = startOfSelected.timeInMillis

        val endOfSelected = selectedDayCalendar.clone() as Calendar
        endOfSelected.set(Calendar.HOUR_OF_DAY, 23)
        endOfSelected.set(Calendar.MINUTE, 59)
        endOfSelected.set(Calendar.SECOND, 59)
        val eTime = endOfSelected.timeInMillis

        allLogs.filter { log ->
            log.scheduledTime in sTime..eTime ||
            (log.takenTime != null && log.takenTime in sTime..eTime)
        }
    }

    val selectedDayBiometrics = remember(allBiometrics, selectedDayCalendar) {
        val startOfSelected = selectedDayCalendar.clone() as Calendar
        startOfSelected.set(Calendar.HOUR_OF_DAY, 0)
        startOfSelected.set(Calendar.MINUTE, 0)
        startOfSelected.set(Calendar.SECOND, 0)
        startOfSelected.set(Calendar.MILLISECOND, 0)
        val sTime = startOfSelected.timeInMillis

        val endOfSelected = selectedDayCalendar.clone() as Calendar
        endOfSelected.set(Calendar.HOUR_OF_DAY, 23)
        endOfSelected.set(Calendar.MINUTE, 59)
        endOfSelected.set(Calendar.SECOND, 59)
        val eTime = endOfSelected.timeInMillis

        allBiometrics.filter { it.timestamp in sTime..eTime }
    }

    var isEditing by remember { mutableStateOf(false) }
    var showOtherMedsDialog by remember { mutableStateOf(false) }
    // Reset editing mode when day changes
    LaunchedEffect(selectedDayCalendar) {
        isEditing = false
    }

    if (showOtherMedsDialog) {
        AlertDialog(
            onDismissRequest = { showOtherMedsDialog = false },
            title = { Text("Log Other Medication", fontWeight = FontWeight.Bold) },
            text = {
                Box(modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp)) {
                    LazyColumn {
                        items(medications) { med ->
                            ListItem(
                                headlineContent = { Text(med.name) },
                                supportingContent = { Text("${med.dosageAmount} ${med.unit}") },
                                leadingContent = {
                                    Box(modifier = Modifier.size(16.dp).background(Color(android.graphics.Color.parseColor(med.color)), CircleShape))
                                },
                                modifier = Modifier.clickable {
                                    // Default to 1st dose of the day at current time
                                    val logTime = selectedDayCalendar.timeInMillis 
                                    selectedMedForNote = Triple(med, 1, logTime)
                                    noteStatus = "TAKEN"
                                    showOtherMedsDialog = false
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showOtherMedsDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showBiometricDialog) {
        BiometricEntryDialog(
            onDismiss = { showBiometricDialog = false },
            onSave = { type, v1, v2, unit, notes ->
                viewModel.addBiometricEntry(type, v1, v2, unit, notes, selectedDayCalendar.timeInMillis)
                showBiometricDialog = false
            }
        )
    }

    if (showGraphDialog) {
        BiometricGraphDialog(
            onDismiss = { showGraphDialog = false },
            biometrics = allBiometrics
        )
    }

    val cycleMedications = remember(medications) { medications.filter { it.cycleEnabled && it.cycleStartDate != null } }
    var enabledCycleIds by remember(cycleMedications) { mutableStateOf(cycleMedications.map { it.id }.toSet()) }
    var showCycleFilterDialog by remember { mutableStateOf(false) }

    if (showCycleFilterDialog) {
        AlertDialog(
            onDismissRequest = { showCycleFilterDialog = false },
            title = { 
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.EventRepeat, null, tint = customTheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Toggle Cycle Views", fontWeight = FontWeight.Bold) 
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (cycleMedications.isEmpty()) {
                        Text(
                            "No medications have cycles enabled.\nEnable cycles in Medication settings.",
                            color = customTheme.text.copy(alpha = 0.6f)
                        )
                    } else {
                        Text(
                            "Select which medication/peptide cycles to display on the calendar grid:",
                            style = MaterialTheme.typography.bodySmall,
                            color = customTheme.text.copy(alpha = 0.7f)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        cycleMedications.forEach { med ->
                            val isChecked = med.id in enabledCycleIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        enabledCycleIds = if (isChecked) {
                                            enabledCycleIds - med.id
                                        } else {
                                            enabledCycleIds + med.id
                                        }
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = { checked ->
                                        enabledCycleIds = if (checked) {
                                            enabledCycleIds + med.id
                                        } else {
                                            enabledCycleIds - med.id
                                        }
                                    },
                                    colors = CheckboxDefaults.colors(checkedColor = customTheme.primary)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .background(Color(android.graphics.Color.parseColor(med.color)), CircleShape)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = med.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = customTheme.text,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { showCycleFilterDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = customTheme.primary)
                ) {
                    Text("Done")
                }
            },
            containerColor = customTheme.surface
        )
    }

    val selectedDayOfWeekName = SimpleDateFormat("EEEE", Locale.US).format(selectedDayCalendar.time)
    val medicationsScheduledForSelectedDay = remember(medications, selectedDayOfWeekName) {
        medications.filter { med ->
            if (med.scheduleType == "PRN") return@filter false
            when (med.scheduleType) {
                "DAILY" -> true
                "HOURS" -> true
                "WEEKLY" -> {
                    med.weeklyDays.split(",").any { it.trim().equals(selectedDayOfWeekName, ignoreCase = true) }
                }
                "INTERVAL" -> true // Simple assumption
                else -> true
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(customTheme.background)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 80.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Medication Log Calendar",
                        style = MaterialTheme.typography.headlineMedium,
                        color = customTheme.text,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "Color-coded heatmap of historical logs.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = customTheme.text.copy(alpha = 0.6f)
                    )
                }
                IconButton(
                    onClick = { showGraphDialog = true },
                    modifier = Modifier
                        .size(48.dp)
                        .background(customTheme.primary.copy(alpha = 0.1f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.ShowChart,
                        contentDescription = "Trend Graphs",
                        tint = customTheme.primary
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
                onClick = { showGraphDialog = true },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = customTheme.primary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.ShowChart, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("View Biometric Data (Line Graphs & Trends)", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = { showCycleFilterDialog = true },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = customTheme.primary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.EventRepeat, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Toggle Cycle Views (${enabledCycleIds.size}/${cycleMedications.size})", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Calendar Month Selector Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(customTheme.surface, RoundedCornerShape(12.dp))
                    .padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    val newCal = currentMonthCalendar.clone() as Calendar
                    newCal.add(Calendar.MONTH, -1)
                    currentMonthCalendar = newCal
                }) {
                    Icon(Icons.Default.KeyboardArrowLeft, contentDescription = "Prev", tint = customTheme.primary)
                }

                Text(
                    text = monthName,
                    style = MaterialTheme.typography.titleMedium,
                    color = customTheme.text,
                    fontWeight = FontWeight.Bold
                )

                IconButton(onClick = {
                    val newCal = currentMonthCalendar.clone() as Calendar
                    newCal.add(Calendar.MONTH, 1)
                    currentMonthCalendar = newCal
                }) {
                    Icon(Icons.Default.KeyboardArrowRight, contentDescription = "Next", tint = customTheme.primary)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        // Days of week header labels
        item {
            val weekdays = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                weekdays.forEach { dayName ->
                    Text(
                        text = dayName,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = customTheme.text.copy(alpha = 0.5f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Grid of dates
        item {
            val (maxDays, offset) = daysInMonth
            val totalCells = maxDays + offset
            val totalRows = (totalCells + 6) / 7

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(customTheme.surface, RoundedCornerShape(16.dp))
                    .padding(12.dp)
            ) {
                for (row in 0 until totalRows) {
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        for (col in 0 until 7) {
                            val cellIndex = row * 7 + col
                            val dayNumber = cellIndex - offset + 1

                            if (dayNumber in 1..maxDays) {
                                // Calculate status of that specific day across allLogs
                                val cellCal = currentMonthCalendar.clone() as Calendar
                                cellCal.set(Calendar.DAY_OF_MONTH, dayNumber)
                                cellCal.set(Calendar.HOUR_OF_DAY, 0)
                                cellCal.set(Calendar.MINUTE, 0)
                                cellCal.set(Calendar.SECOND, 0)
                                val cellStart = cellCal.timeInMillis
                                cellCal.set(Calendar.HOUR_OF_DAY, 23)
                                cellCal.set(Calendar.MINUTE, 59)
                                val cellEnd = cellCal.timeInMillis

                                val dayLogs = allLogs.filter { log ->
                                    log.scheduledTime in cellStart..cellEnd ||
                                    (log.takenTime != null && log.takenTime in cellStart..cellEnd)
                                }

                                val isSelected = selectedDayCalendar.get(Calendar.YEAR) == currentMonthCalendar.get(Calendar.YEAR) &&
                                        selectedDayCalendar.get(Calendar.MONTH) == currentMonthCalendar.get(Calendar.MONTH) &&
                                        selectedDayCalendar.get(Calendar.DAY_OF_MONTH) == dayNumber

                                val activeCyclesOnDay = cycleMedications.filter { med ->
                                    if (med.id !in enabledCycleIds) return@filter false
                                    val startMillis = med.cycleStartDate ?: return@filter false
                                    val startCal = Calendar.getInstance().apply {
                                        timeInMillis = startMillis
                                        set(Calendar.HOUR_OF_DAY, 0)
                                        set(Calendar.MINUTE, 0)
                                        set(Calendar.SECOND, 0)
                                        set(Calendar.MILLISECOND, 0)
                                    }
                                    val weeksOn = if (med.cycleWeeksOn > 0) med.cycleWeeksOn else med.cycleDurationValue
                                    val endCal = (startCal.clone() as Calendar).apply {
                                        add(Calendar.DAY_OF_YEAR, (weeksOn * 7) - 1)
                                        set(Calendar.HOUR_OF_DAY, 23)
                                        set(Calendar.MINUTE, 59)
                                        set(Calendar.SECOND, 59)
                                    }
                                    cellEnd >= startCal.timeInMillis && cellStart <= endCal.timeInMillis
                                }

                                val isCycleStartOnDay = activeCyclesOnDay.any { med ->
                                    val startMillis = med.cycleStartDate ?: 0L
                                    val startCal = Calendar.getInstance().apply { timeInMillis = startMillis }
                                    cellCal.get(Calendar.YEAR) == startCal.get(Calendar.YEAR) &&
                                    cellCal.get(Calendar.DAY_OF_YEAR) == startCal.get(Calendar.DAY_OF_YEAR)
                                }

                                val isCycleEndOnDay = activeCyclesOnDay.any { med ->
                                    val startMillis = med.cycleStartDate ?: 0L
                                    val startCal = Calendar.getInstance().apply { timeInMillis = startMillis }
                                    val weeksOn = if (med.cycleWeeksOn > 0) med.cycleWeeksOn else med.cycleDurationValue
                                    val endCal = (startCal.clone() as Calendar).apply {
                                        add(Calendar.DAY_OF_YEAR, (weeksOn * 7) - 1)
                                    }
                                    cellCal.get(Calendar.YEAR) == endCal.get(Calendar.YEAR) &&
                                    cellCal.get(Calendar.DAY_OF_YEAR) == endCal.get(Calendar.DAY_OF_YEAR)
                                }

                                val dayBiometrics = allBiometrics.filter { entry ->
                                    entry.timestamp in cellStart..cellEnd
                                }

                                // Get colors of medications taken on this day
                                val takenMedsOnDay = dayLogs.filter { it.status == "TAKEN" }
                                    .mapNotNull { log -> medications.find { it.id == log.medicationId } }
                                    .distinctBy { it.id }

                                val hasActiveCycle = activeCyclesOnDay.isNotEmpty()
                                val medColor = activeCyclesOnDay.firstOrNull()?.let {
                                    try { Color(android.graphics.Color.parseColor(it.color)) } catch (e: Exception) { customTheme.primary }
                                } ?: customTheme.primary

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .padding(3.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            when {
                                                isSelected -> customTheme.primary.copy(alpha = 0.15f)
                                                activeCyclesOnDay.size == 1 -> {
                                                    val c = try { Color(android.graphics.Color.parseColor(activeCyclesOnDay[0].color)) } catch(e:Exception){ customTheme.primary }
                                                    c.copy(alpha = 0.15f)
                                                }
                                                else -> customTheme.surface
                                            }
                                        )
                                        .border(
                                            width = if (isSelected || activeCyclesOnDay.isNotEmpty()) 2.dp else 1.dp,
                                            color = when {
                                                isSelected -> customTheme.primary
                                                activeCyclesOnDay.isNotEmpty() -> {
                                                    try { Color(android.graphics.Color.parseColor(activeCyclesOnDay[0].color)) } catch(e:Exception){ customTheme.primary }
                                                }
                                                else -> customTheme.text.copy(alpha = 0.08f)
                                            },
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .clickable {
                                            val clickedCal = currentMonthCalendar.clone() as Calendar
                                            clickedCal.set(Calendar.DAY_OF_MONTH, dayNumber)
                                            selectedDayCalendar = clickedCal
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    // If 2 or more active cycles overlap, halve the day background with each color!
                                    if (activeCyclesOnDay.size >= 2 && !isSelected) {
                                        val color1 = try { Color(android.graphics.Color.parseColor(activeCyclesOnDay[0].color)) } catch(e:Exception){ customTheme.primary }
                                        val color2 = try { Color(android.graphics.Color.parseColor(activeCyclesOnDay[1].color)) } catch(e:Exception){ customTheme.secondary }
                                        Canvas(modifier = Modifier.matchParentSize().clip(RoundedCornerShape(8.dp))) {
                                            val w = size.width
                                            val h = size.height
                                            // Left half color 1
                                            drawRect(color = color1.copy(alpha = 0.25f), topLeft = Offset.Zero, size = androidx.compose.ui.geometry.Size(w / 2f, h))
                                            // Right half color 2
                                            drawRect(color = color2.copy(alpha = 0.25f), topLeft = Offset(w / 2f, 0f), size = androidx.compose.ui.geometry.Size(w / 2f, h))
                                        }
                                    }

                                    // Biometric entry indicator icon
                                    if (dayBiometrics.isNotEmpty()) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(2.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Favorite,
                                                contentDescription = "Biometric Entry",
                                                tint = customTheme.secondary,
                                                modifier = Modifier.size(9.dp)
                                            )
                                        }
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = dayNumber.toString(),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = if (isSelected || hasActiveCycle) FontWeight.Black else FontWeight.Bold,
                                            color = if (isSelected || hasActiveCycle) medColor else customTheme.text
                                        )
                                        if (isCycleStartOnDay) {
                                            Text("START", fontSize = 6.sp, fontWeight = FontWeight.Bold, color = medColor)
                                        } else if (isCycleEndOnDay) {
                                            Text("END", fontSize = 6.sp, fontWeight = FontWeight.Bold, color = medColor)
                                        }
                                        
                                        // Visual tiny heat dots for each medication taken
                                        if (takenMedsOnDay.isNotEmpty()) {
                                            Row(
                                                modifier = Modifier.padding(top = 2.dp),
                                                horizontalArrangement = Arrangement.Center
                                            ) {
                                                takenMedsOnDay.take(4).forEach { med ->
                                                    Box(
                                                        modifier = Modifier
                                                            .size(5.dp)
                                                            .padding(horizontal = 0.5.dp)
                                                            .background(Color(android.graphics.Color.parseColor(med.color)), CircleShape)
                                                    )
                                                }
                                                if (takenMedsOnDay.size > 4) {
                                                    Text("+", style = MaterialTheme.typography.labelSmall, fontSize = 6.sp, color = customTheme.text)
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                // Empty spacer cell
                                Box(modifier = Modifier.weight(1f).aspectRatio(1f))
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Details of selected day
        item {
            val formattedSelectedDate = SimpleDateFormat("EEEE, MMMM dd, yyyy", Locale.getDefault()).format(selectedDayCalendar.time)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Logs for $formattedSelectedDate",
                    style = MaterialTheme.typography.titleMedium,
                    color = customTheme.text,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                
                Surface(
                    color = customTheme.primary.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    val totalEntries = selectedDayLogs.size + selectedDayBiometrics.size
                    Text(
                        text = "$totalEntries entries",
                        style = MaterialTheme.typography.bodySmall,
                        color = customTheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                IconButton(
                    onClick = { isEditing = !isEditing },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = if (isEditing) Icons.Default.Close else Icons.Default.Edit,
                        contentDescription = "Toggle Edit",
                        tint = customTheme.primary
                    )
                }
            }
        }

        if (isEditing) {
            // SHOW SCHEDULE FOR SELECTED DAY
            if (medicationsScheduledForSelectedDay.isEmpty()) {
                item {
                    Text(
                        "No medications scheduled for this day.",
                        modifier = Modifier.padding(16.dp),
                        color = customTheme.text.copy(alpha = 0.5f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                items(medicationsScheduledForSelectedDay) { med ->
                    val logsForMedOnDay = selectedDayLogs.filter { it.medicationId == med.id }
                    
                    val reminders = try {
                        com.google.gson.Gson().fromJson<List<com.dosevault.app.data.local.DoseReminder>>(
                            med.notificationTimesJson,
                            object : com.google.gson.reflect.TypeToken<List<com.dosevault.app.data.local.DoseReminder>>() {}.type
                        )
                    } catch (e: Exception) {
                        emptyList<com.dosevault.app.data.local.DoseReminder>()
                    }

                    Card(
                        colors = CardDefaults.cardColors(containerColor = customTheme.surface),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(med.name, fontWeight = FontWeight.Bold, color = customTheme.text)
                            Spacer(modifier = Modifier.height(8.dp))
                            HorizontalDivider(color = customTheme.text.copy(alpha = 0.1f))
                            Spacer(modifier = Modifier.height(8.dp))

                            for (i in 1..med.frequencyTimes) {
                                val logForThisDose = logsForMedOnDay.find { it.doseNumber == i }
                                val reminderTime = reminders.getOrNull(i - 1)?.time ?: ""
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
                                            // Construct scheduled time for the selected day
                                            val scheduledCal = selectedDayCalendar.clone() as Calendar
                                            val timeParts = reminderTime.split(":")
                                            scheduledCal.set(Calendar.HOUR_OF_DAY, timeParts.getOrNull(0)?.toIntOrNull() ?: 8)
                                            scheduledCal.set(Calendar.MINUTE, timeParts.getOrNull(1)?.toIntOrNull() ?: 0)
                                            val scheduledTime = scheduledCal.timeInMillis

                                            ActionButton(
                                                icon = Icons.Default.Check,
                                                label = "Taken",
                                                color = customTheme.taken,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                noteStatus = "TAKEN"
                                                selectedMedForNote = Triple(med, i, scheduledTime)
                                            }
                                            ActionButton(
                                                icon = Icons.Default.PriorityHigh,
                                                label = "Missed",
                                                color = customTheme.missed,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                noteStatus = "MISSED"
                                                selectedMedForNote = Triple(med, i, scheduledTime)
                                            }
                                            ActionButton(
                                                icon = Icons.Default.Close,
                                                label = "Skipped",
                                                color = customTheme.skipped,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                noteStatus = "SKIPPED"
                                                selectedMedForNote = Triple(med, i, scheduledTime)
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

            if (selectedDayBiometrics.isNotEmpty()) {
                item {
                    Text(
                        text = "Biometrics",
                        style = MaterialTheme.typography.titleMedium,
                        color = customTheme.text,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
                    )
                }
                items(selectedDayBiometrics) { entry ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = customTheme.surface),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp).fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(customTheme.secondary.copy(alpha = 0.12f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = when (entry.type) {
                                        "Weight" -> Icons.Default.Scale
                                        "Glucose" -> Icons.Default.Bloodtype
                                        "Blood Pressure" -> Icons.Default.Favorite
                                        "Heart Rate" -> Icons.Default.MonitorHeart
                                        else -> Icons.Default.MonitorWeight
                                    },
                                    contentDescription = null,
                                    tint = customTheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.type,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = customTheme.text,
                                    fontWeight = FontWeight.Bold
                                )
                                val valueText = if (entry.value2 != null) {
                                    "${entry.value1}/${entry.value2} ${entry.unit}"
                                } else {
                                    "${entry.value1} ${entry.unit}"
                                }
                                Text(
                                    text = valueText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = customTheme.text.copy(alpha = 0.7f)
                                )
                                if (!entry.notes.isNullOrBlank()) {
                                    Text(
                                        text = entry.notes,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = customTheme.text.copy(alpha = 0.5f)
                                    )
                                }
                            }
                            IconButton(onClick = { viewModel.deleteBiometricEntry(entry.id) }) {
                                Icon(Icons.Default.Delete, "Delete", tint = customTheme.missed.copy(alpha = 0.6f), modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { showOtherMedsDialog = true },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = customTheme.primary)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Log Med", maxLines = 1)
                    }
                    Button(
                        onClick = { showBiometricDialog = true },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = customTheme.secondary)
                    ) {
                        Icon(Icons.Default.Analytics, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Bio", maxLines = 1)
                    }
                }
            }
        } else {
            // SHOW LOGS FOR SELECTED DAY
            if (selectedDayLogs.isEmpty() && selectedDayBiometrics.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = customTheme.surface.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
                    ) {
                        Text(
                            text = "No entries for this date.",
                            modifier = Modifier.padding(20.dp).fillMaxWidth(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = customTheme.text.copy(alpha = 0.5f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                items(selectedDayLogs) { log ->
                    val med = medications.find { it.id == log.medicationId }
                    val statusColor = when (log.status) {
                        "TAKEN" -> customTheme.taken
                        "MISSED" -> customTheme.missed
                        "SKIPPED" -> customTheme.skipped
                        else -> customTheme.primary
                    }

                    Card(
                        colors = CardDefaults.cardColors(containerColor = customTheme.surface),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp).fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(statusColor.copy(alpha = 0.12f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = when (log.status) {
                                        "TAKEN" -> Icons.Default.CheckCircle
                                        "MISSED" -> Icons.Default.Close
                                        else -> Icons.Default.Refresh
                                    },
                                    contentDescription = "Status icon",
                                    tint = statusColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = med?.name ?: "Unknown Medication",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = customTheme.text,
                                    fontWeight = FontWeight.Bold
                                )
                                val loggedTime = com.dosevault.app.util.TimeUtils.formatTimestamp(LocalContext.current, log.takenTime ?: log.scheduledTime, timeFormat)
                                val dosageInfo = if (log.actualDosage != null) " • Took ${log.actualDosage} ${med?.unit ?: ""}" else ""
                                Text(
                                    text = "Action logged at $loggedTime$dosageInfo",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = customTheme.text.copy(alpha = 0.5f)
                                )
                            }

                            Surface(
                                color = statusColor.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = log.status,
                                    color = statusColor,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }

                            if (!log.notes.isNullOrBlank()) {
                                Spacer(modifier = Modifier.width(8.dp))
                                IconButton(
                                    onClick = { selectedNoteToView = log.notes },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Description,
                                        contentDescription = "View Note",
                                        tint = customTheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                items(selectedDayBiometrics) { entry ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = customTheme.surface),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp).fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(customTheme.secondary.copy(alpha = 0.12f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = when (entry.type) {
                                        "Weight" -> Icons.Default.Scale
                                        "Glucose" -> Icons.Default.Bloodtype
                                        "Blood Pressure" -> Icons.Default.Favorite
                                        "Heart Rate" -> Icons.Default.MonitorHeart
                                        else -> Icons.Default.MonitorWeight
                                    },
                                    contentDescription = null,
                                    tint = customTheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.type,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = customTheme.text,
                                    fontWeight = FontWeight.Bold
                                )
                                val valueText = if (entry.value2 != null) {
                                    "${entry.value1}/${entry.value2} ${entry.unit}"
                                } else {
                                    "${entry.value1} ${entry.unit}"
                                }
                                Text(
                                    text = valueText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = customTheme.text.copy(alpha = 0.7f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BiometricEntryDialog(
    onDismiss: () -> Unit,
    onSave: (String, Double, Double?, String, String?) -> Unit
) {
    val customTheme = LocalCustomTheme.current
    var type by remember { mutableStateOf("Weight") }
    var value1 by remember { mutableStateOf("") }
    var value2 by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("lbs") }
    var notes by remember { mutableStateOf("") }
    var typeExpanded by remember { mutableStateOf(false) }

    val types = listOf("Weight", "Glucose", "Blood Pressure", "Heart Rate", "Other")
    val unitsMap = mapOf(
        "Weight" to listOf("lbs", "kg"),
        "Glucose" to listOf("mg/dL", "mmol/L"),
        "Blood Pressure" to listOf("mmHg"),
        "Heart Rate" to listOf("bpm"),
        "Other" to listOf("unit")
    )

    LaunchedEffect(type) {
        unit = unitsMap[type]?.first() ?: "unit"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Biometric Data", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box {
                    OutlinedTextField(
                        value = type,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Data Type") },
                        modifier = Modifier.fillMaxWidth(),
                        trailingIcon = { IconButton(onClick = { typeExpanded = true }) { Icon(Icons.Default.ArrowDropDown, null) } }
                    )
                    DropdownMenu(expanded = typeExpanded, onDismissRequest = { typeExpanded = false }) {
                        types.forEach { t ->
                            DropdownMenuItem(text = { Text(t) }, onClick = { type = t; typeExpanded = false })
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = value1,
                        onValueChange = { value1 = it },
                        label = { Text(if (type == "Blood Pressure") "Systolic" else "Value") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    if (type == "Blood Pressure") {
                        OutlinedTextField(
                            value = value2,
                            onValueChange = { value2 = it },
                            label = { Text("Diastolic") },
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                    }
                }

                OutlinedTextField(
                    value = unit,
                    onValueChange = { unit = it },
                    label = { Text("Unit") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (Optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val v1 = value1.toDoubleOrNull() ?: 0.0
                    val v2 = value2.toDoubleOrNull()
                    onSave(type, v1, v2, unit, notes.ifBlank { null })
                },
                colors = ButtonDefaults.buttonColors(containerColor = customTheme.secondary)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun BiometricGraphDialog(
    onDismiss: () -> Unit,
    biometrics: List<BiometricEntry>
) {
    val customTheme = LocalCustomTheme.current
    var selectedType by remember { mutableStateOf("Weight") }
    var selectedRange by remember { mutableStateOf(30) } // Days
    var typeExpanded by remember { mutableStateOf(false) }
    var rangeExpanded by remember { mutableStateOf(false) }

    val types = remember(biometrics) {
        biometrics.map { it.type }.distinct().ifEmpty { listOf("Weight", "Glucose", "Blood Pressure", "Heart Rate") }
    }
    val ranges = listOf(7, 30, 90, 180, 365)

    // Filter biometrics based on type and range
    val filteredEntries = remember(biometrics, selectedType, selectedRange) {
        val cutoff = System.currentTimeMillis() - (selectedRange.toLong() * 24 * 60 * 60 * 1000)
        biometrics.filter { it.type == selectedType && it.timestamp >= cutoff }
            .sortedBy { it.timestamp }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { 
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.ShowChart, null, tint = customTheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Trend Analysis", fontWeight = FontWeight.Bold) 
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Type Dropdown
                    Box(modifier = Modifier.weight(1.2f)) {
                        OutlinedTextField(
                            value = selectedType,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Biometric") },
                            modifier = Modifier.fillMaxWidth(),
                            trailingIcon = { IconButton(onClick = { typeExpanded = true }) { Icon(Icons.Default.ArrowDropDown, null) } },
                            textStyle = LocalTextStyle.current.copy(fontSize = 13.sp)
                        )
                        DropdownMenu(expanded = typeExpanded, onDismissRequest = { typeExpanded = false }) {
                            types.forEach { t ->
                                DropdownMenuItem(text = { Text(t) }, onClick = { selectedType = t; typeExpanded = false })
                            }
                        }
                    }
                    // Range Dropdown
                    Box(modifier = Modifier.weight(1f)) {
                        OutlinedTextField(
                            value = "$selectedRange Days",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Period") },
                            modifier = Modifier.fillMaxWidth(),
                            trailingIcon = { IconButton(onClick = { rangeExpanded = true }) { Icon(Icons.Default.ArrowDropDown, null) } },
                            textStyle = LocalTextStyle.current.copy(fontSize = 13.sp)
                        )
                        DropdownMenu(expanded = rangeExpanded, onDismissRequest = { rangeExpanded = false }) {
                            ranges.forEach { r ->
                                DropdownMenuItem(text = { Text("$r Days") }, onClick = { selectedRange = r; rangeExpanded = false })
                            }
                        }
                    }
                }

                if (filteredEntries.size < 2) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .background(customTheme.background, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Insufficient data.\nLog at least 2 entries\nin this period to view trends.",
                            textAlign = TextAlign.Center,
                            color = customTheme.text.copy(alpha = 0.5f),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                } else {
                    LineGraph(
                        entries = filteredEntries,
                        color = customTheme.secondary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .padding(vertical = 8.dp)
                    )
                }
                
                if (filteredEntries.isNotEmpty() && filteredEntries.size >= 2) {
                    val latest = filteredEntries.last()
                    val first = filteredEntries.first()
                    val diff = latest.value1 - first.value1
                    val diffText = if (diff >= 0) "+${"%.1f".format(diff)}" else "%.1f".format(diff)
                    
                    Surface(
                        color = (if (diff < 0) customTheme.taken else customTheme.missed).copy(alpha = 0.1f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Net change: $diffText ${latest.unit}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (diff < 0) customTheme.taken else customTheme.missed,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, colors = ButtonDefaults.buttonColors(containerColor = customTheme.primary)) {
                Text("Close")
            }
        },
        containerColor = customTheme.surface
    )
}

@Composable
fun LineGraph(
    entries: List<BiometricEntry>,
    color: Color,
    modifier: Modifier = Modifier
) {
    val textPaint = remember {
        android.graphics.Paint().apply {
            this.color = android.graphics.Color.GRAY
            this.textSize = 28f
            this.textAlign = android.graphics.Paint.Align.CENTER
        }
    }

    Canvas(modifier = modifier) {
        val minX = entries.first().timestamp
        val maxX = entries.last().timestamp
        val minY = entries.minOf { it.value1 }
        val maxY = entries.maxOf { it.value1 }
        
        val rangeX = (maxX - minX).coerceAtLeast(1L)
        val rangeY = (maxY - minY).coerceAtLeast(1.0)
        
        // Add padding to Y range
        val paddingY = rangeY * 0.3
        val effectiveMinY = minY - paddingY
        val effectiveMaxY = maxY + paddingY
        val effectiveRangeY = (effectiveMaxY - effectiveMinY).coerceAtLeast(1.0)

        val width = size.width
        val height = size.height
        
        val points = entries.map { entry ->
            val x = ((entry.timestamp - minX).toFloat() / rangeX.toFloat()) * width
            val y = height - (((entry.value1 - effectiveMinY).toFloat() / effectiveRangeY.toFloat()) * height)
            Offset(x, y)
        }

        // Draw Horizontal Grid Lines
        for (i in 0..4) {
            val h = height * (i / 4f)
            drawLine(
                color = Color.Gray.copy(alpha = 0.1f),
                start = Offset(0f, h),
                end = Offset(width, h),
                strokeWidth = 1f
            )
        }

        // Draw Path
        val path = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 1 until points.size) {
                lineTo(points[i].x, points[i].y)
            }
        }
        
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = 6f)
        )
        
        // Draw Points
        points.forEach { point ->
            drawCircle(
                color = color,
                radius = 10f,
                center = point
            )
            drawCircle(
                color = Color.White,
                radius = 5f,
                center = point
            )
        }
        
        // Label first and last value
        drawContext.canvas.nativeCanvas.drawText(
            "%.1f".format(entries.first().value1),
            points.first().x,
            points.first().y - 25f,
            textPaint
        )
        drawContext.canvas.nativeCanvas.drawText(
            "%.1f".format(entries.last().value1),
            points.last().x,
            points.last().y - 25f,
            textPaint
        )
    }
}
