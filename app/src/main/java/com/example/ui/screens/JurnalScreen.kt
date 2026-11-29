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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.data.model.JurnalHarian
import com.example.data.model.JurnalStatus
import com.example.data.model.PenempatanPkl
import com.example.data.model.UserRole
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.TealVibrant

@Composable
fun JurnalScreen(
    activeRole: UserRole,
    placements: List<PenempatanPkl>,
    jurnalList: List<JurnalHarian>,
    onSubmitJurnal: (PenempatanPkl, String, String, String, Long) -> Unit,
    onResubmitJurnal: (JurnalHarian, String, String, String, Long) -> Unit,
    onReviewJurnal: (JurnalHarian, JurnalStatus, String) -> Unit
) {
    var statusFilter by remember { mutableStateOf<JurnalStatus?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingJurnal by remember { mutableStateOf<JurnalHarian?>(null) }
    var reviewingJurnal by remember { mutableStateOf<JurnalHarian?>(null) }

    val filtered = remember(jurnalList, statusFilter) {
        if (statusFilter == null) jurnalList
        else jurnalList.filter { it.status == statusFilter?.name }
    }
    val activePlacement = placements.firstOrNull()

    Scaffold(
        floatingActionButton = {
            if (activePlacement != null && (activeRole == UserRole.SISWA || activeRole == UserRole.ADMIN)) {
                FloatingActionButton(
                    onClick = { showCreateDialog = true },
                    containerColor = TealVibrant,
                    modifier = Modifier.testTag("add_jurnal_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Tulis Jurnal Harian")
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
            Text("Review Jurnal Harian", style = MaterialTheme.typography.titleLarge)
            Text(
                text = "Siswa menulis jurnal, Guru/DUDI menyetujui atau meminta revisi dengan notifikasi otomatis.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = statusFilter == null,
                        onClick = { statusFilter = null },
                        label = { Text("Semua (${jurnalList.size})") }
                    )
                }
                items(JurnalStatus.entries) { st ->
                    val count = jurnalList.count { it.status == st.name }
                    FilterChip(
                        selected = statusFilter == st,
                        onClick = { statusFilter = st },
                        label = { Text("${st.label} ($count)") }
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            if (filtered.isEmpty()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.AssignmentTurnedIn, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.height(6.dp))
                        Text("Belum ada jurnal pada filter ini.", style = MaterialTheme.typography.titleSmall)
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 84.dp)
                ) {
                    items(filtered, key = { it.id }) { jurnal ->
                        val st = JurnalStatus.fromRaw(jurnal.status)
                        val badgeColor = when (st) {
                            JurnalStatus.DISETUJUI -> EmeraldSuccess
                            JurnalStatus.MENUNGGU -> AmberWarning
                            JurnalStatus.PERLU_REVISI -> CrimsonError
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
                                            text = jurnal.judulKegiatan,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Text(
                                            text = "${jurnal.siswaNama} • ${jurnal.tanggal} • ${jurnal.durasiJam} jam",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(
                                        color = badgeColor.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = st.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = badgeColor,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                Text(jurnal.deskripsiKegiatan, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = "Kompetensi: ${jurnal.kompetensiTerkait}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )

                                if (!jurnal.catatanRevisi.isNullOrBlank()) {
                                    Surface(
                                        color = if (st == JurnalStatus.PERLU_REVISI) {
                                            MaterialTheme.colorScheme.errorContainer
                                        } else {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Catatan ${jurnal.reviewerRole ?: "Pembimbing"}: ${jurnal.catatanRevisi}",
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }

                                if (st != JurnalStatus.DISETUJUI) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (activeRole == UserRole.SISWA && st == JurnalStatus.PERLU_REVISI) {
                                            Button(
                                                onClick = { editingJurnal = jurnal },
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Icon(Icons.Default.Edit, contentDescription = null)
                                                Spacer(Modifier.width(6.dp))
                                                Text("Perbaiki & Kirim Ulang")
                                            }
                                        }
                                        if (activeRole == UserRole.GURU || activeRole == UserRole.DUDI || activeRole == UserRole.ADMIN) {
                                            Button(
                                                onClick = { onReviewJurnal(jurnal, JurnalStatus.DISETUJUI, "Kegiatan disetujui.") },
                                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Default.Check, contentDescription = null)
                                                Spacer(Modifier.width(4.dp))
                                                Text("Setujui")
                                            }
                                            OutlinedButton(
                                                onClick = { reviewingJurnal = jurnal },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Default.RateReview, contentDescription = null)
                                                Spacer(Modifier.width(4.dp))
                                                Text("Minta Revisi")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog && activePlacement != null) {
        JurnalEditorDialog(
            title = "Tulis Jurnal Harian",
            initialJudul = "",
            initialDeskripsi = "",
            initialKompetensi = "",
            initialDurasi = "8",
            onDismiss = { showCreateDialog = false },
            onConfirm = { judul, desc, komp, durasi ->
                showCreateDialog = false
                onSubmitJurnal(activePlacement, judul, desc, komp, durasi)
            }
        )
    }

    val toEdit = editingJurnal
    if (toEdit != null) {
        JurnalEditorDialog(
            title = "Perbaiki Jurnal (Revisi)",
            initialJudul = toEdit.judulKegiatan,
            initialDeskripsi = toEdit.deskripsiKegiatan,
            initialKompetensi = toEdit.kompetensiTerkait,
            initialDurasi = toEdit.durasiJam.toString(),
            onDismiss = { editingJurnal = null },
            onConfirm = { judul, desc, komp, durasi ->
                editingJurnal = null
                onResubmitJurnal(toEdit, judul, desc, komp, durasi)
            }
        )
    }

    val toReview = reviewingJurnal
    if (toReview != null) {
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { reviewingJurnal = null },
            title = { Text("Minta Revisi Jurnal") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Notifikasi revisi akan dikirim otomatis ke ${toReview.siswaNama} dan pembimbing terkait.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Catatan Revisi") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        reviewingJurnal = null
                        onReviewJurnal(toReview, JurnalStatus.PERLU_REVISI, note)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonError)
                ) {
                    Text("Kirim Revisi")
                }
            },
            dismissButton = {
                TextButton(onClick = { reviewingJurnal = null }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun JurnalEditorDialog(
    title: String,
    initialJudul: String,
    initialDeskripsi: String,
    initialKompetensi: String,
    initialDurasi: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, Long) -> Unit
) {
    var judul by remember { mutableStateOf(initialJudul) }
    var deskripsi by remember { mutableStateOf(initialDeskripsi) }
    var kompetensi by remember { mutableStateOf(initialKompetensi) }
    var durasiText by remember { mutableStateOf(initialDurasi) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = judul,
                    onValueChange = { judul = it },
                    label = { Text("Judul Kegiatan (min 3 karakter)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = deskripsi,
                    onValueChange = { deskripsi = it },
                    label = { Text("Rincian Aktivitas & Hasil Kerja") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = kompetensi,
                    onValueChange = { kompetensi = it },
                    label = { Text("Kompetensi / Mata Pelajaran Terkait") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = durasiText,
                    onValueChange = { durasiText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Durasi Jam (1-16)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val durasi = (durasiText.toLongOrNull() ?: 8L).coerceIn(1L, 16L)
                    onConfirm(judul, deskripsi, kompetensi, durasi)
                },
                enabled = judul.trim().length >= 3 && deskripsi.trim().length >= 5
            ) {
                Text("Kirim Jurnal")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
