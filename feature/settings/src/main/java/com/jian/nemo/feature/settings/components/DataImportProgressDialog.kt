package com.jian.nemo.feature.settings.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import com.jian.nemo.core.designsystem.theme.SettingsPalette
import com.jian.nemo.core.designsystem.theme.SystemColors
import com.jian.nemo.core.designsystem.theme.TestResultPalette
import com.jian.nemo.core.domain.repository.DataImportProgress
import com.jian.nemo.core.domain.repository.DataImportStage
import com.jian.nemo.core.ui.component.animation.NemoChasingDotsLoader
import com.jian.nemo.core.ui.component.dialog.NemoWindowBlurBehind
import com.jian.nemo.feature.settings.R

@Composable
fun DataImportProgressDialog(
    progress: DataImportProgress,
    onRetryCloudSync: () -> Unit,
    onDone: () -> Unit,
    onDismiss: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val dialogBgColor = if (isDark) SettingsPalette.DialogBgDark else Color.White
    val cardBgColor = if (isDark) SettingsPalette.DialogCardBgDark else SettingsPalette.DialogCardBgLight
    val successGreen = if (isDark) TestResultPalette.CorrectCardContentDark else TestResultPalette.CorrectCardContentLight
    val warningColor = if (isDark) SystemColors.OrangeDark else SystemColors.Orange
    val errorColor = MaterialTheme.colorScheme.error
    val primaryColor = MaterialTheme.colorScheme.primary

    val stage = progress.stage
    val isInProgress = stage == DataImportStage.PARSING ||
        stage == DataImportStage.WRITING_LOCAL ||
        stage == DataImportStage.SYNCING_CLOUD
    val canDismiss = !isInProgress

    Dialog(
        onDismissRequest = {
            if (canDismiss) {
                onDismiss()
            }
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = true,
            decorFitsSystemWindows = true,
            dismissOnBackPress = canDismiss,
            dismissOnClickOutside = false
        )
    ) {
        NemoWindowBlurBehind(dimAmount = 0.25f)

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            shape = RoundedRectangle(24.dp),
            color = dialogBgColor,
            shadowElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when (stage) {
                    DataImportStage.SUCCESS -> {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .background(successGreen.copy(alpha = 0.14f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = successGreen,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                    DataImportStage.LOCAL_FAILED -> {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .background(errorColor.copy(alpha = 0.12f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = errorColor,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                    DataImportStage.CLOUD_SYNC_FAILED -> {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .background(warningColor.copy(alpha = 0.14f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudOff,
                                contentDescription = null,
                                tint = warningColor,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                    else -> {
                        NemoChasingDotsLoader(
                            size = 48.dp,
                            color = primaryColor
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                val titleText = when (stage) {
                    DataImportStage.PARSING -> stringResource(R.string.settings_import_dialog_title_parsing)
                    DataImportStage.WRITING_LOCAL -> stringResource(R.string.settings_import_dialog_title_writing)
                    DataImportStage.SYNCING_CLOUD -> stringResource(R.string.settings_import_dialog_title_syncing)
                    DataImportStage.SUCCESS -> stringResource(R.string.settings_import_dialog_title_success)
                    DataImportStage.LOCAL_FAILED -> stringResource(R.string.settings_import_dialog_title_local_failed)
                    DataImportStage.CLOUD_SYNC_FAILED -> stringResource(R.string.settings_import_dialog_title_cloud_failed)
                }

                Text(
                    text = titleText,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                val descText = when (stage) {
                    DataImportStage.PARSING -> stringResource(R.string.settings_import_dialog_desc_parsing)
                    DataImportStage.WRITING_LOCAL -> stringResource(R.string.settings_import_dialog_desc_writing)
                    DataImportStage.SYNCING_CLOUD -> stringResource(R.string.settings_import_dialog_desc_syncing)
                    DataImportStage.SUCCESS -> stringResource(R.string.settings_import_dialog_desc_success)
                    DataImportStage.CLOUD_SYNC_FAILED -> stringResource(R.string.settings_import_dialog_desc_cloud_failed)
                    DataImportStage.LOCAL_FAILED -> null
                }

                if (descText != null) {
                    Text(
                        text = descText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        lineHeight = 19.sp
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }

                if (isInProgress) {
                    ImportStepRow(
                        stage = stage,
                        cardBgColor = cardBgColor,
                        successColor = successGreen,
                        activeColor = primaryColor
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    val hasTotal = progress.totalItems > 0
                    if (hasTotal) {
                        val fraction = (progress.completedItems.toFloat() / progress.totalItems.toFloat()).coerceIn(0f, 1f)
                        LinearProgressIndicator(
                            progress = { fraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedRectangle(3.dp)),
                            color = primaryColor,
                            trackColor = primaryColor.copy(alpha = 0.14f),
                            strokeCap = StrokeCap.Round
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        val progressText = if (stage == DataImportStage.SYNCING_CLOUD) {
                            stringResource(
                                R.string.settings_import_dialog_format_upload_progress,
                                progress.completedItems,
                                progress.totalItems
                            )
                        } else {
                            stringResource(
                                R.string.settings_import_dialog_format_progress,
                                progress.completedItems,
                                progress.totalItems
                            )
                        }
                        Text(
                            text = progressText,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = primaryColor
                        )
                    } else {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedRectangle(3.dp)),
                            color = primaryColor,
                            trackColor = primaryColor.copy(alpha = 0.14f),
                            strokeCap = StrokeCap.Round
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = stringResource(R.string.settings_import_dialog_hint_do_not_close),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        textAlign = TextAlign.Center
                    )
                }

                if (!progress.summaryMessage.isNullOrBlank() &&
                    (stage == DataImportStage.SUCCESS || stage == DataImportStage.CLOUD_SYNC_FAILED)
                ) {
                    Surface(
                        shape = RoundedRectangle(14.dp),
                        color = cardBgColor,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = progress.summaryMessage!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = 19.sp,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                if (!progress.errorReason.isNullOrBlank() &&
                    (stage == DataImportStage.LOCAL_FAILED || stage == DataImportStage.CLOUD_SYNC_FAILED)
                ) {
                    val accentColor = if (stage == DataImportStage.LOCAL_FAILED) errorColor else warningColor
                    Surface(
                        shape = RoundedRectangle(14.dp),
                        color = accentColor.copy(alpha = if (isDark) 0.16f else 0.08f),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = stringResource(R.string.settings_import_dialog_label_reason),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = accentColor
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = progress.errorReason!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                lineHeight = 18.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(18.dp))
                }

                when (stage) {
                    DataImportStage.SUCCESS -> {
                        Button(
                            onClick = onDone,
                            shape = RoundedRectangle(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = primaryColor,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(vertical = 14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = stringResource(R.string.settings_import_dialog_btn_done),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
                    DataImportStage.CLOUD_SYNC_FAILED -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onRetryCloudSync,
                                shape = RoundedRectangle(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = primaryColor,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(vertical = 14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.settings_import_dialog_btn_retry_sync),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                                )
                            }
                            OutlinedButton(
                                onClick = onDismiss,
                                shape = RoundedRectangle(14.dp),
                                contentPadding = PaddingValues(vertical = 12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_import_dialog_btn_close),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                    DataImportStage.LOCAL_FAILED -> {
                        Button(
                            onClick = onDismiss,
                            shape = RoundedRectangle(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            ),
                            contentPadding = PaddingValues(vertical = 14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = stringResource(R.string.settings_import_dialog_btn_close),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
                    else -> Unit
                }
            }
        }
    }
}

@Composable
private fun ImportStepRow(
    stage: DataImportStage,
    cardBgColor: Color,
    successColor: Color,
    activeColor: Color
) {
    val parsingDone = stage != DataImportStage.PARSING
    val writingDone = stage == DataImportStage.SYNCING_CLOUD

    Surface(
        shape = RoundedRectangle(14.dp),
        color = cardBgColor,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ImportStepBadge(
                text = "1",
                isDone = parsingDone,
                isActive = stage == DataImportStage.PARSING,
                successColor = successColor,
                activeColor = activeColor
            )
            ImportStepBadge(
                text = "2",
                isDone = writingDone,
                isActive = stage == DataImportStage.WRITING_LOCAL,
                successColor = successColor,
                activeColor = activeColor
            )
            ImportStepBadge(
                text = "3",
                isDone = false,
                isActive = stage == DataImportStage.SYNCING_CLOUD,
                successColor = successColor,
                activeColor = activeColor
            )
        }
    }
}

@Composable
private fun ImportStepBadge(
    text: String,
    isDone: Boolean,
    isActive: Boolean,
    successColor: Color,
    activeColor: Color
) {
    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = if (isDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = when {
                isDone -> successColor
                isActive -> activeColor
                else -> inactiveColor
            },
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (isActive || isDone) FontWeight.Bold else FontWeight.Normal
            ),
            color = if (isActive || isDone) MaterialTheme.colorScheme.onSurface else inactiveColor
        )
    }
}
