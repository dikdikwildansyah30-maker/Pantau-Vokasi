package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firestore.OperationType
import com.example.data.firestore.handleFirestoreError
import com.example.data.model.AbsensiRecord
import com.example.data.model.AbsensiSesi
import com.example.data.model.AbsensiStatus
import com.example.data.model.ChatMessage
import com.example.data.model.DudiProfile
import com.example.data.model.GuruProfile
import com.example.data.model.JurnalHarian
import com.example.data.model.JurnalStatus
import com.example.data.model.KunjunganLapangan
import com.example.data.model.KunjunganStatus
import com.example.data.model.NotifikasiItem
import com.example.data.model.NotifikasiType
import com.example.data.model.PenempatanPkl
import com.example.data.model.PenilaianPkl
import com.example.data.model.PlacementStatus
import com.example.data.model.SiswaProfile
import com.example.data.model.UserAccount
import com.example.data.model.UserDirectoryEntry
import com.example.data.model.UserRole
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.roundToInt

class PantauRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Pengguna harus masuk dengan Google terlebih dahulu.")
    }

    private fun <T> Flow<T>.guardFirestoreStream(
        uid: String,
        operationType: OperationType,
        path: String
    ): Flow<T> = this.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    fun observeCurrentUser(uid: String): Flow<UserAccount?> = flow {
        if (uid.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "users/$uid"
        db.collection("users").document(uid)
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else {
                    null
                }
            }
            .guardFirestoreStream(uid, OperationType.GET, path)
            .collect { emit(it) }
    }

    fun observeUserDirectory(uid: String): Flow<List<UserDirectoryEntry>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "user_directory"
        db.collection(path)
            .snapshots()
            .map { snap ->
                snap.toObjects(UserDirectoryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.nama.lowercase() }
            }
            .guardFirestoreStream(uid, OperationType.LIST, path)
            .collect { emit(it) }
    }

    fun observeAllUsersForAdmin(uid: String): Flow<List<UserAccount>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users"
        db.collection(path)
            .snapshots()
            .map { snap ->
                snap.toObjects(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.displayName.lowercase() }
            }
            .guardFirestoreStream(uid, OperationType.LIST, path)
            .collect { emit(it) }
    }

    suspend fun loadRoleProfile(uid: String, role: UserRole): Result<Any?> {
        val collection = when (role) {
            UserRole.SISWA -> "siswa_profiles"
            UserRole.GURU -> "guru_profiles"
            UserRole.DUDI -> "dudi_profiles"
            UserRole.ADMIN -> return Result.success(null)
        }
        val path = "$collection/$uid"
        return try {
            require(uid.isNotBlank())
            val snap = db.collection(collection).document(uid).get().await()
            val profile: Any? = when (role) {
                UserRole.SISWA -> snap.toObject(SiswaProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                UserRole.GURU -> snap.toObject(GuruProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                UserRole.DUDI -> snap.toObject(DudiProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                UserRole.ADMIN -> null
            }
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun registerUserAndProfile(
        role: UserRole,
        displayName: String,
        email: String,
        identitasKode: String,
        subLabel: String,
        keahlianOrBidang: String,
        jabatanOrExtra: String,
        alamatPerusahaan: String,
        noHp: String
    ): Result<Unit> {
        var docPath = "users"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().take(80)
            val cleanEmail = email.trim().ifBlank { "pengguna@pantauvokasi.id" }.take(150)
            require(cleanName.isNotBlank()) { "Nama lengkap wajib diisi." }
            require(identitasKode.trim().isNotBlank()) { "Nomor identitas (NISN/NIP/Jabatan) wajib diisi." }

            val batch = db.batch()
            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            batch.set(
                userRef,
                mapOf(
                    "userId" to uid,
                    "email" to cleanEmail,
                    "displayName" to cleanName,
                    "role" to role.name,
                    "profileCompleted" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val instansi = when (role) {
                UserRole.SISWA -> subLabel.trim().ifBlank { "XII Vokasi" }.take(100)
                UserRole.GURU -> keahlianOrBidang.trim().ifBlank { "Guru Pembimbing SMK" }.take(100)
                UserRole.DUDI -> subLabel.trim().ifBlank { "Mitra Industri" }.take(100)
                UserRole.ADMIN -> "Admin Sekolah"
            }
            val dirRef = db.collection("user_directory").document(uid)
            batch.set(
                dirRef,
                mapOf(
                    "userId" to uid,
                    "nama" to cleanName,
                    "role" to role.name,
                    "instansiLabel" to instansi,
                    "kodeIdentitas" to identitasKode.trim().take(40),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            when (role) {
                UserRole.SISWA -> {
                    val pRef = db.collection("siswa_profiles").document(uid)
                    batch.set(
                        pRef,
                        mapOf(
                            "userId" to uid,
                            "namaLengkap" to cleanName,
                            "nisn" to identitasKode.trim().take(30),
                            "kelas" to subLabel.trim().ifBlank { "XII RPL 1" }.take(40),
                            "kompetensiKeahlian" to keahlianOrBidang.trim().ifBlank { "Rekayasa Perangkat Lunak" }.take(80),
                            "noHp" to noHp.trim().take(25),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                UserRole.GURU -> {
                    val pRef = db.collection("guru_profiles").document(uid)
                    batch.set(
                        pRef,
                        mapOf(
                            "userId" to uid,
                            "namaLengkap" to cleanName,
                            "nip" to identitasKode.trim().take(30),
                            "programKeahlian" to keahlianOrBidang.trim().ifBlank { "Teknologi Informasi" }.take(80),
                            "noHp" to noHp.trim().take(25),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                UserRole.DUDI -> {
                    val pRef = db.collection("dudi_profiles").document(uid)
                    batch.set(
                        pRef,
                        mapOf(
                            "userId" to uid,
                            "namaPembimbing" to cleanName,
                            "namaPerusahaan" to subLabel.trim().ifBlank { "PT Mitra Industri" }.take(100),
                            "bidangUsaha" to keahlianOrBidang.trim().ifBlank { "Teknologi & Manufaktur" }.take(80),
                            "jabatan" to jabatanOrExtra.trim().ifBlank { "Pembimbing Lapangan" }.take(60),
                            "alamatPerusahaan" to alamatPerusahaan.trim().take(200),
                            "noHp" to noHp.trim().take(25),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                UserRole.ADMIN -> {
                    // Admin tidak memerlukan tabel profil terpisah selain akun utama dan direktori
                }
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observePenempatan(uid: String, isAdmin: Boolean): Flow<List<PenempatanPkl>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "penempatan_pkl"
        val query = if (isAdmin) {
            db.collection(path)
        } else {
            db.collection(path).whereArrayContains("memberUids", uid)
        }
        query.snapshots()
            .map { snap ->
                snap.toObjects(PenempatanPkl::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .guardFirestoreStream(uid, OperationType.LIST, path)
            .collect { emit(it) }
    }

    suspend fun createPenempatan(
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
    ): Result<String> {
        var docPath = "penempatan_pkl"
        return try {
            val uid = requireUserId()
            require(siswaId.isNotBlank() && guruId.isNotBlank() && dudiId.isNotBlank()) {
                "Siswa, Guru Pembimbing, dan Pembimbing DUDI wajib dipilih."
            }
            val docRef = db.collection("penempatan_pkl").document()
            docPath = docRef.path
            val members = listOf(siswaId.trim(), guruId.trim(), dudiId.trim()).distinct()
            val payload = mapOf(
                "siswaId" to siswaId.trim(),
                "siswaNama" to siswaNama.trim().take(80),
                "siswaKelas" to siswaKelas.trim().ifBlank { "XII Vokasi" }.take(40),
                "guruId" to guruId.trim(),
                "guruNama" to guruNama.trim().take(80),
                "dudiId" to dudiId.trim(),
                "dudiNama" to dudiNama.trim().take(80),
                "perusahaanNama" to perusahaanNama.trim().take(100),
                "memberUids" to members,
                "periodeMulai" to periodeMulai.trim().take(20),
                "periodeSelesai" to periodeSelesai.trim().take(20),
                "status" to PlacementStatus.AKTIF.name,
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    fun observeAbsensi(uid: String, isAdmin: Boolean): Flow<List<AbsensiRecord>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "absensi"
        val query = if (isAdmin) {
            db.collection(path)
        } else {
            db.collection(path).whereArrayContains("memberUids", uid)
        }
        query.snapshots()
            .map { snap ->
                snap.toObjects(AbsensiRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .guardFirestoreStream(uid, OperationType.LIST, path)
            .collect { emit(it) }
    }

    suspend fun recordAbsensi(
        placement: PenempatanPkl,
        tanggal: String,
        sesi: AbsensiSesi,
        waktuCheckIn: String,
        statusKehadiran: AbsensiStatus,
        catatanLokasi: String
    ): Result<Unit> {
        var docPath = "absensi"
        return try {
            requireUserId()
            require(placement.id.isNotBlank()) { "Penempatan PKL belum dipilih." }
            val docRef = db.collection("absensi").document()
            docPath = docRef.path
            val payload = mapOf(
                "penempatanId" to placement.id,
                "siswaId" to placement.siswaId,
                "siswaNama" to placement.siswaNama,
                "guruId" to placement.guruId,
                "dudiId" to placement.dudiId,
                "memberUids" to placement.memberUids,
                "tanggal" to tanggal.trim().take(20),
                "sesi" to sesi.name,
                "waktuCheckIn" to waktuCheckIn.trim().take(20),
                "statusKehadiran" to statusKehadiran.name,
                "catatanLokasi" to catatanLokasi.trim().take(150),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun checkoutAbsensi(absensiId: String, waktuCheckOut: String): Result<Unit> {
        val docPath = "absensi/$absensiId"
        return try {
            requireUserId()
            require(absensiId.isNotBlank())
            db.collection("absensi").document(absensiId).update(
                mapOf(
                    "waktuCheckOut" to waktuCheckOut.trim().take(20),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun verifyAbsensi(absensiId: String, status: AbsensiStatus): Result<Unit> {
        val docPath = "absensi/$absensiId"
        return try {
            val uid = requireUserId()
            require(absensiId.isNotBlank())
            db.collection("absensi").document(absensiId).update(
                mapOf(
                    "statusKehadiran" to status.name,
                    "diverifikasiOleh" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeJurnal(uid: String, isAdmin: Boolean): Flow<List<JurnalHarian>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "jurnal_harian"
        val query = if (isAdmin) {
            db.collection(path)
        } else {
            db.collection(path).whereArrayContains("memberUids", uid)
        }
        query.snapshots()
            .map { snap ->
                snap.toObjects(JurnalHarian::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .guardFirestoreStream(uid, OperationType.LIST, path)
            .collect { emit(it) }
    }

    suspend fun submitJurnal(
        placement: PenempatanPkl,
        tanggal: String,
        judulKegiatan: String,
        deskripsiKegiatan: String,
        kompetensiTerkait: String,
        durasiJam: Long
    ): Result<Unit> {
        var docPath = "jurnal_harian"
        return try {
            val uid = requireUserId()
            val cleanTitle = judulKegiatan.trim()
            val cleanDesc = deskripsiKegiatan.trim()
            require(cleanTitle.length >= 3) { "Judul kegiatan minimal 3 karakter." }
            require(cleanDesc.length >= 5) { "Deskripsi kegiatan minimal 5 karakter." }
            val safeDuration = durasiJam.coerceIn(1L, 16L)

            val docRef = db.collection("jurnal_harian").document()
            docPath = docRef.path
            val batch = db.batch()
            batch.set(
                docRef,
                mapOf(
                    "penempatanId" to placement.id,
                    "siswaId" to placement.siswaId,
                    "siswaNama" to placement.siswaNama,
                    "guruId" to placement.guruId,
                    "dudiId" to placement.dudiId,
                    "memberUids" to placement.memberUids,
                    "tanggal" to tanggal.trim().take(20),
                    "judulKegiatan" to cleanTitle.take(120),
                    "deskripsiKegiatan" to cleanDesc.take(1500),
                    "kompetensiTerkait" to kompetensiTerkait.trim().ifBlank { "Kompetensi Kejuruan" }.take(120),
                    "durasiJam" to safeDuration,
                    "status" to JurnalStatus.MENUNGGU.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            // Notify supervisors when student submits a new journal
            val targets = listOf(placement.guruId, placement.dudiId).distinct().filter { it != uid }
            targets.forEach { targetUid ->
                val notifRef = db.collection("notifikasi").document()
                batch.set(
                    notifRef,
                    mapOf(
                        "targetUserId" to targetUid,
                        "senderUserId" to uid,
                        "penempatanId" to placement.id,
                        "jurnalId" to docRef.id,
                        "judul" to "Jurnal Baru: ${placement.siswaNama}".take(120),
                        "pesan" to "Kegiatan \"$cleanTitle\" menunggu review Anda.".take(400),
                        "tipe" to NotifikasiType.JURNAL_BARU.name,
                        "sudahDibaca" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun resubmitJurnal(
        jurnal: JurnalHarian,
        judulKegiatan: String,
        deskripsiKegiatan: String,
        kompetensiTerkait: String,
        durasiJam: Long
    ): Result<Unit> {
        val docPath = "jurnal_harian/${jurnal.id}"
        return try {
            val uid = requireUserId()
            val cleanTitle = judulKegiatan.trim()
            val cleanDesc = deskripsiKegiatan.trim()
            require(cleanTitle.length >= 3) { "Judul kegiatan minimal 3 karakter." }
            require(cleanDesc.length >= 5) { "Deskripsi kegiatan minimal 5 karakter." }

            val batch = db.batch()
            val jurnalRef = db.collection("jurnal_harian").document(jurnal.id)
            batch.update(
                jurnalRef,
                mapOf(
                    "judulKegiatan" to cleanTitle.take(120),
                    "deskripsiKegiatan" to cleanDesc.take(1500),
                    "kompetensiTerkait" to kompetensiTerkait.trim().ifBlank { "Kompetensi Kejuruan" }.take(120),
                    "durasiJam" to durasiJam.coerceIn(1L, 16L),
                    "status" to JurnalStatus.MENUNGGU.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val targets = listOf(jurnal.guruId, jurnal.dudiId).distinct().filter { it != uid }
            targets.forEach { targetUid ->
                val notifRef = db.collection("notifikasi").document()
                batch.set(
                    notifRef,
                    mapOf(
                        "targetUserId" to targetUid,
                        "senderUserId" to uid,
                        "penempatanId" to jurnal.penempatanId,
                        "jurnalId" to jurnal.id,
                        "judul" to "Revisi Diunggah: ${jurnal.siswaNama}".take(120),
                        "pesan" to "Siswa telah memperbaiki jurnal \"$cleanTitle\".".take(400),
                        "tipe" to NotifikasiType.JURNAL_BARU.name,
                        "sudahDibaca" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun reviewJurnal(
        jurnal: JurnalHarian,
        newStatus: JurnalStatus,
        catatanRevisi: String,
        reviewerRole: UserRole
    ): Result<Unit> {
        val docPath = "jurnal_harian/${jurnal.id}"
        return try {
            val uid = requireUserId()
            require(newStatus == JurnalStatus.DISETUJUI || newStatus == JurnalStatus.PERLU_REVISI)
            val cleanNote = catatanRevisi.trim().ifBlank {
                if (newStatus == JurnalStatus.DISETUJUI) "Kegiatan sudah sesuai capaian PKL."
                else "Mohon lengkapi rincian langkah kerja dan hasil kegiatan."
            }.take(500)

            val batch = db.batch()
            val jurnalRef = db.collection("jurnal_harian").document(jurnal.id)
            val roleLabel = if (reviewerRole == UserRole.DUDI) UserRole.DUDI.name else UserRole.GURU.name
            batch.update(
                jurnalRef,
                mapOf(
                    "status" to newStatus.name,
                    "catatanRevisi" to cleanNote,
                    "reviewerId" to uid,
                    "reviewerRole" to roleLabel,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            // Automatic notification to Siswa AND counterpart supervisor when revision is required or approved
            val tipe = if (newStatus == JurnalStatus.PERLU_REVISI) {
                NotifikasiType.JURNAL_REVISI
            } else {
                NotifikasiType.JURNAL_DISETUJUI
            }
            val judulNotif = if (newStatus == JurnalStatus.PERLU_REVISI) {
                "Jurnal Perlu Revisi: ${jurnal.judulKegiatan}".take(120)
            } else {
                "Jurnal Disetujui: ${jurnal.judulKegiatan}".take(120)
            }
            val targets = listOf(jurnal.siswaId, jurnal.guruId, jurnal.dudiId)
                .distinct()
                .filter { target ->
                    target.isNotBlank() && (target == jurnal.siswaId || (newStatus == JurnalStatus.PERLU_REVISI && target != uid))
                }
            targets.forEach { targetUid ->
                val notifRef = db.collection("notifikasi").document()
                batch.set(
                    notifRef,
                    mapOf(
                        "targetUserId" to targetUid,
                        "senderUserId" to uid,
                        "penempatanId" to jurnal.penempatanId,
                        "jurnalId" to jurnal.id,
                        "judul" to judulNotif,
                        "pesan" to "${reviewerRole.badge}: $cleanNote".take(400),
                        "tipe" to tipe.name,
                        "sudahDibaca" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeKunjungan(uid: String, isAdmin: Boolean): Flow<List<KunjunganLapangan>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "kunjungan_lapangan"
        val query = if (isAdmin) {
            db.collection(path)
        } else {
            db.collection(path).whereArrayContains("memberUids", uid)
        }
        query.snapshots()
            .map { snap ->
                snap.toObjects(KunjunganLapangan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .guardFirestoreStream(uid, OperationType.LIST, path)
            .collect { emit(it) }
    }

    suspend fun saveKunjungan(
        placement: PenempatanPkl,
        tanggalKunjungan: String,
        topikMonitoring: String,
        temuanLapangan: String,
        rekomendasi: String,
        statusKunjungan: KunjunganStatus
    ): Result<Unit> {
        var docPath = "kunjungan_lapangan"
        return try {
            val uid = requireUserId()
            require(topikMonitoring.trim().length >= 3) { "Topik monitoring minimal 3 karakter." }
            require(temuanLapangan.trim().length >= 3) { "Temuan lapangan minimal 3 karakter." }

            val docRef = db.collection("kunjungan_lapangan").document()
            docPath = docRef.path
            val batch = db.batch()
            batch.set(
                docRef,
                mapOf(
                    "penempatanId" to placement.id,
                    "siswaId" to placement.siswaId,
                    "siswaNama" to placement.siswaNama,
                    "guruId" to placement.guruId,
                    "dudiId" to placement.dudiId,
                    "perusahaanNama" to placement.perusahaanNama,
                    "memberUids" to placement.memberUids,
                    "tanggalKunjungan" to tanggalKunjungan.trim().take(20),
                    "topikMonitoring" to topikMonitoring.trim().take(150),
                    "temuanLapangan" to temuanLapangan.trim().take(1200),
                    "rekomendasi" to rekomendasi.trim().take(800),
                    "statusKunjungan" to statusKunjungan.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            placement.memberUids.distinct().filter { it != uid }.forEach { targetUid ->
                val notifRef = db.collection("notifikasi").document()
                batch.set(
                    notifRef,
                    mapOf(
                        "targetUserId" to targetUid,
                        "senderUserId" to uid,
                        "penempatanId" to placement.id,
                        "judul" to "Monitoring Lapangan: ${placement.perusahaanNama}".take(120),
                        "pesan" to "${topikMonitoring.trim()} (${statusKunjungan.label})".take(400),
                        "tipe" to NotifikasiType.KUNJUNGAN.name,
                        "sudahDibaca" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    fun observePenilaian(uid: String, isAdmin: Boolean): Flow<List<PenilaianPkl>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "penilaian_pkl"
        val query = if (isAdmin) {
            db.collection(path)
        } else {
            db.collection(path).whereArrayContains("memberUids", uid)
        }
        query.snapshots()
            .map { snap ->
                snap.toObjects(PenilaianPkl::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .guardFirestoreStream(uid, OperationType.LIST, path)
            .collect { emit(it) }
    }

    suspend fun savePenilaian(
        placement: PenempatanPkl,
        penilaiRole: UserRole,
        disiplin: Long,
        teknis: Long,
        kerjasama: Long,
        inisiatif: Long,
        catatanEvaluasi: String
    ): Result<Unit> {
        var docPath = "penilaian_pkl"
        return try {
            val uid = requireUserId()
            val d = disiplin.coerceIn(0L, 100L)
            val t = teknis.coerceIn(0L, 100L)
            val k = kerjasama.coerceIn(0L, 100L)
            val i = inisiatif.coerceIn(0L, 100L)
            val avg = (((d + t + k + i) / 4.0) * 10.0).roundToInt() / 10.0
            val roleValue = when (penilaiRole) {
                UserRole.DUDI -> UserRole.DUDI.name
                UserRole.ADMIN -> UserRole.ADMIN.name
                else -> UserRole.GURU.name
            }

            val docRef = db.collection("penilaian_pkl").document()
            docPath = docRef.path
            val batch = db.batch()
            batch.set(
                docRef,
                mapOf(
                    "penempatanId" to placement.id,
                    "siswaId" to placement.siswaId,
                    "siswaNama" to placement.siswaNama,
                    "guruId" to placement.guruId,
                    "dudiId" to placement.dudiId,
                    "perusahaanNama" to placement.perusahaanNama,
                    "memberUids" to placement.memberUids,
                    "penilaiId" to uid,
                    "penilaiRole" to roleValue,
                    "nilaiDisiplin" to d,
                    "nilaiKompetensiTeknis" to t,
                    "nilaiKerjasama" to k,
                    "nilaiInisiatif" to i,
                    "nilaiRataRata" to avg,
                    "catatanEvaluasi" to catatanEvaluasi.trim().take(600),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            placement.memberUids.distinct().filter { it != uid }.forEach { targetUid ->
                val notifRef = db.collection("notifikasi").document()
                batch.set(
                    notifRef,
                    mapOf(
                        "targetUserId" to targetUid,
                        "senderUserId" to uid,
                        "penempatanId" to placement.id,
                        "judul" to "Penilaian PKL Baru: ${placement.siswaNama}".take(120),
                        "pesan" to "Nilai rata-rata $avg oleh ${penilaiRole.badge}".take(400),
                        "tipe" to NotifikasiType.PENILAIAN.name,
                        "sudahDibaca" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    fun observeNotifikasi(uid: String): Flow<List<NotifikasiItem>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "notifikasi"
        db.collection(path)
            .whereEqualTo("targetUserId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(NotifikasiItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .guardFirestoreStream(uid, OperationType.LIST, path)
            .collect { emit(it) }
    }

    suspend fun markNotifikasiRead(notifId: String): Result<Unit> {
        val docPath = "notifikasi/$notifId"
        return try {
            requireUserId()
            require(notifId.isNotBlank())
            db.collection("notifikasi").document(notifId)
                .update(mapOf("sudahDibaca" to true))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeChatMessages(penempatanId: String, uid: String, isAdmin: Boolean): Flow<List<ChatMessage>> = flow {
        if (uid.isBlank() || penempatanId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "chat_rooms/$penempatanId/messages"
        val ref = db.collection("chat_rooms").document(penempatanId).collection("messages")
        val query = if (isAdmin) ref else ref.whereArrayContains("memberUids", uid)
        query.snapshots()
            .map { snap ->
                snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt ?: Timestamp(0, 0) }
            }
            .guardFirestoreStream(uid, OperationType.LIST, path)
            .collect { emit(it) }
    }

    suspend fun sendChatMessage(
        placement: PenempatanPkl,
        senderName: String,
        senderRole: UserRole,
        text: String
    ): Result<Unit> {
        val cleanText = text.trim()
        var docPath = "chat_rooms/${placement.id}/messages"
        return try {
            val uid = requireUserId()
            require(cleanText.isNotEmpty()) { "Pesan tidak boleh kosong." }
            val docRef = db.collection("chat_rooms")
                .document(placement.id)
                .collection("messages")
                .document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "penempatanId" to placement.id,
                    "senderId" to uid,
                    "senderName" to senderName.trim().ifBlank { "Pengguna" }.take(80),
                    "senderRole" to senderRole.name,
                    "memberUids" to placement.memberUids,
                    "text" to cleanText.take(1000),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }
}
