package com.hippi.bagla

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import org.json.JSONObject

/**
 * Pil okuma: kendi pili + bağlı Bluetooth cihazlarının (HFP/BLE Battery Service ile bildirenler) pili.
 * Galaxy Watch/Ring/Buds kutusu/S Pen pilleri Samsung'a özel protokolde; genel API ile okunamaz.
 */
object Battery {
    const val ACTION_BT_BATTERY = "android.bluetooth.device.action.BATTERY_LEVEL_CHANGED"
    const val EXTRA_BT_LEVEL = "android.bluetooth.device.extra.BATTERY_LEVEL"
    private val btLevels = java.util.concurrent.ConcurrentHashMap<String, Int>()

    fun item(name: String, level: Int, charging: Boolean? = null, kind: String) = JSONObject()
        .put("name", name).put("level", level).put("kind", kind)
        .put("charging", charging ?: JSONObject.NULL).put("ts", System.currentTimeMillis())

    fun self(ctx: Context): JSONObject {
        val i = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val lvl = i?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = i?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val st = i?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val chg = st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL
        return item("Telefon", if (lvl >= 0) lvl * 100 / scale else -1, chg, "self")
    }

    @SuppressLint("MissingPermission")
    fun bluetooth(ctx: Context): List<JSONObject> {
        val out = mutableListOf<JSONObject>()
        val bm = ctx.getSystemService(BluetoothManager::class.java) ?: return out
        val devs = runCatching { bm.adapter?.bondedDevices }.getOrNull() ?: return out
        for (d in devs) {
            val connected = runCatching { d.javaClass.getMethod("isConnected").invoke(d) as Boolean }.getOrDefault(false)
            if (!connected) continue
            var lvl = runCatching { d.javaClass.getMethod("getBatteryLevel").invoke(d) as Int }.getOrDefault(-1)
            if (lvl < 0) lvl = btLevels[d.address] ?: -1
            if (lvl < 0) { gattRead(ctx, d); continue }
            val name = runCatching { d.alias ?: d.name }.getOrNull() ?: d.address
            out += item(name, lvl, null, "bt")
        }
        return out
    }

    private val gattBusy = java.util.concurrent.ConcurrentHashMap<String, Long>()
    private val BAS = java.util.UUID.fromString("0000180f-0000-1000-8000-00805f9b34fb")
    private val BLVL = java.util.UUID.fromString("00002a19-0000-1000-8000-00805f9b34fb")

    /** BLE Battery Service (0x180F) okuma; en fazla 15 dk'da bir cihaz başına. */
    @SuppressLint("MissingPermission")
    private fun gattRead(ctx: Context, d: BluetoothDevice) {
        val now = System.currentTimeMillis()
        if (now - (gattBusy[d.address] ?: 0) < 15 * 60_000) return
        gattBusy[d.address] = now
        runCatching {
            d.connectGatt(ctx, false, object : android.bluetooth.BluetoothGattCallback() {
                override fun onConnectionStateChange(g: android.bluetooth.BluetoothGatt, st: Int, ns: Int) {
                    android.util.Log.i("HIPPI", "GATT ${d.name} st=$st ns=$ns")
                    if (ns == android.bluetooth.BluetoothProfile.STATE_CONNECTED) g.discoverServices() else g.close()
                }
                override fun onServicesDiscovered(g: android.bluetooth.BluetoothGatt, st: Int) {
                    android.util.Log.i("HIPPI", "GATT ${d.name} svcs=" + g.services.joinToString { it.uuid.toString().substring(4, 8) })
                    val ch = g.getService(BAS)?.getCharacteristic(BLVL)
                    if (ch == null || !g.readCharacteristic(ch)) g.disconnect()
                }
                @Deprecated("eski API") override fun onCharacteristicRead(g: android.bluetooth.BluetoothGatt, ch: android.bluetooth.BluetoothGattCharacteristic, st: Int) {
                    if (st == 0) ch.value?.firstOrNull()?.let { btLevels[d.address] = it.toInt() and 0xff; android.util.Log.i("HIPPI", "GATT pil ${d.address} $it") }
                    g.disconnect()
                    android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ SyncService.publishBattery(ctx) }, 1000)
                }
            }, BluetoothDevice.TRANSPORT_LE)
        }
    }

    fun all(ctx: Context) = listOf(self(ctx)) + bluetooth(ctx)

    /** Sistem bir BT cihazının pil değişimini yayınladığında yakala. */
    val btReceiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            @Suppress("DEPRECATION") val d: BluetoothDevice? = i.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
            val l = i.getIntExtra(EXTRA_BT_LEVEL, -1)
            if (d != null && l >= 0) { btLevels[d.address] = l; SyncService.publishBattery(c) }
        }
    }
}
