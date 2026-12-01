package com.kelompoksix.siencehub.data.repositories

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.kelompoksix.siencehub.R
import com.kelompoksix.siencehub.data.models.BabMateri
import com.kelompoksix.siencehub.data.models.BlokKonten
import com.kelompoksix.siencehub.data.models.IsiBab
import com.kelompoksix.siencehub.data.models.SoalMini
import com.kelompoksix.siencehub.data.models.TopikMateri

/**
 * Mengelola sinkronisasi satu arah (Read-Only bagi user) untuk koleksi `materi` dan `isi_bab` di Cloud Firestore.
 * - Jika koleksi `materi` di Firestore masih kosong saat inisialisasi awal, seluruh 6 mapel & 30 bab
 *   diunggah sekaligus dalam 1 transaksi WriteBatch.
 * - Setelah dokumen terbuat di Firestore, aplikasi hanya membaca (read) dari Firestore dan menggunakan
 *   data lokal sebagai cadangan ketika offline.
 */
object FirestoreMateriSync {
    private const val COLLECTION_MATERI = "materi"
    private const val SUBCOLLECTION_ISI_BAB = "isi_bab"

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    @Volatile
    private var syncInProgress = false

    @Volatile
    private var syncedOnce = false

    fun syncAndSeedIfNeeded(forceRefresh: Boolean = false) {
        if (syncInProgress) return
        if (syncedOnce && !forceRefresh) return

        syncInProgress = true
        db.collection(COLLECTION_MATERI)
            .orderBy("urutan", Query.Direction.ASCENDING)
            .get()
            .addOnSuccessListener { snapshot ->
                if (!snapshot.isEmpty) {
                    val cloudTopics = snapshot.documents.mapNotNull { doc ->
                        parseTopikDocument(doc.id, doc.data)
                    }
                    if (cloudTopics.isNotEmpty()) {
                        MateriRepository.updateFromCloud(cloudTopics)
                    }
                    syncedOnce = true
                    syncInProgress = false
                } else if (auth.currentUser != null) {
                    seedInitialCurriculumToFirestore(
                        onDone = {
                            syncedOnce = true
                            syncInProgress = false
                        }
                    )
                } else {
                    syncInProgress = false
                }
            }
            .addOnFailureListener {
                syncInProgress = false
            }
    }

    fun fetchIsiBab(
        topikId: String,
        babId: Int,
        onLoaded: (IsiBab) -> Unit
    ) {
        // Cek cache cloud terlebih dahulu
        IsiBabRepository.getCachedCloudBab(topikId, babId)?.let { cached ->
            onLoaded(cached)
            return
        }

        db.collection(COLLECTION_MATERI)
            .document(topikId)
            .collection(SUBCOLLECTION_ISI_BAB)
            .document(babId.toString())
            .get()
            .addOnSuccessListener { doc ->
                if (doc.exists()) {
                    val parsed = parseIsiBabDocument(doc.data)
                    if (parsed != null) {
                        IsiBabRepository.cacheCloudBab(topikId, babId, parsed)
                        onLoaded(parsed)
                    }
                }
            }
    }

    private fun seedInitialCurriculumToFirestore(onDone: () -> Unit) {
        val defaultTopics = MateriRepository.getDefaultDaftarTopik()
        val batch = db.batch()

        defaultTopics.forEachIndexed { index, topik ->
            val topikDocRef = db.collection(COLLECTION_MATERI).document(topik.id)
            val daftarBabSerialized = topik.daftarBab.map { bab ->
                mapOf(
                    "id" to bab.id,
                    "judulBab" to bab.judulBab,
                    "durasi" to bab.durasi
                )
            }

            val topikPayload = mapOf(
                "id" to topik.id,
                "judul" to topik.judul,
                "kategori" to topik.kategori,
                "urutan" to index,
                "jumlahBab" to topik.daftarBab.size,
                "daftarBab" to daftarBabSerialized
            )
            batch.set(topikDocRef, topikPayload)

            // Simpan seluruh isi bab (1..5) ke subkoleksi `isi_bab`
            topik.daftarBab.forEach { bab ->
                val isi = IsiBabRepository.getDefaultIsiBab(topik.id, bab.id) ?: return@forEach
                val babDocRef = topikDocRef
                    .collection(SUBCOLLECTION_ISI_BAB)
                    .document(bab.id.toString())

                val blokSerialized = isi.blok.map { blok -> serializeBlok(blok) }
                val kuisSerialized = isi.kuis.map { soal ->
                    mapOf(
                        "pertanyaan" to soal.pertanyaan,
                        "opsi" to soal.opsi,
                        "jawabanBenar" to soal.jawabanBenar,
                        "pembahasan" to soal.pembahasan
                    )
                }

                val babPayload = mapOf(
                    "topikId" to topik.id,
                    "babId" to bab.id,
                    "judulBab" to bab.judulBab,
                    "durasi" to bab.durasi,
                    "blok" to blokSerialized,
                    "kuis" to kuisSerialized
                )
                batch.set(babDocRef, babPayload)
            }
        }

        batch.commit()
            .addOnSuccessListener {
                onDone()
            }
            .addOnFailureListener {
                onDone()
            }
    }

    private fun parseTopikDocument(docId: String, data: Map<String, Any>?): TopikMateri? {
        if (data == null) return null
        val judul = data["judul"] as? String ?: return null
        val kategori = data["kategori"] as? String ?: return null
        val rawBabList = data["daftarBab"] as? List<*> ?: emptyList<Any>()

        val daftarBab = rawBabList.mapNotNull { entry ->
            val map = entry as? Map<*, *> ?: return@mapNotNull null
            val id = (map["id"] as? Number)?.toInt() ?: return@mapNotNull null
            val judulBab = map["judulBab"] as? String ?: return@mapNotNull null
            val durasi = map["durasi"] as? String ?: "15 menit"
            BabMateri(
                id = id,
                judulBab = judulBab,
                durasi = durasi,
                sudahSelesai = false
            )
        }

        if (daftarBab.isEmpty()) return null
        return TopikMateri(
            id = (data["id"] as? String)?.ifBlank { docId } ?: docId,
            judul = judul,
            kategori = kategori,
            daftarBab = daftarBab
        )
    }

    private fun parseIsiBabDocument(data: Map<String, Any>?): IsiBab? {
        if (data == null) return null
        val rawBlokList = data["blok"] as? List<*> ?: emptyList<Any>()
        val rawKuisList = data["kuis"] as? List<*> ?: emptyList<Any>()

        val blokList = rawBlokList.mapNotNull { entry ->
            val map = entry as? Map<*, *> ?: return@mapNotNull null
            val tipe = map["tipe"] as? String ?: return@mapNotNull null
            val judul = (map["judul"] as? String)?.takeIf { it.isNotBlank() }
            val teks = map["teks"] as? String ?: ""
            val keterangan = (map["keterangan"] as? String)?.takeIf { it.isNotBlank() }
            val gambarKey = (map["gambar"] as? String)?.takeIf { it.isNotBlank() }
            val drawableRes = gambarKey?.let { keyToDrawableRes(it) }

            when (tipe) {
                "TeksGambar" -> BlokKonten.TeksGambar(teks = teks, gambar = drawableRes)
                "Rumus" -> BlokKonten.Rumus(judul = judul ?: "Rumus", isi = teks, gambar = drawableRes)
                "Gambar" -> drawableRes?.let { BlokKonten.Gambar(gambar = it, keterangan = keterangan) }
                "Paragraf" -> BlokKonten.Paragraf(judul = judul, teks = teks)
                else -> null
            }
        }

        val kuisList = rawKuisList.mapNotNull { entry ->
            val map = entry as? Map<*, *> ?: return@mapNotNull null
            val pertanyaan = map["pertanyaan"] as? String ?: return@mapNotNull null
            val opsi = (map["opsi"] as? List<*>)?.mapNotNull { it as? String } ?: return@mapNotNull null
            if (opsi.isEmpty()) return@mapNotNull null
            val jawabanBenar = (map["jawabanBenar"] as? Number)?.toInt() ?: 0
            val pembahasan = map["pembahasan"] as? String ?: ""
            SoalMini(
                pertanyaan = pertanyaan,
                opsi = opsi,
                jawabanBenar = jawabanBenar,
                pembahasan = pembahasan
            )
        }

        if (blokList.isEmpty()) return null
        return IsiBab(blok = blokList, kuis = kuisList)
    }

    private fun serializeBlok(blok: BlokKonten): Map<String, Any> {
        return when (blok) {
            is BlokKonten.TeksGambar -> buildMap {
                put("tipe", "TeksGambar")
                put("teks", blok.teks)
                drawableResToKey(blok.gambar)?.let { put("gambar", it) }
            }
            is BlokKonten.Rumus -> buildMap {
                put("tipe", "Rumus")
                put("judul", blok.judul)
                put("teks", blok.isi)
                drawableResToKey(blok.gambar)?.let { put("gambar", it) }
            }
            is BlokKonten.Gambar -> buildMap {
                put("tipe", "Gambar")
                drawableResToKey(blok.gambar)?.let { put("gambar", it) }
                if (!blok.keterangan.isNullOrBlank()) put("keterangan", blok.keterangan)
            }
            is BlokKonten.Paragraf -> buildMap {
                put("tipe", "Paragraf")
                if (!blok.judul.isNullOrBlank()) put("judul", blok.judul)
                put("teks", blok.teks)
            }
        }
    }

    private fun drawableResToKey(resId: Int?): String? {
        return when (resId) {
            R.drawable.bus_ilustrasi -> "bus_ilustrasi"
            R.drawable.segitiga_fma -> "segitiga_fma"
            R.drawable.balok_di_meja -> "balok_di_meja"
            else -> null
        }
    }

    private fun keyToDrawableRes(key: String): Int? {
        return when (key) {
            "bus_ilustrasi" -> R.drawable.bus_ilustrasi
            "segitiga_fma" -> R.drawable.segitiga_fma
            "balok_di_meja" -> R.drawable.balok_di_meja
            else -> null
        }
    }
}
