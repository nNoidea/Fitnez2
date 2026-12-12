package com.nnoidea.fitnez2.core

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object TimeUtils {
    private val timeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")

    fun getWorkoutLocalDate(
        epochMillis: Long,
        rolloverHour: Int = 0,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): LocalDate {
        val date = Instant.ofEpochMilli(epochMillis).atZone(zoneId).toLocalDate()
        if (rolloverHour == 0) return date
        // Use the same local boundary as day queries, even on 23- and 25-hour days.
        return if (epochMillis < getWorkoutDayStartEpochMillis(date, rolloverHour, zoneId)) date.minusDays(1) else date
    }

    /** Calendar date used by timeline and graph labels. */
    fun getWorkoutEpochMillis(
        epochMillis: Long,
        rolloverHour: Int = 0,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long {
        if (rolloverHour == 0) return epochMillis
        return getWorkoutLocalDate(epochMillis, rolloverHour, zoneId).atStartOfDay(zoneId).toInstant().toEpochMilli()
    }

    fun getWorkoutDayStartEpochMillis(
        date: LocalDate,
        rolloverHour: Int = 0,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long {
        return date.atTime(rolloverHour, 0).atZone(zoneId).toInstant().toEpochMilli()
    }

    fun getWorkoutDayEndEpochMillis(
        date: LocalDate,
        rolloverHour: Int = 0,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long {
        return getWorkoutDayStartEpochMillis(date.plusDays(1), rolloverHour, zoneId) - 1L
    }

    fun isFutureWorkoutDay(
        date: LocalDate,
        rolloverHour: Int = 0,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Boolean {
        val today = getWorkoutLocalDate(nowMillis, rolloverHour, zoneId)
        return date.isAfter(today)
    }

    /**
     * Returns a safe default timestamp inside workout day [date]:
     * - For today: [nowMillis].
     * - For past days: 13:00 local time (always inside [date] for every Night Owl rollover 0..12
     *   and immune to 02:00/03:00 DST gaps), clamped to [dayStart, min(dayEnd, nowMillis)].
     */
    fun getSafeAnchorEpochMillis(
        date: LocalDate,
        rolloverHour: Int = 0,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long {
        val today = getWorkoutLocalDate(nowMillis, rolloverHour, zoneId)
        if (!date.isBefore(today)) return nowMillis
        val dayStart = getWorkoutDayStartEpochMillis(date, rolloverHour, zoneId)
        val maxAllowed = minOf(getWorkoutDayEndEpochMillis(date, rolloverHour, zoneId), nowMillis)
        val anchor = date.atTime(SAFE_PAST_DAY_HOUR, 0).atZone(zoneId).toInstant().toEpochMilli()
        return anchor.coerceIn(dayStart, maxOf(dayStart, maxAllowed))
    }

    private const val SAFE_PAST_DAY_HOUR = 13

    fun isSameDay(
        millis1: Long,
        millis2: Long,
        rolloverHour: Int = 0,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Boolean {
        val date1 = getWorkoutLocalDate(millis1, rolloverHour, zoneId)
        val date2 = getWorkoutLocalDate(millis2, rolloverHour, zoneId)
        return date1.isEqual(date2)
    }

    fun isToday(
        epochMillis: Long,
        rolloverHour: Int = 0,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Boolean {
        val today = getWorkoutLocalDate(System.currentTimeMillis(), rolloverHour, zoneId)
        val date = getWorkoutLocalDate(epochMillis, rolloverHour, zoneId)
        return date.isEqual(today)
    }

    fun isYesterday(
        epochMillis: Long,
        rolloverHour: Int = 0,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Boolean {
        val today = getWorkoutLocalDate(System.currentTimeMillis(), rolloverHour, zoneId)
        val date = getWorkoutLocalDate(epochMillis, rolloverHour, zoneId)
        return date.isEqual(today.minusDays(1))
    }

    fun formatTime(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String {
        return Instant.ofEpochMilli(epochMillis)
            .atZone(zoneId)
            .format(timeFormatter)
    }

    /**
     * Returns true when [epochMillis] falls after midnight on the next calendar day
     * but is grouped into the previous workout day due to Night Owl [rolloverHour].
     */
    fun isNightOwlRollover(
        epochMillis: Long,
        rolloverHour: Int,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Boolean {
        if (rolloverHour <= 0) return false
        val calendarDate = Instant.ofEpochMilli(epochMillis).atZone(zoneId).toLocalDate()
        val workoutDate = getWorkoutLocalDate(epochMillis, rolloverHour, zoneId)
        return !calendarDate.isEqual(workoutDate)
    }
}
