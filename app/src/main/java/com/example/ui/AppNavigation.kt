package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.firebase.attemptAutoSignIn
import com.example.data.firebase.authStateFlow
import com.example.data.firebase.signOutUser
import com.example.data.model.ActiveRoute
import com.example.data.repository.DeviceCalendarRepository
import com.example.data.repository.HerEraAiService
import com.example.data.repository.HerEraRepository
import com.example.ui.screens.AiAgentScreen
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BusinessScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.CareerScreen
import com.example.ui.screens.DashboardHomeScreen
import com.example.ui.screens.FinanceScreen
import com.example.ui.screens.FitnessWellnessScreen
import com.example.ui.screens.GoalsScreen
import com.example.ui.screens.HabitsScreen
import com.example.ui.screens.JournalRomanticiseScreen
import com.example.ui.screens.OnboardingWizard
import com.example.ui.screens.PrivatePeriodScreen
import com.example.ui.screens.ScheduleScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VisionBoardScreen
import com.example.ui.screens.WakeupScreen
import com.example.ui.theme.HerEraTheme
import com.example.ui.viewmodel.DataLoadState
import com.example.ui.viewmodel.HerEraDataSnapshot
import com.example.ui.viewmodel.HerEraUiExtras
import com.example.ui.viewmodel.HerEraViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

private val PRIMARY_NAV_ITEMS: List<Pair<ActiveRoute, ImageVector>> = listOf(
    ActiveRoute.HOME to Icons.Filled.Home,
    ActiveRoute.GOALS to Icons.Filled.Flag,
    ActiveRoute.VISION to Icons.Filled.Image,
    ActiveRoute.HABITS to Icons.Filled.CheckCircleOutline,
    ActiveRoute.AGENT to Icons.Filled.AutoAwesome
)

@Composable
fun HerEraApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val user by remember { Firebase.auth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    var autoSignInChecked by remember { mutableStateOf(Firebase.auth.currentUser != null) }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { autoSignInChecked = true },
                onUnauthenticated = { autoSignInChecked = true },
                scope = scope
            )
        } else {
            autoSignInChecked = true
        }
    }

    val activeUser = user
    if (!autoSignInChecked) {
        HerEraTheme(darkTheme = false) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
    } else if (activeUser == null) {
        HerEraTheme(darkTheme = false) {
            AuthScreen(onAuthSuccess = { autoSignInChecked = true })
        }
    } else {
        key(activeUser.uid) {
            AuthenticatedSanctuary(
                uid = activeUser.uid,
                displayName = activeUser.displayName ?: "Beautiful",
                userEmail = activeUser.email,
                onSignOut = {
                    signOutUser(credentialManager = credentialManager, scope = scope)
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedSanctuary(
    uid: String,
    displayName: String,
    userEmail: String?,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val vm: HerEraViewModel = viewModel(
        key = "her_era_vm_$uid",
        factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return HerEraViewModel(
                    repo = HerEraRepository(context.applicationContext),
                    aiService = HerEraAiService(),
                    calendarRepo = DeviceCalendarRepository(context.applicationContext),
                    currentUserId = uid,
                    initialDisplayName = displayName
                ) as T
            }
        }
    )

    val dataState by vm.dataState.collectAsStateWithLifecycle()
    val extras by vm.extras.collectAsStateWithLifecycle()
    var activeRoute by remember { mutableStateOf(ActiveRoute.HOME) }

    val darkTheme = (dataState as? DataLoadState.Success)?.data?.preferences?.darkMode ?: false

    HerEraTheme(darkTheme = darkTheme) {
        when (val state = dataState) {
            is DataLoadState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Opening your sanctuary...", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            is DataLoadState.Error -> {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Unable to load sanctuary", style = MaterialTheme.typography.headlineMedium)
                        Text(state.message, style = MaterialTheme.typography.bodySmall)
                        Button(onClick = onSignOut) { Text("Sign Out") }
                    }
                }
            }
            is DataLoadState.Success -> {
                val snapshot = state.data
                val onboarded = snapshot.userAccount?.onboardingCompleted ?: false
                if (!onboarded) {
                    OnboardingWizard(
                        defaultName = snapshot.preferences.preferredName.ifBlank { displayName },
                        isBusy = extras.onboardingBusy,
                        onComplete = { name, wake, bed, sleep, intention, starter ->
                            vm.completeOnboarding(name, wake, bed, sleep, intention, starter)
                        }
                    )
                } else {
                    if (!activeRoute.isPrimaryTab) {
                        BackHandler { activeRoute = ActiveRoute.HOME }
                    }
                    SanctuaryShell(
                        route = activeRoute,
                        snapshot = snapshot,
                        extras = extras,
                        userEmail = userEmail,
                        viewModel = vm,
                        onNavigate = { activeRoute = it },
                        onSignOut = onSignOut
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SanctuaryShell(
    route: ActiveRoute,
    snapshot: HerEraDataSnapshot,
    extras: HerEraUiExtras,
    userEmail: String?,
    viewModel: HerEraViewModel,
    onNavigate: (ActiveRoute) -> Unit,
    onSignOut: () -> Unit
) {
    val prefs = snapshot.preferences
    val scrollState = rememberScrollState()

    LaunchedEffect(route) {
        scrollState.scrollTo(0)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 720.dp

        Scaffold(
            contentWindowInsets = WindowInsets.statusBars,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    ),
                    navigationIcon = {
                        if (!route.isPrimaryTab) {
                            IconButton(
                                onClick = { onNavigate(ActiveRoute.HOME) },
                                modifier = Modifier.testTag("topbar_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back to Home"
                                )
                            }
                        }
                    },
                    title = {
                        Column {
                            Text(
                                text = if (route.isPrimaryTab) stringResource(id = R.string.app_name) else route.label,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                viewModel.updatePreferences(prefs.copy(darkMode = !prefs.darkMode))
                            },
                            modifier = Modifier.testTag("topbar_theme_toggle")
                        ) {
                            Icon(
                                imageVector = if (prefs.darkMode) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                contentDescription = "Toggle color theme"
                            )
                        }
                        IconButton(
                            onClick = { onNavigate(ActiveRoute.SETTINGS) },
                            modifier = Modifier.testTag("topbar_settings_button")
                        ) {
                            Icon(Icons.Filled.Settings, contentDescription = "Open settings")
                        }
                    }
                )
            },
            bottomBar = {
                if (!isWide) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        PRIMARY_NAV_ITEMS.forEach { (navRoute, icon) ->
                            val selected = route == navRoute
                            NavigationBarItem(
                                selected = selected,
                                onClick = { onNavigate(navRoute) },
                                icon = { Icon(icon, contentDescription = navRoute.label) },
                                label = { Text(navRoute.label) },
                                modifier = Modifier.testTag("nav_tab_${navRoute.name.lowercase()}")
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
                if (isWide) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        PRIMARY_NAV_ITEMS.forEach { (navRoute, icon) ->
                            NavigationRailItem(
                                selected = route == navRoute,
                                onClick = { onNavigate(navRoute) },
                                icon = { Icon(icon, contentDescription = navRoute.label) },
                                label = { Text(navRoute.label) },
                                modifier = Modifier.testTag("nav_rail_${navRoute.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.weight(1f).fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 780.dp)
                            .fillMaxWidth()
                            .verticalScroll(scrollState)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (extras.errorBanner != null || extras.statusBanner != null) {
                            val isError = extras.errorBanner != null
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = if (isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
                                border = BorderStroke(
                                    1.dp,
                                    if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = extras.errorBanner ?: extras.statusBanner.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = { viewModel.dismissBanners() }) {
                                        Text("OK")
                                    }
                                }
                            }
                        }

                        when (route) {
                            ActiveRoute.HOME -> DashboardHomeScreen(snapshot, extras, viewModel, onNavigate)
                            ActiveRoute.GOALS -> GoalsScreen(snapshot, extras, viewModel)
                            ActiveRoute.VISION -> VisionBoardScreen(snapshot, extras, viewModel)
                            ActiveRoute.HABITS -> HabitsScreen(snapshot, extras, viewModel)
                            ActiveRoute.AGENT -> AiAgentScreen(snapshot, extras, viewModel)
                            ActiveRoute.SCHEDULE -> ScheduleScreen(snapshot, extras, viewModel)
                            ActiveRoute.WAKEUP -> WakeupScreen(snapshot, viewModel)
                            ActiveRoute.PERIOD -> PrivatePeriodScreen(snapshot, extras, viewModel)
                            ActiveRoute.FITNESS -> FitnessWellnessScreen(snapshot, extras, viewModel)
                            ActiveRoute.CAREER -> CareerScreen(snapshot, extras, viewModel)
                            ActiveRoute.FINANCE -> FinanceScreen(snapshot, extras, viewModel)
                            ActiveRoute.BUSINESS -> BusinessScreen(snapshot, extras, viewModel)
                            ActiveRoute.JOURNAL -> JournalRomanticiseScreen(snapshot, extras, viewModel)
                            ActiveRoute.ANALYTICS -> AnalyticsScreen(snapshot, extras, viewModel)
                            ActiveRoute.CALENDAR -> CalendarScreen(extras, viewModel)
                            ActiveRoute.SETTINGS -> SettingsScreen(snapshot, userEmail, viewModel, onSignOut)
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        }
    }
}
