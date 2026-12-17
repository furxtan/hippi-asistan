# HIPPI'ye yapay zekâ / hesap ekleme (Claude olmadan da çalışır)

## 1) En kolay: HIPPI'ye söyle
"Şu servisi ekle: ad mistral, adres https://api.mistral.ai/v1, anahtar ..." → HIPPI `ai-ekle.sh` ile ekler, dener, sonucu söyler.
Gemini anahtarı için: "Bu Gemini anahtarını ekle: AIza..." → `gemini-ekle.sh`.

## 2) Elle (Drago masaüstü)
- **"Yapay zekâ ekle"** kısayolu → ad, API adresi, anahtar, model sor → dener → çalışırsa ekler.
- **"Gemini anahtarı ekle"** kısayolu → yalnız Gemini.
- **"Ücretsiz AI anahtarı ekle"** → hazır liste (NVIDIA, Z.ai, Cloudflare, Mistral, Cerebras, OpenRouter).

## 3) Hangi adres? (OpenAI uyumlu olan her servis olur)
| Servis | Anahtar sitesi | API adresi |
|---|---|---|
| Google Gemini | aistudio.google.com/apikey ("new project") | gemini-ekle.sh |
| Mistral (ücretsiz plan) | console.mistral.ai | https://api.mistral.ai/v1 |
| Cerebras | cloud.cerebras.ai | https://api.cerebras.ai/v1 |
| Groq | console.groq.com | https://api.groq.com/openai/v1 |
| OpenRouter (:free modeller) | openrouter.ai/keys | https://openrouter.ai/api/v1 |
| NVIDIA | build.nvidia.com | https://integrate.api.nvidia.com/v1 |
| Evren (e-Devlet) | evren.ssyz.org.tr | https://evren-llmapi.ssyz.org.tr/v1 |
| DeepSeek (ücretli) | platform.deepseek.com | https://api.deepseek.com/v1 |
| Kimi (ücretli) | platform.moonshot.ai | https://api.moonshot.ai/v1 |
| Evdeki başka bilgisayar / IP | — | http://IP:11434/v1 (Ollama) |

## 4) Hesap açarken kurallar
- Şifreyi ve doğrulama kodunu sen girersin; anahtarı sonra yapıştırırsın.
- Abonelik girişini (Gemini Plus, ChatGPT Plus) aracı programa bağlama → hesap kapanabilir. Anahtar (API key) güvenli.
- Kaldırmak: HIPPI'ye "hippi-AD modelini kaldır" de (yedek: ~/hippi/litellm.yaml.yedek-ai-*).
