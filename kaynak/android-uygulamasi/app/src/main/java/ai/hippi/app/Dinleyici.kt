package ai.hippi.app

import android.app.*
import android.content.*
import android.content.pm.ServiceInfo
import android.os.BatteryManager
import android.os.Build
import android.os.IBinder
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.*
import java.util.Locale

/**
 * Arka plan "Hey HIPPI" dinleyicisi (uygulama kapalıyken de).
 * Güç tasarrufu: ekran kapalıyken ve şarjda değilken mikrofonu bırakır; pil %15 altındaysa durur.
 * Tanıma cihaz içinde (çevrimdışı tercih) yapılır. Komutu HIPPI'ye gönderir, cevabı sesli okur ve bildirime yazar.
 */
class Dinleyici : Service() {
    private val kapsam = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private lateinit var uyan: Uyandirma
    private var tts: TextToSpeech? = null
    private var mesgul = false
    private var ekranAcik = true

    private val alici = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            when (i.action) {
                Intent.ACTION_SCREEN_OFF -> { ekranAcik = false; guncelle() }
                Intent.ACTION_SCREEN_ON, Intent.ACTION_POWER_CONNECTED, Intent.ACTION_POWER_DISCONNECTED -> { if (i.action == Intent.ACTION_SCREEN_ON) ekranAcik = true; guncelle() }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        kanal()
        val n = bildirim("“Hey HIPPI” dinleniyor")
        if (Build.VERSION.SDK_INT >= 30) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE) else startForeground(1, n)
        tts = TextToSpeech(this) { if (it == TextToSpeech.SUCCESS) tts?.language = Locale("tr", "TR") }
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) {}
            override fun onDone(id: String?) { kapsam.launch { mesgul = false; guncelle() } }
            @Deprecated("") override fun onError(id: String?) { kapsam.launch { mesgul = false; guncelle() } }
        })
        uyan = Uyandirma(this, { k -> komut(k) }, { d -> if (d.isNotBlank() && !mesgul) yaz(d) })
        registerReceiver(alici, IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF); addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_POWER_CONNECTED); addAction(Intent.ACTION_POWER_DISCONNECTED)
        })
        guncelle()
    }

    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
        if (i?.action == "dur") { stopSelf(); return START_NOT_STICKY }
        return START_STICKY
    }

    private fun sarjda(): Boolean {
        val b = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return false
        val d = b.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        return d == BatteryManager.BATTERY_STATUS_CHARGING || d == BatteryManager.BATTERY_STATUS_FULL
    }

    private fun pil(): Int = (getSystemService(BATTERY_SERVICE) as BatteryManager).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)

    /** Dinlemeli mi? Ekran açıkken ya da şarjdayken; pil yeterliyse; HIPPI konuşmuyorken. */
    private fun guncelle() {
        val sarj = sarjda()
        val dinle = !mesgul && (ekranAcik || sarj) && (sarj || pil() > 15)
        if (dinle) { uyan.baslat(); yaz("“Hey HIPPI” dinleniyor") }
        else { uyan.durdur(); yaz(if (mesgul) "HIPPI çalışıyor…" else "Uykuda (ekran kapalı) — ekranı açınca dinler") }
    }

    private fun komut(metin: String) {
        mesgul = true; uyan.durdur(); yaz("“$metin” — düşünüyor…")
        val p = getSharedPreferences("hippi", MODE_PRIVATE)
        val adres = p.getString("adres", "") ?: ""; val anahtar = p.getString("anahtar", "") ?: ""
        if (anahtar.isBlank()) { konus("Önce uygulamada sunucuya bağlanmalısın."); return }
        val api = Api(adres, anahtar)
        kapsam.launch {
            val oturum = p.getString("sesOturum", null) ?: runCatching { api.yeniOturum() }.getOrNull()?.also { p.edit().putString("sesOturum", it).apply() }
            if (oturum == null) { konus("Sunucuya ulaşamadım."); return@launch }
            val sb = StringBuilder(); var son: String? = null; var hata: String? = null
            api.sor(oturum, "$metin\n\n(Sesli soruldu: kısa, sade, madde işaretsiz cevap ver.)", ModelAyar("hippi-abonelik", hizli = true)) { o ->
                when (o) { is Olay.Parca -> sb.append(o.metin); is Olay.Bitti -> son = o.metin; is Olay.Hata -> hata = o.mesaj; else -> {} }
            }
            val cevap = son ?: sb.toString().ifBlank { null }
            if (cevap == null) { if (hata?.contains("404") == true) p.edit().remove("sesOturum").apply(); konus("Bir sorun oldu, tekrar dener misin?") }
            else { yaz(cevap.take(200)); konus(cevap) }
        }
    }

    private fun konus(t: String) {
        val temiz = t.replace(Regex("[*#`_>|]"), "").replace(Regex("\\[(.*?)]\\(.*?\\)"), "$1")
        tts?.speak(temiz, TextToSpeech.QUEUE_FLUSH, null, "c") ?: run { mesgul = false; guncelle() }
    }

    private fun kanal() {
        if (Build.VERSION.SDK_INT >= 26) getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel("dinle", "Hey HIPPI", NotificationManager.IMPORTANCE_LOW).apply { setShowBadge(false) })
    }

    private fun bildirim(t: String): Notification {
        val ac = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val dur = PendingIntent.getService(this, 1, Intent(this, Dinleyici::class.java).setAction("dur"), PendingIntent.FLAG_IMMUTABLE)
        return Notification.Builder(this, "dinle").setSmallIcon(R.mipmap.ic_launcher).setContentTitle("HIPPI").setContentText(t)
            .setStyle(Notification.BigTextStyle().bigText(t)).setOngoing(true).setContentIntent(ac)
            .addAction(Notification.Action.Builder(null, "Kapat", dur).build()).build()
    }

    private fun yaz(t: String) = getSystemService(NotificationManager::class.java).notify(1, bildirim(t))

    override fun onDestroy() {
        runCatching { unregisterReceiver(alici) }; uyan.durdur(); tts?.shutdown(); kapsam.cancel()
        getSharedPreferences("hippi", MODE_PRIVATE).edit().putBoolean("uyan", false).apply()
        super.onDestroy()
    }

    override fun onBind(i: Intent?): IBinder? = null
}
