package ai.hippi.app

import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/**
 * Canlı sesli sohbet: dinler → HIPPI'ye gönderir → yanıtı sesli okur → okuma bitince yeniden dinler.
 * Ekrana dokunmak konuşmayı keser ve hemen dinlemeye geçer.
 */
@Composable
fun CanliSesEkrani(calisiyor: Boolean, sonYanit: String, gonder: (String) -> Unit, sustur: () -> Unit, kapat: () -> Unit) {
    val bag = LocalContext.current
    var durum by remember { mutableStateOf("Hazırlanıyor…") }
    var duyulan by remember { mutableStateOf("") }
    var dinliyor by remember { mutableStateOf(false) }
    var seviye by remember { mutableStateOf(0f) }
    var bekliyor by remember { mutableStateOf(false) }   // gönderdik, yanıt + okuma bitmesini bekliyoruz
    var deneme by remember { mutableStateOf(0) }
    val konusuyor by Konusma.suruyor
    val tanici = remember { SpeechRecognizer.createSpeechRecognizer(bag) }
    fun dinle() {
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR")
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM).putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        runCatching { tanici.startListening(i) }.onFailure { durum = "Mikrofon açılamadı" }
    }
    DisposableEffect(Unit) {
        tanici.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(p: Bundle?) { dinliyor = true; durum = "Dinliyorum…"; duyulan = "" }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(r: Float) { seviye = ((r + 2f) / 12f).coerceIn(0f, 1f) }
            override fun onBufferReceived(b: ByteArray?) {}
            override fun onEndOfSpeech() { dinliyor = false; durum = "Anlıyorum…" }
            override fun onError(e: Int) {
                dinliyor = false
                // Sessizlik / anlaşılamadı: kısa bekleyip yeniden dinle
                if (e == SpeechRecognizer.ERROR_NO_MATCH || e == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) { durum = "Seni duyamadım, tekrar dinliyorum"; deneme++ }
                else if (e == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) durum = "Mikrofon izni gerekli"
                else { durum = "Ses tanıma hatası ($e)"; deneme++ }
            }
            override fun onResults(r: Bundle?) {
                dinliyor = false
                val m = r?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                if (m.isBlank()) { deneme++; return }
                duyulan = m; durum = "HIPPI düşünüyor…"; bekliyor = true; gonder(m)
            }
            override fun onPartialResults(r: Bundle?) { r?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let { duyulan = it } }
            override fun onEvent(t: Int, p: Bundle?) {}
        })
        dinle()
        onDispose { runCatching { tanici.destroy() }; sustur() }
    }
    // Sessizlik/hata sonrası yeniden dinleme
    LaunchedEffect(deneme) { if (deneme > 0 && !bekliyor) { delay(400); dinle() } }
    // Yanıt geldi ve sesli okuma bitti → yeniden dinle
    LaunchedEffect(bekliyor, calisiyor, konusuyor) {
        if (bekliyor && !calisiyor) {
            durum = if (konusuyor) "HIPPI konuşuyor… (kesmek için dokun)" else durum
            if (!konusuyor) { delay(900); if (!Konusma.suruyor.value) { bekliyor = false; dinle() } }
        }
    }
    BackHandler { kapat() }
    val t = rememberInfiniteTransition(label = "c")
    val nabiz by t.animateFloat(0.92f, 1.08f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "n")
    Column(Modifier.fillMaxSize().background(Renk.zemin).systemBarsPadding().clickable {
        if (konusuyor || (bekliyor && !calisiyor)) { sustur(); bekliyor = false; dinle() }
    }, horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth().padding(4.dp)) { IconButton(kapat) { Icon(Icons.Filled.Close, "Kapat", tint = Renk.yazi) } }
        Spacer(Modifier.weight(1f))
        val olcek = when { dinliyor -> 1f + seviye * 0.35f; calisiyor || konusuyor -> nabiz; else -> 1f }
        Box(Modifier.size(150.dp).scale(olcek).clip(CircleShape).background(if (dinliyor) Renk.vurgu else Renk.vurguKoyu.copy(alpha = 0.7f)), contentAlignment = Alignment.Center) {
            Logo(64)
        }
        Spacer(Modifier.height(28.dp))
        Text(durum, color = Renk.soluk, fontSize = 15.sp)
        Spacer(Modifier.height(18.dp))
        Text(duyulan, color = Renk.yazi, fontSize = 18.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 28.dp))
        Spacer(Modifier.weight(1f))
        if (sonYanit.isNotBlank() && (konusuyor || !dinliyor)) Text(sonYanit.take(280), color = Renk.soluk, fontSize = 14.sp, textAlign = TextAlign.Center,
            maxLines = 5, modifier = Modifier.padding(horizontal = 24.dp, vertical = 24.dp))
    }
}
