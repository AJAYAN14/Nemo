package com.jian.nemo.feature.test.presentation.ability

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import com.jian.nemo.core.designsystem.shape.UnevenRoundedRectangle
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.ui.graphics.luminance
import com.jian.nemo.core.ui.modifier.softCardShadow
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.jian.nemo.feature.test.R
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.jian.nemo.core.designsystem.theme.BentoColors
import com.jian.nemo.core.designsystem.theme.NemoDanger
import com.jian.nemo.core.designsystem.theme.NemoDangerDark
import com.jian.nemo.core.designsystem.theme.NemoPrimary
import com.jian.nemo.core.designsystem.theme.NemoPrimaryDark
import com.jian.nemo.core.designsystem.theme.NemoSecondary
import com.jian.nemo.core.designsystem.theme.NemoSecondaryDark
import com.jian.nemo.core.designsystem.theme.NemoWarning
import com.jian.nemo.core.designsystem.theme.NemoWarningDark
import com.jian.nemo.core.designsystem.theme.TestResultPalette
import com.jian.nemo.core.designsystem.theme.SystemColors
import com.jian.nemo.core.designsystem.theme.NemoNeutrals
import androidx.compose.foundation.shape.CircleShape
import com.jian.nemo.core.ui.component.liquid.FrostedLiquidGlassButton
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.jian.nemo.core.ui.component.common.CommonHeader
import com.jian.nemo.core.ui.component.sheet.NemoModalBottomSheet
import com.jian.nemo.core.domain.model.TestRecord
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch
import androidx.activity.compose.BackHandler

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListeningComprehensionScreen(
    onNavigateBack: () -> Unit,
    viewModel: ListeningComprehensionViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val textMain = if (isDark) MaterialTheme.colorScheme.onSurface else NemoNeutrals.Gray800
    val textSub = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else NemoNeutrals.Gray500
    val containerColor = MaterialTheme.colorScheme.background
    val wordCardBg = if (isDark) MaterialTheme.colorScheme.surface else Color.White
    val qCardBg = if (isDark) SystemColors.Indigo.copy(alpha = 0.15f) else SystemColors.Indigo.copy(alpha = 0.08f)
    val qCardBorderColor = if (isDark) SystemColors.Indigo.copy(alpha = 0.2f) else SystemColors.Indigo.copy(alpha = 0.1f)

    var showHistoryView by remember { mutableStateOf(false) }
    val historyRecords by viewModel.historyRecords.collectAsState(initial = emptyList())

    var showExitDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = uiState is ListeningUiState.Ready) {
        showExitDialog = true
    }

    if (showHistoryView) {
        ListeningHistoryView(
            historyRecords = historyRecords,
            onBack = { showHistoryView = false },
            isDark = isDark
        )
        return
    }

    val backdrop = rememberLayerBackdrop()
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(containerColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop)
                .background(containerColor)
                .padding(
                    top = statusBarTop + 60.dp + 16.dp,
                    bottom = navBarBottom + 16.dp
                )
        ) {
            Crossfade(targetState = uiState, label = "state_transition") { state ->
                when (state) {
                    is ListeningUiState.Loading -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = SystemColors.Indigo)
                        }
                    }
                    is ListeningUiState.LevelSelecting -> {
                        LevelSelectionView(onSelectLevel = { viewModel.onLevelSelected(it) })
                    }
                    is ListeningUiState.Ready -> {
                        ReadyView(
                            state = state,
                            viewModel = viewModel,
                            isDark = isDark,
                            textMain = textMain,
                            textSub = textSub,
                            wordCardBg = wordCardBg,
                            qCardBg = qCardBg,
                            qCardBorderColor = qCardBorderColor,
                            onRegenerate = { viewModel.forceRegenerate() }
                        )
                    }
                    is ListeningUiState.Finished -> {
                        ResultView(
                            correctCount = state.correctCount,
                            totalCount = state.totalCount,
                            onRestart = { viewModel.restart() },
                            onRegenerate = { viewModel.forceRegenerate() },
                            onBack = onNavigateBack
                        )
                    }
                    is ListeningUiState.Error -> {
                        ErrorView(message = state.message, onRetry = { viewModel.restart() })
                    }
                }
            }
        }

        // 2. 悬浮顶栏与液态玻璃按钮（带柔和垂直渐变保护遮罩，读取 backdrop）
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            containerColor.copy(alpha = 0.95f),
                            containerColor.copy(alpha = 0.75f),
                            containerColor.copy(alpha = 0.35f),
                            containerColor.copy(alpha = 0f)
                        )
                    )
                )
                .padding(bottom = 8.dp)
        ) {
            CommonHeader(
                title = stringResource(R.string.test_listening_header_title),
                onBack = {
                    if (uiState is ListeningUiState.Ready) {
                        showExitDialog = true
                    } else {
                        onNavigateBack()
                    }
                },
                backgroundColor = Color.Transparent,
                backdrop = backdrop,
                backButtonSize = 48.dp,
                actions = {
                    FrostedLiquidGlassButton(
                        onClick = { showHistoryView = true },
                        backdrop = backdrop,
                        shape = CircleShape,
                        contentPadding = PaddingValues(0.dp),
                        isInteractive = true,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = stringResource(R.string.test_listening_cd_history),
                            tint = textMain,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            )
        }
    }

    AbilityExitDialog(
        show = showExitDialog,
        title = stringResource(R.string.test_listening_exit_dialog_title),
        message = stringResource(R.string.test_cloze_exit_dialog_message),
        themeColor = SystemColors.Indigo,
        isDark = isDark,
        textMain = textMain,
        textSub = textSub,
        onDismiss = { showExitDialog = false },
        onKeepAndExit = {
            showExitDialog = false
            onNavigateBack()
        },
        onDestroyAndExit = {
            showExitDialog = false
            viewModel.clearSession()
            onNavigateBack()
        }
    )
}

@Composable
private fun ListeningHistoryView(
    historyRecords: List<TestRecord>,
    onBack: () -> Unit,
    isDark: Boolean
) {
    val textColor = if (isDark) MaterialTheme.colorScheme.onSurface else NemoNeutrals.Gray800
    val containerColor = MaterialTheme.colorScheme.background
    val backdrop = rememberLayerBackdrop()
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(containerColor)
    ) {
        if (historyRecords.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = statusBarTop + 60.dp + 16.dp, bottom = navBarBottom + 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(stringResource(R.string.test_listening_empty_history), color = NemoNeutrals.Gray500)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .layerBackdrop(backdrop)
                    .background(MaterialTheme.colorScheme.background),
                contentPadding = PaddingValues(
                    start = 24.dp,
                    end = 24.dp,
                    top = statusBarTop + 60.dp + 16.dp,
                    bottom = navBarBottom + 24.dp
                )
            ) {
                items(historyRecords) { record ->
                    val dateStr = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(record.date))
                    val acc = if (record.totalQuestions > 0) record.correctAnswers * 100 / record.totalQuestions else 0
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(stringResource(R.string.test_listening_subtitle), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = textColor)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(dateStr, style = MaterialTheme.typography.bodySmall, color = NemoNeutrals.Gray500)
                        }
                        Text("$acc%", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = if (acc >= 80) SystemColors.Green else if (acc >= 60) SystemColors.Yellow else SystemColors.Red)
                    }
                    HorizontalDivider(color = if(isDark) MaterialTheme.colorScheme.outlineVariant else NemoNeutrals.Gray200.copy(alpha = 0.5f))
                }
            }
        }

        // 悬浮顶栏与液态玻璃按钮（带柔和垂直渐变保护遮罩，读取 backdrop）
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            containerColor.copy(alpha = 0.95f),
                            containerColor.copy(alpha = 0.75f),
                            containerColor.copy(alpha = 0.35f),
                            containerColor.copy(alpha = 0f)
                        )
                    )
                )
                .padding(bottom = 8.dp)
        ) {
            CommonHeader(
                title = stringResource(R.string.test_listening_history_title),
                onBack = onBack,
                backgroundColor = Color.Transparent,
                backdrop = backdrop,
                backButtonSize = 48.dp
            )
        }
    }
}

@Composable
private fun LevelSelectionView(onSelectLevel: (String) -> Unit) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val levels = listOf(
        Triple("N5", stringResource(R.string.test_listening_level_n5_desc), if (isDark) NemoSecondaryDark else NemoSecondary),
        Triple("N4", stringResource(R.string.test_listening_level_n4_desc), if (isDark) NemoPrimaryDark else NemoPrimary),
        Triple("N3", stringResource(R.string.test_listening_level_n3_desc), if (isDark) NemoWarningDark else NemoWarning),
        Triple("N2", stringResource(R.string.test_listening_level_n2_desc), if (isDark) NemoWarningDark else NemoWarning),
        Triple("N1", stringResource(R.string.test_listening_level_n1_desc), if (isDark) NemoDangerDark else NemoDanger)
    )
    
    val textMain = if (isDark) MaterialTheme.colorScheme.onSurface else NemoNeutrals.Gray800
    val textSub = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else NemoNeutrals.Gray500

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp).verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(stringResource(R.string.test_listening_title_select_level), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        Text(stringResource(R.string.test_listening_desc_select_level), style = MaterialTheme.typography.bodyMedium, color = NemoNeutrals.Gray500)
        Spacer(modifier = Modifier.height(32.dp))
        levels.forEach { (level, desc, color) ->
            AbilityLevelCard(
                level = level,
                description = desc,
                color = color,
                isDark = isDark,
                textMain = textMain,
                textSub = textSub,
                onClick = { onSelectLevel(level) }
            )
        }
    }
}

@Composable
private fun ErrorView(message: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Rounded.Warning, contentDescription = null, modifier = Modifier.size(64.dp), tint = SystemColors.Red)
        Spacer(modifier = Modifier.height(16.dp))
        Text(stringResource(R.string.test_listening_title_generate_failed), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        Text(message, textAlign = TextAlign.Center, color = NemoNeutrals.Gray500)
        Spacer(modifier = Modifier.height(32.dp))
        Button(onClick = onRetry, colors = ButtonDefaults.buttonColors(containerColor = SystemColors.Indigo)) {
            Text(stringResource(R.string.test_common_btn_back))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReadyView(
    state: ListeningUiState.Ready,
    viewModel: ListeningComprehensionViewModel,
    isDark: Boolean,
    textMain: Color,
    textSub: Color,
    wordCardBg: Color,
    qCardBg: Color,
    qCardBorderColor: Color,
    onRegenerate: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState()
    val coroutineScope = rememberCoroutineScope()
    var isSheetOpen by remember { mutableStateOf(false) }

    LaunchedEffect(state.isAnswered) {
        if (state.isAnswered) {
            isSheetOpen = true
        }
    }

    val currentQuestion = state.questions[state.currentIndex]

    // TTS 播放动画状态 (利用模拟声波)
    var isPlaying by remember { mutableStateOf(false) }
    var playTrigger by remember { mutableStateOf(0) }

    // 当切换题目时，自动朗读一次 (良好体验)，且重置播放动画
    LaunchedEffect(state.currentIndex) {
        isPlaying = true
        viewModel.playTts(1.0f)
        kotlinx.coroutines.delay(1200)
        isPlaying = false
    }

    // 点击播放逻辑
    fun triggerPlay(speed: Float) {
        isPlaying = true
        playTrigger++
        viewModel.playTts(speed)
    }

    // 监听手动播放完毕动画重置
    LaunchedEffect(playTrigger) {
        if (playTrigger > 0) {
            kotlinx.coroutines.delay(1200)
            isPlaying = false
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)
    ) {
        // 1. 进度条与题号
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LinearProgressIndicator(
                progress = { (state.currentIndex + 1).toFloat() / state.questions.size },
                modifier = Modifier.weight(1f).height(6.dp).clip(CircleShape),
                color = SystemColors.Indigo,
                trackColor = if (isDark) MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f) else NemoNeutrals.Gray200
            )
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = "${state.currentIndex + 1}/${state.questions.size}",
                style = MaterialTheme.typography.labelLarge,
                color = textSub
            )
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(onClick = onRegenerate, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.Refresh, contentDescription = stringResource(R.string.test_listening_cd_refresh), tint = textSub)
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // 2. 声波拟真控制台 (核心听音盘)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .softCardShadow(borderRadius = 24.dp, isDark = isDark),
            shape = RoundedRectangle(24.dp),
            colors = CardDefaults.cardColors(containerColor = wordCardBg),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (currentQuestion.questionType == "IDENTIFY_WORD") stringResource(R.string.test_listening_prompt_identify_word) else stringResource(R.string.test_listening_prompt_identify_meaning),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = SystemColors.Indigo
                )
                
                Spacer(modifier = Modifier.height(20.dp))

                // 纯 Compose 绘制的 5 频段跳动声波线
                Row(
                    modifier = Modifier.height(48.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val infiniteTransition = rememberInfiniteTransition(label = "wave")
                    
                    // 定义 5 个不同步的随机高度系数
                    val heights = listOf(0.4f, 0.9f, 0.6f, 0.8f, 0.5f)
                    
                    heights.forEachIndexed { idx, factor ->
                        val duration = remember { (600..900).random() }
                        val scaleY by infiniteTransition.animateFloat(
                            initialValue = 0.15f,
                            targetValue = factor,
                            animationSpec = infiniteRepeatable(
                                animation = tween(duration, easing = FastOutSlowInEasing),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "bar_$idx"
                        )
                        
                        // 只有在isPlaying状态下，声波才激烈跳动，否则呈现平静涟漪
                        val activeScale = if (isPlaying) scaleY else 0.15f
                        
                        Box(
                            modifier = Modifier
                                .width(6.dp)
                                .fillMaxHeight(activeScale)
                                .clip(RoundedRectangle(3.dp))
                                .background(
                                    Brush.verticalGradient(
                                        colors = if (isDark) {
                                            listOf(SystemColors.IndigoDark, SystemColors.BlueDark, SystemColors.TealDark)
                                        } else {
                                            listOf(SystemColors.Indigo, SystemColors.Blue, SystemColors.Teal)
                                        }
                                    )
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // 控制按钮区（圆形播放按钮与文字标签双层绝对轴对齐布局）
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // 1. 圆形播放按钮层 (只含圆形按钮，绝对物理中轴对齐)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 慢速 0.75x
                        IconButton(
                            onClick = { triggerPlay(0.75f) },
                            modifier = Modifier
                                .size(48.dp)
                                .background(SystemColors.Teal.copy(alpha = 0.1f), CircleShape)
                        ) {
                            Icon(Icons.Rounded.SlowMotionVideo, contentDescription = stringResource(R.string.test_listening_cd_play_slow), tint = SystemColors.Teal)
                        }

                        // 主播放按钮 (中间大的是标准速 1.0x)
                        val scaleBtn by animateFloatAsState(targetValue = if (isPlaying) 0.9f else 1.0f, label = "btn_scale")
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .border(4.dp, SystemColors.Indigo.copy(alpha = 0.15f), CircleShape)
                                .clip(CircleShape)
                                .clickable { triggerPlay(1.0f) }
                                .background(SystemColors.Indigo)
                                .padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.AutoMirrored.Rounded.VolumeUp else Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(R.string.test_listening_cd_play),
                                tint = Color.White,
                                modifier = Modifier.size(36.dp)
                            )
                        }

                        // 快速 1.25x
                        IconButton(
                            onClick = { triggerPlay(1.25f) },
                            modifier = Modifier
                                .size(48.dp)
                                .background(SystemColors.Indigo.copy(alpha = 0.1f), CircleShape)
                        ) {
                            Icon(Icons.Rounded.FastForward, contentDescription = stringResource(R.string.test_listening_cd_play_fast), tint = SystemColors.Indigo)
                        }
                    }

                    // 2. 文字标签层 (通过匹配宽度实现横向完美挂接)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.width(48.dp), contentAlignment = Alignment.Center) {
                            Text(stringResource(R.string.test_listening_speed_slow), fontSize = 10.sp, color = textSub, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                        Box(modifier = Modifier.width(76.dp), contentAlignment = Alignment.Center) {
                            Text(stringResource(R.string.test_listening_speed_standard), fontSize = 10.sp, color = SystemColors.Indigo, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                        Box(modifier = Modifier.width(48.dp), contentAlignment = Alignment.Center) {
                            Text(stringResource(R.string.test_listening_speed_fast), fontSize = 10.sp, color = textSub, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        AnimatedContent(
            targetState = state.currentIndex,
            transitionSpec = {
                if (targetState > initialState) {
                    (slideInHorizontally { width -> width } + fadeIn(animationSpec = tween(300))).togetherWith(
                        slideOutHorizontally { width -> -width } + fadeOut(animationSpec = tween(300))
                    )
                } else {
                    (slideInHorizontally { width -> -width } + fadeIn(animationSpec = tween(300))).togetherWith(
                        slideOutHorizontally { width -> width } + fadeOut(animationSpec = tween(300))
                    )
                }.using(SizeTransform(clip = false))
            },
            label = "question_transition",
            modifier = Modifier.fillMaxWidth()
        ) { targetIndex ->
            val question = state.questions[targetIndex]
            Column {
                // 3. 题目专注防作弊卡片 (作弊锁)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedRectangle(24.dp),
                    colors = CardDefaults.cardColors(containerColor = qCardBg),
                    border = BorderStroke(1.dp, qCardBorderColor)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = SystemColors.Indigo.copy(alpha = 0.6f),
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.test_listening_label_content_locked),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = textMain
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.test_listening_desc_content_locked),
                            style = MaterialTheme.typography.bodySmall,
                            color = textSub,
                            textAlign = TextAlign.Center,
                            lineHeight = 18.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // 4. 2x2 极速选项卡片
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val rows = question.options.chunked(2)
                    rows.forEachIndexed { rowIndex, optionsRow ->
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            optionsRow.forEachIndexed { colIndex, option ->
                                val index = rowIndex * 2 + colIndex
                                OptionButton(
                                    text = option,
                                    isSelected = state.selectedOptionIndex == index,
                                    isCorrect = index == question.correctIndex,
                                    isAnswered = state.isAnswered,
                                    onClick = { viewModel.selectOption(index) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (optionsRow.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        // 5. 底部控制栏
        Row(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .widthIn(max = 560.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val isFirst = state.currentIndex == 0
            OutlinedButton(
                onClick = { viewModel.previousQuestion() },
                enabled = !isFirst,
                modifier = Modifier.weight(1f).height(56.dp),
                shape = RoundedRectangle(16.dp),
                border = BorderStroke(
                    1.dp,
                    if (isFirst) {
                        Color.Transparent
                    } else if (isDark) {
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                    } else {
                        NemoNeutrals.Gray300
                    }
                ),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = textMain,
                    disabledContentColor = NemoNeutrals.Gray400
                )
            ) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.test_common_btn_prev_question), fontWeight = FontWeight.Bold)
            }

            val isLast = state.currentIndex == state.questions.size - 1
            val isAnswered = state.isAnswered

            Button(
                onClick = { viewModel.nextQuestion() },
                enabled = isAnswered,
                modifier = Modifier.weight(1f).height(56.dp),
                shape = RoundedRectangle(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isLast) SystemColors.Green else SystemColors.Indigo,
                    disabledContainerColor = if (isDark) MaterialTheme.colorScheme.surfaceVariant else NemoNeutrals.Gray200
                )
            ) {
                Text(
                    text = if (isLast) stringResource(R.string.test_listening_btn_finish) else stringResource(R.string.test_listening_btn_next),
                    fontWeight = FontWeight.Bold,
                    color = if (isAnswered) Color.White else NemoNeutrals.Gray500
                )
                if (!isLast) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = if (isAnswered) Color.White else NemoNeutrals.Gray500
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(40.dp))
    }

    // 6. 底栏 ModalSheet 滑动解析 (解锁模式)
    if (isSheetOpen) {
        val isCorrect = state.selectedOptionIndex == currentQuestion.correctIndex
        NemoModalBottomSheet(
            onDismissRequest = {
                coroutineScope.launch {
                    sheetState.hide()
                }.invokeOnCompletion {
                    isSheetOpen = false
                    viewModel.nextQuestion()
                }
            },
            sheetState = sheetState,
            containerColor = if (isCorrect) {
                if (isDark) TestResultPalette.CorrectCardBgDark else TestResultPalette.CorrectCardBgLight
            } else {
                if (isDark) TestResultPalette.WrongCardBgDark else TestResultPalette.WrongCardBgLight
            },
            dragHandle = null,
            shape = UnevenRoundedRectangle(topStart = 32.dp, topEnd = 32.dp)
        ) {
            Column(modifier = Modifier.padding(24.dp).navigationBarsPadding()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
                        contentDescription = null,
                        tint = if (isCorrect) {
                            if (isDark) NemoSecondaryDark else NemoSecondary
                        } else {
                            if (isDark) NemoDangerDark else NemoDanger
                        },
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isCorrect) stringResource(R.string.test_listening_sheet_correct) else stringResource(R.string.test_listening_sheet_wrong),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (isCorrect) {
                            if (isDark) NemoSecondaryDark else NemoSecondary
                        } else {
                            if (isDark) NemoDangerDark else NemoDanger
                        }
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))

                // 实时清洗过滤掉任何可能残留的 emoji 字符，提供绝对安全的视觉呈现！
                val cleanExplanation = remember(currentQuestion.explanation) {
                    currentQuestion.explanation.replace(Regex("[\\uD83C-\\uDBFF\\uDC00-\\uDFFF\\u2700-\\u27BF\\u2600-\\u26FF]+"), "")
                        .replace("🔊 ", "")
                        .replace("📝 ", "")
                        .replace("📖 ", "")
                        .replace("🏷️ ", "")
                        .replace("💡 ", "")
                        .trim()
                }
                
                // 解析文字排版
                Text(
                    text = cleanExplanation,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isCorrect) {
                        if (isDark) TestResultPalette.CorrectCardContentDark else TestResultPalette.CorrectCardContentLight
                    } else {
                        if (isDark) TestResultPalette.WrongCardContentDark else TestResultPalette.WrongCardContentLight
                    },
                    lineHeight = 22.sp
                )
                
                Spacer(modifier = Modifier.height(24.dp))
                
                Button(
                    onClick = {
                        coroutineScope.launch {
                            sheetState.hide()
                        }.invokeOnCompletion {
                            isSheetOpen = false
                            viewModel.nextQuestion()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedRectangle(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isCorrect) {
                            if (isDark) SystemColors.GreenDark else SystemColors.Green
                        } else {
                            if (isDark) SystemColors.RedDark else SystemColors.Red
                        }
                    )
                ) {
                    Text(text = stringResource(R.string.test_listening_btn_continue), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun OptionButton(
    text: String,
    isSelected: Boolean,
    isCorrect: Boolean,
    isAnswered: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val borderColor = when {
        isAnswered && isCorrect -> SystemColors.Green
        isSelected && !isCorrect -> SystemColors.Red
        isDark -> MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
        else -> Color.Transparent
    }
    val bgColor = when {
        isAnswered && isCorrect -> SystemColors.Green.copy(alpha = 0.05f)
        isSelected && !isCorrect -> SystemColors.Red.copy(alpha = 0.05f)
        isDark -> MaterialTheme.colorScheme.surface
        else -> Color.White
    }
    val textColor = when {
        isAnswered && !isSelected && !isCorrect -> if (isDark) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f) else NemoNeutrals.Gray400
        else -> if (isDark) MaterialTheme.colorScheme.onSurface else NemoNeutrals.Gray800
    }

    Surface(
        modifier = modifier
            .height(72.dp)
            .softCardShadow(borderRadius = 18.dp, isDark = isDark)
            .clip(RoundedRectangle(18.dp))
            .clickable(enabled = !isAnswered) { onClick() }
            .border(2.dp, borderColor, RoundedRectangle(18.dp)),
        color = bgColor,
        shadowElevation = 0.dp
    ) {
        Box(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = textColor,
                textAlign = TextAlign.Center,
                lineHeight = 22.sp
            )
        }
    }
}

@Composable
private fun ResultView(
    correctCount: Int,
    totalCount: Int,
    onRestart: () -> Unit,
    onRegenerate: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val textColor = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else NemoNeutrals.Gray500
    val accuracy = if (totalCount > 0) (correctCount.toFloat() / totalCount * 100).toInt() else 0
    val ringColor = when {
        accuracy >= 80 -> SystemColors.Green
        accuracy >= 60 -> SystemColors.Yellow
        else -> SystemColors.Red
    }

    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier.size(130.dp),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(
                progress = { accuracy / 100f },
                modifier = Modifier.fillMaxSize(),
                color = ringColor,
                trackColor = ringColor.copy(alpha = 0.1f),
                strokeWidth = 10.dp
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$accuracy%", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = ringColor)
                Text(stringResource(R.string.test_common_label_accuracy), style = MaterialTheme.typography.bodySmall, color = textColor)
            }
        }
        Spacer(modifier = Modifier.height(32.dp))
        Text(stringResource(R.string.test_listening_title_completed), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        Text(stringResource(R.string.test_listening_format_result, correctCount, totalCount), style = MaterialTheme.typography.bodyLarge, color = textColor)
        Spacer(modifier = Modifier.height(48.dp))

        Button(
            onClick = onRegenerate,
            modifier = Modifier.fillMaxWidth(0.8f).height(56.dp),
            shape = RoundedRectangle(28.dp),
            colors = ButtonDefaults.buttonColors(containerColor = SystemColors.Indigo)
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.test_listening_btn_retry_new_words), fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.White)
        }
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedButton(
            onClick = onRestart,
            modifier = Modifier.fillMaxWidth(0.8f).height(56.dp),
            shape = RoundedRectangle(28.dp)
        ) {
            Text(stringResource(R.string.test_listening_btn_back_to_levels), fontSize = 16.sp)
        }
        Spacer(modifier = Modifier.height(24.dp))
        TextButton(onClick = onBack) {
            Text(stringResource(R.string.test_common_btn_exit_workshop), color = textColor)
        }
    }
}
