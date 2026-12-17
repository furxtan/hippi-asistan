#!/usr/bin/env bash
# Doğal Türkçe erkek ses (Edge TTS: tr-TR-AhmetNeural, ücretsiz) + ortak proje klasörü kuralı
export PATH=$HOME/.local/bin:$PATH
P=/home/hippi/.hermes/installs/4105b9b71c94567c/environments/8c37251debcc45ae89adec1098ab8cf5/venv/bin/python3
$P -c "import edge_tts" 2>/dev/null || $P -m pip install -q edge-tts 2>&1 | grep -v notice
KURAL='- Projeler, belgeler ve kalıcı dosyalar ~/hippi-depo içine kaydedilir (projeler/, belgeler/, ortak/). Bu klasör AFKAN diskindedir; bilgisayar, AMPA ve telefonlar aynı yeri görür.'
for p in "" anne baba kardes abla; do
  if [ -z "$p" ]; then H="hermes"; S=~/.hermes/SOUL.md; else H="hermes -p $p"; S=~/.hermes/profiles/$p/SOUL.md; fi
  $H config set tts.provider edge >/dev/null
  $H config set tts.edge.voice tr-TR-AhmetNeural >/dev/null
  $H config set tts.edge.rate "+8%" >/dev/null 2>&1
  grep -q "hippi-depo" "$S" || echo "$KURAL" >> "$S"
done
cd /tmp && $P -m edge_tts --voice tr-TR-AhmetNeural --rate=+8% --text "Merhaba, ben HIPPI. Artık daha doğal konuşuyorum." --write-media /tmp/ses_ahmet.mp3 && ls -la /tmp/ses_ahmet.mp3
cp /tmp/ses_ahmet.mp3 "/mnt/h/22.11.26 hippi aşamaları/ses_ornegi_ahmet.mp3"
for s in hermes-gateway hermes-gateway-anne hermes-gateway-baba hermes-gateway-kardes hermes-gateway-abla; do systemctl --user restart $s; done
echo tamam
