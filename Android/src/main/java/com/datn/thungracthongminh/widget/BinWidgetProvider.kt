package com.datn.thungracthongminh.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.datn.thungracthongminh.MainActivity
import com.datn.thungracthongminh.R
import com.datn.thungracthongminh.data.model.TelemetryData
import com.datn.thungracthongminh.util.Strings

class BinWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId, null)
        }
    }

    companion object {
        fun updateWidget(context: Context, telemetry: TelemetryData) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val thisWidget = ComponentName(context, BinWidgetProvider::class.java)
            val allWidgetIds = appWidgetManager.getAppWidgetIds(thisWidget)
            for (widgetId in allWidgetIds) {
                updateAppWidget(context, appWidgetManager, widgetId, telemetry)
            }
        }

        private fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            telemetry: TelemetryData?
        ) {
            val strings = Strings.vi
            val views = RemoteViews(context.packageName, R.layout.bin_widget)

            views.setTextViewText(R.id.widget_title, strings.widgetTitle)

            if (telemetry != null) {
                val fillPct = telemetry.fill_pct?.coerceIn(0f, 100f)?.toInt()
                if (fillPct == null) {
                    views.setTextViewText(
                        R.id.widget_fill_text,
                        strings.widgetFillLabel.format(0).replace("0%", "--%")
                    )
                    views.setProgressBar(R.id.widget_progress_bar, 100, 0, true)
                } else {
                    views.setTextViewText(
                        R.id.widget_fill_text,
                        strings.widgetFillLabel.format(fillPct)
                    )
                    views.setProgressBar(R.id.widget_progress_bar, 100, fillPct, false)
                }

                if (fillPct != null && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                    val colorHex = if (fillPct >= 85) {
                        "#FF7A7A"
                    } else if (fillPct >= 70) {
                        "#FFC766"
                    } else {
                        "#42D9A3"
                    }
                    try {
                        views.setColorStateList(
                            R.id.widget_progress_bar,
                            "setProgressTintList",
                            android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor(colorHex))
                        )
                    } catch (e: Exception) {
                        // Safe fallback
                    }
                }

                val weightStr = telemetry.weight_g?.let { weight ->
                    if (weight >= 1000f) {
                        "%.1f kg".format(weight / 1000f)
                    } else {
                        "${weight.toInt()} g"
                    }
                } ?: "--"
                views.setTextViewText(
                    R.id.widget_weight_text,
                    strings.widgetWeightLabel.format(weightStr)
                )
            } else {
                views.setTextViewText(R.id.widget_fill_text, strings.widgetFillLabel.format(0).replace("0%", "--%"))
                views.setProgressBar(R.id.widget_progress_bar, 100, 0, true)
                views.setTextViewText(R.id.widget_weight_text, strings.widgetWeightLabel.format("--"))
            }

            val intent = Intent(context, MainActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_title, pendingIntent)
            views.setOnClickPendingIntent(R.id.widget_fill_text, pendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
