package ru.nosnard.timetable

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.os.Handler
import android.os.Looper
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class MainActivity : Activity() {
    private var selectedDay = Schedule.dayIndex().coerceIn(0, 4)
    private lateinit var content: LinearLayout
    private lateinit var tabs: LinearLayout
    private lateinit var status: TextView
    private lateinit var clockView: TextView
    private var lastDate: LocalDate = LocalDate.now()
    private val handler = Handler(Looper.getMainLooper())
    private val refreshTask = object : Runnable {
        override fun run() {
            clockView.text = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
            if (LocalDate.now() != lastDate) {
                lastDate = LocalDate.now()
                selectedDay = Schedule.dayIndex().coerceIn(0, 4)
            }
            renderDay()
            handler.postDelayed(this, 30_000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(19, 11, 34)
        window.navigationBarColor = Color.rgb(19, 11, 34)
        buildUi()
        renderDay()
        TimetableWidgetProvider.updateAll(this)
    }

    override fun onResume() {
        super.onResume()
        if (::content.isInitialized) { renderDay(); handler.removeCallbacks(refreshTask); handler.post(refreshTask) }
    }

    override fun onPause() {
        handler.removeCallbacks(refreshTask)
        super.onPause()
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(12))
            setBackgroundColor(Color.rgb(19, 11, 34))
        }
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val heading = TextView(this).apply {
            text = "РАСПИСАНИЕ 9А\nТВОЯ НЕДЕЛЯ"
            setTextColor(Color.WHITE); textSize = 23f; typeface = Typeface.DEFAULT_BOLD
        }
        top.addView(heading, LinearLayout.LayoutParams(0, -2, 1f))
        clockView = TextView(this).apply { text = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")); setTextColor(Color.rgb(216,180,254)); textSize = 20f; typeface = Typeface.DEFAULT_BOLD }
        top.addView(clockView)
        root.addView(top)
        val date = TextView(this).apply {
            text = LocalDate.now().format(DateTimeFormatter.ofPattern("d MMMM, EEEE", Locale("ru"))).replaceFirstChar { it.uppercase() }
            setTextColor(Color.rgb(177,145,205)); textSize = 13f
            setPadding(0, dp(5), 0, dp(16))
        }
        root.addView(date)

        val horizontal = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
        tabs = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        Schedule.shortDays.forEachIndexed { index, label ->
            val b = Button(this).apply {
                text = label; textSize = 12f; isAllCaps = false; setTextColor(Color.WHITE)
                setPadding(dp(10), 0, dp(10), 0)
                background = rounded(if (index == selectedDay) 0xFF7541A5.toInt() else 0xFF2A1B3B.toInt(), 16)
                setOnClickListener { selectedDay = index; renderDay() }
            }
            val lp = LinearLayout.LayoutParams(dp(54), dp(42)); lp.marginEnd = dp(8)
            tabs.addView(b, lp)
        }
        horizontal.addView(tabs)
        root.addView(horizontal)

        status = TextView(this).apply {
            setTextColor(Color.rgb(235, 215, 255)); textSize = 13f
            background = rounded(0xFF39234F.toInt(), 14)
            setPadding(dp(13), dp(12), dp(13), dp(12))
        }
        val statusLp = LinearLayout.LayoutParams(-1, -2); statusLp.topMargin = dp(14); statusLp.bottomMargin = dp(12)
        root.addView(status, statusLp)

        val scroll = ScrollView(this).apply { clipToPadding = false }
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val help = TextView(this).apply {
            text = "＋  Добавить виджет на экран"
            gravity = Gravity.CENTER; setTextColor(Color.rgb(216,180,254)); textSize = 14f
            setPadding(0, dp(14), 0, dp(8))
            setOnClickListener { showWidgetHelp() }
        }
        root.addView(help)
        setContentView(root)
    }

    private fun renderDay() {
        status.text = if (selectedDay == Schedule.dayIndex()) Schedule.status(Schedule.week[selectedDay]) else "Расписание на ${Schedule.days[selectedDay].lowercase()}"
        for (i in 0 until tabs.childCount) {
            (tabs.getChildAt(i) as Button).background = rounded(if (i == selectedDay) 0xFF7541A5.toInt() else 0xFF2A1B3B.toInt(), 16)
        }
        content.removeAllViews()
        Schedule.week[selectedDay].forEachIndexed { index, slot ->
            val lesson = slot.lesson ?: return@forEachIndexed
            val now = LocalTime.now()
            val active = selectedDay == Schedule.dayIndex() && !now.isBefore(slot.startTime()) && now.isBefore(slot.endTime())
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                background = rounded(if (active) 0xFF563078.toInt() else 0xFF241632.toInt(), 17)
                setPadding(dp(13), dp(13), dp(13), dp(13))
            }
            val number = TextView(this).apply {
                text = "${index + 1}"; textSize = 18f; typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.rgb(216,180,254)); gravity = Gravity.CENTER
            }
            card.addView(number, LinearLayout.LayoutParams(dp(30), -2))
            val details = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(10), 0, 0, 0) }
            val subject = TextView(this).apply { text = lesson.subject; textSize = 16f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE) }
            val teacher = TextView(this).apply { text = "${lesson.teacher} · каб. ${lesson.room}"; textSize = 12f; setTextColor(Color.rgb(185,160,205)); setPadding(0, dp(3), 0, 0) }
            details.addView(subject); details.addView(teacher)
            card.addView(details, LinearLayout.LayoutParams(0, -2, 1f))
            val time = TextView(this).apply { text = "${slot.start}\n${slot.end}"; textSize = 12f; gravity = Gravity.END; setTextColor(if (active) 0xFFE9D5FF.toInt() else Color.WHITE); typeface = Typeface.DEFAULT_BOLD }
            card.addView(time)
            val lp = LinearLayout.LayoutParams(-1, -2); lp.bottomMargin = dp(9)
            content.addView(card, lp)
        }
        if (content.childCount == 0) {
            content.addView(TextView(this).apply { text = "На этот день уроки не указаны"; setTextColor(Color.WHITE); textSize = 15f; setPadding(dp(12), dp(25), dp(12), dp(25)) })
        }
    }

    private fun showWidgetHelp() {
        AlertDialog.Builder(this)
            .setTitle("Как добавить виджет")
            .setMessage("1. Вернись на главный экран телефона.\n2. Нажми и удерживай пустое место.\n3. Открой раздел «Виджеты».\n4. Найди «Расписание 9А».\n5. Удерживай виджет и перетащи его на экран.\n\nВиджет будет менять день и подсвечивать текущий урок по времени телефона.")
            .setPositiveButton("Понятно", null).show()
    }

    private fun rounded(color: Int, radius: Int): GradientDrawable = GradientDrawable().apply { setColor(color); cornerRadius = dp(radius).toFloat() }
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
