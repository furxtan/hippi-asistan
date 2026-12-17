"""Hermes'in kendi ses araçlarıyla uçtan uca test: metin -> ses (piper) -> metin (whisper)."""
import sys, os, inspect
sys.path.insert(0, os.path.expanduser("~/.hermes/hermes-agent"))
from tools import tts_tool_local, transcription_local
print([n for n, _ in inspect.getmembers(tts_tool_local, inspect.isfunction)][:20])
print([n for n, _ in inspect.getmembers(transcription_local, inspect.isfunction)][:20])
