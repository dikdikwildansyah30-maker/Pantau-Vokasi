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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SupervisedUserCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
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
import com.example.data.model.PenempatanPkl
import com.example.data.model.UserDirectoryEntry
import com.example.data.model.UserRole
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.TealVibrant

@Composable
fun SiswaBimbinganScreen(
    currentUserId: String,
    currentUserName: String,
    activeRole: UserRole,
    placements: List<PenempatanPkl>,
    directory: List<UserDirectoryEntry>,
    showCreateDialogExternal: Boolean,
    onDismissCreateDialogExternal: () -> Unit,
    onCreatePlacement: (
        siswaId: String,
        siswaNama: String,
        siswaKelas: String,
        guruId: String,
        guruNama: String,
        dudiId: String,
        dudiNama: String,
        perusahaanNama: String,
        periodeMulai: String,
        periodeSelesai: String
    ) -> Unit,
    onOpenChatForPlacement: (PenempatanPkl) -> Unit,
    onOpenJurnalForPlacement: (PenempatanPkl) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var showDialogLocal by remember { mutableStateOf(false) }
    val showDialog = showDialogLocal || showCreateDialogExternal

    val filtered = remember(placements, searchQuery) {
        if (searchQuery.isBlank()) placements
        else placements.filter {
            it.siswaNama.contains(searchQuery, ignoreCase = true) ||
                it.perusahaanNama.contains(searchQuery, ignoreCase = true) ||
                it.guruNama.contains(searchQuery, ignoreCase = true)
        }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showDialogLocal = true },
                containerColor = TealVibrant,
                modifier = Modifier.testTag("add_placement_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Tambah Penempatan PKL")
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
            Text("Daftar Siswa Bimbingan & Penempatan", style = MaterialTheme.typography.titleLarge)
            Text(
                text = "Relasi Siswa, Guru Pembimbing, dan DUDI melalui Penempatan PKL.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Cari nama siswa, perusahaan, atau guru...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))

            if (filtered.isEmpty()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Default.SupervisedUserCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text("Belum ada siswa bimbingan yang cocok.", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Tekan tombol + untuk menautkan Siswa, Guru Pembimbing, dan Pembimbing DUDI.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 84.dp)
                ) {
                    items(filtered, key = { it.id }) { item ->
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
                                            text = item.siswaNama,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Text(
                                            text = item.siswaKelas,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(
                                        color = EmeraldSuccess.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = item.status,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = EmeraldSuccess,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.Business,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "${item.perusahaanNama} (DUDI: ${item.dudiNama})",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }

                                Text(
                                    text = "Guru Pembimbing: ${item.guruNama} • ${item.periodeMulai} s/d ${item.periodeSelesai}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilledTonalButton(
                                        onClick = { onOpenChatForPlacement(item) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Chat")
                                    }
                                    OutlinedButton(
                                        onClick = { onOpenJurnalForPlacement(item) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Lihat Jurnal")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        CreatePlacementDialog(
            currentUserId = currentUserId,
            currentUserName = currentUserName,
            activeRole = activeRole,
            directory = directory,
            onDismiss = {
                showDialogLocal = false
                onDismissCreateDialogExternal()
            },
            onConfirm = { sId, sNama, sKelas, gId, gNama, dId, dNama, perusahaan, mulai, selesai ->
                showDialogLocal = false
                onDismissCreateDialogExternal()
                onCreatePlacement(sId, sNama, sKelas, gId, gNama, dId, dNama, perusahaan, mulai, selesai)
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreatePlacementDialog(
    currentUserId: String,
    currentUserName: String,
    activeRole: UserRole,
    directory: List<UserDirectoryEntry>,
    onDismiss: () -> Unit,
    onConfirm: (
        siswaId: String,
        siswaNama: String,
        siswaKelas: String,
        guruId: String,
        guruNama: String,
        dudiId: String,
        dudiNama: String,
        perusahaanNama: String,
        periodeMulai: String,
        periodeSelesai: String
    ) -> Unit
) {
    val siswaOptions = remember(directory) { directory.filter { it.role == UserRole.SISWA.name } }
    val guruOptions = remember(directory) { directory.filter { it.role == UserRole.GURU.name } }
    val dudiOptions = remember(directory) { directory.filter { it.role == UserRole.DUDI.name } }

    var selectedSiswa by remember {
        mutableStateOf(
            siswaOptions.firstOrNull { it.userId == currentUserId } ?: siswaOptions.firstOrNull()
        )
    }
    var selectedGuru by remember {
        mutableStateOf(
            guruOptions.firstOrNull { it.userId == currentUserId } ?: guruOptions.firstOrNull()
        )
    }
    var selectedDudi by remember {
        mutableStateOf(
            dudiOptions.firstOrNull { it.userId == currentUserId } ?: dudiOptions.firstOrNull()
        )
    }

    var siswaNamaManual by remember {
        mutableStateOf(
            selectedSiswa?.nama ?: if (activeRole == UserRole.SISWA) currentUserName else "Siswa Bimbingan"
        )
    }
    var siswaKelasManual by remember { mutableStateOf(selectedSiswa?.instansiLabel ?: "XII RPL 1") }
    var guruNamaManual by remember {
        mutableStateOf(
            selectedGuru?.nama ?: if (activeRole == UserRole.GURU) currentUserName else "Guru Pembimbing"
        )
    }
    var dudiNamaManual by remember {
        mutableStateOf(
            selectedDudi?.nama ?: if (activeRole == UserRole.DUDI) currentUserName else "Pembimbing Industri"
        )
    }
    var perusahaanNama by remember {
        mutableStateOf(selectedDudi?.instansiLabel ?: "PT Mitra Vokasi Indonesia")
    }
    var periodeMulai by remember { mutableStateOf("2026-07-01") }
    var periodeSelesai by remember { mutableStateOf("2026-12-31") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tautkan Penempatan PKL") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DirectoryPickerField(
                    label = "Pilih Siswa dari Direktori",
                    selectedText = selectedSiswa?.let { "${it.nama} (${it.instansiLabel})" } ?: "Gunakan input manual / akun aktif",
                    options = siswaOptions,
                    onSelect = { entry ->
                        selectedSiswa = entry
                        siswaNamaManual = entry.nama
                        siswaKelasManual = entry.instansiLabel.ifBlank { "XII Vokasi" }
                    }
                )
                OutlinedTextField(
                    value = siswaNamaManual,
                    onValueChange = { siswaNamaManual = it },
                    label = { Text("Nama Siswa") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = siswaKelasManual,
                    onValueChange = { siswaKelasManual = it },
                    label = { Text("Kelas Siswa") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                DirectoryPickerField(
                    label = "Pilih Guru Pembimbing",
                    selectedText = selectedGuru?.nama ?: "Gunakan akun aktif / manual",
                    options = guruOptions,
                    onSelect = { entry ->
                        selectedGuru = entry
                        guruNamaManual = entry.nama
                    }
                )
                OutlinedTextField(
                    value = guruNamaManual,
                    onValueChange = { guruNamaManual = it },
                    label = { Text("Nama Guru Pembimbing") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                DirectoryPickerField(
                    label = "Pilih Pembimbing DUDI",
                    selectedText = selectedDudi?.let { "${it.nama} (${it.instansiLabel})" } ?: "Gunakan akun aktif / manual",
                    options = dudiOptions,
                    onSelect = { entry ->
                        selectedDudi = entry
                        dudiNamaManual = entry.nama
                        if (entry.instansiLabel.isNotBlank()) perusahaanNama = entry.instansiLabel
                    }
                )
                OutlinedTextField(
                    value = dudiNamaManual,
                    onValueChange = { dudiNamaManual = it },
                    label = { Text("Nama Pembimbing Industri / DUDI") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = perusahaanNama,
                    onValueChange = { perusahaanNama = it },
                    label = { Text("Nama Perusahaan / DUDI") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = periodeMulai,
                        onValueChange = { periodeMulai = it },
                        label = { Text("Mulai") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = periodeSelesai,
                        onValueChange = { periodeSelesai = it },
                        label = { Text("Selesai") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val sId = selectedSiswa?.userId ?: currentUserId
                    val gId = selectedGuru?.userId ?: currentUserId
                    val dId = selectedDudi?.userId ?: currentUserId
                    onConfirm(
                        sId,
                        siswaNamaManual.ifBlank { currentUserName },
                        siswaKelasManual.ifBlank { "XII Vokasi" },
                        gId,
                        guruNamaManual.ifBlank { currentUserName },
                        dId,
                        dudiNamaManual.ifBlank { currentUserName },
                        perusahaanNama.ifBlank { "Mitra Industri" },
                        periodeMulai,
                        periodeSelesai
                    )
                }
            ) {
                Text("Simpan Penempatan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DirectoryPickerField(
    label: String,
    selectedText: String,
    options: List<UserDirectoryEntry>,
    onSelect: (UserDirectoryEntry) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { if (options.isNotEmpty()) expanded = !expanded }
    ) {
        OutlinedTextField(
            value = selectedText,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { entry ->
                DropdownMenuItem(
                    text = { Text("${entry.nama} • ${entry.instansiLabel}") },
                    onClick = {
                        expanded = false
                        onSelect(entry)
                    }
                )
            }
        }
    }
}
