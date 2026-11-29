package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AssignmentLate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.NotifikasiItem
import com.example.data.model.NotifikasiType
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.TealVibrant

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotifikasiSheet(
    notifikasiList: List<NotifikasiItem>,
    onDismiss: () -> Unit,
    onMarkRead: (String) -> Unit,
    onOpenJurnal: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text("Notifikasi Otomatis", style = MaterialTheme.typography.titleLarge)
            Text(
                text = "Pemberitahuan otomatis saat jurnal perlu revisi atau mendapat persetujuan.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))

            if (notifikasiList.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.height(8.dp))
                    Text("Belum ada notifikasi.", style = MaterialTheme.typography.bodyMedium)
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(notifikasiList, key = { it.id }) { notif ->
                        val tipe = NotifikasiType.fromRaw(notif.tipe)
                        val iconColor = when (tipe) {
                            NotifikasiType.JURNAL_REVISI -> CrimsonError
                            NotifikasiType.JURNAL_DISETUJUI -> EmeraldSuccess
                            else -> TealVibrant
                        }
                        Surface(
                            color = if (!notif.sudahDibaca) {
                                iconColor.copy(alpha = 0.10f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (!notif.sudahDibaca) onMarkRead(notif.id)
                                    onDismiss()
                                    if (tipe == NotifikasiType.JURNAL_REVISI ||
                                        tipe == NotifikasiType.JURNAL_DISETUJUI ||
                                        tipe == NotifikasiType.JURNAL_BARU
                                    ) {
                                        onOpenJurnal()
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (tipe == NotifikasiType.JURNAL_REVISI) {
                                        Icons.Default.AssignmentLate
                                    } else {
                                        Icons.Default.CheckCircle
                                    },
                                    contentDescription = null,
                                    tint = iconColor
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = notif.judul,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = if (!notif.sudahDibaca) FontWeight.Bold else FontWeight.Medium
                                        )
                                    )
                                    Text(notif.pesan, style = MaterialTheme.typography.bodySmall)
                                }
                                if (!notif.sudahDibaca) {
                                    TextButton(onClick = { onMarkRead(notif.id) }) {
                                        Text("Dibaca")
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
