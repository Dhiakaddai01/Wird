package com.wird.ibadah.system

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.wird.ibadah.MainActivity
import com.wird.ibadah.R
import com.wird.ibadah.data.WirdRepository
import com.wird.ibadah.model.NotificationSettings
import com.wird.ibadah.model.ReminderItem
import java.time.Instant
import java.util.concurrent.TimeUnit

object NotificationHelper {
    const val CHANNEL_REMINDERS = "wird_reminders"
    const val CHANNEL_NIGHT = "wird_night_worship"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"
    const val EXTRA_ROUTE = "extra_route"
    const val EXTRA_REMINDER_ID = "extra_reminder_id"

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val reminderChannel = NotificationChannel(
            CHANNEL_REMINDERS,
            context.getString(R.string.notif_channel_reminders_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notif_channel_reminders_desc)
        }
        val nightChannel = NotificationChannel(
            CHANNEL_NIGHT,
            context.getString(R.string.notif_channel_night_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.notif_channel_night_desc)
        }
        manager.createNotificationChannel(reminderChannel)
        manager.createNotificationChannel(nightChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun showNotification(
        context: Context,
        title: String,
        body: String,
        route: String = "home",
        notificationId: Int = System.currentTimeMillis().toInt()
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannels(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_ROUTE, route)
        }
        val pendingOpen = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(title.ifBlank { "تذكير وِرد" })
            .setContentText(body.ifBlank { "لديك تذكير جديد." })
            .setStyle(NotificationCompat.BigTextStyle().bigText(body.ifBlank { "لديك تذكير جديد." }))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingOpen)
            .build()
        return runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notif)
            true
        }.getOrDefault(false)
    }
}

object ReminderScheduler {
    fun scheduleReminder(context: Context, reminder: ReminderItem) {
        if (!reminder.enabled) return
        val triggerAtMillis = runCatching { Instant.parse(reminder.triggerAt).toEpochMilli() }.getOrNull() ?: return
        if (triggerAtMillis <= System.currentTimeMillis() - 60_000L) return

        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(NotificationHelper.EXTRA_TITLE, reminder.title)
            putExtra(NotificationHelper.EXTRA_BODY, reminder.body)
            putExtra(NotificationHelper.EXTRA_ROUTE, reminder.section)
            putExtra(NotificationHelper.EXTRA_REMINDER_ID, reminder.id)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            reminder.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val safeTrigger = triggerAtMillis.coerceAtLeast(System.currentTimeMillis() + 1000L)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, safeTrigger, pending)
        } else {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, safeTrigger, pending)
        }
    }

    fun cancelReminder(context: Context, reminderId: String) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, ReminderReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context,
            reminderId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pending)
    }

    fun syncPeriodicCategoryWorkers(context: Context, settings: NotificationSettings) {
        val wm = WorkManager.getInstance(context)
        for (kind in listOf("dhikr", "dua")) {
            val workName = "wird_routine_$kind"
            val cat = settings.categories[kind]
            if (!settings.enabled || cat == null || !cat.enabled || !cat.repeatEnabled) {
                wm.cancelUniqueWork(workName)
                continue
            }
            val interval = cat.intervalMinutes.coerceIn(15, 10080).toLong()
            val req = PeriodicWorkRequestBuilder<RoutineReminderWorker>(interval, TimeUnit.MINUTES)
                .setInitialDelay(interval, TimeUnit.MINUTES)
                .setInputData(
                    workDataOf(
                        NotificationHelper.EXTRA_TITLE to cat.title,
                        NotificationHelper.EXTRA_BODY to cat.body,
                        NotificationHelper.EXTRA_ROUTE to kind
                    )
                )
                .build()
            wm.enqueueUniquePeriodicWork(workName, ExistingPeriodicWorkPolicy.UPDATE, req)
        }
    }

    fun rescheduleAll(context: Context) {
        val repo = WirdRepository(context)
        val state = repo.loadAppState()
        if (state.preferences.notificationSettings.enabled) {
            state.reminders.filter { it.enabled }.forEach { scheduleReminder(context, it) }
        }
        syncPeriodicCategoryWorkers(context, state.preferences.notificationSettings)
    }
}

class RoutineReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val title = inputData.getString(NotificationHelper.EXTRA_TITLE).orEmpty()
        val body = inputData.getString(NotificationHelper.EXTRA_BODY).orEmpty()
        val route = inputData.getString(NotificationHelper.EXTRA_ROUTE) ?: "home"
        NotificationHelper.showNotification(applicationContext, title, body, route)
        return Result.success()
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(NotificationHelper.EXTRA_TITLE).orEmpty()
        val body = intent.getStringExtra(NotificationHelper.EXTRA_BODY).orEmpty()
        val route = intent.getStringExtra(NotificationHelper.EXTRA_ROUTE) ?: "home"
        val id = intent.getStringExtra(NotificationHelper.EXTRA_REMINDER_ID) ?: ""
        NotificationHelper.showNotification(
            context,
            title,
            body,
            route,
            id.hashCode()
        )
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            ReminderScheduler.rescheduleAll(context)
        }
    }
}
