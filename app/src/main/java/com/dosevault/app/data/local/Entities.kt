package com.dosevault.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "medications")
data class Medication(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val type: String, // Prescription, OTC, Peptide, Supplement, Custom
    val dosageAmount: Double, // numeric amount for math subtraction (e.g., 2.0 or 250.0)
    val unit: String, // mg, mcg, mL, IU, tablets, capsules, custom
    val scheduleType: String, // DAILY, HOURS, WEEKLY, INTERVAL, PRN
    val intervalHours: Int = 24, // for Every X hours
    val weeklyDays: String = "", // e.g. "Monday,Wednesday,Friday"
    val customIntervalDays: Int = 1, // e.g., every 3 days
    val prnInstructions: String = "", // text for PRN meds
    val missedDoseInstructions: String? = null,
    val inventoryEnabled: Boolean = false,
    val calendarSyncEnabled: Boolean = false,
    val labelImagePath: String? = null,
    val frequencyTimes: Int = 1, // e.g. 1 for 1x, 2 for 2x, etc.
    val extraInstructions: String = "", // e.g., "in the morning", "in the evening", etc.
    val sortOrder: Int = 0,
    val pillFrontImagePath: String? = null,
    val pillBackImagePath: String? = null,
    val notificationsEnabled: Boolean = false,
    val notificationTime: String = "08:00",
    val notificationTimesJson: String = "[{\"time\":\"08:00\",\"enabled\":true}]", // JSON holding List<DoseReminder>
    val color: String = "#00796B", // Default color
    val cycleEnabled: Boolean = false,
    val cycleStartDate: Long? = null,
    val cycleDurationValue: Int = 1,
    val cycleDurationUnit: String = "Weeks", // Days, Weeks
    val cycleWeeksOn: Int = 4,
    val cycleWeeksOff: Int = 0,
    val autoStartCycle: Boolean = true
)

data class DoseReminder(val time: String, val enabled: Boolean)

@Entity(tableName = "dose_logs")
data class DoseLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val medicationId: Int,
    val scheduledTime: Long, // timestamp when dosage was due
    val takenTime: Long? = null, // timestamp when user logged it
    val status: String, // TAKEN, MISSED, SKIPPED
    val doseNumber: Int = 1, // Which dose of the day this is (1, 2, 3...)
    val notes: String? = null, // Optional user notes
    val actualDosage: Double? = null // To track titration/adjustments
)

@Entity(tableName = "inventory")
data class Inventory(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val medicationId: Int,
    val quantity: Double, // current stock level (total doses or calculated amount)
    val unit: String, // standard unit matching medication
    val lowStockThreshold: Double, // threshold to alert user
    val isVial: Boolean = false, // peptide vial or typical vial
    val vialCount: Int = 1, // number of vials
    val stockType: String = "Doses", // Doses, Pills, Vials
    val vialsJson: String? = null // JSON holding List<VialSupply>
)

@Entity(tableName = "label_scans")
data class LabelScan(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val medicationId: Int? = null,
    val imagePath: String,
    val extractedText: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "themes")
data class ThemeEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val jsonConfig: String, // holding theme color configurations as a JSON string
    val isSelected: Boolean = false
)

@Entity(tableName = "misc_stock")
data class MiscStock(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val quantity: Int,
    val threshold: Int
)

@Entity(tableName = "biometrics")
data class BiometricEntry(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val type: String, // Weight, Glucose, Blood Pressure, Heart Rate, etc.
    val value1: Double, // Main value (e.g., Weight, Glucose, Systolic)
    val value2: Double? = null, // Secondary value (e.g., Diastolic)
    val unit: String, // kg, lbs, mg/dL, mmHg, bpm, etc.
    val timestamp: Long = System.currentTimeMillis(),
    val notes: String? = null
)
