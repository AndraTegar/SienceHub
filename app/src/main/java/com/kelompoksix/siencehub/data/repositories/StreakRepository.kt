package com.kelompoksix.siencehub.data.repositories

import android.content.Context
import android.content.SharedPreferences
import com.kelompoksix.siencehub.data.models.TipeNotifikasi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object StreakRepository {

    private const val PREF_NAME = "siencehub_streak_prefs"
    private const val KEY_STREAK_COUNT = "streak_count"
    private const val KEY_LAST_ACTIVE_DATE = "last_active_date"

    private var prefs: SharedPreferences? = null
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private val _streakCount = MutableStateFlow(0)
    val streakCount: StateFlow<Int> = _streakCount.asStateFlow()

    private val _sudahBelajarHariIni = MutableStateFlow(false)
    val sudahBelajarHariIni: StateFlow<Boolean> = _sudahBelajarHariIni.asStateFlow()

    // Dipanggil di MainActivity dan Worker
    fun init(context: Context) {
        if (prefs == null) {
            prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        }
        cekStatusStreak()
    }

    // Mengecek apakah streak masih aktif, menunggu aktivitas hari ini, atau sudah hangus
    fun cekStatusStreak() {
        val sp = prefs ?: return
        val savedStreak = sp.getInt(KEY_STREAK_COUNT, 0)
        val lastDate = sp.getString(KEY_LAST_ACTIVE_DATE, "") ?: ""

        val hariIni = getTanggalOffset(0)
        val kemarin = getTanggalOffset(-1)

        when (lastDate) {
            hariIni -> {
                _streakCount.value = savedStreak
                _sudahBelajarHariIni.value = true
            }
            kemarin -> {
                _streakCount.value = savedStreak
                _sudahBelajarHariIni.value = false
            }
            else -> {
                // Terlewat lebih dari 1 hari (atau pengguna baru): streak reset ke 0
                _streakCount.value = 0
                _sudahBelajarHariIni.value = false
                sp.edit().putInt(KEY_STREAK_COUNT, 0).apply()
            }
        }
    }

    // Panggil fungsi ini saat user menyelesaikan kuis atau membaca materi
    fun catatAktivitasHariIni() {
        val sp = prefs ?: return
        val hariIni = getTanggalOffset(0)
        val kemarin = getTanggalOffset(-1)
        val lastDate = sp.getString(KEY_LAST_ACTIVE_DATE, "") ?: ""

        // Jika hari ini sudah tercatat, tidak perlu tambah streak lagi
        if (lastDate == hariIni) return

        val streakLama = sp.getInt(KEY_STREAK_COUNT, 0)
        val streakBaru = if (lastDate == kemarin) streakLama + 1 else 1

        sp.edit()
            .putInt(KEY_STREAK_COUNT, streakBaru)
            .putString(KEY_LAST_ACTIVE_DATE, hariIni)
            .apply()

        _streakCount.value = streakBaru
        _sudahBelajarHariIni.value = true

        // Kirim notifikasi pencapaian streak (sistem + NotifikasiScreen)
        NotifikasiRepository.tambahNotifikasi(
            judul = "Streak $streakBaru Hari Tercapai! 🔥",
            pesan = "Keren! Kamu konsisten belajar selama $streakBaru hari berturut-turut. Pertahankan besok!",
            tipe = TipeNotifikasi.STREAK
        )
    }

    private fun getTanggalOffset(offsetHari: Int): String {
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_YEAR, offsetHari)
        return dateFormat.format(calendar.time)
    }
}