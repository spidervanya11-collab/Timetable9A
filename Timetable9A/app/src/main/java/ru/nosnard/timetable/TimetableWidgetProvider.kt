package ru.nosnard.timetable

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class TimetableWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { updateOne(context, manager, it) }
        scheduleNextUpdate(context)
    }

    companion object {
        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, TimetableWidgetProvider::class.java))
            ids.forEach { updateOne(context, manager, it) }
            scheduleNextUpdate(context)
        }

        private fun updateOne(context: Context, manager: AppWidgetManager, id: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_timetable)
            val date = LocalDate.now()
            val day = Schedule.dayIndex(date)
            val today = day in 0..4
            views.setTextViewText(R.id.widgetDay, if (today) Schedule.days[day] else "Выходной")
            if (!today) {
                views.setTextViewText(R.id.widgetStatus, "Будни начнутся в понедельник")
                for (i in 1..8) views.setViewVisibility(rowId(i), android.view.View.GONE)
            } else {
                val slots = Schedule.week[day]
                val now = LocalTime.now()
                views.setTextViewText(R.id.widgetStatus, Schedule.status(slots, now))
                val current = Schedule.currentLesson(slots, now)
                for (i in 1..8) {
                    val slot = slots[i - 1]
                    val row = rowId(i)
                    if (slot.lesson == null) {
                        views.setViewVisibility(row, android.view.View.GONE)
                    } else {
                        views.setViewVisibility(row, android.view.View.VISIBLE)
                        views.setTextViewText(timeId(i), "${slot.start}–${slot.end}")
                        views.setTextViewText(subjectId(i), slot.lesson.subject)
                        views.setTextColor(subjectId(i), if (i - 1 == current) 0xFFE9D5FF.toInt() else 0xFFFFFFFF.toInt())
                        views.setTextColor(timeId(i), if (i - 1 == current) 0xFFE9D5FF.toInt() else 0xFFD8C7E8.toInt())
                        if (i - 1 == current) views.setInt(row, "setBackgroundResource", R.drawable.pill_bg)
                        else views.setInt(row, "setBackgroundColor", 0x00000000)
                    }
                }
            }
            val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            views.setOnClickPendingIntent(R.id.widgetRoot, open)
            manager.updateAppWidget(id, views)
        }

        fun scheduleNextUpdate(context: Context) {
            val day = Schedule.dayIndex()
            if (day !in 0..4) return
            val next = Schedule.nextBoundary(Schedule.week[day]) ?: return
            val trigger = LocalDate.now().atTime(next).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli() + 1500L
            val intent = Intent(context, TimetableWidgetProvider::class.java).setAction("ru.nosnard.timetable.UPDATE_WIDGET")
            val pending = PendingIntent.getBroadcast(context, 77, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
            else alarm.set(AlarmManager.RTC_WAKEUP, trigger, pending)
        }

        private fun rowId(i: Int) = when(i) { 1 -> R.id.row1; 2 -> R.id.row2; 3 -> R.id.row3; 4 -> R.id.row4; 5 -> R.id.row5; 6 -> R.id.row6; 7 -> R.id.row7; else -> R.id.row8 }
        private fun timeId(i: Int) = when(i) { 1 -> R.id.time1; 2 -> R.id.time2; 3 -> R.id.time3; 4 -> R.id.time4; 5 -> R.id.time5; 6 -> R.id.time6; 7 -> R.id.time7; else -> R.id.time8 }
        private fun subjectId(i: Int) = when(i) { 1 -> R.id.subject1; 2 -> R.id.subject2; 3 -> R.id.subject3; 4 -> R.id.subject4; 5 -> R.id.subject5; 6 -> R.id.subject6; 7 -> R.id.subject7; else -> R.id.subject8 }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == "ru.nosnard.timetable.UPDATE_WIDGET") updateAll(context)
    }
}

class SystemEventsReceiver : android.content.BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        TimetableWidgetProvider.updateAll(context)
    }
}
