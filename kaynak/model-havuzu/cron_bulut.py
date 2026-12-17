import json, pathlib
f = pathlib.Path.home() / ".hermes/cron/jobs.json"
d = json.loads(f.read_text())
jobs = d["jobs"] if isinstance(d, dict) and "jobs" in d else d
EK = (" Ayrıca bulut ücretsiz modelleri kontrol et: Gemini, Groq ve OpenRouter'ın güncel ücretsiz model "
      "listelerine bak; ~/hippi/litellm_gen.py içindeki model adları (gemini-flash-latest, gemini-pro-latest, "
      "groq openai/gpt-oss-120b, qwen/qwen3.8-27b, openrouter nemotron :free) kaldırıldıysa veya daha iyisi çıktıysa "
      "öner; `bash /mnt/h/22.11.26\\ hippi\\ aşamaları/hippi-pool/litellm_test.sh` ile test et. Anahtar değerlerini asla yazma.")
for j in jobs:
    if "model" in json.dumps(j, ensure_ascii=False).lower() and "takib" in json.dumps(j, ensure_ascii=False).lower():
        if "Bulut ücretsiz" not in j["prompt"] and "bulut ücretsiz" not in j["prompt"]:
            j["prompt"] += EK
        print("güncellendi:", j.get("name"))
f.write_text(json.dumps(d, ensure_ascii=False, indent=2))
