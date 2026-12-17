"""~/hippi/keys.env içindeki anahtarlardan LiteLLM havuzu üretir (anahtar değerleri dosyaya yazılmaz, os.environ ile okunur)."""
import pathlib, re
H = pathlib.Path.home() / "hippi"
keys = [l.split("=", 1)[0] for l in (H / "keys.env").read_text().splitlines() if "=" in l and not l.startswith("#")]
L = ["model_list:",
     "  - model_name: hippi-hizli",
     "    litellm_params: {model: ollama_chat/gemma4:12b, api_base: http://127.0.0.1:11434}",
     "  - model_name: hippi-yerel-guclu",
     "    litellm_params: {model: ollama_chat/qwen3.6:35b-a3b, api_base: http://127.0.0.1:11434}"]
def add(name, model, k):
    L.extend([f"  - model_name: {name}", f"    litellm_params: {{model: {model}, api_key: os.environ/{k}}}"])
for k in keys:
    if k.startswith("GEMINI"):
        add("hippi-bulut-hizli", "gemini/gemini-flash-latest", k)
        add("hippi-bulut-guclu", "gemini/gemini-pro-latest", k)
    elif k.startswith("GROQ"):
        add("hippi-bulut-hizli", "groq/openai/gpt-oss-120b", k)
        add("hippi-bulut-guclu", "groq/qwen/qwen3.8-27b", k)
    elif k.startswith("OPENROUTER"):
        add("hippi-bulut-guclu", "openrouter/nvidia/nemotron-3-ultra-550b-a55b:free", k)
L += ["router_settings:",
      "  routing_strategy: simple-shuffle",
      "  num_retries: 2",
      "  allowed_fails: 1",
      "  cooldown_time: 60",
      "  fallbacks: [{hippi-bulut-guclu: [hippi-bulut-hizli, hippi-yerel-guclu]}, {hippi-bulut-hizli: [hippi-hizli]}]",
      "litellm_settings: {telemetry: false, drop_params: true}"]
(H / "litellm.yaml").write_text("\n".join(L) + "\n")
print(sum(1 for l in L if "model_name" in l), "dağıtım")
