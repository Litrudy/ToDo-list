package com.example.todolockscreen.alarm

import com.example.todolockscreen.data.ScheduleDayType
import com.example.todolockscreen.data.ScheduleEntity
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

data class ScheduleResolution(
    val date: LocalDate,
    val dayType: ScheduleDayType,
    val current: ScheduleEntity?,
    val next: ScheduleEntity?,
    val nextDate: LocalDate?,
    val nextBoundaryMillis: Long?
)

object ScheduleResolver {
    fun resolve(
        weekdayItems: List<ScheduleEntity>,
        weekendItems: List<ScheduleEntity>,
        now: LocalDateTime = LocalDateTime.now()
    ): ScheduleResolution {
        val today = now.toLocalDate()
        val todayType = ScheduleDayType.forDate(today)
        val todayItems = itemsFor(todayType, weekdayItems, weekendItems)
        val minute = now.hour * 60 + now.minute
        val current = todayItems.firstOrNull {
            minute >= it.startMinutes && minute < it.endMinutes
        }

        val nextToday = todayItems.firstOrNull { it.startMinutes > minute }
        val nextPair = if (nextToday != null) {
            today to nextToday
        } else {
            findNextDayItem(today, weekdayItems, weekendItems)
        }

        val boundary = when {
            current != null -> atMinutes(today, current.endMinutes)
            nextPair != null -> atMinutes(nextPair.first, nextPair.second.startMinutes)
            else -> null
        }

        return ScheduleResolution(
            date = today,
            dayType = todayType,
            current = current,
            next = nextPair?.second,
            nextDate = nextPair?.first,
            nextBoundaryMillis = boundary
        )
    }

    private fun findNextDayItem(
        today: LocalDate,
        weekdayItems: List<ScheduleEntity>,
        weekendItems: List<ScheduleEntity>
    ): Pair<LocalDate, ScheduleEntity>? {
        for (offset in 1..7) {
            val date = today.plusDays(offset.toLong())
            val items = itemsFor(
                ScheduleDayType.forDate(date),
                weekdayItems,
                weekendItems
            )
            val first = items.firstOrNull()
            if (first != null) return date to first
        }
        return null
    }

    private fun itemsFor(
        type: ScheduleDayType,
        weekdayItems: List<ScheduleEntity>,
        weekendItems: List<ScheduleEntity>
    ): List<ScheduleEntity> {
        return if (type == ScheduleDayType.WEEKDAY) weekdayItems else weekendItems
    }

    private fun atMinutes(date: LocalDate, minutes: Int): Long {
        val actualDate = if (minutes == 1440) date.plusDays(1) else date
        val actualMinutes = if (minutes == 1440) 0 else minutes
        val time = LocalTime.of(actualMinutes / 60, actualMinutes % 60)
        return actualDate.atTime(time)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
    }
}
