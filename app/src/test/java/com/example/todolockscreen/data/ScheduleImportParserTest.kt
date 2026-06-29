package com.example.todolockscreen.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleImportParserTest {
    @Test
    fun parsesSupportedSeparatorsAndEndOfDay() {
        val result = ScheduleImportParser.parse(
            "08:00-09:00 早餐\n09:00至12:00 工作\n23:00—24:00 收尾",
            ScheduleDayType.WEEKDAY
        )

        assertTrue(result.errors.isEmpty())
        assertEquals(listOf(480, 540, 1380), result.items.map { it.startMinutes })
        assertEquals(1440, result.items.last().endMinutes)
    }

    @Test
    fun rejectsOverlappingRanges() {
        val result = ScheduleImportParser.parse(
            "08:00-10:00 第一项\n09:30-11:00 第二项",
            ScheduleDayType.WEEKDAY
        )

        assertTrue(result.errors.any { it.contains("重叠") })
    }

    @Test
    fun rejectsInvalidEndOfDay() {
        val result = ScheduleImportParser.parse(
            "23:00-24:30 无效事件",
            ScheduleDayType.WEEKDAY
        )

        assertTrue(result.errors.isNotEmpty())
    }
}
