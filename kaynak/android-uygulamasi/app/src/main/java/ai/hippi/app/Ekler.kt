package ai.hippi.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

/** Sunucunun istek sınırı 10 MB; base64 payı ve metin için toplamı bunun altında tutarız. */
private const val AZAMI_RESIM_KENAR = 1600
private const val AZAMI_PDF_SAYFA = 8
private const val AZAMI_METIN = 200_000
private val METIN_UZANTILARI = setOf("txt", "md", "csv", "json", "xml", "yaml", "yml", "log", "py", "kt", "java", "js", "ts",
    "html", "css", "sh", "ps1", "bat", "ini", "toml", "sql", "c", "cpp", "h", "go", "rs", "srt")

fun dosyaAdi(bag: Context, uri: Uri): String =
    bag.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
        if (c.moveToFirst()) c.getString(0) else null
    } ?: uri.lastPathSegment ?: "dosya"

private fun dataUrl(bmp: Bitmap): String {
    val olcek = minOf(1f, AZAMI_RESIM_KENAR.toFloat() / maxOf(bmp.width, bmp.height))
    val k = if (olcek < 1f) Bitmap.createScaledBitmap(bmp, (bmp.width * olcek).toInt(), (bmp.height * olcek).toInt(), true) else bmp
    val b = ByteArrayOutputStream(); k.compress(Bitmap.CompressFormat.JPEG, 82, b)
    return "data:image/jpeg;base64," + Base64.encodeToString(b.toByteArray(), Base64.NO_WRAP)
}

/** Seçilen dosyayı gönderilebilir eke çevirir; desteklenmeyen türde hata fırlatır. */
suspend fun ekHazirla(bag: Context, uri: Uri): Ek = withContext(Dispatchers.IO) {
    val ad = dosyaAdi(bag, uri)
    val tur = bag.contentResolver.getType(uri) ?: ""
    val uzanti = ad.substringAfterLast('.', "").lowercase()
    when {
        tur.startsWith("image/") -> {
            // Önce boyutu ölç, büyük resmi belleğe tam açmadan küçült
            val s = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            bag.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, s) }
            var oran = 1; while (maxOf(s.outWidth, s.outHeight) / (oran * 2) >= AZAMI_RESIM_KENAR) oran *= 2
            val bmp = bag.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = oran }) }
                ?: throw RuntimeException("$ad açılamadı")
            Ek(ad, resimler = listOf(dataUrl(bmp)))
        }
        tur == "application/pdf" || uzanti == "pdf" -> {
            // PDF'i sunucu kabul etmiyor: ilk sayfaları resme çevirip gönderiyoruz
            val gecici = File.createTempFile("hippi_ek", ".pdf", bag.cacheDir)
            try {
                bag.contentResolver.openInputStream(uri)?.use { g -> gecici.outputStream().use { g.copyTo(it) } }
                PdfRenderer(android.os.ParcelFileDescriptor.open(gecici, android.os.ParcelFileDescriptor.MODE_READ_ONLY)).use { r ->
                    val n = minOf(r.pageCount, AZAMI_PDF_SAYFA)
                    val sayfalar = (0 until n).map { i ->
                        r.openPage(i).use { s ->
                            val o = minOf(2f, AZAMI_RESIM_KENAR.toFloat() / maxOf(s.width, s.height))
                            val bmp = Bitmap.createBitmap((s.width * o).toInt(), (s.height * o).toInt(), Bitmap.Config.ARGB_8888)
                            bmp.eraseColor(Color.WHITE)
                            s.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            dataUrl(bmp)
                        }
                    }
                    val not = if (r.pageCount > n) "\n(PDF ${r.pageCount} sayfa; ilk $n sayfa resim olarak eklendi.)" else ""
                    Ek(ad, resimler = sayfalar, metin = "PDF dosyası, $n sayfa resim olarak ekte.$not")
                }
            } finally { gecici.delete() }
        }
        tur.startsWith("text/") || uzanti in METIN_UZANTILARI || tur in setOf("application/json", "application/xml") -> {
            val metin = bag.contentResolver.openInputStream(uri)?.use { it.readBytes() }?.toString(Charsets.UTF_8) ?: ""
            Ek(ad, metin = if (metin.length > AZAMI_METIN) metin.take(AZAMI_METIN) + "\n…(kısaltıldı)" else metin)
        }
        else -> throw RuntimeException("$ad: bu dosya türü desteklenmiyor (resim, PDF ve metin dosyaları eklenebilir)")
    }
}
