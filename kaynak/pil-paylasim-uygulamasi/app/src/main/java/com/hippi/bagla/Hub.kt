package com.hippi.bagla

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

/** Mesaj taşıyıcısı (LAN, Nearby) arayüzü. */
interface Transport {
    fun send(msg: JSONObject)
    fun stop()
    fun peerCount(): Int
}

/**
 * Merkez: durum tutar, mesajları tekilleştirir ve diğer taşıyıcılara aktarır (3-4 cihazlık ağ).
 * Mesaj: {"id":..,"t":tür,"src":cihaz,...}
 */
object Hub {
    lateinit var ctx: Context
    lateinit var prefs: Prefs
    val transports = CopyOnWriteArrayList<Transport>()
    private val seen = object : LinkedHashMap<String, Boolean>(512, 0.75f, false) {
        override fun removeEldestEntry(e: MutableMap.MutableEntry<String, Boolean>?) = size > 2000
    }
    /** cihaz -> (öğe -> JSON {name,level,charging,ts}) */
    val batteries = ConcurrentHashMap<String, ConcurrentHashMap<String, JSONObject>>()
    val listeners = CopyOnWriteArrayList<() -> Unit>()
    var peerJoined: (() -> Unit)? = null
    fun onPeerJoined() { peerJoined?.invoke() }

    fun init(c: Context) { ctx = c.applicationContext; prefs = Prefs(ctx) }

    fun notifyUi() = listeners.forEach { runCatching { it() } }

    fun newMsg(type: String) = JSONObject().put("id", UUID.randomUUID().toString())
        .put("t", type).put("src", prefs.deviceName).put("ts", System.currentTimeMillis())

    /** Yerel kaynaklı mesajı yayınla. */
    fun publish(m: JSONObject) { markSeen(m.getString("id")); handle(m, local = true); broadcast(m, null) }

    @Synchronized private fun markSeen(id: String): Boolean = seen.put(id, true) == null

    /** Taşıyıcıdan gelen mesaj. */
    fun incoming(m: JSONObject, from: Transport?) {
        val id = m.optString("id"); if (id.isEmpty() || !markSeen(id)) return
        handle(m, local = false)
        broadcast(m, from)
    }

    private fun broadcast(m: JSONObject, except: Transport?) =
        transports.forEach { if (it !== except) runCatching { it.send(m) } }

    private fun handle(m: JSONObject, local: Boolean) {
        when (m.optString("t")) {
            "peers" -> mergePeers(m.optString("list"))
            "bat" -> {
                val dev = m.getString("src")
                if (local) batteries.remove(dev)
                if (!local && m.getJSONArray("items").let { a -> (0 until a.length()).any { a.getJSONObject(it).optString("via") == "ble" } } == false)
                    batteries.remove(dev)
                val map = batteries.getOrPut(dev) { ConcurrentHashMap() }
                val items = m.getJSONArray("items")
                for (i in 0 until items.length()) { val o = items.getJSONObject(i); map[o.getString("name")] = o }
                HaPush.push(dev, items)
            }
        }
        notifyUi()
    }


    /** Adres listesini birleştir, kaydet ve yeni adresleri aramaya başla. */
    fun mergePeers(list: String) {
        val cur = prefs.peers.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toMutableSet()
        val add = list.split(",").map { it.trim() }.filter { it.isNotEmpty() && it !in cur }
        if (add.isEmpty()) return
        cur += add; prefs.peers = cur.joinToString(",")
        transports.filterIsInstance<LanTransport>().forEach { t -> add.forEach { t.addPeer(it) } }
    }
    fun announcePeers() = publish(newMsg("peers").put("list", prefs.peers + "," + myAddrs()))
    private fun myAddrs() = runCatching {
        java.net.NetworkInterface.getNetworkInterfaces().toList().flatMap { it.inetAddresses.toList() }
            .filter { !it.isLoopbackAddress && it is java.net.Inet4Address }.joinToString(",") { it.hostAddress ?: "" }
    }.getOrDefault("")

    fun peerCount() = transports.sumOf { it.peerCount() }
}

fun jsonArrayOf(list: List<JSONObject>) = JSONArray().also { a -> list.forEach { a.put(it) } }
