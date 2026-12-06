package com.dosevault.app.data.local

import com.google.gson.annotations.SerializedName

/**
 * A wrapper class to hold all app data for backup and migration.
 */
data class AppBackup(
    @SerializedName("medications") val medications: List<Medication>?,
    @SerializedName("dose_logs") val doseLogs: List<DoseLog>?,
    @SerializedName("inventories") val inventories: List<Inventory>?,
    @SerializedName("misc_stock") val miscStock: List<MiscStock>?,
    @SerializedName("biometrics") val biometrics: List<BiometricEntry>?,
    @SerializedName("backup_timestamp") val backupTimestamp: Long = System.currentTimeMillis(),
    @SerializedName("version") val version: Int = 2
)
