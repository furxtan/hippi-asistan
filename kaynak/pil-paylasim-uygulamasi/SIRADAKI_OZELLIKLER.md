# HIPPI Bağlantı — sıradaki özellikler (kullanıcı isteği, 12.12.2026)

Amaç: Tüm cihazlar (S24U, Note 10+, Note 9, Tab S10U, Drago, ROG) birbirini Ev Asistanı ve HIPPI üzerinden yönetebilsin. Telefon bağlanınca yapılacak.

## Telefon/tablet kontrolleri (kontrol paneli gibi)
- Medya: oynat/duraklat, sonraki, önceki, 10 sn ileri/geri sar, ses aç/kıs.
- Zil modu: sessiz, titreşim, sesli.
- Ekran parlaklığı (kaydırıcı).
- El feneri, Wi-Fi, mobil veri, hotspot. Bluetooth da olabilir; ama kapatılırsa pil paylaşımı kopar, bu yüzden uyarı göster.
- Samsung modları ve rutinleri: uyku, kütüphane (Modes and Routines; Samsung'un niyet/kısayol tetikleyicisiyle).
- Ağa bağlanma ve ağ değiştirme.

## Nasıl
- Uygulamaya komut dinleyicisi eklenecek (HMAC'li, mevcut 47800 kanalı ya da HA webhook).
- Bazı ayarlar (Wi-Fi, mobil veri, hotspot) Android 10+ sürümlerinde yalnızca ADB izni (WRITE_SECURE_SETTINGS) ya da Shizuku ile açılır. Bu izin her cihaza bir kez ADB'den verilecek.
- HA'da her cihaz için bir kontrol kartı; HIPPI'ye sesli komut ("Note 10'un sesini kapat").

## Uzaktan erişim
- PC: Sunshine (Drago/ROG) + Moonlight → "HIPPI Uzak" (yeniden markalı).
- Telefon: bilgisayardan scrcpy (kablosuz hata ayıklama + Tailscale).
- Telefondan telefona: RustDesk dışında olgun bir açık kaynak seçenek yok; araştırılacak.
