package ai.hippi.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

data class Oturum(val id: String, val baslik: String, val zaman: Double, val kaynak: String, val sabit: Boolean = false)
/** Model seçimi: model boşsa otomatik (yönetici Claude karar verir). */
data class ModelAyar(val model: String = "", val efor: String = "", val hizli: Boolean = false)

data class Mesaj(val rol: String, val metin: String, val arac: String? = null, val araclar: List<String> = emptyList())

data class Kullanim(val zaman: Double, val model: String, val giris: Long, val cikis: Long, val onbellek: Long, val kaynak: String)
data class Gorev(val id: String, val ad: String, val zaman: String, val istem: String, val acik: Boolean, val durum: String,
                 val sonraki: String, val son: String, val sonDurum: String)
data class Beceri(val ad: String, val aciklama: String, val kategori: String)

/** Mesaja eklenen dosya: resimler (ve PDF sayfaları) data URL olarak, metin dosyaları içerik olarak gider. */
data class Ek(val ad: String, val resimler: List<String> = emptyList(), val metin: String? = null)

sealed interface Olay {
    data class Parca(val metin: String) : Olay
    data class Arac(val ad: String, val durum: String) : Olay
    data class Bitti(val metin: String?) : Olay
    data class Hata(val mesaj: String) : Olay
}

/** Sohbette gösterilecek metin: sesli not, proje bağlamı ve ek dosya içerikleri gizlenir; ek adları 📎 ile kalır. */
fun gorunurMetin(m: String): String {
    val ekler = Regex("\n\n--- Ek dosya: (.+?) ---\n").findAll(m).map { it.groupValues[1] }.toList()
    val govde = m.substringBefore("\n\n(Sesli soruldu").substringBefore("\n\n--- Proje: ").substringBefore("\n\n--- Ek dosya: ")
    return if (ekler.isEmpty()) govde else govde + (if (govde.isBlank()) "" else "\n") + "📎 " + ekler.joinToString(", ")
}

/** HIPPI sunucusunun oturum API'si (web ve masaüstüyle aynı oturumlar). */
class Api(private val adres: String, private val anahtar: String) {

    private fun ac(yol: String, yontem: String = "GET", akis: Boolean = false): HttpURLConnection {
        val c = URL(adres.trimEnd('/') + yol).openConnection() as HttpURLConnection
        c.requestMethod = yontem
        c.connectTimeout = 15000
        c.readTimeout = if (akis) 0 else 30000
        c.setRequestProperty("Authorization", "Bearer $anahtar")
        c.setRequestProperty("Content-Type", "application/json")
        if (akis) c.setRequestProperty("Accept", "text/event-stream")
        return c
    }

    private fun oku(c: HttpURLConnection): String {
        val kod = c.responseCode
        val akim = if (kod in 200..299) c.inputStream else c.errorStream
        val m = akim?.bufferedReader()?.use { it.readText() } ?: ""
        if (kod !in 200..299) throw RuntimeException("Sunucu $kod: ${m.take(160)}")
        return m
    }

    private fun gonder(c: HttpURLConnection, govde: JSONObject) {
        c.doOutput = true
        c.outputStream.use { it.write(govde.toString().toByteArray()) }
    }

    suspend fun saglik(): Boolean = withContext(Dispatchers.IO) {
        runCatching { oku(ac("/api/sessions?limit=1")); true }.getOrDefault(false)
    }

    suspend fun oturumlar(): List<Oturum> = withContext(Dispatchers.IO) {
        val j = JSONObject(oku(ac("/api/sessions?limit=60")))
        val d = j.optJSONArray("data") ?: JSONArray()
        (0 until d.length()).map { d.getJSONObject(it) }
            .filter { it.optInt("message_count", 0) > 0 && it.optString("source") !in setOf("oneshot", "cron", "subagent", "tool") }
            .map {
                val t = it.optString("title").takeIf { s -> s.isNotBlank() && s != "null" }
                    ?: it.optString("preview").takeIf { s -> s.isNotBlank() && s != "null" }
                    ?: "Adsız sohbet"
                val b = gorunurMetin(t).lineSequence().map { s -> s.trim() }.firstOrNull { s -> s.isNotEmpty() } ?: "Adsız sohbet"
                Oturum(it.getString("id"), b.take(60), it.optDouble("last_active", it.optDouble("started_at", 0.0)), it.optString("source"), it.optBoolean("pinned", false))
            }
            .sortedByDescending { it.zaman }
    }

    suspend fun yeniOturum(): String = withContext(Dispatchers.IO) {
        val c = ac("/api/sessions", "POST"); gonder(c, JSONObject().put("source", "api_server"))
        val j = JSONObject(oku(c))
        (j.optJSONObject("session") ?: j).getString("id")
    }

    private suspend fun yama(id: String, g: JSONObject) = withContext(Dispatchers.IO) { val c = ac("/api/sessions/$id", "PATCH"); gonder(c, g); oku(c); Unit }
    suspend fun sabitle(id: String, s: Boolean) = yama(id, JSONObject().put("pinned", s))
    suspend fun adlandir(id: String, ad: String) = yama(id, JSONObject().put("title", ad))
    suspend fun catalla(id: String): String = withContext(Dispatchers.IO) {
        val c = ac("/api/sessions/$id/fork", "POST"); gonder(c, JSONObject()); val j = JSONObject(oku(c)); (j.optJSONObject("session") ?: j).getString("id") }

    suspend fun sil(id: String) = withContext(Dispatchers.IO) { oku(ac("/api/sessions/$id", "DELETE")); Unit }

    // ── Kullanım: oturum kayıtlarındaki token sayıları (alt görevler ve cron dahil) ──
    suspend fun kullanimKayitlari(azami: Int = 1000): List<Kullanim> = withContext(Dispatchers.IO) {
        val hepsi = mutableListOf<Kullanim>()
        var ofset = 0
        while (ofset < azami) {
            val d = JSONObject(oku(ac("/api/sessions?limit=200&offset=$ofset&include_children=true"))).optJSONArray("data") ?: JSONArray()
            if (d.length() == 0) break
            for (i in 0 until d.length()) d.getJSONObject(i).let {
                hepsi += Kullanim(it.optDouble("last_active", it.optDouble("started_at", 0.0)), it.optString("model").takeIf { m -> m.isNotBlank() && m != "null" } ?: "bilinmiyor",
                    it.optLong("input_tokens"), it.optLong("output_tokens"), it.optLong("cache_read_tokens"), it.optString("source"))
            }
            if (d.length() < 200) break
            ofset += 200
        }
        hepsi
    }

    // ── Zamanlanmış görevler (Hermes cron) ──
    suspend fun gorevler(): List<Gorev> = withContext(Dispatchers.IO) {
        val d = JSONObject(oku(ac("/api/jobs?include_disabled=true"))).optJSONArray("jobs") ?: JSONArray()
        (0 until d.length()).map { d.getJSONObject(it) }.map {
            val z = it.optJSONObject("schedule")
            Gorev(it.getString("id"), it.optString("name"), it.optString("schedule_display").ifBlank { z?.optString("display") ?: "" },
                it.optString("prompt"), it.optBoolean("enabled", true), it.optString("state"), it.optString("next_run_at").takeIf { s -> s != "null" } ?: "",
                it.optString("last_run_at").takeIf { s -> s != "null" } ?: "", it.optString("last_status").takeIf { s -> s != "null" } ?: "")
        }
    }
    suspend fun gorevIslem(id: String, islem: String) = withContext(Dispatchers.IO) {
        if (islem == "sil") oku(ac("/api/jobs/$id", "DELETE")) else { val c = ac("/api/jobs/$id/$islem", "POST"); gonder(c, JSONObject()); oku(c) }; Unit
    }
    suspend fun gorevEkle(ad: String, zaman: String, istem: String) = withContext(Dispatchers.IO) {
        val c = ac("/api/jobs", "POST"); gonder(c, JSONObject().put("name", ad).put("schedule", zaman).put("prompt", istem)); oku(c); Unit
    }

    // ── Beceriler ──
    suspend fun beceriler(): List<Beceri> = withContext(Dispatchers.IO) {
        val d = JSONObject(oku(ac("/v1/skills"))).optJSONArray("data") ?: JSONArray()
        (0 until d.length()).map { d.getJSONObject(it) }.map { Beceri(it.optString("name"), it.optString("description"), it.optString("category").takeIf { c -> c != "null" } ?: "") }
    }

    suspend fun surum(): String = withContext(Dispatchers.IO) {
        runCatching { val j = JSONObject(oku(ac("/health"))); j.optString("version").ifBlank { j.optString("status") } }.getOrDefault("?")
    }

    suspend fun mesajlar(id: String): List<Mesaj> = withContext(Dispatchers.IO) {
        val d = JSONObject(oku(ac("/api/sessions/$id/messages"))).optJSONArray("data") ?: JSONArray()
        (0 until d.length()).map { d.getJSONObject(it) }
            .filter { (it.optString("role") == "user" || it.optString("role") == "assistant") }
            .mapNotNull {
                val icerik = it.opt("content")
                val metin = when (icerik) {
                    is String -> icerik
                    is JSONArray -> {
                        val parcalar = (0 until icerik.length()).mapNotNull { i -> icerik.optJSONObject(i) }
                        val resim = parcalar.count { p -> p.optString("type") in setOf("image_url", "input_image") }
                        parcalar.joinToString("") { p -> p.optString("text") } + (if (resim > 0) "\n📎 $resim resim" else "")
                    }
                    else -> ""
                }
                if (metin.isBlank() || metin == "null") null else Mesaj(it.getString("role"), gorunurMetin(metin))
            }
    }

    /** Akışlı sohbet: her olay geldikçe [olay] çağrılır. */
    suspend fun sor(id: String, metin: String, ayar: ModelAyar = ModelAyar(), ekler: List<Ek> = emptyList(), olay: (Olay) -> Unit) = withContext(Dispatchers.IO) {
        try {
            val c = ac("/api/sessions/$id/chat/stream", "POST", akis = true)
            // Metin dosyaları mesajın sonuna eklenir; resimler OpenAI biçiminde image_url parçası olur.
            val tamMetin = metin + ekler.filter { it.metin != null }.joinToString("") { "\n\n--- Ek dosya: ${it.ad} ---\n${it.metin}" }
            val resimler = ekler.flatMap { it.resimler }
            val mesaj: Any = if (resimler.isEmpty()) tamMetin else JSONArray().apply {
                put(JSONObject().put("type", "text").put("text", tamMetin.ifBlank { "Bu eki incele." }))
                resimler.forEach { put(JSONObject().put("type", "image_url").put("image_url", JSONObject().put("url", it))) }
            }
            val g = JSONObject().put("message", mesaj)
            if (ayar.model.isNotBlank()) g.put("model", ayar.model).put("provider", "hippi-havuz")
            val mo = JSONObject()
            if (ayar.efor.isNotBlank()) mo.put("reasoning", JSONObject().put("enabled", true).put("effort", ayar.efor))
            if (ayar.hizli) mo.put("fast", true)
            if (mo.length() > 0) g.put("model_options", mo)
            gonder(c, g)
            if (c.responseCode !in 200..299) { olay(Olay.Hata(oku(c))); return@withContext }
            BufferedReader(InputStreamReader(c.inputStream, Charsets.UTF_8)).use { r ->
                var ad = ""
                while (true) {
                    val satir = r.readLine() ?: break
                    when {
                        satir.startsWith("event:") -> ad = satir.substringAfter(":").trim()
                        satir.startsWith("data:") -> {
                            val j = runCatching { JSONObject(satir.substringAfter(":").trim()) }.getOrNull() ?: continue
                            when (ad) {
                                "assistant.delta" -> olay(Olay.Parca(j.optString("delta")))
                                "tool.started" -> olay(Olay.Arac(j.optString("tool_name"), "basladi"))
                                "tool.completed", "tool.failed" -> olay(Olay.Arac(j.optString("tool_name"), "bitti"))
                                "assistant.completed" -> olay(Olay.Bitti(j.optString("content").takeIf { it.isNotBlank() }))
                                "run.failed", "error" -> olay(Olay.Hata(j.optJSONObject("error")?.optString("message") ?: j.toString().take(160)))
                                "done" -> return@use
                            }
                        }
                    }
                }
            }
        } catch (e: Exception) {
            olay(Olay.Hata(e.message ?: "Bağlantı hatası"))
        }
    }
}
