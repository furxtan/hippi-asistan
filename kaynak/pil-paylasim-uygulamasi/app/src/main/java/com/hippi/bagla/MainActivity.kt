package com.hippi.bagla

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.text.InputType
import android.widget.*

class MainActivity : Activity() {
    private lateinit var status: TextView
    private val ui: () -> Unit = { runOnUiThread { refresh() } }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        Hub.init(this)
        val p = Hub.prefs
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(40, 64, 40, 40) }
        status = TextView(this).apply { textSize = 17f }.also { root.addView(it) }
        fun edit(hint: String, v: String, pass: Boolean = false) = EditText(this).apply {
            this.hint = hint; setText(v); if (pass) inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            root.addView(this)
        }
        root.addView(TextView(this).apply { text = "\nAyarlar"; textSize = 15f })
        val name = edit("Cihaz adı", p.deviceName)
        val secret = edit("Eşleşme parolası", p.secret, true)
        val peers = edit("Eş adresleri (virgülle)", p.peers)
        root.addView(Button(this).apply { text = "Kaydet"; setOnClickListener {
            p.deviceName = name.text.toString().trim(); p.secret = secret.text.toString()
            p.peers = peers.text.toString().replace(" ", "");
            SyncService.stop(this@MainActivity); root.postDelayed({ SyncService.start(this@MainActivity) }, 500)
        } })
        root.addView(Button(this).apply { text = "Ana ekrana widget ekle"; setOnClickListener { pinWidget() } })
        setContentView(ScrollView(this).apply { addView(root) })
        val need = listOf(Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_ADVERTISE, Manifest.permission.POST_NOTIFICATIONS)
            .filter { checkSelfPermission(it) != android.content.pm.PackageManager.PERMISSION_GRANTED }
        if (need.isNotEmpty()) requestPermissions(need.toTypedArray(), 1)
        val pm = getSystemService(PowerManager::class.java)
        if (!pm.isIgnoringBatteryOptimizations(packageName)) runCatching {
            startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName")))
        }
        if (p.secret.isNotBlank()) SyncService.start(this)
        if (intent.getBooleanExtra("pin", false)) pinWidget()
    }

    private fun pinWidget() {
        val m = android.appwidget.AppWidgetManager.getInstance(this)
        if (m.isRequestPinAppWidgetSupported)
            m.requestPinAppWidget(android.content.ComponentName(this, BatteryWidget::class.java), null, null)
    }

    override fun onNewIntent(i: Intent) { super.onNewIntent(i); if (i.getBooleanExtra("pin", false)) pinWidget() }

    override fun onResume() { super.onResume(); if (!SyncService.running && Hub.prefs.secret.isNotBlank()) SyncService.start(this); Hub.listeners.add(ui); refresh() }
    override fun onPause() { super.onPause(); Hub.listeners.remove(ui) }

    private fun refresh() {
        val l = Hub.batteries.toSortedMap().flatMap { (dev, items) ->
            items.values.sortedBy { it.optString("name") }.map {
                val n = if (it.optString("kind") == "self") dev else "$dev · ${it.optString("name")}"
                "$n  %${it.optInt("level")}" + if (it.optBoolean("charging")) " ⚡" else ""
            }
        }
        status.text = "Piller (eş: ${Hub.peerCount()})\n\n" + l.joinToString("\n").ifEmpty { "Bekleniyor…" }
    }
}
