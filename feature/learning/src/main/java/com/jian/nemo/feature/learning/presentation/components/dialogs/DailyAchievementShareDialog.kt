package com.jian.nemo.feature.learning.presentation.components.dialogs

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.jian.nemo.core.designsystem.theme.LearningPalette
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import com.jian.nemo.core.designsystem.R as DesignR
import com.jian.nemo.core.ui.component.common.NemoSnackbar
import com.jian.nemo.core.ui.component.common.NemoSnackbarType
import com.jian.nemo.core.ui.component.dialog.NemoWindowBlurBehind
import com.jian.nemo.core.ui.component.liquid.LiquidButton
import com.jian.nemo.core.ui.util.PosterExportHelper
import com.jian.nemo.feature.learning.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 今日学习成就打卡海报弹窗 (Daily Achievement Share Poster Dialog)
 *
 * 采用 Compose GraphicsLayer 无损超清截图技术，将纯粹的海报卡片导出为高保真 PNG 图片。
 * 特点：
 * 1. 背景全屏高斯虚化遮罩；
 * 2. 海报卡片下半部分固定纯白背景；
 * 3. 中文部分原样保持不变，真实显示打卡天数（已连续打卡 X 天）；
 * 4. 仅原英文替换为日文：量词替换为「語」，英文小标替换为日文名言「継続は力なり」；
 * 5. 官方品牌 Logo 垂直居中展示，正版 App 图标位于名字 Nemo 上方；
 * 6. 底部操作按钮轻盈浮空，不添加多余白色底座，彻底杜绝横向挤压。
 *
 * @param sessionTotalCount 今日掌握总词数
 * @param sessionMaxCombo 本次学习最高连击数
 * @param sessionDurationSeconds 学习总用时（秒）
 * @param dailyStreak 真实连续打卡天数
 * @param onSaveSuccessNotify 保存海报成功后的外部通知回调，保证弹窗关闭后仍可展示提示
 * @param onDismissRequest 关闭对话框回调
 */
@Composable
fun DailyAchievementShareDialog(
    sessionTotalCount: Int,
    sessionMaxCombo: Int,
    sessionDurationSeconds: Long,
    dailyStreak: Int = 1,
    onSaveSuccessNotify: ((String) -> Unit)? = null,
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val themePrimary = MaterialTheme.colorScheme.primary

    val posterGradientColors = remember(themePrimary) {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(themePrimary.toArgb(), hsv)
        val h = hsv[0]
        val s = hsv[1]
        val v = hsv[2]

        val midHsv = floatArrayOf(
            (h + 12f) % 360f,
            s.coerceAtLeast(0.70f),
            (v * 1.04f).coerceAtMost(1f)
        )
        val midColor = Color(android.graphics.Color.HSVToColor(midHsv))

        val endHsv = floatArrayOf(
            (h + 24f) % 360f,
            (s * 0.95f).coerceAtLeast(0.65f),
            (v * 0.92f).coerceAtLeast(0.60f)
        )
        val endColor = Color(android.graphics.Color.HSVToColor(endHsv))

        listOf(themePrimary, midColor, endColor)
    }

    val graphicsLayer = rememberGraphicsLayer()
    var isSaving by remember { mutableStateOf(false) }
    var isSharing by remember { mutableStateOf(false) }
    var snackbarVisible by remember { mutableStateOf(false) }
    var snackbarMessage by remember { mutableStateOf("") }
    var snackbarType by remember { mutableStateOf(NemoSnackbarType.ERROR) }

    val minutes = sessionDurationSeconds / 60
    val seconds = sessionDurationSeconds % 60
    val timeStr = if (minutes > 0) stringResource(R.string.learning_share_time_min_sec_format, minutes, seconds) else stringResource(R.string.learning_share_time_sec_format, seconds)

    val currentDateStr = remember {
        SimpleDateFormat("yyyy.MM.dd", Locale.getDefault()).format(Date())
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        NemoWindowBlurBehind(dimAmount = 0.45f)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }
                ) {
                    if (!isSaving && !isSharing) onDismissRequest()
                },
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .systemBarsPadding()
                    .padding(horizontal = 24.dp)
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() }
                    ) {},
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 1. 纯粹的海报卡片（包裹在 GraphicsLayer 中直角满幅录制，外层圆角展示）
                Surface(
                    shape = RoundedRectangle(26.dp),
                    color = Color.White, // 固定白底，保证导出图片底色纯白明亮
                    shadowElevation = 18.dp,
                    tonalElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth()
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
                        Column(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                        // 上半部分：高保真主题渐变卡片 (Hero Card)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.linearGradient(
                                        colors = posterGradientColors
                                    )
                                )
                                .padding(horizontal = 20.dp, vertical = 22.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                // 顶部行：真实打卡天数徽章与日期（中文表述保持不变）
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.White.copy(alpha = 0.2f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(text = "🔥", fontSize = 11.sp)
                                            Text(
                                                text = stringResource(R.string.daily_streak_format, dailyStreak),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                        }
                                    }

                                    Text(
                                        text = currentDateStr,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color.White.copy(alpha = 0.85f)
                                    )
                                }

                                Spacer(modifier = Modifier.height(20.dp))

                                // 中部：今日掌握词汇大字（中文保持不变，单位换为日文量词：語）
                                Text(
                                    text = stringResource(R.string.today_mastered_words),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(top = 2.dp)
                                ) {
                                    Text(
                                        text = "$sessionTotalCount",
                                        fontSize = 48.sp,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = (-1.5).sp,
                                        color = Color.White,
                                        lineHeight = 48.sp
                                    )
                                    Text(
                                        text = stringResource(R.string.unit_words_jp),
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White.copy(alpha = 0.9f),
                                        modifier = Modifier.padding(bottom = 6.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(20.dp))

                                // 下方指标分割线与数据（中文保持不变）
                                HorizontalDivider(color = Color.White.copy(alpha = 0.2f))
                                Spacer(modifier = Modifier.height(14.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(R.string.max_combo_format, sessionMaxCombo),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White.copy(alpha = 0.95f)
                                    )
                                    Text(
                                        text = stringResource(R.string.focus_duration_format, timeStr),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White.copy(alpha = 0.95f)
                                    )
                                }
                            }
                        }

                        // 下半部分：固定纯白背景（Color.White）、中文名言 + 日文副标名言 + 项目正版 Logo 与名字（高度精简为 11.dp，绝对对齐）
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White)
                                .padding(horizontal = 20.dp, vertical = 11.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = stringResource(R.string.proverb_quote_cn),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = LearningPalette.ShareSlateText
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.proverb_quote_jp),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = LearningPalette.ShareSubText
                                )
                            }

                            // 官方正版 Logo 与名字（纵向排列：图标在名字上方）
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                val shareLogoBitmap = remember(context) {
                                    val options = BitmapFactory.Options().apply {
                                        inPreferredConfig = Bitmap.Config.ARGB_8888
                                    }
                                    BitmapFactory.decodeResource(
                                        context.resources,
                                        R.drawable.ic_nemo_share_logo,
                                        options
                                    )?.apply {
                                        setHasMipMap(true)
                                    }?.asImageBitmap()
                                } ?: ImageBitmap.imageResource(id = R.drawable.ic_nemo_share_logo)
                                val shareLogoPainter = remember(shareLogoBitmap) {
                                    BitmapPainter(image = shareLogoBitmap, filterQuality = FilterQuality.High)
                                }
                                Image(
                                    painter = shareLogoPainter,
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(RoundedRectangle(6.dp))
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Nemo",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    color = LearningPalette.ShareSlateText,
                                    letterSpacing = (-0.3).sp,
                                    lineHeight = 12.sp
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // 2. 底部操作栏（移到海报卡片外部，轻盈浮空横排，左右 1:1 分割）
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 保存图片按钮
                OutlinedButton(
                    onClick = {
                        if (isSaving || isSharing) return@OutlinedButton
                        isSaving = true
                        scope.launch {
                            try {
                                val result = PosterExportHelper.saveGraphicsLayerToGallery(
                                    context = context,
                                    graphicsLayer = graphicsLayer
                                )
                                result.onSuccess {
                                    val successMsg = context.getString(R.string.toast_saved_to_gallery)
                                    if (onSaveSuccessNotify != null) {
                                        onSaveSuccessNotify(successMsg)
                                        onDismissRequest()
                                    } else {
                                        snackbarMessage = successMsg
                                        snackbarType = NemoSnackbarType.SUCCESS
                                        snackbarVisible = true
                                    }
                                }.onFailure {
                                    snackbarMessage = context.getString(R.string.toast_save_failed)
                                    snackbarType = NemoSnackbarType.ERROR
                                    snackbarVisible = true
                                }
                            } catch (e: CancellationException) {
                                throw e
                            } finally {
                                isSaving = false
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedRectangle(16.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.White.copy(alpha = 0.16f)
                    ),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.38f)),
                    enabled = !isSaving && !isSharing
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = Color.White
                            )
                            Text(
                                text = stringResource(R.string.btn_save_poster),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                    }
                }

                // 分享海报图片按钮（浮空主题色胶囊按钮）
                Button(
                    onClick = {
                        if (isSharing || isSaving) return@Button
                        isSharing = true
                        scope.launch {
                            try {
                                PosterExportHelper.shareGraphicsLayer(
                                    context = context,
                                    graphicsLayer = graphicsLayer,
                                    chooserTitle = context.getString(R.string.learning_share_intent_chooser_title),
                                    cacheFileName = "nemo_daily_achievement.png"
                                )
                                onDismissRequest()
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                snackbarMessage = context.getString(R.string.toast_share_failed_msg, e.message ?: "")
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
                    shape = RoundedRectangle(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = themePrimary),
                    enabled = !isSharing && !isSaving
                ) {
                    if (isSharing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_share_glass),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = Color.White
                            )
                            Text(
                                text = stringResource(R.string.btn_share_poster),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 3. 底部操作栏下方居中放置液态关闭按钮
            LiquidButton(
                onClick = onDismissRequest,
                backgroundColor = MaterialTheme.colorScheme.primary,
                shape = CircleShape,
                elevation = 0.dp,
                highlight = true,
                isInteractive = true,
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    painter = painterResource(id = DesignR.drawable.ic_google_close_rounded_bold),
                    contentDescription = stringResource(R.string.action_close),
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(28.dp)
                )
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
                    .statusBarsPadding()
                    .padding(top = 8.dp)
                    .zIndex(20f)
            )
        }
    }
}
