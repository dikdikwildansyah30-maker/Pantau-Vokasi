const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const SISWA_UID = "siswa_001";
const GURU_UID = "guru_001";
const DUDI_UID = "dudi_001";
const STRANGER_UID = "stranger_999";
const ADMIN_UID = "admin_001";
const ADMIN_EMAIL = "dikdikwildansyah30@guru.smk.belajar.id";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msOffset = 2000) {
  return new Date(Date.now() - msOffset);
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

async function seedPlacement() {
  const now = pastDate(10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("penempatan_pkl").doc("pen_001").set({
      siswaId: SISWA_UID,
      siswaNama: "Budi Santoso",
      siswaKelas: "XII RPL 1",
      guruId: GURU_UID,
      guruNama: "Pak Andi",
      dudiId: DUDI_UID,
      dudiNama: "Bu Sari",
      perusahaanNama: "PT Vokasi Digital",
      memberUids: [SISWA_UID, GURU_UID, DUDI_UID],
      periodeMulai: "2026-07-01",
      periodeSelesai: "2026-12-31",
      status: "AKTIF",
      createdBy: GURU_UID,
      createdAt: now,
      updatedAt: now,
    });
  });
}

test("Unauthenticated user cannot read or write any PantauVokasi collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(SISWA_UID).get());
  await assertFails(unauthDb.collection("user_directory").get());
  await assertFails(unauthDb.collection("penempatan_pkl").get());
  await assertFails(unauthDb.collection("jurnal_harian").get());
  await assertFails(unauthDb.collection("notifikasi").get());
});

test("User registration, split profile tables, and privilege escalation prevention", async () => {
  const siswaDb = testEnv.authenticatedContext(SISWA_UID, {
    email: "budi@smk.sch.id",
    email_verified: true,
  }).firestore();
  const now = pastDate();

  // Valid Siswa user account
  await assertSucceeds(
    siswaDb.collection("users").doc(SISWA_UID).set({
      userId: SISWA_UID,
      email: "budi@smk.sch.id",
      displayName: "Budi Santoso",
      role: "SISWA",
      profileCompleted: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Non-admin cannot register as ADMIN
  await assertFails(
    siswaDb.collection("users").doc(SISWA_UID).update({
      role: "ADMIN",
      updatedAt: pastDate(500),
    })
  );

  // Spoofed unverified admin email cannot act as admin
  const spoofDb = testEnv.authenticatedContext(STRANGER_UID, {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  await assertFails(
    spoofDb.collection("users").doc(STRANGER_UID).set({
      userId: STRANGER_UID,
      email: ADMIN_EMAIL,
      displayName: "Spoofer",
      role: "ADMIN",
      profileCompleted: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid Siswa profile and non-PII directory entry
  await assertSucceeds(
    siswaDb.collection("siswa_profiles").doc(SISWA_UID).set({
      userId: SISWA_UID,
      namaLengkap: "Budi Santoso",
      nisn: "0071234567",
      kelas: "XII RPL 1",
      kompetensiKeahlian: "Rekayasa Perangkat Lunak",
      noHp: "081234567890",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    siswaDb.collection("user_directory").doc(SISWA_UID).set({
      userId: SISWA_UID,
      nama: "Budi Santoso",
      role: "SISWA",
      instansiLabel: "XII RPL 1",
      kodeIdentitas: "0071234567",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Stranger cannot read Siswa PII profile
  const strangerDb = testEnv.authenticatedContext(STRANGER_UID).firestore();
  await assertFails(strangerDb.collection("siswa_profiles").doc(SISWA_UID).get());
  await assertFails(strangerDb.collection("users").doc(SISWA_UID).get());
});

test("Penempatan PKL relational binding, filtered query alignment, and isolation", async () => {
  const guruDb = testEnv.authenticatedContext(GURU_UID).firestore();
  const siswaDb = testEnv.authenticatedContext(SISWA_UID).firestore();
  const strangerDb = testEnv.authenticatedContext(STRANGER_UID).firestore();
  const now = pastDate();

  await assertSucceeds(
    guruDb.collection("penempatan_pkl").doc("pen_001").set({
      siswaId: SISWA_UID,
      siswaNama: "Budi Santoso",
      siswaKelas: "XII RPL 1",
      guruId: GURU_UID,
      guruNama: "Pak Andi",
      dudiId: DUDI_UID,
      dudiNama: "Bu Sari",
      perusahaanNama: "PT Vokasi Digital",
      memberUids: [SISWA_UID, GURU_UID, DUDI_UID],
      periodeMulai: "2026-07-01",
      periodeSelesai: "2026-12-31",
      status: "AKTIF",
      createdBy: GURU_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Filtered member query succeeds; unfiltered query fails
  await assertSucceeds(
    siswaDb.collection("penempatan_pkl").where("memberUids", "array-contains", SISWA_UID).get()
  );
  await assertFails(siswaDb.collection("penempatan_pkl").get());

  // Stranger cannot read placement
  await assertFails(strangerDb.collection("penempatan_pkl").doc("pen_001").get());
});

test("Absensi morning/afternoon check-in & supervisor verification", async () => {
  await seedPlacement();
  const siswaDb = testEnv.authenticatedContext(SISWA_UID).firestore();
  const dudiDb = testEnv.authenticatedContext(DUDI_UID).firestore();
  const now = pastDate();

  // Siswa creates morning attendance (no id field, optional fields omitted)
  await assertSucceeds(
    siswaDb.collection("absensi").doc("abs_001").set({
      penempatanId: "pen_001",
      siswaId: SISWA_UID,
      siswaNama: "Budi Santoso",
      guruId: GURU_UID,
      dudiId: DUDI_UID,
      memberUids: [SISWA_UID, GURU_UID, DUDI_UID],
      tanggal: "2026-11-28",
      sesi: "PAGI",
      waktuCheckIn: "07:55",
      statusKehadiran: "HADIR",
      catatanLokasi: "PT Vokasi Digital",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject extra @DocumentId 'id' field
  await assertFails(
    siswaDb.collection("absensi").doc("abs_bad").set({
      id: "abs_bad",
      penempatanId: "pen_001",
      siswaId: SISWA_UID,
      siswaNama: "Budi Santoso",
      guruId: GURU_UID,
      dudiId: DUDI_UID,
      memberUids: [SISWA_UID, GURU_UID, DUDI_UID],
      tanggal: "2026-11-28",
      sesi: "PAGI",
      waktuCheckIn: "07:55",
      statusKehadiran: "HADIR",
      catatanLokasi: "PT Vokasi Digital",
      createdAt: now,
      updatedAt: now,
    })
  );

  // DUDI verifies attendance
  await assertSucceeds(
    dudiDb.collection("absensi").doc("abs_001").update({
      statusKehadiran: "HADIR",
      diverifikasiOleh: DUDI_UID,
      updatedAt: pastDate(500),
    })
  );

  // Siswa checks out in afternoon
  await assertSucceeds(
    siswaDb.collection("absensi").doc("abs_001").update({
      waktuCheckOut: "16:30",
      updatedAt: pastDate(400),
    })
  );
});

test("Jurnal Harian review workflow, revision notification, and terminal locking", async () => {
  await seedPlacement();
  const siswaDb = testEnv.authenticatedContext(SISWA_UID).firestore();
  const guruDb = testEnv.authenticatedContext(GURU_UID).firestore();
  const dudiDb = testEnv.authenticatedContext(DUDI_UID).firestore();
  const now = pastDate(5000);

  // Siswa submits journal
  await assertSucceeds(
    siswaDb.collection("jurnal_harian").doc("jur_001").set({
      penempatanId: "pen_001",
      siswaId: SISWA_UID,
      siswaNama: "Budi Santoso",
      guruId: GURU_UID,
      dudiId: DUDI_UID,
      memberUids: [SISWA_UID, GURU_UID, DUDI_UID],
      tanggal: "2026-11-28",
      judulKegiatan: "Setup REST API Inventaris",
      deskripsiKegiatan: "Membangun endpoint autentikasi dan dokumentasi API bersama tim backend.",
      kompetensiTerkait: "Pemrograman Web & Perangkat Bergerak",
      durasiJam: 8,
      status: "MENUNGGU",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Siswa cannot self-approve
  await assertFails(
    siswaDb.collection("jurnal_harian").doc("jur_001").update({
      status: "DISETUJUI",
      updatedAt: pastDate(4000),
    })
  );

  // Guru requests revision + sends automatic notification to Siswa
  await assertSucceeds(
    guruDb.collection("jurnal_harian").doc("jur_001").update({
      status: "PERLU_REVISI",
      catatanRevisi: "Tambahkan tangkapan endpoint dan detail pengujian unit.",
      reviewerId: GURU_UID,
      reviewerRole: "GURU",
      updatedAt: pastDate(3000),
    })
  );
  await assertSucceeds(
    guruDb.collection("notifikasi").doc("notif_001").set({
      targetUserId: SISWA_UID,
      senderUserId: GURU_UID,
      penempatanId: "pen_001",
      jurnalId: "jur_001",
      judul: "Jurnal Perlu Revisi",
      pesan: "Tambahkan tangkapan endpoint dan detail pengujian unit.",
      tipe: "JURNAL_REVISI",
      sudahDibaca: false,
      createdAt: pastDate(2500),
    })
  );

  // Siswa marks notification read
  await assertSucceeds(
    siswaDb.collection("notifikasi").doc("notif_001").update({
      sudahDibaca: true,
    })
  );

  // Siswa resubmits revised journal
  await assertSucceeds(
    siswaDb.collection("jurnal_harian").doc("jur_001").update({
      deskripsiKegiatan: "Membangun endpoint autentikasi, unit test, dan dokumentasi Swagger.",
      status: "MENUNGGU",
      updatedAt: pastDate(2000),
    })
  );

  // DUDI approves journal
  await assertSucceeds(
    dudiDb.collection("jurnal_harian").doc("jur_001").update({
      status: "DISETUJUI",
      catatanRevisi: "Sudah sesuai standar industri.",
      reviewerId: DUDI_UID,
      reviewerRole: "DUDI",
      updatedAt: pastDate(1000),
    })
  );

  // Terminal state locking: once DISETUJUI, Siswa & DUDI cannot modify
  await assertFails(
    siswaDb.collection("jurnal_harian").doc("jur_001").update({
      judulKegiatan: "Diubah setelah disetujui",
      status: "MENUNGGU",
      updatedAt: pastDate(500),
    })
  );
});

test("Kunjungan lapangan, Penilaian PKL, and Chat Internal rules", async () => {
  await seedPlacement();
  const siswaDb = testEnv.authenticatedContext(SISWA_UID).firestore();
  const guruDb = testEnv.authenticatedContext(GURU_UID).firestore();
  const dudiDb = testEnv.authenticatedContext(DUDI_UID).firestore();
  const strangerDb = testEnv.authenticatedContext(STRANGER_UID).firestore();
  const now = pastDate(4000);

  // Guru logs field visit
  await assertSucceeds(
    guruDb.collection("kunjungan_lapangan").doc("kun_001").set({
      penempatanId: "pen_001",
      siswaId: SISWA_UID,
      siswaNama: "Budi Santoso",
      guruId: GURU_UID,
      dudiId: DUDI_UID,
      perusahaanNama: "PT Vokasi Digital",
      memberUids: [SISWA_UID, GURU_UID, DUDI_UID],
      tanggalKunjungan: "2026-11-28",
      topikMonitoring: "Evaluasi Bulan ke-3",
      temuanLapangan: "Siswa beradaptasi baik dengan ritme kerja tim.",
      rekomendasi: "Lanjutkan ke modul integrasi API.",
      statusKunjungan: "SELESAI",
      createdAt: now,
      updatedAt: now,
    })
  );

  // DUDI creates assessment
  await assertSucceeds(
    dudiDb.collection("penilaian_pkl").doc("nil_001").set({
      penempatanId: "pen_001",
      siswaId: SISWA_UID,
      siswaNama: "Budi Santoso",
      guruId: GURU_UID,
      dudiId: DUDI_UID,
      perusahaanNama: "PT Vokasi Digital",
      memberUids: [SISWA_UID, GURU_UID, DUDI_UID],
      penilaiId: DUDI_UID,
      penilaiRole: "DUDI",
      nilaiDisiplin: 92,
      nilaiKompetensiTeknis: 88,
      nilaiKerjasama: 90,
      nilaiInisiatif: 86,
      nilaiRataRata: 89.0,
      catatanEvaluasi: "Kinerja sangat konsisten.",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Siswa cannot create assessment
  await assertFails(
    siswaDb.collection("penilaian_pkl").doc("nil_bad").set({
      penempatanId: "pen_001",
      siswaId: SISWA_UID,
      siswaNama: "Budi Santoso",
      guruId: GURU_UID,
      dudiId: DUDI_UID,
      perusahaanNama: "PT Vokasi Digital",
      memberUids: [SISWA_UID, GURU_UID, DUDI_UID],
      penilaiId: SISWA_UID,
      penilaiRole: "DUDI",
      nilaiDisiplin: 100,
      nilaiKompetensiTeknis: 100,
      nilaiKerjasama: 100,
      nilaiInisiatif: 100,
      nilaiRataRata: 100.0,
      catatanEvaluasi: "Self grade",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Internal chat message
  await assertSucceeds(
    siswaDb.collection("chat_rooms").doc("pen_001").collection("messages").doc("msg_001").set({
      penempatanId: "pen_001",
      senderId: SISWA_UID,
      senderName: "Budi Santoso",
      senderRole: "SISWA",
      memberUids: [SISWA_UID, GURU_UID, DUDI_UID],
      text: "Selamat pagi Pak, saya sudah mengunggah revisi jurnal.",
      createdAt: now,
    })
  );
  await assertSucceeds(
    guruDb.collection("chat_rooms").doc("pen_001").collection("messages")
      .where("memberUids", "array-contains", GURU_UID).get()
  );
  await assertFails(
    strangerDb.collection("chat_rooms").doc("pen_001").collection("messages").get()
  );
});

test("Admin email verified can list users and view all analytics collections", async () => {
  await seedPlacement();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  await assertSucceeds(adminDb.collection("users").get());
  await assertSucceeds(adminDb.collection("penempatan_pkl").get());
  await assertSucceeds(adminDb.collection("jurnal_harian").get());
  await assertSucceeds(adminDb.collection("penilaian_pkl").get());
});
