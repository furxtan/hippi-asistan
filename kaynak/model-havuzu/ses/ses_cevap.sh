#!/usr/bin/env bash
# Sesle yazana sesle cevap; "sesli söyle" denirse text_to_speech aracını kullan; "yapamam" deme.
export PATH=$HOME/.local/bin:$PATH
KURAL='- Sesli mesaj, sesli cevap veya "söyle/oku" istenirse text_to_speech aracını kullan ve sesi gönder. Bir araç varken asla "yapamam", "imkanım yok" deme; önce araçları dene.'
for p in "" anne baba kardes abla; do
  if [ -z "$p" ]; then H="hermes"; S=~/.hermes/SOUL.md; else H="hermes -p $p"; S=~/.hermes/profiles/$p/SOUL.md; fi
  $H config set voice.auto_tts true >/dev/null
  $H config set voice.auto_tts_mode voice_only >/dev/null
  grep -q "text_to_speech aracını" "$S" || echo "$KURAL" >> "$S"
done
hermes gateway restart >/dev/null 2>&1; for p in anne baba kardes abla; do hermes -p $p gateway restart >/dev/null 2>&1; done
echo tamam
