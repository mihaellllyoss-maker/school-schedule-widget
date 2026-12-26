package com.example.schedulewidget

import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

data class WidgetState(
    val dayLabel: String,
    val timeLabel: String,
    val title: String,
    val subtitle: String,
    val countdownLabel: String,
    val nextLabel: String
)

object ScheduleEngine {

    fun compute(now: LocalDateTime, lessons: List<Lesson>): WidgetState {
        val dayLabel = formatDay(now.dayOfWeek)
        val timeLabel = now.format(DateTimeFormatter.ofPattern("HH:mm"))
        val nowMin = now.hour * 60 + now.minute

        if (lessons.isEmpty()) {
            return WidgetState(
                dayLabel = dayLabel,
                timeLabel = timeLabel,
                title = "Уроки закончились",
                subtitle = "Свободный день",
                countdownLabel = "До завтра!",
                nextLabel = ""
            )
        }

        val first = lessons.first()
        val last = lessons.last()

        // До начала занятий
        if (nowMin < first.startMinutes) {
            val diff = first.startMinutes - nowMin
            return WidgetState(
                dayLabel = dayLabel,
                timeLabel = timeLabel,
                title = "Занятия ещё не начались",
                subtitle = "Первый урок: ${first.subject}",
                countdownLabel = "До первого звонка: $diff мин",
                nextLabel = "Старт в ${formatMinutes(first.startMinutes)}"
            )
        }

        // После занятий
        if (nowMin >= last.endMinutes) {
            return WidgetState(
                dayLabel = dayLabel,
                timeLabel = timeLabel,
                title = "Уроки закончились",
                subtitle = "",
                countdownLabel = "До завтра!",
                nextLabel = ""
            )
        }

        // Идёт урок
        val currentIdx = lessons.indexOfFirst { nowMin in it.startMinutes until it.endMinutes }
        if (currentIdx >= 0) {
            val current = lessons[currentIdx]
            val diff = current.endMinutes - nowMin
            val next = lessons.getOrNull(currentIdx + 1)
            val nextText = if (next != null) {
                "Следующий: ${next.subject}, ${formatMinutes(next.startMinutes)}"
            } else {
                "Последний урок"
            }
            return WidgetState(
                dayLabel = dayLabel,
                timeLabel = timeLabel,
                title = current.subject,
                subtitle = "Урок №${current.number}",
                countdownLabel = "До звонка: $diff мин · ${formatMinutes(current.endMinutes)}",
                nextLabel = nextText
            )
        }

        // Перемена
        val nextIdx = lessons.indexOfFirst { nowMin < it.startMinutes }
        val next = lessons[nextIdx]
        val diff = next.startMinutes - nowMin
        return WidgetState(
            dayLabel = dayLabel,
            timeLabel = timeLabel,
            title = "Перемена",
            subtitle = "",
            countdownLabel = "До звонка: $diff мин · ${formatMinutes(next.startMinutes)}",
            nextLabel = "Следующий: ${next.subject}, ${formatMinutes(next.startMinutes)}"
        )
    }

    private fun formatMinutes(minutes: Int): String {
        val h = (minutes / 60).coerceIn(0, 23)
        val m = (minutes % 60).coerceIn(0, 59)
        return String.format(Locale.ROOT, "%02d:%02d", h, m)
    }

    private fun formatDay(day: DayOfWeek): String = when (day) {
        DayOfWeek.MONDAY -> "Понедельник"
        DayOfWeek.TUESDAY -> "Вторник"
        DayOfWeek.WEDNESDAY -> "Среда"
        DayOfWeek.THURSDAY -> "Четверг"
        DayOfWeek.FRIDAY -> "Пятница"
        DayOfWeek.SATURDAY -> "Суббота"
        DayOfWeek.SUNDAY -> "Воскресенье"
    }
}
