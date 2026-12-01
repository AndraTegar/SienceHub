# Product Requirements Document (PRD) — Upgrade Fitur Interaktif SienceHub

**Aplikasi:** SienceHub (`com.kelompoksix.siencehub`)  
**Cakupan:** Eksperimen Geografi (Sensor Kompas), Sistem Notifikasi Pintar & Interaktif (Ala Duolingo), serta Animasi Pop-Up Daily Streak Harian  
**Status:** Menunggu Persetujuan (*Draft for Review*)

---

## 1. Latar Belakang & Tujuan

Saat ini **SienceHub** memiliki 6 mata pelajaran utama (*Fisika, Biologi, Kimia, Astronomi, Matematika, Geografi*), sistem progres berbasis SQLite + Cloud Firestore, serta 5 laboratorium eksperimen virtual (2 di antaranya memakai sensor fisik HP). Terdapat tiga celah pengalaman pengguna utama yang akan diselesaikan melalui pembaruan ini:

1. **Kelengkapan Kurikulum Lab Virtual:** Mapel **Geografi** belum memiliki laboratorium simulasi tersendiri di `EksperimenScreen.kt`, sehingga belum genap 6 laboratorium untuk 6 mata pelajaran.
2. **Retensi & Pengingat Belajar (Habit Loop):** Aplikasi belum memiliki pengingat notifikasi sistem Android (seperti Duolingo saat pengguna belum belajar atau *streak* terancam hangus), dan kartu di `NotifikasiScreen.kt` masih pasif (belum memiliki aksi langsung ke halaman tujuan serta belum persisten saat aplikasi ditutup).
3. **Apresiasi Kehadiran Harian (Daily Login Reward Feel):** Saat pengguna pertama kali masuk ke aplikasi di hari baru, belum ada momen visual yang merayakan keberlanjutan *streak* harian mereka.

> **Prinsip Desain Visual (Anti "AI Slop"):** Seluruh komponen baru wajib mengikuti sistem desain SienceHub (`SagePrimary`, `SurfaceWhite`, `SurfaceOffWhite`, `AccentPurple`, `BorderSubtle`), menggunakan ilustrasi `Canvas` & ikonografi Material yang bersih, tipografi terukur, animasi berbasis fisika halus (*spring* / *ease-out*), serta menghindari dekorasi berlebihan atau spam emoji.

---

## 2. Alur Pengalaman Pengguna (User Flow)

```mermaid
flowchart TD
    A["Pengguna Login / Buka SienceHub"] --> B{"Sudah Check-In Hari Ini?"}
    B -- "Belum (Hari Baru)" --> C["Catat Kehadiran Hari Ini & Hitung Streak"]
    C --> D["Tampilkan Animasi Pop-Up Daily Streak (1x Sehari)"]
    B -- "Sudah" --> E["Masuk ke Beranda Utama"]
    D --> E
    E --> F["Menu Eksperimen Virtual (6 Lab Lengkap)"]
    F --> G["Lab Geografi: Kompas & Medan Magnet Bumi (TYPE_MAGNETIC_FIELD)"]
    E --> H["Pusat Notifikasi In-App Interaktif"]
    H -- "Klik Tombol Aksi Kartu" --> I["Navigasi Langsung ke Materi / Kuis / Lab"]
    J["Penjadwal Harian Latar Belakang (Sore/Malam)"] --> K{"Sudah Aktif Hari Ini?"}
    K -- "Belum" --> L["Kirim Push Notifikasi Pengingat Streak ke Status Bar HP"]
    K -- "Sudah" --> M["Tidak Mengganggu Pengguna"]
```

---

## 3. Spesifikasi Fitur Detail

### Fitur 1: Eksperimen Virtual ke-6 — Geografi ("Kompas & Medan Magnet Bumi")

Menambahkan laboratorium ke-6 yang selaras dengan materi **Geografi: Dinamika Litosfer & Struktur Inti Bumi** di `MateriRepository.kt` sekaligus memanfaatkan sensor fisik ke-3 pada perangkat Android.

| Aspek | Spesifikasi |
| :--- | :--- |
| **ID & Lokasi Menu** | `geografi_kompas` pada `EksperimenScreen.kt` (Filter `Semua (6)` dan `Sensor HP (3)`). |
| **Sensor Fisik Android** | Kombinasi `Sensor.TYPE_MAGNETIC_FIELD` + `Sensor.TYPE_ACCELEROMETER` (`SensorManager.getRotationMatrix` & `getOrientation`) untuk menghitung sudut azimuth kompas (`0°–359°`) dan kekuatan medan magnet total ($\mu\text{T}$) secara *real-time*. |
| **Mode Manual (Fallback)** | Menggunakan komponen `LabSensorSwitchCard` standar aplikasi: otomatis menyediakan *slider* sudut arah (`0°–360°`), *slider* intensitas magnetik (`20–120 μT`), dan *chip* arah mata angin cepat jika sensor dimatikan atau dijalankan di emulator. |
| **Visualisasi `Canvas`** | 1. **Piringan Kompas Presisi:** Cincin derajat berputar halus (`animateFloatAsState` dengan koreksi sudut terpendek `359° ↔ 0°` agar jarum tidak berputar terbalik), penunjuk mata angin (`U, TL, T, TG, S, BD, B, BL`), dan jarum magnetik Merah–Putih.<br>2. **Mode Tampilan Geodinamo Bumi:** Opsi melihat garis gaya medan magnet dari Inti Luar Bumi (*Geodynamo*) dan deteksi anomali feromagnetik di sekitar HP (jika medan $> 70\ \mu\text{T}$ ketika didekatkan ke logam/magnet). |
| **Indikator Metrik** | `Arah Azimuth (° + Mata Angin)`, `Medan Magnet (μT)`, dan `Status Geomagnetik (Normal / Anomali Magnet)`. |

---

### Fitur 2: Notifikasi Pengingat ala Duolingo & Pusat Notifikasi Interaktif

Terdiri dari dua lapisan yang saling terhubung dan menghormati sakelar **Notifikasi Belajar** pada `SettingScreen.kt`:

#### A. Notifikasi Sistem Android Terjadwal (Local Push Notification)
- **Mekanisme Teknis:** Menggunakan `NotificationChannel` + `AlarmManager` (`BroadcastReceiver` ringan tanpa membebani baterai) serta permintaan izin `POST_NOTIFICATIONS` yang sopan untuk Android 13+ (`targetSdk = 36`).
- **Skenario Pengingat Cerdas (Pukul 19:00 Waktu Lokal):**
  1. **Penyelamat Streak (*Streak Saver*):** Jika pengguna memiliki `streakDays >= 1` namun belum tercatat aktif pada tanggal hari ini $\rightarrow$ *"Streak X harimu hampir terputus. Yuk luangkan 3 menit di SienceHub sebelum tengah malam."*
  2. **Sapaan Belajar (*Idle Reminder*):** Jika pengguna belum membuka aplikasi hari ini (`streakDays == 0`) $\rightarrow$ *"Belum belajar sains hari ini? Mulai streak hari ke-1 lewat 1 bab singkat atau kuis cepat."*
- **Interaksi Klik:** Mengetuk notifikasi di bar Android langsung membuka `MainActivity` menuju aplikasi.

#### B. Upgrade Pusat Notifikasi In-App (`NotifikasiScreen.kt`)
- **Persistensi Lokal:** Status `isDibaca`, daftar notifikasi dinamis, dan item yang dihapus disimpan ke `SharedPreferences` sehingga tidak ter-reset saat aplikasi ditutup.
- **Kartu Interaktif dengan Tombol Aksi (CTA):**
  Setiap notifikasi kini dapat memiliki target navigasi (`ActionTarget`), misalnya:
  - `STREAK` $\rightarrow$ Tombol **"Lanjut Materi"** (membuka topik terakhir yang dipelajari).
  - `EKSPERIMEN` $\rightarrow$ Tombol **"Buka Lab"** (langsung masuk ke laboratorium virtual, misal Lab Kompas Geografi baru).
  - `KUIS` $\rightarrow$ Tombol **"Mulai Kuis"** (membuka kuis mata pelajaran yang belum tuntas).
  - `PENCAPAIAN` $\rightarrow$ Tombol **"Lihat Lencana"** (membuka halaman Pencapaian).
- **Notifikasi Kontekstual Otomatis:** Menambahkan pengingat in-app dinamis ketika ada bab yang hampir tuntas (misal 4/5 bab selesai pada suatu mapel) atau peringatan sore hari jika belum menyelesaikan latihan.

---

### Fitur 3: Animasi Pop-Up Daily Streak Saat Login Harian

Menampilkan dialog perayaan singkat nan elegan saat pengguna terautentikasi membuka beranda utama untuk **pertama kalinya pada hari kalender tersebut** (`LocalDate.now()`).

- **Aturan Pemicu (Trigger Logic):**
  - Dicek di `KerangkaAplikasi.kt` berdasarkan kombinasi `userId` aktif dan tanggal lokal (`YYYY-MM-DD`).
  - Hanya muncul **1 kali per hari per akun** (disimpan di `SharedPreferences` + tabel `learning_days` di `LocalLearningRepository.kt`). Jika aplikasi ditutup lalu dibuka lagi di hari yang sama, pop-up tidak akan mengganggu lagi.
  - Berlaku baik saat baru saja menekan tombol **Login** maupun saat membuka aplikasi dalam keadaan sesi masih aktif di hari baru.
- **Desain & Animasi Pop-Up (`DailyStreakDialog.kt`):**
  1. **Ikon Api Geometris (`Canvas`):** Digambar bersih dengan gradasi hangat terukur, animasi *spring scale-in* dari `0.7f → 1.0f`, dan pendaran lembut (*subtle pulse*), tanpa efek ramai berlebihan.
  2. **Counter Angka Streak:** Animasi angka naik ke jumlah hari *streak* terbaru (misal `1 Hari`, `5 Hari`), disertai teks status singkat yang relevan (misal *"Awal yang baik untuk hari ini"* atau *"Konsistensi terjaga selama X hari"*).
  3. **Kalender Mingguan 7 Hari (`Sen` – `Min`):** Baris 7 lingkaran hari dalam minggu berjalan yang menampilkan hari mana saja pengguna aktif, dengan indikator hari ini terisi ceklis secara teranimasi setelah dialog muncul.
  4. **Tombol Utama Tunggal:** Tombol bersih **"Mulai Belajar"** (`SagePrimary`) untuk menutup pop-up dan langsung beraktivitas.

---

## 4. Rencana Perubahan File (Technical Impact)

| File | Status | Deskripsi Perubahan |
| :--- | :---: | :--- |
| `app/src/main/AndroidManifest.xml` | Ubah | Tambah izin `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`, dan registrasi `StreakReminderReceiver`. |
| `ui/screens/KompasGeografiScreen.kt` | **Baru** | Layar simulasi Kompas & Medan Magnet Bumi (`TYPE_MAGNETIC_FIELD` + `TYPE_ACCELEROMETER` + mode manual). |
| `ui/screens/EksperimenScreen.kt` | Ubah | Daftarkan menu eksperimen ke-6 Geografi dan perbarui penghitung filter sensor. |
| `ui/components/DailyStreakDialog.kt` | **Baru** | Komponen pop-up animasi *streak* harian + baris progres 7 hari (`Sen–Min`). |
| `utils/StreakReminderScheduler.kt` | **Baru** | Penjadwal `AlarmManager`, `BroadcastReceiver`, dan `NotificationChannel` untuk pengingat ala Duolingo. |
| `data/repositories/LocalLearningRepository.kt` | Ubah | Fungsi `checkInDailyLogin()` (mencatat kehadiran harian, mengembalikan daftar hari aktif minggu ini & status apakah pop-up hari ini perlu tampil). |
| `data/models/Notifikasi.kt` & `NotifikasiRepository.kt` | Ubah | Tambah model target aksi interaktif (`aksiLabel`, `targetRoute`) dan penyimpanan persisten di `SharedPreferences`. |
| `ui/screens/NotifikasiScreen.kt` | Ubah | Tampilkan tombol aksi kontekstual pada kartu notifikasi dan teruskan callback navigasi. |
| `ui/navigation/KerangkaAplikasi.kt` | Ubah | Integrasikan rute `geografi_kompas`, pemicu `DailyStreakDialog`, izin & jadwal pengingat harian, serta aksi klik dari `NotifikasiScreen`. |

---

## 5. Keputusan Kecil untuk Dikonfirmasi Sebelum Eksekusi

1. **Perhitungan Streak saat Login:** Apakah *streak* langsung bertambah (+1 hari) begitu pengguna **login/membuka aplikasi** hari itu (sehingga pop-up langsung merayakan kenaikan *streak* hari ini), **atau** harus menyelesaikan minimal 1 bab/kuis dulu?
2. **Jam Pengingat Harian:** Apakah jadwal default notifikasi pengingat *streak* pukul **19:00** waktu perangkat sudah sesuai, dan apakah perlu tombol *"Tes Notifikasi Pengingat"* di Pengaturan agar mudah dicoba kapan saja?
