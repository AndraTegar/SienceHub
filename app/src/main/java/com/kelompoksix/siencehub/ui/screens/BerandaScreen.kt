package com.kelompoksix.siencehub.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kelompoksix.siencehub.data.models.LearningStats
import com.kelompoksix.siencehub.data.models.TopikMateri
import com.kelompoksix.siencehub.data.repositories.MateriRepository
import com.kelompoksix.siencehub.data.repositories.NotifikasiRepository
import com.kelompoksix.siencehub.ui.components.CardAksi
import com.kelompoksix.siencehub.ui.components.CardUtama
import com.kelompoksix.siencehub.ui.components.SearchBarMateri
import com.kelompoksix.siencehub.ui.viewmodels.BerandaViewModel
import com.kelompoksix.siencehub.data.repositories.StreakRepository

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BerandaScreen(
    viewModel: BerandaViewModel = viewModel(),
    learningStats: LearningStats = LearningStats.EMPTY,
    onNavigateToMateri: (String) -> Unit = {},
    onHasilCari: (TopikMateri, Int?) -> Unit = { _, _ -> },
    onNavigateToEksperimen: () -> Unit = {},
    onMulaiKuis: (String) -> Unit = {},
    onNotificationClick: () -> Unit = {}
) {
    val warnaHijauSage = Color(0xFF7A8B76) // Dibuat selaras dengan halaman profil
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior(rememberTopAppBarState())
    val scrollState = rememberScrollState()

    val notifikasiList by NotifikasiRepository.notifikasiList.collectAsState()
    val unreadCount = remember(notifikasiList) { notifikasiList.count { !it.isDibaca } }

    val faktaSains = viewModel.faktaSains
    val isLoadingFakta = viewModel.isLoadingFakta

    val daftarMateri = remember(learningStats.recentlyOpenedTopicIds) {
        val topicsById = MateriRepository.getDaftarTopik().associateBy { it.id }
        learningStats.recentlyOpenedTopicIds.mapNotNull(topicsById::get)
    }
    val pagerState = rememberPagerState(pageCount = { daftarMateri.size })
    val streakHari by StreakRepository.streakCount.collectAsState()
    val sudahBelajarHariIni by StreakRepository.sudahBelajarHariIni.collectAsState()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = Color.White,
        topBar = {
            // TOP BAR MODERN: Search Bar Full + Lonceng Notifikasi
            TopAppBar(
                title = {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SearchBarMateri(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                            onHasilClick = onHasilCari
                        )

                        // Tombol Ikon Lonceng Notifikasi dengan Indikator Badge
                        Box(
                            contentAlignment = Alignment.TopEnd
                        ) {
                            IconButton(
                                onClick = onNotificationClick,
                                modifier = Modifier
                                    .size(45.dp)
                                    .background(Color.White.copy(alpha = 0.25f), CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Notifications,
                                    contentDescription = "Notifikasi",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            if (unreadCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFFF3B30))
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = warnaHijauSage,
                    scrolledContainerColor = warnaHijauSage
                ),
                scrollBehavior = scrollBehavior
            )
        }
    ) { paddingValues ->

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Background Hijau Sage Setengah Layar Atas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.55f)
                    .background(warnaHijauSage)
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
            ) {
                Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Spacer(modifier = Modifier.height(16.dp))

                    // ==========================================
                    // KARTU STATUS BARU (Level 1 & Streak 6)
                    // ==========================================
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.15f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 14.dp, horizontal = 20.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Level Badge
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .background(Color(0xFFE1F5FE), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFF00B0FF), modifier = Modifier.size(20.dp))
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(text = "Level ${learningStats.level}", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.White)
                                    Text(
                                        text = "${learningStats.experiencePoints % 100}/100 XP",
                                        fontSize = 11.sp,
                                        color = Color.White.copy(alpha = 0.8f)
                                    )
                                }
                            }

                            // Garis Pemisah
                            Box(modifier = Modifier.height(30.dp).width(1.dp).background(Color.White.copy(alpha = 0.3f)))

                            // Streak Badge
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .background(Color(0xFFFFF3E0), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = Color(0xFFFF6D00),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "$streakHari Hari",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = Color.White
                                    )
                                    Text(
                                        text = if (sudahBelajarHariIni) "Streak Aktif" else "Belum Belajar",
                                        fontSize = 11.sp,
                                        color = Color.White.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Text(
                        text = "Lanjutkan Belajar",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    if (daftarMateri.isEmpty()) {
                        Text(
                            text = "Materi yang kamu buka akan muncul di sini.",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 14.sp
                        )
                    } else {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxWidth(),
                            pageSpacing = 16.dp
                        ) { page ->
                            val materi = daftarMateri[page]
                            CardUtama(
                                judulMateri = materi.judul,
                                progress = learningStats.progressFor(materi),
                                onClick = { onNavigateToMateri(materi.judul) }
                            )
                        }
                    }

                    if (daftarMateri.size > 1) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 16.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(daftarMateri.size) { iteration ->
                                val isSelected = pagerState.currentPage == iteration
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 4.dp)
                                        .height(8.dp)
                                        .width(if (isSelected) 24.dp else 8.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) Color.White else Color.White.copy(alpha = 0.4f))
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(32.dp))
                }

                // Bagian Bawah: Konten Putih Melengkung (Aktivitas Seru)
                Surface(
                    shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                    color = Color.White,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(24.dp)) {
                        Text(
                            text = "Aktivitas Seru Hari Ini",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        CardAksi(
                            judul = "Eksperimen Virtual \uD83D\uDD2C",
                            deskripsi = "Simulasikan hukum gravitasi di berbagai planet.",
                            teksTombol = "Mainkan",
                            ikon = Icons.Default.Science,
                            warnaBackground = Color(0xFFE8ECE7),
                            warnaTombol = warnaHijauSage,
                            onClick = onNavigateToEksperimen
                        )
                        CardAksi(
                            judul = "Fakta Menarik \uD83D\uDCA1",
                            deskripsi = if (isLoadingFakta) "Memuat Fakta Menarik" else faktaSains,
                            teksTombol = if (isLoadingFakta) "Memuat..." else "Fakta Baru \uD83D\uDCA1",
                            ikon = Icons.Default.Person,
                            warnaBackground = Color(0xFFE8ECE7),
                            warnaTombol = warnaHijauSage,
                            onClick = { viewModel.muatFaktaBaru() }
                        )
                        Spacer(modifier = Modifier.height(120.dp))
                    }
                }
            }
        }
    }
}