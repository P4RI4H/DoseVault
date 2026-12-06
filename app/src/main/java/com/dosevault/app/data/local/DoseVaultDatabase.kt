package com.dosevault.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        Medication::class,
        DoseLog::class,
        Inventory::class,
        LabelScan::class,
        ThemeEntity::class,
        MiscStock::class,
        BiometricEntry::class
    ],
    version = 11,
    exportSchema = false
)
abstract class DoseVaultDatabase : RoomDatabase() {
    abstract fun dao(): DoseVaultDao
}
