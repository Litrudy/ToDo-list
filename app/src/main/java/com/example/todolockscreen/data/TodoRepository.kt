package com.example.todolockscreen.data

import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

class TodoRepository(
    private val todoDao: TodoDao
) {
    fun observe(date: LocalDate): Flow<List<TodoEntity>> {
        return todoDao.observeTodosForDate(date.toString())
    }

    suspend fun getTodayTodos(): List<TodoEntity> {
        return todoDao.getTodosForDate(todayString())
    }

    suspend fun add(title: String) {
        val normalized = title.trim()
        if (normalized.isBlank()) return
        todoDao.insert(TodoEntity(title = normalized, date = todayString()))
    }

    suspend fun updateTitle(id: Long, title: String) {
        val normalized = title.trim()
        if (normalized.isBlank()) return
        todoDao.updateTitle(id = id, title = normalized)
    }

    suspend fun setDone(id: Long, done: Boolean) {
        todoDao.setDone(id = id, isDone = done)
    }

    suspend fun delete(todo: TodoEntity) {
        todoDao.delete(todo)
    }

    private fun todayString(): String = LocalDate.now().toString()
}
