<p align="center"><img src="gorseller/hippi-logo.png" width="140" alt="HIPPI logosu"></p>

# HIPPI — Çok cihazlı, Türkçe kişisel yapay zekâ asistanı

> **Geliştirici: furxtan · Powered by furxtan**

**English summary:** HIPPI is a personal, Turkish-language AI assistant that runs across several of my own devices (a desktop PC, a laptop, two Raspberry Pi boards and Android phones). It is built on the open-source **Hermes Agent** framework with a **LiteLLM** model router in front of local models (Ollama) and free cloud models. I added a Turkish UI and my own brand layer, an Android client app, a Windows desktop app, device-to-device sync, a Raspberry Pi "cloud agent" that answers when the main PC is off and wakes it with Wake-on-LAN, a game-mode power manager, a self-test and independent exam loop, and tools that classify my saved Instagram/WhatsApp posts. Every risky action (payments, passwords, messages to other people) requires human approval. This repository is a **sanitized showcase**: secrets, addresses and personal data were removed.

---

## HIPPI nedir?

HIPPI, kendi bilgisayarlarımda ve telefonlarımda çalışan, Türkçe konuşan kişisel yapay zekâ asistanımdır. Araştırma yapar, belge ve form doldurur, Adobe/GIMP gibi programlarda iş yapar, telefonu ADB ile kullanır, Telegram'dan mesaj alıp cevap verir ve uzun işleri kaldığı yerden sürdürür.

- **Temel:** açık kaynak [Hermes Agent](https://github.com/NousResearch/hermes-agent) (WSL2 + Ubuntu üzerinde), üstüne HIPPI marka ve Türkçe arayüz katmanı.
- **Beyin (modeller):** LiteLLM yönlendiricisi. Sıra: abonelik hesap havuzu → ücretsiz bulut modelleri (NVIDIA NIM, GLM, Kimi, Gemini anahtarları) → yerel modeller (Ollama: qwen3.6 yönetici, gemma4 hızlı işçi). Biri düşerse otomatik sıradakine geçer.
- **Altın kural:** güçlü model yönetir, ucuz/hızlı model alt ajan olarak çalışır.
- **Güvenlik kuralı:** ödeme, şifre girme, başkasına mesaj gönderme ve hesap açma her zaman kullanıcı onayıyla; HIPPI taslağı hazırlar, son adımı kullanıcı atar.

## Mimari

```mermaid
flowchart LR
  subgraph Istemciler["İstemciler"]
    A1["Android uygulaması<br/>(Kotlin, Compose)"]
    A2["Windows masaüstü uygulaması"]
    A3["Web arayüzü (PWA)"]
    A4["Telegram botu"]
  end

  subgraph Drago["Ana PC (Windows + WSL2)"]
    H["Hermes Agent<br/>+ HIPPI marka/Türkçe katmanı"]
    L["LiteLLM yönlendirici"]
    O["Ollama yerel modeller"]
    P["Güç / oyun modu yöneticisi"]
  end

  subgraph ROG["Dizüstü (ROG)"]
    H2["İkinci HIPPI<br/>(aynı ayarlar, eşitlenir)"]
  end

  subgraph Pi["Raspberry Pi kartları"]
    B["Bulut ajanı<br/>(PC kapalıyken cevap + WOL)"]
    D["Ortak depo<br/>(devir, sohbet yedeği, sürümler)"]
  end

  C["Ücretsiz bulut modelleri<br/>(NVIDIA NIM, GLM, Kimi, Gemini)"]

  A1 & A2 & A3 -->|"Tailscale (özel ağ)"| H
  A4 --> H
  A4 -.->|"PC kapalıysa"| B
  H --> L
  L --> O
  L --> C
  H <-->|"eşitleme betikleri"| H2
  H --> D
  H2 --> D
  B -->|"Wake-on-LAN"| Drago
```

## Özellikler (kanıtlı olanlar)

| Alan | Ne yapıldı | Klasör |
|---|---|---|
| Türkçe arayüz ve marka | Hermes arayüzünde kalan 1.217 İngilizce metin ve dinamik metinler yerel modelle Türkçeye çevrildi; HIPPI teması, logosu, giriş ekranı stili, "Powered by furxtan" imzası; Hermes güncellemesinden sonra tek komutla yeniden uygulanır | `kaynak/marka-ve-arayuz/` |
| Android uygulaması (2.7.0) | Model seçici, sesli sohbet ("Hey HIPPI" uyandırma), dosya/resim/PDF ekleme, "Paylaş → HIPPI", projeler, zamanlanmış görevler, beceriler, kullanım (token) ekranı, HTML/SVG önizleme, arka plan bildirimi, bilgisayarları açma/kapama kartı | `kaynak/android-uygulamasi/` |
| Pil paylaşım uygulaması | Telefon ve tabletler kendi pillerini ve bağlı Bluetooth cihazlarının pilini yerel ağ üzerinden HMAC parolalı TCP ile paylaşır; ana ekran widget'ı | `kaynak/pil-paylasim-uygulamasi/` |
| Model havuzu | Abonelik/ücretsiz/yerel modelleri tek adreste toplayan LiteLLM yapılandırma üreticisi, hesap havuzu (limit yakalama, yenilenme saati, sıradaki hesaba geçme), yeni yapay zekâ servisini tek komutla ekleme ve test etme | `kaynak/model-havuzu/`, `kaynak/windows-betikleri/ai-ekle.sh` |
| Çok cihaz | Ana PC → dizüstü ayar/beceri eşitlemesi (10 dk), iki HIPPI'nin birbirine iş vermesi, dizüstünde bir kez çalışan görev kanalı, sürüm yedekleme | `kaynak/windows-betikleri/` |
| Raspberry Pi bulut ajanı | Ana PC kapalıyken Telegram mesajını sınıflandırır: basit işi ücretsiz modelle cevaplar, ağır işi yapılacaklar listesine yazıp PC'yi Wake-on-LAN ile açar ya da açık olan dizüstüne verir | `kaynak/raspberry-pi-ajan/` |
| Elektrik kesintisi sonrası devam | PC açılınca yarım kalan işi bulup sürdüren başlatıcı | `kaynak/windows-betikleri/devam_et.py`, `hippi-acilis.sh` |
| Oyun modu / performans | Oyun açıkken HIPPI'nin ağır işlerini erteler, iş sırasında tam güç kullanır; PC'nin prizden çektiği gücü tahmin edip JSON olarak sunar | `kaynak/windows-betikleri/hippi_performans.py`, `drago_guc.py`, `oyun-modu.sh` |
| Tarayıcı ve hesap girişi | Kalıcı profilli ayrı Chrome; HIPPI sayfayı açar, şifreyi kullanıcı kendisi girer | `kaynak/windows-betikleri/hesap-ac.sh`, `hippi-tarayici.mjs` |
| Telefon kontrolü | ADB ile ekran görüntüsü, dokunma, yazma, uygulama açma | `kaynak/model-havuzu/phone.py` |
| Ses | Türkçe konuşma → yazı (Whisper) ve yazı → konuşma, Telegram'da sesli cevap | `kaynak/model-havuzu/ses/` |
| Instagram / WhatsApp | 2.589 kaydedilmiş Instagram gönderisi 15 kategoriye ayrıldı, özetlendi; WhatsApp'ta kaydedilen bağlantılar raporlandı | `kaynak/windows-betikleri/ig-siniflandir.sh`, `ig-rapor.py` |
| Testler | Tüm özellikleri tek betikle sınayan sağlık testi; HIPPI'nin kendini notlamasını engelleyen, yapay zekâsız ölçüm betikleriyle bağımsız sınav döngüsü | `kaynak/testler/` |
| Beceriler | Sohbet geçmişini HIPPI'ye aktarma becerisi | `kaynak/beceriler/` |

**Doğrulanmış örnek sonuçlar (geliştirme günlüğünden):** sahte bir yerel test sitesinde tek cümlelik istekle giriş → form doldurma → başvuru → çıkış (56 sn, sunucu kaydıyla doğrulandı); sözleşme ve Excel formunu profil bilgileriyle doğru doldurma; Photoshop'ta katmanlı Instagram görseli; bağımsız sınavda 22 turun 20'si geçti (başarısız turların ikisi ölçüm betiği hatası çıktı ve düzeltildi).

**Dürüst sınırlar:** bazı özellikler yalnız emülatörde veya tek cihazda test edildi; "Hey HIPPI" kelime testi ve bazı Android ekranları gerçek telefonda tam denenmedi. Premiere Pro otomasyonu yok (yerine Kdenlive/melt kullanılıyor).

## Zaman çizelgesi

| Tarih (2026) | Aşama |
|---|---|
| 7 Ekim – 6 Kasım | İlk HIPPI: kendi Python arka ucu (onay/risk motoru, devre kesici, gizlilik sınıfları). ~1.092 commit, kayıtlı test koşuları. Kod özel depoda. |
| 22 Kasım | Yeni aşama: hazır ve güncel tutulan Hermes Agent tabanına geçiş kararı. |
| 2 – 5 Aralık | WSL2 + Ollama + Hermes kurulumu, HIPPI markası, Türkçe arayüz, LiteLLM model havuzu, aile profilleri, Telegram, ses, telefon ajanı. |
| 11 – 14 Aralık | Android yerel uygulama 2.2 → 2.6 (model seçici, sesli sohbet, projeler, görevler), bağımsız sınav döngüsü, Adobe testleri. |
| 16 – 17 Aralık | Dizüstüne tam kurulum ve eşitleme, Android 2.7.0, Raspberry Pi bulut ajanı, sürüm yedekleme, Instagram/WhatsApp sınıflandırma, ücretsiz Adobe karşılıklarının (GIMP, Inkscape, Scribus, Kdenlive) testi. |

## Klasör yapısı

```
hippi/
├─ README.md
├─ gorseller/                 logo
└─ kaynak/
   ├─ android-uygulamasi/     Kotlin/Compose Android istemcisi (derleme çıktısı ve imza anahtarı yok)
   ├─ pil-paylasim-uygulamasi/ Android pil paylaşım uygulaması + widget
   ├─ marka-ve-arayuz/        tema, Türkçe çeviri araçları, simgeler, logo çalışmaları
   ├─ model-havuzu/           LiteLLM/hesap havuzu, telefon ajanı, ses betikleri
   ├─ raspberry-pi-ajan/      PC kapalıyken çalışan bulut ajanı ve uyandırma
   ├─ windows-betikleri/      eşitleme, açılış, performans, tarayıcı, görev kanalı
   ├─ testler/                sağlık testleri
   └─ beceriler/              HIPPI becerileri
```

## Gizlilik notu

Bu klasör yayın için temizlenmiş bir kopyadır. API anahtarları, `.env` dosyaları, imza anahtarları, APK'lar, Tailscale adresleri, yerel IP ve MAC adresleri, kullanıcı adları, aile üyelerinin adları ve şifre/giriş betikleri çıkarıldı. Kodda `<TAILSCALE_ADRESI>`, `<YEREL_IP>`, `<MAC>`, `<KULLANICI>` gibi yer tutucular kendi değerlerinizle değiştirilmelidir. Anahtarlar kodda yazılı değildir; betikler onları ortam değişkenlerinden veya yerel, yayınlanmayan dosyalardan okur.

## Teşekkür ve lisanslar

HIPPI şu açık kaynak projelerin üzerine kuruludur: Hermes Agent, LiteLLM, Ollama, Whisper, Piper. Bu projelerin lisansları kendilerine aittir. Bu depodaki HIPPI'ye özgü betikler ve uygulamalar için lisans dosyası yayından önce eklenecektir.

---

**Geliştirici: furxtan · Powered by furxtan**
