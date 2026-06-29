package com.example.todolockscreen.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.DayOfWeek
import java.time.LocalDate

enum class ScheduleDayType {
    WEEKDAY,
    WEEKEND;

    val displayName: String
        get() = if (this == WEEKDAY) "工作日" else "周末"

    companion object {
        fun forDate(date: LocalDate): ScheduleDayType {
            return if (date.dayOfWeek == DayOfWeek.SATURDAY ||
                date.dayOfWeek == DayOfWeek.SUNDAY
            ) {
                WEEKEND
            } else {
                WEEKDAY
            }
        }
    }
}

@Entity(
    tableName = "schedule_items",
    indices = [Index(value = ["day_type", "start_minutes"])]
)
data class ScheduleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    @ColumnInfo(name = "day_type")
    val dayType: String,
    @ColumnInfo(name = "start_minutes")
    val startMinutes: Int,
    @ColumnInfo(name = "end_minutes")
    val endMinutes: Int
) {
    val type: ScheduleDayType
        get() = ScheduleDayType.valueOf(dayType)

    val timeLabel: String
        get() = "${minutesLabel(startMinutes)}-${minutesLabel(endMinutes)}"

    companion object {
        fun minutesLabel(minutes: Int): String {
            return "%02d:%02d".format(minutes / 60, minutes % 60)
        }
    }
}
