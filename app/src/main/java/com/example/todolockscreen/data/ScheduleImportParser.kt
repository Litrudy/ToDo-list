package com.example.todolockscreen.data

data class ScheduleImportResult(
    val items: List<ScheduleEntity>,
    val errors: List<String>
)

object ScheduleImportParser {
    private val linePattern = Regex(
        """^\s*(\d{1,2}):(\d{2})\s*(?:-|~|—|至)\s*(\d{1,2}):(\d{2})\s+(.+?)\s*$"""
    )

    fun parse(text: String, type: ScheduleDayType): ScheduleImportResult {
        val items = mutableListOf<ScheduleEntity>()
        val errors = mutableListOf<String>()

        text.lineSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .forEachIndexed { index, line ->
                val match = linePattern.matchEntire(line)
                if (match == null) {
                    errors += "第 ${index + 1} 行格式错误：$line"
                    return@forEachIndexed
                }

                val startHour = match.groupValues[1].toInt()
                val startMinute = match.groupValues[2].toInt()
                val endHour = match.groupValues[3].toInt()
                val endMinute = match.groupValues[4].toInt()
                val title = match.groupValues[5].trim()
                val start = startHour * 60 + startMinute
                val end = endHour * 60 + endMinute

                if (startHour !in 0..23 || startMinute !in 0..59 ||
                    endHour !in 0..24 || endMinute !in 0..59 ||
                    (endHour == 24 && endMinute != 0) ||
                    end <= start ||
                    title.isBlank()
                ) {
                    errors += "第 ${index + 1} 行时间或事件无效：$line"
                } else {
                    items += ScheduleEntity(
                        title = title,
                        dayType = type.name,
                        startMinutes = start,
                        endMinutes = end
                    )
                }
            }

        val sorted = items.sortedBy { it.startMinutes }
        sorted.zipWithNext().forEach { (previous, next) ->
            if (previous.endMinutes > next.startMinutes) {
                errors += "${previous.timeLabel} 与 ${next.timeLabel} 时间重叠。"
            }
        }

        return ScheduleImportResult(items = sorted, errors = errors)
    }
}
