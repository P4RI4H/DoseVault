package com.dosevault.app.data.repository

import com.dosevault.app.data.local.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull

class MedicationRepository(private val dao: DoseVaultDao) {

    // Medications
    val allMedications: Flow<List<Medication>> = dao.getAllMedications()

    suspend fun getMedicationById(id: Int): Medication? = dao.getMedicationById(id)

    suspend fun addMedication(medication: Medication): Long {
        val medId = dao.insertMedication(medication)
        // If inventory is enabled, insert a default inventory row
        if (medication.inventoryEnabled) {
            val existing = dao.getInventoryForMedication(medId.toInt())
            if (existing == null) {
                dao.insertInventory(
                    Inventory(
                        medicationId = medId.toInt(),
                        quantity = 0.0,
                        unit = medication.unit,
                        lowStockThreshold = 10.0,
                        isVial = medication.type.equals("Peptide", ignoreCase = true),
                        vialCount = 1
                    )
                )
            }
        }
        return medId
    }

    suspend fun updateMedication(medication: Medication) {
        dao.updateMedication(medication)
        if (medication.inventoryEnabled) {
            // Check if inventory row exists, create if not
            val existing = dao.getInventoryForMedication(medication.id)
            if (existing == null) {
                dao.insertInventory(
                    Inventory(
                        medicationId = medication.id,
                        quantity = 0.0,
                        unit = medication.unit,
                        lowStockThreshold = 10.0,
                        isVial = medication.type.equals("Peptide", ignoreCase = true),
                        vialCount = 1
                    )
                )
            } else {
                // Keep unit and vial type in sync with changes
                dao.updateInventory(
                    existing.copy(
                        unit = medication.unit,
                        isVial = medication.type.equals("Peptide", ignoreCase = true)
                    )
                )
            }
        }
    }

    suspend fun deleteMedication(medication: Medication) {
        dao.deleteMedication(medication)
        dao.deleteInventoryByMedicationId(medication.id)
    }

    // Dose Logs
    val allDoseLogs: Flow<List<DoseLog>> = dao.getAllDoseLogs()

    fun getDoseLogsForMedication(medicationId: Int): Flow<List<DoseLog>> =
        dao.getDoseLogsForMedication(medicationId)

    fun getDoseLogsInTimeRange(startTime: Long, endTime: Long): Flow<List<DoseLog>> =
        dao.getDoseLogsInTimeRange(startTime, endTime)

    suspend fun insertDoseLog(doseLog: DoseLog) {
        dao.insertDoseLog(doseLog)
        
        // Auto-decrease inventory if dose logged as TAKEN and inventory tracking is enabled
        if (doseLog.status.equals("TAKEN", ignoreCase = true)) {
            val med = dao.getMedicationById(doseLog.medicationId)
            if (med != null && med.inventoryEnabled) {
                val inv = dao.getInventoryForMedication(med.id)
                if (inv != null) {
                    val subtractValue = if (inv.stockType.equals("Doses", ignoreCase = true)) {
                        1.0
                    } else {
                        doseLog.actualDosage ?: med.dosageAmount
                    }
                    var newQty = inv.quantity - subtractValue
                    if (newQty < 0.0) newQty = 0.0
                    
                    var newVialCount = inv.vialCount
                    if (inv.isVial && newQty <= 0) {
                        // If peptide vial empties, check vials left
                        if (newVialCount > 0) {
                            newVialCount -= 1
                        }
                    }
                    dao.updateInventory(inv.copy(quantity = newQty, vialCount = newVialCount))
                }
            }
        }
    }

    suspend fun deleteDoseLogById(id: Int) {
        dao.deleteDoseLogById(id)
    }

    // Inventory
    val allInventory: Flow<List<Inventory>> = dao.getAllInventory()

    suspend fun getInventoryForMedication(medicationId: Int): Inventory? =
        dao.getInventoryForMedication(medicationId)

    fun observeInventoryForMedication(medicationId: Int): Flow<Inventory?> =
        dao.observeInventoryForMedication(medicationId)

    suspend fun updateInventory(inventory: Inventory) {
        dao.updateInventory(inventory)
    }

    // Label Scans
    val allLabelScans: Flow<List<LabelScan>> = dao.getAllLabelScans()

    suspend fun insertLabelScan(labelScan: LabelScan) {
        dao.insertLabelScan(labelScan)
    }

    // Theme Customizer
    val allThemes: Flow<List<ThemeEntity>> = dao.getAllThemes()
    val activeTheme: Flow<ThemeEntity?> = dao.getActiveThemeFlow()

    suspend fun getActiveThemeDirect(): ThemeEntity? = dao.getActiveThemeDirect()

    suspend fun saveTheme(name: String, jsonColors: String, isSelect: Boolean = false): Long {
        if (isSelect) {
            dao.deselectAllThemes()
        }
        val theme = ThemeEntity(name = name, jsonConfig = jsonColors, isSelected = isSelect)
        return dao.insertTheme(theme)
    }

    suspend fun selectTheme(id: Int) {
        dao.deselectAllThemes()
        dao.selectThemeById(id)
    }

    suspend fun deleteTheme(id: Int) {
        dao.deleteThemeById(id)
    }

    // Misc Stock
    val allMiscStock: Flow<List<MiscStock>> = dao.getAllMiscStock()

    suspend fun insertMiscStock(miscStock: MiscStock) {
        dao.insertMiscStock(miscStock)
    }

    suspend fun updateMiscStock(miscStock: MiscStock) {
        dao.updateMiscStock(miscStock)
    }

    suspend fun deleteMiscStock(miscStock: MiscStock) {
        dao.deleteMiscStock(miscStock)
    }

    // Biometrics
    val allBiometrics: Flow<List<BiometricEntry>> = dao.getAllBiometrics()

    fun getBiometricsInTimeRange(startTime: Long, endTime: Long): Flow<List<BiometricEntry>> =
        dao.getBiometricsInTimeRange(startTime, endTime)

    suspend fun insertBiometric(entry: BiometricEntry) = dao.insertBiometric(entry)

    suspend fun updateBiometric(entry: BiometricEntry) = dao.updateBiometric(entry)

    suspend fun deleteBiometricById(id: Int) = dao.deleteBiometricById(id)
}
