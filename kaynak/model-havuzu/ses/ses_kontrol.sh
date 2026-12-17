#!/usr/bin/env bash
# Ses bileşenleri: Hermes venv içinde mi, ffmpeg var mı; yoksa kurar; sonra TTS dener.
export PATH=$HOME/.local/bin:$PATH
PY=$(ls ~/.hermes/installs/*/environments/*/venv/bin/python3 2>/dev/null | head -1)
[ -z "$PY" ] && PY=$(ls ~/.hermes/hermes-agent/venv/bin/python3 ~/.hermes/hermes-agent/.venv/bin/python3 2>/dev/null | head -1)
echo "venv: $PY"
for m in faster_whisper piper sherpa_onnx; do $PY -c "import $m" 2>/dev/null && echo "$m var" || echo "$m YOK"; done
sudo -n true 2>/dev/null && echo "sudo şifresiz" || echo "sudo şifre istiyor"
$PY -m pip --version >/dev/null 2>&1 || $PY -m ensurepip --upgrade 2>&1 | tail -1
command -v ffmpeg >/dev/null || (sudo -n apt-get install -y -qq ffmpeg >/dev/null 2>&1 && echo "ffmpeg kuruldu")
for m in faster-whisper piper-tts sherpa-onnx; do
  mod=${m//-/_}; [ $m = piper-tts ] && mod=piper
  $PY -c "import $mod" 2>/dev/null || { (uv pip install --python $PY -q $m 2>/dev/null || $PY -m pip install -q $m) && echo "$m kuruldu"; }
done
cd /tmp && echo "Merhaba, ben HIPPI. Sesim duyuluyor mu?" | $PY -m piper -m tr_TR-fahrettin-medium --data-dir ~/.hermes/piper --download-dir ~/.hermes/piper -f /tmp/hippi_ses.wav 2>&1 | tail -2
ls -la /tmp/hippi_ses.wav 2>&1
$PY - <<'EOF'
try:
    from faster_whisper import WhisperModel
    m = WhisperModel("small", device="cpu", compute_type="int8")
    segs, _ = m.transcribe("/tmp/hippi_ses.wav", language="tr")
    print("STT:", " ".join(s.text for s in segs))
except Exception as e:
    print("STT hata:", e)
EOF
