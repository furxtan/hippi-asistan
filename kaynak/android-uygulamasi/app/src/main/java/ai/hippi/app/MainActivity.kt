package ai.hippi.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

// ── Renkler: HIPPI logosu — koyu mürdüm üstünde grenli, lekeli pembe-turuncu ışık ──
object Renk {
    val zemin = Color.Transparent; val kenar = Color(0xEE1A0F16); val kart = Color(0xB31A0F16)
    val cizgi = Color(0x33FFB347); val yazi = Color(0xFFFFF4EC); val soluk = Color(0xFFD9B8A8)
    val vurgu = Color(0xFFFF7A45); val vurguKoyu = Color(0xFFFF5C8A); val balon = Color(0xCC12090F)
    val taban = Color(0xFF1A0F16)
}

// Tüm ekranların arkasındaki zemin: koyu taban + bulanık turuncu/pembe lekeler + gren.
@Composable
fun HippiZemin() {
    val gren = remember {
        val n = 160; val r = Random(7)
        val px = IntArray(n * n) { val v = r.nextInt(256); android.graphics.Color.argb(22, v, v, v) }
        android.graphics.Bitmap.createBitmap(px, n, n, android.graphics.Bitmap.Config.ARGB_8888)
    }
    val firca = remember { android.graphics.BitmapShader(gren, android.graphics.Shader.TileMode.REPEAT, android.graphics.Shader.TileMode.REPEAT) }
    androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
        drawRect(Renk.taban)
        fun leke(c: Color, x: Float, y: Float, r: Float) = drawCircle(
            androidx.compose.ui.graphics.Brush.radialGradient(listOf(c, c.copy(alpha = 0f)), androidx.compose.ui.geometry.Offset(size.width * x, size.height * y), size.maxDimension * r),
            size.maxDimension * r, androidx.compose.ui.geometry.Offset(size.width * x, size.height * y))
        leke(Color(0xE6FF7A45), 0.15f, 0.12f, 0.75f)
        leke(Color(0xCCFF5C8A), 0.95f, 0.35f, 0.6f)
        leke(Color(0xD9FFB347), 0.35f, 0.95f, 0.7f)
        leke(Color(0x99FF6A3D), 0.8f, 0.85f, 0.45f)
        leke(Color(0x661A0F16), 0.55f, 0.5f, 0.35f)
        drawIntoCanvas { it.nativeCanvas.drawPaint(android.graphics.Paint().apply { shader = firca }) }
    }
}
val Serif = FontFamily.SansSerif
val MarkaFirca = androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFFFF5C8A), Color(0xFFFFB347)))

/** Logo rengiyle (pembe → turuncu) kalın, aralıklı "HIPPI" yazısı. */
@Composable
fun MarkaYazi(boyut: Int) {
    Text("HIPPI", fontSize = boyut.sp, fontWeight = FontWeight.Black, letterSpacing = (boyut / 6).sp,
        style = androidx.compose.ui.text.TextStyle(brush = MarkaFirca))
}

/** Kullanıma göre öneriler: en sık yazılan isteklerin ilk 4'ü, eksikse varsayılanlar. */
object OneriKullanim {
    fun kaydet(p: android.content.SharedPreferences, metin: String) {
        val m = metin.trim().replace("\n", " ").take(60); if (m.length < 6) return
        val eski = p.getString("kullanim", "")!!.split("\n").filter { it.isNotBlank() }
        p.edit().putString("kullanim", (eski + m).takeLast(60).joinToString("\n")).apply()
    }
    fun oneriler(p: android.content.SharedPreferences): List<String> {
        val varsayilan = listOf("Bugünkü hava ve planımı özetle", "Bir konuyu araştır ve karşılaştır", "Bana bir hatırlatma kur", "Bir metin yazmama yardım et")
        val sik = p.getString("kullanim", "")!!.split("\n").filter { it.isNotBlank() }
            .groupingBy { it }.eachCount().filter { it.value >= 2 }.entries.sortedByDescending { it.value }.map { it.key }
        return (sik + varsayilan).distinct().take(4)
    }
}

private val koyu = darkColorScheme(
    primary = Renk.vurgu, onPrimary = Color.White, background = Renk.zemin, onBackground = Renk.yazi,
    surface = Renk.zemin, onSurface = Renk.yazi, surfaceVariant = Renk.kart, onSurfaceVariant = Renk.soluk,
    outline = Renk.cizgi, secondaryContainer = Renk.kart
)

/** Başka uygulamadan "Paylaş → HIPPI" ile gelen metin ve dosyalar. */
data class Paylasim(val metin: String?, val uriler: List<android.net.Uri>)

class MainActivity : ComponentActivity() {
    private var tts: TextToSpeech? = null
    private val paylasim = mutableStateOf<Paylasim?>(null)
    companion object { @Volatile var onPlanda = false }

    private fun paylasimOku(i: Intent?): Paylasim? {
        if (i == null) return null
        val uriler = when (i.action) {
            Intent.ACTION_SEND -> listOfNotNull(if (android.os.Build.VERSION.SDK_INT >= 33) i.getParcelableExtra(Intent.EXTRA_STREAM, android.net.Uri::class.java)
                else @Suppress("DEPRECATION") i.getParcelableExtra(Intent.EXTRA_STREAM))
            Intent.ACTION_SEND_MULTIPLE -> (if (android.os.Build.VERSION.SDK_INT >= 33) i.getParcelableArrayListExtra(Intent.EXTRA_STREAM, android.net.Uri::class.java)
                else @Suppress("DEPRECATION") i.getParcelableArrayListExtra(Intent.EXTRA_STREAM)) ?: emptyList()
            else -> return null
        }
        val metin = i.getStringExtra(Intent.EXTRA_TEXT)
        return if (metin.isNullOrBlank() && uriler.isEmpty()) null else Paylasim(metin, uriler)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val p = getSharedPreferences("hippi", Context.MODE_PRIVATE)
        // İlk kurulum: adres ve anahtar adb ile intent ekstrası olarak gelebilir (dosyaya yazılmaz)
        intent.getStringExtra("anahtar")?.let { p.edit().putString("anahtar", it).apply() }
        intent.getStringExtra("adres")?.let { p.edit().putString("adres", it).apply() }
        if (intent.hasExtra("uyan")) p.edit().putBoolean("uyan", intent.getBooleanExtra("uyan", false)).apply()
        paylasim.value = paylasimOku(intent)
        tts = TextToSpeech(this) { if (it == TextToSpeech.SUCCESS) tts?.language = Locale("tr", "TR") }
        tts?.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
            override fun onStart(id: String?) { Konusma.suruyor.value = true }
            override fun onDone(id: String?) { Konusma.suruyor.value = false }
            @Deprecated("eski") override fun onError(id: String?) { Konusma.suruyor.value = false }
        })
        Konusma.durdur = { tts?.stop(); Konusma.suruyor.value = false }
        setContent { MaterialTheme(colorScheme = koyu) { Box(Modifier.fillMaxSize()) { HippiZemin() }; Uygulama(p, paylasim.value, { paylasim.value = null }) { tts?.speak(it, TextToSpeech.QUEUE_FLUSH, null, "h") } } }
    }
    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); paylasimOku(intent)?.let { paylasim.value = it } }
    override fun onResume() { super.onResume(); onPlanda = true; Bildirim.temizle(this) }
    override fun onPause() { onPlanda = false; super.onPause() }
    override fun onDestroy() { tts?.shutdown(); super.onDestroy() }
}

/** Sesli okuma sürüyor mu (canlı sesli sohbet sırayı buna göre bekler). */
object Konusma { val suruyor = mutableStateOf(false); var durdur: () -> Unit = {} }

/** Uzun iş bitince (uygulama arka plandayken) telefona bildirim. */
object Bildirim {
    private const val KANAL = "yanit"
    fun gonder(bag: Context, baslik: String, metin: String) {
        if (MainActivity.onPlanda) return
        if (android.os.Build.VERSION.SDK_INT >= 33 && androidx.core.content.ContextCompat.checkSelfPermission(bag, android.Manifest.permission.POST_NOTIFICATIONS)
            != android.content.pm.PackageManager.PERMISSION_GRANTED) return
        val y = bag.getSystemService(android.app.NotificationManager::class.java)
        y.createNotificationChannel(android.app.NotificationChannel(KANAL, "HIPPI yanıtları", android.app.NotificationManager.IMPORTANCE_DEFAULT))
        val ac = android.app.PendingIntent.getActivity(bag, 0, Intent(bag, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT)
        y.notify(7, android.app.Notification.Builder(bag, KANAL).setSmallIcon(R_drawable_logo()).setContentTitle(baslik)
            .setContentText(metin.take(120)).setStyle(android.app.Notification.BigTextStyle().bigText(metin.take(600)))
            .setContentIntent(ac).setAutoCancel(true).build())
    }
    fun temizle(bag: Context) { bag.getSystemService(android.app.NotificationManager::class.java).cancel(7) }
}

@Composable
fun Uygulama(p: android.content.SharedPreferences, paylasilan: Paylasim?, paylasimAlindi: () -> Unit, seslendir: (String) -> Unit) {
    var adres by remember { mutableStateOf(p.getString("adres", "https://<TAILSCALE_ADRESI>:8445") ?: "") }
    var anahtar by remember { mutableStateOf(p.getString("anahtar", "") ?: "") }
    if (anahtar.isBlank()) {
        Kurulum(adres) { a, k -> p.edit().putString("adres", a).putString("anahtar", k).apply(); adres = a; anahtar = k }
    } else {
        val api = remember(adres, anahtar) { Api(adres, anahtar) }
        Ana(api, p, paylasilan, paylasimAlindi, seslendir) { p.edit().remove("anahtar").apply(); anahtar = "" }
    }
}

@Composable
fun Logo(boyut: Int) {
    Image(painterResource(R_drawable_logo()), null, Modifier.size(boyut.dp).clip(RoundedCornerShape((boyut / 4).dp)))
}
fun R_drawable_logo() = ai.hippi.app.R.drawable.logo

@Composable
fun Kurulum(varsayilan: String, kaydet: (String, String) -> Unit) {
    var a by remember { mutableStateOf(varsayilan) }
    var k by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().background(Renk.zemin).systemBarsPadding().padding(28.dp),
        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Logo(72)
        Spacer(Modifier.height(18.dp))
        MarkaYazi(34)
        Text("Sunucuna bağlan", color = Renk.soluk, fontSize = 15.sp)
        Spacer(Modifier.height(28.dp))
        OutlinedTextField(a, { a = it }, label = { Text("Sunucu adresi") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(k, { k = it }, label = { Text("Erişim anahtarı") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(20.dp))
        Button({ if (k.isNotBlank()) kaydet(a.trim(), k.trim()) }, Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Renk.vurgu)) { Text("Bağlan", fontWeight = FontWeight.SemiBold) }
    }
}

fun selam(): String {
    val s = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when (s) { in 5..11 -> "Günaydın"; in 12..17 -> "İyi günler"; in 18..22 -> "İyi akşamlar"; else -> "İyi geceler" }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Ana(api: Api, p: android.content.SharedPreferences, paylasilan: Paylasim?, paylasimAlindi: () -> Unit, seslendir: (String) -> Unit, cikis: () -> Unit) {
    val kapsam = rememberCoroutineScope()
    val baglam = LocalContext.current
    val cekmece = rememberDrawerState(DrawerValue.Closed)
    var oturumlar by remember { mutableStateOf(listOf<Oturum>()) }
    var secili by remember { mutableStateOf<String?>(null) }
    var mesajlar by remember { mutableStateOf(listOf<Mesaj>()) }
    var calisiyor by remember { mutableStateOf(false) }
    var arac by remember { mutableStateOf<String?>(null) }
    var hata by remember { mutableStateOf<String?>(null) }
    var bagli by remember { mutableStateOf<Boolean?>(null) }
    var sesli by remember { mutableStateOf(p.getBoolean("sesli", false)) }
    var ara by remember { mutableStateOf("") }
    var ayar by remember { mutableStateOf(ModelAyar(p.getString("model", "") ?: "", p.getString("efor", "") ?: "", p.getBoolean("hizli", false))) }
    fun ayarla(a: ModelAyar) { ayar = a; p.edit().putString("model", a.model).putString("efor", a.efor).putBoolean("hizli", a.hizli).apply() }
    var terminal by remember { mutableStateOf(false) }
    var ekran by remember { mutableStateOf<Ekran?>(null) }
    var canli by remember { mutableStateOf(false) }
    var taslak by remember { mutableStateOf("") }
    var adlandirilan by remember { mutableStateOf<Oturum?>(null) }
    // Yeni sohbet bir projede açıldıysa projenin kimliği (ilk mesajla oturum projeye bağlanır)
    var yeniProje by remember { mutableStateOf<String?>(null) }

    suspend fun yenile() { runCatching { oturumlar = api.oturumlar() }.onFailure { hata = it.message } }
    LaunchedEffect(api) { bagli = api.saglik(); yenile() }

    fun ac(id: String?, proje: String? = null) {
        secili = id; mesajlar = emptyList(); hata = null; yeniProje = proje
        kapsam.launch { cekmece.close(); if (id != null) runCatching { mesajlar = api.mesajlar(id) }.onFailure { hata = it.message } }
    }

    fun gonder(metin: String, sesle: Boolean = false, ekler: List<Ek> = emptyList()) {
        if ((metin.isBlank() && ekler.isEmpty()) || calisiyor) return
        if (ekler.sumOf { e -> e.resimler.sumOf { it.length } + (e.metin?.length ?: 0) } > 9_000_000) { hata = "Ekler çok büyük (en fazla ~9 MB)"; return }
        calisiyor = true; hata = null
        if (metin.isNotBlank()) OneriKullanim.kaydet(p, metin)
        val gorunen = metin + (if (ekler.isEmpty()) "" else (if (metin.isBlank()) "" else "\n") + "📎 " + ekler.joinToString(", ") { it.ad })
        mesajlar = mesajlar + Mesaj("user", gorunen) + Mesaj("assistant", "")
        kapsam.launch {
            val yeni = secili == null
            val id = secili ?: runCatching { api.yeniOturum() }.getOrElse { hata = it.message; calisiyor = false; mesajlar = mesajlar.dropLast(1); return@launch }
            secili = id
            // Proje sohbetinin ilk mesajı: proje talimatı ve dosyaları bağlam olarak eklenir
            val proje = if (yeni) yeniProje?.let { pid -> ProjeDeposu.yukle(p).firstOrNull { it.id == pid } } else null
            if (proje != null) { ProjeDeposu.guncelle(p, proje.id) { it.copy(oturumlar = it.oturumlar + id) }; yeniProje = null }
            val giden = if (proje != null) metin + ProjeDeposu.baglam(proje) else metin
            val sb = StringBuilder()
            val kullanilan = mutableListOf<String>()
            api.sor(id, giden, ayar, ekler) { o ->
                kapsam.launch {
                    when (o) {
                        is Olay.Parca -> { sb.append(o.metin); arac = null; mesajlar = mesajlar.dropLast(1) + Mesaj("assistant", sb.toString(), araclar = kullanilan.toList()) }
                        is Olay.Arac -> { arac = if (o.durum == "basladi") o.ad else null
                            if (o.durum == "basladi" && o.ad.isNotBlank() && o.ad != "_thinking") { kullanilan += o.ad; mesajlar = mesajlar.dropLast(1) + Mesaj("assistant", sb.toString(), araclar = kullanilan.toList()) } }
                        is Olay.Bitti -> { val son = o.metin ?: sb.toString(); mesajlar = mesajlar.dropLast(1) + Mesaj("assistant", son, araclar = kullanilan.toList()); if (sesli || sesle) seslendir(son)
                            Bildirim.gonder(baglam, oturumlar.firstOrNull { it.id == id }?.baslik ?: "HIPPI yanıtladı", son) }
                        is Olay.Hata -> hata = o.mesaj
                    }
                }
            }
            calisiyor = false; arac = null
            if (mesajlar.lastOrNull()?.let { it.rol == "assistant" && it.metin.isBlank() } == true) mesajlar = mesajlar.dropLast(1)
            yenile()
        }
    }

    // Paylaşılan metin taslağa, dosyalar ek olarak gelir; kullanıcı ne soracağını yazıp gönderir
    var paylasilanEkler by remember { mutableStateOf(listOf<android.net.Uri>()) }
    LaunchedEffect(paylasilan) {
        paylasilan?.let { s -> ac(null); s.metin?.takeIf { it.isNotBlank() }?.let { taslak = it }; paylasilanEkler = s.uriler; paylasimAlindi() }
    }

    // "Hey HIPPI": arka plan servisi (uygulama kapalıyken de dinler)
    val bag = LocalContext.current
    var uyan by remember { mutableStateOf(p.getBoolean("uyan", false)) }
    val uyanDurum = if (uyan) "Arka planda “Hey HIPPI” açık — bildirimden kapatabilirsin" else ""
    val servis = Intent(bag, Dinleyici::class.java)
    val izin = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { s ->
        if (s[android.Manifest.permission.RECORD_AUDIO] == true) androidx.core.content.ContextCompat.startForegroundService(bag, servis)
        else { uyan = false; p.edit().putBoolean("uyan", false).apply(); hata = "Mikrofon izni gerekli" }
    }
    val mikIzni = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { if (it) canli = true else hata = "Canlı sohbet için mikrofon izni gerekli" }
    // Yanıt bildirimi için izni bir kez iste (Android 13+)
    val bildirimIzni = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { p.edit().putBoolean("bildirim_soruldu", true).apply() }
    LaunchedEffect(Unit) {
        if (android.os.Build.VERSION.SDK_INT >= 33 && !p.getBoolean("bildirim_soruldu", false) && androidx.core.content.ContextCompat.checkSelfPermission(bag,
                android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) bildirimIzni.launch(android.Manifest.permission.POST_NOTIFICATIONS)
    }
    LaunchedEffect(uyan) {
        if (uyan) {
            val gerek = mutableListOf(android.Manifest.permission.RECORD_AUDIO)
            if (android.os.Build.VERSION.SDK_INT >= 33) gerek += android.Manifest.permission.POST_NOTIFICATIONS
            if (gerek.all { androidx.core.content.ContextCompat.checkSelfPermission(bag, it) == android.content.pm.PackageManager.PERMISSION_GRANTED })
                androidx.core.content.ContextCompat.startForegroundService(bag, servis)
            else izin.launch(gerek.toTypedArray())
        } else bag.stopService(servis)
    }

    if (terminal) { TerminalEkrani(p.getString("masaustu", "https://<TAILSCALE_ADRESI>") ?: "") { terminal = false }; return }
    if (canli) {
        CanliSesEkrani(calisiyor, mesajlar.lastOrNull { it.rol == "assistant" }?.metin ?: "", { gonder(it, true) }, { Konusma.durdur() }) { canli = false }
        return
    }
    ekran?.let { e ->
        val kapat = { ekran = null; sesli = p.getBoolean("sesli", false); uyan = p.getBoolean("uyan", false) }
        when (e) {
            Ekran.PROJELER -> ProjelerEkrani(p, oturumlar, kapat) { pid, oid -> ekran = null; ac(oid, if (oid == null) pid else null) }
            Ekran.KULLANIM -> KullanimEkrani(api, kapat)
            Ekran.GOREVLER -> GorevlerEkrani(api, kapat)
            Ekran.BECERILER -> BecerilerEkrani(api, kapat) { ad -> kapat(); taslak = "$ad becerisini kullanarak: " }
            Ekran.AYARLAR -> AyarlarEkrani(api, p, kapat, cikis)
        }
        return
    }
    ModalNavigationDrawer(drawerState = cekmece, drawerContent = {
        ModalDrawerSheet(drawerContainerColor = Renk.kenar, drawerShape = RoundedCornerShape(topEnd = 20.dp, bottomEnd = 20.dp), modifier = Modifier.width(310.dp)) {
            Column(Modifier.fillMaxHeight().systemBarsPadding().padding(horizontal = 14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 14.dp)) {
                    Logo(30); Spacer(Modifier.width(10.dp))
                    MarkaYazi(22)
                }
                Surface(onClick = { ac(null) }, shape = RoundedCornerShape(12.dp), color = Renk.kart, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(26.dp).clip(CircleShape).background(Renk.vurgu), contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Add, null, tint = Color.White, modifier = Modifier.size(18.dp)) }
                        Spacer(Modifier.width(10.dp)); Text("Yeni sohbet", color = Renk.yazi, fontWeight = FontWeight.Medium)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Surface(onClick = { terminal = true; kapsam.launch { cekmece.close() } }, shape = RoundedCornerShape(12.dp), color = Color.Transparent, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Terminal, null, tint = Renk.soluk, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp)); Text("Terminal ve masaüstü", color = Renk.yazi)
                    }
                }
                listOf(Triple(Ekran.PROJELER, Icons.Outlined.Folder, "Projeler"), Triple(Ekran.GOREVLER, Icons.Outlined.Schedule, "Zamanlanmış görevler"), Triple(Ekran.BECERILER, Icons.Outlined.AutoAwesome, "Beceriler"),
                    Triple(Ekran.KULLANIM, Icons.Outlined.BarChart, "Kullanım"), Triple(Ekran.AYARLAR, Icons.Outlined.Settings, "Ayarlar")).forEach { (e, ik, ad) ->
                    Surface(onClick = { ekran = e; kapsam.launch { cekmece.close() } }, shape = RoundedCornerShape(12.dp), color = Color.Transparent, modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(ik, null, tint = Renk.soluk, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(10.dp)); Text(ad, color = Renk.yazi)
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(ara, { ara = it }, placeholder = { Text("Sohbetlerde ara") }, singleLine = true,
                    leadingIcon = { Icon(Icons.Outlined.Search, null) }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                Text("Son sohbetler", color = Renk.soluk, fontSize = 12.sp, modifier = Modifier.padding(top = 16.dp, bottom = 6.dp, start = 4.dp))
                LazyColumn(Modifier.weight(1f)) {
                    items(oturumlar.filter { ara.isBlank() || it.baslik.contains(ara, true) }.sortedByDescending { it.sabit }, key = { it.id }) { o ->
                        OturumSatiri(o, o.id == secili, { ac(o.id) }) { ne ->
                            when (ne) {
                                "sil" -> kapsam.launch { runCatching { api.sil(o.id) }; if (secili == o.id) ac(null); yenile() }
                                "sabitle" -> kapsam.launch { runCatching { api.sabitle(o.id, !o.sabit) }.onFailure { hata = it.message }; yenile() }
                                "catalla" -> kapsam.launch { runCatching { api.catalla(o.id) }.onSuccess { yenile(); ac(it) }.onFailure { hata = it.message } }
                                "adlandir" -> adlandirilan = o
                            }
                        }
                    }
                }
                HorizontalDivider(color = Renk.cizgi)
                Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(34.dp).clip(CircleShape).background(Renk.vurguKoyu), contentAlignment = Alignment.Center) {
                        Text("F", color = Color.White, fontWeight = FontWeight.Bold) }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Furkan", color = Renk.yazi, fontWeight = FontWeight.Medium)
                        Text(when (bagli) { true -> "Bağlı"; false -> "Bağlantı yok"; else -> "Bağlanıyor…" }, color = if (bagli == false) Color(0xFFE5484D) else Renk.soluk, fontSize = 12.sp)
                    }
                    IconButton({ uyan = !uyan; p.edit().putBoolean("uyan", uyan).apply() }) {
                        Icon(Icons.Outlined.RecordVoiceOver, "Hey HIPPI", tint = if (uyan) Renk.vurgu else Renk.soluk) }
                    IconButton({ sesli = !sesli; p.edit().putBoolean("sesli", sesli).apply() }) {
                        Icon(if (sesli) Icons.Filled.VolumeUp else Icons.Outlined.VolumeOff, "Sesli yanıt", tint = if (sesli) Renk.vurgu else Renk.soluk) }
                    IconButton(cikis) { Icon(Icons.Outlined.Logout, "Bağlantıyı kaldır", tint = Renk.soluk) }
                }
            }
        }
    }) {
        Scaffold(containerColor = Renk.zemin, topBar = {
            CenterAlignedTopAppBar(
                title = { Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val projeAdi = remember(secili, yeniProje, oturumlar) { (yeniProje?.let { pid -> ProjeDeposu.yukle(p).firstOrNull { it.id == pid } } ?: ProjeDeposu.oturumunProjesi(p, secili))?.ad }
                    val ustBaslik = (oturumlar.firstOrNull { it.id == secili }?.baslik?.let { b -> projeAdi?.let { "$it · $b" } ?: b }) ?: projeAdi ?: ""
                    if (ustBaslik.isEmpty()) MarkaYazi(18) else Text(ustBaslik, fontFamily = Serif, fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    ModelSecici(ayar) { ayarla(it) } } },
                navigationIcon = { IconButton({ kapsam.launch { yenile(); cekmece.open() } }) { Icon(Icons.Filled.Menu, "Menü") } },
                actions = {
                    IconButton({
                        if (androidx.core.content.ContextCompat.checkSelfPermission(bag, android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED) canli = true
                        else mikIzni.launch(android.Manifest.permission.RECORD_AUDIO)
                    }) { Icon(Icons.Outlined.GraphicEq, "Canlı sesli sohbet") }
                    IconButton({ ac(null) }) { Icon(Icons.Outlined.EditNote, "Yeni sohbet") } },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Renk.zemin))
        }) { ic ->
            Column(Modifier.fillMaxSize().padding(ic).imePadding()) {
                Box(Modifier.weight(1f)) {
                    if (mesajlar.isEmpty()) Karsilama(yeniProje?.let { pid -> ProjeDeposu.yukle(p).firstOrNull { it.id == pid } }, remember(mesajlar.size) { OneriKullanim.oneriler(p) }) { gonder(it) } else Sohbet(mesajlar, calisiyor, arac) { ne, i ->
                        val mm = mesajlar[i]
                        when (ne) {
                            "kopyala" -> (bag.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("HIPPI", mm.metin))
                            "oku" -> seslendir(mm.metin)
                            "yanitla" -> taslak = mm.metin.lines().take(3).joinToString("\n") { "> $it" } + "\n\n"
                            "duzenle" -> { taslak = mm.metin }
                            "yeniden" -> mesajlar.subList(0, i).lastOrNull { it.rol == "user" }?.let { u -> mesajlar = mesajlar.subList(0, i); gonder(u.metin) }
                        }
                    }
                }
                if (uyan && uyanDurum.isNotBlank()) Text("🎙 $uyanDurum", color = Renk.vurgu, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 20.dp))
                hata?.let { Text(it, color = Color(0xFFE5484D), fontSize = 13.sp, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) }
                Yazici(calisiyor, taslak, { taslak = "" }, paylasilanEkler, { paylasilanEkler = emptyList() }, { hata = it }) { m, s, e -> gonder(m, s, e) }
                adlandirilan?.let { o ->
                    var ad by remember(o.id) { mutableStateOf(o.baslik) }
                    AlertDialog({ adlandirilan = null }, containerColor = Renk.kart, title = { Text("Yeniden adlandır") },
                        text = { OutlinedTextField(ad, { ad = it }, singleLine = true) },
                        confirmButton = { TextButton({ adlandirilan = null; kapsam.launch { runCatching { api.adlandir(o.id, ad.trim()) }; yenile() } }) { Text("Kaydet") } },
                        dismissButton = { TextButton({ adlandirilan = null }) { Text("Vazgeç") } })
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OturumSatiri(o: Oturum, secili: Boolean, tikla: () -> Unit, islem: (String) -> Unit) {
    var menu by remember { mutableStateOf(false) }
    Box {
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(if (secili) Renk.kart else Color.Transparent)
            .combinedClickable(onClick = tikla, onLongClick = { menu = true }).padding(horizontal = 10.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically) {
            if (o.sabit) { Icon(Icons.Filled.PushPin, null, tint = Renk.vurgu, modifier = Modifier.size(14.dp)); Spacer(Modifier.width(6.dp)) }
            Text(o.baslik, color = Renk.yazi, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            if (o.kaynak.isNotBlank() && o.kaynak != "api_server") Text(kaynakAdi(o.kaynak), color = Renk.soluk, fontSize = 11.sp)
        }
        DropdownMenu(menu, { menu = false }, containerColor = Renk.kart) {
            DropdownMenuItem({ Text(if (o.sabit) "Sabitlemeyi kaldır" else "Sabitle") }, { menu = false; islem("sabitle") }, leadingIcon = { Icon(Icons.Outlined.PushPin, null) })
            DropdownMenuItem({ Text("Yeniden adlandır") }, { menu = false; islem("adlandir") }, leadingIcon = { Icon(Icons.Outlined.Edit, null) })
            DropdownMenuItem({ Text("Çatalla (kopyasından devam et)") }, { menu = false; islem("catalla") }, leadingIcon = { Icon(Icons.Outlined.CallSplit, null) })
            DropdownMenuItem({ Text("Sil") }, { menu = false; islem("sil") }, leadingIcon = { Icon(Icons.Outlined.Delete, null) })
        }
    }
}

fun kaynakAdi(k: String) = when (k) { "telegram" -> "Telegram"; "webapp", "desktop", "tui", "local", "gui" -> "Bilgisayar"; "cli" -> "Terminal"; "cron" -> "Görev"; else -> k }

@Composable
fun Karsilama(proje: Proje? = null, oneriler: List<String> = emptyList(), sec: (String) -> Unit) {
    val nefes = rememberInfiniteTransition(label = "n")
    val a by nefes.animateFloat(0.75f, 1f, infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "a")
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.alpha(a)) { Logo(64) }
        Spacer(Modifier.height(18.dp))
        if (proje != null) {
            Text(proje.ad, fontFamily = Serif, fontSize = 28.sp, color = Renk.yazi, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            Text("Proje sohbeti · talimat ve ${proje.dosyalar.size} dosya ilk mesaja eklenecek", color = Renk.soluk, fontSize = 14.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(top = 6.dp))
            return@Column
        }
        Text("${selam()}, Furkan", fontFamily = Serif, fontSize = 28.sp, color = Renk.yazi)
        Text("Bugün ne yapalım?", color = Renk.soluk, fontSize = 15.sp, modifier = Modifier.padding(top = 6.dp))
        Spacer(Modifier.height(26.dp))
        val ikonlar = listOf(Icons.Outlined.WbSunny, Icons.Outlined.TravelExplore, Icons.Outlined.Alarm, Icons.Outlined.EditNote)
        oneriler.forEachIndexed { n, m -> val ik = ikonlar[n % ikonlar.size]
            Surface(onClick = { sec(m) }, shape = RoundedCornerShape(14.dp), color = Color(0xF0221419), tonalElevation = 0.dp, shadowElevation = 0.dp,
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(ik, null, tint = Renk.vurgu, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(12.dp)); Text(m, color = Renk.yazi, fontSize = 14.sp)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Sohbet(mesajlar: List<Mesaj>, calisiyor: Boolean, arac: String?, islem: (String, Int) -> Unit) {
    val liste = rememberLazyListState()
    LaunchedEffect(mesajlar.size, mesajlar.lastOrNull()?.metin?.length) { if (mesajlar.isNotEmpty()) liste.animateScrollToItem(mesajlar.size - 1) }
    LazyColumn(state = liste, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
        items(mesajlar.size) { i ->
            val m = mesajlar[i]
            AnimatedVisibility(true, enter = fadeIn()) {
                if (m.rol == "user") {
                    var um by remember { mutableStateOf(false) }
                    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.CenterEnd) {
                        DropdownMenu(um, { um = false }, containerColor = Renk.kart) {
                            DropdownMenuItem({ Text("Düzenle") }, { um = false; islem("duzenle", i) }, leadingIcon = { Icon(Icons.Outlined.Edit, null) })
                            DropdownMenuItem({ Text("Kopyala") }, { um = false; islem("kopyala", i) }, leadingIcon = { Icon(Icons.Outlined.ContentCopy, null) })
                        }
                        Box(Modifier.combinedClickable(onClick = {}, onLongClick = { um = true })) {
                            Text(m.metin, color = Renk.yazi, fontSize = 15.sp, lineHeight = 22.sp, modifier = Modifier.widthIn(max = 300.dp)
                                .clip(RoundedCornerShape(18.dp)).background(Renk.balon).border(1.dp, Renk.cizgi, RoundedCornerShape(18.dp)).padding(horizontal = 14.dp, vertical = 10.dp))
                        }
                    }
                } else {
                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                        Box(Modifier.padding(top = 2.dp)) { Logo(22) }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            if (m.araclar.isNotEmpty()) AracKutusu(m.araclar, calisiyor && i == mesajlar.size - 1)
                            if (m.metin.isBlank() && calisiyor) Dusunuyor(arac)
                            else Icerik(m.metin)
                            if (m.metin.isNotBlank() && !(calisiyor && i == mesajlar.size - 1)) Row(Modifier.padding(top = 2.dp)) {
                                listOf(Triple("kopyala", Icons.Outlined.ContentCopy, "Kopyala"), Triple("oku", Icons.Outlined.VolumeUp, "Sesli oku"),
                                    Triple("yanitla", Icons.Outlined.Reply, "Yanıtla"), Triple("yeniden", Icons.Outlined.Refresh, "Yeniden üret")).forEach { (k, ik, ad) ->
                                    IconButton({ islem(k, i) }, Modifier.size(34.dp)) { Icon(ik, ad, tint = Renk.soluk, modifier = Modifier.size(17.dp)) }
                                }
                            }
                            if (i == mesajlar.size - 1 && calisiyor && m.metin.isNotBlank() && arac != null) Dusunuyor(arac)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Dusunuyor(arac: String?) {
    val t = rememberInfiniteTransition(label = "d")
    val a by t.animateFloat(0.3f, 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "a")
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
        Box(Modifier.size(9.dp).alpha(a).clip(CircleShape).background(Renk.vurgu))
        Spacer(Modifier.width(8.dp))
        Text(if (arac.isNullOrBlank() || arac == "_thinking") "Düşünüyor…" else "Araç kullanıyor: $arac", color = Renk.soluk, fontSize = 13.sp)
    }
}

/** Basit markdown: **kalın**, `kod`, başlık satırları. */
fun md(s: String) = buildAnnotatedString {
    s.lines().forEachIndexed { n, satir0 ->
        var satir = satir0
        val baslik = satir.startsWith("#")
        if (baslik) satir = satir.trimStart('#').trim()
        if (satir.startsWith("- ") || satir.startsWith("* ")) satir = "•  " + satir.drop(2)
        val bas = length
        var i = 0
        while (i < satir.length) {
            when {
                satir.startsWith("**", i) && satir.indexOf("**", i + 2) > 0 -> { val e = satir.indexOf("**", i + 2)
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(satir.substring(i + 2, e)) }; i = e + 2 }
                satir[i] == '`' && satir.indexOf('`', i + 1) > 0 -> { val e = satir.indexOf('`', i + 1)
                    withStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = Color(0xFF1A1A19), color = Color(0xFFF0B9A5))) { append(satir.substring(i + 1, e)) }; i = e + 1 }
                else -> { append(satir[i]); i++ }
            }
        }
        if (baslik) addStyle(SpanStyle(fontWeight = FontWeight.SemiBold, fontFamily = Serif, fontSize = 18.sp), bas, length)
        if (n < s.lines().size - 1) append('\n')
    }
}

@Composable
fun Yazici(calisiyor: Boolean, taslak: String, taslakAlindi: () -> Unit, gelenEkler: List<android.net.Uri>, eklerAlindi: () -> Unit,
           hataGoster: (String) -> Unit, gonder: (String, Boolean, List<Ek>) -> Unit) {
    var metin by remember { mutableStateOf("") }
    var ekler by remember { mutableStateOf(listOf<Ek>()) }
    var hazirlaniyor by remember { mutableStateOf(0) }
    LaunchedEffect(taslak) { if (taslak.isNotBlank()) { metin = taslak; taslakAlindi() } }
    val bag = LocalContext.current
    val kapsam = rememberCoroutineScope()
    fun yolla(m: String, sesle: Boolean) { gonder(m, sesle, ekler); metin = ""; ekler = emptyList() }
    val ses = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let { yolla(if (metin.isBlank()) it else "$metin $it", true) }
    }
    fun ekle(uriler: List<android.net.Uri>) = uriler.forEach { u ->
        hazirlaniyor++
        kapsam.launch {
            runCatching { ekHazirla(bag, u) }.onSuccess { ekler = ekler + it }.onFailure { hataGoster(it.message ?: "Dosya eklenemedi") }
            hazirlaniyor--
        }
    }
    val secici = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { ekle(it) }
    LaunchedEffect(gelenEkler) { if (gelenEkler.isNotEmpty()) { ekle(gelenEkler); eklerAlindi() } }
    Surface(shape = RoundedCornerShape(24.dp), color = Renk.kart, border = androidx.compose.foundation.BorderStroke(1.dp, Renk.cizgi),
        shadowElevation = 6.dp, modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 10.dp)) {
        Column(Modifier.padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp)) {
            if (ekler.isNotEmpty() || hazirlaniyor > 0) Row(Modifier.fillMaxWidth().horizontalScroll(androidx.compose.foundation.rememberScrollState()).padding(top = 6.dp)) {
                ekler.forEachIndexed { n, e ->
                    InputChip(true, { ekler = ekler.filterIndexed { i, _ -> i != n } },
                        label = { Text(e.ad, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 160.dp)) },
                        leadingIcon = { Icon(if (e.resimler.isNotEmpty()) Icons.Outlined.Image else Icons.Outlined.Description, null, Modifier.size(16.dp)) },
                        trailingIcon = { Icon(Icons.Filled.Close, "Kaldır", Modifier.size(16.dp)) },
                        colors = InputChipDefaults.inputChipColors(selectedContainerColor = Renk.kenar), modifier = Modifier.padding(end = 6.dp))
                }
                if (hazirlaniyor > 0) CircularProgressIndicator(Modifier.size(20.dp).align(Alignment.CenterVertically), color = Renk.vurgu, strokeWidth = 2.dp)
            }
            TextField(metin, { metin = it }, placeholder = { Text("HIPPI'ye yaz…", color = Renk.soluk) }, maxLines = 6,
                colors = TextFieldDefaults.colors(focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent, cursorColor = Renk.vurgu),
                modifier = Modifier.fillMaxWidth().offset(x = (-14).dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton({ secici.launch("*/*") }, Modifier.offset(x = (-10).dp)) { Icon(Icons.Outlined.AttachFile, "Dosya veya resim ekle", tint = Renk.soluk) }
                Spacer(Modifier.weight(1f))
                IconButton({
                    ses.launch(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR")
                        .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM).putExtra(RecognizerIntent.EXTRA_PROMPT, "Dinliyorum…"))
                }) { Icon(Icons.Outlined.Mic, "Sesle yaz", tint = Renk.soluk) }
                val aktif = (metin.isNotBlank() || ekler.isNotEmpty()) && !calisiyor && hazirlaniyor == 0
                Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(if (aktif) Renk.vurgu else Renk.cizgi)
                    .clickable(enabled = aktif) { yolla(metin.trim(), false) }, contentAlignment = Alignment.Center) {
                    if (calisiyor) CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                    else Icon(Icons.Filled.ArrowUpward, "Gönder", tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}


val MODELLER = listOf(
    "" to "Otomatik (en uygun)", "hippi-claude" to "Claude", "hippi-abonelik" to "Gemini",
    "hippi-gpt" to "ChatGPT", "hippi-bulut-guclu" to "Ücretsiz bulut", "hippi-yerel-guclu" to "Yerel (internetsiz)")
val EFORLAR = listOf("" to "Varsayılan", "low" to "Düşük", "medium" to "Orta", "high" to "Yüksek", "xhigh" to "Çok yüksek")

/** Claude uygulamasındaki gibi model / efor / hızlı mod seçici. */
@Composable
fun ModelSecici(ayar: ModelAyar, degis: (ModelAyar) -> Unit) {
    var acik by remember { mutableStateOf(false) }
    val ad = MODELLER.firstOrNull { it.first == ayar.model }?.second ?: ayar.model
    Box {
        Row(Modifier.clip(RoundedCornerShape(8.dp)).clickable { acik = true }.padding(horizontal = 6.dp, vertical = 1.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(ad + (if (ayar.hizli) " · hızlı" else "") + (EFORLAR.firstOrNull { it.first == ayar.efor && it.first.isNotBlank() }?.let { " · ${it.second.lowercase()}" } ?: ""),
                color = Renk.soluk, fontSize = 12.sp)
            Icon(Icons.Filled.KeyboardArrowDown, null, tint = Renk.soluk, modifier = Modifier.size(16.dp))
        }
        DropdownMenu(acik, { acik = false }, containerColor = Renk.kart) {
            Text("Model", color = Renk.soluk, fontSize = 12.sp, modifier = Modifier.padding(start = 14.dp, top = 6.dp))
            MODELLER.forEach { (k, a) -> DropdownMenuItem({ Text(a) }, { degis(ayar.copy(model = k)) },
                trailingIcon = { if (k == ayar.model) Icon(Icons.Filled.Check, null, tint = Renk.vurgu) }) }
            HorizontalDivider(color = Renk.cizgi)
            Text("Düşünme eforu", color = Renk.soluk, fontSize = 12.sp, modifier = Modifier.padding(start = 14.dp, top = 6.dp))
            EFORLAR.forEach { (k, a) -> DropdownMenuItem({ Text(a) }, { degis(ayar.copy(efor = k)) },
                trailingIcon = { if (k == ayar.efor) Icon(Icons.Filled.Check, null, tint = Renk.vurgu) }) }
            HorizontalDivider(color = Renk.cizgi)
            DropdownMenuItem({ Text("Hızlı mod") }, { degis(ayar.copy(hizli = !ayar.hizli)) },
                trailingIcon = { Switch(ayar.hizli, { degis(ayar.copy(hizli = it)) }) })
        }
    }
}

/** Terminal ve tam masaüstü (bilgisayardaki HIPPI: terminal panelleri, AMPA'ya SSH, Claude Code). */
@Composable
fun TerminalEkrani(adres: String, kapat: () -> Unit) {
    androidx.activity.compose.BackHandler { kapat() }
    Column(Modifier.fillMaxSize().background(Renk.zemin).systemBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(kapat) { Icon(Icons.Filled.Close, "Kapat") }
            Text("Terminal ve masaüstü", color = Renk.yazi, fontFamily = Serif, fontSize = 17.sp)
        }
        androidx.compose.ui.viewinterop.AndroidView(factory = { c ->
            android.webkit.WebView(c).apply {
                settings.javaScriptEnabled = true; settings.domStorageEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                android.webkit.CookieManager.getInstance().setAcceptCookie(true)
                webViewClient = android.webkit.WebViewClient()
                webChromeClient = object : android.webkit.WebChromeClient() {
                    override fun onPermissionRequest(r: android.webkit.PermissionRequest) { r.grant(r.resources) }
                }
                loadUrl(adres)
            }
        }, modifier = Modifier.fillMaxSize().imePadding())
    }
}

/** Claude'daki gibi: kullanılan araçlar açılır kutuda. */
@Composable
fun AracKutusu(araclar: List<String>, suruyor: Boolean) {
    var acik by remember { mutableStateOf(false) }
    Surface(onClick = { acik = !acik }, shape = RoundedCornerShape(10.dp), color = Renk.kenar,
        border = androidx.compose.foundation.BorderStroke(1.dp, Renk.cizgi), modifier = Modifier.padding(bottom = 6.dp)) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Build, null, tint = Renk.soluk, modifier = Modifier.size(14.dp)); Spacer(Modifier.width(6.dp))
                Text((if (suruyor) "Çalışıyor: " else "") + "${araclar.size} araç kullanıldı", color = Renk.soluk, fontSize = 12.5.sp)
                Icon(if (acik) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown, null, tint = Renk.soluk, modifier = Modifier.size(16.dp))
            }
            if (acik) araclar.forEachIndexed { n, a ->
                Text("${n + 1}. ${aracAdi(a)}", color = Renk.yazi, fontSize = 12.5.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.padding(top = 3.dp))
            }
        }
    }
}

fun aracAdi(a: String) = when (a) {
    "terminal" -> "Terminal komutu"; "web_search" -> "Web araması"; "web_extract" -> "Web sayfası okuma"; "read_file" -> "Dosya okuma"
    "write_file" -> "Dosya yazma"; "patch" -> "Dosya düzenleme"; "search_files" -> "Dosya arama"; "browser_navigate" -> "Tarayıcı"
    "delegate_task" -> "Alt görev (işçi)"; "memory" -> "Hafıza"; "skill_view" -> "Beceri okuma"; "todo" -> "Yapılacaklar"; else -> a
}

/** Yapıt önizleme: HIPPI'nin yazdığı HTML/SVG'yi tam ekran WebView'da gösterir (ağ erişimi yok). */
@Composable
fun Onizleme(html: String, kapat: () -> Unit) {
    androidx.compose.ui.window.Dialog(kapat, androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(Renk.zemin)) {
            Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(kapat) { Icon(Icons.Filled.Close, "Kapat") }
                Text("Önizleme", color = Renk.yazi, fontFamily = Serif, fontSize = 17.sp)
            }
            androidx.compose.ui.viewinterop.AndroidView(factory = { c ->
                android.webkit.WebView(c).apply {
                    settings.javaScriptEnabled = true
                    settings.blockNetworkLoads = true; settings.allowFileAccess = false; settings.allowContentAccess = false
                    val sayfa = if (html.contains("<html", true)) html
                        else "<!doctype html><meta name=viewport content='width=device-width,initial-scale=1'><body style='margin:0;background:#fff'>$html</body>"
                    loadDataWithBaseURL(null, sayfa, "text/html", "utf-8", null)
                }
            }, modifier = Modifier.fillMaxSize().background(Color.White))
        }
    }
}

/** Metni düz bölümlere ve ``` kod bloklarına ayırır; kod blokları kopyalanabilir. */
@Composable
fun Icerik(metin: String) {
    val parcalar = remember(metin) {
        val l = mutableListOf<Pair<String?, String>>(); val r = Regex("```([\\w+-]*)\\n?([\\s\\S]*?)(```|$)"); var son = 0
        r.findAll(metin).forEach { e -> if (e.range.first > son) l += null to metin.substring(son, e.range.first); l += e.groupValues[1] to e.groupValues[2].trimEnd(); son = e.range.last + 1 }
        if (son < metin.length) l += null to metin.substring(son); l }
    val bag = LocalContext.current
    var onizleme by remember { mutableStateOf<String?>(null) }
    onizleme?.let { html -> Onizleme(html) { onizleme = null } }
    Column {
        parcalar.forEach { (dil, t) ->
            if (dil == null) { if (t.isNotBlank()) SelectionContainer { Text(md(t.trim('\n')), color = Renk.yazi, fontSize = 15.5.sp, lineHeight = 24.sp) } }
            else Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFF1A1A19), border = androidx.compose.foundation.BorderStroke(1.dp, Renk.cizgi),
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Column {
                    Row(Modifier.fillMaxWidth().background(Renk.kenar).padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(dil.ifBlank { "kod" }, color = Renk.soluk, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        if ((dil.lowercase() in setOf("html", "htm", "svg") && Regex("<[a-zA-Z!]").containsMatchIn(t)) || (dil.lowercase() == "xml" && t.contains("<svg", true)))
                            TextButton({ onizleme = t }, contentPadding = PaddingValues(horizontal = 8.dp)) { Text("Önizle", color = Renk.vurgu, fontSize = 12.sp) }
                        IconButton({ (bag.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager)
                            .setPrimaryClip(android.content.ClipData.newPlainText("kod", t)) }, Modifier.size(34.dp)) {
                            Icon(Icons.Outlined.ContentCopy, "Kodu kopyala", tint = Renk.soluk, modifier = Modifier.size(16.dp)) }
                    }
                    androidx.compose.foundation.layout.Box(Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState()).padding(12.dp)) {
                        SelectionContainer { Text(t, color = Color(0xFFE8E6DF), fontFamily = FontFamily.Monospace, fontSize = 13.sp, lineHeight = 19.sp, softWrap = false) }
                    }
                }
            }
        }
    }
}

