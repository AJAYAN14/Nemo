package com.jian.nemo.core.common.util

import kotlinx.datetime.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime

actual object DateTimeUtils {

    private var serverTimeOffset: Long = 0L

    actual fun setServerTimeOffset(offset: Long) {
        serverTimeOffset = offset
    }

    actual fun getCurrentCompensatedMillis(): Long {
        return Clock.System.now().toEpochMilliseconds() + serverTimeOffset
    }

    actual fun getCurrentEpochDay(): Long {
        return getCurrentCompensatedMillis() / (1000 * 60 * 60 * 24)
    }

    actual fun getTodayEpochDay(): Long = getCurrentEpochDay()

    actual fun getLearningDay(resetHour: Int): Long {
        return toLearningDay(getCurrentCompensatedMillis(), resetHour)
    }

    actual fun toLearningDay(millis: Long, resetHour: Int): Long {
        val instant = Instant.fromEpochMilliseconds(millis)
        val timeZone = TimeZone.currentSystemDefault()
        val localDateTime = instant.toLocalDateTime(timeZone)
        val adjustedDate = if (localDateTime.hour < resetHour) {
            localDateTime.date.minus(1, DateTimeUnit.DAY)
        } else {
            localDateTime.date
        }
        return adjustedDate.toEpochDays().toLong()
    }

    actual fun epochDayToLocalDate(epochDay: Long): LocalDate {
        return LocalDate.fromEpochDays(epochDay.toInt())
    }

    actual fun localDateToEpochDay(localDate: LocalDate): Long {
        return localDate.toEpochDays().toLong()
    }

    actual fun timestampToEpochDay(millis: Long): Long {
        return millis / (1000 * 60 * 60 * 24)
    }

    actual fun daysBetween(start: Long, end: Long): Int {
        return (end - start).toInt()
    }

    actual fun epochDayToString(epochDay: Long): String {
        return epochDayToLocalDate(epochDay).toString()
    }

    actual fun formatEpochDayToDisplay(epochDay: Long): String {
        val date = epochDayToLocalDate(epochDay)
        val monthStr = date.monthNumber.toString().padStart(2, '0')
        val dayStr = date.dayOfMonth.toString().padStart(2, '0')
        return "${monthStr}月${dayStr}日"
    }

    actual fun getStartOfWeekEpochDay(epochDay: Long): Long {
        val dayOfWeekIndex = ((epochDay + 3) % 7 + 7) % 7
        return epochDay - dayOfWeekIndex
    }
}
