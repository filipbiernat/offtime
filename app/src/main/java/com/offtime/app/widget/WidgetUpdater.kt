package com.offtime.app.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context

object WidgetUpdater {

    private val providers: List<BaseOfftimeWidgetProvider> = listOf(
        OfftimeBarWidgetProvider(),
        OfftimeCompactWidgetProvider(),
        OfftimeSplitWidgetProvider()
    )

    fun updateAll(context: Context, isRefreshing: Boolean = false) {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext)

        for (provider in providers) {
            val component = ComponentName(appContext, provider.javaClass)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isNotEmpty()) {
                provider.render(appContext, manager, ids, isRefreshing)
            }
        }
    }
}
