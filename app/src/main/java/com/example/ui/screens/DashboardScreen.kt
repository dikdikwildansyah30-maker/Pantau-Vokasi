package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.AssignmentLate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AbsensiRecord
import com.example.data.model.AbsensiSesi
import com.example.data.model.AbsensiStatus
import com.example.data.model.JurnalHarian
import com.example.data.model.JurnalStatus
import com.example.data.model.NotifikasiItem
import com.example.data.model.PenempatanPkl
import com.example.data.model.UserRole
import com.example.ui.components.DudiPerformanceBarCard
import com.example.ui.components.JournalStatusDonutCard
import com.example.ui.navigation.PantauMenu
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.TealVibrant
import com.example.ui.viewmodel.AdminAnalytics
import com.example.ui.viewmodel.PantauViewModel

@Composable
fun DashboardScreen(
    userName: String,
    activeRole: UserRole,
    placements: List<PenempatanPkl>,
    absensiList: List<AbsensiRecord>,
    jurnalList: List<JurnalHarian>,
    unreadNotifs: List<NotifikasiItem>,
    analytics: AdminAnalytics,
    onNavigate: (PantauMenu) -> Unit,
    onQuickAbsensiPagi: (PenempatanPkl) -> Unit,
    onQuickAbsensiSore: (PenempatanPkl, AbsensiRecord?) -> Unit,
    onQuickApproveJurnal: (JurnalHarian) -> Unit,
    onQuickVerifyAbsensi: (AbsensiRecord) -> Unit,
    onOpenCreatePlacement: () -> Unit
) {
    val today = PantauViewModel.todayIsoDate()
    val revisionJournals = jurnalList.filter { it.status == JurnalStatus.PERLU_REVISI.name }
    val pendingJournals = jurnalList.filter { it.status == JurnalStatus.MENUNGGU.name }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Futuristic Welcome Header Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .background(Brush.linearGradient(listOf(NavyDeep, CyanElectric, TealVibrant)))
                        .padding(18.dp)
                ) {
                    Column {
                        Text(
                            text = when (activeRole) {
                                UserRole.SISWA -> "Halo, $userName"
                                UserRole.DUDI -> "Ringkas DUDI • $userName"
                                UserRole.GURU -> "Panel Pembimbing • $userName"
                                UserRole.ADMIN -> "Statistik Kinerja Admin"
                            },
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = when (activeRole) {
                                UserRole.SISWA -> "Siap absen pagi/sore & catat aktivitas magang hari ini?"
                                UserRole.DUDI -> "Validasi jurnal & kehadiran siswa cukup dengan 1 ketukan cepat."
                                UserRole.GURU -> "Pantau sinergi siswa bimbingan & pembimbing DUDI secara real-time."
                                UserRole.ADMIN -> "Ringkasan kehadiran, jurnal, dan capaian nilai PKL seluruh siswa."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                        if (unreadNotifs.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            Surface(
                                color = CrimsonError.copy(alpha = 0.92f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.clickable { onNavigate(PantauMenu.JURNAL) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.NotificationsActive,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "${unreadNotifs.size} notifikasi baru (${unreadNotifs.first().judul})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Prompt to bind placement if empty
        if (placements.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Belum Ada Penempatan PKL Terhubung",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = "Tautkan relasi Siswa, Guru Pembimbing, dan Pembimbing Industri/DUDI melalui menu Penempatan PKL agar absensi, jurnal, dan chat aktif.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Button(
                            onClick = onOpenCreatePlacement,
                            modifier = Modifier.testTag("empty_create_placement_button")
                        ) {
                            Icon(Icons.Default.AddCircle, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Buat / Tautkan Penempatan PKL")
                        }
                    }
                }
            }
        }

        // ROLE 1: SISWA MOBILE-FIRST LIGHT MORNING & AFTERNOON VIEW
        if (activeRole == UserRole.SISWA) {
            val activePlacement = placements.firstOrNull()
            if (activePlacement != null) {
                val todayPagi = absensiList.firstOrNull {
                    it.penempatanId == activePlacement.id && it.tanggal == today && it.sesi == AbsensiSesi.PAGI.name
                }
                val todaySore = absensiList.firstOrNull {
                    it.penempatanId == activePlacement.id && it.tanggal == today && it.sesi == AbsensiSesi.SORE.name
                }

                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Absensi Cepat Hari Ini", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "${activePlacement.perusahaanNama} • $today",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    color = TealVibrant.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = activePlacement.status,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TealVibrant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { onQuickAbsensiPagi(activePlacement) },
                                    enabled = todayPagi == null,
                                    colors = ButtonDefaults.buttonColors(containerColor = TealVibrant),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("quick_absen_pagi_button")
                                ) {
                                    Icon(Icons.Default.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (todayPagi == null) "Absen Pagi" else "Pagi ${todayPagi.waktuCheckIn}")
                                }

                                FilledTonalButton(
                                    onClick = { onQuickAbsensiSore(activePlacement, todayPagi) },
                                    enabled = todaySore == null && todayPagi?.waktuCheckOut == null,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("quick_absen_sore_button")
                                ) {
                                    Icon(Icons.Default.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    val doneSore = todaySore?.waktuCheckIn ?: todayPagi?.waktuCheckOut
                                    Text(if (doneSore == null) "Absen Sore" else "Sore $doneSore")
                                }
                            }

                            OutlinedButton(
                                onClick = { onNavigate(PantauMenu.JURNAL) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Default.EditNote, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Isi Jurnal Kegiatan Harian")
                            }
                        }
                    }
                }
            }

            if (revisionJournals.isNotEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigate(PantauMenu.JURNAL) }
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.AssignmentLate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${revisionJournals.size} Jurnal Perlu Revisi!",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Text(
                                    text = revisionJournals.first().catatanRevisi ?: "Ketuk untuk perbaiki jurnal.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // ROLE 2: DUDI ULTRA-CONCISE FAST ACTION MODE
        if (activeRole == UserRole.DUDI) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiMiniCard("Siswa Aktif", "${placements.size}", CyanElectric, Modifier.weight(1f))
                    KpiMiniCard("Jurnal Antri", "${pendingJournals.size}", AmberWarning, Modifier.weight(1f))
                    KpiMiniCard("Absen Hari Ini", "${absensiList.count { it.tanggal == today }}", EmeraldSuccess, Modifier.weight(1f))
                }
            }

            item {
                Text("Aksi Cepat Pembimbing Industri", style = MaterialTheme.typography.titleMedium)
            }

            if (pendingJournals.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Verified, contentDescription = null, tint = EmeraldSuccess)
                            Spacer(Modifier.width(10.dp))
                            Text("Semua jurnal siswa sudah direview. Terima kasih!", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            } else {
                items(pendingJournals.take(4), key = { it.id }) { jurnal ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(jurnal.siswaNama, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${jurnal.judulKegiatan} • ${jurnal.durasiJam} jam",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            FilledTonalButton(
                                onClick = { onQuickApproveJurnal(jurnal) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Setujui")
                            }
                            Spacer(Modifier.width(6.dp))
                            OutlinedButton(
                                onClick = { onNavigate(PantauMenu.JURNAL) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Revisi", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            val unverifiedToday = absensiList.filter { it.tanggal == today && it.diverifikasiOleh.isNullOrBlank() }
            if (unverifiedToday.isNotEmpty()) {
                item {
                    Text("Verifikasi Kehadiran Hari Ini", style = MaterialTheme.typography.titleMedium)
                }
                items(unverifiedToday.take(3), key = { it.id }) { abs ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${abs.siswaNama} (${abs.sesi})", style = MaterialTheme.typography.titleSmall)
                                Text("Masuk ${abs.waktuCheckIn} • ${abs.catatanLokasi}", style = MaterialTheme.typography.bodySmall)
                            }
                            Button(
                                onClick = { onQuickVerifyAbsensi(abs) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text("Verifikasi")
                            }
                        }
                    }
                }
            }
        }

        // ROLE 3: GURU PEMBIMBING INTERACTIVE BRIDGE
        if (activeRole == UserRole.GURU) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiMiniCard("Bimbingan", "${placements.size}", NavyDeep, Modifier.weight(1f))
                    KpiMiniCard("Menunggu", "${pendingJournals.size}", AmberWarning, Modifier.weight(1f))
                    KpiMiniCard("Revisi", "${revisionJournals.size}", CrimsonError, Modifier.weight(1f))
                }
            }
        }

        // ROLE 4: ADMIN EXECUTIVE ANALYTICS DASHBOARD
        if (activeRole == UserRole.ADMIN) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiMiniCard("PKL Aktif", "${analytics.totalPenempatanAktif}", CyanElectric, Modifier.weight(1f))
                    KpiMiniCard(
                        "Kehadiran",
                        String.format("%.0f%%", analytics.persentaseKehadiran),
                        EmeraldSuccess,
                        Modifier.weight(1f)
                    )
                    KpiMiniCard(
                        "Rata Nilai",
                        String.format("%.1f", analytics.rataRataNilaiNasional),
                        TealVibrant,
                        Modifier.weight(1f)
                    )
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiMiniCard("Siswa", "${analytics.totalSiswaTerdaftar}", NavyDeep, Modifier.weight(1f))
                    KpiMiniCard("Guru", "${analytics.totalGuruTerdaftar}", CyanElectric, Modifier.weight(1f))
                    KpiMiniCard("Mitra DUDI", "${analytics.totalDudiTerdaftar}", TealVibrant, Modifier.weight(1f))
                }
            }
            item {
                JournalStatusDonutCard(
                    approved = analytics.jurnalDisetujui,
                    pending = analytics.jurnalMenunggu,
                    revision = analytics.jurnalPerluRevisi
                )
            }
            item {
                DudiPerformanceBarCard(stats = analytics.skorPerDudi)
            }
            item {
                Button(
                    onClick = onOpenCreatePlacement,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Default.AddCircle, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Kelola & Tambah Penempatan PKL")
                }
            }
        }

        // 7 Core Menus Shortcut Strip (for fast navigation on mobile)
        item {
            Text(
                text = "Menu Monitoring PantauVokasi",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(PantauMenu.sevenCoreMenus.filter { it != PantauMenu.DASHBOARD }) { menu ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                        shadowElevation = 1.dp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onNavigate(menu) }
                            .testTag("shortcut_${menu.route}")
                    ) {
                        Column(
                            modifier = Modifier
                                .width(126.dp)
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = menu.icon,
                                contentDescription = menu.title,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = menu.title,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiMiniCard(
    title: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = accent
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
