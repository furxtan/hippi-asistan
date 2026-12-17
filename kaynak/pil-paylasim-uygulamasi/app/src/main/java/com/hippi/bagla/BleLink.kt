package com.hippi.bagla

import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.bluetooth.le.*
import android.content.Context
import android.os.ParcelUuid
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * İnternetsiz pil paylaşımı: BLE reklam (düşük güç) + filtreli düşük güç tarama.
 * Yük (≤24 bayt): [etiket 2B][ad uzunluğu][ad][kendi pil|0x80 şarj][(tür,pil)...]
 * Tür: 1 saat, 2 yüzük, 3 kulaklık, 4 S Pen, 5 diğer.
 */
@SuppressLint("MissingPermission")
class BleLink(private val ctx: Context, secret: String) {
    companion object {
        val SVC: ParcelUuid = ParcelUuid(UUID.fromString("0000f1a0-0000-1000-8000-00805f9b34fb"))
        private val KIND_NAMES = mapOf(1 to "Saat", 2 to "Yüzük", 3 to "Kulaklık", 4 to "S Pen", 5 to "BT")
        fun kindOf(n: String): Int { val s = n.lowercase()
            return when { "watch" in s || "saat" in s -> 1; "ring" in s || "yüzük" in s -> 2
                "buds" in s || "kulak" in s -> 3; "pen" in s -> 4; else -> 5 } }
    }
    private val tag = secret.hashCode().let { byteArrayOf((it shr 8).toByte(), it.toByte()) }
    private val bt = ctx.getSystemService(BluetoothManager::class.java)?.adapter
    private var adv: AdvertiseCallback? = null
    private var scanCb: ScanCallback? = null
    private var lastPayload: ByteArray? = null

    fun start() {
        val sc = bt?.bluetoothLeScanner ?: return
        scanCb = object : ScanCallback() {
            override fun onScanResult(t: Int, r: ScanResult) { r.scanRecord?.getServiceData(SVC)?.let { decode(it) } }
            override fun onBatchScanResults(l: MutableList<ScanResult>) = l.forEach { onScanResult(0, it) }
        }
        runCatching {
            sc.startScan(listOf(ScanFilter.Builder().setServiceData(SVC, tag, byteArrayOf(-1, -1)).build()),
                ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_POWER).setReportDelay(10_000).build(), scanCb)
        }
    }

    fun advertise(dev: String, items: List<JSONObject>) {
        val name = dev.toByteArray(Charsets.UTF_8).take(14).toByteArray()
        val out = ArrayList<Byte>(); tag.forEach { out += it }; out += name.size.toByte(); name.forEach { out += it }
        val self = items.firstOrNull { it.optString("kind") == "self" } ?: return
        out += ((self.optInt("level") and 0x7f) or (if (self.optBoolean("charging")) 0x80 else 0)).toByte()
        items.filter { it.optString("kind") != "self" }.take(3).forEach {
            out += kindOf(it.optString("name")).toByte(); out += it.optInt("level").toByte() }
        val p = out.take(24).toByteArray()
        if (p.contentEquals(lastPayload)) return
        lastPayload = p
        val a = bt?.bluetoothLeAdvertiser ?: return
        adv?.let { runCatching { a.stopAdvertising(it) } }
        adv = object : AdvertiseCallback() {}
        runCatching {
            a.startAdvertising(AdvertiseSettings.Builder().setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_POWER)
                .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_LOW).setConnectable(false).build(),
                AdvertiseData.Builder().setIncludeDeviceName(false).addServiceData(SVC, p).build(), adv)
        }
    }

    private fun decode(b: ByteArray) {
        if (b.size < 4 || b[0] != tag[0] || b[1] != tag[1]) return
        val n = b[2].toInt(); if (b.size < 4 + n) return
        val dev = String(b, 3, n, Charsets.UTF_8)
        if (dev == Hub.prefs.deviceName.toByteArray().take(14).toByteArray().toString(Charsets.UTF_8)) return
        val s = b[3 + n].toInt() and 0xff
        val items = JSONArray().put(Battery.item("Telefon", s and 0x7f, s and 0x80 != 0, "self"))
        var i = 4 + n
        while (i + 1 < b.size) { items.put(Battery.item(KIND_NAMES[b[i].toInt()] ?: "BT", b[i + 1].toInt(), null, "bt")); i += 2 }
        // Yalnız içerik değiştiyse ağa al (BLE sürekli aynı reklamı yollar)
        val key = dev + items.toString().replace(Regex("\"ts\":\\d+"), "")
        if (key == lastSeen[dev]) return
        lastSeen[dev] = key
        // LAN üzerinden yakın zamanda tam liste geldiyse BLE'yi yok say (çift kayıt olmasın)
        val ex = Hub.batteries[dev]
        if (ex != null && ex.values.any { it.optString("via") != "ble" && System.currentTimeMillis() - it.optLong("ts") < 40 * 60_000L }) return
        for (k in 0 until items.length()) items.getJSONObject(k).put("via", "ble")
        Hub.batteries.remove(dev)
        Hub.incoming(Hub.newMsg("bat").put("src", dev).put("items", items), null)
    }
    private val lastSeen = HashMap<String, String>()

    fun stop() {
        runCatching { scanCb?.let { bt?.bluetoothLeScanner?.stopScan(it) } }
        runCatching { adv?.let { bt?.bluetoothLeAdvertiser?.stopAdvertising(it) } }
    }
}
