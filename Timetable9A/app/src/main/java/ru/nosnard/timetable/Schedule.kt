package ru.nosnard.timetable

import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

data class Lesson(val subject: String, val teacher: String, val room: String)

data class LessonSlot(val start: String, val end: String, val lesson: Lesson?) {
    fun startTime() = LocalTime.parse(start)
    fun endTime() = LocalTime.parse(end)
}

object Schedule {
    val times = listOf(
        "08:00" to "08:40", "08:50" to "09:30", "09:40" to "10:20", "10:35" to "11:15",
        "11:25" to "12:05", "12:15" to "12:55", "13:05" to "13:45", "13:55" to "14:35"
    )
    private fun l(s: String, t: String, r: String) = Lesson(s, t, r)
    val days = listOf("Понедельник", "Вторник", "Среда", "Четверг", "Пятница")
    val shortDays = listOf("ПН", "ВТ", "СР", "ЧТ", "ПТ")
    val week: List<List<LessonSlot>> = listOf(
        listOf(
            l("Разговоры о важном", "Галямина Е. В.", "42"), l("Русский язык", "Галямина Е. В.", "42"),
            l("ОБЗР", "Гордеев А. В.", "24"), l("География", "Гордеев А. В.", "24"),
            l("Алгебра", "Качина Л. Н.", "47"), l("Биология", "Светкина О. Н.", "43"),
            l("Труд", "Сатышева Т. В.", "41"), l("Физкультура", "Горностаев С. Б.", "Спортзал")
        ),
        listOf(
            l("Россия", "Галямина Е. В.", "42"), l("Литература", "Галямина Е. В.", "42"),
            l("География", "Гордеев А. В.", "24"), l("Английский язык", "Красильникова С. А.", "46"),
            l("Алгебра", "Качина Л. Н.", "47"), l("История", "Трошина А. А.", "33"),
            l("Химия", "Граббан А. А.", "38"), l("Информатика", "Иванова Е. В.", "28")
        ),
        listOf(
            l("Вероятность", "Качина Л. Н.", "—"), l("Физкультура", "Горностаев С. Б.", "Спортзал"),
            l("Химия", "Граббан А. А.", "38"), l("Алгебра", "Качина Л. Н.", "47"),
            l("Обществознание", "Тимошина Т. А.", "25"), null, null, null
        ),
        listOf(
            l("Геометрия", "Качина Л. Н.", "47"), l("Химия", "Граббан А. А.", "38"),
            l("Физика", "Дубинкина Т. А.", "32"), l("Русский язык", "Галямина Е. В.", "42"),
            l("Литература", "Галямина Е. В.", "42"), null, null, null
        ),
        listOf(
            l("Геометрия", "Качина Л. Н.", "47"), l("Биология", "Светкина О. Н.", "43"),
            l("История", "Трошина А. А.", "33"), l("Английский язык", "Красильникова С. А.", "46"),
            l("Физика", "Дубинкина Т. А.", "32"), l("Физика", "Дубинкина Т. А.", "32"), null, null
        )
    ).map { lessons -> times.mapIndexed { i, pair -> LessonSlot(pair.first, pair.second, lessons[i]) } }

    fun dayIndex(date: LocalDate = LocalDate.now()): Int = date.dayOfWeek.value - 1
    fun currentLesson(slots: List<LessonSlot>, now: LocalTime = LocalTime.now()): Int =
        slots.indexOfFirst { it.lesson != null && !now.isBefore(it.startTime()) && now.isBefore(it.endTime()) }
    fun nextLesson(slots: List<LessonSlot>, now: LocalTime = LocalTime.now()): Int =
        slots.indexOfFirst { it.lesson != null && now.isBefore(it.startTime()) }
    fun status(slots: List<LessonSlot>, now: LocalTime = LocalTime.now()): String {
        val current = currentLesson(slots, now)
        if (current >= 0) return "Сейчас идёт ${current + 1}-й урок · до ${slots[current].end}"
        val next = nextLesson(slots, now)
        if (next >= 0) return "Перемена · следующий урок в ${slots[next].start}"
        return if (now.isBefore(slots.first().startTime())) "Уроки ещё не начались" else "Уроки на сегодня закончились"
    }
    fun nextBoundary(slots: List<LessonSlot>, now: LocalTime = LocalTime.now()): LocalTime? =
        slots.flatMap { listOf(it.startTime(), it.endTime()) }.filter { it.isAfter(now) }.minOrNull()
    val timeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
}
