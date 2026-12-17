#!/usr/bin/env bash
export PATH=$HOME/.local/bin:$PATH
hermes tools --help 2>&1 | head -12
hermes tools list 2>&1 | grep -iE "speech|tts|telegram" | head
cd ~/.hermes/hermes-agent && grep -n "def check_tts\|def _check\|check_fn" tools/tts_tool.py | head
