package com.jian.nemo.feature.statistics.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.jian.nemo.core.designsystem.theme.NemoPrimary
import com.jian.nemo.core.ui.component.common.NemoSnackbar
import com.jian.nemo.core.ui.component.common.NemoSnackbarType
import com.jian.nemo.core.ui.component.surface.NemoSolidButton
import com.jian.nemo.core.ui.component.sheet.NemoPageBottomSheet
import com.jian.nemo.core.ui.component.sheet.NemoSheetTopBar
import com.jian.nemo.feature.statistics.ActivityHeatmapUiState
import com.jian.nemo.feature.statistics.R
import com.jian.nemo.feature.statistics.util.ShareBitmapHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * 学习成就海报分享预览抽屉
 */
@Composable
fun HeatmapShareBottomSheet(
    uiState: ActivityHeatmapUiState,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val graphicsLayer = rememberGraphicsLayer()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var isSaving by remember { mutableStateOf(false) }
    var isSharing by remember { mutableStateOf(false) }
    var snackbarVisible by remember { mutableStateOf(false) }
    var snackbarMessage by remember { mutableStateOf("") }
    var snackbarType by remember { mutableStateOf(NemoSnackbarType.SUCCESS) }

    NemoPageBottomSheet(
        onDismissed = onDismiss,
        wrapContentHeight = true,
        containerColor = Color.White
    ) { slideOut ->
        Box(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 12.dp, bottom = navBarBottom + 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            NemoSheetTopBar(
                title = stringResource(R.string.stats_share_title_achievement),
                onBack = slideOut
            )

            Spacer(modifier = Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .drawWithContent {
                            graphicsLayer.record {
                                this@drawWithContent.drawContent()
                            }
                            drawLayer(graphicsLayer)
                        }
                ) {
                    HeatmapSharePoster(
                        uiState = uiState,
                        isDarkTheme = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                NemoSolidButton(
                    onClick = {
                        if (isSaving || isSharing) return@NemoSolidButton
                        isSaving = true
                        scope.launch {
                            try {
                                val success = ShareBitmapHelper.saveToPictures(context, graphicsLayer)
                                snackbarMessage = if (success) {
                                    context.getString(R.string.stats_share_toast_save_success)
                                } else {
                                    context.getString(R.string.stats_share_toast_save_failed)
                                }
                                snackbarType = if (success) NemoSnackbarType.SUCCESS else NemoSnackbarType.ERROR
                                snackbarVisible = true
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                snackbarMessage = context.getString(R.string.stats_share_toast_save_failed)
                                snackbarType = NemoSnackbarType.ERROR
                                snackbarVisible = true
                            } finally {
                                isSaving = false
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    backgroundColor = Color(0xFFF1F5F9),
                    shape = CircleShape,
                    useSoftShadow = false,
                    enabled = !isSaving && !isSharing
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color(0xFF0F172A)
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.stats_share_btn_save_image),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF0F172A)
                        )
                    }
                }

                NemoSolidButton(
                    onClick = {
                        if (isSharing || isSaving) return@NemoSolidButton
                        isSharing = true
                        scope.launch {
                            try {
                                ShareBitmapHelper.shareImage(context, graphicsLayer)
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                snackbarMessage = context.getString(R.string.stats_share_toast_failed)
                                snackbarType = NemoSnackbarType.ERROR
                                snackbarVisible = true
                            } finally {
                                isSharing = false
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    backgroundColor = NemoPrimary,
                    shape = CircleShape,
                    enabled = !isSaving && !isSharing
                ) {
                    if (isSharing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.stats_share_btn_share_friend),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
            }
        }

        NemoSnackbar(
            visible = snackbarVisible,
            message = snackbarMessage,
            icon = if (snackbarType == NemoSnackbarType.SUCCESS) Icons.Rounded.CheckCircle else Icons.Rounded.Error,
            type = snackbarType,
            autoDismissMs = 2500L,
            onDismiss = { snackbarVisible = false },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 56.dp)
                .zIndex(20f)
        )
        }
    }
}
