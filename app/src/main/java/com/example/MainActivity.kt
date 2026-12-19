package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOut
import com.example.data.AppPreferences
import com.example.data.ClearLeafRepository
import com.example.data.JournalEntry
import com.example.data.JournalEntryType
import com.example.data.PackTracker
import com.example.data.PreferencesManager
import com.example.notifications.ReminderManager
import com.example.ui.ClearLeafViewModel
import com.example.ui.UiState
import com.example.ui.components.BreathingExerciseSheet
import com.example.ui.components.MilestoneCelebrationDialog
import com.example.ui.components.QuitPlanEditorSheet
import com.example.ui.components.SettingsSheet
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HealthProgressScreen
import com.example.ui.screens.JournalEditorSheet
import com.example.ui.screens.JournalScreen
import com.example.ui.screens.PackTrackerEditorSheet
import com.example.ui.screens.PackTrackerScreen
import com.example.ui.screens.TodayDashboardScreen
import com.example.ui.theme.ClearLeafTheme
import com.example.ui.theme.ThemeMode
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

enum class AppTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    TODAY(R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home, "nav_today"),
    HEALTH(R.string.nav_health, Icons.Rounded.Favorite, Icons.Outlined.FavoriteBorder, "nav_health"),
    JOURNAL(R.string.nav_journal, Icons.Rounded.Book, Icons.Outlined.Book, "nav_journal"),
    PACKS(R.string.nav_packs, Icons.Rounded.Savings, Icons.Outlined.Savings, "nav_packs")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ReminderManager.createChannel(this)

        setContent {
            val context = LocalContext.current
            val prefsManager = remember(context) { PreferencesManager(context) }
            val preferences by prefsManager.preferences.collectAsStateWithLifecycle(
                initialValue = AppPreferences()
            )
            val scope = rememberCoroutineScope()

            ClearLeafTheme(themeMode = preferences.themeMode) {
                ClearLeafRoot(
                    preferences = preferences,
                    onThemeChange = { mode ->
                        scope.launch { prefsManager.setThemeMode(mode) }
                    },
                    onReminderChange = { enabled, hour, minute ->
                        scope.launch { prefsManager.setReminder(enabled, hour, minute) }
                    }
                )
            }
        }
    }
}

@Composable
private fun ClearLeafRoot(
    preferences: AppPreferences,
    onThemeChange: (ThemeMode) -> Unit,
    onReminderChange: (Boolean, Int, Int) -> Unit
) {
    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedClearLeafApp(
                currentUser = user,
                preferences = preferences,
                onThemeChange = onThemeChange,
                onReminderChange = onReminderChange
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedClearLeafApp(
    currentUser: FirebaseUser,
    preferences: AppPreferences,
    onThemeChange: (ThemeMode) -> Unit,
    onReminderChange: (Boolean, Int, Int) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }
    val systemDark = isSystemInDarkTheme()
    val isDarkNow = when (preferences.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val viewModel: ClearLeafViewModel = viewModel(
        key = currentUser.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                ClearLeafViewModel(ClearLeafRepository(db), currentUser.uid)
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val dailyLogsState by viewModel.dailyLogsState.collectAsStateWithLifecycle()
    val journalState by viewModel.journalState.collectAsStateWithLifecycle()
    val packsState by viewModel.packsState.collectAsStateWithLifecycle()
    val nowMillis by viewModel.nowMillis.collectAsStateWithLifecycle()
    val celebrationMilestone by viewModel.celebrationMilestone.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val dailyLogs = (dailyLogsState as? UiState.Success)?.data ?: emptyList()
    val journalEntries = (journalState as? UiState.Success)?.data ?: emptyList()
    val packs = (packsState as? UiState.Success)?.data ?: emptyList()

    var currentTab by remember { mutableStateOf(AppTab.TODAY) }
    var showBreathingSheet by remember { mutableStateOf(false) }
    var showQuitPlanSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }

    var showJournalEditor by remember { mutableStateOf(false) }
    var editingJournal by remember { mutableStateOf<JournalEntry?>(null) }
    var defaultJournalType by remember { mutableStateOf(JournalEntryType.REFLECTION) }

    var showPackEditor by remember { mutableStateOf(false) }
    var editingPack by remember { mutableStateOf<PackTracker?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.snackbarMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(profile, nowMillis) {
        viewModel.checkForNewlyUnlockedMilestone(profile, nowMillis)
    }

    LaunchedEffect(celebrationMilestone) {
        val m = celebrationMilestone ?: return@LaunchedEffect
        if (preferences.reminderEnabled) {
            ReminderManager.sendMilestoneNotification(context, m.title, m.timeframeLabel)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = when (currentTab) {
                                    AppTab.TODAY -> stringResource(R.string.app_name)
                                    AppTab.HEALTH -> "Health Progress"
                                    AppTab.JOURNAL -> "Craving Journal"
                                    AppTab.PACKS -> "Pack Savings"
                                },
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                onThemeChange(if (isDarkNow) ThemeMode.LIGHT else ThemeMode.DARK)
                            },
                            modifier = Modifier.testTag("theme_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (isDarkNow) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = stringResource(R.string.cd_theme_toggle)
                            )
                        }
                        IconButton(
                            onClick = { showSettingsSheet = true },
                            modifier = Modifier.testTag("settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = stringResource(R.string.cd_settings)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            floatingActionButton = {
                when (currentTab) {
                    AppTab.JOURNAL -> FloatingActionButton(
                        onClick = {
                            editingJournal = null
                            defaultJournalType = JournalEntryType.CRAVING
                            showJournalEditor = true
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_add_journal")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.cd_add_journal))
                    }
                    AppTab.PACKS -> FloatingActionButton(
                        onClick = {
                            editingPack = null
                            showPackEditor = true
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_add_pack")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.cd_add_pack))
                    }
                    else -> {}
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag)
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
                            .widthIn(max = 760.dp)
                    ) {
                        val anyError = listOf(profileState, dailyLogsState, journalState, packsState)
                            .firstNotNullOfOrNull { it as? UiState.Error }

                        if (profileState is UiState.Loading && dailyLogsState is UiState.Loading) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(36.dp),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        } else {
                            Column(modifier = Modifier.fillMaxSize()) {
                                if (anyError != null) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.errorContainer,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 6.dp),
                                        shape = MaterialTheme.shapes.medium
                                    ) {
                                        Text(
                                            text = "Sync paused: ${anyError.message}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                }

                                Crossfade(targetState = currentTab, label = "tab_crossfade") { tab ->
                                    when (tab) {
                                        AppTab.TODAY -> TodayDashboardScreen(
                                            profile = profile,
                                            dailyLogs = dailyLogs,
                                            packs = packs,
                                            preferences = preferences,
                                            nowMillis = nowMillis,
                                            onIncrementCigs = { viewModel.adjustTodayCigarettes(1) },
                                            onDecrementCigs = { viewModel.adjustTodayCigarettes(-1) },
                                            onCravingResisted = { viewModel.recordCravingResisted() },
                                            onOpenBreathing = { showBreathingSheet = true },
                                            onEditQuitPlan = { showQuitPlanSheet = true },
                                            onNavigateHealth = { currentTab = AppTab.HEALTH },
                                            onNavigatePacks = { currentTab = AppTab.PACKS },
                                            onOpenJournalNew = {
                                                editingJournal = null
                                                defaultJournalType = JournalEntryType.REFLECTION
                                                showJournalEditor = true
                                            },
                                            onOpenReminders = { showSettingsSheet = true },
                                            onCelebrateMilestone = { viewModel.openCelebration(it) }
                                        )

                                        AppTab.HEALTH -> HealthProgressScreen(
                                            profile = profile,
                                            nowMillis = nowMillis,
                                            onCelebrateMilestone = { viewModel.openCelebration(it) }
                                        )

                                        AppTab.JOURNAL -> JournalScreen(
                                            entries = journalEntries,
                                            onEditEntry = { entry ->
                                                editingJournal = entry
                                                defaultJournalType = JournalEntryType.fromRaw(entry.entryType)
                                                showJournalEditor = true
                                            },
                                            onDeleteEntry = { entry ->
                                                if (entry.id.isNotBlank()) viewModel.deleteJournalEntry(entry.id)
                                            },
                                            onQuickAddType = { type ->
                                                editingJournal = null
                                                defaultJournalType = type
                                                showJournalEditor = true
                                            }
                                        )

                                        AppTab.PACKS -> PackTrackerScreen(
                                            packs = packs,
                                            profile = profile,
                                            nowMillis = nowMillis,
                                            onAddPack = {
                                                editingPack = null
                                                showPackEditor = true
                                            },
                                            onEditPack = { pack ->
                                                editingPack = pack
                                                showPackEditor = true
                                            },
                                            onDeletePack = { pack ->
                                                if (pack.id.isNotBlank()) viewModel.deletePackTracker(pack.id)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // --- Dialogs & Sheets ---

    celebrationMilestone?.let { milestone ->
        MilestoneCelebrationDialog(
            milestone = milestone,
            onDismiss = { viewModel.dismissCelebration(markAsCelebrated = true) }
        )
    }

    if (showBreathingSheet) {
        BreathingExerciseSheet(
            onDismiss = { showBreathingSheet = false },
            onCravingResisted = { viewModel.recordCravingResisted() }
        )
    }

    if (showQuitPlanSheet) {
        QuitPlanEditorSheet(
            profile = profile,
            isSaving = isSaving,
            onDismiss = { showQuitPlanSheet = false },
            onSave = { quitMs, goal, baseline, price, packSize, currency ->
                viewModel.updateQuitPlan(quitMs, goal, baseline, price, packSize, currency)
                showQuitPlanSheet = false
            }
        )
    }

    if (showJournalEditor) {
        JournalEditorSheet(
            initialEntry = editingJournal,
            defaultType = defaultJournalType,
            isSaving = isSaving,
            onDismiss = { showJournalEditor = false },
            onSave = { type, title, notes, trigger, mood, intensity, resisted ->
                viewModel.saveJournalEntry(
                    entryId = editingJournal?.id,
                    entryType = type,
                    title = title,
                    notes = notes,
                    triggerTag = trigger,
                    mood = mood,
                    intensity = intensity,
                    resisted = resisted,
                    onComplete = { showJournalEditor = false }
                )
            }
        )
    }

    if (showPackEditor) {
        PackTrackerEditorSheet(
            initialPack = editingPack,
            defaultProfile = profile,
            isSaving = isSaving,
            onDismiss = { showPackEditor = false },
            onSave = { name, price, perPack, perDay, currency, startMs, active ->
                viewModel.savePackTracker(
                    packId = editingPack?.id,
                    name = name,
                    pricePerPack = price,
                    cigsPerPack = perPack,
                    cigsPerDayBefore = perDay,
                    currencyCode = currency,
                    startDateMillis = startMs,
                    active = active,
                    onComplete = { showPackEditor = false }
                )
            }
        )
    }

    if (showSettingsSheet) {
        SettingsSheet(
            userEmail = currentUser.email,
            userName = currentUser.displayName,
            preferences = preferences,
            onDismiss = { showSettingsSheet = false },
            onThemeChanged = onThemeChange,
            onReminderChanged = onReminderChange,
            onEditQuitPlan = { showQuitPlanSheet = true },
            onSignOut = {
                showSettingsSheet = false
                signOut(credentialManager, scope)
            },
            onShowMessage = { msg ->
                scope.launch { snackbarHostState.showSnackbar(msg) }
            }
        )
    }
}
