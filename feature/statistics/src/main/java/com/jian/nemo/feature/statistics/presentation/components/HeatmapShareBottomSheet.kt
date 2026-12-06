package com.jian.nemo.feature.statistics.presentation.components

import android.widget.Toast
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
import com.jian.nemo.core.designsystem.theme.NemoPrimary
import com.jian.nemo.core.ui.component.liquid.LiquidButton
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

    NemoPageBottomSheet(
        onDismissed = onDismiss,
        wrapContentHeight = true,
        containerColor = Color.White
    ) { slideOut ->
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
                LiquidButton(
                    onClick = {
                        if (isSaving || isSharing) return@LiquidButton
                        isSaving = true
                        scope.launch {
                            try {
                                val success = ShareBitmapHelper.saveToPictures(context, graphicsLayer)
                                Toast.makeText(
                                    context,
                                    if (success) context.getString(R.string.stats_share_toast_save_success)
                                    else context.getString(R.string.stats_share_toast_save_failed),
                                    Toast.LENGTH_SHORT
                                ).show()
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.stats_share_toast_save_failed),
                                    Toast.LENGTH_SHORT
                                ).show()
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
                    isInteractive = !isSaving && !isSharing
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

                LiquidButton(
                    onClick = {
                        if (isSharing || isSaving) return@LiquidButton
                        isSharing = true
                        scope.launch {
                            try {
                                ShareBitmapHelper.shareImage(context, graphicsLayer)
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.stats_share_toast_failed),
                                    Toast.LENGTH_SHORT
                                ).show()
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
                    isInteractive = !isSaving && !isSharing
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
    }
}
