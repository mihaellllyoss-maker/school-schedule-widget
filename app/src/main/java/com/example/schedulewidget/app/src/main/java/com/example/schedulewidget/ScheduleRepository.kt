package com.example.schedulewidget

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek

data class Lesson(
    val number: Int,
    val subject: String,
    val startMinutes: Int,
    val endMinutes: Int
)

class ScheduleRepository(context: Context) {

    private val prefs = context.getSharedPreferences("schedule_prefs", Context.MODE_PRIVATE)

    fun getLessonsForDay(day: DayOfWeek): List<Lesson> {
        val key = "day_${day.name}"
        val raw = prefs.getString(key, null)
        if (raw == null) {
            val defaults = defaultSchedule(day)
            saveLessonsForDay(day, defaults)
            return defaults
        }
        return parseLessons(raw)
    }

    fun saveLessonsForDay(day: DayOfWeek, lessons: List<Lesson>) {
        val sorted = lessons
            .sortedBy { it.startMinutes }
            .mapIndexed { idx, l -> l.copy(number = idx + 1) }

        val arr = JSONArray()
        for (lesson in sorted) {
            arr.put(
                JSONObject().apply {
                    put("number", lesson.number)
                    put("subject", lesson.subject)
                    put("startMinutes", lesson.startMinutes)
                    put("endMinutes", lesson.endMinutes)
                }
            )
        }
        prefs.edit().putString("day_${day.name}", arr.toString()).apply()
    }

    private fun parseLessons(raw: String): List<Lesson> {
        val arr = JSONArray(raw)
        val result = mutableListOf<Lesson>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            result.add(
                Lesson(
                    number = obj.optInt("number", i + 1),
                    subject = obj.optString("subject", "Урок"),
                    startMinutes = obj.optInt("startMinutes", 480),
                    endMinutes = obj.optInt("endMinutes", 525)
                )
            )
        }
        return result
    }

    private fun defaultSchedule(day: DayOfWeek): List<Lesson> {
        if (day == DayOfWeek.SUNDAY) return emptyList()
        val base = listOf(
            Lesson(1, "Математика", 8 * 60 + 30, 9 * 60 + 15),
            Lesson(2, "Русский язык", 9 * 60 + 25, 10 * 60 + 10),
            Lesson(3, "История", 10 * 60 + 20, 11 * 60 + 5),
            Lesson(4, "Английский язык", 11 * 60 + 25, 12 * 60 + 10),
            Lesson(5, "Физика", 12 * 60 + 20, 13 * 60 + 5)
        )
        return if (day == DayOfWeek.SATURDAY) base.take(3) else base
    }
}
