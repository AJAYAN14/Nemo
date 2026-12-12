package com.jian.nemo.feature.settings

import com.jian.nemo.feature.settings.R
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.History
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.sp
import com.jian.nemo.core.ui.component.common.CommonHeader
import com.jian.nemo.core.ui.component.liquid.LiquidButton
import com.jian.nemo.core.ui.component.liquid.ColoredLiquidGlassButton
import com.jian.nemo.core.ui.component.liquid.FrostedLiquidGlassButton
import com.jian.nemo.core.designsystem.shape.Capsule
import com.jian.nemo.core.designsystem.theme.SettingsPalette
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import com.jian.nemo.core.ui.modifier.softCardShadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.jian.nemo.core.data.manager.BackupInfo
import com.jian.nemo.core.ui.component.common.NemoSnackbar
import com.jian.nemo.core.ui.component.common.NemoSnackbarType
import com.jian.nemo.core.ui.component.animation.NemoChasingDotsLoader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.jian.nemo.feature.settings.components.RestoreStrategyDialog
import com.jian.nemo.feature.settings.components.RestorePreviewDialog
import com.jian.nemo.feature.settings.components.RestoreSuccessDialog

import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Brush

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun CloudBackupHistoryScreen(
    onNavigateBack: () -> Unit,
    isFromLogin: Boolean = false,
    onSkipRestore: (() -> Unit)? = null,
    onRestoreSuccess: (() -> Unit)? = null,
    viewModel: SettingsViewModel = hiltViewModel(),
    isEmbedded: Boolean = false
) {
    val uiState by viewModel.uiState.collectAsState()

    var snackbarVisible by remember { mutableStateOf(false) }
    var snackbarMessage by remember { mutableStateOf("") }
    var snackbarType by remember { mutableStateOf(NemoSnackbarType.INFO) }

    val statusFailed = stringResource(R.string.settings_backup_status_failed)
    val statusError = stringResource(R.string.settings_backup_status_error)
    val statusImportSuccess = stringResource(R.string.settings_backup_status_import_success)

    LaunchedEffect(uiState.toastMessage, isEmbedded) {
        if (isEmbedded) return@LaunchedEffect
        uiState.toastMessage?.let {
            val isSuccess = !it.contains(statusFailed) && !it.contains(statusError)
            val isRestoreSuccess = isSuccess && it.contains(statusImportSuccess)
            // 若为恢复成功，由专用的沉浸式结算弹窗展示，无需重复弹出顶部轻量 Snackbar
            if (!isRestoreSuccess) {
                snackbarMessage = it
                snackbarType = if (isSuccess) NemoSnackbarType.SUCCESS else NemoSnackbarType.ERROR
                snackbarVisible = true
            }
            viewModel.onEvent(SettingsEvent.ClearToast)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.onEvent(SettingsEvent.ShowCloudBackupList(showRefreshToast = false))
    }

    val statusBarHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val isDictionaryPreparing = !uiState.isDictionaryReady || uiState.isDictionarySyncing
    val backdrop = rememberLayerBackdrop()
    val backgroundColor = MaterialTheme.colorScheme.background

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
    ) {
        // 1. 底层滚动内容（被 backdrop 采样源录制）
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop)
                .background(backgroundColor),
            contentAlignment = Alignment.TopCenter
        ) {
            // 如果是从登录页面首次进入且词库仍在同步中，展示全屏准备状态
            if (isFromLogin && isDictionaryPreparing && uiState.cloudBackupList.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            top = statusBarHeight + 110.dp,
                            bottom = navBarBottom + 80.dp
                        )
                        .padding(horizontal = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    NemoChasingDotsLoader()
                    Spacer(modifier = Modifier.height(24.dp))
                    Text(
                        text = stringResource(R.string.settings_backup_preparing_dict_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.settings_backup_preparing_dict_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else if ((uiState.isLoading || uiState.isCloudSyncing) && uiState.cloudBackupList.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = statusBarHeight + (if (isFromLogin) 110.dp else 60.dp), bottom = navBarBottom),
                    contentAlignment = Alignment.Center
                ) {
                    NemoChasingDotsLoader()
                }
            } else if (uiState.cloudBackupList.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = statusBarHeight + (if (isFromLogin) 110.dp else 60.dp), bottom = navBarBottom)
                ) {
                    EmptyBackupState()
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 740.dp)
                        .fillMaxSize(),
                    contentPadding = if (isFromLogin) {
                        PaddingValues(
                            start = 24.dp,
                            end = 24.dp,
                            top = statusBarHeight + 110.dp,
                            bottom = navBarBottom + 80.dp
                        )
                    } else {
                        PaddingValues(
                            start = 20.dp,
                            end = 20.dp,
                            top = statusBarHeight + 60.dp + 16.dp,
                            bottom = navBarBottom + if (isEmbedded) 104.dp else 24.dp
                        )
                    },
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 词库准备中提示条
                    if (isDictionaryPreparing) {
                        item(key = "dictionary_syncing_banner") {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.8f),
                                shape = RoundedRectangle(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = stringResource(R.string.settings_backup_preparing_dict_banner),
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }
                    }

                    itemsIndexed(uiState.cloudBackupList, key = { _, backup -> backup.fileName }) { index, backup ->
                        BackupItemCard(
                            backup = backup,
                            isLatest = isFromLogin && index == 0,
                            isRestoreEnabled = !isDictionaryPreparing,
                            modifier = Modifier.animateItem(),
                            onRestoreClicked = { 
                                viewModel.onEvent(SettingsEvent.SelectRestoreFile(backup.fileName))
                            }
                        )
                    }

                    if (isFromLogin) {
                        item(key = "bottom_floating_spacer") {
                            Spacer(modifier = Modifier.height(100.dp))
                        }
                    }
                }
            }
            // 恢复策略选择弹窗留在这里处理
            if (uiState.showRestoreStrategyDialog && uiState.pendingRestoreFileName != null) {
                RestoreStrategyDialog(
                    fileName = uiState.pendingRestoreFileName!!,
                    onConfirm = { strategy ->
                        viewModel.onEvent(SettingsEvent.RestoreFromCloud(uiState.pendingRestoreFileName!!, strategy))
                    },
                    onDismiss = {
                        viewModel.onEvent(SettingsEvent.CancelRestore)
                    }
                )
            }
            
            if (uiState.restorePreview != null) {
                RestorePreviewDialog(
                    preview = uiState.restorePreview!!,
                    onConfirm = { viewModel.onEvent(SettingsEvent.ConfirmRestore) },
                    onDismiss = { viewModel.onEvent(SettingsEvent.CancelRestorePreview) }
                )
            }

            if (uiState.restoreSuccessMessage != null) {
                RestoreSuccessDialog(
                    message = uiState.restoreSuccessMessage!!,
                    isFromLogin = isFromLogin,
                    onConfirm = {
                        viewModel.onEvent(SettingsEvent.ClearRestoreSuccess)
                        if (isFromLogin && onRestoreSuccess != null) {
                            onRestoreSuccess()
                        }
                    },
                    onDismiss = {
                        viewModel.onEvent(SettingsEvent.ClearRestoreSuccess)
                    }
                )
            }

            if (!isEmbedded && uiState.importProgress != null) {
                com.jian.nemo.feature.settings.components.DataImportProgressDialog(
                    progress = uiState.importProgress!!,
                    onRetryCloudSync = { viewModel.onEvent(SettingsEvent.RetryImportCloudSync) },
                    onDone = {
                        viewModel.onEvent(SettingsEvent.DismissImportProgress)
                        if (isFromLogin && onRestoreSuccess != null) {
                            onRestoreSuccess()
                        }
                    },
                    onDismiss = { viewModel.onEvent(SettingsEvent.DismissImportProgress) }
                )
            }
        }

        // 2. 悬浮顶栏与液态玻璃按钮（带柔和垂直渐变保护遮罩，读取 backdrop）
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            backgroundColor.copy(alpha = 0.95f),
                            backgroundColor.copy(alpha = 0.75f),
                            backgroundColor.copy(alpha = 0.35f),
                            backgroundColor.copy(alpha = 0f)
                        )
                    )
                )
                .padding(bottom = 8.dp)
        ) {
            val isRefreshing = uiState.isLoading || uiState.isCloudSyncing
            val infiniteTransition = rememberInfiniteTransition(label = "refresh_spin")
            val rotation by if (isRefreshing) {
                infiniteTransition.animateFloat(
                    initialValue = 0f,
                    targetValue = 360f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(1000, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart
                    ),
                    label = "rotation"
                )
            } else {
                remember { mutableStateOf(0f) }
            }

            if (isFromLogin) {
                // 首次启动 / 登录引导模式下的沉浸式向导顶栏 (Hero Header)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(start = 24.dp, end = 20.dp, top = 8.dp, bottom = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = RoundedRectangle(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                modifier = Modifier.padding(bottom = 6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Cloud,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.settings_backup_cloud_sync_tag),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            Text(
                                text = stringResource(R.string.settings_backup_restore_archive_title),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 24.sp
                                ),
                                color = MaterialTheme.colorScheme.onBackground
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = stringResource(R.string.settings_backup_restore_archive_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        FrostedLiquidGlassButton(
                            onClick = {
                                if (!isRefreshing) {
                                    viewModel.onEvent(SettingsEvent.ShowCloudBackupList(showRefreshToast = true))
                                }
                            },
                            backdrop = backdrop,
                            shape = CircleShape,
                            contentPadding = PaddingValues(0.dp),
                            isInteractive = true,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = com.jian.nemo.core.designsystem.R.drawable.ic_refresh_wght700),
                                contentDescription = stringResource(R.string.settings_backup_btn_refresh_list),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .size(30.dp)
                                    .graphicsLayer { rotationZ = rotation }
                            )
                        }
                    }
                }
            } else {
                // 从设置页进入的二级管理模式：保留左侧返回键
                CommonHeader(
                    title = stringResource(R.string.settings_backup_history_title),
                    onBack = onNavigateBack,
                    backgroundColor = Color.Transparent,
                    backdrop = backdrop,
                    backButtonSize = 48.dp,
                    showBackButton = !isEmbedded,
                    actions = {
                        FrostedLiquidGlassButton(
                            onClick = {
                                if (!isRefreshing) {
                                    viewModel.onEvent(SettingsEvent.ShowCloudBackupList(showRefreshToast = true))
                                }
                            },
                            backdrop = backdrop,
                            shape = CircleShape,
                            contentPadding = PaddingValues(0.dp),
                            isInteractive = true,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = com.jian.nemo.core.designsystem.R.drawable.ic_refresh_wght700),
                                contentDescription = stringResource(R.string.settings_backup_btn_refresh_list),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .size(30.dp)
                                    .graphicsLayer { rotationZ = rotation }
                            )
                        }
                    }
                )
            }
        }

        // ===== 悬浮跳过按钮 (Floating Overlay - 1:1 对标 Demo 项目标准规范) =====
        // 恢复进行中(isCloudSyncing)或已弹出成功弹窗(restoreSuccessMessage != null)时隐藏，避免语义冲突与并发误触
        if (isFromLogin && !uiState.isCloudSyncing && uiState.restoreSuccessMessage == null && uiState.importProgress == null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 16.dp)
            ) {
                ColoredLiquidGlassButton(
                    onClick = { onSkipRestore?.invoke() ?: onNavigateBack() },
                    backdrop = backdrop,
                    tint = SettingsPalette.BackupGlassTint,
                    shape = Capsule(),
                    isInteractive = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Text(
                        text = stringResource(R.string.settings_backup_btn_skip_restore),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            }
        }

        if (!isEmbedded) {
            NemoSnackbar(
                message = snackbarMessage,
                visible = snackbarVisible,
                type = snackbarType,
                onDismiss = { snackbarVisible = false },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = statusBarHeight + 8.dp)
            )
        }
    }
}

@Composable
private fun EmptyBackupState() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.History,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.size(80.dp)
        )
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = stringResource(R.string.settings_backup_empty_title),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.settings_backup_empty_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun BackupItemCard(
    backup: BackupInfo,
    isLatest: Boolean = false,
    isRestoreEnabled: Boolean = true,
    modifier: Modifier = Modifier,
    onRestoreClicked: () -> Unit
) {
    val dateFormatPattern = stringResource(R.string.settings_backup_format_datetime)
    val formatter = SimpleDateFormat(dateFormatPattern, Locale.getDefault())
    val dateString = formatter.format(Date(backup.createdAt))
    val sizeKb = String.format("%.1f", backup.sizeBytes / 1024f)

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .softCardShadow(borderRadius = 16.dp, isDark = isDark),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedRectangle(16.dp),
        border = if (isLatest) {
            androidx.compose.foundation.BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
        } else null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = dateString,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (isLatest) {
                        Surface(
                            shape = RoundedRectangle(6.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = stringResource(R.string.settings_backup_tag_latest),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.settings_backup_format_size, sizeKb),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            
            FilledTonalIconButton(
                onClick = onRestoreClicked,
                enabled = isRestoreEnabled,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = if (isRestoreEnabled) 0.12f else 0.04f),
                    contentColor = MaterialTheme.colorScheme.primary,
                    disabledContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f),
                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.CloudDownload,
                    contentDescription = if (isRestoreEnabled) stringResource(R.string.settings_backup_cd_restore) else stringResource(R.string.settings_backup_cd_restore_disabled)
                )
            }
        }
    }
}
