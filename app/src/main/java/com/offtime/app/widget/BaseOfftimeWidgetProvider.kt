package com.offtime.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.RemoteViews
import com.offtime.app.Formatters
import com.offtime.app.LocaleHelper
import com.offtime.app.MainActivity
import com.offtime.app.R
import com.offtime.app.data.OfftimePrefs
import com.offtime.app.data.UsageStatsRepository
import com.offtime.app.model.OfftimeSummary

abstract class BaseOfftimeWidgetProvider : AppWidgetProvider() {

    protected abstract val layoutResId: Int
    protected abstract val showsTimeRange: Boolean
    protected abstract val hasRefreshButton: Boolean

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_REFRESH_WIDGET) {
            val pendingResult = goAsync()
            val appContext = context.applicationContext
            WidgetUpdater.updateAll(appContext, isRefreshing = true)
            Handler(Looper.getMainLooper()).postDelayed({
                try {
                    WidgetUpdater.updateAll(appContext, isRefreshing = false)
                } finally {
                    pendingResult.finish()
                }
            }, REFRESH_SPIN_DURATION_MS)
            return
        }
        super.onReceive(context, intent)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        render(context, appWidgetManager, appWidgetIds, isRefreshing = false)
    }

    internal fun render(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
        isRefreshing: Boolean
    ) {
        val summary = UsageStatsRepository.loadSummary(context)
        val langTag = OfftimePrefs(context).languageTag
        val locCtx = LocaleHelper.localizedContext(context, langTag)

        for (appWidgetId in appWidgetIds) {
            val views = buildRemoteViews(context, locCtx, summary, isRefreshing)
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }

    private fun buildRemoteViews(
        baseContext: Context,
        locCtx: Context,
        summary: OfftimeSummary,
        isRefreshing: Boolean
    ): RemoteViews {
        val views = RemoteViews(baseContext.packageName, layoutResId)

        views.setTextViewText(R.id.tv_night_label, locCtx.getString(R.string.label_night))
        views.setTextViewText(R.id.tv_last_label, locCtx.getString(R.string.label_last))

        val noData = locCtx.getString(R.string.label_no_data)

        if (!summary.hasPermission) {
            views.setTextViewText(R.id.tv_night_duration, locCtx.getString(R.string.label_no_access))
            views.setTextViewText(R.id.tv_last_duration, noData)
            if (showsTimeRange) {
                views.setTextViewText(R.id.tv_night_range, locCtx.getString(R.string.widget_tap_for_access))
                views.setTextViewText(R.id.tv_last_range, "")
            }
        } else {
            val night = summary.nightInterval
            if (night != null) {
                views.setTextViewText(R.id.tv_night_duration, Formatters.formatDuration(night.durationMillis, locCtx))
                if (showsTimeRange) {
                    views.setTextViewText(R.id.tv_night_range, Formatters.formatRange(night.startMillis, night.endMillis))
                }
            } else {
                views.setTextViewText(R.id.tv_night_duration, noData)
                if (showsTimeRange) {
                    views.setTextViewText(R.id.tv_night_range, "")
                }
            }

            val last = summary.lastInterval
            if (last != null) {
                views.setTextViewText(R.id.tv_last_duration, Formatters.formatDuration(last.durationMillis, locCtx))
                if (showsTimeRange) {
                    views.setTextViewText(R.id.tv_last_range, Formatters.formatRange(last.startMillis, last.endMillis))
                }
            } else {
                views.setTextViewText(R.id.tv_last_duration, noData)
                if (showsTimeRange) {
                    views.setTextViewText(R.id.tv_last_range, "")
                }
            }
        }

        val openIntent = Intent(baseContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            baseContext,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

        if (hasRefreshButton) {
            if (isRefreshing) {
                views.setViewVisibility(R.id.btn_widget_refresh, View.GONE)
                views.setViewVisibility(R.id.pb_widget_refresh, View.VISIBLE)
            } else {
                views.setViewVisibility(R.id.btn_widget_refresh, View.VISIBLE)
                views.setViewVisibility(R.id.pb_widget_refresh, View.GONE)
            }

            val refreshIntent = Intent(baseContext, javaClass).apply {
                action = ACTION_REFRESH_WIDGET
            }
            val refreshPending = PendingIntent.getBroadcast(
                baseContext,
                layoutResId,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.btn_widget_refresh, refreshPending)
        }

        return views
    }

    companion object {
        const val ACTION_REFRESH_WIDGET = "com.offtime.app.ACTION_REFRESH_WIDGET"
        private const val REFRESH_SPIN_DURATION_MS = 500L
    }
}
