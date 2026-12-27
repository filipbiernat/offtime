package com.offtime.app.widget

import com.offtime.app.R

class OfftimeSplitWidgetProvider : BaseOfftimeWidgetProvider() {
    override val layoutResId: Int = R.layout.widget_split
    override val showsTimeRange: Boolean = true
    override val hasRefreshButton: Boolean = true
}
