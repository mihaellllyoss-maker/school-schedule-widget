package com.example.schedulewidget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import java.time.LocalDateTime

class ScheduleWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (id in appWidgetIds) {
            updateWidget(context, appWidgetManager, id)
        }
        WidgetAlarmScheduler.scheduleNextTick(context)
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        WidgetAlarmScheduler.scheduleNextTick(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_TICK,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_SCREEN_ON -> {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(
                    ComponentName(context, ScheduleWidgetProvider::class.java)
                )
                for (id in ids) {
                    updateWidget(context, manager, id)
                }
                WidgetAlarmScheduler.scheduleNextTick(context)
            }
        }
    }

    companion object {
        const val ACTION_TICK = "com.example.schedulewidget.ACTION_TICK"

        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, ScheduleWidgetProvider::class.java)
            )
            for (id in ids) {
                updateWidget(context, manager, id)
            }
        }

        fun updateWidget(context: Context, manager: AppWidgetManager, appWidgetId: Int) {
            val repo = ScheduleRepository(context)
            val now = LocalDateTime.now()
            val lessons = repo.getLessonsForDay(now.dayOfWeek)
            val state = ScheduleEngine.compute(now, lessons)

            val views = RemoteViews(context.packageName, R.layout.widget_schedule)
            views.setTextViewText(R.id.tvDay, state.dayLabel)
            views.setTextViewText(R.id.tvTime, state.timeLabel)
            views.setTextViewText(R.id.tvTitle, state.title)

            if (state.subtitle.isBlank()) {
                views.setViewVisibility(R.id.tvSubtitle, View.GONE)
            } else {
                views.setViewVisibility(R.id.tvSubtitle, View.VISIBLE)
                views.setTextViewText(R.id.tvSubtitle, state.subtitle)
            }

            views.setTextViewText(R.id.tvCountdown, state.countdownLabel)

            if (state.nextLabel.isBlank()) {
                views.setViewVisibility(R.id.tvNext, View.GONE)
            } else {
                views.setViewVisibility(R.id.tvNext, View.VISIBLE)
                views.setTextViewText(R.id.tvNext, state.nextLabel)
            }

            val openAppIntent = Intent(context, MainActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widgetRoot, pendingIntent)

            manager.updateAppWidget(appWidgetId, views)
        }
    }
}
