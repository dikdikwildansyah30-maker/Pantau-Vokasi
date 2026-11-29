package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(val label: String, val badge: String) {
    SISWA("Siswa PKL", "Siswa"),
    GURU("Guru Pembimbing", "Guru"),
    DUDI("Pembimbing Industri / DUDI", "DUDI"),
    ADMIN("Admin Sekolah", "Admin");

    companion object {
        fun fromRaw(raw: String?): UserRole =
            enumValues<UserRole>().firstOrNull { it.name == raw } ?: SISWA
    }
}

enum class PlacementStatus(val label: String) {
    AKTIF("Aktif"),
    SELESAI("Selesai"),
    NONAKTIF("Nonaktif");

    companion object {
        fun fromRaw(raw: String?): PlacementStatus =
            enumValues<PlacementStatus>().firstOrNull { it.name == raw } ?: AKTIF
    }
}

enum class AbsensiSesi(val label: String) {
    PAGI("Pagi"),
    SORE("Sore"),
    IZIN("Izin"),
    SAKIT("Sakit");

    companion object {
        fun fromRaw(raw: String?): AbsensiSesi =
            enumValues<AbsensiSesi>().firstOrNull { it.name == raw } ?: PAGI
    }
}

enum class AbsensiStatus(val label: String) {
    HADIR("Hadir"),
    TERLAMBAT("Terlambat"),
    IZIN("Izin"),
    SAKIT("Sakit"),
    ALPA("Alpa");

    companion object {
        fun fromRaw(raw: String?): AbsensiStatus =
            enumValues<AbsensiStatus>().firstOrNull { it.name == raw } ?: HADIR
    }
}

enum class JurnalStatus(val label: String) {
    MENUNGGU("Menunggu Review"),
    DISETUJUI("Disetujui"),
    PERLU_REVISI("Perlu Revisi");

    companion object {
        fun fromRaw(raw: String?): JurnalStatus =
            enumValues<JurnalStatus>().firstOrNull { it.name == raw } ?: MENUNGGU
    }
}

enum class KunjunganStatus(val label: String) {
    TERJADWAL("Terjadwal"),
    SELESAI("Selesai");

    companion object {
        fun fromRaw(raw: String?): KunjunganStatus =
            enumValues<KunjunganStatus>().firstOrNull { it.name == raw } ?: TERJADWAL
    }
}

enum class NotifikasiType(val label: String) {
    JURNAL_REVISI("Revisi Jurnal"),
    JURNAL_DISETUJUI("Jurnal Disetujui"),
    JURNAL_BARU("Jurnal Baru"),
    KUNJUNGAN("Kunjungan Lapangan"),
    PENILAIAN("Penilaian PKL");

    companion object {
        fun fromRaw(raw: String?): NotifikasiType =
            enumValues<NotifikasiType>().firstOrNull { it.name == raw } ?: JURNAL_BARU
    }
}

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val role: String = UserRole.SISWA.name,
    val profileCompleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserDirectoryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val nama: String = "",
    val role: String = UserRole.SISWA.name,
    val instansiLabel: String = "",
    val kodeIdentitas: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SiswaProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val namaLengkap: String = "",
    val nisn: String = "",
    val kelas: String = "",
    val kompetensiKeahlian: String = "",
    val noHp: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GuruProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val namaLengkap: String = "",
    val nip: String = "",
    val programKeahlian: String = "",
    val noHp: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DudiProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val namaPembimbing: String = "",
    val namaPerusahaan: String = "",
    val bidangUsaha: String = "",
    val jabatan: String = "",
    val alamatPerusahaan: String = "",
    val noHp: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PenempatanPkl(
    @DocumentId val id: String = "",
    val siswaId: String = "",
    val siswaNama: String = "",
    val siswaKelas: String = "",
    val guruId: String = "",
    val guruNama: String = "",
    val dudiId: String = "",
    val dudiNama: String = "",
    val perusahaanNama: String = "",
    val memberUids: List<String> = emptyList(),
    val periodeMulai: String = "",
    val periodeSelesai: String = "",
    val status: String = PlacementStatus.AKTIF.name,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AbsensiRecord(
    @DocumentId val id: String = "",
    val penempatanId: String = "",
    val siswaId: String = "",
    val siswaNama: String = "",
    val guruId: String = "",
    val dudiId: String = "",
    val memberUids: List<String> = emptyList(),
    val tanggal: String = "",
    val sesi: String = AbsensiSesi.PAGI.name,
    val waktuCheckIn: String = "",
    val waktuCheckOut: String? = null,
    val statusKehadiran: String = AbsensiStatus.HADIR.name,
    val catatanLokasi: String = "",
    val diverifikasiOleh: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class JurnalHarian(
    @DocumentId val id: String = "",
    val penempatanId: String = "",
    val siswaId: String = "",
    val siswaNama: String = "",
    val guruId: String = "",
    val dudiId: String = "",
    val memberUids: List<String> = emptyList(),
    val tanggal: String = "",
    val judulKegiatan: String = "",
    val deskripsiKegiatan: String = "",
    val kompetensiTerkait: String = "",
    val durasiJam: Long = 8L,
    val status: String = JurnalStatus.MENUNGGU.name,
    val catatanRevisi: String? = null,
    val reviewerId: String? = null,
    val reviewerRole: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class KunjunganLapangan(
    @DocumentId val id: String = "",
    val penempatanId: String = "",
    val siswaId: String = "",
    val siswaNama: String = "",
    val guruId: String = "",
    val dudiId: String = "",
    val perusahaanNama: String = "",
    val memberUids: List<String> = emptyList(),
    val tanggalKunjungan: String = "",
    val topikMonitoring: String = "",
    val temuanLapangan: String = "",
    val rekomendasi: String = "",
    val statusKunjungan: String = KunjunganStatus.SELESAI.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PenilaianPkl(
    @DocumentId val id: String = "",
    val penempatanId: String = "",
    val siswaId: String = "",
    val siswaNama: String = "",
    val guruId: String = "",
    val dudiId: String = "",
    val perusahaanNama: String = "",
    val memberUids: List<String> = emptyList(),
    val penilaiId: String = "",
    val penilaiRole: String = UserRole.DUDI.name,
    val nilaiDisiplin: Long = 85L,
    val nilaiKompetensiTeknis: Long = 85L,
    val nilaiKerjasama: Long = 85L,
    val nilaiInisiatif: Long = 85L,
    val nilaiRataRata: Double = 85.0,
    val catatanEvaluasi: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotifikasiItem(
    @DocumentId val id: String = "",
    val targetUserId: String = "",
    val senderUserId: String = "",
    val penempatanId: String = "",
    val jurnalId: String? = null,
    val judul: String = "",
    val pesan: String = "",
    val tipe: String = NotifikasiType.JURNAL_REVISI.name,
    val sudahDibaca: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val penempatanId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderRole: String = UserRole.SISWA.name,
    val memberUids: List<String> = emptyList(),
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
