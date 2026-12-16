package com.workledger.app

import android.Manifest
import android.app.Activity
import android.app.ActivityManager
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.os.SystemClock
import android.provider.OpenableColumns
import android.provider.Settings
import android.view.WindowManager
import android.animation.ValueAnimator
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.workledger.app.data.BackupCodec
import com.workledger.app.data.EncryptedBackupCodec
import com.workledger.app.data.HolidayUpdatePackCodec
import com.workledger.app.data.ProfileArchiveImportMode
import com.workledger.app.domain.AppLockMethod
import com.workledger.app.domain.AppLockDelay
import com.workledger.app.domain.CalendarOverrideType
import com.workledger.app.domain.LiquidGlassIntensity
import com.workledger.app.domain.OpenSourceCatalog
import com.workledger.app.domain.PendingAction
import com.workledger.app.domain.PendingItem
import com.workledger.app.domain.PendingResolution
import com.workledger.app.domain.ReminderKind
import com.workledger.app.domain.SettingsSearchId
import com.workledger.app.domain.SurfaceOpacity
import com.workledger.app.domain.ThemeMode
import com.workledger.app.ui.CsvImportPreview
import com.workledger.app.ui.BackupImportPreview
import com.workledger.app.ui.AppLockScreen
import com.workledger.app.ui.BackupPasswordDialog
import com.workledger.app.ui.RecoveryCodeDialog
import com.workledger.app.ui.DayDetailSheet
import com.workledger.app.ui.DayEditorSheet
import com.workledger.app.ui.DaySaveKey
import com.workledger.app.ui.DaySheetTarget
import com.workledger.app.ui.DaySheetTargetKind
import com.workledger.app.ui.CycleCloseoutScreen
import com.workledger.app.ui.beginEditing
import com.workledger.app.ui.kind
import com.workledger.app.ui.resolveDaySheetTarget
import com.workledger.app.ui.resolveQuickRecordTarget
import com.workledger.app.ui.AboutPrivacyScreen
import com.workledger.app.ui.AutoBackupSettingsScreen
import com.workledger.app.ui.OpenSourceLicenseDetailScreen
import com.workledger.app.ui.OpenSourceLicensesScreen
import com.workledger.app.ui.DataHealthScreen
import com.workledger.app.ui.ExperimentalSettingsScreen
import com.workledger.app.ui.FutureDaySheet
import com.workledger.app.ui.GlobalSearchScreen
import com.workledger.app.ui.HolidaysScreen
import com.workledger.app.ui.ImportBackupSheet
import com.workledger.app.ui.IncomeSettingsScreen
import com.workledger.app.ui.IncomeAdjustmentsScreen
import com.workledger.app.ui.ImportCsvSheet
import com.workledger.app.ui.IosSnackbarHost
import com.workledger.app.ui.LedgerEvent
import com.workledger.app.ui.LedgerBottomBar
import com.workledger.app.ui.LedgerScreen
import com.workledger.app.ui.LocalLiquidGlassEnabled
import com.workledger.app.ui.LocalLiquidGlassIntensity
import com.workledger.app.ui.LocalLiquidGlassRenderQuality
import com.workledger.app.ui.LocalBottomBarBackgroundOpacity
import com.workledger.app.ui.MainTab
import com.workledger.app.ui.OvertimeSettingsScreen
import com.workledger.app.ui.ProfileRoute
import com.workledger.app.ui.ProfileArchiveImportPreview
import com.workledger.app.ui.ProfileArchiveImportSheet
import com.workledger.app.ui.ProfileScreen
import com.workledger.app.ui.ProfileYearSnapshot
import com.workledger.app.ui.ProjectAboutScreen
import com.workledger.app.ui.PendingItemsSheet
import com.workledger.app.ui.RecordSearchScreen
import com.workledger.app.ui.RecordTemplatesScreen
import com.workledger.app.ui.ReminderSettingsScreen
import com.workledger.app.ui.SecuritySettingsScreen
import com.workledger.app.ui.SettingsCenterScreen
import com.workledger.app.ui.ReportFileExporter
import com.workledger.app.ui.ReportScreen
import com.workledger.app.ui.RotationPlanScreen
import com.workledger.app.ui.SetupScreen
import com.workledger.app.ui.ShiftTemplateEditorScreen
import com.workledger.app.ui.ShiftTemplatesScreen
import com.workledger.app.ui.StatisticsScreen
import com.workledger.app.ui.StatisticsRoute
import com.workledger.app.ui.WorkSettingsScreen
import com.workledger.app.ui.WorkLedgerViewModel
import com.workledger.app.ui.WorkProfilesScreen
import com.workledger.app.ui.WorkLedgerAdaptiveFrame
import com.workledger.app.ui.enableHighestRefreshRate
import com.workledger.app.ui.refreshRateStatusLabel
import com.workledger.app.ui.resolveLiquidGlassRenderQuality
import com.workledger.app.ui.theme.IosBlue
import com.workledger.app.ui.theme.LocalReduceMotion
import com.workledger.app.domain.WidgetSnapshot
import com.workledger.app.domain.latestQuickRecordSource
import com.workledger.app.domain.ReportExport
import com.workledger.app.domain.SettlementExport
import com.workledger.app.domain.WorkReport
import com.workledger.app.domain.WorkProfile
import com.workledger.app.domain.shouldAutoPromptBiometric
import com.workledger.app.domain.shouldRelockAfterBackground
import com.workledger.app.ui.theme.SystemBackground
import com.workledger.app.ui.theme.WorkLedgerMotion
import com.workledger.app.ui.theme.WorkLedgerTheme
import com.workledger.app.ui.theme.resolveReduceMotion
import com.workledger.app.reminder.ReminderScheduler
import com.workledger.app.reminder.AutoBackupScheduler
import com.workledger.app.reminder.ReminderNotifications
import com.workledger.app.security.BiometricUnlock
import com.workledger.app.widget.WorkLedgerWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.YearMonth
import java.time.LocalDate

private const val MAX_CSV_CHARS = 2 * 1024 * 1024
private const val MAX_BACKUP_CHARS = BackupCodec.MAX_BACKUP_CHARS
private const val MAX_BACKUP_CONTAINER_CHARS = 16 * 1024 * 1024
private const val MAX_HOLIDAY_PACK_CHARS = HolidayUpdatePackCodec.MAX_PACK_CHARS

private class TextTooLargeException : IOException()

private data class LaunchEvent(
    val id: Long,
    val quickRecord: Boolean,
    val destination: String?,
    val recordDayOffset: Int = 0,
)

class MainActivity : ComponentActivity() {
    private var preferredRefreshRateHz: Float? = null
    private var launchEventId = 0L
    private var launchEvent by mutableStateOf<LaunchEvent?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        preferredRefreshRateHz = enableHighestRefreshRate()

        dispatchLaunch(intent)
        val container = (application as WorkLedgerApplication).container
        setContent {
            val viewModel: WorkLedgerViewModel = viewModel(
                factory = WorkLedgerViewModel.Factory(container),
            )
            val themeState by viewModel.uiState.collectAsStateWithLifecycle()
            WorkLedgerTheme(
                dynamicColorEnabled =
                    themeState?.settings?.dynamicColorEnabled == true,
                themeMode = themeState?.settings?.themeMode ?: ThemeMode.SYSTEM,
            ) {
                WorkLedgerRoot(
                    viewModel = viewModel,
                    launchEvent = launchEvent,
                    onLaunchEventConsumed = { launchEvent = null },
                    refreshRateHz = preferredRefreshRateHz,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        dispatchLaunch(intent)
    }

    internal fun dispatchLaunchForTest(intent: Intent?) {
        dispatchLaunch(intent)
    }

    private fun dispatchLaunch(intent: Intent?) {
        val quickRecord =
            intent?.getBooleanExtra(EXTRA_QUICK_RECORD, false) == true
        val shortcutTarget = shortcutTargetForAction(intent?.action)
        val destination = intent?.getStringExtra(EXTRA_DESTINATION)
            ?: when (shortcutTarget) {
                ShortcutTarget.STATISTICS -> DESTINATION_STATISTICS
                else -> null
            }
        val resolvedQuickRecord = quickRecord ||
            shortcutTarget == ShortcutTarget.TODAY_RECORD ||
            shortcutTarget == ShortcutTarget.YESTERDAY_RECORD
        if (!resolvedQuickRecord && destination.isNullOrBlank()) return
        launchEvent = LaunchEvent(
            id = ++launchEventId,
            quickRecord = resolvedQuickRecord,
            destination = destination,
            recordDayOffset = when (shortcutTarget) {
                ShortcutTarget.YESTERDAY_RECORD -> -1
                else -> intent?.getIntExtra(EXTRA_RECORD_DAY_OFFSET, 0) ?: 0
            },
        )
    }

    companion object {
        const val EXTRA_QUICK_RECORD = "com.workledger.app.extra.QUICK_RECORD"
        const val EXTRA_DESTINATION = "com.workledger.app.extra.DESTINATION"
        const val EXTRA_RECORD_DAY_OFFSET = "com.workledger.app.extra.RECORD_DAY_OFFSET"
        const val DESTINATION_STATISTICS = "statistics"
        const val DESTINATION_SETTINGS = "settings"
        const val ACTION_SHORTCUT_TODAY = "com.workledger.app.action.SHORTCUT_TODAY"
        const val ACTION_SHORTCUT_YESTERDAY = "com.workledger.app.action.SHORTCUT_YESTERDAY"
        const val ACTION_SHORTCUT_STATISTICS = "com.workledger.app.action.SHORTCUT_STATISTICS"
    }
}

@Composable
private fun WorkLedgerRoot(
    viewModel: WorkLedgerViewModel,
    launchEvent: LaunchEvent?,
    onLaunchEventConsumed: () -> Unit,
    refreshRateHz: Float?,
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val autoBackupScheduler = remember(context) {
        AutoBackupScheduler(context)
    }
    val activityManager = remember(context) {
        context.getSystemService(ActivityManager::class.java)
    }
    val powerManager = remember(context) {
        context.getSystemService(PowerManager::class.java)
    }
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    // 阈值档的单日视角要的是「被点开那天所属周期」的记录，
    // state.cycleRecords 只装当前选中月所在周期，所以用全量档案在页面内过滤。
    val archiveRecords by viewModel.archiveRecords.collectAsStateWithLifecycle()
    val daySuggestion by viewModel.daySuggestion.collectAsStateWithLifecycle()
    val closeoutScreenState by viewModel.closeoutScreenState
        .collectAsStateWithLifecycle()
    val pendingDaySaves by viewModel.pendingDaySaves.collectAsStateWithLifecycle()
    val settingsSaveState by viewModel.settingsSaveState.collectAsStateWithLifecycle()
    val autoBackupRunning by viewModel.autoBackupRunning
        .collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var activeDaySheetKindName by rememberSaveable { mutableStateOf<String?>(null) }
    var activeDaySheetDateText by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedTabName by rememberSaveable { mutableStateOf(MainTab.RECORD.name) }
    var profileRouteName by rememberSaveable { mutableStateOf(ProfileRoute.HOME.name) }
    var profileBackStackNames by rememberSaveable { mutableStateOf("") }
    var statisticsRouteName by rememberSaveable { mutableStateOf(StatisticsRoute.HOME.name) }
    var showPendingItemsSheet by rememberSaveable { mutableStateOf(false) }
    var recordBatchBarVisible by remember { mutableStateOf(false) }
    var editingTemplateId by rememberSaveable { mutableStateOf<String?>(null) }
    var creatingTemplate by rememberSaveable { mutableStateOf(false) }
    // Page-scoped saveable state keeps each route's scroll position, transient
    // form state and focusable list position alive while another page is open.
    val pageStateHolder = rememberSaveableStateHolder()
    var pageStateToClear by remember { mutableStateOf<String?>(null) }
    // The selected license is transient navigation state, never a saved preference.
    var selectedOpenSourceId by remember { mutableStateOf<String?>(null) }
    var pendingCsvContent by remember { mutableStateOf<String?>(null) }
    var pendingBackupContent by remember { mutableStateOf<String?>(null) }
    var pendingBackupWasEncrypted by remember { mutableStateOf(false) }
    var pendingProfileArchiveContent by remember { mutableStateOf<String?>(null) }
    var pendingDiagnosticContent by remember { mutableStateOf<String?>(null) }
    var pendingPdfBytes by remember { mutableStateOf<ByteArray?>(null) }
    var pendingImageBytes by remember { mutableStateOf<ByteArray?>(null) }
    var pendingIcsText by remember { mutableStateOf<String?>(null) }
    var pendingHolidayPackContent by remember { mutableStateOf<String?>(null) }
    var csvImportPreview by remember { mutableStateOf<CsvImportPreview?>(null) }
    var backupImportPreview by remember { mutableStateOf<BackupImportPreview?>(null) }
    var profileArchiveImportPreview by remember {
        mutableStateOf<ProfileArchiveImportPreview?>(null)
    }
    var pendingEncryptedImport by remember {
        mutableStateOf<EncryptedBackupFile?>(null)
    }
    var showEncryptedExportDialog by rememberSaveable { mutableStateOf(false) }
    var sessionUnlocked by remember { mutableStateOf(false) }
    var backgroundedAtElapsed by remember { mutableStateOf<Long?>(null) }
    var lockError by remember { mutableStateOf<String?>(null) }
    var pendingRecoveryCode by remember { mutableStateOf<String?>(null) }
    var biometricAutoAttempted by remember { mutableStateOf(false) }
    var biometricInFlight by remember { mutableStateOf(false) }
    var lockGeneration by remember { mutableIntStateOf(0) }
    var quickPrefillDate by rememberSaveable { mutableStateOf<String?>(null) }
    var notificationsEnabled by remember {
        mutableStateOf(
            NotificationManagerCompat.from(context).areNotificationsEnabled(),
        )
    }
    var powerSaveMode by remember {
        mutableStateOf(powerManager?.isPowerSaveMode == true)
    }
    val selectedTab = MainTab.entries
        .firstOrNull { it.name == selectedTabName }
        ?: MainTab.RECORD
    val profileRoute = ProfileRoute.entries
        .firstOrNull { it.name == profileRouteName }
        ?: ProfileRoute.HOME
    val statisticsRoute = StatisticsRoute.entries
        .firstOrNull { it.name == statisticsRouteName }
        ?: StatisticsRoute.HOME
    val appLockConfig by viewModel.appLockConfig.collectAsStateWithLifecycle()
    val appLockVisible = appLockConfig.isActive && !sessionUnlocked
    val hideRecentsPreview = appLockConfig.isActive && appLockConfig.hideInRecents

    LaunchedEffect(hideRecentsPreview, activity) {
        val window = activity?.window ?: return@LaunchedEffect
        if (hideRecentsPreview) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    fun currentProfilePageKey(): String = buildString {
        append("page:profile:")
        append(profileRoute.name)
        if (profileRoute == ProfileRoute.OPEN_SOURCE_DETAIL) {
            append(':')
            append(selectedOpenSourceId.orEmpty())
        }
        if (profileRoute == ProfileRoute.TEMPLATE_EDITOR) {
            append(':')
            append(editingTemplateId ?: "new")
        }
    }

    fun openProfileRoute(
        route: ProfileRoute,
        parent: ProfileRoute = ProfileRoute.HOME,
    ) {
        val existingStack = profileBackStackNames
            .split(',')
            .filter(String::isNotBlank)
        val nextStack = if (profileRoute == ProfileRoute.HOME) {
            if (parent == ProfileRoute.HOME) emptyList() else listOf(parent.name)
        } else {
            existingStack + profileRouteName
        }
        profileBackStackNames = nextStack.joinToString(",")
        profileRouteName = route.name
    }

    fun closeProfileSubpage() {
        val closingKey = currentProfilePageKey()
        val stack = profileBackStackNames
            .split(',')
            .filter(String::isNotBlank)
        profileRouteName = stack.lastOrNull() ?: ProfileRoute.HOME.name
        profileBackStackNames = stack.dropLast(1).joinToString(",")
        pageStateToClear = closingKey
    }

    fun resetProfileRoute(route: ProfileRoute = ProfileRoute.HOME) {
        if (profileRoute != ProfileRoute.HOME) {
            pageStateToClear = currentProfilePageKey()
        }
        profileRouteName = route.name
        profileBackStackNames = ""
    }

    fun openDaySheet(target: DaySheetTarget) {
        activeDaySheetKindName = target.kind.name
        activeDaySheetDateText = target.date.toString()
    }

    fun dismissDaySheet() {
        activeDaySheetKindName = null
        activeDaySheetDateText = null
        quickPrefillDate = null
    }

    fun isCurrentDaySheet(profileId: String, date: LocalDate): Boolean =
        uiState?.activeProfileId == profileId &&
            activeDaySheetDateText == date.toString()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshToday()
        notificationsEnabled =
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        powerSaveMode = powerManager?.isPowerSaveMode == true
        WorkLedgerWidgetProvider.requestUpdate(context)
    }

    LaunchedEffect(pageStateToClear) {
        val key = pageStateToClear ?: return@LaunchedEffect
        // A popped page starts at the top the next time it is opened. The
        // parent page's saved state remains available for the back gesture.
        pageStateHolder.removeState(key)
        pageStateToClear = null
    }

    LaunchedEffect(appLockConfig.loaded, appLockConfig.isActive) {
        if (!appLockConfig.loaded) return@LaunchedEffect
        if (!appLockConfig.isActive) {
            sessionUnlocked = true
            lockError = null
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        // 系统生物识别弹窗可能短暂触发 ON_STOP，此时不要把刚启动的认证
        // 误判为重新进入应用，避免弹窗循环。
        if (appLockConfig.isActive && !biometricInFlight) {
            backgroundedAtElapsed = SystemClock.elapsedRealtime()
            if (appLockConfig.autoLockDelay == AppLockDelay.IMMEDIATE) {
                sessionUnlocked = false
                lockError = null
                biometricAutoAttempted = false
                lockGeneration++
            }
            // 不在锁屏后面保留详情或导入确认，避免返回时短暂露出收入数据。
            dismissDaySheet()
            csvImportPreview = null
            backupImportPreview = null
            pendingEncryptedImport = null
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        val startedAt = backgroundedAtElapsed
        if (
            startedAt != null &&
            appLockConfig.isActive &&
            shouldRelockAfterBackground(
                delay = appLockConfig.autoLockDelay,
                backgroundedAtElapsedMillis = startedAt,
                nowElapsedMillis = SystemClock.elapsedRealtime(),
            )
        ) {
            sessionUnlocked = false
            lockError = null
            biometricAutoAttempted = false
            lockGeneration++
        }
        backgroundedAtElapsed = null
    }

    BackHandler(
        enabled = selectedTab != MainTab.RECORD ||
            profileRoute != ProfileRoute.HOME ||
            statisticsRoute != StatisticsRoute.HOME,
    ) {
        if (selectedTab == MainTab.PROFILE && profileRoute != ProfileRoute.HOME) {
            closeProfileSubpage()
        } else if (
            selectedTab == MainTab.STATISTICS &&
            statisticsRoute != StatisticsRoute.HOME
        ) {
            statisticsRouteName = StatisticsRoute.HOME.name
        } else {
            selectedTabName = MainTab.RECORD.name
            resetProfileRoute()
            statisticsRouteName = StatisticsRoute.HOME.name
        }
    }

    // A visible day sheet owns the first back event. This keeps system back,
    // the sheet's scrim/drag dismissal and the explicit close action aligned.
    BackHandler(enabled = activeDaySheetKindName != null) {
        dismissDaySheet()
    }

    BackHandler(enabled = appLockVisible) {
        // 锁屏期间拦截返回，避免绕过应用锁退出到其它界面。
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        notificationsEnabled =
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        if (!granted) {
            scope.launch {
                snackbarHostState.showSnackbar("通知未开启，可稍后在系统设置中开启")
            }
        }
    }

    fun requestNotificationAccess() {
        val needsRuntimePermission = Build.VERSION.SDK_INT >=
            Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
        if (needsRuntimePermission) {
            notificationPermissionLauncher.launch(
                Manifest.permission.POST_NOTIFICATIONS,
            )
        } else {
            val settingsIntent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(settingsIntent) }
        }
    }

    val autoBackupDirectoryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri == null) {
            scope.launch {
                snackbarHostState.showSnackbar("已取消选择备份目录")
            }
        } else {
            val permissionTaken = runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or
                        Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            }.isSuccess
            viewModel.updateAutoBackupDirectory(uri.toString())
            scope.launch {
                snackbarHostState.showSnackbar(
                    if (permissionTaken) {
                        "已选择自动备份目录"
                    } else {
                        "目录已选择，重启后若无法写入请重新选择"
                    },
                )
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        val content = pendingCsvContent
        pendingCsvContent = null
        when {
            uri == null -> scope.launch {
                snackbarHostState.showSnackbar("已取消导出")
            }

            content == null -> scope.launch {
                snackbarHostState.showSnackbar("导出内容已失效，请重试")
            }

            else -> scope.launch {
                val error = runCatching {
                    withContext(Dispatchers.IO) {
                        writeText(context.contentResolver, uri, content)
                    }
                }.exceptionOrNull()
                snackbarHostState.showSnackbar(
                    if (error == null) "CSV 已导出" else "导出失败，文件未写入",
                )
            }
        }
    }

    val backupExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        val content = pendingBackupContent
        val wasEncrypted = pendingBackupWasEncrypted
        pendingBackupContent = null
        pendingBackupWasEncrypted = false
        when {
            uri == null -> scope.launch {
                snackbarHostState.showSnackbar(
                    if (wasEncrypted) "已取消加密备份" else "已取消完整备份",
                )
            }

            content == null -> scope.launch {
                snackbarHostState.showSnackbar("备份内容已失效，请重试")
            }

            else -> scope.launch {
                val error = runCatching {
                    withContext(Dispatchers.IO) {
                        writeText(context.contentResolver, uri, content)
                    }
                }.exceptionOrNull()
                snackbarHostState.showSnackbar(
                    if (error == null) {
                        if (wasEncrypted) "加密备份已导出" else "完整备份已导出"
                    } else {
                        if (wasEncrypted) "加密备份失败，文件未写入" else "完整备份失败，文件未写入"
                    },
                )
            }
        }
    }

    val profileArchiveExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        val content = pendingProfileArchiveContent
        pendingProfileArchiveContent = null
        when {
            uri == null -> scope.launch {
                snackbarHostState.showSnackbar("已取消导出工作档案")
            }

            content == null -> scope.launch {
                snackbarHostState.showSnackbar("工作档案内容已失效，请重试")
            }

            else -> scope.launch {
                val error = runCatching {
                    withContext(Dispatchers.IO) {
                        writeText(context.contentResolver, uri, content)
                    }
                }.exceptionOrNull()
                snackbarHostState.showSnackbar(
                    if (error == null) "工作档案已导出" else "工作档案导出失败，文件未写入",
                )
            }
        }
    }

    val reportPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri ->
        val bytes = pendingPdfBytes
        pendingPdfBytes = null
        when {
            uri == null -> scope.launch {
                snackbarHostState.showSnackbar("已取消 PDF 导出")
            }

            bytes == null -> scope.launch {
                snackbarHostState.showSnackbar("PDF 内容已失效，请重试")
            }

            else -> scope.launch {
                val error = runCatching {
                    withContext(Dispatchers.IO) {
                        writeBytes(context.contentResolver, uri, bytes)
                    }
                }.exceptionOrNull()
                snackbarHostState.showSnackbar(
                    if (error == null) "PDF 报表已导出" else "PDF 导出失败，文件未写入",
                )
            }
        }
    }

    val diagnosticExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain"),
    ) { uri ->
        val content = pendingDiagnosticContent
        pendingDiagnosticContent = null
        when {
            uri == null -> scope.launch {
                snackbarHostState.showSnackbar("已取消诊断摘要导出")
            }

            content == null -> scope.launch {
                snackbarHostState.showSnackbar("诊断摘要已失效，请重试")
            }

            else -> scope.launch {
                val error = runCatching {
                    withContext(Dispatchers.IO) {
                        writeText(context.contentResolver, uri, content)
                    }
                }.exceptionOrNull()
                snackbarHostState.showSnackbar(
                    if (error == null) "诊断摘要已导出" else "诊断摘要导出失败",
                )
            }
        }
    }

    val reportImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png"),
    ) { uri ->
        val bytes = pendingImageBytes
        pendingImageBytes = null
        when {
            uri == null -> scope.launch {
                snackbarHostState.showSnackbar("已取消长图导出")
            }

            bytes == null -> scope.launch {
                snackbarHostState.showSnackbar("长图内容已失效，请重试")
            }

            else -> scope.launch {
                val error = runCatching {
                    withContext(Dispatchers.IO) {
                        writeBytes(context.contentResolver, uri, bytes)
                    }
                }.exceptionOrNull()
                snackbarHostState.showSnackbar(
                    if (error == null) "长图已导出" else "长图导出失败，文件未写入",
                )
            }
        }
    }

    val reportIcsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/calendar"),
    ) { uri ->
        val content = pendingIcsText
        pendingIcsText = null
        when {
            uri == null -> scope.launch {
                snackbarHostState.showSnackbar("已取消日历导出")
            }

            content == null -> scope.launch {
                snackbarHostState.showSnackbar("日历内容已失效，请重试")
            }

            else -> scope.launch {
                val error = runCatching {
                    withContext(Dispatchers.IO) {
                        writeText(context.contentResolver, uri, content)
                    }
                }.exceptionOrNull()
                snackbarHostState.showSnackbar(
                    if (error == null) "日历文件已导出" else "日历导出失败，文件未写入",
                )
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) {
            scope.launch {
                snackbarHostState.showSnackbar("已取消导入")
            }
        } else {
            scope.launch {
                val loaded = runCatching {
                    withContext(Dispatchers.IO) {
                        CsvFile(
                            name = queryDisplayName(context, uri, "所选 CSV"),
                            text = readText(
                                context.contentResolver,
                                uri,
                                MAX_CSV_CHARS,
                            ),
                        )
                    }
                }
                loaded.onSuccess { file ->
                    viewModel.previewCsvImport(file.name, file.text)
                }.onFailure { error ->
                    val message = if (error is TextTooLargeException) {
                        "CSV 文件超过 2 MB"
                    } else {
                        "读取 CSV 失败，请确认文件可用"
                    }
                    snackbarHostState.showSnackbar(message)
                }
            }
        }
    }

    val backupImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) {
            scope.launch {
                snackbarHostState.showSnackbar("已取消恢复")
            }
        } else {
            scope.launch {
                val loaded = runCatching {
                    withContext(Dispatchers.IO) {
                        CsvFile(
                            name = queryDisplayName(context, uri, "所选 JSON"),
                            text = readText(
                                context.contentResolver,
                                uri,
                                MAX_BACKUP_CONTAINER_CHARS,
                            ),
                        )
                    }
                }
                loaded.onSuccess { file ->
                    if (EncryptedBackupCodec.isEncrypted(file.text)) {
                        pendingEncryptedImport = EncryptedBackupFile(
                            name = file.name,
                            text = file.text,
                        )
                    } else {
                        viewModel.previewBackupImport(file.name, file.text)
                    }
                }.onFailure { error ->
                    val message = if (error is TextTooLargeException) {
                        "备份文件超过 16 MB"
                    } else {
                        "读取备份失败，请确认文件可用"
                    }
                    snackbarHostState.showSnackbar(message)
                }
            }
        }
    }

    val profileArchiveImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) {
            scope.launch {
                snackbarHostState.showSnackbar("已取消导入工作档案")
            }
        } else {
            scope.launch {
                val loaded = runCatching {
                    withContext(Dispatchers.IO) {
                        val name = queryDisplayName(context, uri, "所选工作档案")
                        val text = readText(
                            context.contentResolver,
                            uri,
                            MAX_BACKUP_CONTAINER_CHARS,
                        )
                        name to text
                    }
                }
                loaded.onSuccess { (name, text) ->
                    viewModel.previewProfileArchiveImport(
                        sourceName = name,
                        text = text,
                        sourceSizeBytes = text.toByteArray(Charsets.UTF_8).size.toLong(),
                    )
                }.onFailure { error ->
                    val message = if (error is TextTooLargeException) {
                        "工作档案文件超过 16 MB"
                    } else {
                        "读取工作档案失败，请确认文件可用"
                    }
                    snackbarHostState.showSnackbar(message)
                }
            }
        }
    }

    // 节假日更新包：只在用户主动选择文件时读取，应用自身不访问网络。
    val holidayPackImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) {
            scope.launch {
                snackbarHostState.showSnackbar("已取消导入节假日")
            }
        } else {
            scope.launch {
                val loaded = runCatching {
                    withContext(Dispatchers.IO) {
                        CsvFile(
                            name = queryDisplayName(context, uri, "所选更新包"),
                            text = readText(
                                context.contentResolver,
                                uri,
                                MAX_HOLIDAY_PACK_CHARS,
                            ),
                        )
                    }
                }
                loaded.onSuccess { file ->
                    viewModel.importHolidayUpdatePack(file.text)
                }.onFailure { error ->
                    val message = if (error is TextTooLargeException) {
                        "更新包超过 512 KB"
                    } else {
                        "读取更新包失败，请确认文件可用"
                    }
                    snackbarHostState.showSnackbar(message)
                }
            }
        }
    }

    val holidayPackExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        val content = pendingHolidayPackContent
        pendingHolidayPackContent = null
        when {
            uri == null -> scope.launch {
                snackbarHostState.showSnackbar("已取消导出模板")
            }

            content == null -> scope.launch {
                snackbarHostState.showSnackbar("模板内容已失效，请重试")
            }

            else -> scope.launch {
                val error = runCatching {
                    withContext(Dispatchers.IO) {
                        writeText(context.contentResolver, uri, content)
                    }
                }.exceptionOrNull()
                snackbarHostState.showSnackbar(
                    if (error == null) {
                        "更新包模板已导出，填好后可再导入"
                    } else {
                        "模板导出失败，文件未写入"
                    },
                )
            }
        }
    }

    fun showMessage(message: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    fun showUndoMessage(message: String, onUndo: () -> Unit) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = "撤销",
                withDismissAction = true,
                duration = SnackbarDuration.Long,
            )
            if (result == SnackbarResult.ActionPerformed) {
                onUndo()
            }
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is LedgerEvent.DaySaved -> {
                    if (isCurrentDaySheet(event.profileId, event.date)) {
                        dismissDaySheet()
                    }
                    showMessage("已记下 ${event.date.monthValue}月${event.date.dayOfMonth}日")
                }

                is LedgerEvent.DaySaveFailed -> {
                    showMessage(event.message)
                }

                is LedgerEvent.DayDeleted -> {
                    if (
                        uiState?.activeProfileId == event.record.profileId &&
                        activeDaySheetDateText == event.record.date.toString()
                    ) {
                        dismissDaySheet()
                    }
                    showUndoMessage(
                        "已删除 ${event.record.date.monthValue}月${
                            event.record.date.dayOfMonth
                        }日的记录",
                    ) {
                        viewModel.restoreDay(event.record)
                    }
                }

                is LedgerEvent.DayRestored -> {
                    if (activeDaySheetDateText == event.date.toString()) {
                        dismissDaySheet()
                    }
                    showMessage("已恢复 ${event.date.monthValue}月${event.date.dayOfMonth}日的记录")
                }

                is LedgerEvent.NoAttendanceConfirmed -> {
                    showUndoMessage("已将 ${event.records.size} 天确认无出勤") {
                        viewModel.undoNoAttendance(event.records)
                    }
                }

                is LedgerEvent.NoAttendanceRestored -> {
                    showMessage("已撤销 ${event.count} 天确认")
                }

                is LedgerEvent.RecordsBatchUpdated -> {
                    showMessage(event.message)
                }

                is LedgerEvent.RecordsBatchDeleted -> {
                    showUndoMessage("已删除 ${event.records.size} 条记录") {
                        viewModel.restoreDeletedRecords(event.records)
                    }
                }

                is LedgerEvent.RecordsBatchRestored -> {
                    showMessage("已恢复 ${event.count} 条记录")
                }

                is LedgerEvent.CsvExportReady -> {
                    pendingCsvContent = event.content
                    exportLauncher.launch(event.suggestedName)
                }

                is LedgerEvent.CsvImportReview -> csvImportPreview = event.preview

                is LedgerEvent.CsvImported -> {
                    val message = buildString {
                        append("已导入 ${event.importedDays} 天记录")
                        if (event.overwriteDays > 0) append("，覆盖 ${event.overwriteDays} 天")
                        val skipped = event.skippedRows + event.sameDays
                        if (skipped > 0) append("，跳过 $skipped 天")
                        if (event.invalidRows > 0) append("，无效 ${event.invalidRows} 行")
                    }
                    if (event.undoAvailable) {
                        showUndoMessage(message) { viewModel.undoLastRestore() }
                    } else {
                        showMessage(message)
                    }
                }

                is LedgerEvent.BackupExportReady -> {
                    pendingBackupContent = event.content
                    pendingBackupWasEncrypted = event.encrypted
                    backupExportLauncher.launch(event.suggestedName)
                }

                is LedgerEvent.ProfileArchiveExportReady -> {
                    pendingProfileArchiveContent = event.content
                    profileArchiveExportLauncher.launch(event.suggestedName)
                }

                is LedgerEvent.DiagnosticReady -> {
                    pendingDiagnosticContent = event.content
                    diagnosticExportLauncher.launch(event.suggestedName)
                }

                is LedgerEvent.BackupImportReview -> {
                    backupImportPreview = event.preview
                }

                is LedgerEvent.ProfileArchiveImportReview -> {
                    profileArchiveImportPreview = event.preview
                }

                is LedgerEvent.BackupImported -> {
                    dismissDaySheet()
                    quickPrefillDate = null
                    backupImportPreview = null
                    resetProfileRoute()
                    val message = if (event.settingsOnly) {
                        "设置已恢复，工时记录保持不变"
                    } else {
                        buildString {
                            append(
                                "已恢复 ${event.recordCount} 天记录与 " +
                                    "${event.templateCount} 个班次模板",
                            )
                            if (event.overrideCount > 0) {
                                append(" · 自定义日历 ${event.overrideCount} 条")
                            }
                            if (event.holidayCount > 0) {
                                append(" · 节假日 ${event.holidayCount} 条")
                            }
                            if (event.closeoutCount > 0) {
                                append(" · 结算 ${event.closeoutCount} 个版本")
                            }
                        }
                    }
                    if (event.undoAvailable) {
                        showUndoMessage(message) { viewModel.undoLastRestore() }
                    } else {
                        showMessage(message)
                    }
                }

                is LedgerEvent.ProfileArchiveImported -> {
                    profileArchiveImportPreview = null
                    resetProfileRoute(ProfileRoute.PROFILES)
                    if (event.mode == ProfileArchiveImportMode.REPLACE_CURRENT) {
                        showUndoMessage("已替换工作档案 ${event.profileName}") {
                            viewModel.undoProfileArchiveImport()
                        }
                    } else {
                        showMessage("已新建并导入工作档案 ${event.profileName}")
                    }
                }

                LedgerEvent.RestoreUndone -> showMessage("已撤销恢复，原有数据已回来")
                LedgerEvent.CsvImportUndone -> showMessage("已撤销导入，原有记录已回来")
                LedgerEvent.ProfileArchiveImportUndone -> showMessage("已撤销工作档案导入")

                is LedgerEvent.SettingsSaveSucceeded -> showMessage(event.message)

                is LedgerEvent.AppLockRecoveryCodeGenerated -> {
                    pendingRecoveryCode = event.code
                }

                is LedgerEvent.ShiftTemplateSaved -> {
                    resetProfileRoute(ProfileRoute.SHIFT_TEMPLATES)
                    creatingTemplate = false
                    showMessage("已保存班次“${event.name}”")
                }

                is LedgerEvent.ShiftTemplateDeleted -> {
                    resetProfileRoute(ProfileRoute.SHIFT_TEMPLATES)
                    showMessage("已删除班次“${event.name}”")
                }

                is LedgerEvent.RotationSaved -> {
                    resetProfileRoute()
                    showMessage("轮班已保存 · 每 ${event.slotCount} 天循环")
                }

                LedgerEvent.RotationCleared -> {
                    resetProfileRoute()
                    showMessage("已清除轮班周期")
                }

                is LedgerEvent.CalendarOverrideSaved -> {
                    showMessage(
                        "已把 ${event.date.monthValue}月${event.date.dayOfMonth}日 标记为${event.label}",
                    )
                }

                is LedgerEvent.CalendarOverrideRemoved -> {
                    showMessage(
                        "已移除 ${event.date.monthValue}月${event.date.dayOfMonth}日 的自定义标记",
                    )
                }

                is LedgerEvent.HolidayPackImported -> {
                    showMessage(
                        "已导入 ${event.yearCount} 个年度、${event.holidayCount} 条节假日",
                    )
                }

                is LedgerEvent.HolidayPackYearRemoved -> {
                    showMessage("已移除 ${event.year} 年的导入数据")
                }

                is LedgerEvent.HolidayPackTemplateReady -> {
                    pendingHolidayPackContent = event.content
                    holidayPackExportLauncher.launch(event.suggestedName)
                }

                is LedgerEvent.ProfileSwitched -> {
                    dismissDaySheet()
                    showMessage("已切换到“${event.name}”")
                }

                is LedgerEvent.ProfileSaved -> {
                    showMessage("已保存工作“${event.name}”")
                }

                is LedgerEvent.ProfileDeleted -> {
                    showMessage("已删除工作“${event.name}”")
                }

                is LedgerEvent.IncomeAdjustmentSaved -> {
                    showMessage("已保存${event.typeLabel}")
                }

                is LedgerEvent.IncomeAdjustmentDeleted -> {
                    showMessage("已删除${event.typeLabel}")
                }

                is LedgerEvent.PayrollSettlementSaved -> {
                    showMessage("已冻结 ${event.label} 的工资结算")
                }

                is LedgerEvent.CycleCloseoutSaved -> {
                    showMessage("已结算 ${event.label}")
                }

                is LedgerEvent.CycleCloseoutReopened -> {
                    showMessage("${event.label} 已重新打开")
                }

                is LedgerEvent.RecordTemplateSaved -> {
                    showMessage("已保存记录模板“${event.name}”")
                }

                is LedgerEvent.RecordTemplateDeleted -> {
                    showMessage("已删除记录模板“${event.name}”")
                }

                is LedgerEvent.AutoBackupCompleted -> {
                    showMessage(event.message)
                }

                is LedgerEvent.Error -> {
                    showMessage(event.message)
                }
            }
        }
    }

    val state = uiState
    val autoBackupSettings = state?.settings
    LaunchedEffect(
        autoBackupSettings?.autoBackupEnabled,
        autoBackupSettings?.autoBackupDirectoryUri,
        autoBackupSettings?.autoBackupIntervalDays,
        autoBackupSettings?.autoBackupLastSuccessEpochMillis,
    ) {
        if (autoBackupSettings != null) {
            autoBackupScheduler.schedule(autoBackupSettings)
        }
    }
    val activeDaySheetKind = activeDaySheetKindName
        ?.let { name -> runCatching { DaySheetTargetKind.valueOf(name) }.getOrNull() }
    val activeDaySheetDate = activeDaySheetDateText
        ?.let { value -> runCatching { LocalDate.parse(value) }.getOrNull() }
    val activeDaySheetRecord = activeDaySheetDate?.let { date ->
        state?.recordsByDate?.get(date)
            ?: state?.todayRecord?.takeIf { it.date == date }
    }
    val activeDaySheet = when (activeDaySheetKind) {
        DaySheetTargetKind.FUTURE ->
            activeDaySheetDate?.let(DaySheetTarget::Future)

        DaySheetTargetKind.DETAIL ->
            activeDaySheetDate?.let { date ->
                activeDaySheetRecord?.let { record ->
                    DaySheetTarget.Detail(date, record)
                }
            }

        DaySheetTargetKind.EDIT ->
            activeDaySheetDate?.let { date ->
                activeDaySheetRecord?.let { record ->
                    DaySheetTarget.Edit(date, record)
                }
            }

        DaySheetTargetKind.NEW ->
            activeDaySheetDate?.let(DaySheetTarget::New)

        null -> null
    }

    val currentState = state
    LaunchedEffect(
        activeDaySheetKind,
        activeDaySheetDate,
        currentState?.today,
        currentState?.selectedMonth,
        currentState?.activeProfileId,
    ) {
        val targetDate = activeDaySheetDate
        val canSuggest = activeDaySheetKind == DaySheetTargetKind.NEW &&
            targetDate != null &&
            currentState != null &&
            targetDate == currentState.today &&
            currentState.selectedMonth == YearMonth.from(currentState.today)
        if (canSuggest) {
            viewModel.loadDaySuggestion(targetDate)
        } else {
            viewModel.clearDaySuggestion()
        }
    }

    LaunchedEffect(
        statisticsRoute,
        selectedTab,
        currentState?.activeProfileId,
        currentState?.selectedMonth,
        currentState?.calendarOverrides,
    ) {
        if (
            selectedTab == MainTab.STATISTICS &&
            statisticsRoute == StatisticsRoute.CLOSE_OUT
        ) {
            viewModel.loadCloseoutScreen()
        } else {
            viewModel.closeCloseoutScreen()
        }
    }

    fun handlePendingItem(item: PendingItem) {
        val current = state ?: return
        showPendingItemsSheet = false
        when (item.action) {
            PendingAction.EDIT_DAY -> {
                val date = item.date ?: return
                viewModel.selectDate(date)
                val closeoutRecord = closeoutScreenState
                    ?.recordsByDate
                    ?.get(date)
                val record = closeoutRecord
                    ?: current.recordsByDate[date]
                    ?: current.todayRecord?.takeIf { it.date == date }
                openDaySheet(
                    if (record == null) {
                        DaySheetTarget.New(date)
                    } else {
                        DaySheetTarget.Edit(date, record)
                    },
                )
            }

            PendingAction.OPEN_INCOME -> {
                selectedTabName = MainTab.PROFILE.name
                resetProfileRoute(ProfileRoute.INCOME)
            }

            PendingAction.OPEN_CLOSEOUT -> {
                selectedTabName = MainTab.STATISTICS.name
                statisticsRouteName = StatisticsRoute.CLOSE_OUT.name
            }

            PendingAction.OPEN_BACKUP -> {
                selectedTabName = MainTab.PROFILE.name
                resetProfileRoute(ProfileRoute.AUTO_BACKUP)
            }

            PendingAction.OPEN_CALENDAR -> {
                selectedTabName = MainTab.PROFILE.name
                resetProfileRoute(ProfileRoute.HOLIDAYS)
            }
        }
    }

    fun resolvePendingItem(item: PendingItem, resolution: PendingResolution) {
        val date = item.date ?: return
        when (resolution) {
            PendingResolution.MAKEUP_WORK -> {
                showPendingItemsSheet = false
                viewModel.saveCalendarOverride(
                    date = date,
                    type = CalendarOverrideType.MAKEUP_WORK,
                    note = "结算检查直接处理",
                )
            }

            PendingResolution.MARK_REST -> {
                showPendingItemsSheet = false
                viewModel.saveCalendarOverride(
                    date = date,
                    type = CalendarOverrideType.REST,
                    note = "结算检查直接处理",
                )
            }

            PendingResolution.EDIT_RECORD -> {
                handlePendingItem(item.copy(action = PendingAction.EDIT_DAY))
            }
        }
    }

    var systemAnimationsEnabled by remember {
        mutableStateOf(ValueAnimator.areAnimatorsEnabled())
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        systemAnimationsEnabled = ValueAnimator.areAnimatorsEnabled()
    }
    val reduceMotion = resolveReduceMotion(
        appPreference = state?.settings?.reduceMotion == true,
        systemAnimationsEnabled = systemAnimationsEnabled,
    )

    LaunchedEffect(state?.settings) {
        state?.settings?.let { settings ->
            ReminderScheduler(context).reschedule(settings)
        }
    }

    LaunchedEffect(state?.activeProfileId, state?.records, state?.today) {
        if (state != null) {
            WorkLedgerWidgetProvider.requestUpdate(context)
        }
    }

    LaunchedEffect(
        state?.settings?.onboardingComplete,
        launchEvent?.id,
        appLockConfig.loaded,
        appLockConfig.isActive,
        sessionUnlocked,
    ) {
        if (
            !shortcutMayRoute(
                appLockLoaded = appLockConfig.loaded,
                appLockActive = appLockConfig.isActive,
                sessionUnlocked = sessionUnlocked,
            )
        ) {
            return@LaunchedEffect
        }
        val current = state ?: return@LaunchedEffect
        val event = launchEvent ?: return@LaunchedEffect
        if (event.quickRecord && current.settings.onboardingComplete) {
            if (activeDaySheetKindName != null) {
                showMessage("当前记录尚未保存，请先关闭或保存后再使用快捷方式")
                onLaunchEventConsumed()
                return@LaunchedEffect
            }
            val targetDate = current.today.plusDays(event.recordDayOffset.toLong())
            val targetRecord = if (YearMonth.from(targetDate) == current.selectedMonth) {
                current.recordsByDate[targetDate] ?: if (targetDate == current.today) {
                    current.todayRecord
                } else {
                    null
                }
            } else {
                viewModel.findDayRecord(targetDate)
            }
            viewModel.selectDate(targetDate)
            selectedTabName = MainTab.RECORD.name
            resetProfileRoute()
            statisticsRouteName = StatisticsRoute.HOME.name
            openDaySheet(
                resolveQuickRecordTarget(
                    date = targetDate,
                    record = targetRecord,
                ),
            )
            quickPrefillDate = targetDate.toString()
        }
        when (event.destination) {
            MainActivity.DESTINATION_STATISTICS -> {
                dismissDaySheet()
                selectedTabName = MainTab.STATISTICS.name
                resetProfileRoute()
                statisticsRouteName = StatisticsRoute.HOME.name
            }

            MainActivity.DESTINATION_SETTINGS -> {
                dismissDaySheet()
                selectedTabName = MainTab.PROFILE.name
                statisticsRouteName = StatisticsRoute.HOME.name
                resetProfileRoute(ProfileRoute.SETTINGS)
            }
        }
        onLaunchEventConsumed()
    }

    val showingProfileSubpage =
        selectedTab == MainTab.PROFILE && profileRoute != ProfileRoute.HOME
    val showingStatisticsSubpage =
        selectedTab == MainTab.STATISTICS && statisticsRoute != StatisticsRoute.HOME
    val snackbarBottomPadding = when {
        showingStatisticsSubpage && recordBatchBarVisible -> 112.dp
        showingProfileSubpage || showingStatisticsSubpage -> 20.dp
        selectedTab == MainTab.RECORD -> 166.dp
        else -> 94.dp
    }

    fun launchBiometricUnlock() {
        val host = activity ?: return
        if (biometricInFlight) return
        biometricInFlight = true
        BiometricUnlock.authenticate(
            activity = host,
            negativeLabel = when (appLockConfig.method) {
                AppLockMethod.PIN -> "改用 PIN"
                AppLockMethod.PATTERN -> "改用图案"
            },
            onSuccess = {
                sessionUnlocked = true
                lockError = null
                biometricInFlight = false
            },
            onFailure = { message ->
                biometricInFlight = false
                if (message.isNotBlank() && !message.contains("取消")) {
                    lockError = message
                }
            },
        )
    }

    LaunchedEffect(
        appLockConfig.loaded,
        appLockVisible,
        appLockConfig.biometricEnabled,
        lockGeneration,
    ) {
        if (
            shouldAutoPromptBiometric(
                configLoaded = appLockConfig.loaded,
                lockActive = appLockVisible,
                biometricEnabled = appLockConfig.biometricEnabled,
                biometricAvailable = BiometricUnlock.isAvailable(context),
                alreadyAttempted = biometricAutoAttempted,
                authenticationInFlight = biometricInFlight,
            )
        ) {
            biometricAutoAttempted = true
            launchBiometricUnlock()
        }
    }

    CompositionLocalProvider(
        LocalReduceMotion provides reduceMotion,
        LocalLiquidGlassEnabled provides
            (state?.settings?.liquidGlassEnabled == true),
        LocalBottomBarBackgroundOpacity provides (
            SurfaceOpacity.normalize(
                state?.settings?.bottomBarBackgroundOpacityPercent
                    ?: SurfaceOpacity.DEFAULT_BOTTOM_PERCENT,
            ) / 100f
            ),
        LocalLiquidGlassIntensity provides (
            LiquidGlassIntensity.normalize(
                state?.settings?.liquidGlassIntensityPercent
                    ?: LiquidGlassIntensity.DEFAULT_PERCENT,
            ) / 100f
            ),
        LocalLiquidGlassRenderQuality provides resolveLiquidGlassRenderQuality(
            lowRamDevice = activityManager?.isLowRamDevice == true,
            memoryClassMb = activityManager?.memoryClass ?: 512,
            powerSaveMode = powerSaveMode,
            reduceMotion = reduceMotion,
        ),
    ) {
    Box(modifier = Modifier.fillMaxSize().background(SystemBackground)) {
        WorkLedgerAdaptiveFrame(modifier = Modifier.fillMaxSize()) {
            when {
                !appLockConfig.loaded -> LoadingScreen()
                state == null -> LoadingScreen()
                !state.settings.onboardingComplete -> SetupScreen(
                    dynamicColorEnabled = state.settings.dynamicColorEnabled,
                    onDynamicColorEnabledChange =
                        viewModel::updateDynamicColorEnabled,
                    onComplete = viewModel::completeSetup,
                )

                else -> Box(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AnimatedContent(
                        targetState = selectedTab,
                        modifier = Modifier.fillMaxSize(),
                        transitionSpec = {
                            val fadeInMillis = WorkLedgerMotion.duration(
                                WorkLedgerMotion.FastMillis,
                                reduceMotion,
                            )
                            val fadeOutMillis = WorkLedgerMotion.duration(
                                WorkLedgerMotion.InstantMillis,
                                reduceMotion,
                            )
                            val slideMillis = WorkLedgerMotion.duration(
                                WorkLedgerMotion.StandardMillis,
                                reduceMotion,
                            )
                            (
                                fadeIn(tween(fadeInMillis)) +
                                    slideInVertically(tween(slideMillis)) { height ->
                                        height / 32
                                    }
                                ).togetherWith(
                                fadeOut(tween(fadeOutMillis)) +
                                    slideOutVertically(tween(slideMillis)) { height ->
                                        -height / 48
                                    },
                            )
                        },
                        label = "main-tab-transition",
                    ) { activeTab ->
                    val pageKey = when (activeTab) {
                        MainTab.RECORD -> "page:record"
                        MainTab.STATISTICS -> "page:statistics:${statisticsRoute.name}"
                        MainTab.PROFILE -> currentProfilePageKey()
                    }
                    pageStateHolder.SaveableStateProvider(pageKey) {
                    when (activeTab) {
                        MainTab.RECORD -> LedgerScreen(
                            state = state,
                            onPreviousMonth = { viewModel.shiftMonth(-1) },
                            onNextMonth = { viewModel.shiftMonth(1) },
                            onDateSelected = { date ->
                                viewModel.selectDate(date)
                                openDaySheet(
                                    resolveDaySheetTarget(
                                        date = date,
                                        today = state.today,
                                        record = state.recordsByDate[date]
                                            ?: state.todayRecord
                                                ?.takeIf { it.date == date },
                                    ),
                                )
                            },
                            onOpenToday = {
                                if (state.selectedMonth != YearMonth.from(state.today)) {
                                    viewModel.goToToday()
                                } else {
                                    viewModel.selectDate(state.today)
                                    openDaySheet(
                                        resolveDaySheetTarget(
                                            date = state.today,
                                            today = state.today,
                                            record = state.recordsByDate[state.today]
                                                ?: state.todayRecord,
                                        ),
                                    )
                                }
                            },
                            onOpenStatistics = {
                                selectedTabName = MainTab.STATISTICS.name
                            },
                            onOpenProfiles = {
                                selectedTabName = MainTab.PROFILE.name
                                openProfileRoute(ProfileRoute.PROFILES)
                            },
                            onOpenPending = {
                                showPendingItemsSheet = true
                            },
                        )

                        MainTab.STATISTICS -> when (statisticsRoute) {
                            StatisticsRoute.HOME -> StatisticsScreen(
                                state = state,
                                onPreviousMonth = { viewModel.shiftMonth(-1) },
                                onNextMonth = { viewModel.shiftMonth(1) },
                                onToday = viewModel::goToToday,
                                onSelectMonth = viewModel::goToMonth,
                                onOpenIncomeSettings = {
                                    selectedTabName = MainTab.PROFILE.name
                                    openProfileRoute(ProfileRoute.INCOME)
                                },
                                onOpenIncomeAdjustments = {
                                    selectedTabName = MainTab.PROFILE.name
                                    openProfileRoute(ProfileRoute.INCOME_ADJUSTMENTS)
                                },
                                onOpenCloseout = {
                                    statisticsRouteName =
                                        StatisticsRoute.CLOSE_OUT.name
                                },
                                onOpenPending = {
                                    showPendingItemsSheet = true
                                },
                                onOpenRecords = {
                                    viewModel.prepareRecordSearch(state.selectedMonth)
                                    statisticsRouteName = StatisticsRoute.RECORDS.name
                                },
                                onOpenReports = {
                                    statisticsRouteName = StatisticsRoute.REPORTS.name
                                },
                            )

                            StatisticsRoute.CLOSE_OUT -> CycleCloseoutScreen(
                                screen = closeoutScreenState,
                                onBack = {
                                    statisticsRouteName = StatisticsRoute.HOME.name
                                },
                                onOpenIncome = {
                                    selectedTabName = MainTab.PROFILE.name
                                    resetProfileRoute(ProfileRoute.INCOME)
                                },
                                onOpenPending = {
                                    showPendingItemsSheet = true
                                },
                                onOpenPendingItem = ::handlePendingItem,
                                onOpenToday = {
                                    val today = state.today
                                    viewModel.goToToday()
                                    openDaySheet(
                                        resolveDaySheetTarget(
                                            date = today,
                                            today = today,
                                            record = state.recordsByDate[today]
                                                ?: state.todayRecord,
                                        ),
                                    )
                                },
                                onOpenDay = { date ->
                                    val record = closeoutScreenState
                                        ?.recordsByDate
                                        ?.get(date)
                                        ?: state.recordsByDate[date]
                                    openDaySheet(
                                        if (record == null) {
                                            DaySheetTarget.New(date)
                                        } else {
                                            DaySheetTarget.Edit(date, record)
                                        },
                                    )
                                },
                                onConfirm = viewModel::confirmCycleCloseout,
                                onReopen = viewModel::reopenCycleCloseout,
                                onRecordActual =
                                    viewModel::recordCycleCloseoutActual,
                                onSelectCycle = viewModel::selectCloseoutCycle,
                                onExport = { closeout ->
                                    pendingCsvContent = SettlementExport.csv(closeout)
                                    exportLauncher.launch(
                                        SettlementExport.suggestedFileName(closeout),
                                    )
                                },
                                incomeMode = state.settings.incomeMode,
                                weekStartsOn = state.settings.weekStartsOn,
                            )

                            StatisticsRoute.RECORDS -> {
                                val search by viewModel.recordSearch
                                    .collectAsStateWithLifecycle()
                                RecordSearchScreen(
                                    state = state,
                                    search = search,
                                    onBack = {
                                        statisticsRouteName = StatisticsRoute.HOME.name
                                    },
                                    onRecordClick = { record ->
                                        openDaySheet(
                                            DaySheetTarget.Detail(
                                                date = record.date,
                                                record = record,
                                            ),
                                        )
                                    },
                                    onFilterChange = viewModel::setRecordFilter,
                                    onBatchStatus = viewModel::batchUpdateStatus,
                                    onBatchShift = viewModel::batchUpdateShift,
                                    onBatchDelete = viewModel::batchDelete,
                                    onSelectionModeChange = { recordBatchBarVisible = it },
                                )
                            }

                            StatisticsRoute.REPORTS -> {
                                val reportRecords by viewModel.archiveRecords
                                    .collectAsStateWithLifecycle()
                                ReportScreen(
                                    state = state,
                                    records = reportRecords,
                                    onBack = {
                                        statisticsRouteName = StatisticsRoute.HOME.name
                                    },
                                    onExportPdf = { report, _ ->
                                        scope.launch {
                                            val profileName =
                                                state.activeProfile?.name ?: "我的工作"
                                            val bytes = runCatching {
                                                withContext(Dispatchers.Default) {
                                                    ReportFileExporter.createPdf(
                                                        report = report,
                                                        profileName = profileName,
                                                        incomeMode = state.settings.incomeMode,
                                                    )
                                                }
                                            }.getOrNull()
                                            if (bytes == null) {
                                                snackbarHostState.showSnackbar("PDF 生成失败")
                                            } else {
                                                pendingPdfBytes = bytes
                                                reportPdfLauncher.launch(
                                                    "记一笔-${report.start}-${report.end}.pdf",
                                                )
                                            }
                                        }
                                    },
                                    onExportImage = { report, _ ->
                                        scope.launch {
                                            val profileName =
                                                state.activeProfile?.name ?: "我的工作"
                                            val bytes = runCatching {
                                                withContext(Dispatchers.Default) {
                                                    ReportFileExporter.createLongImage(
                                                        report = report,
                                                        profileName = profileName,
                                                        incomeMode = state.settings.incomeMode,
                                                    )
                                                }
                                            }.getOrNull()
                                            if (bytes == null) {
                                                snackbarHostState.showSnackbar("长图生成失败")
                                            } else {
                                                pendingImageBytes = bytes
                                                reportImageLauncher.launch(
                                                    "记一笔-${report.start}-${report.end}.png",
                                                )
                                            }
                                        }
                                    },
                                    onExportIcs = { report, _ ->
                                        val profileName =
                                            state.activeProfile?.name ?: "我的工作"
                                        pendingIcsText = ReportExport.toIcs(
                                            report = report,
                                            profileName = profileName,
                                        )
                                        reportIcsLauncher.launch(
                                            "记一笔-${report.start}-${report.end}.ics",
                                        )
                                    },
                                )
                            }
                        }

                        MainTab.PROFILE -> when (profileRoute) {
                            ProfileRoute.HOME -> ProfileScreen(
                                settings = state.settings,
                                today = state.today,
                                currentProfile = state.activeProfile ?: WorkProfile(),
                                profileCount = state.profiles.size,
                                onOpenSettings = {
                                    openProfileRoute(ProfileRoute.SETTINGS)
                                },
                                onOpenProfiles = {
                                    openProfileRoute(ProfileRoute.PROFILES)
                                },
                                catalog = state.holidayCatalog,
                                overrideCount = state.calendarOverrides.size,
                                onOpenIncomeSettings = {
                                    openProfileRoute(ProfileRoute.INCOME)
                                },
                                onOpenIncomeAdjustments = {
                                    openProfileRoute(ProfileRoute.INCOME_ADJUSTMENTS)
                                },
                                onOpenOvertimeSettings = {
                                    openProfileRoute(ProfileRoute.OVERTIME)
                                },
                                onOpenWorkSettings = {
                                    openProfileRoute(ProfileRoute.WORK)
                                },
                                onOpenShiftTemplates = {
                                    openProfileRoute(ProfileRoute.SHIFT_TEMPLATES)
                                },
                                onOpenRotation = {
                                    openProfileRoute(ProfileRoute.ROTATION)
                                },
                                onOpenHolidays = {
                                    openProfileRoute(ProfileRoute.HOLIDAYS)
                                },
                                appLockEnabled = appLockConfig.isActive,
                                shiftTemplateCount = state.shiftTemplates.size,
                                closeoutCountThisYear = state.closeouts.count {
                                    it.cycleEnd.year == state.today.year &&
                                        it.status == com.workledger.app.domain.CloseoutStatus.CLOSED
                                },
                                onOpenCloseoutHistory = {
                                    selectedTabName = MainTab.STATISTICS.name
                                    statisticsRouteName = StatisticsRoute.CLOSE_OUT.name
                                },
                                yearSnapshot = run {
                                    val yearInsights = state.insights.filter {
                                        it.month.year == state.today.year
                                    }
                                    val yearMinutes = yearInsights.sumOf { it.summary.totalMinutes }
                                    val yearDays = yearInsights.sumOf {
                                        it.summary.workingDays + it.summary.restDays + it.summary.leaveDays
                                    }
                                    val yearPay = if (state.settings.hasIncomeConfigured) {
                                        yearInsights.sumOf { it.income.expectedPayCents }
                                    } else {
                                        null
                                    }
                                    ProfileYearSnapshot(
                                        totalMinutes = yearMinutes,
                                        expectedPayCents = yearPay,
                                        recordedDays = yearDays,
                                    )
                                },
                                onOpenGlobalSearch = {
                                    openProfileRoute(ProfileRoute.GLOBAL_SEARCH)
                                },
                            )

                            ProfileRoute.SETTINGS -> SettingsCenterScreen(
                                settings = state.settings,
                                settingsSaveState = settingsSaveState,
                                appLockEnabled = appLockConfig.isActive,
                                refreshRateLabel = refreshRateStatusLabel(
                                    refreshRateHz,
                                ),
                                onBack = ::closeProfileSubpage,
                                onOpenExperimental = {
                                    openProfileRoute(
                                        ProfileRoute.EXPERIMENTAL,
                                        parent = ProfileRoute.SETTINGS,
                                    )
                                },
                                onReduceMotionChanged =
                                    viewModel::updateReduceMotion,
                                onThemeModeChanged = viewModel::updateThemeMode,
                                onDynamicColorChanged =
                                    viewModel::updateDynamicColorEnabled,
                                onRecordTemplatesEnabledChanged =
                                    viewModel::updateRecordTemplatesEnabled,
                                onShiftTemplateApplyEnabledChanged =
                                    viewModel::updateShiftTemplateApplyEnabled,
                                onOpenRecordTemplates = {
                                    openProfileRoute(
                                        ProfileRoute.RECORD_TEMPLATES,
                                        parent = ProfileRoute.SETTINGS,
                                    )
                                },
                                onOpenProfiles = {
                                    openProfileRoute(
                                        ProfileRoute.PROFILES,
                                        parent = ProfileRoute.SETTINGS,
                                    )
                                },
                                onOpenReminders = {
                                    openProfileRoute(
                                        ProfileRoute.REMINDERS,
                                        parent = ProfileRoute.SETTINGS,
                                    )
                                },
                                onOpenSecurity = {
                                    openProfileRoute(
                                        ProfileRoute.SECURITY,
                                        parent = ProfileRoute.SETTINGS,
                                    )
                                },
                                onOpenDataHealth = {
                                    openProfileRoute(
                                        ProfileRoute.DATA_HEALTH,
                                        parent = ProfileRoute.SETTINGS,
                                    )
                                },
                                onOpenAutoBackup = {
                                    openProfileRoute(
                                        ProfileRoute.AUTO_BACKUP,
                                        parent = ProfileRoute.SETTINGS,
                                    )
                                },
                                onExportBackup = viewModel::prepareBackupExport,
                                onExportSettingsBackup =
                                    viewModel::prepareSettingsOnlyBackupExport,
                                onExportEncryptedBackup = {
                                    showEncryptedExportDialog = true
                                },
                                onImportBackup = {
                                    backupImportLauncher.launch(arrayOf("*/*"))
                                },
                                onExportCsv = viewModel::prepareCsvExport,
                                onImportCsv = {
                                    importLauncher.launch(arrayOf("*/*"))
                                },
                                onOpenAbout = {
                                    openProfileRoute(
                                        ProfileRoute.ABOUT,
                                        parent = ProfileRoute.SETTINGS,
                                    )
                                },
                                onOpenProjectAbout = {
                                    openProfileRoute(
                                        ProfileRoute.PROJECT_ABOUT,
                                        parent = ProfileRoute.SETTINGS,
                                    )
                                },
                                onOpenIncome = {
                                    openProfileRoute(
                                        ProfileRoute.INCOME,
                                        parent = ProfileRoute.SETTINGS,
                                    )
                                },
                                onOpenGlobalSearch = {
                                    openProfileRoute(
                                        ProfileRoute.GLOBAL_SEARCH,
                                        parent = ProfileRoute.SETTINGS,
                                    )
                                },
                            )

                            ProfileRoute.GLOBAL_SEARCH -> {
                                val searchRecords by viewModel.archiveRecords
                                    .collectAsStateWithLifecycle()
                                GlobalSearchScreen(
                                    records = searchRecords,
                                    settings = state.settings,
                                    shiftTemplates = state.shiftTemplates,
                                    onBack = ::closeProfileSubpage,
                                    onRecordClick = { record ->
                                        viewModel.selectDate(record.date)
                                        openDaySheet(
                                            DaySheetTarget.Detail(
                                                date = record.date,
                                                record = record,
                                            ),
                                        )
                                    },
                                    onSettingClick = { target ->
                                        when (target) {
                                            SettingsSearchId.REDUCE_MOTION,
                                            SettingsSearchId.THEME_MODE,
                                            SettingsSearchId.DYNAMIC_COLOR,
                                            SettingsSearchId.REFRESH_RATE,
                                            SettingsSearchId.GLOBAL_SEARCH,
                                            -> {
                                                profileRouteName =
                                                    ProfileRoute.SETTINGS.name
                                                profileBackStackNames = ""
                                            }

                                            SettingsSearchId.EXPERIMENTAL ->
                                                openProfileRoute(
                                                    ProfileRoute.EXPERIMENTAL,
                                                    parent = ProfileRoute.SETTINGS,
                                                )

                                            SettingsSearchId.RECORD_TEMPLATES -> {
                                                if (state.settings.recordTemplatesEnabled) {
                                                    profileBackStackNames =
                                                        ProfileRoute.SETTINGS.name
                                                    profileRouteName =
                                                        ProfileRoute.RECORD_TEMPLATES.name
                                                } else {
                                                    profileRouteName =
                                                        ProfileRoute.SETTINGS.name
                                                    profileBackStackNames = ""
                                                }
                                            }

                                            SettingsSearchId.PROFILES ->
                                                openProfileRoute(
                                                    ProfileRoute.PROFILES,
                                                    parent = ProfileRoute.SETTINGS,
                                                )

                                            SettingsSearchId.REMINDERS ->
                                                openProfileRoute(
                                                    ProfileRoute.REMINDERS,
                                                    parent = ProfileRoute.SETTINGS,
                                                )

                                            SettingsSearchId.SECURITY ->
                                                openProfileRoute(
                                                    ProfileRoute.SECURITY,
                                                    parent = ProfileRoute.SETTINGS,
                                                )

                                            SettingsSearchId.DATA_HEALTH ->
                                                openProfileRoute(
                                                    ProfileRoute.DATA_HEALTH,
                                                    parent = ProfileRoute.SETTINGS,
                                                )

                                            SettingsSearchId.AUTO_BACKUP ->
                                                openProfileRoute(
                                                    ProfileRoute.AUTO_BACKUP,
                                                    parent = ProfileRoute.SETTINGS,
                                                )

                                            SettingsSearchId.ABOUT ->
                                                openProfileRoute(
                                                    ProfileRoute.ABOUT,
                                                    parent = ProfileRoute.SETTINGS,
                                                )

                                            SettingsSearchId.PROJECT_ABOUT ->
                                                openProfileRoute(
                                                    ProfileRoute.PROJECT_ABOUT,
                                                    parent = ProfileRoute.SETTINGS,
                                                )

                                            SettingsSearchId.INCOME_SETTINGS ->
                                                openProfileRoute(
                                                    ProfileRoute.INCOME,
                                                    parent = ProfileRoute.SETTINGS,
                                                )

                                            SettingsSearchId.BACKUP,
                                            SettingsSearchId.SETTINGS_BACKUP,
                                            SettingsSearchId.EXPORT_CSV,
                                            SettingsSearchId.IMPORT_CSV,
                                            SettingsSearchId.SHIFT_TEMPLATE_APPLY,
                                            -> {
                                                profileRouteName =
                                                    ProfileRoute.SETTINGS.name
                                                profileBackStackNames = ""
                                                when (target) {
                                                    SettingsSearchId.BACKUP ->
                                                        viewModel
                                                            .prepareBackupExport()

                                                    SettingsSearchId.SETTINGS_BACKUP ->
                                                        viewModel
                                                            .prepareSettingsOnlyBackupExport()

                                                    SettingsSearchId.EXPORT_CSV ->
                                                        viewModel.prepareCsvExport()

                                                    SettingsSearchId.IMPORT_CSV ->
                                                        importLauncher.launch(
                                                            arrayOf("*/*"),
                                                        )

                                                    else -> Unit
                                                }
                                            }

                                            SettingsSearchId.ENCRYPTED_BACKUP -> {
                                                profileRouteName =
                                                    ProfileRoute.SETTINGS.name
                                                profileBackStackNames = ""
                                                showEncryptedExportDialog = true
                                            }

                                            SettingsSearchId.RESTORE_BACKUP -> {
                                                profileRouteName =
                                                    ProfileRoute.SETTINGS.name
                                                profileBackStackNames = ""
                                                backupImportLauncher.launch(
                                                    arrayOf("*/*"),
                                                )
                                            }
                                        }
                                    },
                                    onRecordTemplateClick = {
                                        openProfileRoute(
                                            ProfileRoute.RECORD_TEMPLATES,
                                            parent = ProfileRoute.SETTINGS,
                                        )
                                    },
                                    onShiftTemplateClick = {
                                        openProfileRoute(
                                            ProfileRoute.SHIFT_TEMPLATES,
                                            parent = ProfileRoute.SETTINGS,
                                        )
                                    },
                                    onLicenseClick = { licenseId ->
                                        selectedOpenSourceId = licenseId
                                        profileBackStackNames = listOf(
                                            ProfileRoute.SETTINGS.name,
                                            ProfileRoute.PROJECT_ABOUT.name,
                                            ProfileRoute.OPEN_SOURCE.name,
                                        ).joinToString(",")
                                        profileRouteName =
                                            ProfileRoute.OPEN_SOURCE_DETAIL.name
                                    },
                                )
                            }

                            ProfileRoute.EXPERIMENTAL -> ExperimentalSettingsScreen(
                                settings = state.settings,
                                onBack = ::closeProfileSubpage,
                                onLiquidGlassChanged =
                                    viewModel::updateLiquidGlassEnabled,
                                onBottomBackgroundOpacityChanged =
                                    viewModel::updateBottomBarBackgroundOpacity,
                                onSheetBackgroundOpacityChanged =
                                    viewModel::updateSheetBackgroundOpacity,
                                onLiquidGlassIntensityChanged =
                                    viewModel::updateLiquidGlassIntensity,
                                onMiuixExperimentalChanged =
                                    viewModel::updateMiuixExperimentalEnabled,
                            )

                            ProfileRoute.PROFILES -> WorkProfilesScreen(
                                profiles = state.profiles,
                                activeProfileId = state.activeProfileId,
                                onBack = ::closeProfileSubpage,
                                onSwitch = viewModel::switchProfile,
                                onCreate = viewModel::createProfile,
                                onRename = viewModel::renameProfile,
                                onDelete = viewModel::deleteProfile,
                                onExportCurrent = viewModel::prepareProfileArchiveExport,
                                onImportArchive = {
                                    profileArchiveImportLauncher.launch(arrayOf("application/json", "text/json", "*/*"))
                                },
                            )

                            ProfileRoute.INCOME -> IncomeSettingsScreen(
                                settings = state.settings,
                                today = state.today,
                                holidayCatalog = state.holidayCatalog,
                                calendarOverrides = state.overridesByDate,
                                hasHistoricalCloseouts = state.closeouts.isNotEmpty(),
                                onBack = ::closeProfileSubpage,
                                onSave = { updated ->
                                    viewModel.updateIncomeSettings(updated)
                                    closeProfileSubpage()
                                },
                            )

                            ProfileRoute.INCOME_ADJUSTMENTS ->
                                IncomeAdjustmentsScreen(
                                    settings = state.settings,
                                    today = state.today,
                                    adjustments = state.incomeAdjustments,
                                    onBack = ::closeProfileSubpage,
                                    onSave = viewModel::saveIncomeAdjustment,
                                    onDelete = viewModel::deleteIncomeAdjustment,
                                )

                            ProfileRoute.OVERTIME -> OvertimeSettingsScreen(
                                settings = state.settings,
                                today = state.today,
                                calendarOverrides = state.overridesByDate,
                                cycleRecords = state.cycleRecords,
                                onBack = ::closeProfileSubpage,
                                onOpenWorkSettings = {
                                    openProfileRoute(ProfileRoute.WORK)
                                },
                                onSave = { overtimeMode, thresholdMinutes,
                                    restDaysCount, workdayMultiplier,
                                    offdayMultiplier, workdayRate, offdayRate ->
                                    viewModel.updateOvertimeSettings(
                                        overtimeMode = overtimeMode,
                                        overtimeCycleThresholdMinutes = thresholdMinutes,
                                        overtimeRestDaysCountTowardThreshold =
                                            restDaysCount,
                                        workdayOvertimeMultiplierBp = workdayMultiplier,
                                        offdayOvertimeMultiplierBp = offdayMultiplier,
                                        workdayOvertimeHourlyRateCents = workdayRate,
                                        offdayOvertimeHourlyRateCents = offdayRate,
                                    )
                                    closeProfileSubpage()
                                },
                            )

                            ProfileRoute.WORK -> WorkSettingsScreen(
                                settings = state.settings,
                                onBack = ::closeProfileSubpage,
                                onDayEditorPresentationSelected = { presentation ->
                                    viewModel.updateDayEditorPresentation(presentation)
                                },
                                onSave = { standardMinutes, workdays, defaultShift,
                                    defaultTimeEntryMode, timeRoundingMinutes,
                                    dayEditorPresentation ->
                                    viewModel.updateWorkSettings(
                                        standardMinutes = standardMinutes,
                                        workdays = workdays,
                                        defaultShift = defaultShift,
                                        defaultTimeEntryMode = defaultTimeEntryMode,
                                        timeRoundingMinutes = timeRoundingMinutes,
                                        dayEditorPresentation = dayEditorPresentation,
                                    )
                                    closeProfileSubpage()
                                },
                            )

                            ProfileRoute.SHIFT_TEMPLATES -> ShiftTemplatesScreen(
                                templates = state.shiftTemplates,
                                onBack = ::closeProfileSubpage,
                                onAdd = {
                                    creatingTemplate = true
                                    editingTemplateId = null
                                    profileRouteName = ProfileRoute.TEMPLATE_EDITOR.name
                                },
                                onEdit = { template ->
                                    creatingTemplate = false
                                    editingTemplateId = template.id
                                    profileRouteName = ProfileRoute.TEMPLATE_EDITOR.name
                                },
                            )

                            ProfileRoute.RECORD_TEMPLATES -> {
                                if (state.settings.recordTemplatesEnabled) {
                                    RecordTemplatesScreen(
                                        templates = state.settings.recordTemplates,
                                        miuixEnabled =
                                            state.settings.miuixExperimentalEnabled,
                                        onBack = ::closeProfileSubpage,
                                        onDelete = viewModel::deleteRecordTemplate,
                                        onToggleEnabled = viewModel::setRecordTemplateEnabled,
                                        onMove = viewModel::moveRecordTemplate,
                                        onDuplicate = viewModel::duplicateRecordTemplate,
                                    )
                                } else {
                                    LaunchedEffect(Unit) {
                                        resetProfileRoute(ProfileRoute.SETTINGS)
                                    }
                                }
                            }

                            ProfileRoute.TEMPLATE_EDITOR -> {
                                val existingTemplate = editingTemplateId
                                    ?.let { id ->
                                        state.shiftTemplates.firstOrNull { it.id == id }
                                    }
                                if (existingTemplate == null && !creatingTemplate) {
                                    LaunchedEffect(Unit) {
                                        profileRouteName =
                                            ProfileRoute.SHIFT_TEMPLATES.name
                                    }
                                } else {
                                    ShiftTemplateEditorScreen(
                                        existing = existingTemplate,
                                        onBack = {
                                            profileRouteName =
                                                ProfileRoute.SHIFT_TEMPLATES.name
                                        },
                                        onSave = {
                                            viewModel.saveShiftTemplate(it)
                                        },
                                        onDelete = {
                                            viewModel.deleteShiftTemplate(it)
                                        },
                                    )
                                }
                            }

                            ProfileRoute.ROTATION -> RotationPlanScreen(
                                templates = state.shiftTemplates,
                                initialPlan = state.rotationPlan,
                                today = state.today,
                                workdays = state.settings.workdays,
                                onBack = ::closeProfileSubpage,
                                onSave = { slots, anchorDate ->
                                    viewModel.saveRotation(slots, anchorDate)
                                },
                                onClear = viewModel::clearRotation,
                            )

                            ProfileRoute.HOLIDAYS -> HolidaysScreen(
                                today = state.today,
                                catalog = state.holidayCatalog,
                                overrides = state.calendarOverrides,
                                importedYears = state.importedHolidayYears,
                                dayContextFor = state::dayContext,
                                noticeFor = state::calendarNotice,
                                onSaveOverride = { date, type, label, note ->
                                    viewModel.saveCalendarOverride(date, type, label, note)
                                },
                                onRemoveOverride = viewModel::removeCalendarOverride,
                                onImportPack = {
                                    holidayPackImportLauncher.launch(arrayOf("*/*"))
                                },
                                onPrepareTemplate = viewModel::prepareHolidayPackTemplate,
                                onRemoveImportedYear = viewModel::removeImportedHolidayYear,
                                onBack = ::closeProfileSubpage,
                            )

                            ProfileRoute.REMINDERS -> {
                                val widgetRecords by viewModel.widgetRecords
                                    .collectAsStateWithLifecycle()
                                val widgetMonthRecords by viewModel.widgetMonthRecords
                                    .collectAsStateWithLifecycle()
                                ReminderSettingsScreen(
                                    settings = state.settings,
                                    today = state.today,
                                    widgetSnapshot = WidgetSnapshot.build(
                                        today = state.today,
                                        records = widgetRecords,
                                        settings = state.settings,
                                        profileName = state.activeProfile?.name
                                            ?: "我的工作",
                                        monthRecords = widgetMonthRecords,
                                    ),
                                    notificationsEnabled = notificationsEnabled,
                                    onRequestNotifications = ::requestNotificationAccess,
                                    onSendTestNotification = {
                                        val sent = ReminderNotifications.show(
                                            context = context,
                                            kind = ReminderKind.END_OF_DAY,
                                            test = true,
                                        )
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                if (sent) {
                                                    "测试提醒已发送"
                                                } else {
                                                    "请先开启系统通知"
                                                },
                                            )
                                        }
                                    },
                                    onBack = ::closeProfileSubpage,
                                    onSave = { updated ->
                                        viewModel.updateReminderSettings(updated)
                                        closeProfileSubpage()
                                    },
                                )
                            }

                            ProfileRoute.SECURITY -> SecuritySettingsScreen(
                                config = appLockConfig,
                                biometricAvailable = BiometricUnlock.isAvailable(context),
                                onBack = ::closeProfileSubpage,
                                onSetPin = { pin ->
                                    viewModel.setAppLockPin(pin)
                                    scope.launch {
                                        snackbarHostState.showSnackbar("应用锁已开启")
                                    }
                                },
                                onSetPattern = { pattern ->
                                    viewModel.setAppLockPattern(pattern)
                                    scope.launch {
                                        snackbarHostState.showSnackbar("图案锁已开启")
                                    }
                                },
                                onSelectMethod = viewModel::setAppLockMethod,
                                onEnableLock = {
                                    viewModel.enableAppLock()
                                    scope.launch {
                                        snackbarHostState.showSnackbar("应用锁已开启")
                                    }
                                },
                                onDisableLock = {
                                    viewModel.disableAppLock()
                                    scope.launch {
                                        snackbarHostState.showSnackbar("应用锁已关闭")
                                    }
                                },
                                onBiometricChange = viewModel::setAppLockBiometricEnabled,
                                onAutoLockDelayChange =
                                    viewModel::setAppLockAutoLockDelay,
                                onHideInRecentsChange =
                                    viewModel::setAppLockHideInRecents,
                                onRegenerateRecoveryCode =
                                    viewModel::regenerateAppLockRecoveryCode,
                                onLockNow = {
                                    resetProfileRoute()
                                    sessionUnlocked = false
                                    lockError = null
                                    biometricAutoAttempted = false
                                    biometricInFlight = false
                                    lockGeneration++
                                },
                            )

                            ProfileRoute.DATA_HEALTH -> DataHealthRoute(
                                viewModel = viewModel,
                                onBack = ::closeProfileSubpage,
                                onExportDiagnostic = viewModel::prepareDiagnosticExport,
                            )

                            ProfileRoute.AUTO_BACKUP -> AutoBackupSettingsScreen(
                                settings = state.settings,
                                running = autoBackupRunning,
                                onBack = ::closeProfileSubpage,
                                onSelectDirectory = {
                                    autoBackupDirectoryLauncher.launch(null)
                                },
                                onEnabledChanged = { enabled ->
                                    viewModel.updateAutoBackupSettings(
                                        enabled = enabled,
                                        directoryUri =
                                            state.settings.autoBackupDirectoryUri,
                                        intervalDays =
                                            state.settings.autoBackupIntervalDays,
                                        retentionCount =
                                            state.settings.autoBackupRetentionCount,
                                    )
                                },
                                onIntervalChanged = { intervalDays ->
                                    viewModel.updateAutoBackupSettings(
                                        enabled = state.settings.autoBackupEnabled,
                                        directoryUri =
                                            state.settings.autoBackupDirectoryUri,
                                        intervalDays = intervalDays,
                                        retentionCount =
                                            state.settings.autoBackupRetentionCount,
                                    )
                                },
                                onRetentionChanged = { retentionCount ->
                                    viewModel.updateAutoBackupSettings(
                                        enabled = state.settings.autoBackupEnabled,
                                        directoryUri =
                                            state.settings.autoBackupDirectoryUri,
                                        intervalDays =
                                            state.settings.autoBackupIntervalDays,
                                        retentionCount = retentionCount,
                                    )
                                },
                                onRunNow = viewModel::runAutoBackupNow,
                            )

                            ProfileRoute.ABOUT -> AboutPrivacyScreen(
                                onBack = ::closeProfileSubpage,
                            )

                            ProfileRoute.PROJECT_ABOUT -> ProjectAboutScreen(
                                onBack = ::closeProfileSubpage,
                                onOpenSourceLicenses = {
                                    openProfileRoute(
                                        ProfileRoute.OPEN_SOURCE,
                                        parent = ProfileRoute.PROJECT_ABOUT,
                                    )
                                },
                            )

                            ProfileRoute.OPEN_SOURCE -> OpenSourceLicensesScreen(
                                miuixEnabled =
                                    state.settings.miuixExperimentalEnabled,
                                onBack = ::closeProfileSubpage,
                                onOpenEntry = { entryId ->
                                    selectedOpenSourceId = entryId
                                    openProfileRoute(
                                        ProfileRoute.OPEN_SOURCE_DETAIL,
                                        parent = ProfileRoute.OPEN_SOURCE,
                                    )
                                },
                            )

                            ProfileRoute.OPEN_SOURCE_DETAIL -> {
                                val entry = OpenSourceCatalog.entry(selectedOpenSourceId)
                                if (entry == null) {
                                    LaunchedEffect(Unit) {
                                        closeProfileSubpage()
                                    }
                                } else {
                                    OpenSourceLicenseDetailScreen(
                                        entry = entry,
                                        miuixEnabled =
                                            state.settings.miuixExperimentalEnabled,
                                        onBack = ::closeProfileSubpage,
                                    )
                                }
                            }
                        }
                    }
                    }
                }
            }

                if (!showingProfileSubpage && !showingStatisticsSubpage) {
                if (selectedTab != MainTab.RECORD) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(104.dp)
                            .background(
                                Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0f to Color.Transparent,
                                        0.62f to SystemBackground.copy(alpha = 0.88f),
                                        1f to SystemBackground,
                                    ),
                                ),
                            ),
                    )
                }
                // 底栏是真正的悬浮层：页面铺满整屏并继续绘制到胶囊后面，
                // 只有小巧居中胶囊本身遮挡内容，其余区域透明且不拦截触摸。
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth(),
                ) {
                    LedgerBottomBar(
                        selectedTab = selectedTab,
                        onTabSelected = { tab ->
                            selectedTabName = tab.name
                            if (tab == MainTab.PROFILE) {
                                resetProfileRoute()
                            }
                            if (tab == MainTab.STATISTICS) {
                                statisticsRouteName = StatisticsRoute.HOME.name
                            }
                        },
                    )
                }
                }
            }
        }
        }

        IosSnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(
                    start = 12.dp,
                    end = 12.dp,
                    bottom = snackbarBottomPadding,
                ),
        )

        if (appLockVisible) {
            AppLockScreen(
                method = appLockConfig.method,
                errorMessage = lockError,
                biometricEnabled = appLockConfig.biometricEnabled &&
                    BiometricUnlock.isAvailable(context),
                onSubmitPin = { pin ->
                    scope.launch {
                        if (viewModel.verifyAppLockPin(pin)) {
                            sessionUnlocked = true
                            lockError = null
                        } else {
                            lockError = viewModel.appLockFailureMessage("PIN")
                        }
                    }
                },
                onSubmitPattern = { pattern ->
                    scope.launch {
                        if (viewModel.verifyAppLockPattern(pattern)) {
                            sessionUnlocked = true
                            lockError = null
                        } else {
                            lockError = viewModel.appLockFailureMessage("图案")
                        }
                    }
                },
                onUseBiometric = ::launchBiometricUnlock,
                modifier = Modifier.fillMaxSize(),
                recoveryAvailable = appLockConfig.hasRecoveryCode,
                onVerifyRecoveryCode = viewModel::verifyAppLockRecoveryCode,
                onResetPinWithRecovery =
                    viewModel::resetAppLockPinWithRecovery,
                onRecovered = { newRecoveryCode ->
                    pendingRecoveryCode = newRecoveryCode
                    sessionUnlocked = true
                    lockError = null
                },
            )
        }

        pendingRecoveryCode?.let { code ->
            RecoveryCodeDialog(
                code = code,
                onDismiss = { pendingRecoveryCode = null },
            )
        }
    }

    val sheetState = state
    activeDaySheet?.let { target ->
        if (sheetState == null || !sheetState.settings.onboardingComplete) return@let
        val date = target.date
        val future = date.isAfter(sheetState.today)
        val workdayOverrides = sheetState.overridesByDate.mapValues { (day, marking) ->
            when {
                marking.type.forcesWorkday -> true
                marking.isDayOff -> false
                else -> day.dayOfWeek in sheetState.settings.workdays
            }
        }
        val plannedSlot = sheetState.plannedSlot(date)
        val plannedTemplate = (plannedSlot as? com.workledger.app.domain.RotationSlot.Shift)
            ?.let { slot -> sheetState.templateById(slot.templateId) }
        val dayCycle = sheetState.settings.payCycleContaining(date)
        val dayCycleRecords = archiveRecords.filter { dayCycle.contains(it.date) }
        when (target) {
            is DaySheetTarget.Future -> FutureDaySheet(
                date = date,
                slot = plannedSlot,
                template = plannedTemplate,
                dayContext = sheetState.dayContext(date),
                notice = sheetState.calendarNotice(date),
                onDismiss = ::dismissDaySheet,
            )

            is DaySheetTarget.Detail -> DayDetailSheet(
                date = date,
                record = target.record,
                settings = sheetState.settings,
                holidayPayMultiplierBp = sheetState.holidayPayMultiplier(date),
                scheduledWorkdayOverrides = workdayOverrides,
                isToday = date == sheetState.today,
                allowEdit = !future,
                cycleRecords = dayCycleRecords,
                today = sheetState.today,
                holidayPayMultipliers = sheetState.holidayPayMultipliers,
                onSelectDate = { nextDate ->
                    if (!nextDate.isAfter(sheetState.today)) {
                        viewModel.selectDate(nextDate)
                        openDaySheet(
                            resolveDaySheetTarget(
                                date = nextDate,
                                today = sheetState.today,
                                record = archiveRecords.firstOrNull { it.date == nextDate }
                                    ?: sheetState.recordsByDate[nextDate],
                            ),
                        )
                    }
                },
                onDismiss = ::dismissDaySheet,
                onEdit = { openDaySheet(target.beginEditing()) },
            )

            is DaySheetTarget.Edit -> DayEditorSheet(
                date = date,
                existing = target.record,
                copyCandidate = sheetState.copyCandidate,
                settings = sheetState.settings,
                templates = sheetState.shiftTemplates,
                recordTemplates = sheetState.settings.recordTemplates,
                plannedSlot = plannedSlot,
                holidayPayMultiplierBp = sheetState.holidayPayMultiplier(date),
                scheduledWorkdayOverrides = workdayOverrides,
                isToday = date == sheetState.today,
                quickPrefillSource = null,
                isSaving = DaySaveKey(sheetState.activeProfileId, date) in
                    pendingDaySaves,
                cycleRecords = dayCycleRecords,
                today = sheetState.today,
                holidayPayMultipliers = sheetState.holidayPayMultipliers,
                onSelectDate = { nextDate ->
                    if (!nextDate.isAfter(sheetState.today)) {
                        viewModel.selectDate(nextDate)
                        val nextRecord = archiveRecords.firstOrNull { it.date == nextDate }
                            ?: sheetState.recordsByDate[nextDate]
                        openDaySheet(
                            if (nextRecord != null) {
                                DaySheetTarget.Edit(nextDate, nextRecord)
                            } else {
                                DaySheetTarget.New(nextDate)
                            },
                        )
                    }
                },
                onDismiss = ::dismissDaySheet,
                onSave = { draft -> viewModel.saveDay(draft) },
                onSaveRecordTemplate = viewModel::saveRecordTemplate,
                onDelete = viewModel::deleteDay,
            )

            is DaySheetTarget.New -> DayEditorSheet(
                date = date,
                existing = null,
                copyCandidate = sheetState.copyCandidate,
                settings = sheetState.settings,
                templates = sheetState.shiftTemplates,
                recordTemplates = sheetState.settings.recordTemplates,
                plannedSlot = plannedSlot,
                holidayPayMultiplierBp = sheetState.holidayPayMultiplier(date),
                scheduledWorkdayOverrides = workdayOverrides,
                isToday = date == sheetState.today,
                quickPrefillSource = if (quickPrefillDate == date.toString()) {
                    latestQuickRecordSource(
                        listOfNotNull(sheetState.copyCandidate),
                        sheetState.today,
                    )
                } else {
                    null
                },
                suggestion = daySuggestion.takeIf {
                    date == sheetState.today &&
                        quickPrefillDate != date.toString()
                },
                isSaving = DaySaveKey(sheetState.activeProfileId, date) in
                    pendingDaySaves,
                cycleRecords = dayCycleRecords,
                today = sheetState.today,
                holidayPayMultipliers = sheetState.holidayPayMultipliers,
                onSelectDate = { nextDate ->
                    if (!nextDate.isAfter(sheetState.today)) {
                        viewModel.selectDate(nextDate)
                        val nextRecord = archiveRecords.firstOrNull { it.date == nextDate }
                            ?: sheetState.recordsByDate[nextDate]
                        openDaySheet(
                            if (nextRecord != null) {
                                DaySheetTarget.Edit(nextDate, nextRecord)
                            } else {
                                DaySheetTarget.New(nextDate)
                            },
                        )
                    }
                },
                onDismiss = ::dismissDaySheet,
                onSave = { draft -> viewModel.saveDay(draft) },
                onSaveRecordTemplate = viewModel::saveRecordTemplate,
                onDelete = viewModel::deleteDay,
            )
        }
    }

    if (showPendingItemsSheet) {
        PendingItemsSheet(
            items = if (
                selectedTab == MainTab.STATISTICS &&
                statisticsRoute == StatisticsRoute.CLOSE_OUT
            ) {
                closeoutScreenState?.pendingItems.orEmpty()
            } else {
                state?.pendingItems.orEmpty()
            },
            onDismiss = { showPendingItemsSheet = false },
            onAction = ::handlePendingItem,
            onResolve = ::resolvePendingItem,
            onConfirmNoAttendance = { dates ->
                showPendingItemsSheet = false
                viewModel.confirmNoAttendance(dates)
            },
        )
    }

    csvImportPreview?.let { preview ->
        ImportCsvSheet(
            preview = preview,
            onDismiss = { csvImportPreview = null },
            onConfirm = { overwriteDates ->
                csvImportPreview = null
                viewModel.importCsv(preview, overwriteDates)
            },
        )
    }

    backupImportPreview?.let { preview ->
        ImportBackupSheet(
            preview = preview,
            miuixEnabled = state?.settings?.miuixExperimentalEnabled == true,
            onDismiss = { backupImportPreview = null },
            onConfirm = {
                backupImportPreview = null
                viewModel.restoreBackup(preview)
            },
        )
    }

    profileArchiveImportPreview?.let { preview ->
        ProfileArchiveImportSheet(
            preview = preview,
            miuixEnabled = state?.settings?.miuixExperimentalEnabled == true,
            onDismiss = { profileArchiveImportPreview = null },
            onConfirm = { mode ->
                profileArchiveImportPreview = null
                viewModel.importProfileArchive(preview, mode)
            },
        )
    }

    if (showEncryptedExportDialog) {
        BackupPasswordDialog(
            title = "加密备份",
                    message = "备份内容会用 AES-GCM 加密，恢复时需要同一密码，遗失无法找回",
            confirmLabel = "加密并导出",
            requireConfirmation = true,
            miuixEnabled = state?.settings?.miuixExperimentalEnabled == true,
            onDismiss = { showEncryptedExportDialog = false },
            onConfirm = { password ->
                showEncryptedExportDialog = false
                viewModel.prepareEncryptedBackupExport(password)
            },
        )
    }

    pendingEncryptedImport?.let { file ->
        BackupPasswordDialog(
            title = "解密备份",
            message = "这是加密备份“${file.name}”，请输入导出时设置的密码",
            confirmLabel = "解密并检查",
            requireConfirmation = false,
            miuixEnabled = state?.settings?.miuixExperimentalEnabled == true,
            onDismiss = { pendingEncryptedImport = null },
            onConfirm = { password ->
                val source = file
                pendingEncryptedImport = null
                viewModel.previewEncryptedBackupImport(
                    sourceName = source.name,
                    containerText = source.text,
                    password = password,
                )
            },
        )
    }
    }
}

/**
 * 数据体检会扫描全部工作档案，只在进入页面时订阅。
 * 常驻收集会让每次保存记录都触发一次全库分析，拖慢日期编辑。
 */
@Composable
private fun DataHealthRoute(
    viewModel: WorkLedgerViewModel,
    onBack: () -> Unit,
    onExportDiagnostic: () -> Unit,
) {
    val report by viewModel.dataHealthReport.collectAsStateWithLifecycle()
    DataHealthScreen(
        report = report,
        onBack = onBack,
        onExportDiagnostic = onExportDiagnostic,
    )
}

private data class CsvFile(
    val name: String,
    val text: String,
)

private data class EncryptedBackupFile(
    val name: String,
    val text: String,
)

private fun writeText(
    resolver: ContentResolver,
    uri: Uri,
    content: String,
) {
    val stream = resolver.openOutputStream(uri, "wt") ?: throw IOException("No output stream")
    stream.bufferedWriter(Charsets.UTF_8).use { writer ->
        writer.write(content)
    }
}

private fun writeBytes(
    resolver: ContentResolver,
    uri: Uri,
    content: ByteArray,
) {
    val stream = resolver.openOutputStream(uri, "wt") ?: throw IOException("No output stream")
    stream.use { output ->
        output.write(content)
    }
}

private fun readText(
    resolver: ContentResolver,
    uri: Uri,
    maxChars: Int,
): String {
    val stream = resolver.openInputStream(uri) ?: throw IOException("No input stream")
    return stream.bufferedReader(Charsets.UTF_8).use { reader ->
        val result = StringBuilder()
        val buffer = CharArray(8 * 1024)
        while (true) {
            val read = reader.read(buffer)
            if (read < 0) break
            if (result.length + read > maxChars) {
                throw TextTooLargeException()
            }
            result.append(buffer, 0, read)
        }
        result.toString()
    }
}

private fun queryDisplayName(
    context: Context,
    uri: Uri,
    fallback: String,
): String {
    if (uri.scheme == ContentResolver.SCHEME_CONTENT) {
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) {
                    cursor.getString(index)
                        ?.takeIf(String::isNotBlank)
                        ?.let { return it }
                }
            }
        }
    }
    return uri.lastPathSegment
        ?.substringAfterLast('/')
        ?.takeIf(String::isNotBlank)
        ?: fallback
}

@Composable
private fun LoadingScreen() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(color = IosBlue)
    }
}
