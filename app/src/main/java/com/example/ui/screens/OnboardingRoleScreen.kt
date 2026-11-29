package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SupervisedUserCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.UserRole

private const val BOOTSTRAP_ADMIN_EMAIL = "dikdikwildansyah30@guru.smk.belajar.id"

@Composable
fun OnboardingRoleScreen(
    email: String,
    defaultDisplayName: String,
    isBusy: Boolean,
    feedbackMessage: String?,
    onSubmitProfile: (
        role: UserRole,
        displayName: String,
        identitasKode: String,
        subLabel: String,
        keahlianOrBidang: String,
        jabatanOrExtra: String,
        alamatPerusahaan: String,
        noHp: String
    ) -> Unit,
    onSignOut: () -> Unit
) {
    val canRegisterAdmin = email.equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)
    val availableRoles = remember(canRegisterAdmin) {
        if (canRegisterAdmin) {
            listOf(UserRole.ADMIN, UserRole.GURU, UserRole.SISWA, UserRole.DUDI)
        } else {
            listOf(UserRole.SISWA, UserRole.GURU, UserRole.DUDI)
        }
    }

    var selectedRole by remember {
        mutableStateOf(if (canRegisterAdmin) UserRole.ADMIN else UserRole.SISWA)
    }
    var nama by remember { mutableStateOf(defaultDisplayName) }
    var identitasKode by remember { mutableStateOf("") }
    var subLabel by remember { mutableStateOf("") }
    var keahlianOrBidang by remember { mutableStateOf("") }
    var jabatanOrExtra by remember { mutableStateOf("") }
    var alamatPerusahaan by remember { mutableStateOf("") }
    var noHp by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 560.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_pantau_vokasi_emblem),
                        contentDescription = "Logo PantauVokasi",
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("Lengkapi Profil PantauVokasi", style = MaterialTheme.typography.titleLarge)
                        Text(email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                TextButton(onClick = onSignOut) {
                    Text("Ganti Akun")
                }
            }

            Spacer(Modifier.height(16.dp))

            Text("Pilih Peran Anda", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                availableRoles.forEach { role ->
                    val icon = when (role) {
                        UserRole.SISWA -> Icons.Default.School
                        UserRole.GURU -> Icons.Default.SupervisedUserCircle
                        UserRole.DUDI -> Icons.Default.Business
                        UserRole.ADMIN -> Icons.Default.AdminPanelSettings
                    }
                    FilterChip(
                        selected = selectedRole == role,
                        onClick = { selectedRole = role },
                        label = { Text(role.badge) },
                        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.testTag("role_chip_${role.name.lowercase()}")
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = when (selectedRole) {
                            UserRole.SISWA -> "Profil Siswa Peserta PKL"
                            UserRole.GURU -> "Profil Guru Pembimbing Sekolah"
                            UserRole.DUDI -> "Profil Pembimbing Industri / DUDI"
                            UserRole.ADMIN -> "Profil Admin Statistik & Penempatan"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )

                    OutlinedTextField(
                        value = nama,
                        onValueChange = { nama = it },
                        label = { Text("Nama Lengkap") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_name_input")
                    )

                    OutlinedTextField(
                        value = identitasKode,
                        onValueChange = { identitasKode = it },
                        label = {
                            Text(
                                when (selectedRole) {
                                    UserRole.SISWA -> "NISN / NIS"
                                    UserRole.GURU -> "NIP / NUPTK"
                                    UserRole.DUDI -> "ID Karyawan / NIK"
                                    UserRole.ADMIN -> "Kode Admin / NIP"
                                }
                            )
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_id_input")
                    )

                    when (selectedRole) {
                        UserRole.SISWA -> {
                            OutlinedTextField(
                                value = subLabel,
                                onValueChange = { subLabel = it },
                                label = { Text("Kelas (contoh: XII RPL 1)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = keahlianOrBidang,
                                onValueChange = { keahlianOrBidang = it },
                                label = { Text("Kompetensi Keahlian") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        UserRole.GURU -> {
                            OutlinedTextField(
                                value = keahlianOrBidang,
                                onValueChange = { keahlianOrBidang = it },
                                label = { Text("Program Keahlian / Jurusan") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        UserRole.DUDI -> {
                            OutlinedTextField(
                                value = subLabel,
                                onValueChange = { subLabel = it },
                                label = { Text("Nama Perusahaan / Industri (DUDI)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = keahlianOrBidang,
                                onValueChange = { keahlianOrBidang = it },
                                label = { Text("Bidang Usaha") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = jabatanOrExtra,
                                onValueChange = { jabatanOrExtra = it },
                                label = { Text("Jabatan Pembimbing") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = alamatPerusahaan,
                                onValueChange = { alamatPerusahaan = it },
                                label = { Text("Alamat Perusahaan") },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        UserRole.ADMIN -> {
                            OutlinedTextField(
                                value = subLabel,
                                onValueChange = { subLabel = it },
                                label = { Text("Unit Sekolah / Jabatan") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    OutlinedTextField(
                        value = noHp,
                        onValueChange = { noHp = it },
                        label = { Text("Nomor WhatsApp / HP") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (!feedbackMessage.isNullOrBlank()) {
                        Text(
                            text = feedbackMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Button(
                        onClick = {
                            onSubmitProfile(
                                selectedRole,
                                nama,
                                identitasKode,
                                subLabel,
                                keahlianOrBidang,
                                jabatanOrExtra,
                                alamatPerusahaan,
                                noHp
                            )
                        },
                        enabled = !isBusy && nama.isNotBlank() && identitasKode.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("save_profile_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.CheckCircle, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Simpan & Masuk Dashboard")
                        }
                    }
                }
            }
        }
    }
}
