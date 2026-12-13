package com.jian.nemo

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.jian.nemo.core.ui.component.common.NemoSnackbar
import com.jian.nemo.core.ui.component.common.NemoSnackbarType
import com.jian.nemo.core.ui.component.common.TopProgressiveBlurLayer
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import com.jian.nemo.core.designsystem.theme.NemoSurfaceBackground
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.jian.nemo.navigation.rememberNemoAppState
import com.jian.nemo.core.ui.component.NemoBottomBar
import com.jian.nemo.core.data.util.DatabaseInitializer
import com.jian.nemo.core.designsystem.theme.NemoTheme
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jian.nemo.core.domain.repository.SettingIconStyle
import com.jian.nemo.core.ui.compositionlocal.LocalSettingIconStyle
import com.jian.nemo.navigation.NemoNavHost
import dagger.hilt.android.AndroidEntryPoint
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import kotlinx.coroutines.Dispatchers
import androidx.hilt.navigation.compose.hiltViewModel
import com.jian.nemo.core.ui.component.update.UpdateDialog
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.jian.nemo.core.ui.component.dialog.ForcedNotificationPopup
import com.jian.nemo.core.ui.component.dialog.GoogleTtsInstallDialog
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import com.jian.nemo.core.ui.animation.LocalDecorativeAnimationsPaused
import com.jian.nemo.core.ui.animation.ThemeRevealContainer
import com.jian.nemo.glass.core.GlassAppearance
import com.jian.nemo.glass.core.GlassDimensions
import com.jian.nemo.glass.core.NemoGlassShapes
import com.jian.nemo.glass.core.NemoGlassSpacing
import com.jian.nemo.glass.core.LocalGlassAppearance
import com.jian.nemo.glass.core.LocalGlassColors
import com.jian.nemo.glass.core.LocalGlassDimensions
import com.jian.nemo.glass.core.LocalNemoGlassLetterSpacing
import com.jian.nemo.glass.core.LocalNemoGlassShapes
import com.jian.nemo.glass.core.LocalNemoGlassSpacing
import com.jian.nemo.glass.core.LocalNemoGlassTextStyles
import com.jian.nemo.glass.core.ProvideNemoGlassDisplayCutoutFix
import com.jian.nemo.glass.core.defaultGlassColors
import com.jian.nemo.glass.core.nemoGlassTypography
import com.jian.nemo.glass.core.rememberNemoGlassTextStyles
import com.jian.nemo.glass.engine.LocalBlurBackdrop
import com.jian.nemo.glass.engine.LocalGlassBackdrop
import com.jian.nemo.glass.engine.render.backdrops.conditionalLayerBackdrop
import com.jian.nemo.glass.engine.render.backdrops.rememberLayerBackdrop
import androidx.compose.ui.unit.TextUnit
import kotlin.time.Duration.Companion.minutes

/**
 * Nemo 2.0 应用程序入口
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var databaseInitializer: DatabaseInitializer

    @Inject
    lateinit var cloudBackupManager: com.jian.nemo.core.data.manager.CloudBackupManager

    private val mainViewModel: MainViewModel by viewModels()

    override fun onStart() {
        super.onStart()
    }

    override fun onStop() {
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        if (!isTaskRoot && intent?.hasCategory(Intent.CATEGORY_LAUNCHER) == true && intent?.action == Intent.ACTION_MAIN) {
            super.onCreate(savedInstanceState)
            finish()
            return
        }
        val splashScreen = installSplashScreen()
        splashScreen.setKeepOnScreenCondition {
            !mainViewModel.isSessionResolved.value
        }
        super.onCreate(savedInstanceState)

        // 监听并预加载用户头像至本地镜像与 Coil 内存缓存
        lifecycleScope.launch {
            var lastObservedAvatarUrl: String? = null
            mainViewModel.uiState.collect { state ->
                val avatarUrl = state.currentUser?.avatarUrl
                if (avatarUrl == lastObservedAvatarUrl) return@collect
                lastObservedAvatarUrl = avatarUrl

                if (!avatarUrl.isNullOrEmpty() && !com.jian.nemo.core.ui.util.PresetAvatars.isPreset(avatarUrl)) {
                    val imageLoader = coil.Coil.imageLoader(this@MainActivity)
                    if (com.jian.nemo.core.ui.util.AvatarCache.isRemoteUrl(avatarUrl)) {
                        val normalizedUrl = com.jian.nemo.core.ui.util.AvatarCache.normalizeAvatarUrl(avatarUrl) ?: avatarUrl
                        val localMirror = com.jian.nemo.core.ui.util.AvatarCache.peekLocalMirror(this@MainActivity, normalizedUrl)
                        if (localMirror != null) {
                            val cacheKey = "avatar_mirror_${localMirror.name}_${localMirror.lastModified()}"
                            val request = coil.request.ImageRequest.Builder(this@MainActivity)
                                .data(localMirror)
                                .memoryCacheKey(cacheKey)
                                .diskCachePolicy(coil.request.CachePolicy.DISABLED)
                                .memoryCachePolicy(coil.request.CachePolicy.ENABLED)
                                .build()
                            imageLoader.enqueue(request)
                        } else {
                            com.jian.nemo.core.ui.util.AvatarCache.preloadRemoteAvatar(this@MainActivity, normalizedUrl)
                        }
                    } else {
                        val request = coil.request.ImageRequest.Builder(this@MainActivity)
                            .data(avatarUrl)
                            .memoryCachePolicy(coil.request.CachePolicy.ENABLED)
                            .diskCachePolicy(coil.request.CachePolicy.ENABLED)
                            .build()
                        imageLoader.enqueue(request)
                    }
                }
            }
        }



        // 启动时在后台初始化数据库
        lifecycleScope.launch(Dispatchers.IO) {
            databaseInitializer.initialize()
        }

        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        // 启动时请求通知权限 (Android 13+)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            val permissionLauncher = registerForActivityResult(
                androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
            ) { _ ->
                // 可选的初始化逻辑
            }
            permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            // 1. 响应式的时间流：每分钟更新一次当前时间，用于驱动自动主题切换
            val currentTime by produceState(initialValue = java.time.LocalTime.now()) {
                while (true) {
                    kotlinx.coroutines.delay(1.minutes) // 每分钟检查一次，权衡实时性与功耗
                    value = java.time.LocalTime.now()
                }
            }

            // 2. 从 MainViewModel 获取生命周期感知的统一主题状态
            val themeState by mainViewModel.themeState.collectAsStateWithLifecycle()

            val isSystemDark = isSystemInDarkTheme()

            // 3. 核心主题判定逻辑
            val isDarkTheme = remember(themeState, isSystemDark, currentTime) {
                val darkMode = themeState.isDarkMode
                val strategy = themeState.strategy
                val startTime = themeState.startTime
                val endTime = themeState.endTime
                when {
                    // 手动强制模式优先
                    darkMode != null -> darkMode
                    // 自动切换：跟随系统
                    strategy == "system" -> isSystemDark
                    // 自动切换：定时深色模式
                    else -> {
                        try {
                            val start = java.time.LocalTime.parse(startTime)
                            val end = java.time.LocalTime.parse(endTime)
                            
                            val isScheduledDark = if (start.isBefore(end)) {
                                // 场景 A: 08:00 - 18:00 (不跨午夜)
                                (currentTime.isAfter(start) || currentTime.equals(start)) && currentTime.isBefore(end)
                            } else {
                                // 场景 B: 22:00 - 07:00 (跨午夜)
                                // 如果当前时间不在 [结束时间, 开始时间) 之间，则认为是夜间
                                !( (currentTime.isAfter(end) || currentTime.equals(end)) && currentTime.isBefore(start) )
                            }
                            Log.d("ThemeCheck", "ScheduledDark: $isScheduledDark")
                            isScheduledDark
                        } catch (e: Exception) {
                            Log.e("ThemeCheck", "Parse failed: $startTime/$endTime", e)
                            isSystemDark
                        }
                    }
                }
            }

            ThemeRevealContainer(isDarkTheme = isDarkTheme) {
                NemoTheme(
                    darkTheme = isDarkTheme,
                    themeColor = themeState.themeColor?.let { Color(it.toULong()) }
                ) {
                    ProvideNemoGlassDisplayCutoutFix()
                    val glassAccent = MaterialTheme.colorScheme.primary
                    val glassColors = remember(isDarkTheme, glassAccent) {
                        defaultGlassColors(isDark = isDarkTheme, accent = glassAccent)
                    }
                    val glassAppearance = remember {
                        GlassAppearance(
                            reduceTransparency = Build.VERSION.SDK_INT < Build.VERSION_CODES.S
                        )
                    }
                    val glassDimensions = remember { GlassDimensions() }
                    val glassShapes = remember { NemoGlassShapes() }
                    val glassSpacing = remember { NemoGlassSpacing() }
                    val glassTypography = remember { nemoGlassTypography() }
                    val glassTextStyles = rememberNemoGlassTextStyles(
                        dynamicTypeSize = null,
                        typography = glassTypography,
                        letterSpacing = TextUnit.Unspecified
                    )
                    CompositionLocalProvider(
                        LocalSettingIconStyle provides themeState.settingIconStyle,
                        LocalGlassColors provides glassColors,
                        LocalGlassAppearance provides glassAppearance,
                        LocalGlassDimensions provides glassDimensions,
                        LocalNemoGlassShapes provides glassShapes,
                        LocalNemoGlassSpacing provides glassSpacing,
                        LocalNemoGlassTextStyles provides glassTextStyles,
                        LocalNemoGlassLetterSpacing provides TextUnit.Unspecified
                    ) {
                        NemoApp(viewModel = mainViewModel)
                    }
                }
            }
        }
    }
}

@Composable
fun NemoApp(
    viewModel: MainViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current

    var snackbarVisible by remember { mutableStateOf(false) }
    var snackbarMessage by remember { mutableStateOf("") }
    var snackbarType by remember { mutableStateOf(NemoSnackbarType.INFO) }

    val appState = rememberNemoAppState()
    val currentRoute = appState.currentRoute
    val isSplashScreen = appState.isSplashScreen
    val useEdgeToEdge = appState.useEdgeToEdge
    val showBottomBar = appState.shouldShowBottomBar

    // 根据当前路由和主题标准化系统栏配置
    SetupSystemBars(isSplashScreen = isSplashScreen)

    val glassBackdrop = rememberLayerBackdrop()
    val isBottomBarInteracting = remember { mutableStateOf(false) }
    var keepBackdropActive by remember { mutableStateOf(showBottomBar) }
    var topBlurReady by remember { mutableStateOf(showBottomBar) }
    LaunchedEffect(showBottomBar) {
        if (showBottomBar) {
            keepBackdropActive = true
            if (!topBlurReady) {
                kotlinx.coroutines.delay(260L)
                topBlurReady = true
            }
        } else {
            topBlurReady = false
            if (keepBackdropActive) {
                kotlinx.coroutines.delay(300L)
                keepBackdropActive = false
            }
        }
    }
    var backdropScrollTick by remember { mutableIntStateOf(0) }
    val backdropScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (keepBackdropActive && consumed != Offset.Zero) {
                    backdropScrollTick++
                }
                return Offset.Zero
            }
        }
    }

    CompositionLocalProvider(
        LocalGlassBackdrop provides glassBackdrop,
        LocalBlurBackdrop provides glassBackdrop
    ) {
    Scaffold(
        bottomBar = {
            NemoBottomBar(
                currentRoute = currentRoute,
                onNavigate = appState::navigateToTopLevelDestination,
                visible = showBottomBar,
                glassBackdrop = glassBackdrop,
                enableBackdrop = true,
                onInteractionChanged = { isBottomBarInteracting.value = it },
                user = uiState.currentUser
            )
        },
        contentWindowInsets = WindowInsets(0.dp)
    ) { _ ->
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color.Transparent
        ) {
            val statusBarHeight = with(LocalDensity.current) {
                WindowInsets.statusBars.getTop(this).toDp()
            }
            @SuppressLint("RestrictedApi")
            val backdropCaptureModifier = Modifier
                .nestedScroll(backdropScrollConnection)
                .drawBehind {
                    if (keepBackdropActive) {
                        backdropScrollTick
                    }
                }
                .conditionalLayerBackdrop(
                    backdrop = glassBackdrop,
                    captureEnabled = keepBackdropActive,
                    reuseContent = true
                )
            Box(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(backdropCaptureModifier)
                ) {
                    CompositionLocalProvider(
                        LocalDecorativeAnimationsPaused provides isBottomBarInteracting
                    ) {
                        NemoNavHost(
                            navController = appState.navController,
                            shouldRequireInitialSync = viewModel::shouldRequireInitialSync,
                            onCheckUpdate = {
                                viewModel.checkUpdate(BuildConfig.VERSION_CODE, isManual = true)
                            }
                        )
                    }
                }

                if (showBottomBar) {
                    TopProgressiveBlurLayer(
                        glassBackdrop = if (topBlurReady) glassBackdrop else null,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .height(statusBarHeight + 18.dp),
                    )
                }

                NemoSnackbar(
                    visible = snackbarVisible,
                    message = snackbarMessage,
                    type = snackbarType,
                    autoDismissMs = 2500L,
                    onDismiss = { snackbarVisible = false },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = statusBarHeight + 8.dp)
                )
            }
        }
    }
    }

    // 监听应用更新检查事件
    LaunchedEffect(viewModel) {
        viewModel.updateCheckEvents.collect { event ->
            when (event) {
                is UpdateCheckEvent.NoUpdateAvailable -> {
                    snackbarMessage = context.getString(R.string.app_toast_latest_version)
                    snackbarType = NemoSnackbarType.SUCCESS
                    snackbarVisible = true
                }
                is UpdateCheckEvent.Error -> {
                    snackbarMessage = event.message
                    snackbarType = NemoSnackbarType.ERROR
                    snackbarVisible = true
                }
            }
        }
    }



    // 集成应用更新弹窗
    val config = uiState.updateConfig
    // 识别当前是否处于“过渡/登录”等关键路径页面
    val isTransientScreen = appState.isTransientScreen
    
    // 显示逻辑：强制更新无视页面，建议更新则避开登录/启动等关键页面以防中断用户心流
    if (config != null && (config.isForce || !isTransientScreen)) {
        UpdateDialog(
            config = config,
            downloadProgress = uiState.downloadProgress,
            isDownloading = uiState.isDownloading,
            isDownloaded = uiState.isDownloaded,
            onUpdateClick = { viewModel.startDownload(context) },
            onInstallClick = { viewModel.installApk(context) },
            onExitClick = { }, // 退出功能已禁用
            onDismissRequest = {
                viewModel.dismissUpdate()
            }
        )
    }

    // Google TTS 安装提示
    if (uiState.showGoogleTtsDialog) {
        GoogleTtsInstallDialog(
            isDownloading = uiState.isDownloadingGoogleTts,
            downloadProgress = uiState.googleTtsDownloadProgress,
            onInstallClick = {
                viewModel.downloadGoogleTts(context)
            },
            onDismissClick = {
                viewModel.dismissGoogleTtsDialog()
            }
        )
    }

    // 全局强制公告弹窗（无更新弹窗且非启动/登录过渡页时展示）
    if (config == null && !isTransientScreen) {
        ForcedNotificationPopup(
            notification = uiState.activeNotification,
            onDismiss = { viewModel.dismissNotification(it) },
            canDismissByBackdrop = false
        )
    }
}



/**
 * 配置系统栏以实现沉浸式显示
 * - 设置状态栏和导航栏背景透明
 * - 根据主题和路由动态调整图标对比度
 * - 允许内容延伸至系统栏后方
 *
 */
@Composable
fun SetupSystemBars(isSplashScreen: Boolean = false) {
    val view = LocalView.current
    val window = (view.context as? android.app.Activity)?.window
    val activity = view.context as? ComponentActivity

    // 获取特定主题颜色用于亮度计算
    val surfaceColor = MaterialTheme.colorScheme.surface
    val backgroundColor = MaterialTheme.colorScheme.background

    // 启动页特殊处理：品牌背景使用浅色图标
    val useDarkIcons = if (isSplashScreen) {
        false // 启动页：浅色图标
    } else {
        // 标准页面：图标根据背景亮度进行对比
        val isDarkTheme = surfaceColor.luminance() < 0.5
        !isDarkTheme // 深色背景 -> 浅色图标；浅色背景 -> 深色图标
    }

    val isDark = backgroundColor.luminance() < 0.5f

    DisposableEffect(activity, window, useDarkIcons, isDark) {
        activity?.let {
            val statusBarStyle = if (useDarkIcons) {
                SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
            } else {
                SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            }
            val navigationBarStyle = if (useDarkIcons) {
                SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
            } else {
                SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            }
            it.enableEdgeToEdge(
                statusBarStyle = statusBarStyle,
                navigationBarStyle = navigationBarStyle
            )
        }

        window?.let {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                it.isNavigationBarContrastEnforced = false
            }
            val windowBg = if (isDark) android.graphics.Color.BLACK else NemoSurfaceBackground.toArgb()
            it.decorView.setBackgroundColor(windowBg)
        }

        onDispose {}
    }
}
