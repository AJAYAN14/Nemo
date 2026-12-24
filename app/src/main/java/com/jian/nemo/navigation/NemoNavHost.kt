package com.jian.nemo.navigation

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.runtime.CompositionLocalProvider
import com.jian.nemo.core.ui.animation.LocalSharedTransitionScope
import com.jian.nemo.core.ui.animation.LocalNavAnimatedVisibilityScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.ui.res.stringResource
import com.jian.nemo.R
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.lifecycle.Lifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.hilt.navigation.compose.hiltViewModel
import com.jian.nemo.core.ui.navigation.NavDestination
import com.jian.nemo.core.ui.component.splash.SplashScreen
import com.jian.nemo.feature.user.AuthViewModel
import com.jian.nemo.core.ui.animation.NemoNavigationAnimations
import com.jian.nemo.core.ui.animation.SubScreenContainer
import com.jian.nemo.feature.learning.presentation.home.HomeScreen
import com.jian.nemo.feature.ai.presentation.AIWorkshopScreen
import com.jian.nemo.feature.ai.presentation.AIReadingScreen
import com.jian.nemo.feature.ai.presentation.AIHistoryScreen
import com.jian.nemo.feature.ai.presentation.AIReadingHistoryScreen
import com.jian.nemo.feature.ai.presentation.AIReadingViewModel
import com.jian.nemo.feature.test.presentation.ability.AbilityWorkshopScreen


import com.jian.nemo.feature.settings.SettingsScreen
import com.jian.nemo.feature.settings.SettingsViewModel
import com.jian.nemo.feature.settings.TtsSettingsScreen
import com.jian.nemo.feature.settings.ThemeSettingsScreen
import com.jian.nemo.feature.settings.LearningDisplaySettingsScreen
import com.jian.nemo.feature.settings.AdvancedLearningSettingsScreen
import com.jian.nemo.feature.settings.AISettingsScreen
import com.jian.nemo.feature.settings.LiquidGlassLabScreen
import com.jian.nemo.feature.settings.CornerLabScreen
import com.jian.nemo.feature.settings.StorageManagementScreen
import com.jian.nemo.feature.settings.AboutScreen

import com.jian.nemo.feature.learning.presentation.LearningScreen
import com.jian.nemo.core.domain.model.LearningMode
import com.jian.nemo.feature.library.presentation.kana.KanaChartScreen
import com.jian.nemo.feature.collection.navigation.favoritesScreen
import com.jian.nemo.feature.collection.navigation.mistakesScreen
import com.jian.nemo.feature.collection.navigation.wrongWordsScreen
import com.jian.nemo.feature.collection.navigation.wrongGrammarsScreen
import com.jian.nemo.feature.collection.navigation.WRONG_WORDS_ROUTE
import com.jian.nemo.feature.collection.navigation.WRONG_GRAMMARS_ROUTE
import com.jian.nemo.feature.collection.navigation.favoriteWordsScreen
import com.jian.nemo.feature.collection.navigation.favoriteGrammarsScreen
import com.jian.nemo.feature.collection.navigation.favoriteQuestionsScreen
import com.jian.nemo.feature.collection.navigation.FAVORITE_WORDS_ROUTE
import com.jian.nemo.feature.collection.navigation.FAVORITE_QUESTIONS_ROUTE
import com.jian.nemo.feature.statistics.navigation.statisticsScreen
import com.jian.nemo.feature.statistics.navigation.historicalStatisticsScreen
import com.jian.nemo.feature.statistics.navigation.leechManagementScreen
import com.jian.nemo.feature.statistics.navigation.forgettingCurveScreen
import com.jian.nemo.feature.test.navigation.testScreen
import com.jian.nemo.feature.test.navigation.navigateToTest
import com.jian.nemo.feature.test.navigation.navigateToTypingTest
import com.jian.nemo.feature.test.navigation.navigateToTestSettings
import com.jian.nemo.feature.user.AccountManagementModalDialog
import com.jian.nemo.feature.user.AccountManagementScreen
import com.jian.nemo.feature.user.navigation.userGraph
import com.jian.nemo.feature.user.navigation.ROUTE_INITIAL_SYNC
import com.jian.nemo.feature.user.navigation.ROUTE_LOGIN
import com.jian.nemo.feature.user.navigation.ROUTE_PROFILE_SETUP

// 为底部导航优化的交叉淡入淡出动画
object BottomNavTransition {
    private const val TRANSITION_DURATION = 300

    fun enterTransition(): EnterTransition {
        return fadeIn(
            animationSpec = tween(
                durationMillis = TRANSITION_DURATION,
                easing = LinearOutSlowInEasing
            )
        )
    }

    fun exitTransition(): ExitTransition {
        return fadeOut(
            animationSpec = tween(
                durationMillis = TRANSITION_DURATION,
                easing = FastOutLinearInEasing
            )
        )
    }
}

// 基于 Tab 顺序的左右滑动动画
object HorizontalNavTransition {
    private const val ANIMATION_DURATION = 300

    // 获取路由对应的 Tab 索引，用于判断滑动方向
    private fun getTabIndex(route: String?): Int {
        return when (route) {
            NavDestination.LEARNING -> 0
            NavDestination.PROGRESS -> 1
            NavDestination.TEST -> 2
            NavDestination.SETTINGS -> 3
            else -> -1
        }
    }

    fun enterTransition(initialRoute: String?, targetRoute: String?): EnterTransition? {
        val fromIndex = getTabIndex(initialRoute)
        val toIndex = getTabIndex(targetRoute)

        // 只有两个页面都是主 Tab 时才使用左右滑动
        if (fromIndex != -1 && toIndex != -1) {
            return if (toIndex > fromIndex) {
                // 目标在右边 -> 向左滑动（新页面从右侧进入）
                slideInHorizontally(
                    initialOffsetX = { it },
                    animationSpec = tween(ANIMATION_DURATION, easing = FastOutSlowInEasing)
                )
            } else {
                // 目标在左边 -> 向右滑动（新页面从左侧进入）
                slideInHorizontally(
                    initialOffsetX = { -it },
                    animationSpec = tween(ANIMATION_DURATION, easing = FastOutSlowInEasing)
                )
            }
        }
        return null // 对于非主 Tab 切换，返回 null 以便使用默认动画
    }

    fun exitTransition(initialRoute: String?, targetRoute: String?): ExitTransition? {
        val fromIndex = getTabIndex(initialRoute)
        val toIndex = getTabIndex(targetRoute)

        if (fromIndex != -1 && toIndex != -1) {
            return if (toIndex > fromIndex) {
                // 目标在右边 -> 向左滑动（旧页面向左侧退出）
                slideOutHorizontally(
                    targetOffsetX = { -it },
                    animationSpec = tween(ANIMATION_DURATION, easing = FastOutSlowInEasing)
                )
            } else {
                // 目标在左边 -> 向右滑动（旧页面向右侧退出）
                slideOutHorizontally(
                    targetOffsetX = { it },
                    animationSpec = tween(ANIMATION_DURATION, easing = FastOutSlowInEasing)
                )
            }
        }
        return null
    }
}

/**
 * Nemo应用导航配置
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun NemoNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
    authViewModel: AuthViewModel = hiltViewModel(),
    shouldRequireInitialSync: suspend () -> Boolean = { false },
    onCheckUpdate: () -> Unit = {}
) {
    val coroutineScope = rememberCoroutineScope()
    val authUiState by authViewModel.uiState.collectAsState()
    val navigateToLoginClearingBackStack: () -> Unit = {
        if (navController.currentBackStackEntry?.destination?.route != ROUTE_LOGIN) {
            navController.navigate(ROUTE_LOGIN) {
                popUpTo(0)
                launchSingleTop = true
            }
        }
    }
    var hasBeenLoggedIn by remember { mutableStateOf(false) }
    LaunchedEffect(authUiState.isLoggedIn) {
        if (authUiState.isLoggedIn) {
            hasBeenLoggedIn = true
        }
    }
    LaunchedEffect(authUiState.isAuthChecked, authUiState.isLoggedIn, authUiState.isLoading) {
        if (hasBeenLoggedIn && authUiState.isAuthChecked && !authUiState.isLoggedIn && !authUiState.isLoading) {
            val currentRoute = navController.currentBackStackEntry?.destination?.route
            val authFlowRoutes = setOf("splash", ROUTE_LOGIN, ROUTE_PROFILE_SETUP, ROUTE_INITIAL_SYNC)
            if (currentRoute !in authFlowRoutes) {
                hasBeenLoggedIn = false
                navigateToLoginClearingBackStack()
            }
        }
    }
    // 主界面路由白名单（使用底部导航栏的页面）
    val mainScreenRoutes = remember {
        setOf(
            NavDestination.LEARNING,
            NavDestination.PROGRESS,
            NavDestination.TEST,
            NavDestination.SETTINGS
        )
    }

    // 采用容器形变（Container Transform）的子界面路由集合（已按规范统一为标准推拉视差转场）
    val containerTransformRoutes = remember {
        emptySet<String>()
    }

    fun isContainerTransformTarget(route: String?): Boolean {
        if (route == null) return false
        val baseRoute = route.substringBefore('?').substringBefore('/')
        return containerTransformRoutes.contains(baseRoute)
    }

    val mainEnterTransition: androidx.compose.animation.AnimatedContentTransitionScope<androidx.navigation.NavBackStackEntry>.() -> androidx.compose.animation.EnterTransition? = {
        val initialRoute = initialState.destination.route
        val targetRoute = targetState.destination.route
        if (initialRoute == "splash") {
            fadeIn(animationSpec = tween(350, easing = FastOutSlowInEasing))
        } else if (isContainerTransformTarget(initialRoute)) {
            fadeIn(animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing))
        } else {
            HorizontalNavTransition.enterTransition(initialRoute, targetRoute) ?:
            if (initialRoute !in mainScreenRoutes) NemoNavigationAnimations.popEnterTransition()
            else BottomNavTransition.enterTransition()
        }
    }

    val mainExitTransition: androidx.compose.animation.AnimatedContentTransitionScope<androidx.navigation.NavBackStackEntry>.() -> androidx.compose.animation.ExitTransition? = {
        val initialRoute = initialState.destination.route
        val targetRoute = targetState.destination.route
        HorizontalNavTransition.exitTransition(initialRoute, targetRoute) ?:
        if (isContainerTransformTarget(targetRoute)) {
            // 当目标页面是容器形变页面时，主界面原地静止，完全交由共享卡片在顶层膨胀展开
            fadeOut(animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing))
        } else if (targetRoute !in mainScreenRoutes) {
            NemoNavigationAnimations.exitTransition()
        } else {
            BottomNavTransition.exitTransition()
        }
    }

    val mainPopEnterTransition: androidx.compose.animation.AnimatedContentTransitionScope<androidx.navigation.NavBackStackEntry>.() -> androidx.compose.animation.EnterTransition? = {
        val initialRoute = initialState.destination.route
        val targetRoute = targetState.destination.route
        if (initialRoute == "splash") {
            fadeIn(animationSpec = tween(350, easing = FastOutSlowInEasing))
        } else if (isContainerTransformTarget(initialRoute)) {
            // 从容器形变页面返回时，主界面原地不动无缝承接卡片原路收缩飞回
            fadeIn(animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing))
        } else {
            HorizontalNavTransition.enterTransition(initialRoute, targetRoute) ?:
            if (initialRoute !in mainScreenRoutes) NemoNavigationAnimations.popEnterTransition()
            else BottomNavTransition.enterTransition()
        }
    }

    val mainPopExitTransition: androidx.compose.animation.AnimatedContentTransitionScope<androidx.navigation.NavBackStackEntry>.() -> androidx.compose.animation.ExitTransition? = {
        val initialRoute = initialState.destination.route
        val targetRoute = targetState.destination.route
        HorizontalNavTransition.exitTransition(initialRoute, targetRoute) ?:
        BottomNavTransition.exitTransition()
    }

    SharedTransitionLayout(modifier = modifier) {
        CompositionLocalProvider(
            LocalSharedTransitionScope provides this
        ) {
            NavHost(
                navController = navController,
                startDestination = "splash",  // 启动时先显示启动屏
                modifier = Modifier.fillMaxSize(),
                // 设置默认动画为二级页面转场动画 (推箱子效果)
                enterTransition = { NemoNavigationAnimations.enterTransition() },
                exitTransition = { NemoNavigationAnimations.exitTransition() },
                popEnterTransition = { NemoNavigationAnimations.popEnterTransition() },
                popExitTransition = { NemoNavigationAnimations.popExitTransition() }
            ) {
        // 启动屏 (使用纯净淡出动画衔接主界面)
        composable(
            route = "splash",
            exitTransition = {
                fadeOut(animationSpec = tween(350, easing = FastOutSlowInEasing))
            }
        ) {

            var hasDispatchedSplash by remember { mutableStateOf(false) }

            SplashScreen(
                isAuthReady = authUiState.isAuthChecked,
                onTimeout = {
                    if (hasDispatchedSplash) return@SplashScreen
                    hasDispatchedSplash = true
                    val isLoggedIn = authUiState.isLoggedIn
                    if (isLoggedIn) {
                        coroutineScope.launch {
                            val targetRoute = if (shouldRequireInitialSync()) {
                                ROUTE_INITIAL_SYNC
                            } else {
                                NavDestination.LEARNING
                            }
                            navController.navigate(targetRoute) {
                                popUpTo("splash") { inclusive = true }
                            }
                        }
                    } else {
                        navController.navigate(ROUTE_LOGIN) {
                            popUpTo("splash") { inclusive = true }
                        }
                    }
                }
            )
        }

        // 学习页（原首页） - 主界面 (重构为 HomeScreen)
        composable(
            route = NavDestination.LEARNING,
            enterTransition = mainEnterTransition,
            exitTransition = mainExitTransition,
            popEnterTransition = mainPopEnterTransition,
            popExitTransition = mainPopExitTransition
        ) {
            val configuration = LocalConfiguration.current
            val isTablet = configuration.screenWidthDp.dp >= 600.dp
            var showAccountDialog by remember { mutableStateOf(false) }

            LaunchedEffect(authUiState.isLoggedIn) {
                if (!authUiState.isLoggedIn) {
                    showAccountDialog = false
                }
            }

            CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                Box(modifier = Modifier.fillMaxSize()) {
                    HomeScreen(
                onNavigateToLearning = { mode ->
                    when (mode) {
                        LearningMode.Word -> navController.safeNavigate(NavDestination.wordLearning("GLOBAL"))
                        LearningMode.Grammar -> navController.safeNavigate(NavDestination.grammarLearning("GLOBAL"))
                    }
                },
                onNavigateToKanaChart = {
                    navController.safeNavigate(NavDestination.KANA_CHART)
                },
                onNavigateToHeatmap = {
                    navController.safeNavigate(NavDestination.ACTIVITY_HEATMAP)
                },
                onNavigateToAIWorkshop = {
                    navController.safeNavigate(NavDestination.AI_WORKSHOP)
                },
                onNavigateToAIReading = {
                    navController.safeNavigate(NavDestination.AI_READING)
                },
                onNavigateToProfile = {
                    if (!authUiState.isLoggedIn) {
                        navController.safeNavigate(ROUTE_LOGIN)
                    } else if (isTablet) {
                        showAccountDialog = true
                    } else {
                        navController.safeNavigate(NavDestination.PROFILE)
                    }
                },
                onNavigateToVerbHandbook = {
                    navController.safeNavigate(NavDestination.VERB_CONJUGATION_HANDBOOK)
                },
                onNavigateToReLogin = {
                    navController.safeNavigate(ROUTE_LOGIN)
                }
            )
                }
            }

            if (showAccountDialog) {
                AccountManagementModalDialog(
                    onDismiss = { showAccountDialog = false },
                    onLogoutSuccess = navigateToLoginClearingBackStack,
                    onNavigateToReLogin = {
                        showAccountDialog = false
                        navController.safeNavigate(ROUTE_LOGIN)
                    },
                    viewModel = authViewModel
                )
            }
        }

        composable(NavDestination.AI_WORKSHOP) {
            SubScreenContainer {
                AIWorkshopScreen(
                    onNavigateBack = { navController.safePopBackStack() },
                    onNavigateToHistory = { navController.safeNavigate(NavDestination.AI_HISTORY) },
                    onNavigateToSettings = { navController.safeNavigate(NavDestination.AI_SETTINGS) }
                )
            }
        }

        composable(NavDestination.AI_READING) { backStackEntry ->
            SubScreenContainer {
                AIReadingScreen(
                    onNavigateBack = { navController.safePopBackStack() },
                    onNavigateToSettings = { navController.safeNavigate(NavDestination.AI_SETTINGS) },
                    onNavigateToHistory = { navController.safeNavigate(NavDestination.AI_READING_HISTORY) }
                )
            }
        }

        composable(NavDestination.AI_READING_HISTORY) { backStackEntry ->
            val parentEntry = remember(backStackEntry) {
                navController.getBackStackEntry(NavDestination.AI_READING)
            }
            val viewModel: AIReadingViewModel = hiltViewModel(parentEntry)
            SubScreenContainer {
                AIReadingHistoryScreen(
                    viewModel = viewModel,
                    onNavigateBack = { navController.safePopBackStack() },
                    onHistorySelected = { navController.safePopBackStack() }
                )
            }
        }

        composable(NavDestination.AI_HISTORY) {
            SubScreenContainer {
                AIHistoryScreen(
                    onNavigateBack = { navController.safePopBackStack() }
                )
            }
        }

        composable(NavDestination.AI_SETTINGS) {
            SubScreenContainer {
                AISettingsScreen(
                    onNavigateBack = { navController.safePopBackStack() }
                )
            }
        }

        // 进度页 - 主界面
        composable(
            route = NavDestination.PROGRESS,
            enterTransition = mainEnterTransition,
            exitTransition = mainExitTransition,
            popEnterTransition = mainPopEnterTransition,
            popExitTransition = mainPopExitTransition
        ) {
            CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            compositingStrategy = if (transition.currentState != transition.targetState) {
                                CompositingStrategy.Offscreen
                            } else {
                                CompositingStrategy.Auto
                            }
                        }
                ) {
                    com.jian.nemo.feature.statistics.presentation.dashboard.ProgressDashboardScreen(
                        onNavigateBack = { navController.safePopBackStack() },
                        onNavigateToCategoryPractice = {
                            navController.safeNavigate(NavDestination.categoryClassification("practice"))
                        },
                        onNavigateToLearningCalendar = {
                            navController.safeNavigate(NavDestination.LEARNING_CALENDAR)
                        },
                        onNavigateToStatistics = {
                            navController.safeNavigate(NavDestination.STATISTICS)
                        },
                        onNavigateToHistoricalStatistics = {
                            navController.safeNavigate(NavDestination.HISTORICAL_STATISTICS)
                        },
                        onNavigateToWordList = {
                            navController.safeNavigate(NavDestination.WORD_LIST)
                        },
                        onNavigateToGrammarList = {
                            navController.safeNavigate(NavDestination.GRAMMAR_LIST)
                        },
                        onNavigateToLibrary = {
                            navController.safeNavigate(NavDestination.LIBRARY)
                        },
                        onNavigateToCategoryVocabulary = {
                            navController.safeNavigate(NavDestination.categoryClassification("vocabulary"))
                        },
                        onNavigateToLeechManagement = {
                            navController.safeNavigate(NavDestination.LEECH_MANAGEMENT)
                        },
                        onNavigateToForgettingCurve = {
                            navController.safeNavigate(NavDestination.FORGETTING_CURVE)
                        },
                        onNavigateToWordDetail = { wordId ->
                            navController.safeNavigate(NavDestination.wordDetail(wordId))
                        },
                        onNavigateToGrammarDetail = { grammarId ->
                            navController.safeNavigate(NavDestination.grammarDetail(grammarId))
                        },
                        externalDetailContent = { destination ->
                            when (destination) {
                                com.jian.nemo.feature.statistics.presentation.dashboard.ProgressDetailDestination.WORD_LIST -> {
                                    com.jian.nemo.feature.library.presentation.list.WordListScreen(
                                        onNavigateBack = {},
                                        onNavigateToWordDetail = { wordId ->
                                            navController.safeNavigate(NavDestination.wordDetail(wordId))
                                        },
                                        isEmbedded = true
                                    )
                                }
                                com.jian.nemo.feature.statistics.presentation.dashboard.ProgressDetailDestination.GRAMMAR_LIST -> {
                                    com.jian.nemo.feature.library.presentation.list.GrammarListScreen(
                                        onNavigateBack = {},
                                        onNavigateToGrammarDetail = { grammarId ->
                                            navController.safeNavigate(NavDestination.grammarDetail(grammarId))
                                        },
                                        isEmbedded = true
                                    )
                                }
                                com.jian.nemo.feature.statistics.presentation.dashboard.ProgressDetailDestination.CATEGORY_VOCABULARY -> {
                                    com.jian.nemo.feature.library.presentation.category.CategoryClassificationScreen(
                                        source = "vocabulary",
                                        onNavigateBack = {},
                                        onCategorySelected = { categoryId, categoryTitle ->
                                            navController.safeNavigate(
                                                NavDestination.categoryWords(categoryId, categoryTitle)
                                            )
                                        },
                                        isEmbedded = true
                                    )
                                }
                                com.jian.nemo.feature.statistics.presentation.dashboard.ProgressDetailDestination.LIBRARY -> {
                                    com.jian.nemo.feature.library.presentation.expression.ExpressionScreen(
                                        onNavigateBack = {},
                                        isEmbedded = true
                                    )
                                }
                                com.jian.nemo.feature.statistics.presentation.dashboard.ProgressDetailDestination.CATEGORY_PRACTICE -> {
                                    com.jian.nemo.feature.library.presentation.category.CategoryClassificationScreen(
                                        source = "practice",
                                        onNavigateBack = {},
                                        onCategorySelected = { categoryId, categoryTitle ->
                                            navController.safeNavigate(
                                                NavDestination.categoryCardBrowse(categoryId, categoryTitle)
                                            )
                                        },
                                        isEmbedded = true
                                    )
                                }
                                else -> Unit
                            }
                        }
                    )
                }
            }
        }

        // 测试页 - 主界面
        composable(
            route = NavDestination.TEST,
            enterTransition = mainEnterTransition,
            exitTransition = mainExitTransition,
            popEnterTransition = mainPopEnterTransition,
            popExitTransition = mainPopExitTransition
        ) {
            CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                com.jian.nemo.feature.test.presentation.dashboard.TestDashboardScreen(
                    onNavigateBack = { navController.safePopBackStack() },
                    onNavigateToTestSettings = { testModeId ->
                        navController.navigateToTestSettings(testModeId)
                    },
                    onNavigateToMistakes = {
                        navController.safeNavigate(NavDestination.MISTAKES)
                    },
                    onNavigateToFavorites = {
                        navController.safeNavigate(NavDestination.FAVORITES)
                    },
                    onNavigateToAbilityWorkshop = {
                        navController.safeNavigate(NavDestination.ABILITY_WORKSHOP)
                    },
                    onNavigateToTestExecution = { event ->
                        when (event) {
                            is com.jian.nemo.feature.test.presentation.settings.model.TestNavigationEvent.NavigateToTest -> {
                                navController.navigateToTest(
                                    level = event.level,
                                    mode = event.mode,
                                    questionType = event.questionType,
                                    contentType = event.contentType,
                                    source = event.source
                                )
                            }
                            is com.jian.nemo.feature.test.presentation.settings.model.TestNavigationEvent.NavigateToTypingTest -> {
                                navController.navigateToTypingTest(event.level)
                            }
                        }
                    },
                    onNavigateToAbilityGame = { gameType ->
                        when (gameType) {
                            "verb_conjugation" -> navController.safeNavigate(NavDestination.VERB_CONJUGATION)
                            "listening_comprehension" -> navController.safeNavigate(NavDestination.LISTENING_COMPREHENSION)
                            "word_cloze" -> navController.safeNavigate(NavDestination.WORD_CLOZE)
                        }
                    },
                    externalDetailContent = { destination ->
                        when (destination) {
                            com.jian.nemo.feature.test.presentation.dashboard.TestDetailDestination.MISTAKES -> {
                                com.jian.nemo.feature.collection.mistakes.MistakesScreen(
                                    onNavigateToWordMistakes = {
                                        navController.safeNavigate(WRONG_WORDS_ROUTE)
                                    },
                                    onNavigateToGrammarMistakes = {
                                        navController.safeNavigate(WRONG_GRAMMARS_ROUTE)
                                    },
                                    onNavigateBack = {},
                                    isEmbedded = true
                                )
                            }
                            com.jian.nemo.feature.test.presentation.dashboard.TestDetailDestination.FAVORITES -> {
                                com.jian.nemo.feature.collection.favorites.FavoritesScreen(
                                    onNavigateToWordFavorites = {
                                        navController.safeNavigate(FAVORITE_WORDS_ROUTE)
                                    },
                                    onNavigateToGrammarFavorites = {
                                        navController.safeNavigate(FAVORITE_QUESTIONS_ROUTE)
                                    },
                                    onWordClick = { wordId ->
                                        navController.safeNavigate(NavDestination.wordDetail(wordId))
                                    },
                                    onNavigateBack = {},
                                    isEmbedded = true
                                )
                            }
                            else -> Unit
                        }
                    }
                )
            }
        }

        composable(route = NavDestination.ABILITY_WORKSHOP) {
            CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                AbilityWorkshopScreen(
                    onBack = { navController.safePopBackStack() },
                    onNavigateToGame = { gameType ->
                        when (gameType) {
                            "verb_conjugation" -> navController.safeNavigate(NavDestination.VERB_CONJUGATION)
                            "listening_comprehension" -> navController.safeNavigate(NavDestination.LISTENING_COMPREHENSION)
                            "word_cloze" -> navController.safeNavigate(NavDestination.WORD_CLOZE)
                            // 其他游戏后续接入
                        }
                    }
                )
            }
        }

        composable(NavDestination.VERB_CONJUGATION) {
            SubScreenContainer(backgroundColor = Color.Transparent) {
                com.jian.nemo.feature.test.presentation.ability.VerbConjugationScreen(
                    onNavigateBack = { navController.safePopBackStack() }
                )
            }
        }

        composable(NavDestination.VERB_CONJUGATION_HANDBOOK) {
            SubScreenContainer(backgroundColor = Color.Transparent) {
                com.jian.nemo.feature.library.presentation.verb.VerbConjugationHandbookScreen(
                    onNavigateBack = { navController.safePopBackStack() }
                )
            }
        }

        composable(NavDestination.LISTENING_COMPREHENSION) {
            SubScreenContainer(backgroundColor = Color.Transparent) {
                com.jian.nemo.feature.test.presentation.ability.ListeningComprehensionScreen(
                    onNavigateBack = { navController.safePopBackStack() }
                )
            }
        }

        composable(NavDestination.WORD_CLOZE) {
            SubScreenContainer(backgroundColor = Color.Transparent) {
                com.jian.nemo.feature.test.presentation.ability.WordClozeScreen(
                    onNavigateBack = { navController.safePopBackStack() }
                )
            }
        }


        // 词库/搜索 - 主界面
        composable(route = NavDestination.LIBRARY) {
            CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                com.jian.nemo.feature.library.presentation.expression.ExpressionScreen(
                    onNavigateBack = { navController.safeNavigateUp() }
                )
            }
        }

        composable(
            route = NavDestination.WORD_LEARNING,
            arguments = listOf(navArgument("level") { type = NavType.StringType })
        ) { backStackEntry ->
            SubScreenContainer(backgroundColor = Color.Transparent) {
                LearningScreen(
                    initialMode = LearningMode.Word,
                    onNavigateBack = { navController.safePopBackStack() }
                )
            }
        }

        composable(
            route = NavDestination.GRAMMAR_LEARNING,
            arguments = listOf(navArgument("level") { type = NavType.StringType })
        ) { backStackEntry ->
            SubScreenContainer(backgroundColor = Color.Transparent) {
                LearningScreen(
                    initialMode = LearningMode.Grammar,  // 初始化为语法模式
                    onNavigateBack = { navController.safePopBackStack() }
                )
            }
        }


        // 收藏列表 - Note: favoritesScreen is an extension function, likely wraps 'composable'.
        // If it uses default composable, it will inherit NavHost's defaults (Secondary transition), which is correct.
        favoritesScreen(
            onNavigateToWordFavorites = {
                navController.safeNavigate(FAVORITE_WORDS_ROUTE)
            },
            onNavigateToGrammarFavorites = {
                navController.safeNavigate(FAVORITE_QUESTIONS_ROUTE)
            },
            onWordClick = { wordId ->
                navController.safeNavigate(NavDestination.wordDetail(wordId))
            },
            onNavigateBack = { navController.safePopBackStack() }
        )

        // 收藏单词列表
        favoriteWordsScreen(
            onWordClick = { wordId ->
                navController.safeNavigate(NavDestination.wordDetail(wordId))
            },
            onNavigateBack = { navController.safePopBackStack() }
        )

        // 收藏语法列表
        favoriteGrammarsScreen(
            onGrammarClick = { grammarId ->
                navController.safeNavigate(NavDestination.grammarDetail(grammarId))
            },
            onNavigateBack = { navController.safePopBackStack() }
        )

        // 收藏题目列表
        favoriteQuestionsScreen(
            onNavigateBack = { navController.safePopBackStack() }
        )

        // 错题本 - Note: mistakesScreen is an extension function.
        mistakesScreen(
            onNavigateToWordMistakes = {
                navController.safeNavigate(WRONG_WORDS_ROUTE)
            },
            onNavigateToGrammarMistakes = {
                navController.safeNavigate(WRONG_GRAMMARS_ROUTE)
            },
            onNavigateBack = { navController.safePopBackStack() }
        )

        // 错误单词列表
        wrongWordsScreen(
            onWordClick = { wordId ->
                navController.safeNavigate(NavDestination.wordDetail(wordId))
            },
            onNavigateBack = { navController.safePopBackStack() }
        )

        // 错误语法列表
        wrongGrammarsScreen(
            onGrammarClick = { grammarId ->
                navController.safeNavigate(NavDestination.grammarDetail(grammarId))
            },
            onNavigateBack = { navController.safePopBackStack() }
        )

        // 统计 - Note: statisticsScreen is an extension function.
        statisticsScreen(navController)

        // 待攻坚项 (原封禁管理)
        leechManagementScreen(navController)

        // 遗忘曲线
        forgettingCurveScreen(navController)

        // 测试 - Note: testScreen is an extension function.
        testScreen(navController)

        // 设置（底部导航栏"个人"tab） - 主界面
        composable(
            route = NavDestination.SETTINGS,
            enterTransition = mainEnterTransition,
            exitTransition = mainExitTransition,
            popEnterTransition = mainPopEnterTransition,
            popExitTransition = mainPopExitTransition
        ) {
            CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                SettingsScreen(
                    onNavigateToLogin = {
                        if (authUiState.isLoggedIn) {
                            navController.safeNavigate(NavDestination.PROFILE)
                        } else {
                            navController.safeNavigate(ROUTE_LOGIN)
                        }
                    },
                    onNavigateToTtsSettings = {
                        navController.safeNavigate(NavDestination.TTS_SETTINGS)
                    },
                    onNavigateToLearningDisplay = {
                        navController.safeNavigate(NavDestination.LEARNING_DISPLAY_SETTINGS)
                    },
                    onNavigateToAdvancedLearning = {
                        navController.safeNavigate(NavDestination.ADVANCED_LEARNING)
                    },
                    onNavigateToAiSettings = {
                        navController.safeNavigate(NavDestination.AI_SETTINGS)
                    },
                    onNavigateToThemeSettings = {
                        navController.safeNavigate(NavDestination.THEME_SETTINGS)
                    },
                    onNavigateToCloudBackupHistory = {
                        navController.safeNavigate(NavDestination.cloudBackupHistory(isFromLogin = false))
                    },
                    onNavigateToLiquidLab = {
                        navController.safeNavigate(NavDestination.LIQUID_GLASS_LAB)
                    },
                    onNavigateToCornerLab = {
                        navController.safeNavigate(NavDestination.CORNER_LAB)
                    },
                    onNavigateToStorageManagement = {
                        navController.safeNavigate(NavDestination.STORAGE_MANAGEMENT)
                    },
                    onNavigateToAbout = {
                        navController.safeNavigate(NavDestination.ABOUT)
                    },
                    onCheckUpdate = onCheckUpdate,
                    accountDetailContent = {
                        AccountManagementScreen(
                            onNavigateBack = {},
                            onLogoutSuccess = navigateToLoginClearingBackStack,
                            onNavigateToReLogin = {
                                navController.safeNavigate(ROUTE_LOGIN)
                            },
                            viewModel = authViewModel,
                            isEmbedded = true
                        )
                    }
                )
            }
        }

        // 关于 Nemo 页面
        composable(NavDestination.ABOUT) {
            SubScreenContainer {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            compositingStrategy = if (transition.currentState != transition.targetState) {
                                CompositingStrategy.Offscreen
                            } else {
                                CompositingStrategy.Auto
                            }
                        }
                ) {
                    AboutScreen(
                        onNavigateBack = { navController.safePopBackStack() },
                        onCheckUpdate = onCheckUpdate
                    )
                }
            }
        }

        // 液态玻璃实验室
        composable(NavDestination.LIQUID_GLASS_LAB) {
            SubScreenContainer {
                LiquidGlassLabScreen(
                    onNavigateBack = { navController.safePopBackStack() }
                )
            }
        }

        // 平滑圆角实验室
        composable(NavDestination.CORNER_LAB) {
            SubScreenContainer {
                CornerLabScreen(
                    onNavigateBack = { navController.safePopBackStack() }
                )
            }
        }

        // 存储与内存管理页
        composable(NavDestination.STORAGE_MANAGEMENT) {
            SubScreenContainer {
                StorageManagementScreen(
                    onNavigateBack = { navController.safePopBackStack() }
                )
            }
        }

        // TTS设置
        composable(NavDestination.TTS_SETTINGS) {
            SubScreenContainer {
                TtsSettingsScreen(
                    onNavigateBack = { navController.safePopBackStack() }
                )
            }
        }

        // 云端备份历史
        composable(
            route = NavDestination.CLOUD_BACKUP_HISTORY_ROUTE,
            arguments = listOf(
                navArgument("isFromLogin") {
                    type = NavType.BoolType
                    defaultValue = false
                }
            )
        ) { backStackEntry ->
            val isFromLogin = backStackEntry.arguments?.getBoolean("isFromLogin") ?: false
            SubScreenContainer {
                com.jian.nemo.feature.settings.CloudBackupHistoryScreen(
                    isFromLogin = isFromLogin,
                    onNavigateBack = { navController.safePopBackStack() },
                    onSkipRestore = {
                        navController.navigate(NavDestination.LEARNING) {
                            popUpTo(NavDestination.CLOUD_BACKUP_HISTORY_ROUTE) { inclusive = true }
                        }
                    },
                    onRestoreSuccess = {
                        if (isFromLogin) {
                            navController.navigate(NavDestination.LEARNING) {
                                popUpTo(NavDestination.CLOUD_BACKUP_HISTORY_ROUTE) { inclusive = true }
                            }
                        }
                    }
                )
            }
        }

        // 主题设置
        composable(NavDestination.THEME_SETTINGS) { backStackEntry ->
            val parentEntry = remember(backStackEntry) {
                try {
                    navController.getBackStackEntry(NavDestination.SETTINGS)
                } catch (_: Exception) {
                    null
                }
            }
            val viewModel: SettingsViewModel = if (parentEntry != null) {
                hiltViewModel(parentEntry)
            } else {
                hiltViewModel()
            }
            SubScreenContainer {
                ThemeSettingsScreen(
                    onBack = { navController.safePopBackStack() },
                    viewModel = viewModel
                )
            }
        }
 
        // 学习界面排版设置
        composable(NavDestination.LEARNING_DISPLAY_SETTINGS) { backStackEntry ->
            val parentEntry = remember(backStackEntry) {
                try {
                    navController.getBackStackEntry(NavDestination.SETTINGS)
                } catch (_: Exception) {
                    null
                }
            }
            val viewModel: SettingsViewModel = if (parentEntry != null) {
                hiltViewModel(parentEntry)
            } else {
                hiltViewModel()
            }
            SubScreenContainer {
                LearningDisplaySettingsScreen(
                    onNavigateBack = { navController.safePopBackStack() },
                    viewModel = viewModel
                )
            }
        }

        // 记忆算法设置
        composable(NavDestination.ADVANCED_LEARNING) { backStackEntry ->
            val parentEntry = remember(backStackEntry) {
                try {
                    navController.getBackStackEntry(NavDestination.SETTINGS)
                } catch (_: Exception) {
                    null
                }
            }
            val viewModel: SettingsViewModel = if (parentEntry != null) {
                hiltViewModel(parentEntry)
            } else {
                hiltViewModel()
            }
            SubScreenContainer {
                com.jian.nemo.feature.settings.AdvancedLearningSettingsScreen(
                    onNavigateBack = { navController.safePopBackStack() },
                    viewModel = viewModel
                )
            }
        }

        // 专项训练/专项词汇 - 分类选择
        composable(
            route = NavDestination.CATEGORY_CLASSIFICATION,
            arguments = listOf(navArgument("source") {
                type = NavType.StringType
                defaultValue = "practice"
            })
        ) { backStackEntry ->
            val source = backStackEntry.arguments?.getString("source") ?: "practice"
            CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                com.jian.nemo.feature.library.presentation.category.CategoryClassificationScreen(
                    source = source,
                    onNavigateBack = { navController.safePopBackStack() },
                    onCategorySelected = { categoryId, categoryTitle ->
                        if (source == "practice") {
                            navController.safeNavigate(
                                NavDestination.categoryCardBrowse(categoryId, categoryTitle)
                            )
                        } else {
                            navController.safeNavigate(
                                NavDestination.categoryWords(categoryId, categoryTitle)
                            )
                        }
                    }
                )
            }
        }

        // 专项训练 - 卡片浏览
        composable(
            route = NavDestination.CATEGORY_CARD_BROWSE,
            arguments = listOf(
                navArgument("category") { type = NavType.StringType },
                navArgument("categoryTitle") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val category = backStackEntry.arguments?.getString("category") ?: ""
            val categoryTitle = backStackEntry.arguments?.getString("categoryTitle") ?: ""

            SubScreenContainer {
                com.jian.nemo.feature.library.presentation.category.CategoryCardBrowseScreen(
                    category = category,
                    categoryTitle = categoryTitle,
                    onNavigateBack = { navController.safePopBackStack() }
                )
            }
        }

        // 专项词汇 - 分类单词列表
        composable(
            route = NavDestination.CATEGORY_WORDS,
            arguments = listOf(
                navArgument("category") { type = NavType.StringType },
                navArgument("categoryTitle") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val category = backStackEntry.arguments?.getString("category") ?: ""
            val categoryTitle = backStackEntry.arguments?.getString("categoryTitle") ?: ""
            CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            compositingStrategy = if (transition.currentState != transition.targetState) {
                                CompositingStrategy.Offscreen
                            } else {
                                CompositingStrategy.Auto
                            }
                        }
                ) {
                    com.jian.nemo.feature.library.presentation.category.CategoryWordsScreen(
                        category = category,
                        categoryTitle = categoryTitle,
                        onNavigateBack = { navController.safePopBackStack() },
                        onNavigateToWordDetail = { wordId ->
                            navController.safeNavigate(NavDestination.wordDetail(wordId))
                        }
                    )
                }
            }
        }


        // 学习日历
        composable(NavDestination.LEARNING_CALENDAR) {
            SubScreenContainer(backgroundColor = Color.Transparent) {
                com.jian.nemo.feature.statistics.calendar.LearningCalendarScreen(
                    onNavigateBack = { navController.safePopBackStack() }
                )
            }
        }

        // 历史统计
        historicalStatisticsScreen(navController)

        // 学习热力图
        composable(NavDestination.ACTIVITY_HEATMAP) {
            SubScreenContainer(backgroundColor = Color.Transparent) {
                com.jian.nemo.feature.statistics.ActivityHeatmapScreen(
                    onBack = { navController.safePopBackStack() }
                )
            }
        }

        // 五十音图
        composable(NavDestination.KANA_CHART) {
            SubScreenContainer(backgroundColor = Color.Transparent) {
                KanaChartScreen(
                    onNavigateBack = { navController.safePopBackStack() }
                )
            }
        }

        // 单词列表
        composable(NavDestination.WORD_LIST) {
            CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            compositingStrategy = if (transition.currentState != transition.targetState) {
                                CompositingStrategy.Offscreen
                            } else {
                                CompositingStrategy.Auto
                            }
                        }
                ) {
                    com.jian.nemo.feature.library.presentation.list.WordListScreen(
                        onNavigateBack = { navController.safeNavigateUp() },
                        onNavigateToWordDetail = { wordId ->
                            navController.safeNavigate(NavDestination.wordDetail(wordId))
                        }
                    )
                }
            }
        }

        // 语法列表
        composable(NavDestination.GRAMMAR_LIST) {
            CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            compositingStrategy = if (transition.currentState != transition.targetState) {
                                CompositingStrategy.Offscreen
                            } else {
                                CompositingStrategy.Auto
                            }
                        }
                ) {
                    com.jian.nemo.feature.library.presentation.list.GrammarListScreen(
                        onNavigateBack = { navController.safeNavigateUp() },
                        onNavigateToGrammarDetail = { grammarId ->
                            navController.safeNavigate(NavDestination.grammarDetail(grammarId))
                        }
                    )
                }
            }
        }

        composable(
            route = NavDestination.WORD_DETAIL,
            arguments = listOf(navArgument("wordId") { type = NavType.IntType })
        ) {
            SubScreenContainer(backgroundColor = Color.Transparent) {
                com.jian.nemo.feature.library.presentation.detail.WordDetailScreen(
                    onNavigateBack = { navController.safeNavigateUp() },
                    onNavigateToWordDetail = { wordId -> navController.safeNavigate(NavDestination.wordDetail(wordId)) }
                )
            }
        }

        // 语法详情
        composable(
            route = NavDestination.GRAMMAR_DETAIL,
            arguments = listOf(navArgument("grammarId") { type = NavType.IntType })
        ) {
            SubScreenContainer(backgroundColor = Color.Transparent) {
                com.jian.nemo.feature.library.presentation.detail.GrammarDetailScreen(
                    onNavigateBack = { navController.safeNavigateUp() }
                )
            }
        }

        // 用户中心与认证模块 (Login, Register, Profile)
        userGraph(
            navController = navController,
            onLoginSuccess = { isNewUser ->
                if (isNewUser) {
                    // 新用户登录成功后跳转到引导页完善资料
                    navController.navigate(ROUTE_PROFILE_SETUP) {
                        popUpTo(0)
                    }
                } else {
                    navController.navigate(ROUTE_INITIAL_SYNC) {
                        popUpTo(0)
                    }
                }
            },
            onSetupComplete = {
                coroutineScope.launch {
                    val targetRoute = if (shouldRequireInitialSync()) {
                        ROUTE_INITIAL_SYNC
                    } else {
                        NavDestination.LEARNING
                    }
                    navController.navigate(targetRoute) {
                        popUpTo(ROUTE_PROFILE_SETUP) { inclusive = true }
                    }
                }
            },
            onInitialSyncComplete = {
                navController.navigate(NavDestination.LEARNING) {
                    popUpTo(0)
                }
            },
            onInitialSyncLogout = navigateToLoginClearingBackStack,
            onNavigateToReLogin = {
                navController.safeNavigate(ROUTE_LOGIN)
            }
        )
    }
}
}
}

private var lastNavActionTimeMs = 0L

private fun NavHostController.safeNavigate(
    route: String,
    debounceMs: Long = 350L
) {
    val now = android.os.SystemClock.elapsedRealtime()
    if (now - lastNavActionTimeMs < debounceMs) return
    val currentEntry = currentBackStackEntry
    if (currentEntry != null && currentEntry.lifecycle.currentState != Lifecycle.State.RESUMED) {
        return
    }
    if (currentEntry?.destination?.route == route) return
    lastNavActionTimeMs = now
    navigate(route) {
        launchSingleTop = true
    }
}

private fun NavHostController.safePopBackStack(debounceMs: Long = 350L) {
    val now = android.os.SystemClock.elapsedRealtime()
    if (now - lastNavActionTimeMs < debounceMs) return
    val currentEntry = currentBackStackEntry
    if (currentEntry != null && currentEntry.lifecycle.currentState != Lifecycle.State.RESUMED) {
        return
    }
    if (previousBackStackEntry == null) return
    lastNavActionTimeMs = now
    popBackStack()
}

private fun NavHostController.safeNavigateUp(debounceMs: Long = 350L) {
    val now = android.os.SystemClock.elapsedRealtime()
    if (now - lastNavActionTimeMs < debounceMs) return
    val currentEntry = currentBackStackEntry
    if (currentEntry != null && currentEntry.lifecycle.currentState != Lifecycle.State.RESUMED) {
        return
    }
    if (previousBackStackEntry == null) return
    lastNavActionTimeMs = now
    navigateUp()
}

/**
 * 占位界面组件
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlaceholderScreen(
    title: String,
    onNavigateBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(com.jian.nemo.core.ui.R.string.core_common_btn_back)
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentAlignment = Alignment.Center
        )  {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = stringResource(R.string.app_feature_under_development),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
