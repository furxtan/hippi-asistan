package ai.hippi.app

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

/**
 * "Hey HIPPI" uyandırma: uygulama açıkken mikrofonu sürekli dinler.
 * "hey hippi ..." duyarsa kalan cümleyi komut olarak verir; yalnız "hey hippi" derse
 * kısa bir bip çalar ve sıradaki cümleyi komut olarak alır.
 */
class Uyandirma(private val ctx: Context, private val komut: (String) -> Unit, private val durum: (String) -> Unit) {
    private var tanima: SpeechRecognizer? = null
    private val ana = Handler(Looper.getMainLooper())
    private var acik = false
    private var komutBekliyor = false
    private val bip by lazy { ToneGenerator(AudioManager.STREAM_NOTIFICATION, 80) }
    private val kelimeler = listOf("hey hippi", "hey hipi", "hey happy", "hey hippy", "hey hipp", "hey hıppı", "hey hippı", "hey hıpı", "hippi", "hıppı", "hippı", "hipi")

    fun baslat() {
        if (acik || !SpeechRecognizer.isRecognitionAvailable(ctx)) { if (!acik) durum("Ses tanıma yok"); return }
        acik = true; dinle()
    }

    fun durdur() { acik = false; ana.removeCallbacksAndMessages(null); tanima?.destroy(); tanima = null; durum("") }

    private fun dinle() {
        if (!acik) return
        tanima?.destroy()
        tanima = SpeechRecognizer.createSpeechRecognizer(ctx).also { r ->
            r.setRecognitionListener(object : RecognitionListener {
                override fun onResults(b: Bundle?) { isle(b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()); yeniden(300) }
                override fun onError(e: Int) { yeniden(if (e == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) 1500 else 400) }
                override fun onReadyForSpeech(p: Bundle?) { if (komutBekliyor) durum("Dinliyorum…") }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(v: Float) {}
                override fun onBufferReceived(b: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onPartialResults(b: Bundle?) {}
                override fun onEvent(t: Int, b: Bundle?) {}
            })
            r.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR")
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false))
        }
    }

    private fun yeniden(ms: Long) { if (acik) ana.postDelayed({ dinle() }, ms) }

    private val kok = Regex("(hey|hay|ey|hei|hi)?\\s*(h[iıeu]p+[iıy]e?|happy|hepi|heppi|ipi|ippi)\\b")

    /** Tanınan adaylardan uyandırma kelimesini ara; test için de kullanılır. */
    fun isle(adaylar: List<String>) {
        val metinler = adaylar.map { it.lowercase(java.util.Locale("tr")).trim() }.filter { it.isNotBlank() }
        if (metinler.isEmpty()) return
        durum("Duydum: “${metinler.first()}”")
        if (komutBekliyor) { komutBekliyor = false; komut(metinler.first()); return }
        for (m in metinler) {
            val e = kok.find(m) ?: continue
            val kalan = m.substring(e.range.last + 1).trim(' ', ',', '.', '!', '?')
            if (kalan.length > 2) komut(kalan) else { komutBekliyor = true; runCatching { bip.startTone(ToneGenerator.TONE_PROP_BEEP, 150) }; durum("Dinliyorum… komutunu söyle") }
            return
        }
    }
}
