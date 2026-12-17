#!/usr/bin/env python3
"""HIPPI Bulut Ajanı (AMPA). Drago KAPALIYKEN Telegram'daki sahibinin mesajlarını karşılar.

- Basit iş (soru, araştırma, web taraması, yazı, hesap): ücretsiz Gemini (Google arama destekli) ile
  AMPA'dan cevaplar -> Drago açılmaz, elektrik harcanmaz.
- Ağır iş (Drago'daki dosya/program, yerel model, telefon, tarayıcı oturumu, Alibaba, uzun iş):
  "Drago gerekiyor" der, işi ~/hippi-depo/ortak/yapilacaklar.md'ye yazar, Drago'ya Wake-on-LAN gönderir.
  Drago açılınca devam_et.py HIPPI'ye bu işleri yaptırır.
- Her konuşma ~/hippi-depo/ortak/ampa_sohbet.md'ye yazılır (Drago açılınca HIPPI de görür).
Drago açıkken HİÇBİR ŞEY yapmaz (Telegram'ı HIPPI dinler).
Anahtarlar: ~/.hippi-bulut/anahtarlar.env (adında GEMINI geçen satırlar). Dosya yoksa yalnız uyandırır.
"""
import json, os, socket, subprocess, sys, time, urllib.request, urllib.parse, random

EV = os.path.expanduser("~")
DURUM = os.path.join(EV, ".hippi-bulut", "durum.json")
ANAHTAR = os.path.join(EV, ".hippi-bulut", "anahtarlar.env")
DEPO = os.path.join(EV, "hippi-depo", "ortak")
TG = "/var/lib/hippi-hub/guardian/telegram.json"
DRAGO_IP, DRAGO_MAC = "<YEREL_IP>", "<MAC>"
MODEL = "gemini-flash-latest"

def log(m):
    print(time.strftime("%F %T"), m, flush=True)

def drago_acik():
    return subprocess.run(["arping", "-c2", "-w3", DRAGO_IP], capture_output=True).returncode == 0

def wol():
    p = b"\xff" * 6 + bytes.fromhex(DRAGO_MAC.replace(":", "")) * 16
    s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM); s.setsockopt(socket.SOL_SOCKET, socket.SO_BROADCAST, 1)
    for a in ("<YEREL_IP>", "255.255.255.255"): s.sendto(p, (a, 9))

def tg_bilgi():
    d = json.load(open(TG)); return (d.get("bot_token") or d.get("token")), str(d.get("chat_id") or d.get("chat"))

def tg(tok, yontem, **v):
    u = f"https://api.telegram.org/bot{tok}/{yontem}"
    r = urllib.request.urlopen(u, data=urllib.parse.urlencode(v).encode(), timeout=40)
    return json.load(r)

def anahtarlar():
    try:
        return [l.split("=", 1)[1].strip().strip('"') for l in open(ANAHTAR, encoding="utf-8")
                if "=" in l and "GEMINI" in l.split("=", 1)[0].upper() and l.split("=", 1)[1].strip()]
    except FileNotFoundError:
        return []

def gemini(istem, arama=False, sistem=""):
    ks = anahtarlar(); random.shuffle(ks)
    govde = {"contents": [{"role": "user", "parts": [{"text": istem}]}]}
    if sistem: govde["systemInstruction"] = {"parts": [{"text": sistem}]}
    if arama: govde["tools"] = [{"google_search": {}}]
    for k in ks:
        try:
            q = urllib.request.Request(
                f"https://generativelanguage.googleapis.com/v1beta/models/{MODEL}:generateContent",
                data=json.dumps(govde).encode(), headers={"Content-Type": "application/json", "x-goog-api-key": k})
            j = json.load(urllib.request.urlopen(q, timeout=120))
            return "".join(p.get("text", "") for p in j["candidates"][0]["content"]["parts"]).strip()
        except Exception as e:
            log(f"gemini anahtar hatası: {str(e)[:80]}")
    return None

def _anahtar(ad):
    try:
        return [l.split("=", 1)[1].strip().strip('"') for l in open(ANAHTAR, encoding="utf-8")
                if l.startswith(ad) and "=" in l and l.split("=", 1)[1].strip()]
    except FileNotFoundError:
        return []

def groq(istem, arama=False, sistem=""):
    for k in _anahtar("GROQ_KEY"):
        g = {"model": "openai/gpt-oss-120b", "temperature": 0.2,
             "messages": ([{"role": "system", "content": sistem}] if sistem else []) + [{"role": "user", "content": istem}]}
        if arama: g["tools"] = [{"type": "browser_search"}]
        try:
            q = urllib.request.Request("https://api.groq.com/openai/v1/chat/completions", data=json.dumps(g).encode(),
                                       headers={"Content-Type": "application/json", "Authorization": "Bearer " + k,
                                                "User-Agent": "HIPPI-ev-asistani/1.0"})
            t = json.load(urllib.request.urlopen(q, timeout=120))["choices"][0]["message"]["content"] or ""
            import re as r_
            return r_.sub(r"【[^】]*】", "", t).strip() or None
        except Exception as e:
            log(f"groq hatası: {str(e)[:80]}")
    return None

def bulut(istem, arama=False, sistem=""):
    """Ücretsiz bulut: önce Groq (hızlı, web aramalı), sonra Gemini (Google aramalı)."""
    return groq(istem, arama, sistem) or gemini(istem, arama, sistem)

SINIF = """Sen HIPPI'nin iş dağıtıcısısın. Sahibin Telegram mesajını sınıflandır. Ana bilgisayar (Drago) KAPALI.
"basit": soru-cevap, internette araştırma/web taraması, fiyat/haber bakma, metin yazma/çeviri/özet, hesap, öneri, sohbet.
"agir": Drago'daki dosya/program gerekir (Photoshop, OBS, Blender, AutoCAD, video kurgu, kod derleme), yerel yapay zekâ modeli,
telefonu (ADB) kontrol, giriş yapılmış tarayıcı (Alibaba, sahibinden, e-posta), Home Assistant/ev cihazı kontrolü, saatler süren iş,
büyük dosya işleme, ya da sahibi açıkça "Drago'yu aç" diyorsa.
Emin değilsen ve iş internetten yapılabiliyorsa "basit" de.
YALNIZ JSON: {"tur":"basit"|"agir","neden":"<kısa Türkçe>"}"""

KURAL = ("Sen HIPPI'sin, sahibinin Türkçe kişisel asistanı. Şu an ana bilgisayar kapalı, AMPA'dan bulutta çalışıyorsun. "
         "Kısa, net, Türkçe cevap ver. Uydurma; emin değilsen söyle, kaynak linki ver. Ödeme yapma, kimseye mesaj atma, şifre isteme.")

def rog_hazir():
    """ROG açık ve HIPPI'si çalışıyorsa (kalp atışı < 3 dk) işi Drago yerine ROG alır."""
    try:
        d = json.load(open("/var/lib/hippi-hub/cihazlar.json"))["cihazlar"].get("ROG", {})
        if d.get("durum", "kapalı") == "kapalı": return False
        return time.time() - os.path.getmtime(os.path.expanduser("~/hippi-depo/ortak/rog_canli.txt")) < 180
    except Exception: return False

def devret(tok, cid, satir):
    """Ağır işi ROG'a (açıksa) ya da Drago'ya (WOL) verir."""
    if rog_hazir():
        ekle("yapilacaklar.md", satir.replace("Telegram'dan", "Telegram'dan, ROG"))
        tg(tok, "sendMessage", chat_id=cid, text="💻 ROG açık; işi ROG'daki HIPPI'ye verdim (Drago kapalı kalıyor).")
        return "ROG"
    ekle("yapilacaklar.md", satir); wol(); return "Drago"

def ekle(dosya, metin):
    os.makedirs(DEPO, exist_ok=True)
    with open(os.path.join(DEPO, dosya), "a", encoding="utf-8") as f: f.write(metin)

YEREL = "http://127.0.0.1:11434/api/chat"
YEREL_MODEL = "qwen3:0.6b"  # 1.7b, 2 GB Pi'yi kilitledi (16.12 13:58)

def yerel(istem, sistem="", json_mod=False, sure=280):
    """AMPA'daki yerel Qwen (Ollama). İnternetsiz, ücretsiz; yavaş (~3 kelime/sn)."""
    g = {"model": YEREL_MODEL, "stream": False, "think": False,
         "messages": ([{"role": "system", "content": sistem}] if sistem else []) + [{"role": "user", "content": istem}],
         "options": {"num_ctx": 2048, "temperature": 0.2}}
    if json_mod: g["format"] = "json"
    try:
        q = urllib.request.Request(YEREL, data=json.dumps(g).encode(), headers={"Content-Type": "application/json"})
        return json.load(urllib.request.urlopen(q, timeout=sure))["message"]["content"].strip()
    except Exception as e:
        log(f"yerel model hatası: {e}"); return None

def _getir(url, sure=25):
    q = urllib.request.Request(url, headers={"User-Agent": "HIPPI-ev-asistani/1.0"})
    return urllib.request.urlopen(q, timeout=sure).read().decode("utf-8", "ignore")

def ara(sorgu, metin=""):
    """Anahtarsız açık kaynaklar (bot engeli aşılmaz): wttr.in hava, TCMB kur, Vikipedi.
    Dönüş: [(başlık, içerik, link)]"""
    import re, xml.etree.ElementTree as ET
    k = (sorgu + " " + metin).lower(); out = []
    try:
        if "hava" in k or "yağmur" in k or "sıcaklık" in k:
            sehir = next((w for w in re.findall(r"\b([A-ZÇĞİÖŞÜ][a-zçğıöşü]+)", metin) if w.lower() not in ("bugün", "yarın", "hava")), "Istanbul")
            sehir = re.sub(r"(da|de|ta|te)$", "", sehir) if len(sehir) > 5 else sehir
            j = json.loads(_getir(f"https://wttr.in/{urllib.parse.quote(sehir)}?format=j1&lang=tr"))
            c = j["current_condition"][0]; g = j["weather"][:2]
            out.append((f"{sehir} hava (wttr.in)", f"Şu an {c['temp_C']}°C, hissedilen {c['FeelsLikeC']}°C, "
                        f"{(c.get('lang_tr') or c['weatherDesc'])[0]['value']}, nem %{c['humidity']}, rüzgâr {c['windspeedKmph']} km/s. "
                        + " ".join(f"{d['date']}: en düşük {d['mintempC']}°C en yüksek {d['maxtempC']}°C." for d in g),
                        f"https://wttr.in/{sehir}"))
        if any(w in k for w in ("kur", "euro", "avro", "dolar", "usd", "eur", "sterlin", "döviz")):
            x = ET.fromstring(_getir("https://www.tcmb.gov.tr/kurlar/today.xml"))
            for kod in ("USD", "EUR", "GBP"):
                c = x.find(f"Currency[@Kod='{kod}']")
                if c is not None:
                    out.append((f"TCMB {kod}/TRY ({x.get('Tarih')})", f"Alış {c.findtext('ForexBuying')}, Satış {c.findtext('ForexSelling')}",
                                "https://www.tcmb.gov.tr/kurlar/today.xml"))
        if not out:
            j = json.loads(_getir("https://tr.wikipedia.org/w/api.php?" + urllib.parse.urlencode(
                {"action": "query", "list": "search", "srsearch": sorgu, "format": "json", "srlimit": 3})))
            for r in j["query"]["search"]:
                t = r["title"]
                ozet = json.loads(_getir("https://tr.wikipedia.org/api/rest_v1/page/summary/" + urllib.parse.quote(t.replace(" ", "_"))))
                out.append((t, ozet.get("extract", "")[:700], ozet.get("content_urls", {}).get("desktop", {}).get("page", "")))
    except Exception as e:
        log(f"arama hatası: {e}")
    return out

import re as _re, ast as _ast, operator as _op

AGIR = ("excel", "xlsx", "word", "dosya", "klasör", "masaüstü", "kaydet", "photoshop", "obs", "blender", "autocad", "video",
        "kod ", "derle", "alibaba", "sahibinden", "e-posta", "eposta", "mail", "gmail", "telefon", "whatsapp", "instagram",
        "ışık", "lamba", "tv", "televizyon", "klima", "home assistant", "ev ", "kamera", "yayın", "drago",
        "furxtan", "sipariş", "satıcı", "mesaj at", "mesaj gönder", "yükle", "indir", "program kur", "program")
WEB = ("hava", "yağmur", "sıcaklık", "kur", "euro", "avro", "dolar", "sterlin", "döviz", "fiyat", "kaç para", "haber",
       "bugün", "güncel", "son dakika", "araştır", "internette", "internetten", "bak bakalım", "kimdir", "nedir", "nerede",
       "kaç metre", "nüfus", "başkent", "maç", "skor")

def kural_sinif(metin):
    k = " " + metin.lower() + " "
    if any(w in k for w in AGIR): return {"tur": "agir", "neden": "Drago'daki program/dosya/hesap gerekiyor"}
    if _re.search(r"\d", k) and any(w in k for w in ("kaç", "hesapla", "topla", "çarp", "böl", "yüzde", "%", "+", "*", "x ", "/")) \
            and not any(w in k for w in ("kur", "euro", "dolar", "fiyat", "metre", "nüfus")):
        return {"tur": "hesap", "neden": "hesap"}
    if any(w in k for w in WEB): return {"tur": "web", "neden": "güncel bilgi", "arama": metin}
    return {"tur": "basit", "neden": "sohbet/yazı"}

_IZIN = {_ast.Add: _op.add, _ast.Sub: _op.sub, _ast.Mult: _op.mul, _ast.Div: _op.truediv, _ast.Pow: _op.pow,
         _ast.Mod: _op.mod, _ast.FloorDiv: _op.floordiv, _ast.USub: _op.neg, _ast.UAdd: _op.pos}

def _hesapla(ifade):
    def d(n):
        if isinstance(n, _ast.Expression): return d(n.body)
        if isinstance(n, _ast.Constant) and isinstance(n.value, (int, float)): return n.value
        if isinstance(n, _ast.BinOp) and type(n.op) in _IZIN:
            if isinstance(n.op, _ast.Pow) and abs(d(n.right)) > 100: raise ValueError("üs çok büyük")
            return _IZIN[type(n.op)](d(n.left), d(n.right))
        if isinstance(n, _ast.UnaryOp) and type(n.op) in _IZIN: return _IZIN[type(n.op)](d(n.operand))
        raise ValueError("izinsiz ifade")
    return d(_ast.parse(ifade.replace("×", "*").replace("÷", "/").replace(",", "."), mode="eval"))

def hesap_cevabi(metin):
    """Model yalnız matematik ifadesini yazar; sonucu Python hesaplar (küçük model hesapta yanılıyor)."""
    for _ in range(2):
        e = yerel(f"Soru: {metin}\nBu soruyu çözen TEK bir matematik ifadesi yaz (yalnız sayılar ve + - * / ( ) ). "
                  "Açıklama yazma, yalnız ifade.", sure=120) or ""
        aday = sorted({c.strip() for c in _re.findall(r"[0-9(][0-9+\-*/().,×÷ ]*[0-9)]", e)}, key=len, reverse=True)
        aday = [c for c in aday if _re.search(r"[+\-*/×÷]", c)]
        try:
            if not aday: raise ValueError("ifade yok")
            e = aday[0]
            v = _hesapla(e); v = round(v, 6); v = int(v) if float(v).is_integer() else v
            return f"{e} = {v}\n(İşlemi kontrol et: model ifadeyi kurdu, sonucu bilgisayar hesapladı.)"
        except Exception as ex:
            log(f"hesap ifadesi hatası: {e!r} {ex}")
    return None

SINIF_YEREL = """Sahibin mesajını sınıflandır. Ana bilgisayar (Drago) KAPALI.
"basit": hesap, genel bilgi, yazı/çeviri/özet, öneri, sohbet (internet gerekmez).
"web": güncel bilgi gerekir: fiyat, kur, hava, haber, ürün/yer araştırması, "internette bak/araştır".
"agir": dosya/program (Excel, Photoshop, OBS, kod), telefon, Alibaba/e-posta gibi giriş gereken site, ev cihazı, saatler süren iş, ya da "Drago'yu aç".
Yalnız JSON ver: {"tur":"basit|web|agir","neden":"kısa Türkçe","arama":"web ise kısa arama sorgusu"}"""

GOREV = ("Sahibin Telegram mesajını, ana asistan HIPPI'ye verilecek net bir görev talimatına çevir. "
         "Sahibin istediği HER ayrıntıyı koru, hiçbir şey ekleme/uydurma. 1-4 madde, Türkçe. Yalnız talimatı yaz.")

def gonder(tok, cid, metin, onek=""):
    for i in range(0, len(metin), 3900):
        tg(tok, "sendMessage", chat_id=cid, text=(onek if i == 0 else "") + metin[i:i + 3900])

def isle(tok, cid, m):
    metin = (m.get("text") or m.get("caption") or "").strip()
    saat = time.strftime("%d.%m %H:%M")
    if not metin:
        tg(tok, "sendMessage", chat_id=cid, text="📎 Dosya/ses aldım; bunun için bilgisayar gerekiyor.")
        devret(tok, cid, f"- [ ] ({saat}, Telegram'dan, dosya/ses) Telegram'daki son eki işle\n"); return
    tg(tok, "sendMessage", chat_id=cid, text="🍓 Drago kapalı; AMPA'dan bakıyorum…")
    karar = kural_sinif(metin)
    log(f"karar: {karar}")
    tur = karar.get("tur")
    if tur == "agir":
        gorev = metin  # kelimesi kelimesine: küçük model özetlerse talimat bozulabilir
        tg(tok, "sendMessage", chat_id=cid,
           text=f"🖥️ Bu iş beni aşıyor ({karar.get('neden','')}). Mesajını bilgisayardaki HIPPI'ye aynen iletiyorum, işi bitirince sana yazacak.")
        hedef = devret(tok, cid, f"- [ ] ({saat}, Telegram'dan) Sahibin mesajı: \"{' '.join(metin.split())}\"\n")
        ekle("ampa_sohbet.md", f"\n### {saat} Sahibi\n{metin}\n→ {hedef}'ya devredildi: {gorev}\n"); return
    cevap, kaynak = None, ""
    if tur == "web":
        sonuc = ara(karar.get("arama") or metin, metin)
        if sonuc and ("wttr.in" in sonuc[0][2] or "tcmb" in sonuc[0][2]):
            cevap = "\n".join(f"• {t}: {o}" for t, o, _ in sonuc) + f"\n(Kaynak: {sonuc[0][2]})"; kaynak = "🍓🔎 "
        else:
            cevap = bulut(metin, arama=True, sistem=KURAL); kaynak = "☁️🔎 "
    else:  # hesap / basit
        cevap = bulut(metin, sistem=KURAL); kaynak = "☁️ "
    if not cevap:
        tg(tok, "sendMessage", chat_id=cid, text="⚠️ Ücretsiz bulut modelleri şu an cevap vermedi (kota/internet). Yanlış cevap vermemek için Drago'yu açıp HIPPI'ye devrediyorum.")
        devret(tok, cid, f"- [ ] ({saat}, Telegram'dan) {' '.join(metin.split())}\n"); return
    gonder(tok, cid, cevap, kaynak)
    ekle("ampa_sohbet.md", f"\n### {saat} Sahibi\n{metin}\n### HIPPI (AMPA {kaynak.strip()})\n{cevap}\n")

def main():
    if drago_acik():
        return  # Telegram'ı Drago'daki HIPPI dinliyor
    if drago_acik():  # 2. kontrol (yanlış alarm olmasın)
        return
    tok, cid = tg_bilgi()
    os.makedirs(os.path.dirname(DURUM), exist_ok=True)
    try: d = json.load(open(DURUM))
    except Exception: d = {"offset": 0}
    try:
        r = tg(tok, "getUpdates", offset=d["offset"], timeout=0, allowed_updates='["message"]')
    except Exception as e:
        log(f"getUpdates hatası: {e}"); return
    for u in r.get("result", []):
        d["offset"] = u["update_id"] + 1; json.dump(d, open(DURUM, "w"))
        m = u.get("message") or {}
        if str(m.get("chat", {}).get("id")) != cid:
            continue  # yalnız sahibinin sohbeti
        try: isle(tok, cid, m)
        except Exception as e: log(f"işleme hatası: {e}")

if __name__ == "__main__":
    main()
