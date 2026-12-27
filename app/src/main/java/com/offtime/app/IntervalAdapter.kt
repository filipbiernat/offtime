package com.offtime.app

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.offtime.app.model.LockInterval

class IntervalAdapter : RecyclerView.Adapter<IntervalAdapter.ViewHolder>() {

    private var items: List<LockInterval> = emptyList()
    private var nightInterval: LockInterval? = null
    private var lastInterval: LockInterval? = null

    fun submit(
        newItems: List<LockInterval>,
        night: LockInterval?,
        last: LockInterval?
    ) {
        items = newItems
        nightInterval = night
        lastInterval = last
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_interval, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        val context = holder.itemView.context

        holder.tvRange.text = Formatters.formatRange(item.startMillis, item.endMillis)
        holder.tvDuration.text = Formatters.formatDuration(item.durationMillis, context)

        holder.tvBadgeNight.visibility = if (item == nightInterval) View.VISIBLE else View.GONE
        holder.tvBadgeLast.visibility = if (item == lastInterval) View.VISIBLE else View.GONE
    }

    override fun getItemCount(): Int = items.size

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvRange: TextView = itemView.findViewById(R.id.tv_range)
        val tvDuration: TextView = itemView.findViewById(R.id.tv_duration)
        val tvBadgeNight: TextView = itemView.findViewById(R.id.tv_badge_night)
        val tvBadgeLast: TextView = itemView.findViewById(R.id.tv_badge_last)
    }
}
