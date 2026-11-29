package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.attemptAutoSignIn
import com.example.auth.signOut
import com.example.data.firestore.UiState
import com.example.data.model.AbsensiSesi
import com.example.data.model.AbsensiStatus
import com.example.data.model.JurnalStatus
import com.example.data.model.UserAccount
import com.example.data.model.UserRole
import com.example.data.repository.PantauRepository
import com.example.data.repository.ThemeRepository
import com.example.notifications.RevisionNotificationHelper
import com.example.ui.components.PantauTopBar
import com.example.ui.navigation.PantauMenu
import com.example.ui.screens.AbsensiScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatInternalScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.JurnalScreen
import com.example.ui.screens.KunjunganScreen
import com.example.ui.screens.NotifikasiSheet
import com.example.ui.screens.OnboardingRoleScreen
import com.example.ui.screens.PenilaianScreen
import com.example.ui.screens.RekapLaporanScreen
import com.example.ui.screens.SiswaBimbinganScreen
import com.example.ui.theme.PantauVokasiTheme
import com.example.ui.viewmodel.PantauViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        RevisionNotificationHelper.ensureChannel(this)
        setContent {
            val context = LocalContext.current
            val themeRepository = remember(context) { ThemeRepository(context.applicationContext) }
            val savedDarkMode by themeRepository.darkModeFlow.collectAsStateWithLifecycle(initialValue = null)
            val systemDark = isSystemInDarkTheme()
            val isDarkMode = savedDarkMode ?: systemDark
            val scope = rememberCoroutineScope()

            PantauVokasiTheme(darkTheme = isDarkMode) {
                PantauAppNavigation(
                    isDarkMode = isDarkMode,
                    onToggleDarkMode = {
                        scope.launch { themeRepository.setDarkMode(!isDarkMode) }
                    }
                )
            }
        }
    }
}

private fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

@Composable
fun PantauAppNavigation(
    isDarkMode: Boolean,
    onToggleDarkMode: () -> Unit,
    auth: FirebaseAuth = Firebase.auth
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    LaunchedEffect(Unit) {
        if (auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {},
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            isDarkMode = isDarkMode,
            onToggleDarkMode = onToggleDarkMode,
            onAuthSuccess = {}
        )
    } else {
        key(user.uid) {
            AuthenticatedShell(
                currentUserId = user.uid,
                currentUserEmail = user.email.orEmpty(),
                currentUserDisplayName = user.displayName.orEmpty(),
                isDarkMode = isDarkMode,
                onToggleDarkMode = onToggleDarkMode,
                onSignOut = {
                    signOut(credentialManager, scope)
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedShell(
    currentUserId: String,
    currentUserEmail: String,
    currentUserDisplayName: String,
    isDarkMode: Boolean,
    onToggleDarkMode: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val viewModel: PantauViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                PantauViewModel(
                    repository = PantauRepository(db),
                    currentUserId = currentUserId,
                    currentUserEmail = currentUserEmail
                )
            }
        }
    )

    val userState by viewModel.userState.collectAsStateWithLifecycle()
    val directory by viewModel.directoryState.collectAsStateWithLifecycle()
    val penempatanState by viewModel.penempatanState.collectAsStateWithLifecycle()
    val absensiState by viewModel.absensiState.collectAsStateWithLifecycle()
    val jurnalState by viewModel.jurnalState.collectAsStateWithLifecycle()
    val kunjunganState by viewModel.kunjunganState.collectAsStateWithLifecycle()
    val penilaianState by viewModel.penilaianState.collectAsStateWithLifecycle()
    val notifikasiList by viewModel.notifikasiState.collectAsStateWithLifecycle()
    val chatState by viewModel.chatMessagesState.collectAsStateWithLifecycle()
    val selectedPlacementId by viewModel.selectedPenempatanId.collectAsStateWithLifecycle()
    val analytics by viewModel.adminAnalyticsState.collectAsStateWithLifecycle()
    val previewRoleOverride by viewModel.previewRoleOverride.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedbackMessage) {
        val msg = feedbackMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    // Request POST_NOTIFICATIONS gracefully on Android 13+
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // Trigger local Android notification when new unread revision alert arrives
    var notifiedIds by remember { mutableStateOf(emptySet<String>()) }
    LaunchedEffect(notifikasiList) {
        val unread = notifikasiList.filter { !it.sudahDibaca && it.id.isNotBlank() && it.id !in notifiedIds }
        if (unread.isNotEmpty()) {
            unread.take(2).forEach { notif ->
                RevisionNotificationHelper.showLocalNotification(
                    context = context,
                    notificationId = notif.id.hashCode(),
                    title = notif.judul,
                    body = notif.pesan
                )
            }
            notifiedIds = notifiedIds + unread.map { it.id }
        }
    }

    when (val uState = userState) {
        is UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(12.dp))
                    Text("Memuat profil PantauVokasi...", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        is UiState.Error -> {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(uState.message, color = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = onSignOut) { Text("Keluar & Masuk Ulang") }
                }
            }
        }
        is UiState.Success -> {
            val account: UserAccount? = uState.data
            if (account == null || !account.profileCompleted) {
                OnboardingRoleScreen(
                    email = currentUserEmail,
                    defaultDisplayName = currentUserDisplayName,
                    isBusy = isBusy,
                    feedbackMessage = feedbackMessage,
                    onSubmitProfile = { role, nama, idKode, sub, bidang, jabatan, alamat, hp ->
                        viewModel.registerProfile(role, nama, idKode, sub, bidang, jabatan, alamat, hp)
                    },
                    onSignOut = onSignOut
                )
            } else {
                val realRole = UserRole.fromRaw(account.role)
                val isRealAdmin = realRole == UserRole.ADMIN
                val activeRole = if (isRealAdmin && previewRoleOverride != null) {
                    previewRoleOverride!!
                } else {
                    realRole
                }

                var currentMenu by rememberSaveable { mutableStateOf(PantauMenu.DASHBOARD) }
                var showMoreMenusSheet by remember { mutableStateOf(false) }
                var showNotificationsSheet by remember { mutableStateOf(false) }
                var showCreatePlacementDialog by remember { mutableStateOf(false) }

                BackHandler(enabled = currentMenu != PantauMenu.DASHBOARD) {
                    currentMenu = PantauMenu.DASHBOARD
                }

                val placements = (penempatanState as? UiState.Success)?.data.orEmpty()
                val absensiList = (absensiState as? UiState.Success)?.data.orEmpty()
                val jurnalList = (jurnalState as? UiState.Success)?.data.orEmpty()
                val kunjunganList = (kunjunganState as? UiState.Success)?.data.orEmpty()
                val penilaianList = (penilaianState as? UiState.Success)?.data.orEmpty()
                val chatMessages = (chatState as? UiState.Success)?.data.orEmpty()
                val unreadNotifs = notifikasiList.filter { !it.sudahDibaca }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val isExpandedScreen = maxWidth >= 720.dp

                    Scaffold(
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        contentWindowInsets = WindowInsets.navigationBars,
                        topBar = {
                            PantauTopBar(
                                userName = account.displayName,
                                activeRole = activeRole,
                                isRealAdmin = isRealAdmin,
                                isDarkMode = isDarkMode,
                                unreadNotifCount = unreadNotifs.size,
                                onToggleDarkMode = onToggleDarkMode,
                                onOpenNotifications = { showNotificationsSheet = true },
                                onOpenChat = { currentMenu = PantauMenu.CHAT },
                                onSwitchAdminPreviewRole = { viewModel.setPreviewRole(it) },
                                onSignOut = onSignOut
                            )
                        },
                        bottomBar = {
                            if (!isExpandedScreen && currentMenu != PantauMenu.CHAT) {
                                NavigationBar(windowInsets = WindowInsets.navigationBars) {
                                    val primaryTabs = listOf(
                                        PantauMenu.DASHBOARD,
                                        PantauMenu.SISWA_BIMBINGAN,
                                        PantauMenu.ABSENSI,
                                        PantauMenu.JURNAL
                                    )
                                    primaryTabs.forEach { menu ->
                                        NavigationBarItem(
                                            selected = currentMenu == menu,
                                            onClick = { currentMenu = menu },
                                            icon = { Icon(menu.icon, contentDescription = menu.title) },
                                            label = {
                                                Text(
                                                    menu.shortLabel,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            },
                                            modifier = Modifier.testTag("nav_${menu.route}")
                                        )
                                    }
                                    NavigationBarItem(
                                        selected = currentMenu in listOf(
                                            PantauMenu.KUNJUNGAN,
                                            PantauMenu.PENILAIAN,
                                            PantauMenu.LAPORAN
                                        ),
                                        onClick = { showMoreMenusSheet = true },
                                        icon = { Icon(Icons.Default.Apps, contentDescription = "Menu Lainnya") },
                                        label = { Text("Lainnya", maxLines = 1) },
                                        modifier = Modifier.testTag("nav_more")
                                    )
                                }
                            }
                        }
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            if (isExpandedScreen) {
                                NavigationRail {
                                    PantauMenu.entries.forEach { menu ->
                                        NavigationRailItem(
                                            selected = currentMenu == menu,
                                            onClick = { currentMenu = menu },
                                            icon = { Icon(menu.icon, contentDescription = menu.title) },
                                            label = { Text(menu.shortLabel) }
                                        )
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize(),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .widthIn(max = 840.dp)
                                ) {
                                    when (currentMenu) {
                                        PantauMenu.DASHBOARD -> {
                                            DashboardScreen(
                                                userName = account.displayName,
                                                activeRole = activeRole,
                                                placements = placements,
                                                absensiList = absensiList,
                                                jurnalList = jurnalList,
                                                unreadNotifs = unreadNotifs,
                                                analytics = analytics,
                                                onNavigate = { currentMenu = it },
                                                onQuickAbsensiPagi = { placement ->
                                                    viewModel.checkInAbsensi(
                                                        placement = placement,
                                                        sesi = AbsensiSesi.PAGI,
                                                        statusKehadiran = AbsensiStatus.HADIR,
                                                        catatanLokasi = placement.perusahaanNama
                                                    )
                                                },
                                                onQuickAbsensiSore = { placement, pagiRecord ->
                                                    if (pagiRecord != null && pagiRecord.waktuCheckOut.isNullOrBlank()) {
                                                        viewModel.checkoutAbsensi(pagiRecord.id)
                                                    } else {
                                                        viewModel.checkInAbsensi(
                                                            placement = placement,
                                                            sesi = AbsensiSesi.SORE,
                                                            statusKehadiran = AbsensiStatus.HADIR,
                                                            catatanLokasi = placement.perusahaanNama
                                                        )
                                                    }
                                                },
                                                onQuickApproveJurnal = { jurnal ->
                                                    viewModel.reviewJurnal(
                                                        jurnal = jurnal,
                                                        newStatus = JurnalStatus.DISETUJUI,
                                                        catatanRevisi = "Disetujui oleh pembimbing.",
                                                        reviewerRole = activeRole
                                                    )
                                                },
                                                onQuickVerifyAbsensi = { abs ->
                                                    viewModel.verifyAbsensi(abs.id, AbsensiStatus.HADIR)
                                                },
                                                onOpenCreatePlacement = {
                                                    currentMenu = PantauMenu.SISWA_BIMBINGAN
                                                    showCreatePlacementDialog = true
                                                }
                                            )
                                        }
                                        PantauMenu.SISWA_BIMBINGAN -> {
                                            SiswaBimbinganScreen(
                                                currentUserId = currentUserId,
                                                currentUserName = account.displayName,
                                                activeRole = activeRole,
                                                placements = placements,
                                                directory = directory,
                                                showCreateDialogExternal = showCreatePlacementDialog,
                                                onDismissCreateDialogExternal = { showCreatePlacementDialog = false },
                                                onCreatePlacement = { sId, sNama, sKelas, gId, gNama, dId, dNama, perusahaan, mulai, selesai ->
                                                    viewModel.createPenempatan(
                                                        sId, sNama, sKelas, gId, gNama, dId, dNama, perusahaan, mulai, selesai
                                                    )
                                                },
                                                onOpenChatForPlacement = { placement ->
                                                    viewModel.selectPenempatan(placement.id)
                                                    currentMenu = PantauMenu.CHAT
                                                },
                                                onOpenJurnalForPlacement = { placement ->
                                                    viewModel.selectPenempatan(placement.id)
                                                    currentMenu = PantauMenu.JURNAL
                                                }
                                            )
                                        }
                                        PantauMenu.ABSENSI -> {
                                            AbsensiScreen(
                                                activeRole = activeRole,
                                                placements = placements,
                                                absensiList = absensiList,
                                                onRecordAbsensi = { placement, sesi, status, lokasi ->
                                                    viewModel.checkInAbsensi(placement, sesi, status, lokasi)
                                                },
                                                onCheckoutAbsensi = { absId ->
                                                    viewModel.checkoutAbsensi(absId)
                                                },
                                                onVerifyAbsensi = { absId, status ->
                                                    viewModel.verifyAbsensi(absId, status)
                                                }
                                            )
                                        }
                                        PantauMenu.JURNAL -> {
                                            JurnalScreen(
                                                activeRole = activeRole,
                                                placements = placements,
                                                jurnalList = jurnalList,
                                                onSubmitJurnal = { placement, judul, desc, komp, durasi ->
                                                    viewModel.submitJurnal(placement, judul, desc, komp, durasi)
                                                },
                                                onResubmitJurnal = { jurnal, judul, desc, komp, durasi ->
                                                    viewModel.resubmitJurnal(jurnal, judul, desc, komp, durasi)
                                                },
                                                onReviewJurnal = { jurnal, status, note ->
                                                    viewModel.reviewJurnal(jurnal, status, note, activeRole)
                                                }
                                            )
                                        }
                                        PantauMenu.KUNJUNGAN -> {
                                            KunjunganScreen(
                                                activeRole = activeRole,
                                                placements = placements,
                                                kunjunganList = kunjunganList,
                                                onSaveKunjungan = { placement, tgl, topik, temuan, rek, status ->
                                                    viewModel.saveKunjungan(placement, tgl, topik, temuan, rek, status)
                                                }
                                            )
                                        }
                                        PantauMenu.PENILAIAN -> {
                                            PenilaianScreen(
                                                activeRole = activeRole,
                                                placements = placements,
                                                penilaianList = penilaianList,
                                                onSavePenilaian = { placement, d, t, k, i, cat ->
                                                    viewModel.savePenilaian(placement, activeRole, d, t, k, i, cat)
                                                }
                                            )
                                        }
                                        PantauMenu.LAPORAN -> {
                                            RekapLaporanScreen(
                                                placements = placements,
                                                absensiList = absensiList,
                                                jurnalList = jurnalList,
                                                kunjunganList = kunjunganList,
                                                penilaianList = penilaianList
                                            )
                                        }
                                        PantauMenu.CHAT -> {
                                            ChatInternalScreen(
                                                currentUserId = currentUserId,
                                                currentUserName = account.displayName,
                                                activeRole = activeRole,
                                                placements = placements,
                                                selectedPlacementId = selectedPlacementId,
                                                messages = chatMessages,
                                                onSelectPlacement = { viewModel.selectPenempatan(it) },
                                                onSendMessage = { placement, text ->
                                                    viewModel.sendChatMessage(placement, account.displayName, activeRole, text)
                                                },
                                                onBack = { currentMenu = PantauMenu.DASHBOARD }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (showMoreMenusSheet) {
                        ModalBottomSheet(onDismissRequest = { showMoreMenusSheet = false }) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("Menu Monitoring Lainnya", style = MaterialTheme.typography.titleLarge)
                                val extraMenus = listOf(
                                    PantauMenu.KUNJUNGAN,
                                    PantauMenu.PENILAIAN,
                                    PantauMenu.LAPORAN,
                                    PantauMenu.CHAT
                                )
                                extraMenus.forEach { menu ->
                                    Surface(
                                        color = if (currentMenu == menu) {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                showMoreMenusSheet = false
                                                currentMenu = menu
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(16.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                menu.icon,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.secondary
                                            )
                                            Spacer(Modifier.width(12.dp))
                                            Text(
                                                menu.title,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(20.dp))
                            }
                        }
                    }

                    if (showNotificationsSheet) {
                        NotifikasiSheet(
                            notifikasiList = notifikasiList,
                            onDismiss = { showNotificationsSheet = false },
                            onMarkRead = { viewModel.markNotifikasiRead(it) },
                            onOpenJurnal = { currentMenu = PantauMenu.JURNAL }
                        )
                    }
                }
            }
        }
    }
}
