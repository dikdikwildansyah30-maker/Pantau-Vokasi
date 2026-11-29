package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Groups
import androidx.compose.ui.graphics.vector.ImageVector

enum class PantauMenu(
    val route: String,
    val title: String,
    val shortLabel: String,
    val icon: ImageVector
) {
    DASHBOARD("dashboard", "Dashboard", "Beranda", Icons.Default.Dashboard),
    SISWA_BIMBINGAN("siswa_bimbingan", "Daftar Siswa Bimbingan", "Siswa", Icons.Default.Groups),
    ABSENSI("absensi", "Monitoring Absensi", "Absensi", Icons.Default.FactCheck),
    JURNAL("jurnal", "Review Jurnal Harian", "Jurnal", Icons.Default.AssignmentTurnedIn),
    KUNJUNGAN("kunjungan", "Catatan Kunjungan Lapangan", "Kunjungan", Icons.Default.DirectionsWalk),
    PENILAIAN("penilaian", "Penilaian PKL", "Nilai", Icons.Default.Assessment),
    LAPORAN("laporan", "Laporan / Rekap", "Rekap", Icons.Default.Description),
    CHAT("chat", "Chat Internal", "Chat", Icons.Default.Chat);

    companion object {
        val sevenCoreMenus = listOf(
            DASHBOARD,
            SISWA_BIMBINGAN,
            ABSENSI,
            JURNAL,
            KUNJUNGAN,
            PENILAIAN,
            LAPORAN
        )
    }
}
