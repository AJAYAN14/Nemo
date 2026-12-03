package com.jian.nemo.core.ui.util

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.jian.nemo.core.common.util.DateTimeUtils
import com.jian.nemo.core.ui.R
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/**
 * SRS 日期转换工具
 */
object SrsDateUtils {

    private val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    /**
     * 基于 Context 与学习日重置时间将下次复习的 Epoch Day 转换为展示文本
     */
    fun formatNextReviewDate(context: Context, nextReviewDay: Long, resetHour: Int = 4): String {
        val today = LocalDate.ofEpochDay(DateTimeUtils.getLearningDay(resetHour))
        val targetDate = LocalDate.ofEpochDay(nextReviewDay)

        val daysBetween = ChronoUnit.DAYS.between(today, targetDate)

        return if (daysBetween <= 0) {
            context.getString(R.string.core_ui_srs_status_due_today)
        } else {
            targetDate.format(formatter)
        }
    }

    /**
     * Composable 环境下获取下次复习日期文案
     */
    @Composable
    fun formatNextReviewDate(nextReviewDay: Long, resetHour: Int = 4): String {
        return formatNextReviewDate(LocalContext.current, nextReviewDay, resetHour)
    }

    /**
     * 判断在指定学习日重置时间下是否已到期
     */
    fun isOverdue(nextReviewDay: Long, resetHour: Int = 4): Boolean {
        val today = DateTimeUtils.getLearningDay(resetHour)
        return nextReviewDay <= today
    }
}
