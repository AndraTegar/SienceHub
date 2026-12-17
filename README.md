# 🧪 SienceHub — Platform Edukasi Sains & Laboratorium Interaktif Android

[![Android](https://img.shields.io/badge/Platform-Android-3DDC84?style=flat&logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Language-Kotlin-7F52FF?style=flat&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?style=flat&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Material 3](https://img.shields.io/badge/Design-Material%203-757575?style=flat&logo=materialdesign&logoColor=white)](https://m3.material.io)

**SienceHub** adalah aplikasi Android modern berbasis **Jetpack Compose** dan **Material 3** yang dirancang untuk merevolusi cara belajar sains. SienceHub menghadirkan pengalaman belajar holistik yang memadukan materi mendalam, kuis interaktif, gamifikasi *streak* harian, serta **Laboratorium Virtual berbasis Sensor Fisik Smartphone** secara *real-time*.

---

## 🌟 Fitur Unggulan

### 1. 🔬 Laboratorium Virtual Berbasis Sensor Fisik HP
SienceHub memanfaatkan sensor hardware perangkat Android untuk mengubah ponsel menjadi alat eksperimen ilmiah:
* **☀️ Lab Fotosintesis (Sensor Cahaya / `Sensor.TYPE_LIGHT`):** Mengukur intensitas cahaya ruangan dalam satuan Lux ($lx$) secara langsung untuk mensimulasikan hukum Michaelis-Menten dan laju produksi gelembung oksigen tumbuhan.
* **🧭 Lab Geografi & Kompas (Magnetometer + Akselerometer / `TYPE_MAGNETIC_FIELD` + `TYPE_ACCELEROMETER`):** Menghitung sudut arah Azimuth ($0^\circ–359^\circ$) secara presisi menggunakan matriks rotasi orientasi bumi serta mengukur medan geomagnetik ($\mu T$).
* **⚖️ Lab Hukum II Newton (Akselerometer / `Sensor.TYPE_ACCELEROMETER`):** Mengontrol percepatan dan simulasi gaya dorong balok secara real-time hanya dengan memiringkan perangkat (*tilt*).
* **🪐 Lab Gravitasi Planet & Timbangan Fisika:** Simulasi gravitasi benda langit dan berat benda dengan berbagai massa.

### 2. 📚 Kurikulum 6 Mata Pelajaran Sains
Mencakup materi lengkap yang disusun secara interaktif:
* **Fisika** (Mekanika, Newton, Termodinamika)
* **Biologi** (Fotosintesis, Sel, Ekosistem)
* **Kimia** (Uji pH, Reaksi, Larutan)
* **Astronomi** (Tata Surya, Orbit Planet)
* **Matematika** (Aljabar & Kalkulus Dasar)
* **Geografi** (Dinamika Litosfer & Kompas Geomagnetik)

### 3. 🎯 Sistem Pembelajaran Gamifikasi & *Habit Loop*
* **🔥 Daily Streak & Animasi Harian:** Perayaan kehadiran harian otomatis (1 kali sehari) dengan visual api geometris dan indikator 7 hari aktif.
* **⏰ Pengingat Belajar ala Duolingo:** Notifikasi terjadwal (`AlarmManager` & `NotificationChannel`) untuk menyelamatkan streak belajar pengguna di sore/malam hari.
* **🔔 Pusat Notifikasi In-App Interaktif:** Notifikasi lokal yang dilengkapi tombol aksi langsung (CTA) menuju materi, kuis, atau lab eksperimen terkait.

---

## 🛠️ Tech Stack & Arsitektur

* **UI Framework:** [Jetpack Compose](https://developer.android.com/jetpack/compose) (Declarative UI with Material 3).
* **Bahasa Pemrograman:** 100% [Kotlin](https://kotlinlang.org).
* **Asinkronus & Konkurensi:** Kotlin Coroutines & `Flow`.
* **Sensor Hardware:** Android `SensorManager` & `SensorEventListener` dengan *Low-Pass Filter* untuk meredam *noise*.
* **Manajemen State & Penyimpanan:** Local State (`mutableStateOf`, `remember`) & Persistent SharedPreferences / SQLite / Room.
* **Arsitektur:** Modular MVVM-friendly UI design dengan pembagian komponen reusable (`EksperimenScaffold`, `LabSensorSwitchCard`, dll).

---

## 📱 Panduan Menjalankan Proyek

### Prasyarat
* **Android Studio** (Versi terbaru, e.g., Iguana / Jellyfish atau lebih baru).
* **SDK Android 34+** (`compileSdk = 36`, `minSdk = 26`).
* Perangkat Android fisik (disarankan agar sensor cahaya, kompas, dan akselerometer berfungsi penuh) atau Android Emulator dengan konfigurasi sensor virtual.

### Langkah Instalasi
1. Clone repositori ini ke komputer Anda:
   ```bash
   git clone https://github.com/username/SienceHub.git
   ```
2. Buka **Android Studio**, pilih **Open**, dan arahkan ke folder `SienceHub`.
3. Tunggu proses **Gradle Sync** selesai.
4. Sambungkan perangkat Android atau jalankan Emulator.
5. Klik tombol **Run (`Shift + F10`)** untuk membangun dan menjalankan aplikasi.

---

## 📂 Struktur Proyek

```text
com.kelompoksix.siencehub/
│
├── data/
│   ├── models/           # Model data (Materi, Kuis, Notifikasi, dll)
│   └── repositories/     # Sumber data (Materi, Kuis, Notifikasi)
│
├── ui/
│   ├── components/       # Komponen UI reusable (Scaffold, Card Sensor, Dialog Streak)
│   ├── navigation/       # Navigasi aplikasi & kerangka utama
│   └── screens/          # Halaman utama & laboratorium interaktif (Fotosintesis, Kompas, Newton, dll)
│
└── utils/                # Utility & pengingat notifikasi (StreakReminderReceiver, dll)
```

---

## 🤝 Kontribusi

Kontribusi, saran, dan laporan bug sangat dipersilakan! Silakan buat *Pull Request* atau buka *Issue* pada repositori ini.

1. Fork Project ini
2. Buat Branch Fitur (`git checkout -b feature/FiturBaru`)
3. Commit Perubahan (`git commit -m 'Add: Penambahan fitur X'`)
4. Push ke Branch (`git push origin feature/FiturBaru`)
5. Buat Pull Request

---

## 📄 Lisensi

Proyek ini dilisensikan di bawah [MIT License](LICENSE).
