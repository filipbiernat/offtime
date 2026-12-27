package com.offtime.app.widget

import com.offtime.app.R

class OfftimeCompactWidgetProvider : BaseOfftimeWidgetProvider() {
    override val layoutResId: Int = R.layout.widget_compact
    override val showsTimeRange: Boolean = false
    override val hasRefreshButton: Boolean = false
}
