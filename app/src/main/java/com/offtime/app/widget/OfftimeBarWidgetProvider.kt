package com.offtime.app.widget

import com.offtime.app.R

class OfftimeBarWidgetProvider : BaseOfftimeWidgetProvider() {
    override val layoutResId: Int = R.layout.widget_bar
    override val showsTimeRange: Boolean = true
    override val hasRefreshButton: Boolean = true
}
