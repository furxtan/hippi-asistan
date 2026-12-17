package ai.hippi.app

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

// Drago / ROG güç kartı: açık mı göster, aç/kapat komutunu HIPPI'ye ver (HIPPI Home Assistant ile yapar).
private val bilgisayarlar = listOf(
    Triple("Drago", "https://<TAILSCALE_ADRESI>:8445/health", "script.g_drago_ac"),
    Triple("ROG", "https://<TAILSCALE_ADRESI>:8445/health", "script.rog_ac"))

private suspend fun acikMi(url: String): Boolean = withContext(Dispatchers.IO) {
    runCatching { (URL(url).openConnection() as HttpURLConnection).run { connectTimeout = 6000; readTimeout = 6000; responseCode in 200..299 } }.getOrDefault(false)
}

@Composable
fun GucKarti(api: Api) {
    val durum = remember { mutableStateMapOf<String, Boolean?>() }
    var sonuc by remember { mutableStateOf("") }
    var sor by remember { mutableStateOf<Pair<String, String>?>(null) }
    val k = rememberCoroutineScope()
    LaunchedEffect(Unit) { while (true) { bilgisayarlar.forEach { (ad, url, _) -> durum[ad] = acikMi(url) }; delay(30_000) } }
    fun komut(metin: String) {
        sonuc = "Gönderildi, bekleniyor…"
        k.launch {
            runCatching {
                val id = api.yeniOturum(); val sb = StringBuilder()
                api.sor(id, metin) { o -> when (o) { is Olay.Parca -> sb.append(o.metin); is Olay.Bitti -> { sonuc = o.metin ?: sb.toString() }; is Olay.Hata -> sonuc = "Hata: ${o.mesaj}"; else -> {} } }
            }.onFailure { sonuc = "Hata: ${it.message}" }
        }
    }
    Text("Bilgisayarlar", color = Renk.soluk, fontSize = 12.sp)
    bilgisayarlar.forEach { (ad, _, betik) ->
        val d = durum[ad]
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
            Column(Modifier.weight(1f)) {
                Text(ad, color = Renk.yazi)
                Text(when (d) { true -> "● Açık, HIPPI çalışıyor"; false -> "○ Kapalı / ulaşılamıyor"; null -> "Bakılıyor…" }, color = Renk.soluk, fontSize = 12.sp)
            }
            TextButton({ komut("Home Assistant'ta $betik betiğini çalıştır ($ad'u açar). Sonucu tek cümleyle söyle.") }) { Text("Aç", color = Renk.yazi) }
            TextButton({ sor = ad to betik }) { Text("Kapat", color = Renk.soluk) }
        }
    }
    if (sonuc.isNotBlank()) Text(sonuc.take(300), color = Renk.soluk, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
    sor?.let { (ad, _) ->
        AlertDialog({ sor = null }, containerColor = Renk.kart, title = { Text("$ad kapatılsın mı?") },
            text = { Text("Açık işler kaydedilir, 2 dakika sonra kapanır.") },
            confirmButton = { TextButton({ sor = null
                komut(if (ad == "ROG") "ROG'u kapat: önce `HEDEF=rog bash ~/hippi/diger-hippi.sh \"2 dakika sonra Windows'u kapat: shutdown.exe /s /t 120\"` çalıştır. Sonucu tek cümleyle söyle."
                      else "Drago'yu kapat: Drago'da shutdown.exe /s /t 120 çalıştır (kullanıcı telefondan istedi). Sonucu tek cümleyle söyle.") }) { Text("Kapat") } },
            dismissButton = { TextButton({ sor = null }) { Text("Vazgeç") } })
    }
}
