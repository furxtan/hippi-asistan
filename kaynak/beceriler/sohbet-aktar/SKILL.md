---
name: sohbet-aktar
description: Sahibi ChatGPT, Gemini veya Claude.ai sohbetlerini HIPPI'ye taşımak / HIPPI'den devam etmek istediğinde kullan. Dışa aktarma dosyasını HIPPI oturumlarına çevirir.
---
# Sohbet aktarma (ChatGPT / Gemini / Claude.ai → HIPPI)

## Sahibe anlatılacak dışa aktarma adımları (sade, tıklama tıklama)
- **ChatGPT:** chatgpt.com → sol altta adın → Ayarlar → Veri kontrolleri → "Verileri dışa aktar" → Onayla. E-postaya gelen bağlantıdan .zip indir.
- **Gemini:** takeout.google.com → "Tümünün seçimini kaldır" → aşağıda "Etkinliklerim" (My Activity) işaretle → "Tüm etkinlik verileri dahil" → yalnız **Gemini Uygulamaları** seç → biçim **JSON** → Dışa aktar. Gelen .zip'i indir.
- **Claude.ai:** claude.ai → Ayarlar → Gizlilik → "Verileri dışa aktar". E-postadaki .zip'i indir.
- İnen .zip'i Drago'da **İndirilenler** klasöründe bırakması yeterli (Windows yolu WSL'de: /mnt/c/Users/<KULLANICI>/Downloads).

## Çalıştırma
```bash
P=$(ls -t ~/.hermes/installs/*/environments/*/venv/bin/python3 | head -1)
PYTHONPATH=~/.hermes/hermes-agent $P ~/.hermes/skills/hippi/sohbet-aktar/sohbet_aktar.py DOSYA.zip --deneme   # önce listele
PYTHONPATH=~/.hermes/hermes-agent $P ~/.hermes/skills/hippi/sohbet-aktar/sohbet_aktar.py DOSYA.zip [--ara "kelime"] [--son 20]
```
- Önce `--deneme` ile kaç sohbet olduğunu göster; çok fazlaysa sahibine "hepsini mi, yoksa şu konudakileri mi?" diye sor.
- Her sohbet HIPPI oturum listesinde "ChatGPT: başlık" adıyla çıkar; sahibi açıp kaldığı yerden yazar. Kopyası ~/hippi-depo/sohbetler/ altında (AFKAN'da, PC kapalıyken de okunur).
- Claude Code (bu bilgisayardaki Claude oturumları) için: `hermes sessions import --from claude DOSYA.jsonl`.
- Gemini takeout istemleri tek tek tutar; araç 30 dakikadan yakın istemleri tek sohbet sayar (yaklaşık gruplama — sahibine söyle).
- Sohbetlerde kişisel bilgi olabilir: başka profile/aileye aktarma, dışarı gönderme.
