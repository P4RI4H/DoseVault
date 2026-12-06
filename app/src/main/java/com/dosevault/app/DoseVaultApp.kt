package com.dosevault.app

import android.app.Application
import androidx.room.Room
import com.dosevault.app.data.local.DoseVaultDatabase
import com.dosevault.app.data.repository.MedicationRepository

class DoseVaultApp : Application() {

    lateinit var repository: MedicationRepository
        private set

    override fun onCreate() {
        super.onCreate()

        // Load local drug list for OCR and matching
        com.dosevault.app.util.DrugListHelper.loadDrugList(this)

        // Create notification channel for medication reminders
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val channel = android.app.NotificationChannel(
                "dosevault_reminders",
                "Medication Reminders",
                android.app.NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Reminders to take scheduled medications"
            }
            val manager = getSystemService(android.content.Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
            manager.createNotificationChannel(channel)
        }

        // Create the single Room database instance
        val db = Room.databaseBuilder(
            applicationContext,
            DoseVaultDatabase::class.java,
            "dosevault_db"
        )
        .fallbackToDestructiveMigration() // Simple auto migration for development
        .build()

        repository = MedicationRepository(db.dao())
    }
}
