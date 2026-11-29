package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firestore.UiState
import com.example.data.firestore.unwrapFirestoreError
import com.example.data.model.AbsensiRecord
import com.example.data.model.AbsensiSesi
import com.example.data.model.AbsensiStatus
import com.example.data.model.ChatMessage
import com.example.data.model.JurnalHarian
import com.example.data.model.JurnalStatus
import com.example.data.model.KunjunganLapangan
import com.example.data.model.KunjunganStatus
import com.example.data.model.NotifikasiItem
import com.example.data.model.PenempatanPkl
import com.example.data.model.PenilaianPkl
import com.example.data.model.PlacementStatus
import com.example.data.model.UserAccount
import com.example.data.model.UserDirectoryEntry
import com.example.data.model.UserRole
import com.example.data.repository.PantauRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DudiScoreStat(
    val perusahaan: String,
    val rataRata: Double,
    val jumlahSiswa: Int
)

data class AdminAnalytics(
    val totalPenempatanAktif: Int = 0,
    val totalSiswaTerdaftar: Int = 0,
    val totalGuruTerdaftar: Int = 0,
    val totalDudiTerdaftar: Int = 0,
    val persentaseKehadiran: Float = 0f,
    val jurnalDisetujui: Int = 0,
    val jurnalMenunggu: Int = 0,
    val jurnalPerluRevisi: Int = 0,
    val rataRataNilaiNasional: Double = 0.0,
    val skorPerDudi: List<DudiScoreStat> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class PantauViewModel(
    private val repository: PantauRepository,
    val currentUserId: String,
    val currentUserEmail: String
) : ViewModel() {

    private fun <T> Flow<T>.toUiStateFlow(tag: String, fallbackMessage: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Stream error [$tag]", root)
                emit(UiState.Error(root.message ?: fallbackMessage))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val userState: StateFlow<UiState<UserAccount?>> = repository.observeCurrentUser(currentUserId)
        .toUiStateFlow("user", "Gagal memuat profil akun.")

    private val currentAccountFlow: Flow<UserAccount?> = userState.map {
        (it as? UiState.Success)?.data
    }

    private val isAdminFlow: Flow<Boolean> = currentAccountFlow.map { account ->
        account?.role == UserRole.ADMIN.name
    }

    val roleProfileState: StateFlow<Any?> = currentAccountFlow
        .flatMapLatest { account ->
            if (account == null) {
                flowOf<Any?>(null)
            } else {
                val role = UserRole.fromRaw(account.role)
                kotlinx.coroutines.flow.flow {
                    emit(repository.loadRoleProfile(currentUserId, role).getOrNull())
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    val directoryState: StateFlow<List<UserDirectoryEntry>> = currentAccountFlow
        .flatMapLatest { account ->
            if (account == null) flowOf(emptyList())
            else repository.observeUserDirectory(currentUserId).catch { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val adminUsersState: StateFlow<List<UserAccount>> = isAdminFlow
        .flatMapLatest { isAdmin ->
            if (isAdmin) repository.observeAllUsersForAdmin(currentUserId).catch { emit(emptyList()) }
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val penempatanState: StateFlow<UiState<List<PenempatanPkl>>> = currentAccountFlow
        .flatMapLatest { account ->
            if (account == null) flowOf(emptyList())
            else repository.observePenempatan(currentUserId, account.role == UserRole.ADMIN.name)
        }
        .toUiStateFlow("penempatan", "Gagal memuat daftar penempatan PKL.")

    val absensiState: StateFlow<UiState<List<AbsensiRecord>>> = currentAccountFlow
        .flatMapLatest { account ->
            if (account == null) flowOf(emptyList())
            else repository.observeAbsensi(currentUserId, account.role == UserRole.ADMIN.name)
        }
        .toUiStateFlow("absensi", "Gagal memuat data absensi.")

    val jurnalState: StateFlow<UiState<List<JurnalHarian>>> = currentAccountFlow
        .flatMapLatest { account ->
            if (account == null) flowOf(emptyList())
            else repository.observeJurnal(currentUserId, account.role == UserRole.ADMIN.name)
        }
        .toUiStateFlow("jurnal", "Gagal memuat jurnal harian.")

    val kunjunganState: StateFlow<UiState<List<KunjunganLapangan>>> = currentAccountFlow
        .flatMapLatest { account ->
            if (account == null) flowOf(emptyList())
            else repository.observeKunjungan(currentUserId, account.role == UserRole.ADMIN.name)
        }
        .toUiStateFlow("kunjungan", "Gagal memuat catatan kunjungan lapangan.")

    val penilaianState: StateFlow<UiState<List<PenilaianPkl>>> = currentAccountFlow
        .flatMapLatest { account ->
            if (account == null) flowOf(emptyList())
            else repository.observePenilaian(currentUserId, account.role == UserRole.ADMIN.name)
        }
        .toUiStateFlow("penilaian", "Gagal memuat penilaian PKL.")

    val notifikasiState: StateFlow<List<NotifikasiItem>> = currentAccountFlow
        .flatMapLatest { account ->
            if (account == null) flowOf(emptyList())
            else repository.observeNotifikasi(currentUserId).catch { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    private val _selectedPenempatanId = MutableStateFlow("")
    val selectedPenempatanId: StateFlow<String> = _selectedPenempatanId.asStateFlow()

    fun selectPenempatan(penempatanId: String) {
        _selectedPenempatanId.value = penempatanId
    }

    val chatMessagesState: StateFlow<UiState<List<ChatMessage>>> = combine(
        currentAccountFlow,
        penempatanState,
        _selectedPenempatanId
    ) { account, placementsUi, selectedId ->
        val placements = (placementsUi as? UiState.Success)?.data.orEmpty()
        val effectiveId = selectedId.takeIf { id -> placements.any { it.id == id } }
            ?: placements.firstOrNull()?.id.orEmpty()
        Triple(account, effectiveId, account?.role == UserRole.ADMIN.name)
    }.flatMapLatest { (account, placementId, isAdmin) ->
        if (account == null || placementId.isBlank()) {
            flowOf(emptyList())
        } else {
            repository.observeChatMessages(placementId, currentUserId, isAdmin)
        }
    }.toUiStateFlow("chat", "Gagal memuat pesan chat internal.")

    val adminAnalyticsState: StateFlow<AdminAnalytics> = combine(
        penempatanState,
        absensiState,
        jurnalState,
        penilaianState,
        directoryState
    ) { penempatanUi, absensiUi, jurnalUi, penilaianUi, directory ->
        val placements = (penempatanUi as? UiState.Success)?.data.orEmpty()
        val absensi = (absensiUi as? UiState.Success)?.data.orEmpty()
        val journals = (jurnalUi as? UiState.Success)?.data.orEmpty()
        val scores = (penilaianUi as? UiState.Success)?.data.orEmpty()

        val activePlacements = placements.count { it.status == PlacementStatus.AKTIF.name }
        val presentCount = absensi.count {
            it.statusKehadiran == AbsensiStatus.HADIR.name || it.statusKehadiran == AbsensiStatus.TERLAMBAT.name
        }
        val attendancePct = if (absensi.isEmpty()) 0f else (presentCount.toFloat() / absensi.size.toFloat()) * 100f

        val disetujui = journals.count { it.status == JurnalStatus.DISETUJUI.name }
        val menunggu = journals.count { it.status == JurnalStatus.MENUNGGU.name }
        val revisi = journals.count { it.status == JurnalStatus.PERLU_REVISI.name }

        val avgScore = if (scores.isEmpty()) 0.0 else scores.map { it.nilaiRataRata }.average()
        val dudiStats = scores.groupBy { it.perusahaanNama.ifBlank { "Mitra DUDI" } }
            .map { (company, list) ->
                DudiScoreStat(
                    perusahaan = company,
                    rataRata = list.map { it.nilaiRataRata }.average(),
                    jumlahSiswa = list.map { it.siswaId }.distinct().size
                )
            }
            .sortedByDescending { it.rataRata }

        AdminAnalytics(
            totalPenempatanAktif = activePlacements,
            totalSiswaTerdaftar = directory.count { it.role == UserRole.SISWA.name },
            totalGuruTerdaftar = directory.count { it.role == UserRole.GURU.name },
            totalDudiTerdaftar = directory.count { it.role == UserRole.DUDI.name },
            persentaseKehadiran = attendancePct,
            jurnalDisetujui = disetujui,
            jurnalMenunggu = menunggu,
            jurnalPerluRevisi = revisi,
            rataRataNilaiNasional = avgScore,
            skorPerDudi = dudiStats
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), AdminAnalytics())

    private val _previewRoleOverride = MutableStateFlow<UserRole?>(null)
    val previewRoleOverride: StateFlow<UserRole?> = _previewRoleOverride.asStateFlow()

    fun setPreviewRole(role: UserRole?) {
        _previewRoleOverride.value = role
    }

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun showFeedback(msg: String) {
        _feedbackMessage.value = msg
    }

    fun registerProfile(
        role: UserRole,
        displayName: String,
        identitasKode: String,
        subLabel: String,
        keahlianOrBidang: String,
        jabatanOrExtra: String,
        alamatPerusahaan: String,
        noHp: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.registerUserAndProfile(
                role = role,
                displayName = displayName,
                email = currentUserEmail,
                identitasKode = identitasKode,
                subLabel = subLabel,
                keahlianOrBidang = keahlianOrBidang,
                jabatanOrExtra = jabatanOrExtra,
                alamatPerusahaan = alamatPerusahaan,
                noHp = noHp
            )
            _isBusy.value = false
            _feedbackMessage.value = result.fold(
                onSuccess = { "Profil ${role.label} berhasil disimpan." },
                onFailure = { it.localizedMessage ?: "Gagal menyimpan profil." }
            )
        }
    }

    fun createPenempatan(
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
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createPenempatan(
                siswaId, siswaNama, siswaKelas, guruId, guruNama,
                dudiId, dudiNama, perusahaanNama, periodeMulai, periodeSelesai
            )
            _isBusy.value = false
            result.onSuccess { newId ->
                _selectedPenempatanId.value = newId
                _feedbackMessage.value = "Penempatan PKL berhasil ditautkan."
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "Gagal membuat penempatan PKL."
            }
        }
    }

    fun checkInAbsensi(
        placement: PenempatanPkl,
        sesi: AbsensiSesi,
        statusKehadiran: AbsensiStatus,
        catatanLokasi: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.recordAbsensi(
                placement = placement,
                tanggal = todayIsoDate(),
                sesi = sesi,
                waktuCheckIn = currentClockTime(),
                statusKehadiran = statusKehadiran,
                catatanLokasi = catatanLokasi.ifBlank { placement.perusahaanNama }
            )
            _isBusy.value = false
            _feedbackMessage.value = result.fold(
                onSuccess = { "Absensi ${sesi.label} tercatat pukul ${currentClockTime()}." },
                onFailure = { it.localizedMessage ?: "Gagal mencatat absensi." }
            )
        }
    }

    fun checkoutAbsensi(absensiId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.checkoutAbsensi(absensiId, currentClockTime())
            _isBusy.value = false
            _feedbackMessage.value = result.fold(
                onSuccess = { "Check-out sore berhasil dicatat." },
                onFailure = { it.localizedMessage ?: "Gagal check-out." }
            )
        }
    }

    fun verifyAbsensi(absensiId: String, status: AbsensiStatus) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.verifyAbsensi(absensiId, status)
            _isBusy.value = false
            _feedbackMessage.value = result.fold(
                onSuccess = { "Absensi diverifikasi sebagai ${status.label}." },
                onFailure = { it.localizedMessage ?: "Gagal memverifikasi absensi." }
            )
        }
    }

    fun submitJurnal(
        placement: PenempatanPkl,
        judulKegiatan: String,
        deskripsiKegiatan: String,
        kompetensiTerkait: String,
        durasiJam: Long
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.submitJurnal(
                placement = placement,
                tanggal = todayIsoDate(),
                judulKegiatan = judulKegiatan,
                deskripsiKegiatan = deskripsiKegiatan,
                kompetensiTerkait = kompetensiTerkait,
                durasiJam = durasiJam
            )
            _isBusy.value = false
            _feedbackMessage.value = result.fold(
                onSuccess = { "Jurnal harian berhasil dikirim & notifikasi terkirim ke pembimbing." },
                onFailure = { it.localizedMessage ?: "Gagal mengirim jurnal." }
            )
        }
    }

    fun resubmitJurnal(
        jurnal: JurnalHarian,
        judulKegiatan: String,
        deskripsiKegiatan: String,
        kompetensiTerkait: String,
        durasiJam: Long
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.resubmitJurnal(
                jurnal = jurnal,
                judulKegiatan = judulKegiatan,
                deskripsiKegiatan = deskripsiKegiatan,
                kompetensiTerkait = kompetensiTerkait,
                durasiJam = durasiJam
            )
            _isBusy.value = false
            _feedbackMessage.value = result.fold(
                onSuccess = { "Revisi jurnal berhasil dikirim ulang untuk direview." },
                onFailure = { it.localizedMessage ?: "Gagal mengirim revisi jurnal." }
            )
        }
    }

    fun reviewJurnal(
        jurnal: JurnalHarian,
        newStatus: JurnalStatus,
        catatanRevisi: String,
        reviewerRole: UserRole
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.reviewJurnal(jurnal, newStatus, catatanRevisi, reviewerRole)
            _isBusy.value = false
            _feedbackMessage.value = result.fold(
                onSuccess = {
                    if (newStatus == JurnalStatus.PERLU_REVISI) {
                        "Status diubah ke Perlu Revisi. Notifikasi otomatis telah dikirim."
                    } else {
                        "Jurnal disetujui. Notifikasi otomatis telah dikirim ke siswa."
                    }
                },
                onFailure = { it.localizedMessage ?: "Gagal mereview jurnal." }
            )
        }
    }

    fun saveKunjungan(
        placement: PenempatanPkl,
        tanggalKunjungan: String,
        topikMonitoring: String,
        temuanLapangan: String,
        rekomendasi: String,
        statusKunjungan: KunjunganStatus
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.saveKunjungan(
                placement, tanggalKunjungan, topikMonitoring, temuanLapangan, rekomendasi, statusKunjungan
            )
            _isBusy.value = false
            _feedbackMessage.value = result.fold(
                onSuccess = { "Catatan kunjungan lapangan berhasil disimpan." },
                onFailure = { it.localizedMessage ?: "Gagal menyimpan catatan kunjungan." }
            )
        }
    }

    fun savePenilaian(
        placement: PenempatanPkl,
        penilaiRole: UserRole,
        disiplin: Long,
        teknis: Long,
        kerjasama: Long,
        inisiatif: Long,
        catatanEvaluasi: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.savePenilaian(
                placement, penilaiRole, disiplin, teknis, kerjasama, inisiatif, catatanEvaluasi
            )
            _isBusy.value = false
            _feedbackMessage.value = result.fold(
                onSuccess = { "Penilaian PKL berhasil disimpan." },
                onFailure = { it.localizedMessage ?: "Gagal menyimpan penilaian." }
            )
        }
    }

    fun markNotifikasiRead(notifId: String) {
        viewModelScope.launch {
            repository.markNotifikasiRead(notifId)
        }
    }

    fun sendChatMessage(
        placement: PenempatanPkl,
        senderName: String,
        senderRole: UserRole,
        text: String
    ) {
        viewModelScope.launch {
            val result = repository.sendChatMessage(placement, senderName, senderRole, text)
            result.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "Gagal mengirim pesan."
            }
        }
    }

    companion object {
        private const val TAG = "PantauVM"
        private const val STOP_TIMEOUT_MILLIS = 5000L

        fun todayIsoDate(): String =
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

        fun currentClockTime(): String =
            SimpleDateFormat("HH:mm", Locale.US).format(Date())
    }
}
