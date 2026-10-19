package com.alexmollard.launcher.widgets

import android.app.Activity
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.RemoteViews
import android.widget.TextView
import com.alexmollard.launcher.R

/** Debug APK only. Every instance owns its own counter, with no effect on other applications. */
class FixtureWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { update(context, it) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == INCREMENT) {
            val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            val manager = AppWidgetManager.getInstance(context)
            if (manager.getAppWidgetInfo(id)?.provider?.className != javaClass.name) return
            val prefs = context.getSharedPreferences("debug_widget_fixture", 0)
            prefs.edit().putInt("count_$id", prefs.getInt("count_$id", 0) + 1).commit()
            update(context, id)
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        val edit = context.getSharedPreferences("debug_widget_fixture", 0).edit()
        appWidgetIds.forEach { edit.remove("count_$it") }
        edit.commit()
    }

    companion object {
        private const val INCREMENT = "com.alexmollard.launcher.DEBUG_WIDGET_INCREMENT"
        fun update(context: Context, id: Int) {
            val count = context.getSharedPreferences("debug_widget_fixture", 0).getInt("count_$id", 0)
            val views = RemoteViews(context.packageName, R.layout.fixture_widget)
            views.setTextViewText(R.id.fixture_count, "Taps: $count")
            val intent = Intent(context, FixtureWidgetProvider::class.java).apply {
                action = INCREMENT
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            }
            views.setOnClickPendingIntent(R.id.fixture_increment, PendingIntent.getBroadcast(context, id, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
            AppWidgetManager.getInstance(context).updateAppWidget(id, views)
        }
    }
}

/** Required configuration lets emulator tests prove successful and cancelled setup paths. */
class FixtureWidgetConfigurationActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val info = AppWidgetManager.getInstance(this).getAppWidgetInfo(id)
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID || info?.provider?.className != FixtureWidgetProvider::class.java.name) {
            finish()
            return
        }
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 64, 32, 32)
            addView(TextView(this@FixtureWidgetConfigurationActivity).apply {
                text = "Launcher test widget\nA native, interactive counter for emulator validation."
                textSize = 20f
            })
            addView(Button(this@FixtureWidgetConfigurationActivity).apply {
                text = "Add test widget"
                setOnClickListener {
                    FixtureWidgetProvider.update(this@FixtureWidgetConfigurationActivity, id)
                    setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
                    finish()
                }
            })
            addView(Button(this@FixtureWidgetConfigurationActivity).apply {
                text = "Cancel setup"
                setOnClickListener { finish() }
            })
        }
        setContentView(container)
    }
}
