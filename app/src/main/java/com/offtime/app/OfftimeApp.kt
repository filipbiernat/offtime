package com.offtime.app

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import com.offtime.app.data.OfftimePrefs
import com.offtime.app.widget.WidgetUpdater

class OfftimeApp : Application() {

    private val unlockReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_USER_PRESENT) {
                WidgetUpdater.updateAll(context)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        LocaleHelper.applyAppLocale(OfftimePrefs(this).languageTag)

        val filter = IntentFilter(Intent.ACTION_USER_PRESENT)
        ContextCompat.registerReceiver(
            this,
            unlockReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }
}
