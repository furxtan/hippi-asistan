#!/usr/bin/env python3
"""ChatGPT / Gemini / Claude.ai sohbetlerini HIPPI'ye (Hermes oturumu) taşır.

Kullanım:  python3 sohbet_aktar.py DOSYA [--ara KELIME] [--son N] [--deneme]
  DOSYA: ChatGPT dışa aktarma .zip veya conversations.json,
         Claude.ai dışa aktarma .zip veya conversations.json,
         Google Takeout Gemini "My Activity.json" / "Etkinliklerim.json" (veya takeout .zip)
  --ara  : yalnız başlığında/içinde bu kelime geçen sohbetler
  --son N: yalnız en yeni N sohbet
  --deneme: içe aktarmaz, yalnız listeler
Her sohbet: 1) HIPPI'de devam edilebilir oturum ("ChatGPT: başlık"), 2) ~/hippi-depo/sohbetler/<kaynak>/ altında .md kopya.
"""
import argparse, html, json, os, re, sys, uuid, zipfile, datetime, contextlib
from pathlib import Path

DEPO = Path.home() / "hippi-depo" / "sohbetler"

def _oku(yol):
    """(dosya_adı, json) listesi döndürür; zip içindeki uygun json'ları da açar."""
    yol = Path(yol)
    if yol.suffix.lower() == ".zip":
        with zipfile.ZipFile(yol) as z:
            for n in z.namelist():
                b = os.path.basename(n).lower()
                if b in ("conversations.json", "my activity.json", "etkinliklerim.json") or (
                        b.endswith(".json") and "gemini" in n.lower()):
                    with contextlib.suppress(Exception):
                        yield n, json.loads(z.read(n).decode("utf-8"))
    else:
        yield str(yol), json.load(open(yol, encoding="utf-8"))

def _metin(x):
    if isinstance(x, str): return x
    if isinstance(x, list): return "\n".join(_metin(i) for i in x if i)
    if isinstance(x, dict):
        for k in ("text", "parts", "content", "result"):
            if k in x: return _metin(x[k])
    return ""

def chatgpt(veri):
    for c in veri:
        m, dugum, zincir = c.get("mapping") or {}, c.get("current_node"), []
        while dugum and dugum in m:
            msg = m[dugum].get("message")
            if msg:
                rol = (msg.get("author") or {}).get("role")
                t = _metin((msg.get("content") or {}).get("parts") or msg.get("content")).strip()
                if rol in ("user", "assistant") and t and not (msg.get("metadata") or {}).get("is_visually_hidden_from_conversation"):
                    zincir.append({"role": rol, "content": t})
            dugum = m[dugum].get("parent")
        yield c.get("title") or "Adsız", c.get("create_time"), list(reversed(zincir))

def claude_ai(veri):
    for c in veri:
        tur = [{"role": "user" if x.get("sender") == "human" else "assistant",
                "content": (x.get("text") or _metin(x.get("content"))).strip()} for x in c.get("chat_messages", [])]
        yield c.get("name") or "Adsız", c.get("created_at"), [t for t in tur if t["content"]]

def _temiz(h):
    h = re.sub(r"<br\s*/?>|</p>|</li>|</h\d>", "\n", h or "", flags=re.I)
    return html.unescape(re.sub(r"<[^>]+>", "", h)).strip()

def gemini(veri):
    """Takeout her istemi ayrı kayıt tutar; 30 dk'dan kısa aralıklı kayıtlar tek sohbet sayılır."""
    kay = []
    for e in veri:
        if "Gemini" not in (e.get("header", "") + e.get("title", "")) and "Bard" not in e.get("header", ""): continue
        soru = re.sub(r"^(Prompted|İstem gönderildi|Şu istemi verdiniz:?)\s*", "", e.get("title", "")).strip()
        cevap = "\n".join(_temiz(i.get("html")) for i in e.get("safeHtmlItem", []) if i.get("html"))
        with contextlib.suppress(Exception):
            z = datetime.datetime.fromisoformat(e["time"].replace("Z", "+00:00"))
            if soru: kay.append((z, soru, cevap))
    kay.sort()
    grup = []
    for k in kay:
        if grup and (k[0] - grup[-1][0]).total_seconds() > 1800:
            yield grup[0][1][:60], grup[0][0].isoformat(), _tur(grup); grup = []
        grup.append(k)
    if grup: yield grup[0][1][:60], grup[0][0].isoformat(), _tur(grup)

def _tur(grup):
    t = []
    for _, s, c in grup:
        t.append({"role": "user", "content": s})
        if c: t.append({"role": "assistant", "content": c})
    return t

def tani(veri):
    if isinstance(veri, list) and veri:
        if isinstance(veri[0], dict) and "mapping" in veri[0]: return "ChatGPT", chatgpt
        if isinstance(veri[0], dict) and "chat_messages" in veri[0]: return "Claude.ai", claude_ai
        if isinstance(veri[0], dict) and ("header" in veri[0] or "safeHtmlItem" in veri[0]): return "Gemini", gemini
    return None, None

def _birlestir(tur):
    """Art arda aynı rol gelirse birleştir; kullanıcıyla başlasın."""
    out = []
    for t in tur:
        if out and out[-1]["role"] == t["role"]: out[-1]["content"] += "\n\n" + t["content"]
        else: out.append(dict(t))
    while out and out[0]["role"] != "user": out.pop(0)
    return out

def hermese_aktar(kaynak, baslik, tur):
    from hermes_cli.gateway_session_store import session_store
    from hermes_cli.gateway_client import GatewayClientError
    try: from hermes_state import new_session_id
    except Exception:
        from hermes_cli.foreign_sessions import new_session_id
    st = session_store(); sid = new_session_id()
    r = st.call("session.mutate", session_id=sid, request_id=uuid.uuid4().hex, expected_revision=0,
                operation="import", payload={"sessions": [{"id": sid, "source": "cli", "cwd": None, "messages": tur}]})
    with contextlib.suppress(GatewayClientError):
        st.call("session.mutate", session_id=sid, request_id=uuid.uuid4().hex, expected_revision=r["revision"],
                operation="rename", payload={"title": f"{kaynak}: {baslik}"[:90] + f" #{sid[-4:]}"})
    return sid

def main():
    a = argparse.ArgumentParser(); a.add_argument("dosya"); a.add_argument("--ara"); a.add_argument("--son", type=int)
    a.add_argument("--deneme", action="store_true"); o = a.parse_args()
    hepsi = []
    for ad, veri in _oku(o.dosya):
        kaynak, f = tani(veri)
        if not f: continue
        for baslik, zaman, tur in f(veri):
            tur = _birlestir(tur)
            if len(tur) < 2: continue
            if o.ara and o.ara.lower() not in (baslik + " " + " ".join(t["content"] for t in tur)).lower(): continue
            hepsi.append((kaynak, baslik, str(zaman or ""), tur))
    hepsi.sort(key=lambda x: x[2], reverse=True)
    if o.son: hepsi = hepsi[:o.son]
    if not hepsi: print("Uygun sohbet bulunamadı (dosya biçimi tanınmadı ya da filtre boş)."); return 1
    for kaynak, baslik, zaman, tur in hepsi:
        klas = DEPO / kaynak.lower().replace(".", ""); klas.mkdir(parents=True, exist_ok=True)
        dosya = klas / (re.sub(r"[^\w\-]+", "_", baslik)[:60] + ".md")
        if o.deneme:
            print(f"[deneme] {kaynak} | {baslik} | {len(tur)} mesaj"); continue
        dosya.write_text(f"# {kaynak}: {baslik}\n\n" + "\n\n".join(
            f"**{'Sen' if t['role']=='user' else kaynak}:**\n{t['content']}" for t in tur), encoding="utf-8")
        sid = hermese_aktar(kaynak, baslik, tur)
        print(f"✓ {kaynak} | {baslik} | {len(tur)} mesaj → {sid}")
    print(f"Toplam {len(hepsi)} sohbet. Devam etmek için HIPPI'de oturum listesinden açın.")

if __name__ == "__main__":
    sys.exit(main())
