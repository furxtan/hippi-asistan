#!/usr/bin/env bash
PY=/home/hippi/.hermes/installs/4105b9b71c94567c/environments/8c37251debcc45ae89adec1098ab8cf5/venv/bin/python3
V=~/.hermes/cache/piper-voices; mkdir -p $V
$PY -m pip install -q -U av faster-whisper 2>&1 | grep -v notice | tail -2
$PY -c "import av,faster_whisper;print('av',av.__version__,'fw',faster_whisper.__version__)"
for v in tr_TR-fahrettin-medium tr_TR-fettah-medium tr_TR-dfki-medium; do
  $PY -m piper.download_voices $v --data-dir $V >/dev/null 2>&1 && echo "indirildi $v" && break || echo "yok $v"
done
ls $V
VOICE=$(ls $V | grep onnx$ | head -1); VOICE=${VOICE%.onnx}
echo "Merhaba, ben HIPPI. Sesim duyuluyor mu?" | $PY -m piper -m $VOICE --data-dir $V -f /tmp/hippi_ses.wav 2>&1 | tail -1
$PY - <<'EOF'
from faster_whisper import WhisperModel
m = WhisperModel("small", device="cpu", compute_type="int8")
segs, _ = m.transcribe("/tmp/hippi_ses.wav", language="tr")
print("STT:", " ".join(s.text for s in segs))
EOF
echo "SES=$VOICE"
