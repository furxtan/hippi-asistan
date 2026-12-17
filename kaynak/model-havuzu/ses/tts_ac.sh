#!/usr/bin/env bash
export PATH=$HOME/.local/bin:$PATH
hermes tools enable --help 2>&1 | grep -iE "platform|usage" | head -4
for p in "" anne baba kardes abla; do
  if [ -z "$p" ]; then H="hermes"; else H="hermes -p $p"; fi
  for pl in cli telegram; do $H tools enable stt tts --platform $pl >/dev/null 2>&1 || $H tools enable stt tts >/dev/null 2>&1; done
done
hermes tools list --platform telegram 2>&1 | grep -iE "speech" || hermes tools list 2>&1 | grep -iE "speech"
hermes gateway restart >/dev/null 2>&1; for p in anne baba kardes abla; do hermes -p $p gateway restart >/dev/null 2>&1; done
echo tamam
