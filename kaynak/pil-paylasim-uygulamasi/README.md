# HIPPI Bağlantı (yalnız pil paylaşımı)

- Cihazlar (telefon, tablet) kendi pilini ve bağlı Bluetooth cihazlarının pilini LAN/Tailscale üzerinden (TCP 47800, HMAC parola) paylaşır.
- Gösterim: kalıcı bildirim ("Piller") + ana ekran widget'ı "HIPPI Piller".
- Düşük güç: zamanlayıcı yok; yalnız pil/şarj değişince, BT bağlan/kop/pil olayında ve 30 dk'da bir yedek yayın.
- HA: Wi-Fi'deyken değişimde yerel webhook `hippi_piller_ev`e POST (token yok) → sensor.hippi_piller.
- Sınır: Galaxy Watch/Ring/Buds kutusu/S Pen pilleri Samsung'a özel; genel Android API'siyle okunamaz. Samsung "Piller" widget'ına üçüncü taraf uygulama ekleme yapamaz.

Derleme: `gradlew :app:assembleDebug` (ASCII yol gerekir: `subst X: <proje>`).
