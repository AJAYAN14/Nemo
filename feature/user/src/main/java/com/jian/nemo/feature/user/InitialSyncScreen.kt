package com.jian.nemo.feature.user

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import com.jian.nemo.core.designsystem.theme.SystemColors
import com.jian.nemo.core.designsystem.theme.UserPalette
import com.jian.nemo.core.ui.component.animation.NemoChasingDotsLoader
import com.jian.nemo.core.ui.component.liquid.ColoredLiquidGlassButton
import com.jian.nemo.core.ui.component.liquid.FrostedLiquidGlassButton
import com.jian.nemo.feature.user.component.KanaWaveBackground
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop

@Composable
fun InitialSyncScreen(
    onSyncReady: () -> Unit,
    onLogoutSuccess: () -> Unit,
    viewModel: InitialSyncViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var hasNavigated by remember { mutableStateOf(false) }

    BackHandler(enabled = true) {}

    LaunchedEffect(uiState.stage) {
        if (uiState.stage == InitialSyncStage.READY && !hasNavigated) {
            hasNavigated = true
            onSyncReady()
        }
    }

    InitialSyncContent(
        uiState = uiState,
        onRetry = { if (!uiState.isLoggingOut) viewModel.retry() },
        onLogout = { if (!uiState.isLoggingOut) viewModel.logout(onLogoutSuccess) }
    )
}

@Composable
internal fun InitialSyncContent(
    uiState: InitialSyncUiState,
    onRetry: () -> Unit,
    onLogout: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val backdrop = rememberLayerBackdrop()
    val isPreview = LocalInspectionMode.current

    val pageBgColor = if (isDark) UserPalette.AuthBgDark else UserPalette.AuthBgLight
    val titleTextColor = if (isDark) Color.White else UserPalette.TextSlate900
    val descTextColor = if (isDark) Color.White.copy(alpha = 0.65f) else UserPalette.TextSlate500
    val primaryTint = if (isDark) UserPalette.PrimaryGlassTintDark else UserPalette.PrimaryGlassTintLight
    val secondaryBtnText = if (isDark) Color.White.copy(alpha = 0.90f) else UserPalette.TextSlate900
    val warningColor = if (isDark) SystemColors.OrangeDark else SystemColors.Orange
    val successColor = if (isDark) SystemColors.GreenDark else SystemColors.Green

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(pageBgColor)
    ) {
        if (!isPreview) {
            KanaWaveBackground(
                isDark = isDark,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
                    .align(Alignment.TopCenter)
                    .layerBackdrop(backdrop)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            AnimatedContent(
                targetState = uiState.stage,
                transitionSpec = {
                    fadeIn(tween(260)) togetherWith fadeOut(tween(180))
                },
                label = "InitialSyncStageAnimation",
                modifier = Modifier
                    .widthIn(max = 500.dp)
                    .fillMaxWidth()
            ) { stage ->
                val isFailed = stage == InitialSyncStage.FAILED_DICTIONARY ||
                    stage == InitialSyncStage.FAILED_USER_DATA

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (isFailed) {
                        Surface(
                            shape = CircleShape,
                            color = warningColor.copy(alpha = if (isDark) 0.16f else 0.10f),
                            border = BorderStroke(1.dp, warningColor.copy(alpha = 0.28f)),
                            modifier = Modifier.size(72.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudOff,
                                    contentDescription = null,
                                    tint = warningColor,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                    } else {
                        NemoChasingDotsLoader(
                            size = 56.dp,
                            color = primaryTint
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    val titleText = when (stage) {
                        InitialSyncStage.PREPARING_DICTIONARY ->
                            stringResource(R.string.user_initial_sync_preparing_dict_title)
                        InitialSyncStage.SYNCING_USER_DATA,
                        InitialSyncStage.READY ->
                            stringResource(R.string.user_initial_sync_syncing_user_title)
                        InitialSyncStage.FAILED_DICTIONARY ->
                            stringResource(R.string.user_initial_sync_failed_dict_title)
                        InitialSyncStage.FAILED_USER_DATA ->
                            stringResource(R.string.user_initial_sync_failed_user_title)
                    }

                    val descText = when (stage) {
                        InitialSyncStage.PREPARING_DICTIONARY ->
                            stringResource(R.string.user_initial_sync_preparing_dict_desc)
                        InitialSyncStage.SYNCING_USER_DATA,
                        InitialSyncStage.READY ->
                            stringResource(R.string.user_initial_sync_syncing_user_desc)
                        InitialSyncStage.FAILED_DICTIONARY ->
                            stringResource(R.string.user_initial_sync_failed_dict_desc)
                        InitialSyncStage.FAILED_USER_DATA ->
                            stringResource(R.string.user_initial_sync_failed_user_desc)
                    }

                    Text(
                        text = titleText,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = titleTextColor,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = descText,
                        fontSize = 14.sp,
                        color = descTextColor,
                        textAlign = TextAlign.Center,
                        lineHeight = 21.sp
                    )

                    Spacer(modifier = Modifier.height(28.dp))

                    val isDictDone = stage == InitialSyncStage.SYNCING_USER_DATA ||
                        stage == InitialSyncStage.FAILED_USER_DATA ||
                        stage == InitialSyncStage.READY
                    val isUserDone = stage == InitialSyncStage.READY

                    SyncProgressStepCard(
                        dictLabel = stringResource(R.string.user_initial_sync_step_dict),
                        userLabel = stringResource(R.string.user_initial_sync_step_user),
                        isDictDone = isDictDone,
                        isUserDone = isUserDone,
                        isDark = isDark,
                        titleColor = titleTextColor,
                        descColor = descTextColor,
                        successColor = successColor,
                        activeColor = primaryTint
                    )
                }
            }

            val isFailed = uiState.stage == InitialSyncStage.FAILED_DICTIONARY ||
                uiState.stage == InitialSyncStage.FAILED_USER_DATA

            if (isFailed) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 500.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ColoredLiquidGlassButton(
                        onClick = onRetry,
                        backdrop = backdrop,
                        tint = primaryTint,
                        isInteractive = !uiState.isLoggingOut,
                        shape = RoundedRectangle(16.dp),
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.user_initial_sync_btn_retry),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                    }

                    FrostedLiquidGlassButton(
                        onClick = onLogout,
                        backdrop = backdrop,
                        isInteractive = !uiState.isLoggingOut,
                        shape = RoundedRectangle(16.dp),
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            if (uiState.isLoggingOut) {
                                NemoChasingDotsLoader(size = 22.dp, color = secondaryBtnText)
                            } else {
                                Text(
                                    text = stringResource(R.string.user_initial_sync_btn_logout),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = secondaryBtnText
                                )
                            }
                        }
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(120.dp))
            }
        }
    }
}

@Composable
private fun SyncProgressStepCard(
    dictLabel: String,
    userLabel: String,
    isDictDone: Boolean,
    isUserDone: Boolean,
    isDark: Boolean,
    titleColor: Color,
    descColor: Color,
    successColor: Color,
    activeColor: Color
) {
    val cardColor = if (isDark) {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f)
    } else {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
    }
    val borderColor = if (isDark) {
        Color.White.copy(alpha = 0.08f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    }

    Surface(
        shape = RoundedRectangle(16.dp),
        color = cardColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SyncStepBadge(
                label = dictLabel,
                isDone = isDictDone,
                isActive = !isDictDone,
                titleColor = titleColor,
                descColor = descColor,
                successColor = successColor,
                activeColor = activeColor
            )
            SyncStepBadge(
                label = userLabel,
                isDone = isUserDone,
                isActive = isDictDone && !isUserDone,
                titleColor = titleColor,
                descColor = descColor,
                successColor = successColor,
                activeColor = activeColor
            )
        }
    }
}

@Composable
private fun SyncStepBadge(
    label: String,
    isDone: Boolean,
    isActive: Boolean,
    titleColor: Color,
    descColor: Color,
    successColor: Color,
    activeColor: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = if (isDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = when {
                isDone -> successColor
                isActive -> activeColor
                else -> descColor
            },
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = if (isActive || isDone) FontWeight.SemiBold else FontWeight.Normal,
            color = if (isActive || isDone) titleColor else descColor
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun InitialSyncSyncingPreview() {
    InitialSyncContent(
        uiState = InitialSyncUiState(stage = InitialSyncStage.SYNCING_USER_DATA),
        onRetry = {},
        onLogout = {}
    )
}

@Preview(showBackground = true)
@Composable
private fun InitialSyncFailedPreview() {
    InitialSyncContent(
        uiState = InitialSyncUiState(stage = InitialSyncStage.FAILED_USER_DATA),
        onRetry = {},
        onLogout = {}
    )
}
