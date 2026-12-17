package com.hippi.bagla

import android.app.*
import android.appwidget.AppWidgetManager
import android.content.*
import android.content.pm.ServiceInfo
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper

/**
 * Düşük güçlü pil paylaşımı: zamanlayıcı yok; yalnız pil seviyesi/şarj değişince,
 * BT cihaz bağlan/kop/pil olayında ve 30 dk'da bir yedek olarak yayınlar.
 * LAN soketi boşta beklerken CPU harcamaz.
 */
class SyncService : Service() {
    companion object {
        var running = false
        fun start(c: Context) = c.startForegroundService(Intent(c, SyncService::class.java))
        fun stop(c: Context) = c.stopService(Intent(c, SyncService::class.java))
        var ble: BleLink? = null
        fun publishBattery(c: Context) {
            if (!running) return
            val all = Battery.all(c)
            runCatching { ble?.advertise(Hub.prefs.deviceName, all) }
            Hub.publish(Hub.newMsg("bat").put("items", jsonArrayOf(all)))
        }
    }
    private val h = Handler(Looper.getMainLooper())
    private var lastKey = ""
    private val backup = object : Runnable {
        override fun run() { publishBattery(this@SyncService); h.postDelayed(this, 30 * 60_000L) }
    }
    private val batRx = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            val key = "" + i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) + i.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1)
            if (key != lastKey) { lastKey = key; publishBattery(c) }
        }
    }
    private val btRx = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            if (i.action == Battery.ACTION_BT_BATTERY) Battery.btReceiver.onReceive(c, i)
            else h.postDelayed({ publishBattery(c) }, 5000)
        }
    }

    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
        if (running) return START_STICKY
        Hub.init(this)
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("sync", "Piller", NotificationManager.IMPORTANCE_LOW))
        startForeground(1, panel("Cihaz bekleniyor", emptyList()), ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE)
        running = true
        val p = Hub.prefs
        if (p.secret.isBlank()) { running = false; stopSelf(); return START_NOT_STICKY }
        LanTransport(p.secret, p.peers.split(",")).also { Hub.transports.add(it); it.start() }
        ble = BleLink(this, p.secret).also { it.start() }
        Hub.peerJoined = { h.postDelayed({ publishBattery(this); Hub.announcePeers() }, 1500) }
        registerReceiver(batRx, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        registerReceiver(btRx, IntentFilter().apply {
            addAction(Battery.ACTION_BT_BATTERY)
            addAction(android.bluetooth.BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(android.bluetooth.BluetoothDevice.ACTION_ACL_DISCONNECTED)
        })
        Hub.listeners.add(onChange)
        h.post(backup)
        return START_STICKY
    }

    private var lastPanel = ""
    private val onChange: () -> Unit = { h.post { refresh() } }

    fun lines(): List<String> = Hub.batteries.toSortedMap().flatMap { (dev, items) ->
        items.values.sortedBy { it.optString("name") }.map {
            val n = if (it.optString("kind") == "self") dev else "$dev · ${it.optString("name")}"
            "$n  %${it.optInt("level")}" + if (it.optBoolean("charging")) " ⚡" else ""
        }
    }

    private fun refresh() {
        val l = lines(); val t = l.joinToString("   ").ifEmpty { "Cihaz bekleniyor" }
        if (t == lastPanel) return
        lastPanel = t
        runCatching { getSystemService(NotificationManager::class.java).notify(1, panel(t, l)) }
        BatteryWidget.updateAll(this)
    }

    private fun panel(t: String, l: List<String>): Notification {
        val st = Notification.InboxStyle().also { b -> l.forEach { b.addLine(it) } }
        val pi = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        return Notification.Builder(this, "sync").setSmallIcon(android.R.drawable.ic_lock_idle_charging)
            .setContentTitle("Piller").setContentText(t).setStyle(st)
            .setContentIntent(pi).setOngoing(true).setOnlyAlertOnce(true).build()
    }

    override fun onDestroy() {
        running = false; h.removeCallbacksAndMessages(null)
        runCatching { unregisterReceiver(batRx) }; runCatching { unregisterReceiver(btRx) }
        Hub.listeners.remove(onChange)
        ble?.stop(); ble = null
        Hub.transports.forEach { it.stop() }; Hub.transports.clear()
        super.onDestroy()
    }
}
