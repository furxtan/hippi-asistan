package ai.hippi.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

/** Çekmecedeki ek ekranlar. */
enum class Ekran(val baslik: String) { PROJELER("Projeler"), KULLANIM("Kullanım"), GOREVLER("Zamanlanmış görevler"), BECERILER("Beceriler"), AYARLAR("Ayarlar") }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EkranCercevesi(baslik: String, kapat: () -> Unit, eylem: @Composable RowScope.() -> Unit = {}, icerik: @Composable ColumnScope.() -> Unit) {
    BackHandler { kapat() }
    Scaffold(containerColor = Renk.zemin, topBar = {
        TopAppBar(title = { Text(baslik, fontFamily = Serif, fontSize = 19.sp) },
            navigationIcon = { IconButton(kapat) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Geri") } },
            actions = eylem, colors = TopAppBarDefaults.topAppBarColors(containerColor = Renk.zemin))
    }) { ic -> Column(Modifier.fillMaxSize().padding(ic).padding(horizontal = 16.dp), content = icerik) }
}

@Composable
fun Kart(icerik: @Composable ColumnScope.() -> Unit) {
    Surface(shape = RoundedCornerShape(14.dp), color = Renk.kart, border = androidx.compose.foundation.BorderStroke(1.dp, Renk.cizgi),
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)) { Column(Modifier.padding(14.dp), content = icerik) }
}

fun sayi(n: Long): String = when {
    n >= 1_000_000 -> String.format(Locale("tr"), "%.1f M", n / 1_000_000.0)
    n >= 1_000 -> String.format(Locale("tr"), "%.1f B", n / 1_000.0)
    else -> n.toString()
}

// ── Kullanım ──────────────────────────────────────────────────────────────
@Composable
fun KullanimEkrani(api: Api, kapat: () -> Unit) {
    var kayitlar by remember { mutableStateOf<List<Kullanim>?>(null) }
    var hata by remember { mutableStateOf<String?>(null) }
    var donem by remember { mutableStateOf(1) }
    LaunchedEffect(api) { runCatching { kayitlar = api.kullanimKayitlari() }.onFailure { hata = it.message } }
    EkranCercevesi("Kullanım", kapat) {
        val donemler = listOf("Bugün" to 1, "7 gün" to 7, "30 gün" to 30, "1 yıl" to 365)
        Row(Modifier.padding(vertical = 6.dp)) {
            donemler.forEach { (ad, g) -> FilterChip(donem == g, { donem = g }, { Text(ad) }, modifier = Modifier.padding(end = 6.dp)) }
        }
        hata?.let { Text(it, color = Color(0xFFE5484D)) }
        val k = kayitlar
        if (k == null && hata == null) { CircularProgressIndicator(color = Renk.vurgu); return@EkranCercevesi }
        if (k == null) return@EkranCercevesi
        val sinir = if (donem == 1) Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0) }.timeInMillis / 1000.0
                    else System.currentTimeMillis() / 1000.0 - donem * 86400.0
        val secili = k.filter { it.zaman >= sinir }
        val giris = secili.sumOf { it.giris }; val cikis = secili.sumOf { it.cikis }; val onb = secili.sumOf { it.onbellek }
        LazyColumn {
            item {
                Kart {
                    Text("Toplam", color = Renk.soluk, fontSize = 12.sp)
                    Text(sayi(giris + cikis) + " token", color = Renk.yazi, fontSize = 26.sp, fontFamily = Serif)
                    Text("Giriş ${sayi(giris)} · Çıkış ${sayi(cikis)} · Önbellek ${sayi(onb)} · ${secili.size} oturum", color = Renk.soluk, fontSize = 13.sp)
                }
                Text("Modellere göre", color = Renk.soluk, fontSize = 12.sp, modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
            }
            val modeller = secili.groupBy { it.model }.mapValues { (_, l) -> l.sumOf { it.giris + it.cikis } }.toList().sortedByDescending { it.second }
            val enCok = modeller.firstOrNull()?.second?.coerceAtLeast(1) ?: 1
            items(modeller) { (m, t) ->
                Column(Modifier.padding(vertical = 6.dp)) {
                    Row { Text(m, color = Renk.yazi, fontSize = 14.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(sayi(t), color = Renk.soluk, fontSize = 13.sp) }
                    Box(Modifier.padding(top = 4.dp).fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(Renk.cizgi)) {
                        Box(Modifier.fillMaxWidth(t.toFloat() / enCok).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(Renk.vurgu))
                    }
                }
            }
            if (donem > 1) {
                item { Text("Günlere göre", color = Renk.soluk, fontSize = 12.sp, modifier = Modifier.padding(top = 14.dp, bottom = 4.dp)) }
                val gf = SimpleDateFormat(if (donem > 30) "MMMM yyyy" else "d MMMM EEE", Locale("tr"))
                val gunler = secili.groupBy { gf.format(Date((it.zaman * 1000).toLong())) }
                    .map { (g, l) -> Triple(g, l.maxOf { it.zaman }, l.sumOf { it.giris + it.cikis }) }.sortedByDescending { it.second }
                items(gunler) { (g, _, t) ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) { Text(g, color = Renk.yazi, modifier = Modifier.weight(1f)); Text(sayi(t), color = Renk.soluk) }
                }
            }
            item { Text("Kaynak: oturum kayıtları (son 1000 oturum). Abonelik hesaplarının kalan kotası burada görünmez.",
                color = Renk.soluk, fontSize = 11.sp, modifier = Modifier.padding(vertical = 16.dp)) }
        }
    }
}

// ── Zamanlanmış görevler ──────────────────────────────────────────────────
fun tarihKisa(s: String): String = runCatching {
    val d = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).parse(s.take(19))!!
    SimpleDateFormat("d MMM HH:mm", Locale("tr")).format(d)
}.getOrDefault(s.take(16))

@Composable
fun GorevlerEkrani(api: Api, kapat: () -> Unit) {
    val kapsam = rememberCoroutineScope()
    var liste by remember { mutableStateOf<List<Gorev>?>(null) }
    var hata by remember { mutableStateOf<String?>(null) }
    var ekle by remember { mutableStateOf(false) }
    fun yenile() = kapsam.launch { runCatching { liste = api.gorevler() }.onFailure { hata = it.message } }
    LaunchedEffect(api) { yenile() }
    EkranCercevesi("Zamanlanmış görevler", kapat, eylem = { IconButton({ ekle = true }) { Icon(Icons.Filled.Add, "Görev ekle") } }) {
        hata?.let { Text(it, color = Color(0xFFE5484D), fontSize = 13.sp) }
        val l = liste ?: run { if (hata == null) CircularProgressIndicator(color = Renk.vurgu); return@EkranCercevesi }
        if (l.isEmpty()) Text("Henüz zamanlanmış görev yok. Sağ üstteki + ile ekleyebilir ya da sohbette \"her sabah 9'da … yap\" diyebilirsin.", color = Renk.soluk)
        LazyColumn {
            items(l, key = { it.id }) { g ->
                var menu by remember { mutableStateOf(false) }
                Kart {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(g.ad, color = Renk.yazi, fontWeight = FontWeight.Medium)
                            Text(g.zaman + (if (!g.acik || g.durum == "paused") " · duraklatıldı" else ""), color = Renk.soluk, fontSize = 12.sp)
                        }
                        Box {
                            IconButton({ menu = true }) { Icon(Icons.Outlined.MoreVert, "Seçenekler", tint = Renk.soluk) }
                            DropdownMenu(menu, { menu = false }, containerColor = Renk.kart) {
                                val durdu = !g.acik || g.durum == "paused"
                                listOf("run" to "Şimdi çalıştır", (if (durdu) "resume" to "Devam ettir" else "pause" to "Duraklat"), "sil" to "Sil").forEach { (k, a) ->
                                    DropdownMenuItem({ Text(a, color = if (k == "sil") Color(0xFFE5484D) else Renk.yazi) }, {
                                        menu = false; kapsam.launch { runCatching { api.gorevIslem(g.id, k) }.onFailure { hata = it.message }; yenile() } })
                                }
                            }
                        }
                    }
                    if (g.istem.isNotBlank()) Text(g.istem, color = Renk.yazi, fontSize = 13.sp, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
                    Text(listOfNotNull(g.sonraki.takeIf { it.isNotBlank() }?.let { "Sıradaki: ${tarihKisa(it)}" },
                        g.son.takeIf { it.isNotBlank() }?.let { "Son: ${tarihKisa(it)}" + (if (g.sonDurum.isNotBlank()) " (${if (g.sonDurum == "ok") "başarılı" else g.sonDurum})" else "") })
                        .joinToString(" · "), color = Renk.soluk, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                }
            }
        }
    }
    if (ekle) {
        var ad by remember { mutableStateOf("") }; var zaman by remember { mutableStateOf("0 9 * * *") }; var istem by remember { mutableStateOf("") }
        AlertDialog({ ekle = false }, containerColor = Renk.kart, title = { Text("Yeni görev") }, text = {
            Column {
                OutlinedTextField(ad, { ad = it }, label = { Text("Ad") }, singleLine = true)
                OutlinedTextField(zaman, { zaman = it }, label = { Text("Zaman") }, singleLine = true,
                    supportingText = { Text("Örnek: 0 9 * * * (her gün 09:00), every 2h, 30m") })
                OutlinedTextField(istem, { istem = it }, label = { Text("HIPPI ne yapsın?") }, minLines = 3)
            }
        }, confirmButton = { TextButton({
            if (ad.isNotBlank() && zaman.isNotBlank() && istem.isNotBlank()) { ekle = false
                kapsam.launch { runCatching { api.gorevEkle(ad.trim(), zaman.trim(), istem.trim()) }.onFailure { hata = it.message }; yenile() } }
        }) { Text("Ekle") } }, dismissButton = { TextButton({ ekle = false }) { Text("Vazgeç") } })
    }
}

// ── Beceriler ─────────────────────────────────────────────────────────────
@Composable
fun BecerilerEkrani(api: Api, kapat: () -> Unit, kullan: (String) -> Unit) {
    var liste by remember { mutableStateOf<List<Beceri>?>(null) }
    var hata by remember { mutableStateOf<String?>(null) }
    var ara by remember { mutableStateOf("") }
    LaunchedEffect(api) { runCatching { liste = api.beceriler() }.onFailure { hata = it.message } }
    EkranCercevesi("Beceriler", kapat) {
        OutlinedTextField(ara, { ara = it }, placeholder = { Text("Beceri ara") }, singleLine = true, leadingIcon = { Icon(Icons.Outlined.Search, null) },
            shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp))
        hata?.let { Text(it, color = Color(0xFFE5484D), fontSize = 13.sp) }
        val l = liste ?: run { if (hata == null) CircularProgressIndicator(color = Renk.vurgu); return@EkranCercevesi }
        val suzulmus = l.filter { ara.isBlank() || it.ad.contains(ara, true) || it.aciklama.contains(ara, true) }
        Text("${suzulmus.size} beceri · dokun: sohbette kullan", color = Renk.soluk, fontSize = 12.sp)
        LazyColumn {
            suzulmus.groupBy { it.kategori.ifBlank { "genel" } }.toSortedMap().forEach { (kat, bl) ->
                item { Text(kat, color = Renk.vurgu, fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 12.dp, bottom = 2.dp)) }
                items(bl, key = { "$kat/${it.ad}" }) { b ->
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { kullan(b.ad) }.padding(vertical = 8.dp, horizontal = 4.dp)) {
                        Text(b.ad, color = Renk.yazi, fontSize = 14.sp)
                        if (b.aciklama.isNotBlank()) Text(b.aciklama, color = Renk.soluk, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

// ── Ayarlar ───────────────────────────────────────────────────────────────
@Composable
fun AyarlarEkrani(api: Api, p: android.content.SharedPreferences, kapat: () -> Unit, cikis: () -> Unit) {
    var surum by remember { mutableStateOf("…") }
    LaunchedEffect(api) { surum = api.surum() }
    var masaustu by remember { mutableStateOf(p.getString("masaustu", "https://<TAILSCALE_ADRESI>") ?: "") }
    var sesli by remember { mutableStateOf(p.getBoolean("sesli", false)) }
    var uyan by remember { mutableStateOf(p.getBoolean("uyan", false)) }
    var cikisSor by remember { mutableStateOf(false) }
    val bag = androidx.compose.ui.platform.LocalContext.current
    val uygSurum = runCatching { bag.packageManager.getPackageInfo(bag.packageName, 0).versionName }.getOrNull() ?: "?"
    EkranCercevesi("Ayarlar", kapat) {
        LazyColumn {
            item {
                Kart {
                    Text("Sunucu", color = Renk.soluk, fontSize = 12.sp)
                    Text(p.getString("adres", "") ?: "", color = Renk.yazi, fontSize = 14.sp)
                    Text("Durum: $surum", color = Renk.soluk, fontSize = 12.sp)
                    // Hangi bilgisayar çalıştırsın: Drago (masaüstü) veya ROG (laptop)
                    val sunucular = listOf("Drago" to "https://<TAILSCALE_ADRESI>:8445",
                        "ROG" to "https://<TAILSCALE_ADRESI>:8445")
                    Row(Modifier.padding(top = 8.dp)) {
                        sunucular.forEach { (ad, url) ->
                            val secili = (p.getString("adres", "") ?: "").trimEnd('/') == url
                            TextButton({
                                p.edit().putString("adres", url).apply()
                                (bag as? android.app.Activity)?.recreate()
                            }) { Text(if (secili) "● $ad" else ad, color = if (secili) Renk.yazi else Renk.soluk) }
                        }
                    }
                }
                Kart { GucKarti(api) }
                Kart {
                    OutlinedTextField(masaustu, { masaustu = it; p.edit().putString("masaustu", it.trim()).apply() },
                        label = { Text("Terminal ve masaüstü adresi") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                Kart {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { Text("Yanıtları sesli oku", color = Renk.yazi); Text("Her yanıt Türkçe seslendirilir", color = Renk.soluk, fontSize = 12.sp) }
                        Switch(sesli, { sesli = it; p.edit().putBoolean("sesli", it).apply() })
                    }
                    HorizontalDivider(color = Renk.cizgi, modifier = Modifier.padding(vertical = 8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { Text("“Hey HIPPI” ile uyandır", color = Renk.yazi); Text("Uygulama kapalıyken de dinler (pil kullanır)", color = Renk.soluk, fontSize = 12.sp) }
                        Switch(uyan, { uyan = it; p.edit().putBoolean("uyan", it).apply() })
                    }
                }
                Kart {
                    Text("Uygulama sürümü $uygSurum", color = Renk.soluk, fontSize = 12.sp)
                    TextButton({ cikisSor = true }, contentPadding = PaddingValues(0.dp)) { Text("Sunucu bağlantısını kaldır", color = Color(0xFFE5484D)) }
                }
            }
        }
    }
    if (cikisSor) AlertDialog({ cikisSor = false }, containerColor = Renk.kart, title = { Text("Bağlantı kaldırılsın mı?") },
        text = { Text("Erişim anahtarı bu telefondan silinir; tekrar girmen gerekir.") },
        confirmButton = { TextButton({ cikisSor = false; cikis() }) { Text("Kaldır", color = Color(0xFFE5484D)) } },
        dismissButton = { TextButton({ cikisSor = false }) { Text("Vazgeç") } })
}
