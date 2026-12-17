package ai.hippi.app

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** Claude tarzı proje: talimat + metin dosyaları + projeye ait sohbetler. Telefonda saklanır. */
data class ProjeDosya(val ad: String, val metin: String)
data class Proje(val id: String, val ad: String, val talimat: String = "", val dosyalar: List<ProjeDosya> = emptyList(), val oturumlar: List<String> = emptyList())

object ProjeDeposu {
    private const val ANAHTAR = "projeler"
    /** Proje bağlamı toplam sınırı (karakter): her proje sohbetinin ilk mesajına eklenir. */
    const val AZAMI_BAGLAM = 400_000

    fun yukle(p: android.content.SharedPreferences): List<Proje> = runCatching {
        val d = JSONArray(p.getString(ANAHTAR, "[]"))
        (0 until d.length()).map { d.getJSONObject(it) }.map { j ->
            val f = j.optJSONArray("dosyalar") ?: JSONArray(); val o = j.optJSONArray("oturumlar") ?: JSONArray()
            Proje(j.getString("id"), j.optString("ad"), j.optString("talimat"),
                (0 until f.length()).map { f.getJSONObject(it) }.map { ProjeDosya(it.optString("ad"), it.optString("metin")) },
                (0 until o.length()).map { o.getString(it) })
        }
    }.getOrDefault(emptyList())

    fun kaydet(p: android.content.SharedPreferences, liste: List<Proje>) {
        val d = JSONArray()
        liste.forEach { pr ->
            d.put(JSONObject().put("id", pr.id).put("ad", pr.ad).put("talimat", pr.talimat)
                .put("dosyalar", JSONArray().apply { pr.dosyalar.forEach { put(JSONObject().put("ad", it.ad).put("metin", it.metin)) } })
                .put("oturumlar", JSONArray().apply { pr.oturumlar.forEach { put(it) } }))
        }
        p.edit().putString(ANAHTAR, d.toString()).apply()
    }

    fun guncelle(p: android.content.SharedPreferences, id: String, f: (Proje) -> Proje) = kaydet(p, yukle(p).map { if (it.id == id) f(it) else it })

    fun oturumunProjesi(p: android.content.SharedPreferences, oturum: String?): Proje? = oturum?.let { o -> yukle(p).firstOrNull { o in it.oturumlar } }

    /** Yeni proje sohbetinin ilk mesajına eklenen bağlam (sohbette görünmez, Api.mesajlar keser). */
    fun baglam(pr: Proje): String = buildString {
        append("\n\n--- Proje: ${pr.ad} ---\n")
        append("Bu sohbet \"${pr.ad}\" projesine ait. Aşağıdaki talimata uy ve dosyaları bağlam olarak kullan.\n")
        if (pr.talimat.isNotBlank()) append("\nProje talimatı:\n${pr.talimat.trim()}\n")
        pr.dosyalar.forEach { append("\n--- Proje dosyası: ${it.ad} ---\n${it.metin}\n") }
    }
}

@Composable
fun ProjelerEkrani(p: android.content.SharedPreferences, oturumlar: List<Oturum>, kapat: () -> Unit, sohbetAc: (projeId: String, oturumId: String?) -> Unit) {
    var projeler by remember { mutableStateOf(ProjeDeposu.yukle(p)) }
    var acik by remember { mutableStateOf<String?>(null) }
    var yeniAd by remember { mutableStateOf<String?>(null) }
    fun yenile() { projeler = ProjeDeposu.yukle(p) }

    acik?.let { id ->
        val pr = projeler.firstOrNull { it.id == id }
        if (pr == null) { acik = null; return }
        ProjeAyrinti(p, pr, oturumlar, { acik = null; yenile() }, { yenile() }, sohbetAc) { ProjeDeposu.kaydet(p, projeler.filter { it.id != id }); acik = null; yenile() }
        return
    }

    EkranCercevesi("Projeler", kapat, eylem = { IconButton({ yeniAd = "" }) { Icon(Icons.Filled.Add, "Proje ekle") } }) {
        Text("Proje: kendi talimatı ve dosyaları olan sohbet grubu. Projedeki her yeni sohbet bunları bilir.", color = Renk.soluk, fontSize = 13.sp,
            modifier = Modifier.padding(vertical = 6.dp))
        if (projeler.isEmpty()) {
            Spacer(Modifier.height(30.dp))
            Text("Henüz proje yok. Sağ üstteki + ile ekle.", color = Renk.soluk, modifier = Modifier.align(Alignment.CenterHorizontally))
        }
        LazyColumn {
            items(projeler, key = { it.id }) { pr ->
                Surface(onClick = { acik = pr.id }, shape = RoundedCornerShape(14.dp), color = Renk.kart,
                    border = androidx.compose.foundation.BorderStroke(1.dp, Renk.cizgi), modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Folder, null, tint = Renk.vurgu, modifier = Modifier.size(24.dp)); Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(pr.ad, color = Renk.yazi, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${pr.oturumlar.size} sohbet · ${pr.dosyalar.size} dosya" + (if (pr.talimat.isNotBlank()) " · talimat var" else ""),
                                color = Renk.soluk, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
    yeniAd?.let { ad ->
        AlertDialog({ yeniAd = null }, title = { Text("Yeni proje") },
            text = { OutlinedTextField(ad, { yeniAd = it }, label = { Text("Proje adı") }, singleLine = true) },
            confirmButton = { TextButton({
                val t = ad.trim(); if (t.isNotEmpty()) { val pr = Proje(UUID.randomUUID().toString().take(8), t); ProjeDeposu.kaydet(p, projeler + pr); yenile(); acik = pr.id }
                yeniAd = null }) { Text("Oluştur") } },
            dismissButton = { TextButton({ yeniAd = null }) { Text("Vazgeç") } })
    }
}

@Composable
private fun ProjeAyrinti(p: android.content.SharedPreferences, pr: Proje, oturumlar: List<Oturum>, geri: () -> Unit, degisti: () -> Unit,
                         sohbetAc: (String, String?) -> Unit, sil: () -> Unit) {
    val baglam = LocalContext.current
    val kapsam = rememberCoroutineScope()
    var talimat by remember(pr.id) { mutableStateOf(pr.talimat) }
    var hata by remember { mutableStateOf<String?>(null) }
    var yukleniyor by remember { mutableStateOf(false) }
    var silSor by remember { mutableStateOf(false) }
    fun talimatiKaydet() { if (talimat != pr.talimat) { ProjeDeposu.guncelle(p, pr.id) { it.copy(talimat = talimat) }; degisti() } }
    BackHandler { talimatiKaydet(); geri() }
    val secici = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uriler ->
        if (uriler.isEmpty()) return@rememberLauncherForActivityResult
        yukleniyor = true; hata = null
        kapsam.launch {
            val yeni = mutableListOf<ProjeDosya>()
            for (u in uriler) {
                val ek = runCatching { withContext(Dispatchers.IO) { ekHazirla(baglam, u) } }.getOrElse { hata = "${dosyaAdi(baglam, u)}: ${it.message}"; null } ?: continue
                if (ek.metin == null || ek.resimler.isNotEmpty()) { hata = "${ek.ad}: projeye yalnız metin/kod dosyası eklenebilir (resim/PDF'i sohbete ekle)"; continue }
                yeni += ProjeDosya(ek.ad, ek.metin)
            }
            val toplam = pr.dosyalar.sumOf { it.metin.length } + yeni.sumOf { it.metin.length } + talimat.length
            if (toplam > ProjeDeposu.AZAMI_BAGLAM) hata = "Proje bağlamı çok büyük (en fazla ~400 bin karakter)"
            else if (yeni.isNotEmpty()) { ProjeDeposu.guncelle(p, pr.id) { it.copy(dosyalar = it.dosyalar.filter { d -> yeni.none { n -> n.ad == d.ad } } + yeni) }; degisti() }
            yukleniyor = false
        }
    }

    EkranCercevesi(pr.ad, { talimatiKaydet(); geri() }, eylem = { IconButton({ silSor = true }) { Icon(Icons.Outlined.Delete, "Projeyi sil") } }) {
        LazyColumn(Modifier.fillMaxSize()) {
            item {
                Button({ talimatiKaydet(); sohbetAc(pr.id, null) }, colors = ButtonDefaults.buttonColors(containerColor = Renk.vurgu),
                    shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                    Icon(Icons.Filled.Add, null); Spacer(Modifier.width(6.dp)); Text("Bu projede yeni sohbet")
                }
                Text("Talimat", color = Renk.soluk, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
                OutlinedTextField(talimat, { talimat = it }, placeholder = { Text("HIPPI bu projede nasıl davransın? Örn: Yanıtları kısa tut, müşteriye resmi dille yaz…") },
                    minLines = 3, maxLines = 10, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                if (talimat != pr.talimat) TextButton({ talimatiKaydet() }) { Text("Talimatı kaydet", color = Renk.vurgu) }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 14.dp)) {
                    Text("Dosyalar", color = Renk.soluk, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    if (yukleniyor) CircularProgressIndicator(Modifier.size(18.dp), color = Renk.vurgu, strokeWidth = 2.dp)
                    TextButton({ secici.launch("*/*") }) { Icon(Icons.Outlined.AttachFile, null, Modifier.size(18.dp)); Text(" Dosya ekle") }
                }
                hata?.let { Text(it, color = Color(0xFFE5484D), fontSize = 13.sp) }
                if (pr.dosyalar.isEmpty()) Text("Dosya yok. Metin, kod, CSV, JSON gibi dosyalar eklenebilir.", color = Renk.soluk, fontSize = 13.sp)
            }
            items(pr.dosyalar, key = { "d" + it.ad }) { d ->
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Description, null, tint = Renk.soluk, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(d.ad, color = Renk.yazi, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${d.metin.length} karakter", color = Renk.soluk, fontSize = 11.sp)
                    }
                    IconButton({ ProjeDeposu.guncelle(p, pr.id) { it.copy(dosyalar = it.dosyalar.filter { x -> x.ad != d.ad }) }; degisti() }) {
                        Icon(Icons.Outlined.Close, "Kaldır", tint = Renk.soluk) }
                }
            }
            item { Text("Sohbetler", color = Renk.soluk, fontSize = 13.sp, modifier = Modifier.padding(top = 16.dp, bottom = 4.dp))
                if (pr.oturumlar.isEmpty()) Text("Bu projede henüz sohbet yok.", color = Renk.soluk, fontSize = 13.sp) }
            items(pr.oturumlar.reversed(), key = { "o$it" }) { id ->
                val o = oturumlar.firstOrNull { it.id == id }
                Surface(onClick = { talimatiKaydet(); sohbetAc(pr.id, id) }, shape = RoundedCornerShape(12.dp), color = Renk.kart, modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.ChatBubbleOutline, null, tint = Renk.soluk, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(10.dp))
                        Text(o?.baslik ?: "Sohbet", color = Renk.yazi, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
    if (silSor) AlertDialog({ silSor = false }, title = { Text("Projeyi sil?") },
        text = { Text("Talimat ve dosyalar telefondan silinir. Sohbetler silinmez, normal sohbet listesinde kalır.") },
        confirmButton = { TextButton({ silSor = false; sil() }) { Text("Sil", color = Color(0xFFE5484D)) } },
        dismissButton = { TextButton({ silSor = false }) { Text("Vazgeç") } })
}
