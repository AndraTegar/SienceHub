package com.kelompoksix.siencehub.utils

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.kelompoksix.siencehub.data.models.TipeNotifikasi
import com.kelompoksix.siencehub.data.repositories.NotifikasiRepository
import com.kelompoksix.siencehub.data.repositories.StreakRepository

class StreakReminderWorker(
    context: Context,
    workerParams: WorkerParameters
) : Worker(context, workerParams) {

    override fun doWork(): Result {
        // Pastikan kedua repository terinisialisasi meski app dibuka dari background
        NotifikasiRepository.init(applicationContext)
        StreakRepository.init(applicationContext)

        val sudahBelajar = StreakRepository.sudahBelajarHariIni.value
        val streakSaatIni = StreakRepository.streakCount.value

        // Hanya kirim pengingat jika user BELUM belajar hari ini
        if (!sudahBelajar) {
            val (judul, pesan) = if (streakSaatIni > 0) {
                Pair(
                    "Jangan Biarkan Streak $streakSaatIni Harimu Putus! 🔥",
                    "Kamu belum belajar hari ini. Selesaikan 1 kuis singkat sebelum tengah malam!"
                )
            } else {
                Pair(
                    "Waktunya Mulai Streak Belajarmu! 🚀",
                    "Luangkan 5 menit hari ini untuk membaca materi atau kuis di ScienceHub."
                )
            }

            NotifikasiRepository.tambahNotifikasi(
                judul = judul,
                pesan = pesan,
                tipe = TipeNotifikasi.STREAK
            )
        }

        return Result.success()
    }
}