package com.dosevault.app.viewmodel

import android.content.ContentValues
import android.content.Context
import android.provider.CalendarContract
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.dosevault.app.data.local.*
import com.dosevault.app.data.repository.MedicationRepository
import com.dosevault.app.ui.theme.CustomThemeConfig
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.*

import com.dosevault.app.data.local.UserPreferencesManager

class MedicationViewModel(
    private val repository: MedicationRepository,
    private val prefs: UserPreferencesManager
) : ViewModel() {

    // Medications
    val medications: StateFlow<List<Medication>> = repository.allMedications
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // All Dose Logs
    val allDoseLogs: StateFlow<List<DoseLog>> = repository.allDoseLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // All Inventories
    val inventories: StateFlow<List<Inventory>> = repository.allInventory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Drug Interactions
    private val _interactions = MutableStateFlow<List<String>>(emptyList())
    val interactions: StateFlow<List<String>> = _interactions.asStateFlow()

    // Themes
    val themes: StateFlow<List<ThemeEntity>> = repository.allThemes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Misc Stock
    val miscStock: StateFlow<List<MiscStock>> = repository.allMiscStock
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Biometrics
    val allBiometrics: StateFlow<List<BiometricEntry>> = repository.allBiometrics
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Selected Dynamic Theme config
    val activeTheme: StateFlow<CustomThemeConfig> = repository.activeTheme
        .map { entity ->
            if (entity != null) CustomThemeConfig.fromJson(entity.jsonConfig)
            else CustomThemeConfig.PRESETS.first()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CustomThemeConfig.PRESETS.first())

    val termsAccepted: StateFlow<Boolean?> = prefs.termsAccepted
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _showTermsOnLaunch = MutableStateFlow(true)
    val showTermsOnLaunch: StateFlow<Boolean> = _showTermsOnLaunch.asStateFlow()

    fun consumeTermsLaunch() {
        _showTermsOnLaunch.value = false
    }

    val peptideCalculatorEnabled: StateFlow<Boolean> = prefs.peptideCalculatorEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val timeFormat: StateFlow<String> = prefs.timeFormat
        .stateIn(viewModelScope, SharingStarted.Eagerly, "SYSTEM")

    init {
        // Pre-populate with default presets if themes table is empty or missing our beautiful default
        viewModelScope.launch {
            repository.allThemes.firstOrNull()?.let { existing ->
                // Delete old or unused preset themes
                existing.forEach { theme ->
                    val isOldPreset = theme.name == "Cosmic Sky (Default)" ||
                                      theme.name == "Pastel Mint" ||
                                      theme.name == "Amethyst Twilight" ||
                                      theme.name == "Dracula Cyberpunk"
                    if (isOldPreset) {
                        repository.deleteTheme(theme.id)
                    }
                }
                
                // Refetch existing themes
                val refreshed = repository.allThemes.firstOrNull() ?: emptyList()
                val hasSoftTeal = refreshed.any { it.name == "Soft Teal (Default)" }
                val hasCosmicDark = refreshed.any { it.name == "Cosmic Dark" }
                
                if (!hasSoftTeal) {
                    CustomThemeConfig.PRESETS.find { it.name == "Soft Teal (Default)" }?.let { preset ->
                        repository.saveTheme(preset.name, preset.toJson(), isSelect = refreshed.isEmpty())
                    }
                }
                if (!hasCosmicDark) {
                    CustomThemeConfig.PRESETS.find { it.name == "Cosmic Dark" }?.let { preset ->
                        repository.saveTheme(preset.name, preset.toJson(), isSelect = false)
                    }
                }
            }
        }
    }

    // CRUD Medications
    fun addMedication(
        context: Context,
        medication: Medication,
        initStock: Double = 0.0,
        lowStock: Double = 5.0,
        isVial: Boolean = false,
        vialCount: Int = 1,
        stockType: String = "Doses",
        vialsJson: String? = null
    ) {
        viewModelScope.launch {
            val medId = repository.addMedication(medication)
            val insertedMed = medication.copy(id = medId.toInt())
            com.dosevault.app.receiver.NotificationReceiver.cancelNotification(context.applicationContext, insertedMed.id)
            com.dosevault.app.receiver.NotificationReceiver.scheduleNotification(context.applicationContext, insertedMed)
            if (medication.inventoryEnabled) {
                val inventory = repository.getInventoryForMedication(medId.toInt())
                if (inventory != null) {
                    repository.updateInventory(
                        inventory.copy(
                            quantity = initStock,
                            lowStockThreshold = lowStock,
                            isVial = isVial,
                            vialCount = vialCount,
                            stockType = stockType,
                            vialsJson = vialsJson
                        )
                    )
                }
            }
        }
    }

    fun updateMedication(context: Context, medication: Medication) {
        viewModelScope.launch {
            repository.updateMedication(medication)
            com.dosevault.app.receiver.NotificationReceiver.cancelNotification(context.applicationContext, medication.id)
            com.dosevault.app.receiver.NotificationReceiver.scheduleNotification(context.applicationContext, medication)
        }
    }

    fun updateMedicationWithInventory(
        context: Context,
        medication: Medication,
        stock: Double,
        lowThreshold: Double,
        isVial: Boolean,
        vialsCount: Int,
        stockType: String = "Doses",
        vialsJson: String? = null
    ) {
        viewModelScope.launch {
            repository.updateMedication(medication)
            com.dosevault.app.receiver.NotificationReceiver.cancelNotification(context.applicationContext, medication.id)
            com.dosevault.app.receiver.NotificationReceiver.scheduleNotification(context.applicationContext, medication)
            if (medication.inventoryEnabled) {
                val inv = repository.getInventoryForMedication(medication.id)
                if (inv != null) {
                    repository.updateInventory(
                        inv.copy(
                            quantity = stock,
                            lowStockThreshold = lowThreshold,
                            isVial = isVial,
                            vialCount = vialsCount,
                            stockType = stockType,
                            vialsJson = vialsJson,
                            unit = medication.unit
                        )
                    )
                } else {
                    repository.updateInventory(
                        Inventory(
                            medicationId = medication.id,
                            quantity = stock,
                            unit = medication.unit,
                            lowStockThreshold = lowThreshold,
                            isVial = isVial,
                            vialCount = vialsCount,
                            stockType = stockType,
                            vialsJson = vialsJson
                        )
                    )
                }
            }
        }
    }

    fun updateMedicationsOrder(orderedMeds: List<Medication>) {
        viewModelScope.launch {
            orderedMeds.forEachIndexed { index, medication ->
                if (medication.sortOrder != index) {
                    repository.updateMedication(medication.copy(sortOrder = index))
                }
            }
        }
    }

    fun updateMedicationInventory(
        medicationId: Int,
        stock: Double,
        lowThreshold: Double,
        isVial: Boolean,
        vialsCount: Int,
        stockType: String = "Doses",
        vialsJson: String? = null
    ) {
        viewModelScope.launch {
            val inv = repository.getInventoryForMedication(medicationId)
            if (inv != null) {
                repository.updateInventory(
                    inv.copy(
                        quantity = stock,
                        lowStockThreshold = lowThreshold,
                        isVial = isVial,
                        vialCount = vialsCount,
                        stockType = stockType,
                        vialsJson = vialsJson
                    )
                )
            } else {
                repository.updateInventory(
                    Inventory(
                        medicationId = medicationId,
                        quantity = stock,
                        unit = "unit",
                        lowStockThreshold = lowThreshold,
                        isVial = isVial,
                        vialCount = vialsCount,
                        stockType = stockType,
                        vialsJson = vialsJson
                    )
                )
            }
        }
    }

    fun deleteMedication(context: Context, medication: Medication) {
        viewModelScope.launch {
            com.dosevault.app.receiver.NotificationReceiver.cancelNotification(context.applicationContext, medication.id)
            repository.deleteMedication(medication)
        }
    }

    // Dose logging
    fun logDose(
        medicationId: Int,
        scheduledTime: Long,
        status: String,
        doseNumber: Int = 1,
        notes: String? = null,
        takenTime: Long = System.currentTimeMillis(),
        actualDosage: Double? = null
    ) {
        viewModelScope.launch {
            val log = DoseLog(
                medicationId = medicationId,
                scheduledTime = scheduledTime,
                takenTime = if (status == "TAKEN") takenTime else null,
                status = status,
                doseNumber = doseNumber,
                notes = notes,
                actualDosage = actualDosage
            )
            repository.insertDoseLog(log)
        }
    }

    fun deleteDoseLog(id: Int) {
        viewModelScope.launch {
            repository.deleteDoseLogById(id)
        }
    }

    // RxNorm & Interaction Logic
    fun checkInteractions() {
        viewModelScope.launch {
            val names = medications.value.map { it.name }
            if (names.size >= 2) {
                val results = com.dosevault.app.data.remote.RxNormManager.checkInteractions(names)
                _interactions.value = results
            } else {
                _interactions.value = emptyList()
            }
        }
    }

    // Themes Customization
    fun saveCustomTheme(name: String, config: CustomThemeConfig) {
        viewModelScope.launch {
            repository.saveTheme(name, config.toJson(), isSelect = true)
        }
    }

    fun selectTheme(id: Int) {
        viewModelScope.launch {
            repository.selectTheme(id)
        }
    }

    fun deleteTheme(id: Int) {
        viewModelScope.launch {
            repository.deleteTheme(id)
        }
    }

    // Misc Stock Actions
    fun addMiscStock(name: String, quantity: Int, threshold: Int) {
        viewModelScope.launch {
            repository.insertMiscStock(MiscStock(name = name, quantity = quantity, threshold = threshold))
        }
    }

    fun updateMiscStock(item: MiscStock) {
        viewModelScope.launch {
            repository.updateMiscStock(item)
        }
    }

    fun deleteMiscStock(item: MiscStock) {
        viewModelScope.launch {
            repository.deleteMiscStock(item)
        }
    }

    fun adjustMiscStock(item: MiscStock, delta: Int) {
        val newQty = (item.quantity + delta).coerceAtLeast(0)
        updateMiscStock(item.copy(quantity = newQty))
    }

    // Biometrics Actions
    fun addBiometricEntry(type: String, value1: Double, value2: Double? = null, unit: String, notes: String? = null, timestamp: Long = System.currentTimeMillis()) {
        viewModelScope.launch {
            repository.insertBiometric(BiometricEntry(type = type, value1 = value1, value2 = value2, unit = unit, notes = notes, timestamp = timestamp))
        }
    }

    fun deleteBiometricEntry(id: Int) {
        viewModelScope.launch {
            repository.deleteBiometricById(id)
        }
    }

    fun importThemeJson(json: String): Boolean {
        return try {
            val config = CustomThemeConfig.fromJson(json)
            viewModelScope.launch {
                repository.saveTheme(config.name, config.toJson(), isSelect = true)
            }
            true
        } catch (e: Exception) {
            false
        }
    }

    // ----------------------------------------------------
    // PEPTIDE & CONCENTRATION CALCULATOR (STRICT MATH ONLY)
    // ----------------------------------------------------

    // Mode A: Concentration (mg + mL -> mg/mL)
    fun calculateConcentration(totalMg: Double, totalMl: Double): Double {
        if (totalMl <= 0.0) return 0.0
        return totalMg / totalMl
    }

    // Mode B: Dilution (mg + desired mg/mL -> required mL)
    fun calculateDilution(totalMg: Double, desiredMgPerMl: Double): Double {
        if (desiredMgPerMl <= 0.0) return 0.0
        return totalMg / desiredMgPerMl
    }

    // Mode C: Dose volume (total mg + total mL / mg/mL + desired dose -> mL to draw)
    fun calculateVolumeToDraw(totalMg: Double, totalMl: Double, desiredDoseMg: Double): Double {
        if (totalMg <= 0.0) return 0.0
        val concentration = totalMg / totalMl
        if (concentration <= 0.0) return 0.0
        return desiredDoseMg / concentration
    }

    // Mode D: Units to Draw (total mg + total mL + desired dose -> insulin units to draw)
    // Formula: (Dose / Concentration) * 100
    // Standard Insulin Syringes use U-100 (100 units = 1mL)
    fun calculateUnitsToDraw(totalMg: Double, totalMl: Double, desiredDoseMg: Double): Double {
        val mlToDraw = calculateVolumeToDraw(totalMg, totalMl, desiredDoseMg)
        return mlToDraw * 100.0
    }

    // ----------------------------------------------------
    // ON-DEVICE OCR SIMULATOR (Label Photos Scanning)
    // ----------------------------------------------------
    data class ScannedLabelResult(
        val name: String,
        val dosageAmount: Double,
        val unit: String,
        val scheduleType: String,
        val instructions: String,
        val totalQuantity: Double
    )

    // Preset standard labels for the simulated high-fidelity OCR scanning flows
    val mockPrescriptionLabels = listOf(
        ScannedLabelResult("Allopurinol", 300.0, "mg", "DAILY", "Take 1 tablet daily. QTY: 90. Walmart pharmacy RX# 48593", 90.0),
        ScannedLabelResult("Amoxicillin", 500.0, "mg", "DAILY", "Take 1 capsule daily in the morning CVS Pharmacy", 30.0),
        ScannedLabelResult("Vitamin D3", 5000.0, "IU", "DAILY", "Take 1 softgel daily with calcium", 60.0),
        ScannedLabelResult("Ibuprofen", 200.0, "mg", "PRN", "Take as needed for pain reliever", 20.0),
        ScannedLabelResult("Semaglutide", 2.0, "mg", "WEEKLY", "Inject 0.25mg once weekly on Sundays", 1.0)
    )

    fun simulateOcrScan(imageIndex: Int): ScannedLabelResult {
        return mockPrescriptionLabels[imageIndex % mockPrescriptionLabels.size]
    }

    // ----------------------------------------------------
    // OPTIONAL LOCAL GOOGLE CALENDAR SYNC HELPER
    // ----------------------------------------------------
    fun syncMedicationDoseToCalendar(
        context: Context,
        medicationName: String,
        dueTimeInMillis: Long
    ): Boolean {
        return try {
            val contentResolver = context.contentResolver
            val values = ContentValues().apply {
                put(CalendarContract.Events.DTSTART, dueTimeInMillis)
                put(CalendarContract.Events.DTEND, dueTimeInMillis + 15 * 60 * 1000) // 15 mins
                put(CalendarContract.Events.TITLE, "DoseVault: $medicationName due")
                put(CalendarContract.Events.DESCRIPTION, "Reminder to take your medication logged via DoseVault.")
                put(CalendarContract.Events.CALENDAR_ID, 1) // default primary calendar ID
                put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().id)
            }
            val uri = contentResolver.insert(CalendarContract.Events.CONTENT_URI, values)
            uri != null
        } catch (e: SecurityException) {
            false
        } catch (e: Exception) {
            false
        }
    }

    // Dynamic Launcher Icon Switching
    fun switchLauncherIcon(context: Context, iconName: String, forceKill: Boolean = false) {
        // No-op. Dynamic launcher icon switching is removed to prevent home screen instability.
    }

    fun setTermsAccepted(accepted: Boolean) {
        viewModelScope.launch {
            prefs.setTermsAccepted(accepted)
        }
    }

    fun setPeptideCalculatorEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefs.setPeptideCalculatorEnabled(enabled)
        }
    }

    fun setTimeFormat(format: String) {
        viewModelScope.launch {
            prefs.setTimeFormat(format)
        }
    }

    // ----------------------------------------------------
    // DATA BACKUP & RESTORE (Premium Feature)
    // ----------------------------------------------------

    /**
     * Exports all data to a JSON string, excluding themes.
     */
    suspend fun exportDataToJson(includeLogs: Boolean = true, includeBiometrics: Boolean = true): String? {
        return try {
            val backup = AppBackup(
                medications = repository.allMedications.first(),
                doseLogs = if (includeLogs) repository.allDoseLogs.first() else emptyList(),
                inventories = repository.allInventory.first(),
                miscStock = repository.allMiscStock.first(),
                biometrics = if (includeBiometrics) repository.allBiometrics.first() else emptyList()
            )
            com.google.gson.Gson().toJson(backup)
        } catch (e: Exception) {
            null
        }
    }

    suspend fun exportBiometricsToJson(): String? {
        return try {
            val biometrics = repository.allBiometrics.first()
            com.google.gson.Gson().toJson(biometrics)
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Generates an HTML report of all dose logs and notes.
     */
    suspend fun exportDoseLogsToHtml(context: Context, timeFormat: String): String {
        return try {
            val logs = repository.allDoseLogs.first().sortedByDescending { it.scheduledTime }
            val meds = repository.allMedications.first()
            val medMap = meds.associateBy { it.id }

            val sb = StringBuilder()
            sb.append("<!DOCTYPE html><html><head><meta charset=\"UTF-8\">")
            sb.append("<style>")
            sb.append("body { font-family: sans-serif; margin: 20px; color: #333; }")
            sb.append("h1 { color: #00796B; }")
            sb.append("table { width: 100%; border-collapse: collapse; margin-top: 20px; }")
            sb.append("th, td { border: 1px solid #ddd; padding: 12px; text-align: left; }")
            sb.append("th { background-color: #f2f2f2; font-weight: bold; }")
            sb.append(".status-taken { color: #2E7D32; font-weight: bold; }")
            sb.append(".status-missed { color: #C62828; font-weight: bold; }")
            sb.append(".status-skipped { color: #EF6C00; font-weight: bold; }")
            sb.append(".med-details { font-size: 0.85em; color: #666; }")
            sb.append("</style></head><body>")
            
            sb.append("<h1>DoseVault Medication Log Report</h1>")
            sb.append("<p>Generated on: ${java.text.SimpleDateFormat("MMMM dd, yyyy 'at' hh:mm a", java.util.Locale.getDefault()).format(java.util.Date())}</p>")
            
            sb.append("<table><thead><tr>")
            sb.append("<th>Medication</th><th>Scheduled Date/Time</th><th>Status</th><th>Logged At</th><th>Notes</th>")
            sb.append("</tr></thead><tbody>")

            for (log in logs) {
                val med = medMap[log.medicationId]
                val datePart = java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.getDefault()).format(java.util.Date(log.scheduledTime))
                val timePart = com.dosevault.app.util.TimeUtils.formatTimestamp(context, log.scheduledTime, timeFormat)
                
                val takenStr = if (log.takenTime != null) {
                    com.dosevault.app.util.TimeUtils.formatTimestamp(context, log.takenTime, timeFormat)
                } else "—"

                val statusClass = when(log.status) {
                    "TAKEN" -> "status-taken"
                    "MISSED" -> "status-missed"
                    "SKIPPED" -> "status-skipped"
                    else -> ""
                }

                val displayDosage = if (log.actualDosage != null) {
                    "${log.actualDosage} ${med?.unit ?: ""}"
                } else {
                    "${med?.dosageAmount ?: ""} ${med?.unit ?: ""}"
                }

                sb.append("<tr>")
                sb.append("<td><b>${med?.name ?: "Deleted Med"}</b><br><span class=\"med-details\">$displayDosage</span></td>")
                sb.append("<td>$datePart<br>$timePart</td>")
                sb.append("<td><span class=\"$statusClass\">${log.status}</span></td>")
                sb.append("<td>$takenStr</td>")
                sb.append("<td>${log.notes ?: ""}</td>")
                sb.append("</tr>")
            }

            sb.append("</tbody></table></body></html>")
            sb.toString()
        } catch (e: Exception) {
            "<html><body><h1>Error generating report</h1><p>${e.message}</p></body></html>"
        }
    }

    fun importDataFromJson(json: String, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            try {
                val backup = com.google.gson.Gson().fromJson(json, AppBackup::class.java)
                
                // 1. Clear Medications & Related Data
                val existingMeds = repository.allMedications.first()
                existingMeds.forEach { repository.deleteMedication(it) }
                
                // 2. Clear Misc Stock
                val existingMisc = repository.allMiscStock.first()
                existingMisc.forEach { repository.deleteMiscStock(it) }

                // 3. Insert new data with safety checks for missing fields in old JSONs
                backup.medications?.forEach { med ->
                    // Sanitize medication for old backups missing new fields
                    val sanitizedMed = med.copy(
                        color = med.color ?: "#00796B",
                        cycleDurationUnit = med.cycleDurationUnit ?: "Weeks",
                        notificationTimesJson = med.notificationTimesJson ?: "[{\"time\":\"08:00\",\"enabled\":true}]"
                    )
                    repository.addMedication(sanitizedMed)
                }
                
                backup.doseLogs?.forEach { repository.insertDoseLog(it) }
                backup.inventories?.forEach { repository.updateInventory(it) }
                backup.miscStock?.forEach { repository.insertMiscStock(it) }
                backup.biometrics?.forEach { repository.insertBiometric(it) }
                
                onComplete(true)
            } catch (e: Exception) {
                onComplete(false)
            }
        }
    }
}

class MedicationViewModelFactory(
    private val repository: MedicationRepository,
    private val prefs: UserPreferencesManager
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MedicationViewModel::class.java)) {
            return MedicationViewModel(repository, prefs) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
