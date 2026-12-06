package com.dosevault.app.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface DoseVaultDao {

    // Medications
    @Query("SELECT * FROM medications ORDER BY sortOrder ASC, name ASC")
    fun getAllMedications(): Flow<List<Medication>>

    @Query("SELECT * FROM medications WHERE id = :id")
    suspend fun getMedicationById(id: Int): Medication?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMedication(medication: Medication): Long

    @Update
    suspend fun updateMedication(medication: Medication)

    @Delete
    suspend fun deleteMedication(medication: Medication)


    // Dose Logs
    @Query("SELECT * FROM dose_logs ORDER BY scheduledTime DESC")
    fun getAllDoseLogs(): Flow<List<DoseLog>>

    @Query("SELECT * FROM dose_logs WHERE medicationId = :medicationId ORDER BY scheduledTime DESC")
    fun getDoseLogsForMedication(medicationId: Int): Flow<List<DoseLog>>

    @Query("SELECT * FROM dose_logs WHERE scheduledTime >= :startTime AND scheduledTime <= :endTime ORDER BY scheduledTime ASC")
    fun getDoseLogsInTimeRange(startTime: Long, endTime: Long): Flow<List<DoseLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDoseLog(doseLog: DoseLog): Long

    @Update
    suspend fun updateDoseLog(doseLog: DoseLog)

    @Query("DELETE FROM dose_logs WHERE id = :id")
    suspend fun deleteDoseLogById(id: Int)


    // Inventory
    @Query("SELECT * FROM inventory ORDER BY id DESC")
    fun getAllInventory(): Flow<List<Inventory>>

    @Query("SELECT * FROM inventory WHERE medicationId = :medicationId LIMIT 1")
    suspend fun getInventoryForMedication(medicationId: Int): Inventory?

    @Query("SELECT * FROM inventory WHERE medicationId = :medicationId LIMIT 1")
    fun observeInventoryForMedication(medicationId: Int): Flow<Inventory?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInventory(inventory: Inventory): Long

    @Update
    suspend fun updateInventory(inventory: Inventory)

    @Query("DELETE FROM inventory WHERE medicationId = :medicationId")
    suspend fun deleteInventoryByMedicationId(medicationId: Int)


    // Label Scans
    @Query("SELECT * FROM label_scans ORDER BY createdAt DESC")
    fun getAllLabelScans(): Flow<List<LabelScan>>

    @Query("SELECT * FROM label_scans WHERE medicationId = :medicationId")
    suspend fun getLabelScansForMedication(medicationId: Int): List<LabelScan>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLabelScan(labelScan: LabelScan): Long


    // Themes
    @Query("SELECT * FROM themes ORDER BY id DESC")
    fun getAllThemes(): Flow<List<ThemeEntity>>

    @Query("SELECT * FROM themes WHERE isSelected = 1 LIMIT 1")
    fun getActiveThemeFlow(): Flow<ThemeEntity?>

    @Query("SELECT * FROM themes WHERE isSelected = 1 LIMIT 1")
    suspend fun getActiveThemeDirect(): ThemeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTheme(themeEntity: ThemeEntity): Long

    @Update
    suspend fun updateTheme(themeEntity: ThemeEntity)

    @Query("UPDATE themes SET isSelected = 0")
    suspend fun deselectAllThemes()

    @Query("UPDATE themes SET isSelected = 1 WHERE id = :id")
    suspend fun selectThemeById(id: Int)

    @Query("DELETE FROM themes WHERE id = :id")
    suspend fun deleteThemeById(id: Int)

    // Misc Stock
    @Query("SELECT * FROM misc_stock ORDER BY name ASC")
    fun getAllMiscStock(): Flow<List<MiscStock>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMiscStock(miscStock: MiscStock): Long

    @Update
    suspend fun updateMiscStock(miscStock: MiscStock)

    @Delete
    suspend fun deleteMiscStock(miscStock: MiscStock)

    // Biometrics
    @Query("SELECT * FROM biometrics ORDER BY timestamp DESC")
    fun getAllBiometrics(): Flow<List<BiometricEntry>>

    @Query("SELECT * FROM biometrics WHERE timestamp >= :startTime AND timestamp <= :endTime ORDER BY timestamp ASC")
    fun getBiometricsInTimeRange(startTime: Long, endTime: Long): Flow<List<BiometricEntry>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBiometric(entry: BiometricEntry): Long

    @Update
    suspend fun updateBiometric(entry: BiometricEntry)

    @Query("DELETE FROM biometrics WHERE id = :id")
    suspend fun deleteBiometricById(id: Int)
}
