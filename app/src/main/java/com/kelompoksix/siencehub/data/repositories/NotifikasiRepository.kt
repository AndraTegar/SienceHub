package com.kelompoksix.siencehub.data.repositories

import android.content.Context
import com.kelompoksix.siencehub.data.models.Notifikasi
import com.kelompoksix.siencehub.data.models.TipeNotifikasi
import com.kelompoksix.siencehub.utils.NotificationHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object NotifikasiRepository {

    private var appContext: Context? = null

    private val _notifikasiList = MutableStateFlow<List<Notifikasi>>(emptyList())
    val notifikasiList: StateFlow<List<Notifikasi>> = _notifikasiList.asStateFlow()

    private var lastId = 0

    // Dipanggil sekali di MainActivity saat aplikasi mulai
    fun init(context: Context) {
        appContext = context.applicationContext
        NotificationHelper.buatChannel(context.applicationContext)
    }

    fun tambahNotifikasi(
        judul: String,
        pesan: String,
        tipe: TipeNotifikasi
    ) {
        val jamSekarang = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        lastId += 1
        val currentId = lastId

        val notifikasiBaru = Notifikasi(
            id = currentId.toString(),
            judul = judul,
            pesan = pesan,
            waktu = "Baru saja • $jamSekarang",
            isDibaca = false,
            tipe = tipe
        )

        // 1. Update data untuk NotifikasiScreen
        _notifikasiList.update { listLama ->
            listOf(notifikasiBaru) + listLama
        }

        // 2. Munculkan juga sebagai Notifikasi Sistem Android
        appContext?.let { ctx ->
            NotificationHelper.tampilkanNotifikasiSistem(
                context = ctx,
                notificationId = currentId,
                judul = judul,
                pesan = pesan
            )
        }
    }

    fun tandaiDibaca(id: String) {
        _notifikasiList.update { list ->
            list.map { notif ->
                if (notif.id == id) notif.copy(isDibaca = true) else notif
            }
        }
        // Sinkronisasi: hilangkan dari status bar saat sudah dibaca di layar
        id.toIntOrNull()?.let { notifId ->
            appContext?.let { NotificationHelper.hapusNotifikasiSistem(it, notifId) }
        }
    }

    fun tandaiSemuaDibaca() {
        _notifikasiList.update { list ->
            list.map { notif ->
                notif.copy(isDibaca = true)
            }
        }
        appContext?.let { NotificationHelper.hapusSemuaNotifikasiSistem(it) }
    }

    fun hapusNotifikasi(id: String) {
        _notifikasiList.update { list ->
            list.filter { it.id != id }
        }
        id.toIntOrNull()?.let { notifId ->
            appContext?.let { NotificationHelper.hapusNotifikasiSistem(it, notifId) }
        }
    }

    fun getJumlahBelumDibaca(): Int {
        return _notifikasiList.value.count { !it.isDibaca }
    }
}