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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.PenempatanPkl
import com.example.data.model.PenilaianPkl
import com.example.data.model.UserRole
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.TealVibrant
import kotlin.math.roundToLong

@Composable
fun PenilaianScreen(
    activeRole: UserRole,
    placements: List<PenempatanPkl>,
    penilaianList: List<PenilaianPkl>,
    onSavePenilaian: (PenempatanPkl, Long, Long, Long, Long, String) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    val activePlacement = placements.firstOrNull()

    Scaffold(
        floatingActionButton = {
            if (activePlacement != null && activeRole != UserRole.SISWA) {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    containerColor = TealVibrant,
                    modifier = Modifier.testTag("add_penilaian_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Input Nilai PKL")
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
            Text("Penilaian PKL", style = MaterialTheme.typography.titleLarge)
            Text(
                text = "Evaluasi aspek disiplin, kompetensi teknis, kerjasama, dan inisiatif siswa.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))

            if (penilaianList.isEmpty()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.Assessment, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.height(6.dp))
                        Text("Belum ada penilaian PKL.", style = MaterialTheme.typography.titleSmall)
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 84.dp)
                ) {
                    items(penilaianList, key = { it.id }) { nilai ->
                        val predikat = when {
                            nilai.nilaiRataRata >= 90 -> "A (Sangat Baik)"
                            nilai.nilaiRataRata >= 80 -> "B (Baik)"
                            nilai.nilaiRataRata >= 70 -> "C (Cukup)"
                            else -> "D (Perlu Pembinaan)"
                        }

                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = nilai.siswaNama,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Text(
                                            text = "${nilai.perusahaanNama} • Penilai: ${nilai.penilaiRole}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(
                                        color = EmeraldSuccess.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            horizontalAlignment = Alignment.End
                                        ) {
                                            Text(
                                                text = String.format("%.1f", nilai.nilaiRataRata),
                                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                                color = EmeraldSuccess
                                            )
                                            Text(
                                                text = predikat,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = EmeraldSuccess
                                            )
                                        }
                                    }
                                }

                                ScoreMetricBar("Disiplin & Etika", nilai.nilaiDisiplin)
                                ScoreMetricBar("Kompetensi Teknis", nilai.nilaiKompetensiTeknis)
                                ScoreMetricBar("Kerjasama Tim", nilai.nilaiKerjasama)
                                ScoreMetricBar("Inisiatif Kerja", nilai.nilaiInisiatif)

                                if (nilai.catatanEvaluasi.isNotBlank()) {
                                    Text(
                                        text = "Catatan: ${nilai.catatanEvaluasi}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
        var disiplin by remember { mutableFloatStateOf(88f) }
        var teknis by remember { mutableFloatStateOf(85f) }
        var kerjasama by remember { mutableFloatStateOf(90f) }
        var inisiatif by remember { mutableFloatStateOf(84f) }
        var catatan by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Input Penilaian PKL") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${activePlacement.siswaNama} • ${activePlacement.perusahaanNama}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    ScoreSliderField("Disiplin & Kehadiran", disiplin) { disiplin = it }
                    ScoreSliderField("Kompetensi Teknis", teknis) { teknis = it }
                    ScoreSliderField("Kerjasama & Komunikasi", kerjasama) { kerjasama = it }
                    ScoreSliderField("Inisiatif & Tanggung Jawab", inisiatif) { inisiatif = it }
                    OutlinedTextField(
                        value = catatan,
                        onValueChange = { catatan = it },
                        label = { Text("Catatan Evaluasi") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showAddDialog = false
                        onSavePenilaian(
                            activePlacement,
                            disiplin.roundToLong(),
                            teknis.roundToLong(),
                            kerjasama.roundToLong(),
                            inisiatif.roundToLong(),
                            catatan
                        )
                    }
                ) {
                    Text("Simpan Nilai")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun ScoreMetricBar(label: String, score: Long) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall)
            Text("$score / 100", style = MaterialTheme.typography.labelSmall, color = CyanElectric)
        }
        Spacer(Modifier.height(2.dp))
        LinearProgressIndicator(
            progress = { (score.toFloat() / 100f).coerceIn(0f, 1f) },
            color = TealVibrant,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
        )
    }
}

@Composable
private fun ScoreSliderField(label: String, value: Float, onValueChange: (Float) -> Unit) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall)
            Text("${value.roundToLong()}", style = MaterialTheme.typography.labelLarge)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 50f..100f
        )
    }
}
