package com.hippi.bagla

import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

/** Kendi pilini HA yerel webhook'una gönderir (yalnız Wi-Fi'de, yalnız değişince). */
object HaPush {
    private const val URL_HOOK = "http://<YEREL_IP>:8123/api/webhook/hippi_piller_ev"
    private val ex = Executors.newSingleThreadExecutor()
    private val last = java.util.concurrent.ConcurrentHashMap<String, String>()

    fun slug(s: String) = s.lowercase()
        .replace('ı', 'i').replace('ş', 's').replace('ğ', 'g').replace('ü', 'u').replace('ö', 'o').replace('ç', 'c')
        .replace(Regex("[^a-z0-9]+"), "_").trim('_')

    private fun onWifi(): Boolean {
        val cm = Hub.ctx.getSystemService(ConnectivityManager::class.java)
        val nc = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return nc.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }

    fun push(dev: String, items: JSONArray) {
        var self: JSONObject? = null; val bagli = JSONArray()
        for (i in 0 until items.length()) { val o = items.getJSONObject(i)
            if (o.optString("kind") == "self") self = o
            else bagli.put(JSONObject().put("ad", o.getString("name")).put("pil", o.getInt("level"))) }
        val s = self ?: return
        val body = JSONObject().put("cihaz", slug(dev)).put("ad", dev).put("pil", s.getInt("level"))
            .put("sarj", s.optBoolean("charging")).put("bagli", bagli).toString()
        val key = slug(dev)
        if (body == last[key] || !onWifi()) return
        ex.execute {
            runCatching {
                val c = URL(URL_HOOK).openConnection() as HttpURLConnection
                c.requestMethod = "POST"; c.doOutput = true; c.connectTimeout = 4000; c.readTimeout = 4000
                c.setRequestProperty("Content-Type", "application/json")
                c.outputStream.use { it.write(body.toByteArray()) }
                if (c.responseCode in 200..299) last[key] = body
                android.util.Log.i("HIPPI", "HA webhook ${c.responseCode}")
                c.disconnect()
            }.onFailure { android.util.Log.w("HIPPI", "HA webhook hata: ${it.message}") }
        }
    }
}
