package com.jian.nemo.core.common.util

import kotlinx.datetime.LocalDate

expect object DateTimeUtils {
    fun setServerTimeOffset(offset: Long)
    fun getCurrentCompensatedMillis(): Long
    fun getCurrentEpochDay(): Long
    fun getTodayEpochDay(): Long
    fun getLearningDay(resetHour: Int): Long
    fun toLearningDay(millis: Long, resetHour: Int): Long
    fun epochDayToLocalDate(epochDay: Long): LocalDate
    fun localDateToEpochDay(localDate: LocalDate): Long
    fun timestampToEpochDay(millis: Long): Long
    fun daysBetween(start: Long, end: Long): Int
    fun epochDayToString(epochDay: Long): String
    fun formatEpochDayToDisplay(epochDay: Long): String
    fun getStartOfWeekEpochDay(epochDay: Long): Long
}
