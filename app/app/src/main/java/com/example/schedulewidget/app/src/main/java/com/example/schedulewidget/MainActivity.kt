package com.example.schedulewidget

import android.app.TimePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.tabs.TabLayout
import java.time.DayOfWeek
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private val days = listOf(
        DayOfWeek.MONDAY to "Пн",
        DayOfWeek.TUESDAY to "Вт",
        DayOfWeek.WEDNESDAY to "Ср",
        DayOfWeek.THURSDAY to "Чт",
        DayOfWeek.FRIDAY to "Пт",
        DayOfWeek.SATURDAY to "Сб",
        DayOfWeek.SUNDAY to "Вс"
    )

    private var selectedDay = DayOfWeek.MONDAY
    private lateinit var repo: ScheduleRepository
    private lateinit var adapter: LessonAdapter
    private val lessons = mutableListOf<Lesson>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        repo = ScheduleRepository(this)
        val tabLayout = findViewById<TabLayout>(R.id.tabDays)
        val recycler = findViewById<RecyclerView>(R.id.rvLessons)
        val btnAdd = findViewById<Button>(R.id.btnAddLesson)
        val btnSave = findViewById<Button>(R.id.btnSaveAndUpdate)

        days.forEach { (_, label) ->
            tabLayout.addTab(tabLayout.newTab().setText(label))
        }

        val initialIndex = days.indexOfFirst { it.first == selectedDay }.coerceAtLeast(0)
        tabLayout.getTabAt(initialIndex)?.select()

        adapter = LessonAdapter(
            items = lessons,
            onEdit = { pos -> showLessonDialog(pos) },
            onDelete = { pos ->
                lessons.removeAt(pos)
                reindexAndNotify()
            }
        )
        recycler.layoutManager = LinearLayoutManager(this)
        recycler.adapter = adapter

        loadDay(selectedDay)

        tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                selectedDay = days[tab.position].first
                loadDay(selectedDay)
            }
            override fun onTabUnselected(tab: TabLayout.Tab) = Unit
            override fun onTabReselected(tab: TabLayout.Tab) = Unit
        })

        btnAdd.setOnClickListener { showLessonDialog(null) }
        btnSave.setOnClickListener {
            repo.saveLessonsForDay(selectedDay, lessons)
            ScheduleWidgetProvider.updateAllWidgets(this)
            WidgetAlarmScheduler.scheduleNextTick(this)
            finish()
        }
    }

    private fun loadDay(day: DayOfWeek) {
        lessons.clear()
        lessons.addAll(repo.getLessonsForDay(day))
        adapter.notifyDataSetChanged()
    }

    private fun reindexAndNotify() {
        val sorted = lessons.sortedBy { it.startMinutes }
            .mapIndexed { idx, l -> l.copy(number = idx + 1) }
        lessons.clear()
        lessons.addAll(sorted)
        adapter.notifyDataSetChanged()
    }

    private fun showLessonDialog(editIndex: Int?) {
        val existing = editIndex?.let { lessons[it] }
        val inputSubject = EditText(this).apply {
            hint = "Название предмета"
            setText(existing?.subject ?: "")
        }
        var startMin = existing?.startMinutes ?: (9 * 60)
        var endMin = existing?.endMinutes ?: (9 * 60 + 45)

        val btnStart = Button(this).apply { text = "Начало: ${fmt(startMin)}" }
        val btnEnd = Button(this).apply { text = "Конец: ${fmt(endMin)}" }

        btnStart.setOnClickListener {
            TimePickerDialog(this, { _, h, m ->
                startMin = h * 60 + m
                btnStart.text = "Начало: ${fmt(startMin)}"
            }, startMin / 60, startMin % 60, true).show()
        }
        btnEnd.setOnClickListener {
            TimePickerDialog(this, { _, h, m ->
                endMin = h * 60 + m
                btnEnd.text = "Конец: ${fmt(endMin)}"
            }, endMin / 60, endMin % 60, true).show()
        }

        val container = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(48, 24, 48, 8)
            addView(inputSubject)
            addView(btnStart)
            addView(btnEnd)
        }

        AlertDialog.Builder(this)
            .setTitle(if (existing == null) "Новый урок" else "Редактировать урок")
            .setView(container)
            .setPositiveButton("ОК") { _, _ ->
                val name = inputSubject.text.toString().trim().ifEmpty { "Урок" }
                val item = Lesson(
                    number = (editIndex ?: lessons.size) + 1,
                    subject = name,
                    startMinutes = startMin,
                    endMinutes = endMin.coerceAtLeast(startMin + 1)
                )
                if (editIndex == null) lessons.add(item) else lessons[editIndex] = item
                reindexAndNotify()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun fmt(m: Int): String =
        String.format(Locale.ROOT, "%02d:%02d", m / 60, m % 60)

    private class LessonAdapter(
        private val items: List<Lesson>,
        private val onEdit: (Int) -> Unit,
        private val onDelete: (Int) -> Unit
    ) : RecyclerView.Adapter<LessonAdapter.VH>() {

        class VH(v: View) : RecyclerView.ViewHolder(v) {
            val tvTitle: TextView = v.findViewById(R.id.tvLessonTitle)
            val tvTime: TextView = v.findViewById(R.id.tvLessonTime)
            val btnDelete: ImageButton = v.findViewById(R.id.btnDeleteLesson)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_lesson, parent, false)
            return VH(view)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = items[position]
            holder.tvTitle.text = "${item.number}. ${item.subject}"
            holder.tvTime.text = "${fmt(item.startMinutes)} – ${fmt(item.endMinutes)}"
            holder.itemView.setOnClickListener { onEdit(position) }
            holder.btnDelete.setOnClickListener { onDelete(position) }
        }

        override fun getItemCount(): Int = items.size

        private fun fmt(m: Int): String =
            String.format(Locale.ROOT, "%02d:%02d", m / 60, m % 60)
    }
}
