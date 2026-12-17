#!/usr/bin/env bash
PY=/home/hippi/.hermes/installs/4105b9b71c94567c/environments/8c37251debcc45ae89adec1098ab8cf5/venv/bin/python3
cd ~/.hermes/hermes-agent
grep -n "voice\|data_dir\|download" tools/tts_tool_local.py | grep -i piper | head -8
D=$(grep -o '"[^"]*piper[^"]*voices[^"]*"' tools/tts_tool_local.py | head -1)
echo "ses klasörü ipucu: $D"
mkdir -p ~/.hermes/piper-voices
$PY -m piper.download_voices tr_TR-fahrettin-medium --data-dir ~/.hermes/piper-voices 2>&1 | tail -1
ls ~/.hermes/piper-voices
echo "Merhaba, ben HIPPI. Sesim duyuluyor mu?" | $PY -m piper -m tr_TR-fahrettin-medium --data-dir ~/.hermes/piper-voices -f /tmp/hippi_ses.wav 2>&1 | tail -1
ls -la /tmp/hippi_ses.wav
$PY - <<'EOF'
import sys; sys.path.insert(0, ".")
from tools import transcription_local as t
import inspect
fs = [n for n, f in inspect.getmembers(t, inspect.isfunction) if f.__module__ == t.__name__]
print("fonksiyonlar:", fs)
try:
    from faster_whisper import WhisperModel
    m = WhisperModel("small", device="cpu", compute_type="int8")
    segs, _ = m.transcribe("/tmp/hippi_ses.wav", language="tr")
    print("STT:", " ".join(s.text for s in segs))
except Exception as e:
    import traceback; traceback.print_exc(limit=3)
EOF
