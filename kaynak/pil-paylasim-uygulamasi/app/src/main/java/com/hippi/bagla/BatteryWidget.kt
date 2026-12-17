package com.hippi.bagla

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews

/** Samsung "Piller" görünümlü widget: telefonda çubuk, tablette halka. */
class BatteryWidget : AppWidgetProvider() {
    data class Row(val icon: String, val name: String, val level: Int, val charging: Boolean)
    companion object {
        @Volatile private var rows: List<Row> = emptyList()
        private val R_ = intArrayOf(R.id.r0, R.id.r1, R.id.r2, R.id.r3, R.id.r4, R.id.r5)
        private val I_ = intArrayOf(R.id.i0, R.id.i1, R.id.i2, R.id.i3, R.id.i4, R.id.i5)
        private val P_ = intArrayOf(R.id.p0, R.id.p1, R.id.p2, R.id.p3, R.id.p4, R.id.p5)
        private val N_ = intArrayOf(R.id.n0, R.id.n1, R.id.n2, R.id.n3, R.id.n4, R.id.n5)
        private val V_ = intArrayOf(R.id.v0, R.id.v1, R.id.v2, R.id.v3, R.id.v4, R.id.v5)

        fun icon(name: String, kind: String): String {
            if (kind == "self") return if (name.contains("Tab", true)) "▭" else "📱"
            return when (BleLink.kindOf(name)) { 1 -> "⌚"; 2 -> "💍"; 3 -> "🎧"; 4 -> "✒️"; else -> "🔷" }
        }
        fun collect(): List<Row> = Hub.batteries.toSortedMap().flatMap { (dev, items) ->
            items.values.filter { System.currentTimeMillis() - it.optLong("ts") < 3 * 3600_000L }.sortedBy { if (it.optString("kind") == "self") "" else it.optString("name") }.map {
                val self = it.optString("kind") == "self"
                Row(icon(if (self) dev else it.optString("name"), it.optString("kind")),
                    if (self) dev else "${dev.substringBefore(' ')} · " + it.optString("name").substringAfter(" ait "),
                    it.optInt("level"), it.optBoolean("charging"))
            }
        }.distinctBy { it.name.substringAfter(" · ") + it.level }.take(6)

        fun updateAll(c: Context) {
            rows = collect()
            val m = AppWidgetManager.getInstance(c)
            val ids = m.getAppWidgetIds(ComponentName(c, BatteryWidget::class.java))
            if (ids.isNotEmpty()) m.updateAppWidget(ids, views(c))
        }
        private fun views(c: Context) = RemoteViews(c.packageName, R.layout.widget).apply {
            for (i in 0 until 6) {
                val r = rows.getOrNull(i)
                setViewVisibility(R_[i], if (r == null) View.GONE else View.VISIBLE)
                if (r != null) {
                    setTextViewText(I_[i], r.icon); setTextViewText(N_[i], r.name)
                    setProgressBar(P_[i], 100, r.level, false)
                    setTextViewText(V_[i], "${r.level}%" + if (r.charging) "⚡" else "")
                }
            }
            setViewVisibility(R.id.empty, if (rows.isEmpty()) View.VISIBLE else View.GONE)
            setOnClickPendingIntent(R.id.root, PendingIntent.getActivity(c, 0,
                Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE))
        }
    }
    override fun onUpdate(c: Context, m: AppWidgetManager, ids: IntArray) {
        if (!SyncService.running) runCatching { SyncService.start(c) }
        rows = collect(); m.updateAppWidget(ids, views(c))
    }
}
