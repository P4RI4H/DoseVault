package com.dosevault.app.receiver

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.text.SimpleDateFormat
import java.util.Locale
import androidx.core.app.NotificationCompat
import com.dosevault.app.MainActivity
import com.dosevault.app.data.local.Medication
import com.dosevault.app.data.local.DoseReminder

class NotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val medId = intent.getIntExtra("med_id", 0)
        val medName = intent.getStringExtra("med_name") ?: "Medication"
        val dosage = intent.getDoubleExtra("med_dosage", 0.0)
        val unit = intent.getStringExtra("med_unit") ?: "dose"
        val extra = intent.getStringExtra("med_extra") ?: ""

        val mainIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            medId,
            mainIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notificationText = if (extra.isNotEmpty()) {
            "Time to take your $medName (Dosage: $dosage $unit) - $extra"
        } else {
            "Time to take your $medName (Dosage: $dosage $unit)"
        }

        val notification = NotificationCompat.Builder(context, "dosevault_reminders")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Medication Reminder 💊")
            .setContentText(notificationText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(notificationText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(medId, notification)
    }

    companion object {
        fun scheduleNotification(context: Context, med: Medication) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
            val intent = Intent(context, NotificationReceiver::class.java).apply {
                putExtra("med_id", med.id)
                putExtra("med_name", med.name)
                putExtra("med_dosage", med.dosageAmount)
                putExtra("med_unit", med.unit)
                putExtra("med_extra", med.extraInstructions)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                med.id,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            if (!med.notificationsEnabled) {
                alarmManager.cancel(pendingIntent)
                return
            }

            val parts = med.notificationTime.split(":")
            val hour = parts.getOrNull(0)?.toIntOrNull() ?: 8
            val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0

            val calendar = java.util.Calendar.getInstance().apply {
                timeInMillis = System.currentTimeMillis()
                set(java.util.Calendar.HOUR_OF_DAY, hour)
                set(java.util.Calendar.MINUTE, minute)
                set(java.util.Calendar.SECOND, 0)
                set(java.util.Calendar.MILLISECOND, 0)

                // If scheduled time has already passed today, set it for tomorrow
                if (timeInMillis <= System.currentTimeMillis()) {
                    add(java.util.Calendar.DAY_OF_YEAR, 1)
                }
            }

            try {
                // Parse multiple notification times
                val reminders = try {
                    val listType = object : com.google.gson.reflect.TypeToken<List<DoseReminder>>() {}.type
                    com.google.gson.Gson().fromJson<List<DoseReminder>>(med.notificationTimesJson, listType)
                } catch (e: Exception) {
                    // Fallback for old simple string list
                    try {
                        val listType = object : com.google.gson.reflect.TypeToken<List<String>>() {}.type
                        val strings = com.google.gson.Gson().fromJson<List<String>>(med.notificationTimesJson, listType)
                        strings.map { time -> DoseReminder(time, true) }
                    } catch (e2: Exception) {
                        listOf(DoseReminder(med.notificationTime, true))
                    }
                }

                reminders.forEachIndexed { index, reminder ->
                    if (!reminder.enabled) return@forEachIndexed

                    val timeStr = reminder.time
                    val parts = timeStr.split(":")
                    val hour = parts.getOrNull(0)?.toIntOrNull() ?: 8
                    val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0

                    val calendar = java.util.Calendar.getInstance().apply {
                        timeInMillis = System.currentTimeMillis()
                        set(java.util.Calendar.HOUR_OF_DAY, hour)
                        set(java.util.Calendar.MINUTE, minute)
                        set(java.util.Calendar.SECOND, 0)
                        set(java.util.Calendar.MILLISECOND, 0)

                        // If scheduled time has already passed today, set it for tomorrow
                        if (timeInMillis <= System.currentTimeMillis()) {
                            add(java.util.Calendar.DAY_OF_YEAR, 1)
                        }

                        // Check if it's a valid day for non-daily schedules
                        while (!isScheduledDay(this, med)) {
                            add(java.util.Calendar.DAY_OF_YEAR, 1)
                        }
                    }

                    val requestId = med.id * 100 + index
                    val pIntent = PendingIntent.getBroadcast(
                        context,
                        requestId,
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )

                    // Use setExactAndAllowWhileIdle for precise timing
                    try {
                        alarmManager.setExactAndAllowWhileIdle(
                            android.app.AlarmManager.RTC_WAKEUP,
                            calendar.timeInMillis,
                            pIntent
                        )
                    } catch (e: SecurityException) {
                        alarmManager.set(
                            android.app.AlarmManager.RTC_WAKEUP,
                            calendar.timeInMillis,
                            pIntent
                        )
                    }
                }
            } catch (e: Exception) {
                // Fallback logic
            }
        }

        private fun isScheduledDay(calendar: java.util.Calendar, med: Medication): Boolean {
            return when (med.scheduleType) {
                "DAILY", "HOURS", "PRN" -> true
                "WEEKLY" -> {
                    val dayOfWeek = SimpleDateFormat("EEEE", Locale.US).format(calendar.time)
                    med.weeklyDays.split(",").any { it.trim().equals(dayOfWeek, ignoreCase = true) }
                }
                "INTERVAL" -> {
                    // This is complex for a simple receiver without start date. 
                    // Usually we'd need a startDate in Medication entity.
                    // For now, assume every X days is valid.
                    true 
                }
                else -> true
            }
        }

        fun cancelNotification(context: Context, medId: Int) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
            val intent = Intent(context, NotificationReceiver::class.java)
            // Cancel up to 10 possible reminder slots
            for (i in 0 until 10) {
                val pendingIntent = PendingIntent.getBroadcast(
                    context,
                    medId * 100 + i,
                    intent,
                    PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
                )
                if (pendingIntent != null) {
                    alarmManager.cancel(pendingIntent)
                }
            }
        }
    }
}
