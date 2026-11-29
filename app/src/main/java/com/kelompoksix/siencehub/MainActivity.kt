package com.kelompoksix.siencehub

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.kelompoksix.siencehub.data.repositories.NotifikasiRepository
import com.kelompoksix.siencehub.data.repositories.StreakRepository
import com.kelompoksix.siencehub.ui.navigation.AppNavigation
import com.kelompoksix.siencehub.ui.theme.SienceHubTheme
import com.kelompoksix.siencehub.utils.StreakScheduler

class MainActivity : ComponentActivity() {

    private val requestNotificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Inisialisasi repository & channel notifikasi sistem
        NotifikasiRepository.init(applicationContext)
        StreakRepository.init(applicationContext)
        StreakScheduler.jadwalkanPengingatHarian(applicationContext, jam = 19, menit = 0)

        // Minta izin notifikasi untuk Android 13 ke atas
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val sudahDiizinkan = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

            if (!sudahDiizinkan) {
                requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        setContent {
            SienceHubTheme {
                AppNavigation()
            }
        }
    }

    // Cek ulang status streak tiap kali aplikasi dibuka kembali dari background
    override fun onResume() {
        super.onResume()
        StreakRepository.cekStatusStreak()
    }
}