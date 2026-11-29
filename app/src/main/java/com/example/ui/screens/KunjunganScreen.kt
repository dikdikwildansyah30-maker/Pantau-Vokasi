package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.KunjunganLapangan
import com.example.data.model.KunjunganStatus
import com.example.data.model.PenempatanPkl
import com.example.data.model.UserRole
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.TealVibrant
import com.example.ui.viewmodel.PantauViewModel

@Composable
fun KunjunganScreen(
    activeRole: UserRole,
    placements: List<PenempatanPkl>,
    kunjunganList: List<KunjunganLapangan>,
    onSaveKunjungan: (PenempatanPkl, String, String, String, String, KunjunganStatus) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    val activePlacement = placements.firstOrNull()

    Scaffold(
        floatingActionButton = {
            if (activePlacement != null && activeRole != UserRole.SISWA) {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    containerColor = TealVibrant,
                    modifier = Modifier.testTag("add_kunjungan_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Catat Kunjungan Lapangan")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(12.dp))
            Text("Catatan Kunjungan / Monitoring Lapangan", style = MaterialTheme.typography.titleLarge)
            Text(
                text = "Dokumentasi supervisi guru pembimbing di lokasi DUDI beserta rekomendasi.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))

            if (kunjunganList.isEmpty()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.DirectionsWalk, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.height(6.dp))
                        Text("Belum ada catatan kunjungan lapangan.", style = MaterialTheme.typography.titleSmall)
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 84.dp)
                ) {
                    items(kunjunganList, key = { it.id }) { kun ->
                        val st = KunjunganStatus.fromRaw(kun.statusKunjungan)
                        val color = if (st == KunjunganStatus.SELESAI) EmeraldSuccess else AmberWarning
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = kun.topikMonitoring,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        color = color.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = st.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = color,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "${kun.perusahaanNama} • Siswa: ${kun.siswaNama} • ${kun.tanggalKunjungan}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text("Temuan: ${kun.temuanLapangan}", style = MaterialTheme.typography.bodyMedium)
                                if (kun.rekomendasi.isNotBlank()) {
                                    Text(
                                        text = "Rekomendasi: ${kun.rekomendasi}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog && activePlacement != null) {
        var tanggal by remember { mutableStateOf(PantauViewModel.todayIsoDate()) }
        var topik by remember { mutableStateOf("") }
        var temuan by remember { mutableStateOf("") }
        var rekomendasi by remember { mutableStateOf("") }
        var status by remember { mutableStateOf(KunjunganStatus.SELESAI) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Catat Kunjungan Lapangan") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${activePlacement.siswaNama} • ${activePlacement.perusahaanNama}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    OutlinedTextField(
                        value = tanggal,
                        onValueChange = { tanggal = it },
                        label = { Text("Tanggal Kunjungan (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = topik,
                        onValueChange = { topik = it },
                        label = { Text("Topik Monitoring") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = temuan,
                        onValueChange = { temuan = it },
                        label = { Text("Temuan Lapangan") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = rekomendasi,
                        onValueChange = { rekomendasi = it },
                        label = { Text("Rekomendasi Tindak Lanjut") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KunjunganStatus.entries.forEach { option ->
                            FilterChip(
                                selected = status == option,
                                onClick = { status = option },
                                label = { Text(option.label) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showAddDialog = false
                        onSaveKunjungan(activePlacement, tanggal, topik, temuan, rekomendasi, status)
                    },
                    enabled = topik.trim().length >= 3 && temuan.trim().length >= 3
                ) {
                    Text("Simpan Catatan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Batal") }
            }
        )
    }
}
