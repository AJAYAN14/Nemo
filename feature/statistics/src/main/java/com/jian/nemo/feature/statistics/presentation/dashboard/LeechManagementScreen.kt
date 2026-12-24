package com.jian.nemo.feature.statistics.presentation.dashboard

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.jian.nemo.core.ui.component.surface.NemoSegmentedControl
import com.jian.nemo.core.ui.component.common.TopProgressiveBlurContainer
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jian.nemo.core.designsystem.shape.Capsule
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import com.jian.nemo.core.designsystem.theme.SystemColors
import com.jian.nemo.core.designsystem.theme.screenBackground
import com.jian.nemo.core.domain.model.Grammar
import com.jian.nemo.core.domain.model.Word
import com.jian.nemo.core.domain.repository.SettingIconStyle
import com.jian.nemo.core.ui.component.animation.NemoChasingDotsLoader
import com.jian.nemo.core.ui.component.common.CommonHeader
import com.jian.nemo.core.ui.compositionlocal.LocalSettingIconStyle
import com.jian.nemo.core.ui.modifier.softCardShadow
import com.jian.nemo.core.ui.modifier.softShadow
import com.jian.nemo.feature.statistics.R

/**
 * 复学清单 (Leech Management)
 */
@Composable
fun LeechManagementScreen(
    onBack: () -> Unit,
    onNavigateToWordDetail: (Int) -> Unit = {},
    onNavigateToGrammarDetail: (Int) -> Unit = {},
    viewModel: LeechManagementViewModel = hiltViewModel(),
    isEmbedded: Boolean = false
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val backgroundColor = MaterialTheme.colorScheme.screenBackground
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LaunchedEffect(uiState.successMessage, uiState.error) {
        uiState.successMessage?.let {
            snackbarHostState.showSnackbar(message = it, withDismissAction = true)
            viewModel.onEvent(LeechEvent.ClearMessages)
        }
        uiState.error?.let {
            snackbarHostState.showSnackbar(message = it, withDismissAction = true)
            viewModel.onEvent(LeechEvent.ClearMessages)
        }
    }

    CompositionLocalProvider(LocalSettingIconStyle provides uiState.settingIconStyle) {
        val wordAccentColor = SystemColors.Orange
        val grammarAccentColor = SystemColors.Green

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundColor)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(backgroundColor)
                    .padding(
                        top = statusBarTop + 60.dp + 16.dp,
                        bottom = navBarBottom + if (isEmbedded) 104.dp else 24.dp
                    )
            ) {
                // 一体式胶囊分段选择器
                LeechCapsuleSelector(
                    selectedTab = uiState.selectedTab,
                    wordCount = uiState.skippedWords.size,
                    grammarCount = uiState.skippedGrammars.size,
                    wordAccentColor = wordAccentColor,
                    grammarAccentColor = grammarAccentColor,
                    onTabSelected = { tab -> viewModel.onEvent(LeechEvent.TabChanged(tab)) },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Content Area
                if (uiState.isLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        NemoChasingDotsLoader()
                    }
                } else {
                    AnimatedContent(
                        targetState = uiState.selectedTab,
                        transitionSpec = {
                            fadeIn(animationSpec = spring(stiffness = Spring.StiffnessLow)) togetherWith
                                    fadeOut(animationSpec = spring(stiffness = Spring.StiffnessLow))
                        },
                        label = "LeechListTransition"
                    ) { targetTab ->
                        when (targetTab) {
                            LeechTab.Word -> {
                                LeechList(
                                    items = uiState.skippedWords,
                                    emptyTitle = stringResource(R.string.stats_leech_empty_words_title),
                                    emptySubtitle = stringResource(R.string.stats_leech_empty_words_desc),
                                    onItemKey = { it.id },
                                    accentColor = wordAccentColor,
                                    itemContent = { word, onRecover ->
                                        LeechWordCard(
                                            word = word,
                                            tagColor = wordAccentColor,
                                            onRecover = onRecover,
                                            onClick = { onNavigateToWordDetail(word.id) }
                                        )
                                    },
                                    onRecover = { id -> viewModel.onEvent(LeechEvent.RecoverWord(id)) }
                                )
                            }
                            LeechTab.Grammar -> {
                                LeechList(
                                    items = uiState.skippedGrammars,
                                    emptyTitle = stringResource(R.string.stats_leech_empty_grammars_title),
                                    emptySubtitle = stringResource(R.string.stats_leech_empty_grammars_desc),
                                    onItemKey = { it.id },
                                    accentColor = grammarAccentColor,
                                    itemContent = { grammar, onRecover ->
                                        LeechGrammarCard(
                                            grammar = grammar,
                                            tagColor = grammarAccentColor,
                                            onRecover = onRecover,
                                            onClick = { onNavigateToGrammarDetail(grammar.id) }
                                        )
                                    },
                                    onRecover = { id -> viewModel.onEvent(LeechEvent.RecoverGrammar(id)) }
                                )
                            }
                        }
                    }
                }
            }

            TopProgressiveBlurContainer(
                backgroundColor = backgroundColor,
                bottomPadding = 8.dp,
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                CommonHeader(
                    title = stringResource(R.string.stats_leech_title_screen),
                    onBack = onBack,
                    backgroundColor = Color.Transparent,
                    backButtonSize = 48.dp,
                    showBackButton = !isEmbedded
                )
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .padding(bottom = navBarBottom + if (isEmbedded) 104.dp else 16.dp)
            )
        }
    }
}

/**
 * 一体式滑动胶囊分段选择器
 */
@Composable
private fun LeechCapsuleSelector(
    selectedTab: LeechTab,
    wordCount: Int,
    grammarCount: Int,
    wordAccentColor: Color,
    grammarAccentColor: Color,
    onTabSelected: (LeechTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val wordLabel = stringResource(
        R.string.stats_leech_tab_count_format,
        stringResource(R.string.stats_leech_tab_words),
        wordCount,
    )
    val grammarLabel = stringResource(
        R.string.stats_leech_tab_count_format,
        stringResource(R.string.stats_leech_tab_grammars),
        grammarCount,
    )
    val items = remember(wordLabel, grammarLabel) {
        listOf(
            LeechTab.Word to wordLabel,
            LeechTab.Grammar to grammarLabel,
        )
    }

    NemoSegmentedControl(
        items = items,
        selected = selectedTab,
        onSelected = { tab ->
            if (tab != selectedTab) {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                onTabSelected(tab)
            }
        },
        modifier = modifier.fillMaxWidth(),
        height = 46.dp,
    )
}

/**
 * 通用复学列表
 */
@Composable
private fun <T> LeechList(
    items: List<T>,
    emptyTitle: String,
    emptySubtitle: String,
    onItemKey: (T) -> Int,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    itemContent: @Composable (T, () -> Unit) -> Unit,
    onRecover: (Int) -> Unit
) {
    if (items.isEmpty()) {
        EmptyLeechView(
            title = emptyTitle,
            subtitle = emptySubtitle,
            accentColor = accentColor
        )
    } else {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(
                items = items,
                key = { onItemKey(it) }
            ) { item ->
                var isVisible by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) { isVisible = true }

                AnimatedVisibility(
                    visible = isVisible,
                    enter = slideInVertically { it / 2 } + fadeIn(),
                    exit = slideOutVertically() + fadeOut()
                ) {
                    itemContent(item) { onRecover(onItemKey(item)) }
                }
            }
        }
    }
}

/**
 * 单词卡片
 */
@Composable
private fun LeechWordCard(
    word: Word,
    tagColor: Color = MaterialTheme.colorScheme.primary,
    onRecover: () -> Unit,
    onClick: () -> Unit = {}
) {
    LeechItemCardBase(
        title = word.japanese,
        subtitle = "${word.hiragana ?: ""} ${word.chinese}",
        tagColor = tagColor,
        onRecover = onRecover,
        onClick = onClick
    )
}

/**
 * 语法卡片
 */
@Composable
private fun LeechGrammarCard(
    grammar: Grammar,
    tagColor: Color = MaterialTheme.colorScheme.primary,
    onRecover: () -> Unit,
    onClick: () -> Unit = {}
) {
    LeechItemCardBase(
        title = grammar.grammar,
        subtitle = grammar.getFirstExplanation(),
        tagColor = tagColor,
        onRecover = onRecover,
        onClick = onClick
    )
}

/**
 * 基础卡片 UI
 */
@Composable
private fun LeechItemCardBase(
    title: String,
    subtitle: String,
    tagColor: Color,
    onRecover: () -> Unit,
    onClick: () -> Unit = {}
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val containerColor = if (isDark) MaterialTheme.colorScheme.surfaceContainer else Color.White
    val contentColor = MaterialTheme.colorScheme.onSurface

    var isRecovering by remember { mutableStateOf(false) }

    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .softCardShadow(borderRadius = 24.dp, isDark = isDark),
        shape = RoundedRectangle(24.dp),
        color = containerColor,
        contentColor = contentColor
    ) {
        Row(
            modifier = Modifier
                .padding(20.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(36.dp)
                    .background(tagColor, CircleShape)
            )

            Spacer(modifier = Modifier.width(20.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = contentColor
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }

            // 单容器计算属性架构：紧凑级 36dp 底块搭配 24dp 图标 (严格 2:3 黄金比例)
            val iconStyle = LocalSettingIconStyle.current
            val isSoftTranslucent = (iconStyle == SettingIconStyle.SOFT_TRANSLUCENT)
            val containerBg = if (isSoftTranslucent) tagColor.copy(alpha = 0.15f) else tagColor
            val iconTint = if (isSoftTranslucent) tagColor else Color.White

            IconButton(
                onClick = {
                    isRecovering = true
                    onRecover()
                },
                enabled = !isRecovering,
                modifier = Modifier
                    .size(36.dp)
                    .background(containerBg, CircleShape)
            ) {
                if (isRecovering) {
                    NemoChasingDotsLoader(size = 20.dp)
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Restore,
                        contentDescription = stringResource(R.string.stats_leech_btn_recover),
                        tint = iconTint,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

/**
 * 空状态视图 (单容器计算属性 + 情感化占位容器)
 */
@Composable
private fun EmptyLeechView(
    title: String,
    subtitle: String,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    val iconStyle = LocalSettingIconStyle.current
    val isSoftTranslucent = (iconStyle == SettingIconStyle.SOFT_TRANSLUCENT)
    val containerBg = if (isSoftTranslucent) accentColor.copy(alpha = 0.15f) else accentColor.copy(alpha = 0.2f)

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .background(containerBg, RoundedRectangle(28.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(56.dp),
                    tint = accentColor
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                maxLines = 2,
                modifier = Modifier.padding(horizontal = 32.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}
