package com.example.todolockscreen.data

import kotlinx.coroutines.flow.Flow

class ScheduleRepository(
    private val scheduleDao: ScheduleDao
) {
    fun observe(type: ScheduleDayType): Flow<List<ScheduleEntity>> {
        return scheduleDao.observeByDayType(type.name)
    }

    suspend fun get(type: ScheduleDayType): List<ScheduleEntity> {
        return scheduleDao.getByDayType(type.name)
    }

    suspend fun save(
        existing: ScheduleEntity?,
        type: ScheduleDayType,
        title: String,
        startMinutes: Int,
        endMinutes: Int
    ) {
        val normalized = title.trim()
        require(normalized.isNotBlank()) { "事件名称不能为空。" }
        require(startMinutes in 0..1439) { "开始时间无效。" }
        require(endMinutes in 1..1440) { "结束时间无效。" }
        require(endMinutes > startMinutes) { "结束时间必须晚于开始时间。" }

        val item = ScheduleEntity(
            id = existing?.id ?: 0,
            title = normalized,
            dayType = type.name,
            startMinutes = startMinutes,
            endMinutes = endMinutes
        )
        if (existing == null) {
            scheduleDao.insert(item)
        } else {
            scheduleDao.update(item)
        }
    }

    suspend fun delete(item: ScheduleEntity) {
        scheduleDao.delete(item)
    }

    suspend fun replace(type: ScheduleDayType, items: List<ScheduleEntity>) {
        scheduleDao.replaceDayType(
            dayType = type.name,
            items = items.map { it.copy(id = 0, dayType = type.name) }
        )
    }
}
