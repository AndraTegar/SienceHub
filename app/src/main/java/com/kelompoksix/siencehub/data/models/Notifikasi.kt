package com.kelompoksix.siencehub.data.models

enum class TipeNotifikasi {
    STREAK,
    MATERI,
    KUIS,
    EKSPERIMEN,
    INFO
}

enum class TargetAksiNotifikasi {
    NONE,
    LANJUT_MATERI,
    MULAI_KUIS,
    BUKA_EKSPERIMEN,
    BUKA_KOMPAS_GEOGRAFI,
    LIHAT_PENCAPAIAN,
    LIHAT_LEADERBOARD
}

data class Notifikasi(
    val id: String,
    val judul: String,
    val pesan: String,
    val waktu: String,
    val isDibaca: Boolean = false,
    val tipe: TipeNotifikasi = TipeNotifikasi.INFO,
    val labelAksi: String? = null,
    val targetAksi: TargetAksiNotifikasi = TargetAksiNotifikasi.NONE,
    val payload: String? = null
)
