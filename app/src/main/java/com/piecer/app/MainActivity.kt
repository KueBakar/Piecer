package com.piecer.app

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavOptionsBuilder
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.piecer.app.data.local.entity.TransactionType
import com.piecer.app.data.preferences.ConfirmationScreenMode
import com.piecer.app.data.preferences.ThemeMode
import com.piecer.app.ui.components.ScrollHeaderDivider
import com.piecer.app.ui.components.SplashAnimation
import com.piecer.app.ui.components.lazyGridTopProgress
import com.piecer.app.ui.components.lazyListTopProgress
import com.piecer.app.ui.navigation.PiecerBottomBar
import com.piecer.app.ui.navigation.PiecerDestinations
import com.piecer.app.ui.navigation.PiecerRoutes
import com.piecer.app.ui.navigation.PiecerTab
import com.piecer.app.ui.navigation.LocalBottomNavContentPadding
import com.piecer.app.ui.navigation.safeNavigate
import com.piecer.app.ui.screens.addtransaction.AddTransactionScreen
import com.piecer.app.ui.screens.addtransaction.AddTransactionViewModel
import com.piecer.app.ui.screens.addtransaction.CompactConfirmationBar
import com.piecer.app.ui.screens.addtransaction.SuccessCloseNavigation
import com.piecer.app.ui.screens.addtransaction.TransactionSuccessPayload
import com.piecer.app.ui.screens.addtransaction.TransactionSuccessScreen
import com.piecer.app.ui.screens.addtransaction.resolveSuccessCloseNavigation
import com.piecer.app.ui.screens.budgets.BudgetsScreen
import com.piecer.app.ui.screens.budgets.BudgetsViewModel
import com.piecer.app.ui.screens.categories.CategoriesScreen
import com.piecer.app.ui.screens.categories.CategoriesViewModel
import com.piecer.app.ui.screens.debts.DebtsScreen
import com.piecer.app.ui.screens.debts.DebtsViewModel
import com.piecer.app.ui.screens.goals.GoalsScreen
import com.piecer.app.ui.screens.goals.GoalsViewModel
import com.piecer.app.ui.screens.home.HomeScreen
import com.piecer.app.ui.screens.home.HomeViewModel
import com.piecer.app.ui.screens.more.MoreScreen
import com.piecer.app.ui.screens.networth.NetWorthScreen
import com.piecer.app.ui.screens.networth.NetWorthViewModel
import com.piecer.app.ui.screens.onboarding.OnboardingScreen
import com.piecer.app.ui.screens.pieces.PiecesScreen
import com.piecer.app.ui.screens.pieces.PiecesViewModel
import com.piecer.app.ui.screens.recurring.RecurringScreen
import com.piecer.app.ui.screens.recurring.RecurringViewModel
import com.piecer.app.ui.screens.security.LockScreen
import com.piecer.app.ui.screens.settings.AboutScreen
import com.piecer.app.ui.screens.settings.CrashReportScreen
import com.piecer.app.ui.screens.settings.ReminderSettingsScreen
import com.piecer.app.ui.screens.settings.ReminderStatusScreen
import com.piecer.app.ui.screens.settings.ReminderStatusViewModel
import com.piecer.app.ui.screens.settings.SettingsScreen
import com.piecer.app.ui.screens.settings.SettingsViewModel
import com.piecer.app.ui.components.UpdateAvailableDialog
import com.piecer.app.ui.components.UpdateConsentDialog
import com.piecer.app.ui.screens.splitbill.SplitBillScreen
import com.piecer.app.ui.screens.splitbill.SplitBillViewModel
import com.piecer.app.ui.screens.statistics.StatisticsScreen
import com.piecer.app.ui.screens.statistics.StatisticsViewModel
import com.piecer.app.ui.screens.transactions.TransactionsScreen
import com.piecer.app.ui.screens.transactions.TransactionsViewModel
import com.piecer.app.ui.screens.wallets.WalletsScreen
import com.piecer.app.ui.screens.wallets.WalletsViewModel
import com.piecer.app.ui.screens.wrapped.WrappedScreen
import com.piecer.app.ui.screens.wrapped.WrappedViewModel
import com.piecer.app.widget.PiecerWidgetUpdater
import com.piecer.app.ui.theme.LocalReduceMotion
import com.piecer.app.ui.theme.PiecerTheme
import com.piecer.app.util.BreadcrumbLog
import com.piecer.app.util.CrashReporter
import com.piecer.app.util.NavigationFrameTracker
import com.piecer.app.util.quickentry.ShareTextSanitizer
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    private val mainViewModel: MainViewModel by viewModels()
    private val homeViewModel: HomeViewModel by viewModels()
    private val transactionsViewModel: TransactionsViewModel by viewModels()
    private val addTransactionViewModel: AddTransactionViewModel by viewModels()
    private val statisticsViewModel: StatisticsViewModel by viewModels()
    private val walletsViewModel: WalletsViewModel by viewModels()
    private val budgetsViewModel: BudgetsViewModel by viewModels()
    private val goalsViewModel: GoalsViewModel by viewModels()
    private val piecesViewModel: PiecesViewModel by viewModels()
    private val wrappedViewModel: WrappedViewModel by viewModels()
    private val recurringViewModel: RecurringViewModel by viewModels()
    private val categoriesViewModel: CategoriesViewModel by viewModels()
    private val debtsViewModel: DebtsViewModel by viewModels()
    private val splitBillViewModel: SplitBillViewModel by viewModels()
    private val netWorthViewModel: NetWorthViewModel by viewModels()
    private val settingsViewModel: SettingsViewModel by viewModels()
    private val reminderStatusViewModel: ReminderStatusViewModel by viewModels()
    private val pendingStartRouteState = mutableStateOf<String?>(null)
    private val pendingQuickTypeState = mutableStateOf<TransactionType?>(null)
    private val pendingFocusQuickEntryState = mutableStateOf(false)
    private val pendingVoiceEntryState = mutableStateOf(false)
    private val pendingSharedQuickEntryTextState = mutableStateOf<String?>(null)

    private fun consumeLaunchIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val sharedText = ShareTextSanitizer.sanitize(intent.getStringExtra(Intent.EXTRA_TEXT))
            if (sharedText != null) {
                pendingSharedQuickEntryTextState.value = sharedText
                pendingStartRouteState.value = PiecerRoutes.ADD_TRANSACTION
                pendingFocusQuickEntryState.value = true
            }
        }
        val startRoute = intent.getStringExtra(PiecerWidgetUpdater.EXTRA_START_ROUTE)
        if (!startRoute.isNullOrBlank()) {
            pendingStartRouteState.value = startRoute
        }
        val quickTypeRaw = intent.getStringExtra(PiecerWidgetUpdater.EXTRA_QUICK_TYPE)
        if (!quickTypeRaw.isNullOrBlank()) {
            pendingQuickTypeState.value = runCatching { TransactionType.valueOf(quickTypeRaw) }.getOrNull()
        }
        if (intent.getBooleanExtra(PiecerWidgetUpdater.EXTRA_FOCUS_QUICK_ENTRY, false)) {
            pendingFocusQuickEntryState.value = true
        }
        if (intent.getBooleanExtra(PiecerWidgetUpdater.EXTRA_LAUNCH_VOICE_ENTRY, false)) {
            pendingVoiceEntryState.value = true
        }
        val dismissNotifId = intent.getIntExtra(
            com.piecer.app.util.DailyReminderScheduler.EXTRA_DISMISS_REMINDER_NOTIF_ID,
            -1
        )
        if (dismissNotifId > 0) {
            androidx.core.app.NotificationManagerCompat.from(this).cancel(dismissNotifId)
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeLaunchIntent(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        consumeLaunchIntent(intent)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            splashScreen.setOnExitAnimationListener { splashView -> splashView.remove() }
        }
        enableEdgeToEdge()
        setContent {
            val isAppReady by mainViewModel.isAppReady.collectAsStateWithLifecycle()
            val showSplash by mainViewModel.showSplash.collectAsStateWithLifecycle()
            val settings by mainViewModel.settings.collectAsStateWithLifecycle()
            val isLocked by mainViewModel.isLocked.collectAsStateWithLifecycle()
            val pinError by mainViewModel.pinError.collectAsStateWithLifecycle()
            val updateState by mainViewModel.updateState.collectAsStateWithLifecycle()
            val wrongPinMessage = stringResource(id = R.string.lock_wrong_pin)

            LaunchedEffect(updateState.pendingConfirmIntent) {
                val confirmIntent = updateState.pendingConfirmIntent ?: return@LaunchedEffect
                runCatching { startActivity(confirmIntent) }
                mainViewModel.consumePendingConfirmIntent()
            }

            val darkTheme = when (settings.themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            var isWrappedStoryMode by remember { mutableStateOf(false) }
            val useDarkSystemBars = showSplash || darkTheme || isWrappedStoryMode
            LaunchedEffect(useDarkSystemBars) {
                enableEdgeToEdge(
                    statusBarStyle = if (useDarkSystemBars) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    },
                    navigationBarStyle = if (useDarkSystemBars) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    }
                )
            }

            var firstFrameDrawn by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                withFrameNanos { }
                firstFrameDrawn = true
            }

            LaunchedEffect(settings.blockScreenshots) {
                val hasSecure = (window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE) != 0
                if (settings.blockScreenshots && !hasSecure) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else if (!settings.blockScreenshots && hasSecure) {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            var canUseBiometric by remember { mutableStateOf(false) }
            var showUnseenCrashDialog by remember { mutableStateOf(false) }
            var openCrashReportRequest by remember { mutableStateOf(false) }

            LaunchedEffect(isAppReady) {
                if (isAppReady) {
                    canUseBiometric = withContext(Dispatchers.Default) { canAuthenticateBiometric() }
                    if (BuildConfig.CRASH_DIAGNOSTICS_ENABLED) {
                        showUnseenCrashDialog = withContext(Dispatchers.IO) {
                            CrashReporter.hasUnseenCrashReport(this@MainActivity)
                        }
                    }
                }
            }

            LaunchedEffect(isAppReady, showSplash) {
                if (isAppReady && !showSplash) {
                    addTransactionViewModel.warmUp()
                }
            }

            PiecerTheme(
                darkTheme = darkTheme,
                reduceMotion = settings.reduceMotion
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (isAppReady && firstFrameDrawn) {
                        if (!settings.onboardingCompleted) {
                            OnboardingScreen(onFinish = mainViewModel::completeOnboarding)
                        } else {
                            PiecerApp(
                                homeViewModel = homeViewModel,
                                transactionsViewModel = transactionsViewModel,
                                addTransactionViewModel = addTransactionViewModel,
                                statisticsViewModel = statisticsViewModel,
                                walletsViewModel = walletsViewModel,
                                budgetsViewModel = budgetsViewModel,
                                goalsViewModel = goalsViewModel,
                                piecesViewModel = piecesViewModel,
                                recurringViewModel = recurringViewModel,
                                categoriesViewModel = categoriesViewModel,
                                debtsViewModel = debtsViewModel,
                                splitBillViewModel = splitBillViewModel,
                                netWorthViewModel = netWorthViewModel,
                                settingsViewModel = settingsViewModel,
                                reminderStatusViewModel = reminderStatusViewModel,
                                wrappedViewModel = wrappedViewModel,
                                pendingStartRoute = if (isLocked && settings.isPinEnabled) null else pendingStartRouteState.value,
                                pendingQuickType = pendingQuickTypeState.value,
                                pendingFocusQuickEntry = pendingFocusQuickEntryState.value,
                                pendingVoiceEntry = pendingVoiceEntryState.value,
                                pendingSharedQuickEntryText = pendingSharedQuickEntryTextState.value,
                                onPendingLaunchHandled = {
                                    pendingStartRouteState.value = null
                                    pendingQuickTypeState.value = null
                                },
                                onSharedQuickEntryHandled = {
                                    pendingSharedQuickEntryTextState.value = null
                                },
                                onQuickEntryFocusHandled = {
                                    pendingFocusQuickEntryState.value = false
                                },
                                onVoiceEntryHandled = {
                                    pendingVoiceEntryState.value = false
                                },
                                onPinConfigured = mainViewModel::markSessionUnlocked,
                                openCrashReportRequest = openCrashReportRequest,
                                onCrashReportRequestHandled = { openCrashReportRequest = false },
                                onReplaySplash = mainViewModel::replaySplash,
                                onWrappedStoryModeChanged = { isWrappedStoryMode = it },
                                availableUpdateVersion = if (updateState.isFeatureEnabled) updateState.availableUpdate?.versionName else null,
                                onOpenUpdateDialog = mainViewModel::openUpdateDialog
                            )

                            if (isLocked && settings.isPinEnabled) {
                                LockScreen(
                                    biometricEnabled = settings.biometricEnabled && canUseBiometric,
                                    lockoutUntilMillis = settings.pinLockoutUntilMillis,
                                    errorMessage = pinError,
                                    canAutoTriggerBiometric = !showSplash,
                                    onSubmitPin = { pin -> mainViewModel.submitPin(pin, wrongPinMessage) },
                                    onBiometricClick = { launchBiometricPrompt() }
                                )
                            }
                        }
                    }

                    if (showSplash) {
                        SplashAnimation(
                            reduceMotion = settings.reduceMotion,
                            isAppReady = isAppReady,
                            onFinished = mainViewModel::onSplashFinished
                        )
                    }

                    if (BuildConfig.CRASH_DIAGNOSTICS_ENABLED && showUnseenCrashDialog && !showSplash && (!isLocked || !settings.isPinEnabled)) {
                        AlertDialog(
                            onDismissRequest = {
                                CrashReporter.markCrashReportSeen(this@MainActivity)
                                showUnseenCrashDialog = false
                            },
                            title = { Text(text = stringResource(id = R.string.debug_crash_dialog_title)) },
                            text = { Text(text = stringResource(id = R.string.debug_crash_dialog_message)) },
                            confirmButton = {
                                TextButton(
                                    onClick = {
                                        CrashReporter.markCrashReportSeen(this@MainActivity)
                                        showUnseenCrashDialog = false
                                        openCrashReportRequest = true
                                    }
                                ) {
                                    Text(text = stringResource(id = R.string.debug_crash_dialog_view))
                                }
                            },
                            dismissButton = {
                                TextButton(
                                    onClick = {
                                        CrashReporter.markCrashReportSeen(this@MainActivity)
                                        showUnseenCrashDialog = false
                                    }
                                ) {
                                    Text(text = stringResource(id = R.string.debug_crash_dialog_dismiss))
                                }
                            }
                        )
                    }

                    if (BuildConfig.UPDATE_ENABLED &&
                        updateState.isFeatureEnabled &&
                        settings.onboardingCompleted &&
                        !settings.updateConsentShown &&
                        !showSplash &&
                        (!isLocked || !settings.isPinEnabled)
                    ) {
                        UpdateConsentDialog(
                            onAllow = { mainViewModel.answerUpdateConsent(true) },
                            onDecline = { mainViewModel.answerUpdateConsent(false) }
                        )
                    }

                    if (updateState.showUpdateDialog) {
                        UpdateAvailableDialog(
                            state = updateState,
                            reduceMotion = settings.reduceMotion,
                            onStartDownload = mainViewModel::startUpdateDownload,
                            onCancelDownload = mainViewModel::cancelUpdateDownload,
                            onDismiss = mainViewModel::dismissUpdateDialog,
                            onOpenUnknownSources = {
                                val intent = mainViewModel.createUnknownSourcesIntent()
                                if (intent != null) {
                                    runCatching { startActivity(intent) }
                                }
                            },
                            onRetryInstall = mainViewModel::retryInstallAfterPermission
                        )
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        mainViewModel.onAppStart()
    }

    override fun onStop() {
        super.onStop()
        mainViewModel.onAppStop(isChangingConfigurations)
    }

    override fun finish() {
        BreadcrumbLog.record("ACTIVITY", "MainActivity.finish() called", syncWrite = true)
        super.finish()
    }

    private fun canAuthenticateBiometric(): Boolean {
        return try {
            val manager = BiometricManager.from(this)
            manager.canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.BIOMETRIC_WEAK
            ) == BiometricManager.BIOMETRIC_SUCCESS
        } catch (t: Throwable) {
            BreadcrumbLog.record(
                "BIOMETRIC",
                "canAuthenticateBiometric threw ${t::class.java.simpleName}: ${t.message}",
                syncWrite = true
            )
            false
        }
    }

    private fun launchBiometricPrompt() {
        BreadcrumbLog.record("BIOMETRIC", "launchBiometricPrompt called", syncWrite = true)
        if (isFinishing || isDestroyed || supportFragmentManager.isStateSaved) {
            BreadcrumbLog.record(
                "BIOMETRIC",
                "Skipped prompt: finishing=$isFinishing destroyed=$isDestroyed stateSaved=${supportFragmentManager.isStateSaved}",
                syncWrite = true
            )
            mainViewModel.setBiometricPromptShowing(false)
            return
        }
        val fallbackMessage = getString(R.string.lock_biometric_unavailable_fallback)
        if (!canAuthenticateBiometric()) {
            mainViewModel.disableBiometricDueToFailure("canAuthenticate=false", fallbackMessage)
            return
        }
        try {
            mainViewModel.setBiometricPromptShowing(true)
            val executor = ContextCompat.getMainExecutor(this)
            val prompt = BiometricPrompt(
                this,
                executor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        super.onAuthenticationSucceeded(result)
                        BreadcrumbLog.record("BIOMETRIC", "onAuthenticationSucceeded", syncWrite = true)
                        mainViewModel.onBiometricSuccess()
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        super.onAuthenticationError(errorCode, errString)
                        BreadcrumbLog.record(
                            "BIOMETRIC",
                            "onAuthenticationError code=$errorCode msg=$errString",
                            syncWrite = true
                        )
                        when (errorCode) {
                            BiometricPrompt.ERROR_USER_CANCELED,
                            BiometricPrompt.ERROR_NEGATIVE_BUTTON,
                            BiometricPrompt.ERROR_CANCELED -> {
                                mainViewModel.setBiometricPromptShowing(false)
                            }
                            BiometricPrompt.ERROR_HW_UNAVAILABLE,
                            BiometricPrompt.ERROR_UNABLE_TO_PROCESS,
                            BiometricPrompt.ERROR_VENDOR,
                            BiometricPrompt.ERROR_NO_BIOMETRICS,
                            BiometricPrompt.ERROR_HW_NOT_PRESENT,
                            BiometricPrompt.ERROR_NO_DEVICE_CREDENTIAL,
                            BiometricPrompt.ERROR_SECURITY_UPDATE_REQUIRED,
                            BiometricPrompt.ERROR_LOCKOUT_PERMANENT -> {
                                mainViewModel.disableBiometricDueToFailure(
                                    reason = "errorCode=$errorCode ($errString)",
                                    fallbackMessage = fallbackMessage
                                )
                            }
                            else -> {
                                if (mainViewModel.recordBiometricNonFatalErrorAndShouldDisable()) {
                                    mainViewModel.disableBiometricDueToFailure(
                                        reason = "repeated errorCode=$errorCode ($errString)",
                                        fallbackMessage = fallbackMessage
                                    )
                                }
                            }
                        }
                    }

                    override fun onAuthenticationFailed() {
                        super.onAuthenticationFailed()
                        BreadcrumbLog.record("BIOMETRIC", "onAuthenticationFailed", syncWrite = false)
                    }
                }
            )
            val promptInfo = BiometricPrompt.PromptInfo.Builder()
                .setTitle(getString(R.string.lock_biometric_prompt_title))
                .setSubtitle(getString(R.string.lock_biometric_prompt_subtitle))
                .setNegativeButtonText(getString(R.string.lock_biometric_use_pin))
                .build()
            prompt.authenticate(promptInfo)
        } catch (t: Throwable) {
            BreadcrumbLog.record(
                "BIOMETRIC",
                "Exception in launchBiometricPrompt: ${t::class.java.simpleName}: ${t.message}",
                syncWrite = true
            )
            mainViewModel.disableBiometricDueToFailure(
                reason = "exception=${t::class.java.simpleName}",
                fallbackMessage = fallbackMessage
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PiecerApp(
    homeViewModel: HomeViewModel,
    transactionsViewModel: TransactionsViewModel,
    addTransactionViewModel: AddTransactionViewModel,
    statisticsViewModel: StatisticsViewModel,
    walletsViewModel: WalletsViewModel,
    budgetsViewModel: BudgetsViewModel,
    goalsViewModel: GoalsViewModel,
    piecesViewModel: PiecesViewModel,
    recurringViewModel: RecurringViewModel,
    categoriesViewModel: CategoriesViewModel,
    debtsViewModel: DebtsViewModel,
    splitBillViewModel: SplitBillViewModel,
    netWorthViewModel: NetWorthViewModel,
    settingsViewModel: SettingsViewModel,
    reminderStatusViewModel: ReminderStatusViewModel,
    wrappedViewModel: WrappedViewModel,
    pendingStartRoute: String? = null,
    pendingQuickType: TransactionType? = null,
    pendingFocusQuickEntry: Boolean = false,
    pendingVoiceEntry: Boolean = false,
    pendingSharedQuickEntryText: String? = null,
    onPendingLaunchHandled: () -> Unit = {},
    onQuickEntryFocusHandled: () -> Unit = {},
    onVoiceEntryHandled: () -> Unit = {},
    onSharedQuickEntryHandled: () -> Unit = {},
    onPinConfigured: () -> Unit,
    openCrashReportRequest: Boolean = false,
    onCrashReportRequestHandled: () -> Unit = {},
    onReplaySplash: () -> Unit = {},
    onWrappedStoryModeChanged: (Boolean) -> Unit = {},
    availableUpdateVersion: String? = null,
    onOpenUpdateDialog: () -> Unit = {}
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val registeredRoutes = remember {
        PiecerDestinations.registeredRoutes(BuildConfig.CRASH_DIAGNOSTICS_ENABLED)
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val routeUnavailableMessage = stringResource(id = R.string.nav_route_unavailable)
    val frameTracker = remember { NavigationFrameTracker() }
    DisposableEffect(frameTracker) {
        onDispose { frameTracker.stop() }
    }

    val safeNavigateRoute: (String, (NavOptionsBuilder.() -> Unit)?) -> Unit = remember(
        navController,
        scope,
        snackbarHostState,
        routeUnavailableMessage
    ) {
        { route, builder ->
            navController.safeNavigate(
                route = route,
                onUnavailable = {
                    scope.launch {
                        snackbarHostState.showSnackbar(routeUnavailableMessage)
                    }
                },
                builder = builder
            )
        }
    }

    LaunchedEffect(currentRoute) {
        if (currentRoute != null) {
            BreadcrumbLog.record("NAV", "route=$currentRoute", syncWrite = true)
            frameTracker.onNavigate(currentRoute)
        }
    }
    LaunchedEffect(openCrashReportRequest) {
        if (PiecerRoutes.CRASH_REPORT in registeredRoutes && openCrashReportRequest) {
            onCrashReportRequestHandled()
            safeNavigateRoute(PiecerRoutes.CRASH_REPORT) {
                launchSingleTop = true
            }
        }
    }
    LaunchedEffect(pendingStartRoute, pendingSharedQuickEntryText) {
        val route = pendingStartRoute ?: return@LaunchedEffect
        if (route == PiecerRoutes.ADD_TRANSACTION) {
            addTransactionViewModel.startNew()
            pendingQuickType?.let { addTransactionViewModel.onTypeChange(it) }
            val sharedText = pendingSharedQuickEntryText
            if (!sharedText.isNullOrBlank()) {
                addTransactionViewModel.onQuickEntryChange(sharedText)
                onSharedQuickEntryHandled()
            }
        }
        onPendingLaunchHandled()
        safeNavigateRoute(route) {
            launchSingleTop = true
        }
    }
    val isFullScreen = currentRoute in PiecerDestinations.fullScreenRoutes

    val savedMessage = stringResource(id = R.string.tx_saved_snackbar)
    val undoneMessage = stringResource(id = R.string.tx_success_undone_snackbar)
    val settingsUiState by settingsViewModel.uiState.collectAsStateWithLifecycle()
    val pendingSuccessPayload by addTransactionViewModel.pendingSuccessPayload.collectAsStateWithLifecycle()
    var compactBarPayload by remember { mutableStateOf<TransactionSuccessPayload?>(null) }
    val deletedMessage = stringResource(id = R.string.tx_deleted_snackbar)
    val walletSavedMessage = stringResource(id = R.string.wallets_saved_snackbar)
    val walletDeletedMessage = stringResource(id = R.string.wallets_deleted_snackbar)
    val budgetSavedMessage = stringResource(id = R.string.budgets_saved_snackbar)
    val budgetDeletedMessage = stringResource(id = R.string.budgets_deleted_snackbar)
    val goalSavedMessage = stringResource(id = R.string.goals_saved_snackbar)
    val goalDeletedMessage = stringResource(id = R.string.goals_deleted_snackbar)
    val goalTopUpMessage = stringResource(id = R.string.goals_topup_snackbar)

    val navigateToTab: (PiecerTab) -> Unit = remember(navController, safeNavigateRoute) {
        { tab ->
            safeNavigateRoute(tab.route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    val openAddTransaction: () -> Unit = remember(addTransactionViewModel, safeNavigateRoute) {
        {
            addTransactionViewModel.startNew()
            safeNavigateRoute(PiecerRoutes.ADD_TRANSACTION, null)
        }
    }

    val openEditTransaction: (Long) -> Unit = remember(addTransactionViewModel, safeNavigateRoute) {
        { id ->
            addTransactionViewModel.startEdit(id)
            safeNavigateRoute(PiecerRoutes.ADD_TRANSACTION, null)
        }
    }

    val reduceMotion = LocalReduceMotion.current
    val homeListState = rememberLazyListState()
    val transactionsListState = rememberLazyListState()
    val statisticsListState = rememberLazyListState()
    val moreGridState = rememberLazyGridState()
    val fadeThresholdPx = with(LocalDensity.current) { 48.dp.toPx() }

    val navigateToTabWithScroll: (PiecerTab) -> Unit = remember(
        currentRoute,
        scope,
        reduceMotion,
        homeListState,
        transactionsListState,
        statisticsListState,
        moreGridState,
        navigateToTab
    ) {
        { tab ->
            if (currentRoute == tab.route) {
                scope.launch {
                    when (tab) {
                        PiecerTab.Home -> if (reduceMotion) homeListState.scrollToItem(0) else homeListState.animateScrollToItem(0)
                        PiecerTab.Transactions -> if (reduceMotion) transactionsListState.scrollToItem(0) else transactionsListState.animateScrollToItem(0)
                        PiecerTab.Statistics -> if (reduceMotion) statisticsListState.scrollToItem(0) else statisticsListState.animateScrollToItem(0)
                        PiecerTab.More -> if (reduceMotion) moreGridState.scrollToItem(0) else moreGridState.animateScrollToItem(0)
                    }
                }
            } else {
                navigateToTab(tab)
            }
        }
    }

    val spacing = PiecerTheme.spacing
    val navigationBarBottomPadding =
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomNavContentPadding =
        spacing.navPillHeight + spacing.navPillFloatMargin + navigationBarBottomPadding
    var addFabCenterPx by remember { mutableStateOf(Offset.Unspecified) }
    var rootSizePx by remember { mutableStateOf(IntSize.Zero) }
    val fabPivotX = if (addFabCenterPx != Offset.Unspecified && rootSizePx.width > 0) {
        (addFabCenterPx.x / rootSizePx.width.toFloat()).coerceIn(0.05f, 0.95f)
    } else {
        0.84f
    }
    val fabPivotY = if (addFabCenterPx != Offset.Unspecified && rootSizePx.height > 0) {
        (addFabCenterPx.y / rootSizePx.height.toFloat()).coerceIn(0.05f, 0.95f)
    } else {
        0.91f
    }
    val addTxMaxCornerPx = with(LocalDensity.current) { 320.dp.toPx() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = bottomNavContentPadding)
            )
        },
        topBar = {
            if (!isFullScreen) {
                Column {
                    TopAppBar(
                        title = {
                            Text(
                                text = stringResource(id = R.string.app_name),
                                style = MaterialTheme.typography.titleLarge
                            )
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background,
                            scrolledContainerColor = MaterialTheme.colorScheme.background,
                            titleContentColor = MaterialTheme.colorScheme.onBackground
                        )
                    )
                    ScrollHeaderDivider(
                        progressProvider = {
                            when (currentRoute) {
                                PiecerTab.Home.route -> lazyListTopProgress(homeListState, fadeThresholdPx)
                                PiecerTab.Transactions.route -> lazyListTopProgress(transactionsListState, fadeThresholdPx)
                                PiecerTab.Statistics.route -> lazyListTopProgress(statisticsListState, fadeThresholdPx)
                                PiecerTab.More.route -> lazyGridTopProgress(moreGridState, fadeThresholdPx)
                                else -> 0f
                            }
                        }
                    )
                }
            }
        },
        bottomBar = {}
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { rootSizePx = it }
        ) {
            CompositionLocalProvider(
                LocalBottomNavContentPadding provides bottomNavContentPadding
            ) {
                NavHost(
                    navController = navController,
                    startDestination = PiecerTab.Home.route,
                    modifier = if (isFullScreen) {
                        Modifier.fillMaxSize()
                    } else {
                        Modifier
                            .padding(top = innerPadding.calculateTopPadding())
                            .fillMaxSize()
                    },
            enterTransition = {
                if (reduceMotion) {
                    EnterTransition.None
                } else {
                    fadeIn(animationSpec = tween(120, easing = FastOutSlowInEasing))
                }
            },
            exitTransition = {
                if (reduceMotion) {
                    ExitTransition.None
                } else {
                    fadeOut(animationSpec = tween(120, easing = FastOutSlowInEasing))
                }
            },
            popEnterTransition = {
                if (reduceMotion) {
                    EnterTransition.None
                } else {
                    fadeIn(animationSpec = tween(120, easing = FastOutSlowInEasing))
                }
            },
            popExitTransition = {
                if (reduceMotion) {
                    ExitTransition.None
                } else {
                    fadeOut(animationSpec = tween(120, easing = FastOutSlowInEasing))
                }
            }
        ) {
            composable(PiecerTab.Home.route) {
                HomeScreen(
                    viewModel = homeViewModel,
                    onSeeAllTransactions = { navigateToTab(PiecerTab.Transactions) },
                    onEditTransaction = openEditTransaction,
                    onOpenBudgets = { safeNavigateRoute(PiecerRoutes.BUDGETS, null) },
                    onOpenPieces = { safeNavigateRoute(PiecerRoutes.PIECES, null) },
                    onOpenWallets = { walletId ->
                        walletsViewModel.focusWallet(walletId)
                        safeNavigateRoute(PiecerRoutes.WALLETS, null)
                    },
                    onOpenWrapped = { banner ->
                        if (banner != null) {
                            wrappedViewModel.openPeriod(banner.mode, banner.year, banner.monthZeroBased)
                        }
                        safeNavigateRoute(PiecerRoutes.WRAPPED, null)
                    },
                    availableUpdateVersion = availableUpdateVersion,
                    onOpenUpdateDialog = onOpenUpdateDialog,
                    listState = homeListState
                )
            }
            composable(PiecerTab.Transactions.route) {
                TransactionsScreen(
                    viewModel = transactionsViewModel,
                    onEditTransaction = openEditTransaction,
                    onTransactionDeleted = {
                        scope.launch {
                            snackbarHostState.showSnackbar(deletedMessage)
                        }
                    },
                    listState = transactionsListState
                )
            }
            composable(PiecerTab.Statistics.route) {
                StatisticsScreen(
                    viewModel = statisticsViewModel,
                    onCategoryClick = { categoryId, categoryName ->
                        transactionsViewModel.filterByCategory(categoryId, categoryName)
                        navigateToTab(PiecerTab.Transactions)
                    },
                    listState = statisticsListState
                )
            }
            composable(PiecerTab.More.route) {
                MoreScreen(
                    onNavigateRoute = { route ->
                        safeNavigateRoute(route) {
                            if (route == PiecerRoutes.ABOUT) {
                                launchSingleTop = true
                            }
                        }
                    },
                    gridState = moreGridState
                )
            }
            composable(PiecerRoutes.CATEGORIES) {
                CategoriesScreen(
                    viewModel = categoriesViewModel,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(PiecerRoutes.DEBTS) {
                DebtsScreen(
                    viewModel = debtsViewModel,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(PiecerRoutes.SPLIT_BILL) {
                SplitBillScreen(
                    viewModel = splitBillViewModel,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(PiecerRoutes.NET_WORTH) {
                NetWorthScreen(
                    viewModel = netWorthViewModel,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(PiecerRoutes.PIECES) {
                PiecesScreen(
                    viewModel = piecesViewModel,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(PiecerRoutes.RECURRING) {
                RecurringScreen(
                    viewModel = recurringViewModel,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(PiecerRoutes.WALLETS) {
                WalletsScreen(
                    viewModel = walletsViewModel,
                    onBack = { navController.popBackStack() },
                    onTransferClick = {
                        addTransactionViewModel.startNew(TransactionType.TRANSFER)
                        safeNavigateRoute(PiecerRoutes.ADD_TRANSACTION, null)
                    },
                    onWalletSaved = {
                        scope.launch { snackbarHostState.showSnackbar(walletSavedMessage) }
                    },
                    onWalletDeleted = {
                        scope.launch { snackbarHostState.showSnackbar(walletDeletedMessage) }
                    }
                )
            }
            composable(PiecerRoutes.BUDGETS) {
                BudgetsScreen(
                    viewModel = budgetsViewModel,
                    onBack = { navController.popBackStack() },
                    onBudgetSaved = {
                        scope.launch { snackbarHostState.showSnackbar(budgetSavedMessage) }
                    },
                    onBudgetDeleted = {
                        scope.launch { snackbarHostState.showSnackbar(budgetDeletedMessage) }
                    }
                )
            }
            composable(PiecerRoutes.GOALS) {
                GoalsScreen(
                    viewModel = goalsViewModel,
                    onBack = { navController.popBackStack() },
                    onGoalSaved = {
                        scope.launch { snackbarHostState.showSnackbar(goalSavedMessage) }
                    },
                    onGoalDeleted = {
                        scope.launch { snackbarHostState.showSnackbar(goalDeletedMessage) }
                    },
                    onTopUpSaved = {
                        scope.launch { snackbarHostState.showSnackbar(goalTopUpMessage) }
                    }
                )
            }
            composable(PiecerRoutes.SETTINGS) {
                SettingsScreen(
                    viewModel = settingsViewModel,
                    onBack = { navController.popBackStack() },
                    onPinConfigured = onPinConfigured,
                    onOpenReminderSettings = {
                        safeNavigateRoute(PiecerRoutes.REMINDER_SETTINGS) {
                            launchSingleTop = true
                        }
                    },
                    onOpenReminderStatus = {
                        safeNavigateRoute(PiecerRoutes.REMINDER_STATUS) {
                            launchSingleTop = true
                        }
                    },
                    onOpenAbout = {
                        safeNavigateRoute(PiecerRoutes.ABOUT) {
                            launchSingleTop = true
                        }
                    },
                    onOpenCrashReport = {
                        if (PiecerRoutes.CRASH_REPORT in registeredRoutes) {
                            safeNavigateRoute(PiecerRoutes.CRASH_REPORT) {
                                launchSingleTop = true
                            }
                        }
                    },
                    onResetFrameLog = { frameTracker.resetRecords() },
                    onReplaySplash = {
                        if (BuildConfig.CRASH_DIAGNOSTICS_ENABLED) {
                            onReplaySplash()
                        }
                    },
                    onPreviewWrappedSample = {
                        if (BuildConfig.CRASH_DIAGNOSTICS_ENABLED) {
                            wrappedViewModel.startSamplePreview()
                            safeNavigateRoute(PiecerRoutes.WRAPPED) {
                                launchSingleTop = true
                            }
                        }
                    }
                )
            }
            composable(PiecerRoutes.REMINDER_SETTINGS) {
                ReminderSettingsScreen(
                    viewModel = settingsViewModel,
                    onBack = { navController.popBackStack() },
                    onOpenReminderStatus = {
                        safeNavigateRoute(PiecerRoutes.REMINDER_STATUS) {
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable(PiecerRoutes.REMINDER_STATUS) {
                ReminderStatusScreen(
                    viewModel = reminderStatusViewModel,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(PiecerRoutes.ABOUT) {
                AboutScreen(
                    onBack = { navController.popBackStack() }
                )
            }
            composable(PiecerRoutes.WRAPPED) {
                WrappedScreen(
                    viewModel = wrappedViewModel,
                    onBack = { navController.popBackStack() },
                    onStoryModeChanged = onWrappedStoryModeChanged
                )
            }
            if (PiecerRoutes.CRASH_REPORT in registeredRoutes) {
                composable(PiecerRoutes.CRASH_REPORT) {
                    CrashReportScreen(
                        onBack = { navController.popBackStack() }
                    )
                }
            }
            composable(
                route = PiecerRoutes.ADD_TRANSACTION,
                enterTransition = {
                    if (reduceMotion) {
                        EnterTransition.None
                    } else {
                        fadeIn(animationSpec = tween(180, easing = FastOutSlowInEasing)) +
                            scaleIn(
                                initialScale = 0.08f,
                                transformOrigin = TransformOrigin(fabPivotX, fabPivotY),
                                animationSpec = tween(
                                    durationMillis = 320,
                                    easing = CubicBezierEasing(0.20f, 1.0f, 0.32f, 1.0f)
                                )
                            )
                    }
                },
                exitTransition = {
                    if (reduceMotion) ExitTransition.None else fadeOut(animationSpec = tween(120, easing = FastOutSlowInEasing))
                },
                popEnterTransition = {
                    if (reduceMotion) EnterTransition.None else fadeIn(animationSpec = tween(120, easing = FastOutSlowInEasing))
                },
                popExitTransition = {
                    if (reduceMotion) {
                        ExitTransition.None
                    } else {
                        fadeOut(
                            animationSpec = tween(
                                durationMillis = 150,
                                delayMillis = 110,
                                easing = FastOutSlowInEasing
                            )
                        ) +
                            scaleOut(
                                targetScale = 0.08f,
                                transformOrigin = TransformOrigin(fabPivotX, fabPivotY),
                                animationSpec = tween(
                                    durationMillis = 280,
                                    easing = CubicBezierEasing(0.36f, 0.0f, 0.20f, 1.0f)
                                )
                            )
                    }
                }
            ) {
                val cornerMorphState = transition.animateFloat(
                    transitionSpec = {
                        tween(
                            durationMillis = if (targetState == EnterExitState.Visible) 320 else 280,
                            easing = FastOutSlowInEasing
                        )
                    },
                    label = "addTxCornerMorph"
                ) { state ->
                    if (state == EnterExitState.Visible || reduceMotion) 0f else 1f
                }
                val morphShape = remember(addTxMaxCornerPx) {
                    object : Shape {
                        override fun createOutline(
                            size: Size,
                            layoutDirection: LayoutDirection,
                            density: Density
                        ): Outline {
                            val r = (addTxMaxCornerPx * cornerMorphState.value).coerceAtLeast(0f)
                            return Outline.Rounded(RoundRect(0f, 0f, size.width, size.height, r, r))
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val morph = cornerMorphState.value
                            if (morph > 0.005f) {
                                clip = true
                                shape = morphShape
                            } else {
                                clip = false
                            }
                        }
                ) {
                    AddTransactionScreen(
                        viewModel = addTransactionViewModel,
                        onClose = { navController.popBackStack() },
                        onSaved = { payload ->
                            if (payload == null) {
                                navController.popBackStack()
                                scope.launch {
                                    snackbarHostState.showSnackbar(savedMessage)
                                }
                            } else if (settingsUiState.settings.confirmationScreenMode == ConfirmationScreenMode.COMPACT) {
                                compactBarPayload = payload
                                navController.popBackStack()
                            } else {
                                safeNavigateRoute(PiecerRoutes.TRANSACTION_SUCCESS) {
                                    popUpTo(PiecerRoutes.ADD_TRANSACTION) { inclusive = true }
                                    launchSingleTop = true
                                }
                            }
                        },
                        focusQuickEntry = pendingFocusQuickEntry,
                        onQuickEntryFocusHandled = onQuickEntryFocusHandled,
                        launchVoiceEntry = pendingVoiceEntry,
                        onVoiceEntryHandled = onVoiceEntryHandled,
                        onOpenDebtIntent = { intent ->
                            debtsViewModel.prefillFromQuickEntry(intent)
                            safeNavigateRoute(PiecerRoutes.DEBTS) {
                                popUpTo(PiecerRoutes.ADD_TRANSACTION) { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    )
                }
            }
            composable(
                route = PiecerRoutes.TRANSACTION_SUCCESS,
                enterTransition = { if (reduceMotion) EnterTransition.None else fadeIn(animationSpec = tween(120)) },
                exitTransition = { if (reduceMotion) ExitTransition.None else fadeOut(animationSpec = tween(120)) },
                popEnterTransition = { if (reduceMotion) EnterTransition.None else fadeIn(animationSpec = tween(120)) },
                popExitTransition = { if (reduceMotion) ExitTransition.None else fadeOut(animationSpec = tween(120)) }
            ) { entry ->
                val entryPayload = remember(entry.id) { pendingSuccessPayload }
                val closeSuccessScreen: () -> Unit = {
                    if (navController.currentDestination?.route == PiecerRoutes.TRANSACTION_SUCCESS) {
                        val previousRoute = navController.previousBackStackEntry?.destination?.route
                        when (resolveSuccessCloseNavigation(previousRoute, PiecerRoutes.TRANSACTION_SUCCESS)) {
                            SuccessCloseNavigation.PopBack -> {
                                if (!navController.popBackStack()) {
                                    safeNavigateRoute(PiecerTab.Home.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            inclusive = false
                                        }
                                        launchSingleTop = true
                                    }
                                }
                            }
                            is SuccessCloseNavigation.NavigateHome -> {
                                safeNavigateRoute(PiecerTab.Home.route) {
                                    popUpTo(PiecerRoutes.TRANSACTION_SUCCESS) { inclusive = true }
                                    launchSingleTop = true
                                }
                            }
                        }
                        addTransactionViewModel.clearPendingSuccessPayload()
                    }
                }
                if (entryPayload == null) {
                    LaunchedEffect(entry.id) {
                        closeSuccessScreen()
                    }
                } else {
                    TransactionSuccessScreen(
                        payload = entryPayload,
                        autoCloseDurationMs = settingsUiState.settings.confirmationAutoCloseDuration.durationMs,
                        onDone = closeSuccessScreen,
                        onRecordAgain = { type ->
                            addTransactionViewModel.clearPendingSuccessPayload()
                            addTransactionViewModel.startNew(type)
                            safeNavigateRoute(PiecerRoutes.ADD_TRANSACTION) {
                                popUpTo(PiecerRoutes.TRANSACTION_SUCCESS) { inclusive = true }
                                launchSingleTop = true
                            }
                        },
                        onUndo = {
                            addTransactionViewModel.undoPendingConfirmation {
                                closeSuccessScreen()
                                scope.launch {
                                    snackbarHostState.showSnackbar(undoneMessage)
                                }
                            }
                        },
                        onCommit = {
                            addTransactionViewModel.commitPendingConfirmation()
                        }
                    )
                }
            }
        }
            }
            CompactConfirmationBar(
                payload = compactBarPayload,
                onUndo = {
                    compactBarPayload = null
                    addTransactionViewModel.undoPendingConfirmation {
                        scope.launch {
                            snackbarHostState.showSnackbar(undoneMessage)
                        }
                    }
                },
                onDismiss = { compactBarPayload = null },
                onCommit = { addTransactionViewModel.commitPendingConfirmation() },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = spacing.screenPadding)
                    .padding(bottom = bottomNavContentPadding + spacing.sm)
            )
            AnimatedVisibility(
                visible = !isFullScreen,
                enter = if (reduceMotion) {
                    EnterTransition.None
                } else {
                    fadeIn(animationSpec = tween(durationMillis = 200, delayMillis = 80, easing = FastOutSlowInEasing))
                },
                exit = if (reduceMotion) {
                    ExitTransition.None
                } else {
                    fadeOut(animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing))
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                PiecerBottomBar(
                    currentRoute = currentRoute,
                    onTabSelected = navigateToTabWithScroll,
                    onAddClick = openAddTransaction,
                    onAddButtonCenterChanged = { addFabCenterPx = it }
                )
            }
        }
    }
}
