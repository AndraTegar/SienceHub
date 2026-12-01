package com.kelompoksix.siencehub.utils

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
import com.kelompoksix.siencehub.MainActivity
import com.kelompoksix.siencehub.R
import com.kelompoksix.siencehub.data.models.TargetAksiNotifikasi
import com.kelompoksix.siencehub.data.models.TipeNotifikasi
import com.kelompoksix.siencehub.data.repositories.LocalLearningRepository
import com.kelompoksix.siencehub.data.repositories.NotifikasiRepository
import java.util.Calendar

object StreakReminderScheduler {
    const val CHANNEL_ID = "sciencehub_streak_reminder_channel"
    private const val ACTION_DAILY_REMINDER = "com.kelompoksix.siencehub.ACTION_DAILY_STREAK_REMINDER"
    private const val ALARM_REQUEST_CODE = 4601
    private const val NOTIFICATION_ID_DAILY = 7101
    private var testVariantCounter = 0

    fun ensureNotificationChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Pengingat Belajar & Streak",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Pengingat harian agar streak belajar sains tidak terputus"
            enableVibration(true)
        }
        manager.createNotificationChannel(channel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun scheduleDailyReminder(context: Context, hourOfDay: Int = 19, minute: Int = 0) {
        val appCtx = context.applicationContext
        AppSettingsManager.init(appCtx)
        ensureNotificationChannel(appCtx)

        if (!AppSettingsManager.isNotificationsEnabled) {
            cancelDailyReminder(appCtx)
            return
        }

        val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = buildAlarmPendingIntent(appCtx)

        val targetCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hourOfDay)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            targetCal.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pendingIntent
        )
    }

    fun cancelDailyReminder(context: Context) {
        val appCtx = context.applicationContext
        val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(buildAlarmPendingIntent(appCtx))
    }

    /**
     * Mengirim notifikasi sistem langsung untuk keperluan uji coba / demo dari Pengaturan.
     * Setiap ketukan bergantian menampilkan variasi pesan pengingat ala Duolingo.
     */
    fun sendTestReminderNotification(context: Context): Boolean {
        val appCtx = context.applicationContext
        ensureNotificationChannel(appCtx)
        if (!hasNotificationPermission(appCtx)) return false

        val stats = LocalLearningRepository.getStats(appCtx)
        val streak = stats.streakDays.coerceAtLeast(1)
        val variant = testVariantCounter % 3
        testVariantCounter++

        val (title, body, actionLabel) = when (variant) {
            0 -> Triple(
                "Streak $streak harimu hampir terputus!",
                "Jangan biarkan konsistensimu kembali ke nol. Luangkan 3 menit di SienceHub sebelum hari berakhir.",
                "Jaga Streak"
            )
            1 -> Triple(
                "Kamu belum menyelesaikan latihan hari ini",
                "1 bab materi singkat atau kuis evaluasi cepat sudah cukup untuk mengamankan progres harianmu.",
                "Mulai Belajar"
            )
            else -> Triple(
                "Eksperimen Baru: Kompas & Medan Magnet Bumi",
                "Putar HP kamu untuk menguji sensor Magnetometer secara langsung di Laboratorium Geografi.",
                "Buka Lab"
            )
        }

        postSystemNotification(
            context = appCtx,
            notificationId = NOTIFICATION_ID_DAILY + 10 + variant,
            title = title,
            body = body,
            actionText = actionLabel
        )

        NotifikasiRepository.init(appCtx)
        NotifikasiRepository.tambahNotifikasi(
            judul = title,
            pesan = body,
            tipe = if (variant == 2) TipeNotifikasi.EKSPERIMEN else TipeNotifikasi.STREAK,
            waktu = "Baru saja",
            labelAksi = actionLabel,
            targetAksi = if (variant == 2) TargetAksiNotifikasi.BUKA_KOMPAS_GEOGRAFI else TargetAksiNotifikasi.LANJUT_MATERI
        )
        return true
    }

    internal fun handleScheduledAlarm(context: Context) {
        val appCtx = context.applicationContext
        AppSettingsManager.init(appCtx)
        if (!AppSettingsManager.isNotificationsEnabled) return
        if (!hasNotificationPermission(appCtx)) return

        val loggedInToday = LocalLearningRepository.hasLoginToday(appCtx)
        val studiedToday = LocalLearningRepository.hasCompletedStudyToday(appCtx)
        if (loggedInToday && studiedToday) return

        val stats = LocalLearningRepository.getStats(appCtx)
        val (title, body) = when {
            !loggedInToday && stats.streakDays > 0 -> Pair(
                "Streak ${stats.streakDays} harimu hampir padam!",
                "Kamu belum login hari ini. Buka SienceHub sebentar agar streak ${stats.streakDays} harimu tetap aman."
            )
            !loggedInToday -> Pair(
                "Belum mampir ke SienceHub hari ini?",
                "Yuk mulai streak hari ke-1 kamu lewat 1 bab singkat atau simulasi sains interaktif."
            )
            else -> Pair(
                "Kunci target belajarmu malam ini",
                "Kamu sudah hadir hari ini—selesaikan 1 bab atau kuis cepat untuk menambah XP."
            )
        }

        ensureNotificationChannel(appCtx)
        postSystemNotification(
            context = appCtx,
            notificationId = NOTIFICATION_ID_DAILY,
            title = title,
            body = body,
            actionText = "Buka SienceHub"
        )
    }

    private fun postSystemNotification(
        context: Context,
        notificationId: Int,
        title: String,
        body: String,
        actionText: String
    ) {
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.sience_app)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .addAction(0, actionText, contentPendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }

    private fun buildAlarmPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, StreakReminderReceiver::class.java).apply {
            action = ACTION_DAILY_REMINDER
        }
        return PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

class StreakReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            Intent.ACTION_BOOT_COMPLETED -> {
                StreakReminderScheduler.scheduleDailyReminder(context)
            }
            else -> {
                StreakReminderScheduler.handleScheduledAlarm(context)
            }
        }
    }
}
