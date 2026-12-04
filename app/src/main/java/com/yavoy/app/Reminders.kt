package com.yavoy.app

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.yavoy.app.data.ReminderFreq
import com.yavoy.app.data.Store
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/** Recordatorio diario (WorkManager, como Spur) y aviso de fin del temporizador. */
object Reminders {
    private const val CHANNEL_ID = "ya_voy_suave"
    private const val WORK_DAILY = "ya_voy_daily"
    private const val WORK_TIMER = "ya_voy_timer"
    private const val NOTIF_DAILY = 1
    private const val NOTIF_TIMER = 2

    /** Programa (o reprograma) el recordatorio a la hora elegida; lo cancela si está apagado. */
    fun schedule(ctx: Context) {
        val d = Store(ctx).load()
        val wm = WorkManager.getInstance(ctx)
        if (!d.onboarded || !d.reminderOn) {
            wm.cancelUniqueWork(WORK_DAILY)
            return
        }
        val now = LocalDateTime.now()
        var next = now.toLocalDate().atTime(d.reminderHour, d.reminderMinute)
        if (!next.isAfter(now)) next = next.plusDays(1)
        val delay = Duration.between(now, next).toMinutes()
        val req = PeriodicWorkRequestBuilder<DailyReminderWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(delay, TimeUnit.MINUTES)
            .build()
        wm.enqueueUniquePeriodicWork(WORK_DAILY, ExistingPeriodicWorkPolicy.UPDATE, req)
    }

    fun scheduleTimerDone(ctx: Context, delayMillis: Long) {
        val req = OneTimeWorkRequestBuilder<TimerDoneWorker>()
            .setInitialDelay(delayMillis.coerceAtLeast(0), TimeUnit.MILLISECONDS)
            .build()
        WorkManager.getInstance(ctx).enqueueUniqueWork(WORK_TIMER, ExistingWorkPolicy.REPLACE, req)
    }

    fun cancelTimerDone(ctx: Context) {
        WorkManager.getInstance(ctx).cancelUniqueWork(WORK_TIMER)
        NotificationManagerCompat.from(ctx).cancel(NOTIF_TIMER)
    }

    fun canNotify(ctx: Context) = Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    /** ¿Toca recordar hoy según la frecuencia elegida? */
    fun isReminderDay(freq: ReminderFreq, date: LocalDate): Boolean = when (freq) {
        ReminderFreq.DAILY -> true
        ReminderFreq.WEEKDAYS -> date.dayOfWeek != DayOfWeek.SATURDAY && date.dayOfWeek != DayOfWeek.SUNDAY
        ReminderFreq.THREE -> date.dayOfWeek in setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)
    }

    private fun ensureChannel(ctx: Context) {
        val ch = NotificationChannel(CHANNEL_ID, ctx.getString(R.string.notif_channel), NotificationManager.IMPORTANCE_DEFAULT)
        ctx.getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
    }

    internal fun post(ctx: Context, id: Int, title: String, text: String) {
        if (!canNotify(ctx)) return
        ensureChannel(ctx)
        val open = PendingIntent.getActivity(
            ctx, id, Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(ctx, R.color.yv_notif))
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        @Suppress("MissingPermission")
        NotificationManagerCompat.from(ctx).notify(id, n)
    }

    internal const val DAILY_ID = NOTIF_DAILY
    internal const val TIMER_ID = NOTIF_TIMER
}

class DailyReminderWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val d = Store(applicationContext).load()
        val today = LocalDate.now()
        // Nada de insistir: si hoy ya practicó, o hoy no toca, no suena.
        if (!d.reminderOn || today.toEpochDay() in d.practiced || !Reminders.isReminderDay(d.reminderFreq, today)) {
            return Result.success()
        }
        val msgs = applicationContext.resources.getStringArray(R.array.reminders)
        val msg = msgs[(today.toEpochDay() % msgs.size).toInt()]
        Reminders.post(applicationContext, Reminders.DAILY_ID, applicationContext.getString(R.string.app_name), msg)
        return Result.success()
    }
}

class TimerDoneWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val c = applicationContext
        Reminders.post(c, Reminders.TIMER_ID, c.getString(R.string.notif_timer_title), c.getString(R.string.notif_timer_body))
        return Result.success()
    }
}
