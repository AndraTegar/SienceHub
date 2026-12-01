package com.kelompoksix.siencehub.data.repositories

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.kelompoksix.siencehub.data.models.LearningStats
import com.kelompoksix.siencehub.data.models.Notifikasi
import com.kelompoksix.siencehub.data.models.TargetAksiNotifikasi
import com.kelompoksix.siencehub.data.models.TipeNotifikasi
import com.kelompoksix.siencehub.utils.AppSettingsManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.util.UUID

object NotifikasiRepository {

    private const val PREF_NAME = "sciencehub_notifications_v2"
    private const val KEY_ITEMS = "saved_notifications_json"
    private const val KEY_DISMISSED = "dismissed_notification_ids"

    private var appContext: Context? = null
    private var initialized = false
    private val dismissedIds = mutableSetOf<String>()

    private fun defaultNotifications(): List<Notifikasi> = listOf(
        Notifikasi(
            id = "welcome_kompas_geo",
            judul = "Baru: Lab Kompas & Medan Magnet Bumi",
            pesan = "Eksperimen ke-6 Mapel Geografi kini tersedia. Uji arah azimuth & medan geomagnetik langsung pakai sensor HP.",
            waktu = "Baru",
            isDibaca = false,
            tipe = TipeNotifikasi.EKSPERIMEN,
            labelAksi = "Coba Sensor Kompas",
            targetAksi = TargetAksiNotifikasi.BUKA_KOMPAS_GEOGRAFI
        ),
        Notifikasi(
            id = "welcome_materi",
            judul = "Materi & Evaluasi 6 Mapel Lengkap",
            pesan = "Seluruh 6 mata pelajaran dilengkapi 5 bab bertahap dan kuis evaluasi berwaktu.",
            waktu = "Hari ini",
            isDibaca = false,
            tipe = TipeNotifikasi.MATERI,
            labelAksi = "Lanjut Materi",
            targetAksi = TargetAksiNotifikasi.LANJUT_MATERI
        ),
        Notifikasi(
            id = "welcome_tantangan_kuis",
            judul = "Tantangan Kuis Sains Cepat",
            pesan = "Kumpulkan +20 XP untuk setiap jawaban benar dan naikkan posisimu di Leaderboard.",
            waktu = "Kemarin",
            isDibaca = true,
            tipe = TipeNotifikasi.KUIS,
            labelAksi = "Mulai Kuis",
            targetAksi = TargetAksiNotifikasi.MULAI_KUIS,
            payload = "Biologi"
        )
    )

    private val _notifikasiList = MutableStateFlow<List<Notifikasi>>(defaultNotifications())
    val notifikasiList: StateFlow<List<Notifikasi>> = _notifikasiList.asStateFlow()

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    @Synchronized
    fun init(context: Context) {
        appContext = context.applicationContext
        if (initialized) return
        initialized = true

        val sp = prefs(context)
        dismissedIds.clear()
        dismissedIds.addAll(sp.getStringSet(KEY_DISMISSED, emptySet()).orEmpty())

        val rawJson = sp.getString(KEY_ITEMS, null)
        if (!rawJson.isNullOrBlank()) {
            val loaded = parseJsonList(rawJson).filterNot { it.id in dismissedIds }
            if (loaded.isNotEmpty()) {
                _notifikasiList.value = loaded
                return
            }
        }
        val initial = defaultNotifications().filterNot { it.id in dismissedIds }
        _notifikasiList.value = initial
        persistCurrent()
    }

    fun syncSmartNotifications(context: Context, stats: LearningStats) {
        init(context)
        if (!AppSettingsManager.isNotificationsEnabled) return

        val today = LocalDate.now().toString()
        val studiedToday = LocalLearningRepository.hasCompletedStudyToday(context)

        // 1. Pengingat interaktif jaga target belajar harian jika hari ini belum menuntaskan bab/kuis
        val dailyGoalId = "smart_daily_goal_$today"
        if (!studiedToday && dailyGoalId !in dismissedIds) {
            val streak = stats.streakDays.coerceAtLeast(1)
            upsertById(
                Notifikasi(
                    id = dailyGoalId,
                    judul = if (streak > 1) "Jaga Streak $streak Harimu Tetap Kuat" else "Target Belajar Hari Ini",
                    pesan = "Selesaikan minimal 1 bab materi atau 1 sesi kuis hari ini untuk menambah XP harianmu.",
                    waktu = "Hari ini",
                    isDibaca = false,
                    tipe = TipeNotifikasi.STREAK,
                    labelAksi = "Lanjut Belajar",
                    targetAksi = TargetAksiNotifikasi.LANJUT_MATERI
                )
            )
        }

        // 2. Pengingat materi yang hampir selesai (misal 3/5 atau 4/5 bab)
        val almostDoneTopic = MateriRepository.getDaftarTopik().firstOrNull { topik ->
            val done = stats.completedChaptersByTopic[topik.id]?.size ?: 0
            topik.daftarBab.isNotEmpty() && done in (topik.daftarBab.size - 2) until topik.daftarBab.size
        }
        if (almostDoneTopic != null) {
            val done = stats.completedChaptersByTopic[almostDoneTopic.id]?.size ?: 0
            val sisa = almostDoneTopic.daftarBab.size - done
            val almostId = "smart_almost_${almostDoneTopic.id}_$done"
            if (almostId !in dismissedIds) {
                upsertById(
                    Notifikasi(
                        id = almostId,
                        judul = "Tinggal $sisa Bab Lagi: ${almostDoneTopic.judul}",
                        pesan = "Progresmu sudah $done/${almostDoneTopic.daftarBab.size} bab. Tuntaskan sekarang untuk membuka lencana Penjelajah Sains.",
                        waktu = "Rekomendasi",
                        isDibaca = false,
                        tipe = TipeNotifikasi.MATERI,
                        labelAksi = "Buka Materi",
                        targetAksi = TargetAksiNotifikasi.LANJUT_MATERI,
                        payload = almostDoneTopic.judul
                    )
                )
            }
        }
    }

    private fun upsertById(item: Notifikasi) {
        val current = _notifikasiList.value
        if (current.any { it.id == item.id }) return
        _notifikasiList.value = listOf(item) + current
        persistCurrent()
    }

    fun tambahNotifikasi(
        judul: String,
        pesan: String,
        tipe: TipeNotifikasi = TipeNotifikasi.INFO,
        waktu: String = "Baru saja",
        labelAksi: String? = null,
        targetAksi: TargetAksiNotifikasi = TargetAksiNotifikasi.NONE,
        payload: String? = null
    ) {
        if (!AppSettingsManager.isNotificationsEnabled) return
        val existing = _notifikasiList.value
        if (existing.firstOrNull()?.let { it.judul == judul && it.pesan == pesan } == true) {
            return
        }
        val itemBaru = Notifikasi(
            id = UUID.randomUUID().toString(),
            judul = judul,
            pesan = pesan,
            waktu = waktu,
            isDibaca = false,
            tipe = tipe,
            labelAksi = labelAksi,
            targetAksi = targetAksi,
            payload = payload
        )
        _notifikasiList.value = listOf(itemBaru) + existing
        persistCurrent()
    }

    fun tandaiDibaca(id: String) {
        _notifikasiList.value = _notifikasiList.value.map { notif ->
            if (notif.id == id) notif.copy(isDibaca = true) else notif
        }
        persistCurrent()
    }

    fun tandaiSemuaDibaca() {
        _notifikasiList.value = _notifikasiList.value.map { notif ->
            notif.copy(isDibaca = true)
        }
        persistCurrent()
    }

    fun hapusNotifikasi(id: String) {
        dismissedIds += id
        _notifikasiList.value = _notifikasiList.value.filter { it.id != id }
        persistCurrent()
    }

    fun getJumlahBelumDibaca(): Int {
        return _notifikasiList.value.count { !it.isDibaca }
    }

    @Synchronized
    fun resetForUser(context: Context) {
        appContext = context.applicationContext
        dismissedIds.clear()
        initialized = false
        prefs(context).edit { clear() }
        _notifikasiList.value = defaultNotifications()
    }

    private fun persistCurrent() {
        val ctx = appContext ?: return
        val arr = JSONArray()
        _notifikasiList.value.take(40).forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("judul", item.judul)
                    put("pesan", item.pesan)
                    put("waktu", item.waktu)
                    put("isDibaca", item.isDibaca)
                    put("tipe", item.tipe.name)
                    put("labelAksi", item.labelAksi ?: "")
                    put("targetAksi", item.targetAksi.name)
                    put("payload", item.payload ?: "")
                }
            )
        }
        prefs(ctx).edit {
            putString(KEY_ITEMS, arr.toString())
            putStringSet(KEY_DISMISSED, dismissedIds.toSet())
        }
    }

    private fun parseJsonList(raw: String): List<Notifikasi> {
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val tipe = runCatching {
                        TipeNotifikasi.valueOf(obj.optString("tipe", TipeNotifikasi.INFO.name))
                    }.getOrDefault(TipeNotifikasi.INFO)
                    val target = runCatching {
                        TargetAksiNotifikasi.valueOf(obj.optString("targetAksi", TargetAksiNotifikasi.NONE.name))
                    }.getOrDefault(TargetAksiNotifikasi.NONE)
                    val label = obj.optString("labelAksi", "").takeIf { it.isNotBlank() }
                    val payload = obj.optString("payload", "").takeIf { it.isNotBlank() }

                    add(
                        Notifikasi(
                            id = obj.optString("id", UUID.randomUUID().toString()),
                            judul = obj.optString("judul", ""),
                            pesan = obj.optString("pesan", ""),
                            waktu = obj.optString("waktu", "Baru saja"),
                            isDibaca = obj.optBoolean("isDibaca", false),
                            tipe = tipe,
                            labelAksi = label,
                            targetAksi = target,
                            payload = payload
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
