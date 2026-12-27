package com.offtime.app

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.widget.ArrayAdapter
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.offtime.app.data.OfftimePrefs
import com.offtime.app.data.UsageStatsRepository
import com.offtime.app.widget.WidgetUpdater

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: OfftimePrefs
    private lateinit var adapter: IntervalAdapter

    private lateinit var cardPermission: View
    private lateinit var cardSummary: View
    private lateinit var btnRefresh: View
    private lateinit var tvNightDuration: TextView
    private lateinit var tvNightRange: TextView
    private lateinit var tvLastDuration: TextView
    private lateinit var tvLastRange: TextView
    private lateinit var tvSettingsMeta: TextView
    private lateinit var tvFallbackNotice: TextView
    private lateinit var tvEmpty: TextView
    private lateinit var rvIntervals: RecyclerView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = OfftimePrefs(this)
        setContentView(R.layout.activity_main)

        val rootMain = findViewById<View>(R.id.root_main)
        val baseLeft = rootMain.paddingLeft
        val baseTop = rootMain.paddingTop
        val baseRight = rootMain.paddingRight
        val baseBottom = rootMain.paddingBottom

        cardPermission = findViewById(R.id.card_permission)
        cardSummary = findViewById(R.id.card_summary)
        btnRefresh = findViewById(R.id.btn_refresh)
        tvNightDuration = findViewById(R.id.tv_summary_night_duration)
        tvNightRange = findViewById(R.id.tv_summary_night_range)
        tvLastDuration = findViewById(R.id.tv_summary_last_duration)
        tvLastRange = findViewById(R.id.tv_summary_last_range)
        tvSettingsMeta = findViewById(R.id.tv_settings_meta)
        tvFallbackNotice = findViewById(R.id.tv_fallback_notice)
        tvEmpty = findViewById(R.id.tv_empty)
        rvIntervals = findViewById(R.id.rv_intervals)

        ViewCompat.setOnApplyWindowInsetsListener(rootMain) { v, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            v.setPadding(
                baseLeft + bars.left,
                baseTop + bars.top,
                baseRight + bars.right,
                baseBottom
            )
            val listBottomPad = bars.bottom + (16 * resources.displayMetrics.density).toInt()
            rvIntervals.setPadding(
                rvIntervals.paddingLeft,
                rvIntervals.paddingTop,
                rvIntervals.paddingRight,
                listBottomPad
            )
            insets
        }

        adapter = IntervalAdapter()
        rvIntervals.layoutManager = LinearLayoutManager(this)
        rvIntervals.adapter = adapter

        btnRefresh.setOnClickListener {
            btnRefresh.animate().rotationBy(360f).setDuration(350L).start()
            cardSummary.animate().cancel()
            cardSummary.alpha = 0.55f
            cardSummary.animate().alpha(1f).setDuration(220L).start()
            refreshData()
            WidgetUpdater.updateAll(this)
        }

        findViewById<View>(R.id.btn_settings).setOnClickListener {
            showSettingsDialog()
        }

        findViewById<View>(R.id.btn_grant_access).setOnClickListener {
            startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
        }
    }

    override fun onResume() {
        super.onResume()
        refreshData()
        WidgetUpdater.updateAll(this)
    }

    private fun refreshData() {
        val nowMillis = System.currentTimeMillis()
        val summary = UsageStatsRepository.loadSummary(this, nowMillis)
        val noData = getString(R.string.label_no_data)

        tvSettingsMeta.text = getString(
            R.string.settings_summary_fmt,
            prefs.minLastMinutes,
            prefs.nightStartHour,
            prefs.nightEndHour
        ) + " · " + getString(R.string.updated_at_fmt, Formatters.formatTimeWithSeconds(nowMillis))

        if (!summary.hasPermission) {
            cardPermission.visibility = View.VISIBLE
            tvFallbackNotice.visibility = View.GONE
            tvNightDuration.text = noData
            tvNightRange.text = ""
            tvLastDuration.text = noData
            tvLastRange.text = ""
            adapter.submit(emptyList(), null, null)
            tvEmpty.text = getString(R.string.label_empty_no_access)
            tvEmpty.visibility = View.VISIBLE
            return
        }

        cardPermission.visibility = View.GONE
        tvFallbackNotice.visibility = if (summary.usedScreenFallback) View.VISIBLE else View.GONE

        val night = summary.nightInterval
        if (night != null) {
            tvNightDuration.text = Formatters.formatDuration(night.durationMillis, this)
            tvNightRange.text = Formatters.formatRange(night.startMillis, night.endMillis)
        } else {
            tvNightDuration.text = noData
            tvNightRange.text = ""
        }

        val last = summary.lastInterval
        if (last != null) {
            tvLastDuration.text = Formatters.formatDuration(last.durationMillis, this)
            tvLastRange.text = Formatters.formatRange(last.startMillis, last.endMillis)
        } else {
            tvLastDuration.text = noData
            tvLastRange.text = ""
        }

        adapter.submit(summary.recent24h, night, last)
        if (summary.recent24h.isEmpty()) {
            tvEmpty.text = getString(R.string.label_empty_list)
            tvEmpty.visibility = View.VISIBLE
        } else {
            tvEmpty.visibility = View.GONE
        }
    }

    private fun showSettingsDialog() {
        val view = LayoutInflater.from(this).inflate(R.layout.dialog_settings, null)

        val spMinLast = view.findViewById<Spinner>(R.id.sp_min_last)
        val spNightStart = view.findViewById<Spinner>(R.id.sp_night_start)
        val spNightEnd = view.findViewById<Spinner>(R.id.sp_night_end)
        val rgLanguage = view.findViewById<RadioGroup>(R.id.rg_language)
        val rbEn = view.findViewById<RadioButton>(R.id.rb_lang_en)
        val rbPl = view.findViewById<RadioButton>(R.id.rb_lang_pl)

        val minLastLabels = OfftimePrefs.MIN_LAST_OPTIONS.map { getString(R.string.threshold_minutes_fmt, it) }
        val nightStartLabels = OfftimePrefs.NIGHT_START_OPTIONS.map { getString(R.string.hour_fmt, it) }
        val nightEndLabels = OfftimePrefs.NIGHT_END_OPTIONS.map { getString(R.string.hour_fmt, it) }

        spMinLast.adapter = makeDarkSpinnerAdapter(minLastLabels)
        spNightStart.adapter = makeDarkSpinnerAdapter(nightStartLabels)
        spNightEnd.adapter = makeDarkSpinnerAdapter(nightEndLabels)

        spMinLast.setSelection(OfftimePrefs.MIN_LAST_OPTIONS.indexOf(prefs.minLastMinutes).coerceAtLeast(0))
        spNightStart.setSelection(OfftimePrefs.NIGHT_START_OPTIONS.indexOf(prefs.nightStartHour).coerceAtLeast(0))
        spNightEnd.setSelection(OfftimePrefs.NIGHT_END_OPTIONS.indexOf(prefs.nightEndHour).coerceAtLeast(0))

        if (prefs.languageTag == LocaleHelper.LANG_PL) {
            rbPl.isChecked = true
        } else {
            rbEn.isChecked = true
        }

        AlertDialog.Builder(this, R.style.Theme_Offtime_Dialog)
            .setTitle(R.string.settings_title)
            .setView(view)
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(R.string.action_save) { _, _ ->
                val newMinLast = OfftimePrefs.MIN_LAST_OPTIONS[spMinLast.selectedItemPosition]
                val newStart = OfftimePrefs.NIGHT_START_OPTIONS[spNightStart.selectedItemPosition]
                val newEnd = OfftimePrefs.NIGHT_END_OPTIONS[spNightEnd.selectedItemPosition]
                val newLang = if (rgLanguage.checkedRadioButtonId == R.id.rb_lang_pl) {
                    LocaleHelper.LANG_PL
                } else {
                    LocaleHelper.LANG_EN
                }

                prefs.minLastMinutes = newMinLast
                prefs.nightStartHour = newStart
                prefs.nightEndHour = newEnd
                val langChanged = prefs.languageTag != newLang
                prefs.languageTag = newLang

                WidgetUpdater.updateAll(this)
                if (langChanged) {
                    LocaleHelper.applyAppLocale(newLang)
                } else {
                    refreshData()
                }
            }
            .show()
    }

    private fun makeDarkSpinnerAdapter(items: List<String>): ArrayAdapter<String> {
        return ArrayAdapter(this, R.layout.spinner_item_dark, items).apply {
            setDropDownViewResource(R.layout.spinner_item_dark)
        }
    }
}
