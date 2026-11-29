package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AbsensiRecord
import com.example.data.model.AbsensiStatus
import com.example.data.model.JurnalHarian
import com.example.data.model.JurnalStatus
import com.example.data.model.KunjunganLapangan
import com.example.data.model.PenempatanPkl
import com.example.data.model.PenilaianPkl
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.TealVibrant

@Composable
fun RekapLaporanScreen(
    placements: List<PenempatanPkl>,
    absensiList: List<AbsensiRecord>,
    jurnalList: List<JurnalHarian>,
    kunjunganList: List<KunjunganLapangan>,
    penilaianList: List<PenilaianPkl>
) {
    val context = LocalContext.current

    fun buildRecapText(item: PenempatanPkl): String {
        val hadir = absensiList.count {
            it.penempatanId == item.id &&
                (it.statusKehadiran == AbsensiStatus.HADIR.name || it.statusKehadiran == AbsensiStatus.TERLAMBAT.name)
        }
        val totalAbsen = absensiList.count { it.penempatanId == item.id }
        val disetujui = jurnalList.count { it.penempatanId == item.id && it.status == JurnalStatus.DISETUJUI.name }
        val totalJurnal = jurnalList.count { it.penempatanId == item.id }
        val kunjunganCount = kunjunganList.count { it.penempatanId == item.id }
        val scores = penilaianList.filter { it.penempatanId == item.id }
        val avgScore = if (scores.isEmpty()) 0.0 else scores.map { it.nilaiRataRata }.average()

        return buildString {
            appendLine("=== REKAP MONITORING PKL - PANTAUVOKASI ===")
            appendLine("Siswa        : ${item.siswaNama} (${item.siswaKelas})")
            appendLine("Industri/DUDI: ${item.perusahaanNama} (${item.dudiNama})")
            appendLine("Guru Pemb.   : ${item.guruNama}")
            appendLine("Periode      : ${item.periodeMulai} s/d ${item.periodeSelesai}")
            appendLine("Kehadiran    : $hadir / $totalAbsen log")
            appendLine("Jurnal Acc   : $disetujui / $totalJurnal entri")
            appendLine("Kunjungan    : $kunjunganCount kali")
            appendLine("Rata2 Nilai  : ${String.format("%.1f", avgScore)}")
            appendLine("Tagline      : Pantau Akurat, Sinergi, Vokasi Hebat.")
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Laporan & Rekap PKL", style = MaterialTheme.typography.titleLarge)
            Text(
                text = "Ringkasan terpadu absensi, jurnal harian, kunjungan, dan nilai akhir per penempatan.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (placements.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Belum ada penempatan PKL untuk direkap.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            items(placements, key = { it.id }) { item ->
                val hadir = absensiList.count {
                    it.penempatanId == item.id &&
                        (it.statusKehadiran == AbsensiStatus.HADIR.name || it.statusKehadiran == AbsensiStatus.TERLAMBAT.name)
                }
                val totalAbsen = absensiList.count { it.penempatanId == item.id }
                val disetujui = jurnalList.count { it.penempatanId == item.id && it.status == JurnalStatus.DISETUJUI.name }
                val totalJurnal = jurnalList.count { it.penempatanId == item.id }
                val kunjunganCount = kunjunganList.count { it.penempatanId == item.id }
                val scores = penilaianList.filter { it.penempatanId == item.id }
                val avgScore = if (scores.isEmpty()) 0.0 else scores.map { it.nilaiRataRata }.average()

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "${item.siswaNama} • ${item.siswaKelas}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "${item.perusahaanNama} (Guru: ${item.guruNama})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RecapStatPill("Hadir", "$hadir/$totalAbsen", EmeraldSuccess, Modifier.weight(1f))
                            RecapStatPill("Jurnal", "$disetujui/$totalJurnal", TealVibrant, Modifier.weight(1f))
                            RecapStatPill("Kunjungan", "$kunjunganCount", CyanElectric, Modifier.weight(1f))
                            RecapStatPill("Nilai", String.format("%.1f", avgScore), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                        }

                        Button(
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Rekap PKL - ${item.siswaNama}")
                                    putExtra(Intent.EXTRA_TEXT, buildRecapText(item))
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Bagikan Rekap PKL"))
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("share_rekap_button")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Ekspor / Bagikan Rekap")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecapStatPill(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Text(value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = color)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
