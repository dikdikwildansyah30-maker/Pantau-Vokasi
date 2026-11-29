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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.data.model.AbsensiRecord
import com.example.data.model.AbsensiSesi
import com.example.data.model.AbsensiStatus
import com.example.data.model.PenempatanPkl
import com.example.data.model.UserRole
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.TealVibrant
import com.example.ui.viewmodel.PantauViewModel

@Composable
fun AbsensiScreen(
    activeRole: UserRole,
    placements: List<PenempatanPkl>,
    absensiList: List<AbsensiRecord>,
    onRecordAbsensi: (PenempatanPkl, AbsensiSesi, AbsensiStatus, String) -> Unit,
    onCheckoutAbsensi: (String) -> Unit,
    onVerifyAbsensi: (String, AbsensiStatus) -> Unit
) {
    val activePlacement = placements.firstOrNull()
    var lokasiNote by remember(activePlacement) {
        mutableStateOf(activePlacement?.perusahaanNama.orEmpty())
    }
    val today = PantauViewModel.todayIsoDate()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Monitoring Absensi PKL", style = MaterialTheme.typography.titleLarge)
            Text(
                text = "Pencatatan kehadiran pagi & sore beserta verifikasi pembimbing.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (activePlacement != null && (activeRole == UserRole.SISWA || activeRole == UserRole.ADMIN)) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Check-In / Check-Out Hari Ini ($today)", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = lokasiNote,
                            onValueChange = { lokasiNote = it },
                            label = { Text("Lokasi / Catatan Kehadiran") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    onRecordAbsensi(activePlacement, AbsensiSesi.PAGI, AbsensiStatus.HADIR, lokasiNote)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = TealVibrant),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("absensi_pagi_btn")
                            ) {
                                Icon(Icons.Default.Login, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Absen Pagi")
                            }
                            FilledTonalButton(
                                onClick = {
                                    val todayPagi = absensiList.firstOrNull {
                                        it.penempatanId == activePlacement.id && it.tanggal == today && it.sesi == AbsensiSesi.PAGI.name
                                    }
                                    if (todayPagi != null && todayPagi.waktuCheckOut.isNullOrBlank()) {
                                        onCheckoutAbsensi(todayPagi.id)
                                    } else {
                                        onRecordAbsensi(activePlacement, AbsensiSesi.SORE, AbsensiStatus.HADIR, lokasiNote)
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("absensi_sore_btn")
                            ) {
                                Icon(Icons.Default.Logout, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Absen Sore")
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    onRecordAbsensi(activePlacement, AbsensiSesi.IZIN, AbsensiStatus.IZIN, lokasiNote)
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Ajukan Izin")
                            }
                            OutlinedButton(
                                onClick = {
                                    onRecordAbsensi(activePlacement, AbsensiSesi.SAKIT, AbsensiStatus.SAKIT, lokasiNote)
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Lapor Sakit")
                            }
                        }
                    }
                }
            }
        }

        if (absensiList.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.height(6.dp))
                        Text("Belum ada riwayat absensi.", style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
        } else {
            items(absensiList, key = { it.id }) { abs ->
                val statusEnum = AbsensiStatus.fromRaw(abs.statusKehadiran)
                val badgeColor = when (statusEnum) {
                    AbsensiStatus.HADIR -> EmeraldSuccess
                    AbsensiStatus.TERLAMBAT, AbsensiStatus.IZIN -> AmberWarning
                    AbsensiStatus.SAKIT, AbsensiStatus.ALPA -> CrimsonError
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${abs.siswaNama} • Sesi ${abs.sesi}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "${abs.tanggal} • Masuk ${abs.waktuCheckIn}" +
                                        (abs.waktuCheckOut?.let { " • Pulang $it" } ?: ""),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                color = badgeColor.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = statusEnum.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = badgeColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        if (abs.catatanLokasi.isNotBlank()) {
                            Text(
                                text = "Lokasi/Ket: ${abs.catatanLokasi}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (!abs.diverifikasiOleh.isNullOrBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldSuccess)
                                Spacer(Modifier.width(4.dp))
                                Text("Terverifikasi Pembimbing", style = MaterialTheme.typography.labelSmall, color = EmeraldSuccess)
                            }
                        } else if (activeRole == UserRole.GURU || activeRole == UserRole.DUDI || activeRole == UserRole.ADMIN) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilledTonalButton(
                                    onClick = { onVerifyAbsensi(abs.id, AbsensiStatus.HADIR) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text("Verifikasi Hadir")
                                }
                                OutlinedButton(
                                    onClick = { onVerifyAbsensi(abs.id, AbsensiStatus.TERLAMBAT) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text("Terlambat")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
