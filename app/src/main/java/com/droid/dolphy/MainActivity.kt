@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.droid.dolphy

import androidx.compose.ui.layout.onSizeChanged
import io.github.suqi8.coui.kmp.blur.layerBackdrop as couiLayerBackdrop
import io.github.suqi8.coui.kmp.blur.rememberLayerBackdrop as rememberCouiLayerBackdrop

import android.Manifest
import android.app.Activity
import android.app.Application
import android.os.Handler
import android.os.Looper
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.le.*
import android.content.*
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.*
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.fragment.app.FragmentActivity
import androidx.core.content.ContextCompat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.droid.dolphy.bluetooth.audio.AudioScannerScreen
import com.droid.dolphy.bluetooth.audio.BtAudioStressRunScreen
import com.droid.dolphy.bluetooth.audio.BtAudioStressScanScreen
import com.droid.dolphy.network.CameraNetworkResultsScreen
import com.droid.dolphy.network.CameraNetworkScanScreen
import com.droid.dolphy.network.LanScannerScreen
import com.droid.dolphy.network.LanToolsScreen
import com.droid.dolphy.network.MyCamScreen
import com.droid.dolphy.network.NetworkDiagnosticHubScreen
import com.droid.dolphy.network.LanCollapseScreen
import com.droid.dolphy.nfc.NfcViewModel
import com.droid.dolphy.nfc.NfcViewModelFactory
import com.droid.dolphy.nfc.ui.*
import com.droid.dolphy.plugin.ui.PluginHostScreen
import com.droid.dolphy.plugin.ui.PluginManagerScreen
import com.droid.dolphy.plugin.ui.PluginAboutScreen
import com.droid.dolphy.plugin.ui.PluginScreenExtensionHost
import com.droid.dolphy.plugin.ui.PluginSurfaceExtensionHost
import com.droid.dolphy.plugin.ui.PluginPreviewScreen
import com.droid.dolphy.plugin.ui.PluginSafeModeSheet
import com.droid.dolphy.plugin.PluginBleModeRegistry
import com.droid.dolphy.plugin.ui.PluginSettingsSections
import com.droid.dolphy.plugin.PluginManager
import com.droid.dolphy.plugin.PluginBluetoothHooks
import com.droid.dolphy.plugin.PluginRuntimeAccess
import com.droid.dolphy.printer.WifiPrintScreen
import com.droid.dolphy.qr.*
import com.droid.dolphy.tvcast.SmartTvCastScreen
import com.droid.dolphy.ui.theme.ExpressiveShapes
import com.droid.dolphy.ui.theme.buildAppTypography
import com.droid.dolphy.ui.theme.buildExpressiveTypography
import com.google.android.material.color.utilities.Hct
import com.google.android.material.color.utilities.MaterialDynamicColors
import com.google.android.material.color.utilities.SchemeTonalSpot
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.catalog.components.LiquidBottomTab
import com.kyant.backdrop.catalog.components.LiquidBottomTabs
import com.kyant.backdrop.catalog.components.LiquidButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import rikka.shizuku.Shizuku
import kotlin.random.Random

        }
    }

    private val spamViewModel: SpamViewModel by viewModels { SpamViewModelFactory(application) }
    private val dolphyViewModel: DolphyViewModel by viewModels { DolphyViewModelFactory(application) }
    private val nfcViewModel: NfcViewModel by viewModels { NfcViewModelFactory(application) }
    private val pendingNavRoute = mutableStateOf<String?>(null)
    private val pendingPluginUri = mutableStateOf<String?>(null)

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)


        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            val notifPrefs = getSharedPreferences("DolphyPrefs", MODE_PRIVATE)
            if (!notifPrefs.getBoolean("notif_permission_asked", false)) {
                notifPrefs.edit().putBoolean("notif_permission_asked", true).apply()
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        PluginRuntimeAccess.attach(this)
        PluginManager.dispatchEvent("activity_create", this)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.BLACK
        window.navigationBarColor = android.graphics.Color.BLACK
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }

        DolphyRepository.initializeNewUser(applicationContext)
        spamViewModel.maybeAutoEnablePerformanceMode()
        UsbIrManager.init(this)

        val openedPluginUri = pluginUriFromIntent(intent)
        nfcViewModel.handleNfcIntent(intent)
        pendingNavRoute.value = intent.getStringExtra(EXTRA_NAV_ROUTE)
        pendingPluginUri.value = openedPluginUri

        window.decorView.post {
            IrRepository.warmIndexInBackground(applicationContext)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val filter = IntentFilter().apply {
                addAction("android.intent.action.ACTION_CONFIGURATION_CHANGED")
            }
            ContextCompat.registerReceiver(this, systemThemeReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        }

        setContent {
            val quickStartup by spamViewModel.quickStartupEnabled.collectAsState()
            var showSplash by remember { mutableStateOf(!quickStartup) }
            val isDarkTheme by spamViewModel.isDarkTheme.collectAsState()
            val accentColor by spamViewModel.accentColor.collectAsState()
            val isAdaptiveColor by spamViewModel.isAdaptiveColor.collectAsState()
            val onboardingCompleted by spamViewModel.onboardingCompleted.collectAsState()
            val flipperFontEnabled by spamViewModel.flipperFontEnabled.collectAsState()
            val flipperFontScale by spamViewModel.flipperFontScale.collectAsState()
            val animatedBackgroundEnabled by spamViewModel.animatedBackgroundEnabled.collectAsState()
            val dynamicBackgroundEnabled by spamViewModel.dynamicBackgroundEnabled.collectAsState()
            val expressiveEnabled by spamViewModel.expressiveEnabled.collectAsState()
            val uiScale by spamViewModel.uiScale.collectAsState()
            val performanceModeEnabled by spamViewModel.performanceModeEnabled.collectAsState()
            val designStyle by spamViewModel.designStyle.collectAsState()
            val snowEnabled by spamViewModel.snowEnabled.collectAsState()

            DolphyTheme(
                darkTheme = isDarkTheme,
                accentColor = accentColor,
                isAdaptiveColor = isAdaptiveColor,
                useFlipperFont = flipperFontEnabled,
                flipperFontScale = flipperFontScale,
                uiScale = uiScale,
                animatedBackgroundEnabled = animatedBackgroundEnabled && !performanceModeEnabled,
                dynamicBackgroundEnabled = dynamicBackgroundEnabled && !performanceModeEnabled,
                snowEnabled = snowEnabled,
                expressiveEnabled = expressiveEnabled && !performanceModeEnabled,
                colorUiEnabled = designStyle == 1,
            ) {
                val backgroundColor = MaterialTheme.colorScheme.background

                SideEffect {
                    window.statusBarColor = backgroundColor.toArgb()
                    window.navigationBarColor = backgroundColor.toArgb()
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        window.isNavigationBarContrastEnforced = false
                    }
                    WindowInsetsControllerCompat(window, window.decorView).apply {
                        isAppearanceLightStatusBars = !isDarkTheme
                        isAppearanceLightNavigationBars = !isDarkTheme
                    }
                }

                if (showSplash) {
                    SplashScreen(
                        onSplashComplete = { showSplash = false }
                    )
                } else {
                    MainScreen(spamViewModel, dolphyViewModel, nfcViewModel, pendingNavRoute, pendingPluginUri)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        UsbIrManager.scanDevices()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        nfcViewModel.handleNfcIntent(intent)
        pendingNavRoute.value = intent.getStringExtra(EXTRA_NAV_ROUTE)
        pluginUriFromIntent(intent)?.let { pendingPluginUri.value = it }
    }

    private fun pluginUriFromIntent(intent: Intent): String? {
        if (intent.action != Intent.ACTION_VIEW) return null
        val uri = intent.data ?: return null
        val name = runCatching {
            contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val index = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (index >= 0 && cursor.moveToFirst()) cursor.getString(index) else null
            }
        }.getOrNull()
        val mime = intent.type ?: runCatching { contentResolver.getType(uri) }.getOrNull()
        val accepted = name?.endsWith(".dolphyplugin", true) == true ||
            uri.path?.endsWith(".dolphyplugin", true) == true ||
            mime.equals("application/x-dolphy-plugin", true)
        if (!accepted) return null
        runCatching {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return uri.toString()
    }


}

@Composable
fun MainScreen(
    spamViewModel: SpamViewModel,
    dolphyViewModel: DolphyViewModel,
    nfcViewModel: NfcViewModel,
    pendingNavRoute: MutableState<String?>,
    pendingPluginUri: MutableState<String?>,
) {
    val navController = rememberNavController()
    val expressiveEnabled by spamViewModel.expressiveEnabled.collectAsState()
    val lastSeenVersion by spamViewModel.lastSeenVersion.collectAsState()
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    var activePluginUri by rememberSaveable { mutableStateOf(pendingPluginUri.value) }

    LaunchedEffect(pendingPluginUri.value) {
        val uri = pendingPluginUri.value ?: return@LaunchedEffect
        activePluginUri = uri
        navController.navigate("plugin_preview") {
            launchSingleTop = true
        }
        pendingPluginUri.value = null
    }

    val currentVersion = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull()?.takeIf { !it.isNullOrBlank() } ?: "2.3"
    }


    if (lastSeenVersion != currentVersion) {
        if (currentVersion == "2.5") {
            PluginSystemWarningDialog(onConfirm = { spamViewModel.completeWelcomeDialog() })
        } else {
            WelcomeDialog(
                onDismiss = { spamViewModel.completeWelcomeDialog() },
                onSubscribe = {
                    runCatching { uriHandler.openUri("https://t.me/Dolphy_app_official") }
                },
                onSupport = {
                    runCatching { uriHandler.openUri("https://yoomoney.ru/fundraise/1GT6KC59M2D.260402") }
                }
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = "main_scaffold",
            enterTransition = { if (expressiveEnabled) expressiveEnterTransition() else cornerEnterTransition() },
            exitTransition = { if (expressiveEnabled) expressiveExitTransition() else cornerExitTransition() },
            popEnterTransition = { if (expressiveEnabled) expressivePopEnterTransition() else cornerPopEnterTransition() },
            popExitTransition = { if (expressiveEnabled) expressivePopExitTransition() else cornerPopExitTransition() }
        ) {
            composable("main_scaffold") { MainScaffold(spamViewModel, dolphyViewModel, nfcViewModel, navController, pendingNavRoute) }
            composable("accent_color") { AccentColorScreen(spamViewModel) { navController.popBackStack() } }
            composable("theme_mode") { ThemeModeScreen(spamViewModel) { navController.popBackStack() } }
            composable("plugin_preview") {
                PluginPreviewScreen(activePluginUri) { navController.popBackStack() }
            }
        }
        val safeModeNotice by PluginManager.safeModeNotice.collectAsState()
        if (safeModeNotice) PluginSafeModeSheet()
        com.droid.dolphy.plugin.ui.PluginDownloadPermissionHost()
        DolphyToastHost()
    }
}


@Composable
fun MainScaffold(
    spamViewModel: SpamViewModel,
    dolphyViewModel: DolphyViewModel,
    nfcViewModel: NfcViewModel,
    mainNavController: NavController,
    pendingNavRoute: MutableState<String?>
) {
    val screenNavController = rememberNavController()
    val context = LocalContext.current
    val isDarkTheme by spamViewModel.isDarkTheme.collectAsState()
    val accentColor = MaterialTheme.colorScheme.primary
    val animatedBackgroundEnabled by spamViewModel.animatedBackgroundEnabled.collectAsState()
    val performanceModeEnabled by spamViewModel.performanceModeEnabled.collectAsState()
    val snowIntensity by spamViewModel.snowIntensity.collectAsState()
    val expressiveEnabled by spamViewModel.expressiveEnabled.collectAsState()
    val liquidGlassEnabled = false
    val liquidGlassButtons = false
    val liquidGlassTopBars = false
    val liquidGlassNav = false
    val fabDestinationRoute by spamViewModel.fabDestinationRoute.collectAsState()
    val fabEnabled by spamViewModel.fabEnabled.collectAsState()
    val functionDestinations = functionDestinationSections().flatMap { it.second }
    val fabDestination = functionDestinations.firstOrNull { it.route == fabDestinationRoute }

    LaunchedEffect(nfcViewModel) {
        nfcViewModel.openResultEvents.collect { id ->
            screenNavController.navigate("other/nfc_result/$id") {
                launchSingleTop = true
            }
        }
    }

    LaunchedEffect(pendingNavRoute.value) {
        val route = pendingNavRoute.value ?: return@LaunchedEffect
        screenNavController.navigate(route) {
            launchSingleTop = true
        }
        pendingNavRoute.value = null
    }

    val navBackStackEntry by screenNavController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val currentRoute = currentDestination?.route.orEmpty()
    val visibleRoute = currentRoute.ifEmpty { "bluetooth" }
    val sectionTopBarScrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val appStyleMode by spamViewModel.appStyleMode.collectAsState()

    LaunchedEffect(visibleRoute) {
        sectionTopBarScrollBehavior.state.heightOffset = 0f
        sectionTopBarScrollBehavior.state.contentOffset = 0f
        PluginManager.dispatchEvent("navigation", visibleRoute)
    }

    val bluetoothSelected = visibleRoute == "bluetooth"
    val settingsSelected = isSettingsSectionRoute(visibleRoute)
    val otherSelected = isOtherSectionRoute(visibleRoute)
    val usesCollapsingTopBar = visibleRoute !in setOf(
        "bluetooth",
        "settings",
        "other",
        "plugin_manager",
        "other/plugin_manager",
        "plugin_security",
        "other/plugin_security",
        "plugin_about",
        "other/plugin_about",
        "customize_animations",
    ) && !visibleRoute.startsWith("plugin_")

    fun navigateToSectionRoot(route: String) {
        if (currentRoute == route) return
        vibrate(context)
        screenNavController.navigate(route) {
            popUpTo(screenNavController.graph.startDestinationId) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val contentBackdrop = rememberLayerBackdrop()
    val colorUiEnabled = LocalColorUiEnabled.current
    val dynamicBackgroundEnabled = LocalDynamicBackgroundEnabled.current
    val snowEnabled = LocalSnowEnabled.current
    val colorUiBackdrop = rememberCouiLayerBackdrop()
    var showNewYearFireworks by remember { mutableStateOf(false) }

    LaunchedEffect(context) {
        NewYearCelebration.scheduleNextMidnightAlarm(context)
        NewYearCelebration.shouldPlayOnOpen(context)?.let { year ->
            NewYearCelebration.markFireworksPlayed(context, year)
            NewYearCelebration.showNewYearNotificationIfNeeded(context, year)
            showNewYearFireworks = true
        }
    }

    LaunchedEffect(context) {
        NewYearCelebration.liveTriggers.collect { year ->
            NewYearCelebration.markFireworksPlayed(context, year)
            NewYearCelebration.showNewYearNotificationIfNeeded(context, year)
            showNewYearFireworks = true
        }
    }

    LaunchedEffect(context) {
        while (true) {
            val now = System.currentTimeMillis()
            val target = NewYearCelebration.nextJanFirstMidnightMillis(now)
            val remaining = (target - now).coerceAtLeast(1L)
            if (remaining > 600_000L) {
                kotlinx.coroutines.delay(600_000L)
            } else {
                kotlinx.coroutines.delay(remaining + 50L)
                val firedNow = System.currentTimeMillis()
                if (firedNow >= target || NewYearCelebration.isJanFirstToday(firedNow)) {
                    val year = NewYearCelebration.currentYear(firedNow)
                    NewYearCelebration.markFireworksPlayed(context, year)
                    NewYearCelebration.showNewYearNotificationIfNeeded(context, year)
                    NewYearCelebration.scheduleNextMidnightAlarm(context)
                    showNewYearFireworks = true
                }
            }
        }
    }
    var bottomBarHeight by remember { mutableIntStateOf(0) }
    val scaffoldDensity = LocalDensity.current
    val keyboardVisible = WindowInsets.ime.getBottom(scaffoldDensity) > 0
    val showBottomBar = appStyleMode != 1 && !keyboardVisible
    val bottomBarSpace = with(scaffoldDensity) { bottomBarHeight.toDp() }

    val controlsBackdrop = remember(liquidGlassEnabled) {
        if (liquidGlassEnabled) com.kyant.backdrop.backdrops.emptyBackdrop() else null
    }

    CompositionLocalProvider(
        LocalLiquidGlassEnabled provides liquidGlassEnabled,
        LocalLiquidGlassButtons provides liquidGlassButtons,
        LocalLiquidGlassTopBars provides liquidGlassTopBars,
        LocalLiquidGlassNav provides liquidGlassNav,
        LocalLiquidGlassBackdrop provides controlsBackdrop,
        LocalLiquidGlassContentBackdrop provides null,
        LocalSectionTopBarScrollBehavior provides null,
        LocalColorUiBackdrop provides if (colorUiEnabled) colorUiBackdrop else null,
    ) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .then(if (colorUiEnabled) Modifier.couiLayerBackdrop(colorUiBackdrop) else Modifier)
        ) {
        if (dynamicBackgroundEnabled) {
            DynamicAccentBackground(
                accentColor = accentColor,
                modifier = Modifier.matchParentSize(),
            )
        }
        if (animatedBackgroundEnabled && !performanceModeEnabled) {
            MatrixIconField(
                modifier = Modifier
                    .matchParentSize()
                    .alpha(0.48f),
                accentColor = accentColor,
                glyphCount = 110,
                columns = 13,
                minSizeDp = 8,
                sizeVarianceDp = 8,
                minAlpha = 0.18f,
                alphaVariance = 0.38f
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.70f))
            )
        }
        val density = LocalDensity.current
        val bottomBlurHeight = with(density) { (bottomBarSpace + 40.dp).toPx() }

        NavHost(
            navController = screenNavController,
            startDestination = if (appStyleMode == 1) "other" else "bluetooth",
            modifier = Modifier.fillMaxSize()
                .then(
                    if (showBottomBar && !performanceModeEnabled && !colorUiEnabled)
                        Modifier.progressiveBlur(
                            blurRadius = 40f,
                            height = bottomBlurHeight,
                            direction = BlurDirection.BOTTOM,
                        )
                    else Modifier
                )
                .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                .imePadding(),
            enterTransition = {
                rootSectionEnterTransition(
                    initialRoute = initialState.destination.route.orEmpty(),
                    targetRoute = targetState.destination.route.orEmpty()
                ) ?: if (expressiveEnabled) expressiveEnterTransition() else cornerEnterTransition()
            },
            exitTransition = {
                rootSectionExitTransition(
                    initialRoute = initialState.destination.route.orEmpty(),
                    targetRoute = targetState.destination.route.orEmpty()
                ) ?: if (expressiveEnabled) expressiveExitTransition() else cornerExitTransition()
            },
            popEnterTransition = {
                rootSectionEnterTransition(
                    initialRoute = initialState.destination.route.orEmpty(),
                    targetRoute = targetState.destination.route.orEmpty()
                ) ?: if (expressiveEnabled) expressivePopEnterTransition() else cornerPopEnterTransition()
            },
            popExitTransition = {
                rootSectionExitTransition(
                    initialRoute = initialState.destination.route.orEmpty(),
                    targetRoute = targetState.destination.route.orEmpty()
                ) ?: if (expressiveEnabled) expressivePopExitTransition() else cornerPopExitTransition()
            }
        ) {
            composable(
                "bluetooth"
            ) {
                BluetoothContainerScreen(spamViewModel, screenNavController)
            }
            composable(
                "settings"
            ) { SettingsScreen(spamViewModel, dolphyViewModel, screenNavController) }
            composable(
                "other"
            ) { OtherScreen(screenNavController, spamViewModel) }

            composable("bluetooth_whisperpair") {
                com.droid.dolphy.bluetooth.whisperpair.WhisperPairBluetoothScreen(
                    navController = screenNavController
                )
            }
            composable("other/bluetooth_whisperpair") {
                com.droid.dolphy.bluetooth.whisperpair.WhisperPairBluetoothScreen(
                    navController = screenNavController
                )
            }
            composable("customize_animations") {
                CustomizeAnimationsScreen(onBack = { screenNavController.popBackStack() })
            }

            composable("network_diagnostic_hub") { NetworkDiagnosticHubScreen(screenNavController) }
            composable("other/network_diagnostic_hub") { NetworkDiagnosticHubScreen(screenNavController) }
            composable("lan_scanner") { LanToolsScreen(screenNavController) }
            composable("other/lan_scanner") { LanToolsScreen(screenNavController) }
            composable("lan_scanner_run") { LanScannerScreen(screenNavController) }
            composable("other/lan_scanner_run") { LanScannerScreen(screenNavController) }
            composable("lan_camera_scan") { CameraNetworkScanScreen(screenNavController) }
            composable("other/lan_camera_scan") { CameraNetworkScanScreen(screenNavController) }
            composable("lan_camera_results") { CameraNetworkResultsScreen(screenNavController) }
            composable("other/lan_camera_results") { CameraNetworkResultsScreen(screenNavController) }
            composable("my_cam") { MyCamScreen(screenNavController) }
            composable("other/my_cam") { MyCamScreen(screenNavController) }
            composable("wifi_print") { WifiPrintScreen(screenNavController) }
            composable("other/wifi_print") { WifiPrintScreen(screenNavController) }
            composable("smarttv_cast") { SmartTvCastScreen(screenNavController) }
            composable("other/smarttv_cast") { SmartTvCastScreen(screenNavController) }

            composable("nfc_tools") { NfcToolsScreen(screenNavController) }
            composable("other/nfc_tools") { NfcToolsScreen(screenNavController) }
            composable("nfc_erase") { NfcEraseScreen(screenNavController, nfcViewModel) }
            composable("other/nfc_erase") { NfcEraseScreen(screenNavController, nfcViewModel) }
            composable("nfc_write_menu") { NfcWriteMenuScreen(screenNavController, nfcViewModel) }
            composable("other/nfc_write_menu") { NfcWriteMenuScreen(screenNavController, nfcViewModel) }
            composable("nfc_write_contact") { NfcWriteContactScreen(screenNavController, nfcViewModel) }
            composable("other/nfc_write_contact") { NfcWriteContactScreen(screenNavController, nfcViewModel) }
            composable("nfc_write_wait") { NfcWriteWaitScreen(screenNavController, nfcViewModel) }
            composable("other/nfc_write_wait") { NfcWriteWaitScreen(screenNavController, nfcViewModel) }
            composable(
                route = "nfc_write_form/{kind}",
                arguments = listOf(navArgument("kind") { type = NavType.StringType }),
            ) { backStackEntry ->
                val kind = backStackEntry.arguments?.getString("kind") ?: return@composable
                NfcWriteFormScreen(kind, screenNavController, nfcViewModel)
            }
            composable(
                route = "other/nfc_write_form/{kind}",
                arguments = listOf(navArgument("kind") { type = NavType.StringType }),
            ) { backStackEntry ->
                val kind = backStackEntry.arguments?.getString("kind") ?: return@composable
                NfcWriteFormScreen(kind, screenNavController, nfcViewModel)
            }
            composable("nfc_wait") { NfcWaitScreen(screenNavController, nfcViewModel) }
            composable("other/nfc_wait") { NfcWaitScreen(screenNavController, nfcViewModel) }
            composable("nfc_history") { NfcHistoryScreen(screenNavController, nfcViewModel) }
            composable("other/nfc_history") { NfcHistoryScreen(screenNavController, nfcViewModel) }
            composable("nfc_emulator_list") { NfcTagEmulationListScreen(screenNavController) }
            composable("other/nfc_emulator_list") { NfcTagEmulationListScreen(screenNavController) }
            composable("nfc_emulator_run/{id}") { backStackEntry ->
                val id = backStackEntry.arguments?.getString("id")?.toLongOrNull() ?: return@composable
                NfcTagEmulationRunScreen(screenNavController, id)
            }
            composable("other/nfc_emulator_run/{id}") { backStackEntry ->
                val id = backStackEntry.arguments?.getString("id")?.toLongOrNull() ?: return@composable
                NfcTagEmulationRunScreen(screenNavController, id)
            }
            composable("nfc_uid_emulator") { NfcUidEmulatorScreen(screenNavController) }
            composable("other/nfc_uid_emulator") { NfcUidEmulatorScreen(screenNavController) }
            composable("nfc_result/{id}") { backStackEntry ->
                val id = backStackEntry.arguments?.getString("id")?.toLongOrNull() ?: return@composable
                NfcResultScreen(screenNavController, nfcViewModel, id)
            }
            composable("other/nfc_result/{id}") { backStackEntry ->
                val id = backStackEntry.arguments?.getString("id")?.toLongOrNull() ?: return@composable
                NfcResultScreen(screenNavController, nfcViewModel, id)
            }
            composable("nfc_audio_spoofer") {
                val accentColor = MaterialTheme.colorScheme.primary
                NfcAudioSpooferScreen(screenNavController, accentColor = accentColor)
            }
            composable("other/nfc_audio_spoofer") {
                val accentColor = MaterialTheme.colorScheme.primary
                NfcAudioSpooferScreen(screenNavController, accentColor = accentColor)
            }
            composable("nfc_trolls") {
                com.droid.dolphy.nfc.ui.NfcTrollsScreen(screenNavController)
            }
            composable("other/nfc_trolls") {
                com.droid.dolphy.nfc.ui.NfcTrollsScreen(screenNavController)
            }

            composable("other/dolphy_chat") {
                com.droid.dolphy.chat.GlobalChatScreen(screenNavController)
            }
            composable("other/dolphy_chat_global") {
                com.droid.dolphy.chat.GlobalChatScreen(screenNavController)
            }
            composable("ir_tv_home") { IRTvHome(screenNavController) }
            composable("other/ir_tv_home") { IRTvHome(screenNavController) }
            composable("ir_flipper_home") { IRFlipperHome(screenNavController) }
            composable("other/ir_flipper_home") { IRFlipperHome(screenNavController) }
            composable("ir_favorites") { IrFavoritesScreen(screenNavController) }
            composable("other/ir_favorites") { IrFavoritesScreen(screenNavController) }
            composable("user_ir_remotes") { UserIrRemotesScreen(screenNavController) }
            composable("other/user_ir_remotes") { UserIrRemotesScreen(screenNavController) }
            composable("user_ir_remote/{remoteId}") { backStackEntry ->
                val remoteId = backStackEntry.arguments?.getString("remoteId") ?: ""
                UserIrRemoteScreen(screenNavController, remoteId)
            }
            composable("other/user_ir_remote/{remoteId}") { backStackEntry ->
                val remoteId = backStackEntry.arguments?.getString("remoteId") ?: ""
                UserIrRemoteScreen(screenNavController, remoteId)
            }
            composable("universal_remotes_home") { UniversalRemotesHomeScreen(screenNavController) }
            composable("other/universal_remotes_home") { UniversalRemotesHomeScreen(screenNavController) }
            composable("universal_remote/{categoryId}") { backStackEntry ->
                val categoryId = backStackEntry.arguments?.getString("categoryId") ?: ""
                UniversalRemoteCategoryScreen(screenNavController, categoryId)
            }
            composable("other/universal_remote/{categoryId}") { backStackEntry ->
                val categoryId = backStackEntry.arguments?.getString("categoryId") ?: ""
                UniversalRemoteCategoryScreen(screenNavController, categoryId)
            }

            composable("tv_brand/{brandEnc}") { backStackEntry ->
                val brand = backStackEntry.arguments?.getString("brandEnc") ?: ""
                TVBrandScreen(screenNavController, brand)
            }
            composable("other/tv_brand/{brandEnc}") { backStackEntry ->
                val brand = backStackEntry.arguments?.getString("brandEnc") ?: ""
                TVBrandScreen(screenNavController, brand)
            }
            composable("tv_remote/{brandEnc}/{remoteEnc}") { backStackEntry ->
                val brand = backStackEntry.arguments?.getString("brandEnc") ?: ""
                val remote = backStackEntry.arguments?.getString("remoteEnc") ?: ""
                TVRemoteScreen(screenNavController, brand, remote)
            }
            composable("other/tv_remote/{brandEnc}/{remoteEnc}") { backStackEntry ->
                val brand = backStackEntry.arguments?.getString("brandEnc") ?: ""
                val remote = backStackEntry.arguments?.getString("remoteEnc") ?: ""
                TVRemoteScreen(screenNavController, brand, remote)
            }

            composable("flipper_cat/{catEnc}") { backStackEntry ->
                val cat = backStackEntry.arguments?.getString("catEnc") ?: ""
                FlipperCategoryScreen(screenNavController, cat)
            }
            composable("other/flipper_cat/{catEnc}") { backStackEntry ->
                val cat = backStackEntry.arguments?.getString("catEnc") ?: ""
                FlipperCategoryScreen(screenNavController, cat)
            }
            composable("flipper_brand/{catEnc}/{brandEnc}") { backStackEntry ->
                val cat = backStackEntry.arguments?.getString("catEnc") ?: ""
                val brand = backStackEntry.arguments?.getString("brandEnc") ?: ""
                FlipperBrandScreen(screenNavController, cat, brand)
            }
            composable("other/flipper_brand/{catEnc}/{brandEnc}") { backStackEntry ->
                val cat = backStackEntry.arguments?.getString("catEnc") ?: ""
                val brand = backStackEntry.arguments?.getString("brandEnc") ?: ""
                FlipperBrandScreen(screenNavController, cat, brand)
            }
            composable("flipper_remote/{catEnc}/{brandEnc}/{remoteEnc}") { backStackEntry ->
                val cat = backStackEntry.arguments?.getString("catEnc") ?: ""
                val brand = backStackEntry.arguments?.getString("brandEnc") ?: ""
                val remote = backStackEntry.arguments?.getString("remoteEnc") ?: ""
                FlipperRemoteScreen(screenNavController, cat, brand, remote)
            }
            composable("other/flipper_remote/{catEnc}/{brandEnc}/{remoteEnc}") { backStackEntry ->
                val cat = backStackEntry.arguments?.getString("catEnc") ?: ""
                val brand = backStackEntry.arguments?.getString("brandEnc") ?: ""
                val remote = backStackEntry.arguments?.getString("remoteEnc") ?: ""
                FlipperRemoteScreen(screenNavController, cat, brand, remote)
            }


            composable("qr_tools") { QrToolsScreen(screenNavController) }
            composable("other/qr_tools") { QrToolsScreen(screenNavController) }
            composable("qr_generator_main") { QrGeneratorMainScreen(screenNavController) }
            composable("other/qr_generator_main") { QrGeneratorMainScreen(screenNavController) }
            composable("qr_audio_spoofer") { QrAudioSpooferScreen(screenNavController) }
            composable("other/qr_audio_spoofer") { QrAudioSpooferScreen(screenNavController) }
            composable("qr_detail/{qrId}") { backStackEntry ->
                val qrId = backStackEntry.arguments?.getString("qrId") ?: ""
                QrDetailScreen(qrId, screenNavController)
            }
            composable("other/qr_detail/{qrId}") { backStackEntry ->
                val qrId = backStackEntry.arguments?.getString("qrId") ?: ""
                QrDetailScreen(qrId, screenNavController)
            }
            composable("audio_scanner") { AudioScannerScreen(screenNavController) }
            composable("other/audio_scanner") { AudioScannerScreen(screenNavController) }
            composable("other/scooter_hack") {
                com.droid.dolphy.scooter.ScooterHackScreen(screenNavController)
            }
            composable("nrf_scanner") {
                val context = LocalContext.current
                com.droid.dolphy.nrf.NrfScannerScreen(context, screenNavController)
            }
            composable("other/nrf_scanner") {
                val context = LocalContext.current
                com.droid.dolphy.nrf.NrfScannerScreen(context, screenNavController)
            }
            composable("bt_audio_stress_scan") { BtAudioStressScanScreen(screenNavController) }
            composable("other/bt_audio_stress_scan") { BtAudioStressScanScreen(screenNavController) }
            composable(
                "bt_audio_stress_run/{name}/{address}/{rssi}",
                arguments = listOf(
                    navArgument("name") { type = NavType.StringType },
                    navArgument("address") { type = NavType.StringType },
                    navArgument("rssi") { type = NavType.IntType }
                )
            ) { backStackEntry ->
                BtAudioStressRunScreen(
                    navController = screenNavController,
                    deviceName = backStackEntry.arguments?.getString("name") ?: "",
                    deviceAddress = backStackEntry.arguments?.getString("address") ?: "",
                    initialRssi = backStackEntry.arguments?.getInt("rssi") ?: 0
                )
            }
            composable(
                "other/bt_audio_stress_run/{name}/{address}/{rssi}",
                arguments = listOf(
                    navArgument("name") { type = NavType.StringType },
                    navArgument("address") { type = NavType.StringType },
                    navArgument("rssi") { type = NavType.IntType }
                )
            ) { backStackEntry ->
                BtAudioStressRunScreen(
                    navController = screenNavController,
                    deviceName = backStackEntry.arguments?.getString("name") ?: "",
                    deviceAddress = backStackEntry.arguments?.getString("address") ?: "",
                    initialRssi = backStackEntry.arguments?.getInt("rssi") ?: 0
                )
            }

            composable(
                route = "plugin/{pluginId}/{screenId}",
                arguments = listOf(
                    navArgument("pluginId") { type = NavType.StringType },
                    navArgument("screenId") { type = NavType.StringType }
                )
            ) { backStackEntry ->
                val pluginId = backStackEntry.arguments?.getString("pluginId") ?: "unknown"
                val screenId = backStackEntry.arguments?.getString("screenId") ?: "main"
                PluginHostScreen(
                    pluginId = pluginId,
                    screenId = screenId,
                    navController = screenNavController
                )
            }

            composable("plugin_manager") {
                PluginManagerScreen(navController = screenNavController)
            }

            composable("plugin_store") {
                com.droid.dolphy.plugin.store.PluginStoreScreen(navController = screenNavController)
            }

            composable("plugin_store_detail") {
                com.droid.dolphy.plugin.store.PluginStoreDetailScreen(navController = screenNavController)
            }

            composable("plugin_security") {
                com.droid.dolphy.plugin.ui.PluginSecurityScreen(navController = screenNavController)
            }

            composable("plugin_about") {
                PluginAboutScreen(navController = screenNavController)
            }

            composable("plugin_install_helper") {
                PluginManagerScreen(navController = screenNavController)
            }
            composable("plugin_file_preview") {
                val pluginPreviewUri = screenNavController.previousBackStackEntry
                    ?.savedStateHandle
                    ?.get<String>("plugin_preview_uri")
                PluginPreviewScreen(pluginPreviewUri) {
                    screenNavController.popBackStack()
                }
            }
        }
        PluginScreenExtensionHost(visibleRoute, screenNavController)
        }





        if (snowEnabled) {
            AccentSnowOverlay(
                accentColor = accentColor,
                modifier = Modifier.matchParentSize(),
                intensity = snowIntensity,
            )
        }

        AnimatedVisibility(
            visible = showBottomBar,
            enter = slideInVertically(
                animationSpec = spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMediumLow),
                initialOffsetY = { it },
            ) + fadeIn(animationSpec = tween(220)),
            exit = slideOutVertically(
                animationSpec = spring(dampingRatio = 1f, stiffness = Spring.StiffnessMedium),
                targetOffsetY = { it },
            ) + fadeOut(animationSpec = tween(150)),
            modifier = Modifier.align(Alignment.BottomCenter)
                .onSizeChanged { bottomBarHeight = it.height }
        ) {
            PluginSurfaceExtensionHost("bottom_bar", screenNavController) {
                if (colorUiEnabled) {
                    ColorUiFloatingBottomBar(
                        bluetoothSelected = bluetoothSelected,
                        modulesSelected = otherSelected,
                        settingsSelected = settingsSelected,
                        onBluetoothClick = { navigateToSectionRoot("bluetooth") },
                        onModulesClick = { navigateToSectionRoot("other") },
                        onSettingsClick = { navigateToSectionRoot("settings") },
                        fabIcon = fabDestination?.icon ?: Icons.Default.Extension,
                        fabTitle = fabDestination?.title ?: stringResource(R.string.nav_modules),
                        onFabClick = {
                            if (fabDestination == null) {
                                navigateToSectionRoot("other")
                            } else {
                                openFunctionDestination(fabDestination, screenNavController, context)
                            }
                        },
                        fabEnabled = fabEnabled,
                        backdrop = colorUiBackdrop,
                    )
                } else {
                    DolphyUnifiedBottomBar(
                        bluetoothSelected = bluetoothSelected,
                        modulesSelected = otherSelected,
                        settingsSelected = settingsSelected,
                        onBluetoothClick = { navigateToSectionRoot("bluetooth") },
                        onModulesClick = { navigateToSectionRoot("other") },
                        onSettingsClick = { navigateToSectionRoot("settings") },
                        fabIcon = fabDestination?.icon ?: Icons.Default.Extension,
                        fabTitle = fabDestination?.title ?: stringResource(R.string.nav_modules),
                        onFabClick = {
                            if (fabDestination == null) {
                                navigateToSectionRoot("other")
                            } else {
                                openFunctionDestination(fabDestination, screenNavController, context)
                            }
                        },
                        fabEnabled = fabEnabled,
                    )
                }
            }
        }

        val showUsbPopup by UsbIrManager.showPopup.collectAsState()
        val isUsbConnected by UsbIrManager.isConnected.collectAsState()
        val usbDongleName by UsbIrManager.connectedDeviceName.collectAsState()

        if (showUsbPopup && isUsbConnected) {
            UsbIrConnectedBottomSheet(
                deviceName = usbDongleName,
                onDismiss = { dontShowAgain ->
                    UsbIrManager.dismissPopup(dontShowAgain)
                }
            )
        }

        if (showNewYearFireworks) {
            NewYearFireworksOverlay(
                visible = showNewYearFireworks,
                accentColor = accentColor,
                onFinished = { showNewYearFireworks = false },
                modifier = Modifier.matchParentSize(),
            )
        }
    }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UsbIrConnectedBottomSheet(
    deviceName: String?,
    onDismiss: (dontShowAgain: Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var dontShowAgain by remember { mutableStateOf(false) }
    val accentColor = MaterialTheme.colorScheme.primary

    ModalBottomSheet(
        onDismissRequest = { onDismiss(dontShowAgain) },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(top = 8.dp, bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = accentColor.copy(alpha = 0.15f),
                modifier = Modifier.size(68.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Usb,
                        contentDescription = "USB",
                        tint = accentColor,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }

            Text(
                text = stringResource(R.string.usb_ir_connected_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )

            Text(
                text = deviceName ?: stringResource(R.string.usb_ir_connected_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { dontShowAgain = !dontShowAgain }
                    .padding(vertical = 4.dp, horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DolphyCheckbox(
                    checked = dontShowAgain,
                    onCheckedChange = { dontShowAgain = it },
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.dont_show_again),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            DolphyButton(
                onClick = { onDismiss(dontShowAgain) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(
                    text = "OK",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

private data class DolphyNavigationItem(
    val title: String,
    val icon: ImageVector,
    val selected: Boolean,
    val onClick: () -> Unit,
)

@Composable
private fun DolphyUnifiedBottomBar(
    bluetoothSelected: Boolean,
    modulesSelected: Boolean,
    settingsSelected: Boolean,
    onBluetoothClick: () -> Unit,
    onModulesClick: () -> Unit,
    onSettingsClick: () -> Unit,
    fabIcon: ImageVector,
    fabTitle: String,
    onFabClick: () -> Unit,
    fabEnabled: Boolean = true,
) {
    val items = listOf(
        DolphyNavigationItem(stringResource(R.string.nav_bluetooth), Icons.Default.Bluetooth, bluetoothSelected, onBluetoothClick),
        DolphyNavigationItem(stringResource(R.string.nav_modules), Icons.Default.Extension, modulesSelected, onModulesClick),
        DolphyNavigationItem(stringResource(R.string.nav_settings), Icons.Default.Settings, settingsSelected, onSettingsClick),
    )
    val selectedIndex = items.indexOfFirst { it.selected }.takeIf { it >= 0 } ?: 0

    var itemLefts by remember { mutableStateOf(listOf(0f, 0f, 0f)) }
    var itemWidths by remember { mutableStateOf(listOf(0f, 0f, 0f)) }
    val allMeasured = itemWidths.all { it > 0f }

    fun itemCenterX(i: Int): Float = itemLefts[i] + itemWidths[i] / 2f

    val pillCenterPx by animateFloatAsState(
        targetValue = itemCenterX(selectedIndex),
        animationSpec = if (allMeasured) spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow) else snap(),
        label = "nav_pill_center",
    )
    val pillWidthPx by animateFloatAsState(
        targetValue = itemWidths[selectedIndex],
        animationSpec = if (allMeasured) spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow) else snap(),
        label = "nav_pill_width",
    )
    val coveredIndex = if (allMeasured) {
        items.indices.minByOrNull { abs(itemCenterX(it) - pillCenterPx) }
    } else {
        null
    }

    val pillColor = MaterialTheme.colorScheme.primaryFixed
    val onPillColor = MaterialTheme.colorScheme.onPrimaryFixed
    val offPillColor = MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 16.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val contentRow: @Composable () -> Unit = {
            Row(
                modifier = Modifier
                    .drawBehind {
                        if (allMeasured && pillWidthPx > 0f) {
                            drawRoundRect(
                                color = pillColor,
                                topLeft = Offset(pillCenterPx - pillWidthPx / 2f, 0f),
                                size = Size(pillWidthPx, size.height),
                                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                            )
                        }
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                items.forEachIndexed { index, item ->
                    val tint by animateColorAsState(
                        targetValue = if (index == coveredIndex) onPillColor else offPillColor,
                        animationSpec = spring(dampingRatio = 1f, stiffness = 500f),
                        label = "bottom_bar_tint_$index",
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,

                            ) {
                                item.onClick()
                            }
                            .onGloballyPositioned { coords ->
                                itemLefts = itemLefts.toMutableList().also { it[index] = coords.positionInParent().x }
                                itemWidths = itemWidths.toMutableList().also { it[index] = coords.size.width.toFloat() }
                            }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.title,
                            tint = tint,
                        )
                        AnimatedVisibility(
                            visible = index == selectedIndex,
                            enter = fadeIn(tween(180)) + expandHorizontally(
                                animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
                                expandFrom = Alignment.Start,
                            ),
                            exit = fadeOut(tween(120)) + shrinkHorizontally(
                                animationSpec = spring(dampingRatio = 1f, stiffness = Spring.StiffnessMedium),
                                shrinkTowards = Alignment.Start,
                            ),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Spacer(Modifier.size(8.dp))
                                Text(
                                    text = item.title,
                                    color = tint,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (fabEnabled) {
            HorizontalFloatingToolbar(
                expanded = true,
                floatingActionButton = {
                    FloatingToolbarDefaults.VibrantFloatingActionButton(
                        onClick = onFabClick,
                        containerColor = MaterialTheme.colorScheme.primaryFixed,
                        contentColor = MaterialTheme.colorScheme.onPrimaryFixed,
                    ) {
                        Icon(
                            imageVector = fabIcon,
                            contentDescription = fabTitle,
                        )
                    }
                },
                modifier = Modifier.widthIn(max = 480.dp),
                colors = FloatingToolbarDefaults.standardFloatingToolbarColors(
                    toolbarContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
                content = { contentRow() }
            )
        } else {
            HorizontalFloatingToolbar(
                expanded = true,
                modifier = Modifier.widthIn(max = 480.dp),
                colors = FloatingToolbarDefaults.standardFloatingToolbarColors(
                    toolbarContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
                content = { contentRow() }
            )
        }
    }
}


@Composable
private fun LiquidGlassBottomNavigation(
    backdrop: Backdrop,
    bluetoothSelected: Boolean,
    otherSelected: Boolean,
    settingsSelected: Boolean,
    onBluetoothClick: () -> Unit,
    onOtherClick: () -> Unit,
    onSettingsClick: () -> Unit,
) {
    val selectedTabIndex = when {
        bluetoothSelected -> 0
        otherSelected -> 1
        settingsSelected -> 2
        else -> 0
    }
    val iconTint = MaterialTheme.colorScheme.primary

    LiquidBottomTabs(
        selectedTabIndex = { selectedTabIndex },
        onTabSelected = { index ->
            when (index) {
                0 -> onBluetoothClick()
                1 -> onOtherClick()
                2 -> onSettingsClick()
            }
        },
        backdrop = backdrop,
        tabsCount = 3,
        barHeight = 64.dp,
        modifier = Modifier
            .navigationBarsPadding()
            .padding(horizontal = 48.dp, vertical = 12.dp)
            .fillMaxWidth(),
    ) {
        LiquidBottomTab(onClick = onBluetoothClick) {
            Icon(
                imageVector = Icons.Default.Bluetooth,
                contentDescription = "Bluetooth",
                tint = iconTint,
                modifier = Modifier.size(26.dp),
            )
        }
        LiquidBottomTab(onClick = onOtherClick) {
            Icon(
                imageVector = Icons.Default.Extension,
                contentDescription = "Other",
                tint = iconTint,
                modifier = Modifier.size(26.dp),
            )
        }
        LiquidBottomTab(onClick = onSettingsClick) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = "Settings",
                tint = iconTint,
                modifier = Modifier.size(26.dp),
            )
        }
    }
}

private fun rootSectionIndex(route: String): Int? {
    return when {
        route == "bluetooth" -> 0
        isOtherSectionRoute(route) -> 1
        isSettingsSectionRoute(route) -> 2
        else -> null
    }
}

private fun isSettingsSectionRoute(route: String): Boolean {

    if (route == "plugin_manager" || route == "plugin_security" ||
        route == "plugin_about" ||
        route == "plugin_install_helper" ||
        route == "plugin_store" ||
        route == "plugin_store_detail" ||
        route == "customize_animations"
    ) {
        return true
    }

    if (route.startsWith("plugin/")) return false
    return route == "settings" || route.startsWith("settings/")
}


private val OTHER_ROUTE_PREFIXES = setOf(
    "nfc_tools",
    "nfc_erase",
    "nfc_write_menu",
    "nfc_write_contact",
    "nfc_write_wait",
    "nfc_write_form/",
    "nfc_wait",
    "nfc_history",
    "nfc_emulator_list",
    "nfc_emulator_run/",
    "nfc_uid_emulator",
    "nfc_result/",
    "nfc_trolls",
    "audio_scanner",
    "bt_audio_stress_scan",
    "bt_audio_stress_run",
    "network_diagnostic_hub",
    "bluetooth_whisperpair",
    "qr_tools",
    "qr_audio_spoofer",
    "ir_tv_home",
    "ir_flipper_home",
    "ir_favorites",
    "user_ir_remotes",
    "user_ir_remote/",
    "universal_remotes_home",
    "universal_remote/",
    "tv_brand/",
    "tv_remote/",
    "flipper_cat/",
    "flipper_brand/",
    "flipper_remote/"
)

private fun isOtherSectionRoute(route: String): Boolean {
    if (route == "other" || route.startsWith("other/")) return true
    if (route.startsWith("plugin/")) return true
    if (route == "plugin_manager" || route == "plugin_security" || route == "plugin_about" || route == "plugin_install_helper" || route == "plugin_store" || route == "plugin_store_detail") {
        return false
    }
    return OTHER_ROUTE_PREFIXES.any { prefix ->
        route == prefix.removeSuffix("/") || route.startsWith(prefix)
    }
}

private fun rootSectionEnterTransition(
    initialRoute: String,
    targetRoute: String
): EnterTransition? {
    val initialIndex = rootSectionIndex(initialRoute) ?: return null
    val targetIndex = rootSectionIndex(targetRoute) ?: return null
    if (initialIndex == targetIndex) return null

    return fadeIn(animationSpec = tween(durationMillis = 180, easing = LinearOutSlowInEasing)) +
        slideInHorizontally(
            animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
            initialOffsetX = { fullWidth ->
                val dir = if (targetIndex > initialIndex) 1 else -1
                dir * (fullWidth / 10)
            }
        )
}

private fun rootSectionExitTransition(
    initialRoute: String,
    targetRoute: String
): ExitTransition? {
    val initialIndex = rootSectionIndex(initialRoute) ?: return null
    val targetIndex = rootSectionIndex(targetRoute) ?: return null
    if (initialIndex == targetIndex) return null

    return fadeOut(animationSpec = tween(durationMillis = 130, easing = FastOutLinearInEasing))
}

private fun cornerEnterTransition(): EnterTransition {
    return slideInHorizontally(
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        initialOffsetX = { it }
    ) + fadeIn(animationSpec = tween(durationMillis = 180))
}

private fun cornerExitTransition(): ExitTransition {
    return slideOutHorizontally(
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        targetOffsetX = { -it }
    ) + fadeOut(animationSpec = tween(durationMillis = 120))
}

private fun cornerPopEnterTransition(): EnterTransition {
    return slideInHorizontally(
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        initialOffsetX = { -it }
    ) + fadeIn(animationSpec = tween(durationMillis = 160))
}

private fun cornerPopExitTransition(): ExitTransition {
    return slideOutHorizontally(
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        targetOffsetX = { it }
    ) + fadeOut(animationSpec = tween(durationMillis = 120))
}

private fun expressiveEnterTransition(): EnterTransition {
    return scaleIn(
        initialScale = 0.92f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 420f)
    ) + fadeIn(animationSpec = tween(durationMillis = 160)) +
        slideInVertically(
            initialOffsetY = { it / 8 },
            animationSpec = spring(dampingRatio = 0.8f, stiffness = 380f)
        )
}

private fun expressiveExitTransition(): ExitTransition {
    return scaleOut(
        targetScale = 0.98f,
        animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing)
    ) + fadeOut(animationSpec = tween(durationMillis = 120))
}

private fun expressivePopEnterTransition(): EnterTransition {
    return scaleIn(
        initialScale = 0.96f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 420f)
    ) + fadeIn(animationSpec = tween(durationMillis = 140))
}

private fun expressivePopExitTransition(): ExitTransition {
    return scaleOut(
        targetScale = 0.94f,
        animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing)
    ) + fadeOut(animationSpec = tween(durationMillis = 100))
}

@Composable
private fun BluetoothTabPillRow(
    tabs: List<String>,
    selectedIndex: Int,
    modifier: Modifier = Modifier,
    onSelect: (Int) -> Unit,
) {
    if (LocalColorUiEnabled.current) {
        ColorUiSegmentButton(
            items = tabs,
            selectedIndex = selectedIndex,
            onSelectedIndexChange = onSelect,
            modifier = modifier.fillMaxWidth(),
            responsiveWidthEnabled = false,
            height = 46.dp,
        )
        return
    }
    var itemLefts by remember { mutableStateOf(List(tabs.size) { 0f }) }
    var itemWidths by remember { mutableStateOf(List(tabs.size) { 0f }) }
    val allMeasured = itemWidths.all { it > 0f }

    fun itemCenterX(i: Int): Float = itemLefts[i] + itemWidths[i] / 2f

    val pillCenterPx by animateFloatAsState(
        targetValue = itemCenterX(selectedIndex),
        animationSpec = if (allMeasured) spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow) else snap(),
        label = "bt_tab_pill_center",
    )
    val pillWidthPx by animateFloatAsState(
        targetValue = itemWidths[selectedIndex],
        animationSpec = if (allMeasured) spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow) else snap(),
        label = "bt_tab_pill_width",
    )
    val coveredIndex = if (allMeasured) {
        tabs.indices.minByOrNull { abs(itemCenterX(it) - pillCenterPx) }
    } else {
        null
    }

    val pillColor = MaterialTheme.colorScheme.primaryFixed
    val onPillColor = MaterialTheme.colorScheme.onPrimaryFixed
    val offPillColor = MaterialTheme.colorScheme.onSurfaceVariant

    HorizontalFloatingToolbar(
        expanded = true,
        modifier = modifier,
        colors = FloatingToolbarDefaults.standardFloatingToolbarColors(
            toolbarContainerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    if (allMeasured && pillWidthPx > 0f) {
                        drawRoundRect(
                            color = pillColor,
                            topLeft = Offset(pillCenterPx - pillWidthPx / 2f, 0f),
                            size = Size(pillWidthPx, size.height),
                            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                        )
                    }
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { index, title ->
                val tint by animateColorAsState(
                    targetValue = if (index == coveredIndex) onPillColor else offPillColor,
                    animationSpec = spring(dampingRatio = 1f, stiffness = 500f),
                    label = "bt_tab_tint_$index",
                )
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,

                        ) { onSelect(index) }
                        .onGloballyPositioned { coords ->
                            itemLefts = itemLefts.toMutableList().also { it[index] = coords.positionInParent().x }
                            itemWidths = itemWidths.toMutableList().also { it[index] = coords.size.width.toFloat() }
                        }
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = title,
                        color = tint,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (index == selectedIndex) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
@Composable
private fun BluetoothContainerContent(viewModel: SpamViewModel, navController: NavController) {
    val context = LocalContext.current
    val accentColor = MaterialTheme.colorScheme.primary
    val sections = functionDestinationSections()
    val bluetoothTools = sections
        .firstOrNull { it.first == com.droid.dolphy.plugin.model.OtherSections.BLUETOOTH }
        ?.second
        .orEmpty()

    Box(modifier = Modifier.fillMaxSize()) {
        MaterialBackground(accentColor = accentColor) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = "Bluetooth",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                )
                bluetoothTools.forEach { destination ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { openFunctionDestination(destination, navController, context) }
                            .padding(horizontal = 14.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = destination.icon,
                            contentDescription = null,
                            tint = accentColor
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = destination.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = destination.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(140.dp))
            }
        }
    }
}






@Composable
internal fun RandomExternalDolphinAnimation(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val accent = MaterialTheme.colorScheme.primary
    val dolphyState by DolphyRepository.state.collectAsState()
    val prefs = remember(context) {
        context.getSharedPreferences("DolphyPrefs", Context.MODE_PRIVATE)
    }
    var cyclicAnimationEnabled by remember {
        mutableStateOf(prefs.getBoolean("cyclic_dolphin_animation_enabled", false))
    }
    var pinnedAnimName by remember {
        mutableStateOf(prefs.getString("pinned_dolphin_animation_name", null))
    }
    var pinnedAnimRoot by remember {
        mutableStateOf(prefs.getString("pinned_dolphin_animation_root", null))
    }
    var randomSeed by remember { mutableIntStateOf(0) }

    DisposableEffect(prefs) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { sharedPreferences, key ->
            if (key == "cyclic_dolphin_animation_enabled") {
                cyclicAnimationEnabled = sharedPreferences.getBoolean(key, false)
            } else if (key == "pinned_dolphin_animation_name" || key == "pinned_dolphin_animation_root") {
                pinnedAnimName = sharedPreferences.getString("pinned_dolphin_animation_name", null)
                pinnedAnimRoot = sharedPreferences.getString("pinned_dolphin_animation_root", null)
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose {
            prefs.unregisterOnSharedPreferenceChangeListener(listener)
        }
    }

    val animations by androidx.compose.runtime.produceState(
        initialValue = emptyList<ExternalAnimationMeta>(),
        key1 = dolphyState.level,
        key2 = pinnedAnimRoot
    ) {
        value = withContext(Dispatchers.IO) {
            val list = mutableListOf<ExternalAnimationMeta>()
            list.addAll(loadExternalAnimationMeta(context, "dolphin/external"))
            if (dolphyState.level >= 50 || pinnedAnimRoot == "dolphin/watchdogs") {
                list.addAll(loadExternalAnimationMeta(context, "dolphin/watchdogs"))
            }
            list
        }
    }

    val currentAnimation = remember(animations, dolphyState.level, dolphyState.butthurt, pinnedAnimName, randomSeed) {
        if (animations.isEmpty()) return@remember null

        if (!pinnedAnimName.isNullOrBlank()) {
            val pinned = animations.firstOrNull { it.name == pinnedAnimName }
            if (pinned != null) return@remember pinned
        }

        val pool = if (dolphyState.level >= 50) {
            animations
        } else {
            animations.filter { !it.isWatchDogs }
        }

        val effectiveLevel = dolphyState.level.coerceIn(1, 3)
        val filtered = pool.filter {
            if (it.isWatchDogs) {
                dolphyState.level >= 50
            } else {
                effectiveLevel in it.minLevel..it.maxLevel &&
                    dolphyState.butthurt in it.minButthurt..it.maxButthurt
            }
        }
        val validAnimations = if (filtered.isNotEmpty()) {
            filtered
        } else {
            val byLevel = pool.filter {
                if (it.isWatchDogs) dolphyState.level >= 50 else effectiveLevel in it.minLevel..it.maxLevel
            }
            if (byLevel.isNotEmpty()) byLevel else pool
        }

        val sessionName = sessionExternalDolphinAnimationName
        val existing = validAnimations.firstOrNull { it.name == sessionName }
        if (existing != null && randomSeed == 0) {
            existing
        } else {
            val otherPool = if (validAnimations.size > 1 && sessionName != null) {
                validAnimations.filter { it.name != sessionName }
            } else {
                validAnimations
            }
            val picked = selectWeightedAnimation(otherPool) ?: selectWeightedAnimation(validAnimations)
            sessionExternalDolphinAnimationName = picked?.name
            picked
        }
    }

    val currentFrames = remember(currentAnimation) { currentAnimation?.frames.orEmpty() }
    val decodedFrames by androidx.compose.runtime.produceState(
        initialValue = emptyList<androidx.compose.ui.graphics.ImageBitmap>(),
        key1 = currentFrames
    ) {
        value = withContext(Dispatchers.IO) {
            currentFrames.mapNotNull { framePath ->
                DolphinAnimationCache.getOrDecodeFrame(context, framePath)
            }
        }
    }

    var frameIndex by remember(decodedFrames) { mutableIntStateOf(0) }
    val frameDelayMs = remember(currentAnimation) {
        val frameRate = (currentAnimation?.frameRate ?: 2).coerceAtLeast(1)
        (1000L / (frameRate * 4)).coerceAtLeast(28L)
    }

    LaunchedEffect(decodedFrames, cyclicAnimationEnabled) {
        if (decodedFrames.isEmpty()) return@LaunchedEffect
        frameIndex = 0
        if (cyclicAnimationEnabled) {
            while (decodedFrames.isNotEmpty()) {
                delay(frameDelayMs)
                frameIndex = (frameIndex + 1) % decodedFrames.size
            }
        } else {
            while (frameIndex < decodedFrames.lastIndex) {
                delay(frameDelayMs)
                frameIndex += 1
            }
        }
    }

    val frameBitmap = decodedFrames.getOrNull(frameIndex)

    Box(
        modifier = modifier
            .offset(y = (-6).dp)
            .clip(RoundedCornerShape(20.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (frameBitmap != null) {
            Image(
                bitmap = frameBitmap,
                contentDescription = "Random dolphin animation",
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(2f),
                contentScale = ContentScale.Fit,
                colorFilter = ColorFilter.tint(
                    color = accent.copy(alpha = 0.58f),
                    blendMode = BlendMode.Modulate
                )
            )
        }
    }
}


@Composable
fun LevelUpAnimation(modifier: Modifier = Modifier) {
    val frames = remember {
        listOf(
            R.drawable.levelup_frame_00, R.drawable.levelup_frame_01,
            R.drawable.levelup_frame_02, R.drawable.levelup_frame_03,
            R.drawable.levelup_frame_04, R.drawable.levelup_frame_05,
            R.drawable.levelup_frame_06, R.drawable.levelup_frame_07,
            R.drawable.levelup_frame_08, R.drawable.levelup_frame_09,
            R.drawable.levelup_frame_10
        )
    }

    var currentFrame by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(100)
            currentFrame = (currentFrame + 1) % frames.size
        }
    }

    Image(
        painter = painterResource(id = frames[currentFrame]),
        contentDescription = null,
        modifier = modifier,
        contentScale = ContentScale.Fit
    )
}

@Composable
fun WelcomeDialog(
    onDismiss: () -> Unit,
    onSubscribe: () -> Unit,
    onSupport: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(R.string.welcome_dialog_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                LevelUpAnimation(modifier = Modifier.size(128.dp, 64.dp))
                Spacer(Modifier.height(16.dp))
                Text(
                    stringResource(R.string.welcome_dialog_text),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Start
                )
            }
        },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AccentButton(
                    onClick = onSubscribe,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(stringResource(R.string.welcome_dialog_btn_tg))
                }
                AccentButton(
                    onClick = onSupport,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.AttachMoney, null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.welcome_dialog_btn_support))
                }
                AccentButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                ) {
                    Text(stringResource(R.string.welcome_dialog_btn_ok))
                }
            }
        },
        shape = RoundedCornerShape(28.dp)
    )
}

@Composable
fun PluginSystemWarningDialog(onConfirm: () -> Unit) {
    var secondsRemaining by remember { mutableIntStateOf(10) }

    LaunchedEffect(Unit) {
        while (secondsRemaining > 0) {
            delay(1000)
            secondsRemaining--
        }
    }

    AlertDialog(
        onDismissRequest = {},
        icon = {
            Icon(
                imageVector = Icons.Default.Security,
                contentDescription = null,
                modifier = Modifier.size(36.dp),
            )
        },
        title = {
            Text(
                text = stringResource(R.string.plugin_system_warning_title),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Text(
                text = stringResource(R.string.plugin_system_warning_text),
                style = MaterialTheme.typography.bodyLarge,
            )
        },
        confirmButton = {
            AccentButton(
                onClick = onConfirm,
                enabled = secondsRemaining == 0,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
            ) {
                Text(
                    if (secondsRemaining > 0) {
                        stringResource(R.string.plugin_system_warning_countdown, secondsRemaining)
                    } else {
                        stringResource(R.string.welcome_dialog_btn_ok)
                    }
                )
            }
        },
        shape = RoundedCornerShape(28.dp),
    )
}






@Composable
fun LevelUpAnimation(
    onComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val accent = MaterialTheme.colorScheme.primary
    val folderPath = "flipperzero-firmware-dev/assets/icons/Animations/Levelup1_128x64"

    val decodedFrames by androidx.compose.runtime.produceState(
        initialValue = emptyList<ImageBitmap>(),
        key1 = folderPath
    ) {
        value = withContext(Dispatchers.IO) {
            val list = context.assets.list(folderPath) ?: emptyArray()
            list.filter { it.startsWith("frame_") && it.endsWith(".png") }
                .sorted()
                .mapNotNull { frameName ->
                    runCatching {
                        context.assets.open("$folderPath/$frameName").use { stream ->
                            BitmapFactory.decodeStream(stream)?.asImageBitmap()
                        }
                    }.getOrNull()
                }
        }
    }

    var frameIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(decodedFrames) {
        if (decodedFrames.isEmpty()) {
            delay(500)
            onComplete()
            return@LaunchedEffect
        }
        frameIndex = 0
        while (frameIndex < decodedFrames.size - 1) {
            delay(100)
            frameIndex++
        }
        delay(3000)
        onComplete()
    }

    val frameBitmap = decodedFrames.getOrNull(frameIndex)

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        if (frameBitmap != null) {
            Image(
                bitmap = frameBitmap,
                contentDescription = "Level up animation",
                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)),
                contentScale = ContentScale.Fit,
                colorFilter = ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
                    1f, 0f, 0f, 0f, 0f,
                    0f, 1f, 0f, 0f, 0f,
                    0f, 0f, 1f, 0f, 0f,
                    1f, 1f, 1f, 0f, -0.01f
                )))
            )
        }
    }
}

@Composable
fun DolphyScreen(viewModel: DolphyViewModel, navController: NavController? = null) {
    val dolphyState by viewModel.dolphyState.collectAsState()
    var showInfoDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameInput by remember { mutableStateOf("") }
    var clickCount by remember { mutableStateOf(0) }
    val context = LocalContext.current
    val accentColor = MaterialTheme.colorScheme.primary

    if (showInfoDialog) {
        ExpressiveDialog(
            onDismissRequest = { showInfoDialog = false },
            title = { Text(stringResource(R.string.passport_stats)) },
            text = {
                Text(
                    "${stringResource(R.string.passport_nfc_read)}: ${dolphyState.nfcReadCount}\n" +
                        "${stringResource(R.string.passport_nfc_emulate)}: ${dolphyState.nfcEmulateCount}\n" +
                        "${stringResource(R.string.passport_ir_send)}: ${dolphyState.irSendCount}\n" +
                        "${stringResource(R.string.passport_bad_hid)}: ${dolphyState.badHidRunCount}\n" +
                        "BLE Packets: ${dolphyState.blePacketsSent}\n" +
                        "NRF Devices: ${dolphyState.nrfDevicesFound}\n" +
                        "WiFi Brute Success: ${dolphyState.wifiBruteSuccessCount}\n\n" +
                        "${stringResource(R.string.passport_icounter)}: ${dolphyState.icounter}\n" +
                        "${stringResource(R.string.passport_butthurt)}: ${dolphyState.butthurt}/14\n" +
                        "${stringResource(R.string.passport_level)}: ${dolphyState.level}" +
                        if (dolphyState.levelUpPending) "\n${stringResource(R.string.passport_level_up_pending)}" else ""
                )
            },
            confirmButton = {
                AccentButton(onClick = { showInfoDialog = false }) {
                    Text(stringResource(R.string.ok))
                }
            },
            accentColor = accentColor
        )
    }

    if (showRenameDialog) {
        ExpressiveDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text(stringResource(R.string.passport_rename_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = renameInput,
                        onValueChange = { renameInput = it.replace("\n", "").take(25) },
                        singleLine = true,
                        label = { Text(stringResource(R.string.passport_name_label)) },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = stringResource(R.string.passport_name_limit_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                AccentButton(
                    onClick = {
                        DolphyRepository.setDolphinName(context, renameInput)
                        showRenameDialog = false
                    },
                    enabled = renameInput.trim().isNotEmpty()
                ) {
                    Text(stringResource(R.string.ok))
                }
            },
            dismissButton = {
                AccentButton(onClick = { showRenameDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
            accentColor = accentColor
        )
    }


    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        val accentColor = MaterialTheme.colorScheme.primary
        Box(modifier = Modifier.fillMaxWidth()) {
            MatrixIconField(
                modifier = Modifier
                    .matchParentSize()
                    .alpha(0.62f),
                accentColor = accentColor,
                glyphCount = 54,
                columns = 9,
                minSizeDp = 8,
                sizeVarianceDp = 7,
                minAlpha = 0.22f,
                alphaVariance = 0.44f
            )

            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    )
            )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (dolphyState.levelUpPending) {
                LevelUpAnimation(
                    onComplete = { viewModel.acknowledgeLevelUp() },
                    modifier = Modifier.fillMaxWidth().height(90.dp)
                )
            } else {

                val portrait = when {
                    dolphyState.butthurt <= 4 -> when (dolphyState.level) {
                        1 -> R.drawable.passport_happy1_46x49
                        2 -> R.drawable.passport_happy2_46x49
                        else -> R.drawable.passport_happy3_46x49
                    }
                    dolphyState.butthurt <= 9 -> when (dolphyState.level) {
                        1 -> R.drawable.passport_okay1_46x49
                        2 -> R.drawable.passport_okay2_46x49
                        else -> R.drawable.passport_okay3_46x49
                    }
                    else -> when (dolphyState.level) {
                        1 -> R.drawable.passport_bad1_46x49
                        2 -> R.drawable.passport_bad2_46x49
                        else -> R.drawable.passport_bad3_46x49
                    }
                }

                Image(
                    painter = painterResource(id = portrait),
                    contentDescription = "Portrait",
                    modifier = Modifier
                        .size(90.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            clickCount++
                            if (clickCount >= 10) clickCount = 0
                        },
                    contentScale = ContentScale.Fit,
                    colorFilter = ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
                        1f, 0f, 0f, 0f, 0f,
                        0f, 1f, 0f, 0f, 0f,
                        0f, 0f, 1f, 0f, 0f,
                        1f, 1f, 1f, 0f, -0.01f
                    )))
                )


                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            stringResource(R.string.passport_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = accentColor,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (dolphyState.level >= 50) {
                                DolphyIconButton(
                                    onClick = { navController?.navigate("customize_animations") },
                                    liquidTint = accentColor,
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.Star,
                                        contentDescription = "Customize Animations",
                                        tint = if (isLiquidGlassChrome()) Color.Black
                                        else accentColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            DolphyIconButton(
                                onClick = { showInfoDialog = true },
                                liquidTint = accentColor,
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Info,
                                    contentDescription = "Stats",
                                    tint = if (isLiquidGlassChrome()) Color.Black
                                    else accentColor.copy(alpha = 0.6f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.clickable {
                            renameInput = dolphyState.dolphinName.take(25)
                            showRenameDialog = true
                        }
                    ) {
                        Text(
                            dolphyState.dolphinName,
                            style = MaterialTheme.typography.headlineSmall,
                            color = accentColor,
                            fontWeight = FontWeight.Black
                        )
                        Icon(
                            Icons.Filled.Edit,
                            contentDescription = "Rename",
                            tint = accentColor.copy(alpha = 0.5f),
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Text(
                        "${stringResource(R.string.passport_level)} ${dolphyState.level}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(modifier = Modifier.height(2.dp))


                    val progress = (dolphyState.icounter % 100) / 100f
                    LinearProgressIndicator(
                        progress = progress,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = accentColor,
                        trackColor = accentColor.copy(alpha = 0.15f)
                    )
                }
            }
        }
        }
    }
}
fun vibrate(context: Context) {
    try {
        val vibrator = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? android.os.VibratorManager)?.defaultVibrator
                ?: (context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator)
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        if (vibrator != null && vibrator.hasVibrator()) {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                try {
                    vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
                } catch (e: Throwable) {
                    vibrator.vibrate(VibrationEffect.createOneShot(30, VibrationEffect.DEFAULT_AMPLITUDE))
                }
            } else if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(30, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(30)
            }
        }
    } catch (e: Exception) {

    }
}
@Composable
fun SettingsItem(onClick: (() -> Unit)? = null, content: @Composable RowScope.() -> Unit) {
    val modifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            content()
        }
    }
}

data class SettingColorOption(
    val name: String,
    val color: Color,
    val isAdaptive: Boolean = false,
)


@Composable
fun ConnectedButtonGroup(
    options: List<Pair<String, String>>,
    selectedValue: String,
    onValueSelected: (String) -> Unit,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    ButtonGroup(modifier = modifier.fillMaxWidth()) {
        options.forEach { (label, value) ->
            toggleableItem(
                selectedValue == value,
                label,
                { if (it) onValueSelected(value) },
                {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selectedValue == value) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                    )
                },
                1f,
                true,
            )
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccentColorCarousel(
    options: List<SettingColorOption>,
    isAdaptiveColor: Boolean,
    currentAccent: Color,
    onSelect: (SettingColorOption) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedIndex = options.indexOfFirst { opt ->
        if (opt.isAdaptive) isAdaptiveColor
        else !isAdaptiveColor && currentAccent.toArgb() == opt.color.toArgb()
    }.coerceAtLeast(0)

    val carouselState = rememberCarouselState(
        initialItem = selectedIndex,
        itemCount = { options.size },
    )
    val scope = rememberCoroutineScope()

    LaunchedEffect(selectedIndex) {
        if (carouselState.currentItem != selectedIndex) {
            carouselState.animateScrollToItem(selectedIndex)
        }
    }

    val adaptiveBrush = remember {
        Brush.linearGradient(
            listOf(
                Color(0xFFFF1744),
                Color(0xFFFFEA00),
                Color(0xFF00E676),
                Color(0xFF2979FF),
                Color(0xFFD500F9),
                Color(0xFFFF1744),
            ),
        )
    }

    val itemShape = RoundedCornerShape(28.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp)),
    ) {
        HorizontalMultiBrowseCarousel(
            state = carouselState,
            preferredItemWidth = 72.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
                .clip(RoundedCornerShape(28.dp)),
            itemSpacing = 4.dp,
            minSmallItemWidth = 28.dp,
            maxSmallItemWidth = 48.dp,
            contentPadding = PaddingValues(horizontal = 0.dp),
        ) { index ->
            val option = options[index]
            val selected = if (option.isAdaptive) {
                isAdaptiveColor
            } else {
                !isAdaptiveColor && currentAccent.toArgb() == option.color.toArgb()
            }
            val drawInfo = carouselItemDrawInfo
            val sizeFraction = run {
                val max = drawInfo.maxSize
                val min = drawInfo.minSize
                val size = drawInfo.size
                if (max > min) ((size - min) / (max - min)).coerceIn(0f, 1f) else 1f
            }
            val parallaxX = (0.5f - sizeFraction) * 12f

            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth()
                    .maskClip(itemShape)
                    .clickable {
                        onSelect(option)
                        scope.launch { carouselState.animateScrollToItem(index) }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            translationX = parallaxX
                            scaleX = 1.08f
                            scaleY = 1.06f
                        }
                        .then(
                            if (option.isAdaptive) {
                                Modifier.background(adaptiveBrush)
                            } else {
                                Modifier.background(option.color)
                            },
                        ),
                )
                if (selected) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.28f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.fillMaxSize(0.55f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LanguageOptionChip(
    text: String,
    selected: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bg = if (selected) accentColor.copy(alpha = 0.20f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    val borderColor = if (selected) accentColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    val textColor = if (selected) accentColor else MaterialTheme.colorScheme.onSurface
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = textColor,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isActive: Boolean = false,
    flatOrangeStyle: Boolean = false
) {
    val accentColor = MaterialTheme.colorScheme.primary
    val context = LocalContext.current
    val useFlatOrangeStyle = flatOrangeStyle && accentColor.toArgb() == OrangeAccent.toArgb()

    if (isLiquidGlassChrome() && enabled) {
        val tint = if (isActive) lerp(accentColor, Color.White, 0.22f) else accentColor
        LiquidButton(
            onClick = {
                vibrate(context)
                onClick()
            },
            backdrop = LocalLiquidGlassBackdrop.current!!,
            modifier = modifier.fillMaxWidth(),
            tint = tint,
            surfaceColor = tint,
        ) {
            Text(text = text, fontWeight = FontWeight.Bold, color = Color.Black)
        }
    } else {
    val gradientColors = getGradientColors(accentColor)

    val animBrush = if (useFlatOrangeStyle) {
        Brush.horizontalGradient(
            colors = listOf(accentColor, accentColor)
        )
    } else if (isActive) {
        val transition = rememberInfiniteTransition()
        val animProgress by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 800, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            )
        )
        Brush.horizontalGradient(
            colors = listOf(
                gradientColors[0].copy(alpha = 0.5f + (1f - 0.5f) * animProgress),
                gradientColors[2].copy(alpha = 1f - (1f - 0.5f) * animProgress)
            )
        )
    } else {
        Brush.horizontalGradient(
            colors = gradientColors
        )
    }

    AccentButton(
        onClick = {
            vibrate(context)
            onClick()
        },
        modifier = modifier,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh, contentColor = MaterialTheme.colorScheme.onSurface),
        contentPadding = PaddingValues()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(brush = animBrush, shape = RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(text = text, fontWeight = FontWeight.Bold, color = Color.Black)
        }
    }
    }
}


@Composable
fun ModernGradientButton(
    text: String,
    onClick: () -> Unit,
    accentColor: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isActive: Boolean = false
) {
    val context = LocalContext.current
    if (isLiquidGlassChrome() && enabled) {
        val tint = if (isActive) GreenSuccess else accentColor
        LiquidButton(
            onClick = {
                vibrate(context)
                onClick()
            },
            backdrop = LocalLiquidGlassBackdrop.current!!,
            modifier = modifier.fillMaxWidth(),
            tint = tint,
            surfaceColor = tint,
        ) {
            Text(
                text = text,
                fontWeight = FontWeight.Bold,
                color = Color.Black,
                style = MaterialTheme.typography.titleMedium
            )
        }
    } else {
        val infiniteTransition = rememberInfiniteTransition()
        val animProgress by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(2000, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "buttonPulse"
        )

        val animBrush = if (isActive) {
            Brush.horizontalGradient(
                colors = listOf(
                    GreenSuccess,
                    GreenSuccess.copy(alpha = 0.8f)
                )
            )
        } else {
            Brush.horizontalGradient(
                colors = listOf(
                    accentColor,
                    accentColor.copy(alpha = 0.8f)
                )
            )
        }

        Box(
            modifier = modifier
                .clip(RoundedCornerShape(16.dp))
                .background(brush = animBrush)
                .clickable(enabled = enabled) {
                    vibrate(context)
                    onClick()
                },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                fontWeight = FontWeight.Bold,
                color = Color.Black,
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}


@Composable
fun FeatureCard(
    icon: String,
    title: String,
    description: String,
    accentColor: Color
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        color = accentColor.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(10.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = icon,
                    style = MaterialTheme.typography.titleMedium
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextWhite,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}


@Composable
fun InstructionStep(
    number: String,
    text: String,
    accentColor: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .background(
                    color = accentColor.copy(alpha = 0.2f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = number,
                style = MaterialTheme.typography.labelSmall,
                color = accentColor,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = TextWhite
        )
    }
}

@Composable
fun DeviceSelectionButton(viewModel: SpamViewModel, selectedDevice: BluetoothDevice?) {
    var showDeviceDialog by remember { mutableStateOf(false) }
    val discoveredDevices by viewModel.discoveredDevices.collectAsState()
    val isScanningDevices by viewModel.isScanningDevices.collectAsState()
    val context = LocalContext.current

    if (showDeviceDialog) {
        AlertDialog(
            onDismissRequest = { showDeviceDialog = false },
            title = { Text(stringResource(R.string.hid_devices), color = MaterialTheme.colorScheme.onSurface) },
            text = {
                if (discoveredDevices.isEmpty()) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(stringResource(R.string.hid_scanning), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (isScanningDevices) {
                            DolphyCircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.5.dp
                            )
                        }
                    }
                } else {
                    LazyColumn(modifier = Modifier.height(300.dp)) {
                        items(discoveredDevices.distinctBy { it.address }) { device -> DeviceItem(device = device) { viewModel.selectDevice(it); showDeviceDialog = false } }
                        if (isScanningDevices) {
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    DolphyCircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        strokeWidth = 2.5.dp
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {}, dismissButton = { AccentButton(onClick = { showDeviceDialog = false }) { Text(stringResource(R.string.cancel)) } },
            containerColor = MaterialTheme.colorScheme.surface
        )
    }

    GradientButton(
        text = if (ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) stringResource(R.string.hid_pair_permission_required) else selectedDevice?.name?.uppercase() ?: stringResource(R.string.hid_select_device_upper),
        onClick = {
            vibrate(context)
            viewModel.startDeviceScan(); showDeviceDialog = true
        },
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        flatOrangeStyle = true
    )
}

@Composable
fun DeviceItem(device: BluetoothDevice, onDeviceSelected: (BluetoothDevice) -> Unit) {
    val context = LocalContext.current
    val hasPermission = ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED

    val icon = when (if (hasPermission) device.bluetoothClass?.majorDeviceClass else null) {
        BluetoothClass.Device.Major.PHONE -> Icons.Filled.PhoneAndroid
        BluetoothClass.Device.Major.COMPUTER -> Icons.Filled.Computer
        BluetoothClass.Device.Major.AUDIO_VIDEO -> Icons.Filled.Headset
        else -> Icons.Filled.Bluetooth
    }

    val deviceTypeText = when (device.type) {
        BluetoothDevice.DEVICE_TYPE_CLASSIC -> "Classic"
        BluetoothDevice.DEVICE_TYPE_LE -> "BLE"
        BluetoothDevice.DEVICE_TYPE_DUAL -> "Dual"
        else -> "Unknown"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.background)
            .clickable { onDeviceSelected(device) }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = "Device Type", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (!hasPermission) "No permission" else (device.name ?: "Unknown device"),
                color = MaterialTheme.colorScheme.onBackground,
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = "${device.address} • $deviceTypeText",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}


@Composable
fun OnboardingSetupScreen(viewModel: SpamViewModel) {
    val context = LocalContext.current
    var copied by remember { mutableStateOf(false) }
    val accentColor = MaterialTheme.colorScheme.primary

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        OnboardingGradientStart,
                        OnboardingGradientMiddle,
                        OnboardingGradientEnd
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(top = 32.dp)
                ) {
                    Text(
                        text = stringResource(R.string.privacy_setup_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = TextWhite,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.privacy_setup_subtitle),
                        style = MaterialTheme.typography.headlineLarge,
                        color = accentColor,
                        fontWeight = FontWeight.Bold
                    )
                }


            Image(
                painter = painterResource(id = R.drawable.dolphin_cool),
                contentDescription = "Cool Dolphin",
                modifier = Modifier
                    .size(180.dp)
                    .padding(vertical = 16.dp),
                contentScale = ContentScale.Fit
            )


            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                      Row(
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.Center
                      ) {
                          Text(
                              text = "🛡️",
                              style = MaterialTheme.typography.headlineMedium
                          )
                          Spacer(modifier = Modifier.width(12.dp))
                          Text(
                              text = stringResource(R.string.privacy_for_anonymity),
                              style = MaterialTheme.typography.titleMedium,
                              color = TextWhite,
                              fontWeight = FontWeight.Bold
                          )
                    }
                      Spacer(modifier = Modifier.height(8.dp))
                      Text(
                          text = stringResource(R.string.privacy_bt_rename_tip),
                          style = MaterialTheme.typography.bodyMedium,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                          textAlign = TextAlign.Center
                      )

                    Spacer(modifier = Modifier.height(12.dp))


                      InstructionStep(
                          number = "1",
                          text = stringResource(R.string.privacy_step_copy_name),
                          accentColor = accentColor
                      )
                      Spacer(modifier = Modifier.height(6.dp))
                      InstructionStep(
                          number = "2",
                          text = stringResource(R.string.privacy_step_bt_settings),
                          accentColor = accentColor
                      )
                      Spacer(modifier = Modifier.height(6.dp))
                      InstructionStep(
                          number = "3",
                          text = stringResource(R.string.privacy_step_rename),
                          accentColor = accentColor
                      )
                }
            }


              Column(
                  modifier = Modifier.padding(top = 24.dp, bottom = 32.dp)
              ) {
                  ModernGradientButton(
                      text = if (copied) stringResource(R.string.privacy_done) else stringResource(R.string.privacy_copy_and_setup),
                      onClick = {
                          if (!copied) {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val invisibleName = "\u2800\u2800\u2800"
                            val clip = ClipData.newPlainText("invisible name", invisibleName)
                            clipboard.setPrimaryClip(clip)
                            context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                            copied = true
                        } else {
                            viewModel.completeOnboarding()
                        }
                    },
                    accentColor = accentColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    isActive = copied
                )

                Spacer(modifier = Modifier.height(12.dp))


                Row(
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    repeat(2) { index ->
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .size(if (index == 1) 10.dp else 8.dp)
                                .background(
                                    color = if (index == 1) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                    shape = CircleShape
                                )
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BluetoothContainerScreen(viewModel: SpamViewModel, navController: NavController) {
    BluetoothPermissionGate(advertise = true, onBack = { navController.navigate("other") }) {
        LaunchedEffect(Unit) { viewModel.onPermissionsGranted() }
        BluetoothContainerContent(viewModel, navController)
    }
}

