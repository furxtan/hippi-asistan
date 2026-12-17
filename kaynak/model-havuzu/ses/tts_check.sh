#!/usr/bin/env bash
cd ~/.hermes/hermes-agent
P=/home/hippi/.hermes/installs/4105b9b71c94567c/environments/8c37251debcc45ae89adec1098ab8cf5/venv/bin/python3
$P - <<'EOF'
import sys; sys.path.insert(0, ".")
from tools import tts_tool as t
print("check:", t.check_tts_requirements())
import inspect; print(inspect.getsource(t.check_tts_requirements)[:1500])
EOF
