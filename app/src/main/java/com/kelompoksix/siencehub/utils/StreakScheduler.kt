package com.kelompoksix.siencehub.utils


import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.Calendar
import java.util.concurrent.TimeUnit

object StreakScheduler {

    private const val WORK_NAME = "siencehub_daily_streak_reminder"

    // Jadwalkan pengingat setiap hari pada jam tertentu (default 19:00)
    fun jadwalkanPengingatHarian(context: Context, jam: Int = 19, menit: Int = 0) {
        val sekarang = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, jam)
            set(Calendar.MINUTE, menit)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        // Jika jam target hari ini sudah lewat, jadwalkan mulai besok
        if (target.before(sekarang)) {
            target.add(Calendar.DAY_OF_YEAR, 1)
        }

        val initialDelayMs = target.timeInMillis - sekarang.timeInMillis

        val dailyRequest = PeriodicWorkRequestBuilder<StreakReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(initialDelayMs, TimeUnit.MILLISECONDS)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            dailyRequest
        )
    }

    // KHUSUS TESTING: Memicu notifikasi pengingat dalam 5 detik tanpa menunggu jam 19:00
    fun testPengingatSekarang(context: Context) {
        val testRequest = OneTimeWorkRequestBuilder<StreakReminderWorker>()
            .setInitialDelay(5, TimeUnit.SECONDS)
            .build()

        WorkManager.getInstance(context).enqueue(testRequest)
    }
}