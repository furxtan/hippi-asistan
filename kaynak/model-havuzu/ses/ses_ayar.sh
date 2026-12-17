#!/usr/bin/env bash
export PATH=$HOME/.local/bin:$PATH
for p in "" anne baba kardes abla; do
  if [ -z "$p" ]; then H="hermes"; else H="hermes -p $p"; fi
  $H config set tts.piper.voice tr_TR-dfki-medium >/dev/null
  $H config set stt.local.language tr >/dev/null 2>&1
done
P=/home/hippi/.hermes/installs/4105b9b71c94567c/environments/8c37251debcc45ae89adec1098ab8cf5/venv/bin/python3
for p in anne baba kardes abla; do mkdir -p ~/.hermes/profiles/$p/cache; ln -sfn ~/.hermes/cache/piper-voices ~/.hermes/profiles/$p/cache/piper-voices; done
hermes gateway restart >/dev/null 2>&1; for p in anne baba kardes abla; do hermes -p $p gateway restart >/dev/null 2>&1; done
echo tamam
