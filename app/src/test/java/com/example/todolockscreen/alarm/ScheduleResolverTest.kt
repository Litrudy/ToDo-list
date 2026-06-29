package com.example.todolockscreen.alarm

import com.example.todolockscreen.data.ScheduleDayType
import com.example.todolockscreen.data.ScheduleEntity
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ScheduleResolverTest {
    private val weekday = listOf(
        item(1, "早餐", ScheduleDayType.WEEKDAY, 8 * 60, 9 * 60),
        item(2, "工作", ScheduleDayType.WEEKDAY, 9 * 60, 12 * 60)
    )
    private val weekend = listOf(
        item(3, "周末早餐", ScheduleDayType.WEEKEND, 10 * 60, 11 * 60)
    )

    @Test
    fun resolvesCurrentAndNextItem() {
        val now = LocalDateTime.of(2026, 6, 22, 8, 30)

        val result = ScheduleResolver.resolve(weekday, weekend, now)

        assertEquals("早餐", result.current?.title)
        assertEquals("工作", result.next?.title)
        assertEquals(epochMillis(2026, 6, 22, 9, 0), result.nextBoundaryMillis)
    }

    @Test
    fun resolvesUpcomingItemInsideGap() {
        val now = LocalDateTime.of(2026, 6, 22, 7, 30)

        val result = ScheduleResolver.resolve(weekday, weekend, now)

        assertNull(result.current)
        assertEquals("早餐", result.next?.title)
        assertEquals(epochMillis(2026, 6, 22, 8, 0), result.nextBoundaryMillis)
    }

    @Test
    fun crossesFromWeekdayToWeekend() {
        val fridayAfterSchedule = LocalDateTime.of(2026, 6, 26, 20, 0)

        val result = ScheduleResolver.resolve(weekday, weekend, fridayAfterSchedule)

        assertEquals(LocalDate.of(2026, 6, 27), result.nextDate)
        assertEquals("周末早餐", result.next?.title)
    }

    @Test
    fun treatsTwentyFourHundredAsNextMidnight() {
        val lateItem = item(4, "晚间", ScheduleDayType.WEEKDAY, 23 * 60, 1440)
        val now = LocalDateTime.of(2026, 6, 22, 23, 30)

        val result = ScheduleResolver.resolve(listOf(lateItem), weekend, now)

        assertEquals(epochMillis(2026, 6, 23, 0, 0), result.nextBoundaryMillis)
    }

    private fun item(
        id: Long,
        title: String,
        type: ScheduleDayType,
        start: Int,
        end: Int
    ) = ScheduleEntity(
        id = id,
        title = title,
        dayType = type.name,
        startMinutes = start,
        endMinutes = end
    )

    private fun epochMillis(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long {
        return LocalDateTime.of(year, month, day, hour, minute)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
    }
}
