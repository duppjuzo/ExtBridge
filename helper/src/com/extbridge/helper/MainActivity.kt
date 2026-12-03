package com.extbridge.helper

import android.app.ActivityOptions
import android.app.NotificationManager
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.DisplayMetrics
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.extbridge.helper.ui.ActivationSheet
import com.extbridge.helper.ui.CustomMirrorColorDialog
import com.extbridge.helper.ui.CustomResolutionDialog
import com.extbridge.helper.ui.DevOptionsGuideDialog
import com.extbridge.helper.ui.DiagnosticsSheet
import com.extbridge.helper.ui.EdidAndRefreshSheet
import com.extbridge.helper.ui.ExtHyperTheme
import com.extbridge.helper.ui.ExtTextField
import com.extbridge.helper.ui.ExtThemePrefs
import com.extbridge.helper.ui.ExtVectorIcons
import com.extbridge.helper.ui.HyperAmber
import com.extbridge.helper.ui.HyperBentoTile
import com.extbridge.helper.ui.HyperBlue
import com.extbridge.helper.ui.HyperGreen
import com.extbridge.helper.ui.HyperPurple
import com.extbridge.helper.ui.HyperRed
import com.extbridge.helper.ui.MirrorLayoutSelectorGrid
import com.extbridge.helper.ui.MirrorMemoDialog
import com.extbridge.helper.ui.MirrorPresetManagerSheet
import com.extbridge.helper.ui.MirrorWidgetSlotSheet
import com.extbridge.helper.ui.PermissionChecklistDialog
import com.extbridge.helper.ui.StatusPillBadge
import com.extbridge.helper.ui.WidgetCandidateItem
import com.extbridge.helper.ui.isEffectiveDark
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarItem
import top.yukonga.miuix.kmp.basic.NavigationRail
import top.yukonga.miuix.kmp.basic.NavigationRailItem
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.TabRowWithContour
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference
import top.yukonga.miuix.kmp.preference.SliderPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import java.util.Locale
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {

    companion object {
        private val RES_PRESETS = arrayOf(
            intArrayOf(3840, 2160),
            intArrayOf(3440, 1440),
            intArrayOf(2560, 1600),
            intArrayOf(2560, 1440),
            intArrayOf(2560, 1080),
            intArrayOf(1920, 1200),
            intArrayOf(1920, 1080),
            intArrayOf(1600, 900),
            intArrayOf(1280, 720),
        )
        private val RES_DROPDOWN_LABELS = listOf(
            I18n.s(R.string.s_3840_2160_4k_supersampled),
            I18n.s(R.string.s_3440_1440_21_9_near),
            "2560×1600 · 2.5K 16:10",
            I18n.s(R.string.s_2560_1440_2k_native_recommended),
            I18n.s(R.string.s_2560_1080_21_9_ultrawide),
            I18n.s(R.string.s_1920_1200_16_10_widescreen),
            I18n.s(R.string.s_1920_1080_1080p_standard),
            I18n.s(R.string.s_1600_900_900p_light),
            I18n.s(R.string.s_1280_720_720p_light_load),
            I18n.s(R.string.custom_size),
        )
        private val ROT_LABELS = listOf(
            I18n.s(R.string.s_0_landscape_2),
            I18n.s(R.string.s_90_portrait_clockwise),
            I18n.s(R.string.s_180_landscape_upside_down),
            I18n.s(R.string.s_270_portrait_counter_clockwise),
        )
        private val DPI_QUICK_PRESETS = listOf(120, 160, 200, 240, 280)

        private const val PREF_ONBOARDING = "extbridge_onboarding"
        private const val KEY_STARTUP_PERMS_DONE = "startup_perms_done"
        private const val KEY_NOTIF_ASKED = "notif_asked"
        private const val KEY_DEV_GUIDE_DONE = "dev_guide_done"

        private const val REQ_NOTIF_STARTUP = 3901
        private const val REQ_NOTIF_DEV_GATE = 3902
        private const val REQ_BIND_APPWIDGET = 4101
        private const val REQ_CONF_APPWIDGET = 4102

        private const val PERM_MODE_NONE = 0
        private const val PERM_MODE_STARTUP = 1
        private const val PERM_MODE_DEV_GATE = 2
    }

    data class AppRuleEntry(
        val pkg: String,
        val label: String,
        val icon: ImageBitmap?,
        val mode: Int,
    )

    private val handler = Handler(Looper.getMainLooper())

    // Reactive Compose state
    private var themeModeIdx by mutableIntStateOf(0)
    private var navTab by mutableIntStateOf(0)
    private var displaySubTab by mutableIntStateOf(0) // 0=DeX, 1=Mirror

    private var daemonStatus by mutableStateOf(BridgeClient.Status())
    private var screenDimmed by mutableStateOf(false)
    private var dockAutoHide by mutableStateOf(false)

    // DeX canvas editing state
    private var selW by mutableIntStateOf(2560)
    private var selH by mutableIntStateOf(1440)
    private var selDpi by mutableIntStateOf(240)
    private var selFps by mutableFloatStateOf(60f)
    private var selRot by mutableIntStateOf(0)
    private var selPhysModeId by mutableIntStateOf(-1)
    private var physNotice by mutableStateOf("")
    private var initedFromDaemon = false
    private var suppressDaemonSyncUntilMs = 0L
    private var lastPhysW = 0
    private var lastPhysH = 0
    private var lastPhysFps = 60f

    // Mirror sidebar state
    private var mirrorSideMode by mutableIntStateOf(1)
    private val mirrorPresets = mutableStateListOf<String>()
    private var mirrorThemeId by mutableStateOf("night")
    private var mirrorSpeedIdx by mutableIntStateOf(1)
    private var mirrorMemoPreview by mutableStateOf("")
    private var widgetSlot0Label by mutableStateOf<String?>(null)
    private var widgetSlot1Label by mutableStateOf<String?>(null)
    private var widgetSlot0Ratio by mutableIntStateOf(0)
    private var widgetSlot1Ratio by mutableIntStateOf(0)

    // Permission & Onboarding state
    private var notifGranted by mutableStateOf(true)
    private var overlayGranted by mutableStateOf(true)
    private var a11yGranted by mutableStateOf(true)
    private var pendingPermMode = PERM_MODE_NONE
    private var startupPermInProgress = false
    private var waitingSettingsReturn = false
    private var userSkippedActivation = false
    private var autoShizukuTried = false
    private var autoRootTried = false
    private var pendingShizukuAutoRun = false

    // Overlay Sheets & Dialogs visibility
    private var showDiagSheet by mutableStateOf(false)
    private var showActivationSheet by mutableStateOf(false)
    private var activationInitTab by mutableIntStateOf(0)
    private var showPermDialog by mutableStateOf(false)
    private var permDialogIsDevGate by mutableStateOf(false)
    private var showDevGuideDialog by mutableStateOf(false)
    private var showCustomResDialog by mutableStateOf(false)
    private var showEdidSheet by mutableStateOf(false)
    private var showPresetMgrSheet by mutableStateOf(false)
    private var showMemoDialog by mutableStateOf(false)
    private var showCustomColorDialog by mutableStateOf(false)
    private var showWidgetSheet by mutableStateOf(false)
    private var activeWidgetSlot by mutableIntStateOf(0)

    // Activation sheet live state
    private var autoShizukuEnabled by mutableStateOf(false)
    private var shizukuAlive by mutableStateOf(false)
    private var shizukuGranted by mutableStateOf(false)
    private var shizukuInstalled by mutableStateOf(false)
    private var shizukuRationale by mutableStateOf(false)
    private var shizukuSummary by mutableStateOf("")
    private var autoRootEnabled by mutableStateOf(false)
    private var autoCloseWifiAdbEnabled by mutableStateOf(false)
    private var hasSuHint by mutableStateOf(false)
    private var mdnsHint by mutableStateOf("")
    private var pairHost by mutableStateOf("")
    private var pairPort by mutableStateOf("")
    private var pairCode by mutableStateOf("")
    private var connPort by mutableStateOf("")
    private var hostEdited = false
    private var pairPortEdited = false
    private var connPortEdited = false
    private var actWorking by mutableStateOf(false)
    private var actStatusText by mutableStateOf("")
    private var actStatusColor by mutableStateOf(HyperBlue)

    // Widget picker & App rules cache
    private var pendingWidgetSlot = -1
    private var pendingWidgetId = -1
    private val widgetCandidates = mutableStateListOf<WidgetCandidateItem>()
    private var widgetLoading by mutableStateOf(false)

    private val appRuleItems = mutableStateListOf<AppRuleEntry>()
    private var appRulesLoading by mutableStateOf(false)
    private var appRulesLoadedOnce = false

    private val binderReadyCb = Runnable {
        handler.post {
            if (!isFinishing && !isDestroyed) refreshAllState(syncFromDaemon = true)
        }
    }

    private val refreshLoop = object : Runnable {
        override fun run() {
            val connected = BridgeClient.getService() != null
            if (!connected) {
                BridgeClient.requestBinder(this@MainActivity)
            }
            refreshAllState(syncFromDaemon = false)
            handler.postDelayed(this, if (connected) 2000L else 1200L)
        }
    }

    private val autoPromptCheck: Runnable = object : Runnable {
        override fun run() {
            if (isFinishing || startupPermInProgress || showPermDialog) return
            if (BridgeClient.getService() != null) return
            if (!autoShizukuTried && AdbBootstrap.isAutoShizukuEnabled(this@MainActivity) && ShizukuBootstrap.isReadyAndGranted()) {
                autoShizukuTried = true
                Toast.makeText(this@MainActivity, I18n.s(R.string.activating_the_extbridge_service_via), Toast.LENGTH_SHORT).show()
                AdbBootstrap.shizukuBootstrapAsync(this@MainActivity, false, object : AdbBootstrap.ProgressListener {
                    override fun onStep(message: String?) {}
                    override fun onResult(success: Boolean, message: String?) {
                        refreshAllState(syncFromDaemon = true)
                        if (!success && !isFinishing && !userSkippedActivation && !showActivationSheet) {
                            handler.post(autoPromptCheck)
                        }
                    }
                })
                return
            }
            if (!autoRootTried && AdbBootstrap.isAutoRootEnabled(this@MainActivity)) {
                autoRootTried = true
                Toast.makeText(this@MainActivity, I18n.s(R.string.trying_to_activate_the_extbridge), Toast.LENGTH_SHORT).show()
                AdbBootstrap.rootBootstrapAsync(this@MainActivity, false, object : AdbBootstrap.ProgressListener {
                    override fun onStep(message: String?) {}
                    override fun onResult(success: Boolean, message: String?) {
                        refreshAllState(syncFromDaemon = true)
                        if (!success && !isFinishing && !userSkippedActivation && !showActivationSheet) {
                            openActivationSheet()
                        }
                    }
                })
                return
            }
            if (!userSkippedActivation && !showActivationSheet) {
                openActivationSheet()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (ensureOnDisplay0()) return
        enableEdgeToEdge()

        themeModeIdx = ExtThemePrefs.getThemeModeIndex(this)
        BridgeService.sUserStopping = false
        BridgeService.ensureStarted(this)

        bindShizukuCallbacks()
        syncLocalPrefsToState()
        refreshAllState(syncFromDaemon = true)

        if (!onboardingPrefs().getBoolean(KEY_STARTUP_PERMS_DONE, false) && !hasAllCorePerms()) {
            startupPermInProgress = true
            handler.postDelayed({ startFirstLaunchPermissions() }, 220L)
        }

        val verName = runCatching {
            packageManager.getPackageInfo(packageName, 0).versionName ?: "3.5.6"
        }.getOrDefault("3.5.6")

        setContent {
            ExtHyperTheme(themeModeIndex = themeModeIdx) {
                val dark = isEffectiveDark(themeModeIdx)
                SideEffect {
                    WindowCompat.getInsetsController(window, window.decorView).apply {
                        isAppearanceLightStatusBars = !dark
                        isAppearanceLightNavigationBars = !dark
                    }
                }
                MainAppShell(versionName = verName)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        bindShizukuCallbacks()
        BridgeClient.setOnBinderReady(binderReadyCb)
        if (BridgeClient.getService() == null) BridgeClient.requestBinder(this)
        BridgeService.sUserStopping = false
        BridgeService.ensureStarted(this)
        syncLocalPrefsToState()

        if (waitingSettingsReturn) {
            waitingSettingsReturn = false
            BridgeService.refreshFromReceiver(this)
            refreshAllState(syncFromDaemon = false)
            if (pendingPermMode == PERM_MODE_STARTUP) {
                finishOrPromptStartupPerms()
            } else if (pendingPermMode == PERM_MODE_DEV_GATE) {
                if (hasAllCorePerms()) {
                    completeDevGateAndLaunch()
                } else {
                    openPermDialog(isDevGate = true)
                }
            }
        } else {
            refreshAllState(syncFromDaemon = false)
        }

        handler.removeCallbacks(refreshLoop)
        handler.post(refreshLoop)
        handler.removeCallbacks(autoPromptCheck)
        if (!startupPermInProgress) {
            handler.postDelayed(autoPromptCheck, 450L)
        }
    }

    override fun onPause() {
        super.onPause()
        BridgeClient.removeOnBinderReady(binderReadyCb)
        handler.removeCallbacks(refreshLoop)
        handler.removeCallbacks(autoPromptCheck)
    }

    override fun onDestroy() {
        ShizukuBootstrap.unbindUiCallbacks()
        AdbBootstrap.stopDiscoveryIfIdle()
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    private fun bindShizukuCallbacks() {
        ShizukuBootstrap.bindUiCallbacks(
            {
                if (!isFinishing && !isDestroyed) {
                    refreshShizukuUiState()
                    if (!startupPermInProgress && !autoShizukuTried &&
                        BridgeClient.getService() == null &&
                        AdbBootstrap.isAutoShizukuEnabled(this) &&
                        ShizukuBootstrap.isReadyAndGranted()
                    ) {
                        handler.removeCallbacks(autoPromptCheck)
                        handler.post(autoPromptCheck)
                    }
                }
            },
            { granted ->
                if (!isFinishing && !isDestroyed) {
                    refreshShizukuUiState()
                    val shouldRun = pendingShizukuAutoRun
                    pendingShizukuAutoRun = false
                    if (granted && shouldRun) {
                        triggerShizukuActivation()
                    } else if (!granted) {
                        actWorking = false
                        actStatusColor = HyperRed
                        actStatusText = I18n.s(R.string.shizuku_permission_not_granted_if)
                    }
                }
            },
        )
    }

    private fun refreshShizukuUiState() {
        shizukuInstalled = ShizukuBootstrap.isShizukuInstalled(this)
        shizukuAlive = ShizukuBootstrap.isBinderAlive()
        shizukuGranted = ShizukuBootstrap.isPermissionGranted()
        shizukuRationale = ShizukuBootstrap.shouldShowRationale()
        shizukuSummary = ShizukuBootstrap.buildStateSummary(this)
    }

    private fun ensureOnDisplay0(): Boolean {
        return try {
            val d = display
            if (d != null && d.displayId != 0) {
                val i = Intent(this, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
                val opts = ActivityOptions.makeBasic().setLaunchDisplayId(0)
                startActivity(i, opts.toBundle())
                finishAndRemoveTask()
                true
            } else {
                false
            }
        } catch (_: Throwable) {
            false
        }
    }

    private fun syncLocalPrefsToState() {
        dockAutoHide = BridgeService.isDockAutoHideEnabled(this)
        autoShizukuEnabled = AdbBootstrap.isAutoShizukuEnabled(this)
        autoRootEnabled = AdbBootstrap.isAutoRootEnabled(this)
        autoCloseWifiAdbEnabled = AdbBootstrap.isAutoCloseWifiAdbEnabled(this)
        hasSuHint = AdbBootstrap.hasSuBinaryHint()
        refreshShizukuUiState()
        mirrorThemeId = BridgeService.getMirrorThemeId(this)
        mirrorSpeedIdx = BridgeService.getMirrorCursorSpeedIdx(this)
        mirrorMemoPreview = BridgeService.getMirrorMemoText(this)
        val slots = BridgeService.getMirrorPresetSlots(this)
        mirrorPresets.clear()
        mirrorPresets.addAll(slots)
        widgetSlot0Ratio = BridgeService.getMirrorWidgetRatio(this, 0)
        widgetSlot1Ratio = BridgeService.getMirrorWidgetRatio(this, 1)
        widgetSlot0Label = resolveBoundWidgetLabel(0)
        widgetSlot1Label = resolveBoundWidgetLabel(1)
    }

    private fun resolveBoundWidgetLabel(slot: Int): String? {
        val wid = BridgeService.getMirrorWidgetId(this, slot)
        if (wid <= 0) return null
        return runCatching {
            val info = AppWidgetManager.getInstance(this).getAppWidgetInfo(wid) ?: return null
            val lbl = info.loadLabel(packageManager) ?: info.provider.shortClassName
            val rIdx = BridgeService.getMirrorWidgetRatio(this, slot)
            val rSuffix = if (rIdx in 1..BridgeClient.MIRROR_WIDGET_RATIO_LABELS.lastIndex) {
                " (${BridgeClient.MIRROR_WIDGET_RATIO_LABELS[rIdx]})"
            } else ""
            lbl + rSuffix
        }.getOrNull()
    }

    private fun refreshAllState(syncFromDaemon: Boolean) {
        notifGranted = checkNotifPerm()
        overlayGranted = Settings.canDrawOverlays(this)
        a11yGranted = checkA11yPerm()
        dockAutoHide = BridgeService.isDockAutoHideEnabled(this)

        Thread {
            val st = BridgeClient.getStatus()
            val sys = if (st.connected) BridgeClient.getSysStatus() else BridgeClient.SysStatus()
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                val prevMode = daemonStatus.mirrorMode
                val wasConnected = daemonStatus.connected
                daemonStatus = st
                screenDimmed = (sys.valid && sys.screenDimmed) || BridgeService.isBlackoutActive()

                if (st.connected) {
                    userSkippedActivation = false
                    if (showActivationSheet) {
                        showActivationSheet = false
                        AdbBootstrap.stopDiscovery()
                        AdbBootstrap.cancelPairingNotification(this)
                        Toast.makeText(this, I18n.s(R.string.extbridge_core_service_connected), Toast.LENGTH_SHORT).show()
                    }
                    val syncAllowed = android.os.SystemClock.uptimeMillis() >= suppressDaemonSyncUntilMs
                    if ((syncFromDaemon && !initedFromDaemon) || (!wasConnected)) {
                        initedFromDaemon = true
                        selW = st.virtW
                        selH = st.virtH
                        selDpi = st.virtDpi
                        selFps = st.virtFps
                        selRot = st.virtRot
                        displaySubTab = if (st.mirrorMode == BridgeClient.MIRROR_MODE_MIRROR) 1 else 0
                    } else if (syncAllowed && selRot != st.virtRot) {
                        selW = st.virtW
                        selH = st.virtH
                        selRot = st.virtRot
                    }
                    if (prevMode != st.mirrorMode) {
                        displaySubTab = if (st.mirrorMode == BridgeClient.MIRROR_MODE_MIRROR) 1 else 0
                    }
                    if (syncAllowed) {
                        mirrorSideMode = st.mirrorSideMode
                    }
                    if (st.physW > 0 && st.physH > 0) {
                        lastPhysW = st.physW
                        lastPhysH = st.physH
                        lastPhysFps = if (st.physFps > 10f) st.physFps else 60f
                    }
                }
            }
        }.start()
    }

    // --- UI Composable Hierarchy ---

    @Composable
    private fun MainAppShell(versionName: String) {
        val navItems = remember {
            listOf(
                Triple(I18n.s(R.string.console), ExtVectorIcons.Dashboard, "ExtBridge"),
                Triple(I18n.s(R.string.nav_display), ExtVectorIcons.DisplayTuning, I18n.s(R.string.display_sidebar)),
                Triple(I18n.s(R.string.app_rules), ExtVectorIcons.AppRules, I18n.s(R.string.per_app_display_rules)),
                Triple(I18n.s(R.string.settings), ExtVectorIcons.SettingsGear, I18n.s(R.string.settings_services)),
            )
        }

        LaunchedEffect(navTab, daemonStatus.connected) {
            if (navTab == 2 && daemonStatus.connected && !appRulesLoadedOnce && !appRulesLoading) {
                loadAppRulesAsync()
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 760.dp
            val scrollBehavior = MiuixScrollBehavior()

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                topBar = {
                    if (!isWide) {
                        TopAppBar(
                            title = navItems[navTab].third,
                            subtitle = headerSubtitle(versionName),
                            scrollBehavior = scrollBehavior,
                            actions = { TopBarQuickActions() },
                        )
                    }
                },
                bottomBar = {
                    if (!isWide) {
                        NavigationBar {
                            navItems.forEachIndexed { idx, (label, icon, _) ->
                                NavigationBarItem(
                                    selected = (navTab == idx),
                                    onClick = { navTab = idx },
                                    icon = icon,
                                    label = label,
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                if (isWide) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        NavigationRail(
                            header = {
                                Box(
                                    modifier = Modifier
                                        .padding(vertical = 8.dp)
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(HyperBlue.copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = ExtVectorIcons.MonitorDex,
                                        contentDescription = "ExtBridge",
                                        tint = HyperBlue,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            },
                        ) {
                            navItems.forEachIndexed { idx, (label, icon, _) ->
                                NavigationRailItem(
                                    selected = (navTab == idx),
                                    onClick = { navTab = idx },
                                    icon = icon,
                                    label = label,
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        ) {
                            SmallTopAppBar(
                                title = navItems[navTab].third,
                                subtitle = headerSubtitle(versionName),
                                actions = { TopBarQuickActions() },
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .clipToBounds(),
                            ) {
                                ActiveTabContent(
                                    isWide = true,
                                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                                )
                            }
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .nestedScroll(scrollBehavior.nestedScrollConnection),
                    ) {
                        ActiveTabContent(
                            isWide = false,
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = innerPadding.calculateTopPadding() + 8.dp,
                                bottom = innerPadding.calculateBottomPadding() + 18.dp,
                            ),
                        )
                    }
                }

                AllOverlays()
            }
        }
    }

    private fun headerSubtitle(versionName: String): String {
        val st = daemonStatus
        return when {
            !st.connected -> I18n.s(R.string.v_core_service_not_active, versionName)
            st.mirrorMode == 1 && st.extId > 0 -> I18n.s(R.string.v_native_mirror_display, versionName, st.extId)
            st.vdId > 0 -> I18n.s(R.string.v_extended_desktop, versionName, st.virtW, st.virtH)
            else -> I18n.s(R.string.v_service_ready_waiting_for, versionName)
        }
    }

    @Composable
    private fun TopBarQuickActions() {
        if (!daemonStatus.connected) {
            IconButton(
                onClick = {
                    userSkippedActivation = false
                    openActivationSheet()
                },
            ) {
                Icon(
                    imageVector = ExtVectorIcons.BoltActivate,
                    contentDescription = I18n.s(R.string.activate_service),
                    tint = HyperAmber,
                )
            }
        }
        IconButton(onClick = { showDiagSheet = true }) {
            Icon(
                imageVector = ExtVectorIcons.Diagnostics,
                contentDescription = I18n.s(R.string.diagnostics),
            )
        }
    }

    @Composable
    private fun ActiveTabContent(
        isWide: Boolean,
        contentPadding: PaddingValues,
    ) {
        when (navTab) {
            0 -> DashboardPage(isWide = isWide, contentPadding = contentPadding)
            1 -> DisplayAndSidebarPage(contentPadding = contentPadding)
            2 -> AppRulesPage(contentPadding = contentPadding)
            else -> SettingsPage(contentPadding = contentPadding)
        }
    }

    @Composable
    private fun DashboardPage(
        isWide: Boolean,
        contentPadding: PaddingValues,
    ) {
        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clipToBounds(),
                    contentPadding = PaddingValues(top = 10.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            DashboardPrimaryColumn(showJumpCard = false)
                        }
                    }
                }
                LazyColumn(
                    modifier = Modifier
                        .weight(1.08f)
                        .fillMaxHeight()
                        .clipToBounds(),
                    contentPadding = PaddingValues(top = 10.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (daemonStatus.mirrorMode == BridgeClient.MIRROR_MODE_MIRROR) {
                                MirrorConfigSection()
                            } else {
                                DexConfigSection()
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = contentPadding,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        DashboardPrimaryColumn(showJumpCard = true)
                    }
                }
            }
        }
    }

    @Composable
    private fun DashboardPrimaryColumn(showJumpCard: Boolean) {
        val st = daemonStatus
        val allPermsOk = notifGranted && overlayGranted && a11yGranted

        if (!allPermsOk) {
            Card(
                colors = CardDefaults.defaultColors(color = HyperAmber.copy(alpha = 0.14f)),
                insideMargin = PaddingValues(horizontal = 16.dp, vertical = 13.dp),
                pressFeedbackType = PressFeedbackType.Sink,
                showIndication = true,
                onClick = { openPermDialog(isDevGate = false) },
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = ExtVectorIcons.ShieldCheck,
                        contentDescription = null,
                        tint = HyperAmber,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = I18n.s(R.string.some_core_permissions_are_not),
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MiuixTheme.colorScheme.onSurfaceContainer,
                        )
                        Text(
                            text = I18n.s(R.string.tap_to_check_accessibility_overlay),
                            fontSize = 12.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                    StatusPillBadge(I18n.s(R.string.fix), HyperAmber)
                }
            }
        }

        // Hero Connection Card
        val (badgeLabel, badgeColor, headline, summary) = when {
            !st.connected -> QuadHero(
                I18n.s(R.string.not_active),
                HyperRed,
                I18n.s(R.string.daemon_not_running),
                I18n.s(R.string.activate_via_on_device_wireless),
            )
            st.mirrorMode == 1 && st.extId > 0 -> QuadHero(
                I18n.s(R.string.mirroring),
                HyperPurple,
                I18n.s(R.string.native_mirror_display, st.extId),
                I18n.s(R.string.external_output_hz, st.physW, st.physH, st.physFps.roundToInt(), BridgeClient.mirrorSideModeLabel(st.mirrorSideMode)),
            )
            st.vdId > 0 -> QuadHero(
                I18n.s(R.string.extended),
                HyperGreen,
                I18n.s(R.string.dex_extended_desktop_display, st.vdId),
                I18n.s(R.string.render_dpi_physical_hz, st.virtW, st.virtH, BridgeClient.rotationLabel(st.virtRot), st.virtDpi, st.physW, st.physH, st.physFps.roundToInt()),
            )
            else -> QuadHero(
                I18n.s(R.string.standby),
                HyperBlue,
                I18n.s(R.string.online_no_display_yet),
                I18n.s(R.string.saved_preset_dpi_starts_automatically, st.virtW, st.virtH, st.virtDpi),
            )
        }

        Card(
            cornerRadius = 20.dp,
            insideMargin = PaddingValues(18.dp),
            pressFeedbackType = PressFeedbackType.Sink,
            showIndication = true,
            onClick = {
                if (!st.connected) {
                    userSkippedActivation = false
                    openActivationSheet()
                } else {
                    showDiagSheet = true
                }
            },
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = headline,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                StatusPillBadge(label = badgeLabel, dotColor = badgeColor)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = summary,
                fontSize = 13.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )

            if (st.connected && st.injectStatus == -1) {
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(HyperRed.copy(alpha = 0.14f))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = I18n.s(R.string.tap_injection_blocked_enable_usb),
                        fontSize = 12.sp,
                        color = HyperRed,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            if (!st.connected) {
                TextButton(
                    text = I18n.s(R.string.activate_background_service_now),
                    onClick = {
                        userSkippedActivation = false
                        openActivationSheet()
                    },
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TextButton(
                        text = I18n.s(R.string.diagnostics),
                        onClick = { showDiagSheet = true },
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        text = I18n.s(R.string.refresh_render),
                        onClick = {
                            Thread {
                                BridgeClient.rebuild()
                                runOnUiThread {
                                    Toast.makeText(this@MainActivity, I18n.s(R.string.extended_render_pipeline_rebuilt), Toast.LENGTH_SHORT).show()
                                    refreshAllState(false)
                                }
                            }.start()
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Output Mode Switcher
        SmallTitle(I18n.s(R.string.output_mode), insideMargin = PaddingValues(horizontal = 6.dp, vertical = 2.dp))
        TabRowWithContour(
            tabs = listOf(I18n.s(R.string.dex_extended_desktop), I18n.s(R.string.native_mirroring)),
            selectedTabIndex = if (st.mirrorMode == BridgeClient.MIRROR_MODE_MIRROR) 1 else 0,
            onTabSelected = { idx ->
                val targetMode = if (idx == 1) BridgeClient.MIRROR_MODE_MIRROR else BridgeClient.MIRROR_MODE_DEX
                displaySubTab = idx
                switchOutputMode(targetMode)
            },
            modifier = Modifier.fillMaxWidth(),
        )

        // 2x2 HyperOS Quick Action Bento Tiles
        SmallTitle(I18n.s(R.string.quick_controls), insideMargin = PaddingValues(horizontal = 6.dp, vertical = 2.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val routeExt = st.connected && st.inputToExt == 1
            HyperBentoTile(
                title = I18n.s(R.string.input_routing),
                subtitle = if (!st.connected) I18n.s(R.string.connect_to_switch) else if (routeExt) I18n.s(R.string.to_external_screen) else I18n.s(R.string.to_main_screen),
                icon = ExtVectorIcons.RouteSwap,
                active = routeExt,
                onClick = {
                    Thread {
                        val next = BridgeClient.toggleInput()
                        runOnUiThread {
                            if (next >= 0) {
                                Toast.makeText(
                                    this@MainActivity,
                                    if (next == 1) I18n.s(R.string.keyboard_mouse_switched_to_extended) else I18n.s(R.string.keyboard_mouse_switched_to_main),
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                            BridgeService.refreshFromReceiver(this@MainActivity)
                            refreshAllState(false)
                        }
                    }.start()
                },
                modifier = Modifier.weight(1f),
            )

            HyperBentoTile(
                title = I18n.s(R.string.large_touchpad),
                subtitle = I18n.s(R.string.gestures_keyboard),
                icon = ExtVectorIcons.Touchpad,
                active = false,
                onClick = { launchOnDisplay0(TouchpadActivity::class.java) },
                modifier = Modifier.weight(1f),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            HyperBentoTile(
                title = if (screenDimmed) I18n.s(R.string.restore_screen) else I18n.s(R.string.blackout),
                subtitle = if (screenDimmed) I18n.s(R.string.or_double_tap_the_main) else I18n.s(R.string.dim_main_screen),
                icon = ExtVectorIcons.MoonDim,
                active = screenDimmed,
                onClick = {
                    BridgeService.toggleBlackoutFromUi(this@MainActivity)
                    handler.postDelayed({ refreshAllState(false) }, 160L)
                },
                modifier = Modifier.weight(1f),
            )

            if (st.mirrorMode == BridgeClient.MIRROR_MODE_MIRROR) {
                HyperBentoTile(
                    title = I18n.s(R.string.direct_control),
                    subtitle = I18n.s(R.string.touch_control_the_mirror_sidebar),
                    icon = ExtVectorIcons.SidePanel,
                    active = false,
                    activeColor = HyperPurple,
                    onClick = { launchOnDisplay0(SideControlActivity::class.java) },
                    modifier = Modifier.weight(1f),
                )
            } else {
                HyperBentoTile(
                    title = I18n.s(R.string.open_desktop),
                    subtitle = I18n.s(R.string.launcher_on_display),
                    icon = ExtVectorIcons.MonitorDex,
                    active = false,
                    onClick = {
                        Thread { BridgeClient.relaunchLauncher() }.start()
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        if (showJumpCard) {
            val isMirror = (st.mirrorMode == BridgeClient.MIRROR_MODE_MIRROR)
            Card {
                ArrowPreference(
                    title = if (isMirror) I18n.s(R.string.configure_mirror_layout_integrated_sideb) else I18n.s(R.string.adjust_resolution_dpi_rotation),
                    summary = if (isMirror) {
                        I18n.s(R.string.info_cards_enabled, BridgeClient.mirrorSideModeLabel(mirrorSideMode), mirrorPresets.size)
                    } else {
                        I18n.s(R.string.canvas_dpi, selW, selH, selDpi, BridgeClient.rotationLabel(selRot))
                    },
                    onClick = {
                        displaySubTab = if (isMirror) 1 else 0
                        navTab = 1
                    },
                )
            }
        }
    }

    private data class QuadHero(
        val badge: String,
        val color: Color,
        val title: String,
        val summary: String,
    )

    @Composable
    private fun DisplayAndSidebarPage(contentPadding: PaddingValues) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    TabRowWithContour(
                        tabs = listOf(I18n.s(R.string.dex_settings), I18n.s(R.string.native_mirror_sidebar)),
                        selectedTabIndex = displaySubTab,
                        onTabSelected = { displaySubTab = it },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (displaySubTab == 0) {
                        DexConfigSection()
                    } else {
                        MirrorConfigSection()
                    }
                }
            }
        }
    }

    @Composable
    private fun DexConfigSection() {
        val presetIdx = remember(selW, selH) {
            val idx = RES_PRESETS.indexOfFirst { (pw, ph) ->
                (pw == selW && ph == selH) || (pw == selH && ph == selW)
            }
            if (idx >= 0) idx else RES_DROPDOWN_LABELS.lastIndex
        }
        val minPx = minOf(selW, selH)
        val swDp = (minPx * 160f / selDpi.coerceAtLeast(80)).roundToInt()
        val isTabletSw = swDp >= 600

        SmallTitle(I18n.s(R.string.desktop_render_canvas_scaling), insideMargin = PaddingValues(horizontal = 6.dp, vertical = 2.dp))
        Card {
            OverlayDropdownPreference(
                title = I18n.s(R.string.render_resolution_preset),
                summary = I18n.s(R.string.current_4k_supersamples_for_sharpness, selW, selH),
                items = RES_DROPDOWN_LABELS,
                selectedIndex = presetIdx,
                onSelectedIndexChange = { idx ->
                    if (idx in RES_PRESETS.indices) {
                        suppressDaemonSyncUntilMs = android.os.SystemClock.uptimeMillis() + 2500L
                        val (pw, ph) = RES_PRESETS[idx]
                        val portrait = (selRot and 1) == 1
                        selW = if (portrait) ph else pw
                        selH = if (portrait) pw else ph
                        selPhysModeId = -1
                    } else {
                        showCustomResDialog = true
                    }
                },
            )
            SectionLine()
            ArrowPreference(
                title = I18n.s(R.string.custom_size_orientation_swap),
                summary = "${selW} × ${selH} px",
                onClick = { showCustomResDialog = true },
            )
            SectionLine()
            OverlayDropdownPreference(
                title = I18n.s(R.string.output_desktop_rotation),
                summary = I18n.s(R.string.for_a_portrait_mounted_display),
                items = ROT_LABELS,
                selectedIndex = selRot.coerceIn(0, 3),
                onSelectedIndexChange = { nextRot ->
                    suppressDaemonSyncUntilMs = android.os.SystemClock.uptimeMillis() + 2500L
                    selRot = nextRot
                    val wantPortrait = (nextRot and 1) == 1
                    if ((wantPortrait && selW > selH) || (!wantPortrait && selH > selW)) {
                        val tmp = selW
                        selW = selH
                        selH = tmp
                    }
                    if (BridgeClient.getService() != null) {
                        applyChosenDexConfig()
                    }
                },
            )
            SectionLine()
            SliderPreference(
                title = I18n.s(R.string.ui_density_dpi),
                summary = I18n.s(R.string.effective_smallest_width_sw_dp, swDp, if (isTabletSw) I18n.s(R.string.tablet_large_screen_layout_sw) else I18n.s(R.string.compact_layout_lower_the_dpi)),
                value = selDpi.coerceIn(100, 320).toFloat(),
                valueRange = 100f..320f,
                valueText = "${selDpi} dpi",
                showKeyPoints = true,
                keyPoints = listOf(120f, 160f, 200f, 240f, 280f),
                onValueChange = { v ->
                    selDpi = ((v / 4f).roundToInt() * 4).coerceIn(100, 320)
                },
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                DPI_QUICK_PRESETS.forEach { d ->
                    val active = (selDpi == d)
                    TextButton(
                        text = "$d",
                        onClick = { selDpi = d },
                        colors = if (active) ButtonDefaults.textButtonColorsPrimary() else ButtonDefaults.textButtonColors(),
                        insideMargin = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            if (physNotice.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(HyperAmber.copy(alpha = 0.14f))
                        .padding(12.dp),
                ) {
                    Text(physNotice, fontSize = 12.sp, color = HyperAmber)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TextButton(
                    text = I18n.s(R.string.apply_display_settings),
                    onClick = { applyChosenDexConfig() },
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                    modifier = Modifier.weight(1.25f),
                )
                TextButton(
                    text = I18n.s(R.string.reset_to_recommended),
                    onClick = { applyMonitorRecommendedDefault() },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        SmallTitle(I18n.s(R.string.quick_presets_hardware_signal), insideMargin = PaddingValues(horizontal = 6.dp, vertical = 2.dp))
        Card {
            ArrowPreference(
                title = I18n.s(R.string.recommended_for_phones_1080p_landscape),
                summary = I18n.s(R.string.set_1920_1080_240dpi_in),
                onClick = {
                    selW = 1920
                    selH = 1080
                    selDpi = 240
                    selFps = 60f
                    selRot = 0
                    selPhysModeId = -1
                    applyChosenDexConfig()
                },
            )
            SectionLine()
            ArrowPreference(
                title = I18n.s(R.string.physical_signal_target_refresh_rate),
                summary = I18n.s(R.string.target_hz_view_the_display, selFps.toInt()),
                onClick = { showEdidSheet = true },
            )
        }
    }

    @Composable
    private fun MirrorConfigSection() {
        SmallTitle(I18n.s(R.string.picture_alignment_integrated_sidebar_lay), insideMargin = PaddingValues(horizontal = 6.dp, vertical = 2.dp))
        MirrorLayoutSelectorGrid(
            selectedMode = mirrorSideMode,
            onSelectMode = { mode ->
                suppressDaemonSyncUntilMs = android.os.SystemClock.uptimeMillis() + 1800L
                mirrorSideMode = mode
                Thread {
                    val applied = BridgeClient.setMirrorSideMode(mode)
                    runOnUiThread {
                        val finalMode = if (applied >= 0) applied else mode
                        mirrorSideMode = finalMode
                        Toast.makeText(
                            this@MainActivity,
                            I18n.s(R.string.mirror_layout, BridgeClient.mirrorSideModeLabel(finalMode)),
                            Toast.LENGTH_SHORT,
                        ).show()
                        BridgeService.refreshFromReceiver(this@MainActivity)
                        refreshAllState(false)
                    }
                }.start()
            },
        )

        SmallTitle(I18n.s(R.string.sidebar_widgets_info_cards), insideMargin = PaddingValues(horizontal = 6.dp, vertical = 2.dp))
        Card {
            ArrowPreference(
                title = I18n.s(R.string.open_direct_control_panel),
                summary = I18n.s(R.string.control_the_external_sidebar_and),
                onClick = { launchOnDisplay0(SideControlActivity::class.java) },
            )
            SectionLine()
            ArrowPreference(
                title = I18n.s(R.string.sidebar_widget_slot_1),
                summary = widgetSlot0Label ?: I18n.s(R.string.not_bound_tap_to_embed),
                onClick = { openWidgetSlotSheet(0) },
            )
            SectionLine()
            ArrowPreference(
                title = I18n.s(R.string.sidebar_widget_slot_2),
                summary = widgetSlot1Label ?: I18n.s(R.string.not_bound_tap_to_embed_2),
                onClick = { openWidgetSlotSheet(1) },
            )
            SectionLine()
            ArrowPreference(
                title = I18n.s(R.string.manage_sidebar_info_cards),
                summary = I18n.s(R.string.enabled_cards, mirrorPresets.size, mirrorPresets.take(3).joinToString(I18n.s(R.string.comma)) { BridgeClient.mirrorPresetTitle(it) }),
                onClick = { showPresetMgrSheet = true },
            )
            SectionLine()
            ArrowPreference(
                title = I18n.s(R.string.edit_quick_desktop_note),
                summary = mirrorMemoPreview.ifBlank { I18n.s(R.string.tap_to_write_a_to) },
                onClick = { showMemoDialog = true },
            )
        }

        SmallTitle(I18n.s(R.string.external_screen_theme_mouse_feel), insideMargin = PaddingValues(horizontal = 6.dp, vertical = 2.dp))
        Card {
            val themeIdx = BridgeClient.MIRROR_THEME_KEYS.indexOf(mirrorThemeId).coerceAtLeast(0)
            OverlayDropdownPreference(
                title = I18n.s(R.string.external_screen_background_text_theme),
                summary = I18n.s(R.string.switch_the_integrated_sidebar_colour),
                items = BridgeClient.MIRROR_THEME_TITLES.toList(),
                selectedIndex = themeIdx,
                onSelectedIndexChange = { idx ->
                    val key = BridgeClient.MIRROR_THEME_KEYS[idx]
                    if (key == "custom") {
                        showCustomColorDialog = true
                    } else {
                        BridgeService.setMirrorThemeId(this@MainActivity, key)
                        mirrorThemeId = key
                    }
                },
            )
            SectionLine()
            OverlayDropdownPreference(
                title = I18n.s(R.string.cross_screen_mouse_sensitivity),
                summary = I18n.s(R.string.pointer_speed_when_an_external),
                items = BridgeClient.MIRROR_SPEED_LABELS.toList(),
                selectedIndex = mirrorSpeedIdx.coerceIn(0, BridgeClient.MIRROR_SPEED_LABELS.lastIndex),
                onSelectedIndexChange = { idx ->
                    BridgeService.setMirrorCursorSpeedIdx(this@MainActivity, idx)
                    mirrorSpeedIdx = idx
                },
            )
        }
    }

    @Composable
    private fun AppRulesPage(contentPadding: PaddingValues) {
        var searchQuery by remember { mutableStateOf("") }
        val modeOptions = remember {
            listOf(
                I18n.s(R.string.system_default),
                I18n.s(R.string.force_landscape_fullscreen),
                I18n.s(R.string.portrait_centred),
            )
        }

        if (!daemonStatus.connected) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Card(insideMargin = PaddingValues(18.dp)) {
                    Text(
                        text = I18n.s(R.string.activate_the_extbridge_core_service),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = I18n.s(R.string.the_daemon_keeps_per_app),
                        fontSize = 13.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    Spacer(Modifier.height(14.dp))
                    TextButton(
                        text = I18n.s(R.string.activate_service_now),
                        onClick = {
                            userSkippedActivation = false
                            openActivationSheet()
                        },
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            return
        }

        val customCount = appRuleItems.count { it.mode > 0 }
        val filtered = remember(appRuleItems.toList(), searchQuery) {
            val q = searchQuery.trim().lowercase(Locale.ROOT)
            if (q.isEmpty()) appRuleItems.toList()
            else appRuleItems.filter {
                it.label.lowercase(Locale.ROOT).contains(q) ||
                    it.pkg.lowercase(Locale.ROOT).contains(q)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                ExtTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = I18n.s(R.string.search_by_app_name_or),
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            imageVector = ExtVectorIcons.SearchLens,
                            contentDescription = null,
                            modifier = Modifier.padding(start = 12.dp).size(18.dp),
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (appRulesLoading) I18n.s(R.string.loading_installed_apps) else I18n.s(R.string.apps_custom, appRuleItems.size, customCount),
                        fontSize = 12.5.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    if (customCount > 0) {
                        TextButton(
                            text = I18n.s(R.string.reset_all),
                            insideMargin = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            onClick = {
                                Thread {
                                    BridgeClient.resetAllAppModes()
                                    runOnUiThread {
                                        for (i in appRuleItems.indices) {
                                            val old = appRuleItems[i]
                                            if (old.mode != 0) appRuleItems[i] = old.copy(mode = 0)
                                        }
                                        BridgeService.refreshFromReceiver(this@MainActivity)
                                        Toast.makeText(this@MainActivity, I18n.s(R.string.all_apps_reset_to_system), Toast.LENGTH_SHORT).show()
                                    }
                                }.start()
                            },
                        )
                    }
                }
            }

            items(filtered, key = { it.pkg }) { item ->
                Card {
                    OverlayDropdownPreference(
                        title = item.label,
                        summary = item.pkg,
                        items = modeOptions,
                        selectedIndex = item.mode.coerceIn(0, 2),
                        startAction = if (item.icon != null) {
                            {
                                Image(
                                    bitmap = item.icon,
                                    contentDescription = item.label,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp)),
                                )
                            }
                        } else null,
                        onSelectedIndexChange = { nextMode ->
                            if (nextMode != item.mode) {
                                val idx = appRuleItems.indexOfFirst { it.pkg == item.pkg }
                                if (idx >= 0) {
                                    appRuleItems[idx] = appRuleItems[idx].copy(mode = nextMode)
                                }
                                Thread {
                                    BridgeClient.setAppMode(item.pkg, nextMode, true)
                                    runOnUiThread {
                                        BridgeService.refreshFromReceiver(this@MainActivity)
                                        Toast.makeText(
                                            this@MainActivity,
                                            I18n.s(R.string.label_value_pair, item.label, BridgeClient.appModeLabel(nextMode)),
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    }
                                }.start()
                            }
                        },
                    )
                }
            }
        }
    }

    @Composable
    private fun SettingsPage(contentPadding: PaddingValues) {
        val grantedCount = listOf(notifGranted, overlayGranted, a11yGranted).count { it }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SmallTitle(I18n.s(R.string.appearance), insideMargin = PaddingValues(horizontal = 6.dp, vertical = 2.dp))
            Card {
                OverlayDropdownPreference(
                    title = I18n.s(R.string.theme),
                    summary = I18n.s(R.string.switch_between_xiaomi_hyperos_light),
                    items = ExtThemePrefs.THEME_LABELS,
                    selectedIndex = themeModeIdx,
                    onSelectedIndexChange = { idx ->
                        themeModeIdx = idx
                        ExtThemePrefs.setThemeModeIndex(this@MainActivity, idx)
                    },
                )
                if (I18n.canChooseLanguage()) {
                    OverlayDropdownPreference(
                        title = I18n.s(R.string.language),
                        summary = I18n.s(R.string.language_summary),
                        items = I18n.languageLabels().toList(),
                        selectedIndex = I18n.languageIndex(this@MainActivity),
                        onSelectedIndexChange = { idx -> I18n.setLanguageIndex(this@MainActivity, idx) },
                    )
                }
            }

            SmallTitle(I18n.s(R.string.extended_desktop_behaviour), insideMargin = PaddingValues(horizontal = 6.dp, vertical = 2.dp))
            Card {
                SwitchPreference(
                    title = I18n.s(R.string.auto_hide_dock),
                    summary = I18n.s(R.string.hides_the_bottom_dock_when),
                    checked = dockAutoHide,
                    onCheckedChange = { next ->
                        dockAutoHide = next
                        BridgeService.setDockAutoHideEnabled(this@MainActivity, next)
                    },
                )
                SectionLine()
                SwitchPreference(
                    title = I18n.s(R.string.dex_landscape_large_screen_default),
                    summary = I18n.s(R.string.apps_open_on_the_extended),
                    checked = daemonStatus.fullscreenPolicy == 1,
                    enabled = daemonStatus.connected,
                    onCheckedChange = { want ->
                        Thread {
                            BridgeClient.setFullscreenPolicy(if (want) 1 else 0)
                            runOnUiThread {
                                BridgeService.refreshFromReceiver(this@MainActivity)
                                refreshAllState(false)
                            }
                        }.start()
                    },
                )
            }

            SmallTitle(I18n.s(R.string.daemon_permission_health), insideMargin = PaddingValues(horizontal = 6.dp, vertical = 2.dp))
            Card {
                ArrowPreference(
                    title = I18n.s(R.string.activate_reconnect_core_daemon),
                    summary = if (daemonStatus.connected) I18n.s(R.string.online_tap_for_wireless_debugging) else I18n.s(R.string.not_connected_tap_to_activate),
                    onClick = {
                        userSkippedActivation = false
                        openActivationSheet()
                    },
                )
                SectionLine()
                SwitchPreference(
                    title = I18n.s(R.string.try_shizuku_activation_at_launch),
                    summary = I18n.s(R.string.silently_starts_the_daemon_when),
                    checked = autoShizukuEnabled,
                    onCheckedChange = { next ->
                        autoShizukuEnabled = next
                        AdbBootstrap.setAutoShizukuEnabled(this@MainActivity, next)
                    },
                )
                SectionLine()
                SwitchPreference(
                    title = I18n.s(R.string.try_root_activation_at_launch),
                    summary = I18n.s(R.string.silently_starts_the_daemon_when_2),
                    checked = autoRootEnabled,
                    onCheckedChange = { next ->
                        autoRootEnabled = next
                        AdbBootstrap.setAutoRootEnabled(this@MainActivity, next)
                    },
                )
                SectionLine()
                SwitchPreference(
                    title = I18n.s(R.string.turn_off_wireless_debugging_after),
                    summary = I18n.s(R.string.turns_off_system_wireless_debugging),
                    checked = autoCloseWifiAdbEnabled,
                    onCheckedChange = { next ->
                        autoCloseWifiAdbEnabled = next
                        AdbBootstrap.setAutoCloseWifiAdbEnabled(this@MainActivity, next)
                    },
                )
                SectionLine()
                ArrowPreference(
                    title = I18n.s(R.string.permission_health_check),
                    summary = if (grantedCount == 3) I18n.s(R.string.notifications_overlay_accessibility_3_3) else I18n.s(R.string.s_3_ready_tap_to_grant, grantedCount),
                    onClick = { openPermDialog(isDevGate = false) },
                )
                SectionLine()
                ArrowPreference(
                    title = I18n.s(R.string.allow_restricted_settings_unlocks_the),
                    summary = I18n.s(R.string.open_the_top_right_menu),
                    onClick = { openAppDetailsForRestricted(PERM_MODE_NONE) },
                )
                SectionLine()
                ArrowPreference(
                    title = I18n.s(R.string.connection_render_diagnostics),
                    summary = I18n.s(R.string.view_physical_virtual_display_ids),
                    onClick = { showDiagSheet = true },
                )
            }

            Spacer(Modifier.height(4.dp))
            TextButton(
                text = I18n.s(R.string.stop_background_service_and_quit),
                onClick = {
                    Toast.makeText(this@MainActivity, I18n.s(R.string.stopping_the_extbridge_daemon_and), Toast.LENGTH_SHORT).show()
                    BridgeService.stopAllAndExit(this@MainActivity)
                },
                colors = ButtonDefaults.textButtonColors(
                    color = HyperRed.copy(alpha = 0.14f),
                    textColor = HyperRed,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
                }
            }
        }
    }

    @Composable
    private fun SectionLine() {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(0.6.dp)
                .background(MiuixTheme.colorScheme.dividerLine),
        )
    }

    @Composable
    private fun AllOverlays() {
        DiagnosticsSheet(
            show = showDiagSheet,
            status = daemonStatus,
            onRebuild = {
                Thread { BridgeClient.rebuild() }.start()
                Toast.makeText(this, I18n.s(R.string.render_rebuild_command_sent), Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showDiagSheet = false },
        )

        ActivationSheet(
            show = showActivationSheet,
            initialTab = activationInitTab,
            hasSuHint = hasSuHint,
            autoRootEnabled = autoRootEnabled,
            onAutoRootChange = { next ->
                autoRootEnabled = next
                AdbBootstrap.setAutoRootEnabled(this, next)
            },
            shizukuAlive = shizukuAlive,
            shizukuGranted = shizukuGranted,
            shizukuInstalled = shizukuInstalled,
            shizukuRationale = shizukuRationale,
            shizukuSummary = shizukuSummary,
            autoShizukuEnabled = autoShizukuEnabled,
            onAutoShizukuChange = { next ->
                autoShizukuEnabled = next
                AdbBootstrap.setAutoShizukuEnabled(this, next)
            },
            mdnsHint = mdnsHint,
            pairHost = pairHost,
            onPairHostChange = {
                pairHost = it
                hostEdited = true
            },
            pairPort = pairPort,
            onPairPortChange = {
                pairPort = it
                pairPortEdited = true
            },
            pairCode = pairCode,
            onPairCodeChange = { pairCode = it },
            connPort = connPort,
            onConnPortChange = {
                connPort = it
                connPortEdited = true
            },
            actStatusText = actStatusText,
            actStatusColor = actStatusColor,
            working = actWorking,
            pcAdbCommand = remember { AdbBootstrap.buildPcAdbCommand() },
            onSelectWirelessTab = { startMdnsDiscovery() },
            onRefreshShizuku = { refreshShizukuUiState() },
            onRunOrAuthShizuku = { triggerShizukuAuthOrRun() },
            onOpenShizukuApp = {
                if (!ShizukuBootstrap.openShizukuAppOrWebsite(this)) {
                    Toast.makeText(this, I18n.s(R.string.opened_the_shizuku_website), Toast.LENGTH_SHORT).show()
                }
            },
            onRunRoot = { triggerRootActivation() },
            onOpenDevOptions = { openDeveloperOptionsWithGate() },
            onSendPairNotif = {
                if (ensureNotifPermAndShowPairNotif()) {
                    Toast.makeText(this, I18n.s(R.string.pairing_notification_sent_pull_it), Toast.LENGTH_LONG).show()
                }
            },
            onRunWirelessPair = { triggerWirelessPair() },
            onRunWirelessConnect = { triggerWirelessConnect() },
            onCopyAdbCmd = {
                val cmd = AdbBootstrap.buildPcAdbCommand()
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.setPrimaryClip(ClipData.newPlainText("extbridge_adb", cmd))
                Toast.makeText(this, I18n.s(R.string.adb_activation_command_copied_to), Toast.LENGTH_SHORT).show()
            },
            onSkip = {
                userSkippedActivation = true
                showActivationSheet = false
                AdbBootstrap.stopDiscovery()
            },
        )

        PermissionChecklistDialog(
            show = showPermDialog,
            isDevGate = permDialogIsDevGate,
            notifOk = notifGranted,
            overlayOk = overlayGranted,
            a11yOk = a11yGranted,
            onGrantNotif = {
                requestNotifOrOpenSettings(if (permDialogIsDevGate) REQ_NOTIF_DEV_GATE else REQ_NOTIF_STARTUP)
            },
            onGrantOverlay = {
                openOverlayPermissionSettings(if (permDialogIsDevGate) PERM_MODE_DEV_GATE else PERM_MODE_STARTUP)
            },
            onGrantA11y = {
                openAccessibilitySettings(if (permDialogIsDevGate) PERM_MODE_DEV_GATE else PERM_MODE_STARTUP)
            },
            onOpenRestricted = {
                openAppDetailsForRestricted(if (permDialogIsDevGate) PERM_MODE_DEV_GATE else PERM_MODE_STARTUP)
            },
            onSkipOrContinue = {
                if (notifGranted && overlayGranted && a11yGranted) {
                    if (permDialogIsDevGate) completeDevGateAndLaunch() else completeStartupPerms(true)
                } else if (permDialogIsDevGate) {
                    pendingPermMode = PERM_MODE_NONE
                    showPermDialog = false
                    showDevGuideOrLaunchNow(forceDirect = true)
                } else {
                    completeStartupPerms(false)
                }
            },
        )

        DevOptionsGuideDialog(
            show = showDevGuideDialog,
            onConfirm = {
                showDevGuideDialog = false
                launchDeveloperOptionsNow()
            },
            onDismiss = { showDevGuideDialog = false },
        )

        CustomResolutionDialog(
            show = showCustomResDialog,
            initialW = selW,
            initialH = selH,
            onApply = { cw, ch ->
                selW = cw
                selH = ch
                selPhysModeId = -1
                if (BridgeClient.getService() != null) {
                    applyChosenDexConfig()
                }
            },
            onDismiss = { showCustomResDialog = false },
        )

        EdidAndRefreshSheet(
            show = showEdidSheet,
            selectedFps = selFps,
            modesRaw = daemonStatus.modesRaw,
            selectedPhysModeId = selPhysModeId,
            onSelectFps = { fps ->
                selFps = fps
                selPhysModeId = -1
                if (BridgeClient.getService() != null) {
                    applyChosenDexConfig()
                }
            },
            onSelectPhysMode = { modeId, pw, ph, pfps ->
                selPhysModeId = modeId
                val portrait = (selRot and 1) == 1
                selW = if (portrait) ph else pw
                selH = if (portrait) pw else ph
                selFps = pfps
                applyChosenDexConfig()
            },
            onDismiss = { showEdidSheet = false },
        )

        MirrorPresetManagerSheet(
            show = showPresetMgrSheet,
            slots = mirrorPresets.toList(),
            onUpdateSlots = { next ->
                BridgeService.setMirrorPresetSlots(this, next)
                mirrorPresets.clear()
                mirrorPresets.addAll(BridgeService.getMirrorPresetSlots(this))
            },
            onEditMemo = { showMemoDialog = true },
            onResetDefault = {
                BridgeService.setMirrorPresetSlots(this, null)
                mirrorPresets.clear()
                mirrorPresets.addAll(BridgeService.getMirrorPresetSlots(this))
                Toast.makeText(this, I18n.s(R.string.restored_the_7_default_sidebar), Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showPresetMgrSheet = false },
        )

        MirrorMemoDialog(
            show = showMemoDialog,
            initialText = mirrorMemoPreview,
            onSave = { txt ->
                BridgeService.setMirrorMemoText(this, txt)
                mirrorMemoPreview = BridgeService.getMirrorMemoText(this)
                Toast.makeText(this, I18n.s(R.string.note_synced_to_the_external), Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showMemoDialog = false },
        )

        CustomMirrorColorDialog(
            show = showCustomColorDialog,
            initialColorInt = BridgeService.getMirrorCustomBg(this),
            onApplyColor = { colorInt ->
                BridgeService.setMirrorCustomBg(this, colorInt)
                mirrorThemeId = "custom"
                Toast.makeText(this, I18n.s(R.string.custom_external_screen_colours_applied), Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showCustomColorDialog = false },
        )

        MirrorWidgetSlotSheet(
            show = showWidgetSheet,
            slotIndex = activeWidgetSlot,
            boundWidgetLabel = if (activeWidgetSlot == 0) widgetSlot0Label else widgetSlot1Label,
            currentRatioIdx = if (activeWidgetSlot == 0) widgetSlot0Ratio else widgetSlot1Ratio,
            candidates = widgetCandidates.toList(),
            loading = widgetLoading,
            onChangeRatio = { rIdx ->
                BridgeService.setMirrorWidgetRatio(this, activeWidgetSlot, rIdx)
                syncLocalPrefsToState()
            },
            onClearWidget = {
                BridgeService.setMirrorWidgetId(this, activeWidgetSlot, -1)
                syncLocalPrefsToState()
                Toast.makeText(this, I18n.s(R.string.slot_widget_cleared, activeWidgetSlot + 1), Toast.LENGTH_SHORT).show()
            },
            onPickCandidate = { info -> bindChosenMirrorWidget(activeWidgetSlot, info) },
            onDismiss = { showWidgetSheet = false },
        )
    }

    // --- Actions & Business Logic ---

    private fun launchOnDisplay0(cls: Class<*>) {
        runCatching {
            val opts = ActivityOptions.makeBasic().setLaunchDisplayId(0)
            startActivity(Intent(this, cls), opts.toBundle())
        }.onFailure {
            startActivity(Intent(this, cls))
        }
    }

    private fun switchOutputMode(mode: Int) {
        Thread {
            val applied = BridgeClient.setMirrorMode(mode)
            val m = if (applied >= 0) applied else mode
            runOnUiThread {
                Toast.makeText(this, I18n.s(R.string.switched_to, BridgeClient.mirrorModeLabel(m)), Toast.LENGTH_SHORT).show()
                BridgeService.refreshFromReceiver(this)
                refreshAllState(false)
            }
        }.start()
    }

    private fun applyChosenDexConfig() {
        suppressDaemonSyncUntilMs = android.os.SystemClock.uptimeMillis() + 2500L
        val w = selW
        val h = selH
        val dpi = selDpi
        val fps = selFps
        val physId = selPhysModeId
        val rot = selRot
        Thread {
            val res = BridgeClient.applyConfigDetailed(w, h, dpi, fps, physId, rot)
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                if (!res.ok) {
                    physNotice = ""
                    Toast.makeText(this, I18n.s(R.string.apply_failed_activate_the_background), Toast.LENGTH_SHORT).show()
                } else if (res.physResult == -1 && res.physW > 0) {
                    physNotice = I18n.s(R.string.canvas_set_to_the_display, w, h, fps.roundToInt(), res.physW, res.physH, res.physFps.roundToInt())
                    Toast.makeText(this, physNotice, Toast.LENGTH_LONG).show()
                } else if ((res.physResult == -2 || res.physResult == -3) && res.physW > 0) {
                    physNotice = I18n.s(R.string.canvas_set_to_firmware_locks, w, h, res.physW, res.physH, res.physFps.roundToInt())
                    Toast.makeText(this, physNotice, Toast.LENGTH_LONG).show()
                } else {
                    physNotice = ""
                    val physNote = if (res.physW > 0) I18n.s(R.string.physical_hz, res.physW, res.physH, res.physFps.roundToInt()) else ""
                    Toast.makeText(
                        this,
                        I18n.s(R.string.applied_dpi, w, h, BridgeClient.rotationLabel(rot), dpi, physNote),
                        Toast.LENGTH_SHORT,
                    ).show()
                }
                BridgeService.refreshFromReceiver(this)
                refreshAllState(false)
            }
        }.start()
    }

    private fun applyMonitorRecommendedDefault() {
        var bestModeId = -1
        var bestW = 0
        var bestH = 0
        var bestFps = 60f

        val raw = daemonStatus.modesRaw
        if (raw.isNotBlank()) {
            val items = raw.split(";").mapNotNull { entry ->
                val kv = entry.split(":")
                if (kv.size != 2) return@mapNotNull null
                val id = kv[0].toIntOrNull() ?: return@mapNotNull null
                val rf = kv[1].split("@")
                if (rf.size != 2) return@mapNotNull null
                val wh = rf[0].split("x")
                if (wh.size != 2) return@mapNotNull null
                val pw = wh[0].toIntOrNull() ?: return@mapNotNull null
                val ph = wh[1].toIntOrNull() ?: return@mapNotNull null
                val pf = rf[1].toFloatOrNull() ?: 60f
                if (maxOf(pw, ph) < 640 || minOf(pw, ph) < 480) return@mapNotNull null
                Triple(id, pw to ph, pf)
            }
            val has50Plus = items.any { it.third >= 49.5f }
            var bestArea = -1L
            var bestFpsScore = -1f
            for ((id, wh, pf) in items) {
                if (has50Plus && pf < 49.5f) continue
                val area = wh.first.toLong() * wh.second.toLong()
                val fpsScore = pf.coerceAtMost(120f)
                if (area > bestArea || (area == bestArea && fpsScore > bestFpsScore + 0.2f)) {
                    bestArea = area
                    bestFpsScore = fpsScore
                    bestModeId = id
                    bestW = wh.first
                    bestH = wh.second
                    bestFps = pf
                }
            }
        }

        if (bestW <= 0 || bestH <= 0) {
            if (lastPhysW >= 640 && lastPhysH >= 480) {
                bestW = lastPhysW
                bestH = lastPhysH
                bestFps = lastPhysFps
            } else {
                bestW = 2560
                bestH = 1440
                bestFps = 60f
            }
        }

        val minEdge = minOf(bestW, bestH)
        val recDpi = when {
            minEdge >= 2000 -> 320
            minEdge >= 1360 -> 240
            minEdge >= 1000 -> 200
            else -> 160
        }

        selW = bestW
        selH = bestH
        selDpi = recDpi
        selFps = bestFps
        selRot = 0
        selPhysModeId = bestModeId
        applyChosenDexConfig()
    }

    private fun openActivationSheet() {
        hostEdited = false
        pairPortEdited = false
        connPortEdited = false
        pairHost = AdbBootstrap.getLocalIpv4()
        hasSuHint = AdbBootstrap.hasSuBinaryHint()
        autoShizukuEnabled = AdbBootstrap.isAutoShizukuEnabled(this)
        autoRootEnabled = AdbBootstrap.isAutoRootEnabled(this)
        refreshShizukuUiState()
        activationInitTab = when {
            shizukuAlive || autoShizukuEnabled -> 1
            hasSuHint || autoRootEnabled -> 2
            shizukuInstalled -> 1
            else -> 0
        }
        actStatusText = ""
        showActivationSheet = true
        if (activationInitTab == 0) {
            startMdnsDiscovery()
        }
    }

    private fun triggerShizukuAuthOrRun() {
        if (actWorking) return
        refreshShizukuUiState()
        if (!shizukuAlive) {
            actStatusColor = HyperRed
            actStatusText = I18n.s(R.string.no_running_shizuku_service_found_2)
            return
        }
        if (ShizukuBootstrap.isPreV11()) {
            actStatusColor = HyperRed
            actStatusText = I18n.s(R.string.this_shizuku_version_is_too)
            return
        }
        if (shizukuGranted) {
            triggerShizukuActivation()
        } else {
            pendingShizukuAutoRun = true
            actStatusColor = HyperBlue
            actStatusText = I18n.s(R.string.tap_allow_in_the_shizuku)
            if (!ShizukuBootstrap.requestPermissionIfPossible()) {
                pendingShizukuAutoRun = false
                refreshShizukuUiState()
                actStatusColor = HyperRed
                actStatusText = I18n.s(R.string.could_not_show_the_permission)
            }
        }
    }

    private fun triggerShizukuActivation() {
        if (actWorking) return
        actWorking = true
        actStatusColor = HyperBlue
        actStatusText = I18n.s(R.string.extracting_and_starting_the_extbridge)
        AdbBootstrap.shizukuBootstrapAsync(this, true, object : AdbBootstrap.ProgressListener {
            override fun onStep(message: String?) {
                actStatusColor = HyperBlue
                actStatusText = message ?: ""
            }

            override fun onResult(success: Boolean, message: String?) {
                actWorking = false
                actStatusColor = if (success) HyperGreen else HyperRed
                actStatusText = message ?: ""
                if (success) {
                    autoShizukuEnabled = true
                }
                refreshShizukuUiState()
                refreshAllState(syncFromDaemon = true)
            }
        })
    }

    private fun startMdnsDiscovery() {
        AdbBootstrap.startDiscovery(this) { ds ->
            if (ds == null) return@startDiscovery
            val pStr = if (ds.pairingPort > 0) "${ds.pairingHost}:${ds.pairingPort}" else I18n.s(R.string.pairing_dialog_not_open)
            val cStr = if (ds.connectPort > 0) "${ds.connectHost}:${ds.connectPort}" else I18n.s(R.string.pending)
            mdnsHint = I18n.s(R.string.mdns_discovery_pair_connect, pStr, cStr)
            if (!hostEdited) {
                val bestHost = ds.pairingHost.ifBlank { ds.connectHost }
                if (bestHost.isNotBlank()) pairHost = bestHost
            }
            if (!pairPortEdited && ds.pairingPort > 0) {
                pairPort = ds.pairingPort.toString()
            }
            if (!connPortEdited && ds.connectPort > 0) {
                connPort = ds.connectPort.toString()
            }
        }
    }

    private fun triggerRootActivation() {
        if (actWorking) return
        actWorking = true
        actStatusColor = HyperBlue
        actStatusText = I18n.s(R.string.requesting_root_and_registering_the)
        AdbBootstrap.rootBootstrapAsync(this, true, object : AdbBootstrap.ProgressListener {
            override fun onStep(message: String?) {
                actStatusColor = HyperBlue
                actStatusText = message ?: ""
            }

            override fun onResult(success: Boolean, message: String?) {
                actWorking = false
                actStatusColor = if (success) HyperGreen else HyperRed
                actStatusText = message ?: ""
                if (success) {
                    autoRootEnabled = true
                }
                refreshAllState(syncFromDaemon = true)
            }
        })
    }

    private fun triggerWirelessPair() {
        if (actWorking) return
        val host = pairHost.trim()
        val pPort = pairPort.trim().toIntOrNull() ?: 0
        val code = pairCode.trim()
        val cPort = connPort.trim().toIntOrNull() ?: 0
        actWorking = true
        actStatusColor = HyperBlue
        actStatusText = I18n.s(R.string.pairing_via_wireless_debugging_and)
        AdbBootstrap.pairAndBootstrapAsync(this, host, pPort, code, host, cPort, object : AdbBootstrap.ProgressListener {
            override fun onStep(message: String?) {
                actStatusColor = HyperBlue
                actStatusText = message ?: ""
            }

            override fun onResult(success: Boolean, message: String?) {
                actWorking = false
                actStatusColor = if (success) HyperGreen else HyperRed
                actStatusText = message ?: ""
                refreshAllState(syncFromDaemon = true)
            }
        })
    }

    private fun triggerWirelessConnect() {
        if (actWorking) return
        val host = pairHost.trim()
        val cPort = connPort.trim().toIntOrNull() ?: 0
        actWorking = true
        actStatusColor = HyperBlue
        actStatusText = I18n.s(R.string.connecting_via_wireless_debugging_and)
        AdbBootstrap.connectAndBootstrapAsync(this, host, cPort, object : AdbBootstrap.ProgressListener {
            override fun onStep(message: String?) {
                actStatusColor = HyperBlue
                actStatusText = message ?: ""
            }

            override fun onResult(success: Boolean, message: String?) {
                actWorking = false
                actStatusColor = if (success) HyperGreen else HyperRed
                actStatusText = message ?: ""
                refreshAllState(syncFromDaemon = true)
            }
        })
    }

    // --- Widget Picker & Activity Result ---

    private fun openWidgetSlotSheet(slot: Int) {
        activeWidgetSlot = slot
        syncLocalPrefsToState()
        showWidgetSheet = true
        if (widgetCandidates.isEmpty() && !widgetLoading) {
            widgetLoading = true
            Thread {
                BridgeClient.ensureAppWidgetPermission()
                val awm = AppWidgetManager.getInstance(this)
                val providers = awm.installedProviders ?: emptyList()
                val pm = packageManager
                val list = providers.map { info ->
                    val title = info.loadLabel(pm) ?: info.provider.shortClassName
                    val appLbl = runCatching {
                        pm.getApplicationLabel(pm.getApplicationInfo(info.provider.packageName, 0)).toString()
                    }.getOrDefault(info.provider.packageName)
                    val ic = runCatching {
                        info.loadIcon(this, DisplayMetrics.DENSITY_HIGH)
                            ?: pm.getApplicationIcon(info.provider.packageName)
                    }.getOrNull()
                    WidgetCandidateItem(
                        info = info,
                        title = title,
                        subtitle = "$appLbl · ${info.minWidth}×${info.minHeight}dp",
                        iconBitmap = drawableToImageBitmap(ic, 96),
                    )
                }.sortedBy { it.title.lowercase(Locale.ROOT) }

                runOnUiThread {
                    widgetCandidates.clear()
                    widgetCandidates.addAll(list)
                    widgetLoading = false
                }
            }.start()
        }
    }

    private fun bindChosenMirrorWidget(slot: Int, info: AppWidgetProviderInfo) {
        val host = AppWidgetHost(applicationContext, BridgeService.MIRROR_WIDGET_HOST_ID)
        val awm = AppWidgetManager.getInstance(this)
        val id = host.allocateAppWidgetId()
        val bound = runCatching { awm.bindAppWidgetIdIfAllowed(id, info.provider) }.getOrDefault(false)
        if (bound) {
            finalizeOrConfigureWidget(slot, id, info, host)
        } else {
            pendingWidgetSlot = slot
            pendingWidgetId = id
            try {
                val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
                }
                @Suppress("DEPRECATION")
                startActivityForResult(intent, REQ_BIND_APPWIDGET)
            } catch (_: Throwable) {
                runCatching { host.deleteAppWidgetId(id) }
                Toast.makeText(this, I18n.s(R.string.widget_binding_failed_activate_the), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun finalizeOrConfigureWidget(slot: Int, widgetId: Int, info: AppWidgetProviderInfo?, host: AppWidgetHost) {
        var needConf = info?.configure != null
        if (needConf && Build.VERSION.SDK_INT >= 28 && info != null) {
            if ((info.widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_CONFIGURATION_OPTIONAL) != 0) {
                needConf = false
            }
        }
        if (needConf) {
            pendingWidgetSlot = slot
            pendingWidgetId = widgetId
            try {
                host.startAppWidgetConfigureActivityForResult(this, widgetId, 0, REQ_CONF_APPWIDGET, null)
                return
            } catch (_: Throwable) {}
        }
        BridgeService.setMirrorWidgetId(this, slot, widgetId)
        syncLocalPrefsToState()
        Toast.makeText(this, I18n.s(R.string.bound_to_sidebar_slot, slot + 1), Toast.LENGTH_SHORT).show()
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_BIND_APPWIDGET && pendingWidgetSlot >= 0) {
            val wid = pendingWidgetId
            val slot = pendingWidgetSlot
            pendingWidgetSlot = -1
            pendingWidgetId = -1
            val host = AppWidgetHost(applicationContext, BridgeService.MIRROR_WIDGET_HOST_ID)
            if (resultCode == RESULT_OK && wid > 0) {
                val info = AppWidgetManager.getInstance(this).getAppWidgetInfo(wid)
                finalizeOrConfigureWidget(slot, wid, info, host)
            } else if (wid > 0) {
                runCatching { host.deleteAppWidgetId(wid) }
            }
        } else if (requestCode == REQ_CONF_APPWIDGET && pendingWidgetSlot >= 0) {
            val wid = pendingWidgetId
            val slot = pendingWidgetSlot
            pendingWidgetSlot = -1
            pendingWidgetId = -1
            if (resultCode == RESULT_OK && wid > 0) {
                BridgeService.setMirrorWidgetId(this, slot, wid)
                syncLocalPrefsToState()
            } else if (wid > 0) {
                runCatching { AppWidgetHost(applicationContext, BridgeService.MIRROR_WIDGET_HOST_ID).deleteAppWidgetId(wid) }
            }
        }
    }

    // --- Per-App Display Rules Loader ---

    private fun loadAppRulesAsync() {
        appRulesLoading = true
        Thread {
            val modes = BridgeClient.getAllAppModes()
            val pm = packageManager
            val q = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
            val ris = pm.queryIntentActivities(q, 0)
            val dedup = LinkedHashMap<String, AppRuleEntry>()
            for (ri in ris) {
                val ai = ri.activityInfo ?: continue
                val pkg = ai.packageName
                if (pkg == packageName || dedup.containsKey(pkg)) continue
                val label = ri.loadLabel(pm).toString().ifBlank { pkg }
                val iconBmp = runCatching { drawableToImageBitmap(ri.loadIcon(pm), 88) }.getOrNull()
                val m = modes[pkg] ?: 0
                dedup[pkg] = AppRuleEntry(pkg = pkg, label = label, icon = iconBmp, mode = m)
            }
            val sorted = dedup.values.sortedWith(
                compareBy<AppRuleEntry> { if (it.mode > 0) 0 else 1 }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.label },
            )
            runOnUiThread {
                appRuleItems.clear()
                appRuleItems.addAll(sorted)
                appRulesLoading = false
                appRulesLoadedOnce = true
            }
        }.start()
    }

    private fun drawableToImageBitmap(d: Drawable?, maxPx: Int): ImageBitmap? {
        if (d == null) return null
        return runCatching {
            val w = d.intrinsicWidth.takeIf { it > 0 }?.coerceAtMost(maxPx) ?: maxPx
            val h = d.intrinsicHeight.takeIf { it > 0 }?.coerceAtMost(maxPx) ?: maxPx
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            d.setBounds(0, 0, w, h)
            d.draw(canvas)
            bmp.asImageBitmap()
        }.getOrNull()
    }

    // --- Permissions & Developer Options Gate ---

    private fun onboardingPrefs(): SharedPreferences =
        getSharedPreferences(PREF_ONBOARDING, MODE_PRIVATE)

    private fun checkNotifPerm(): Boolean {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        val nm = getSystemService(NOTIFICATION_SERVICE) as? NotificationManager
        return Build.VERSION.SDK_INT < 24 || nm == null || nm.areNotificationsEnabled()
    }

    private fun checkA11yPerm(): Boolean {
        if (NavAssistService.isRunning()) return true
        return try {
            val enabled = Settings.Secure.getInt(contentResolver, Settings.Secure.ACCESSIBILITY_ENABLED, 0)
            if (enabled != 1) return false
            val svcs = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
                ?: return false
            svcs.contains("$packageName/.NavAssistService") ||
                svcs.contains("$packageName/${NavAssistService::class.java.name}")
        } catch (_: Throwable) {
            false
        }
    }

    private fun hasAllCorePerms(): Boolean =
        checkNotifPerm() && Settings.canDrawOverlays(this) && checkA11yPerm()

    private fun openPermDialog(isDevGate: Boolean) {
        notifGranted = checkNotifPerm()
        overlayGranted = Settings.canDrawOverlays(this)
        a11yGranted = checkA11yPerm()
        pendingPermMode = if (isDevGate) PERM_MODE_DEV_GATE else PERM_MODE_STARTUP
        permDialogIsDevGate = isDevGate
        showPermDialog = true
    }

    private fun startFirstLaunchPermissions() {
        if (isFinishing) return
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED &&
            !onboardingPrefs().getBoolean(KEY_NOTIF_ASKED, false)
        ) {
            requestNotifOrOpenSettings(REQ_NOTIF_STARTUP)
            return
        }
        finishOrPromptStartupPerms()
    }

    private fun finishOrPromptStartupPerms() {
        if (isFinishing) return
        if (hasAllCorePerms()) {
            completeStartupPerms(true)
        } else {
            openPermDialog(isDevGate = false)
        }
    }

    private fun completeStartupPerms(allGranted: Boolean) {
        startupPermInProgress = false
        pendingPermMode = PERM_MODE_NONE
        onboardingPrefs().edit().putBoolean(KEY_STARTUP_PERMS_DONE, true).apply()
        showPermDialog = false
        if (allGranted) {
            BridgeService.refreshFromReceiver(this)
            Toast.makeText(this, I18n.s(R.string.all_required_permissions_granted), Toast.LENGTH_SHORT).show()
        }
        refreshAllState(false)
        handler.removeCallbacks(autoPromptCheck)
        handler.postDelayed(autoPromptCheck, 200L)
    }

    private fun ensureNotifPermAndShowPairNotif(): Boolean {
        if (!checkNotifPerm()) {
            requestNotifOrOpenSettings(REQ_NOTIF_DEV_GATE)
            return false
        }
        AdbBootstrap.showPairingNotification(this, null)
        return true
    }

    private fun startSystemSettingsOnDisplay0(intent: Intent) {
        val opts = ActivityOptions.makeBasic().setLaunchDisplayId(0)
        startActivity(intent, opts.toBundle())
    }

    private fun requestNotifOrOpenSettings(reqCode: Int) {
        pendingPermMode = if (reqCode == REQ_NOTIF_DEV_GATE) PERM_MODE_DEV_GATE else PERM_MODE_STARTUP
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED
        ) {
            val sp = onboardingPrefs()
            val asked = sp.getBoolean(KEY_NOTIF_ASKED, false)
            val canPopup = !asked || shouldShowRequestPermissionRationale("android.permission.POST_NOTIFICATIONS")
            sp.edit().putBoolean(KEY_NOTIF_ASKED, true).apply()
            if (canPopup) {
                requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"), reqCode)
                return
            }
        }
        waitingSettingsReturn = true
        Toast.makeText(this, I18n.s(R.string.allow_notifications_in_system_settings), Toast.LENGTH_LONG).show()
        runCatching {
            startSystemSettingsOnDisplay0(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, packageName),
            )
        }.onFailure {
            runCatching {
                startSystemSettingsOnDisplay0(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")),
                )
            }
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        @Suppress("DEPRECATION")
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        BridgeService.refreshFromReceiver(this)
        refreshAllState(false)
        if (requestCode == REQ_NOTIF_STARTUP) {
            finishOrPromptStartupPerms()
        } else if (requestCode == REQ_NOTIF_DEV_GATE) {
            if (hasAllCorePerms()) {
                completeDevGateAndLaunch()
            } else {
                openPermDialog(isDevGate = true)
            }
        }
    }

    private fun openSettingsWithPermReturn(mode: Int, toastMsg: String, primaryIntent: Intent) {
        if (mode != PERM_MODE_NONE) {
            pendingPermMode = mode
            waitingSettingsReturn = true
        }
        Toast.makeText(this, toastMsg, Toast.LENGTH_LONG).show()
        runCatching { startSystemSettingsOnDisplay0(primaryIntent) }.onFailure {
            runCatching {
                startSystemSettingsOnDisplay0(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")),
                )
            }
        }
    }

    private fun openOverlayPermissionSettings(mode: Int) {
        openSettingsWithPermReturn(
            mode,
            I18n.s(R.string.allow_display_over_other_apps),
            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")),
        )
    }

    private fun openAccessibilitySettings(mode: Int) {
        openSettingsWithPermReturn(
            mode,
            I18n.s(R.string.in_accessibility_downloaded_apps_turn),
            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS),
        )
    }

    private fun openAppDetailsForRestricted(mode: Int) {
        openSettingsWithPermReturn(
            mode,
            I18n.s(R.string.in_app_info_tap_the),
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")),
        )
    }

    private fun openDeveloperOptionsWithGate() {
        if (!hasAllCorePerms()) {
            openPermDialog(isDevGate = true)
            return
        }
        showDevGuideOrLaunchNow(forceDirect = false)
    }

    private fun completeDevGateAndLaunch() {
        pendingPermMode = PERM_MODE_NONE
        showPermDialog = false
        Toast.makeText(this, I18n.s(R.string.permissions_ready_sending_the_wireless), Toast.LENGTH_SHORT).show()
        showDevGuideOrLaunchNow(forceDirect = false)
    }

    private fun showDevGuideOrLaunchNow(forceDirect: Boolean) {
        val sp = onboardingPrefs()
        if (!forceDirect && !sp.getBoolean(KEY_DEV_GUIDE_DONE, false)) {
            sp.edit().putBoolean(KEY_DEV_GUIDE_DONE, true).apply()
            showDevGuideDialog = true
            return
        }
        launchDeveloperOptionsNow()
    }

    private fun launchDeveloperOptionsNow() {
        AdbBootstrap.showPairingNotification(this, null)
        runCatching {
            startSystemSettingsOnDisplay0(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))
        }.onFailure {
            runCatching { startSystemSettingsOnDisplay0(Intent(Settings.ACTION_SETTINGS)) }
        }
    }
}
