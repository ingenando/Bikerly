package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R

/**
 * Widget 2x1 OLED negro `#000000` + acento azul Pixel `#A8C7FA`:
 * muestra odómetro y autonomía reales (sin datos falsos).
 */
class CopilotoWidget2x1Provider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val snapshot = WidgetDataStore.read(context)
        for (widgetId in appWidgetIds) {
            val views = CopilotoWidgets.build2x1Views(context, snapshot)
            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }
}

/**
 * Widget 2x2 OLED negro `#000000` + acento azul Pixel `#A8C7FA`:
 * muestra odómetro, autonomía y botón grande "Iniciar viaje" con arranque de un toque directo a Grabando.
 */
class CopilotoWidget2x2Provider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val snapshot = WidgetDataStore.read(context)
        for (widgetId in appWidgetIds) {
            val views = CopilotoWidgets.build2x2Views(context, snapshot)
            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }
}

object CopilotoWidgets {
    const val EXTRA_START_TRIP_NOW = "start_trip_now"

    fun build2x1Views(context: Context, snapshot: WidgetSnapshot): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_copiloto_2x1)
        views.setTextViewText(R.id.widget_odometer_value, snapshot.odometerText)
        views.setTextViewText(R.id.widget_autonomy_value, snapshot.autonomyText)
        views.setOnClickPendingIntent(R.id.widget_root_2x1, openAppPendingIntent(context, 2101))
        return views
    }

    fun build2x2Views(context: Context, snapshot: WidgetSnapshot): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_copiloto_2x2)
        views.setTextViewText(R.id.widget_odometer_value, snapshot.odometerText)
        views.setTextViewText(R.id.widget_autonomy_value, snapshot.autonomyText)
        views.setOnClickPendingIntent(R.id.widget_root_2x2, openAppPendingIntent(context, 2201))
        views.setOnClickPendingIntent(R.id.widget_start_trip_btn, startTripOneTapPendingIntent(context))
        return views
    }

    fun updateAll(context: Context) {
        runCatching {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val snapshot = WidgetDataStore.read(context)

            val ids2x1 = manager.getAppWidgetIds(ComponentName(context, CopilotoWidget2x1Provider::class.java))
            if (ids2x1.isNotEmpty()) {
                val views2x1 = build2x1Views(context, snapshot)
                ids2x1.forEach { manager.updateAppWidget(it, views2x1) }
            }

            val ids2x2 = manager.getAppWidgetIds(ComponentName(context, CopilotoWidget2x2Provider::class.java))
            if (ids2x2.isNotEmpty()) {
                val views2x2 = build2x2Views(context, snapshot)
                ids2x2.forEach { manager.updateAppWidget(it, views2x2) }
            }
        }
    }

    private fun openAppPendingIntent(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun startTripOneTapPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            action = "com.example.widget.ACTION_START_TRIP_NOW"
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_START_TRIP_NOW, true)
        }
        return PendingIntent.getActivity(
            context,
            2202,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
