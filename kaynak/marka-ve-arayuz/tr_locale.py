"""ru*.ts yerelleştirmesini kopyalayıp yerel Gemma ile Türkçeye çevirir (tr*.ts)."""
import json, re, sys, urllib.request, pathlib, hashlib

I18N = pathlib.Path.home() / ".hermes/hermes-agent/apps/desktop/src/i18n"
CACHE = pathlib.Path(__file__).with_name("tr_cache.json")
cache = json.loads(CACHE.read_text("utf-8")) if CACHE.exists() else {}
CYR = re.compile(r"[Ѐ-ӿ]")
LIT = re.compile(r"'((?:[^'\\\n]|\\.)*)'|\"((?:[^\"\\\n]|\\.)*)\"|`((?:[^`\\]|\\.)*)`")


def ask(batch):
    prompt = ("Translate each Russian UI string to natural, short Turkish. Keep placeholders like {name}, {{x}}, %s, "
              "${...}, HTML tags, markdown, product names (Hermes->HIPPI) unchanged. Return ONLY a JSON array of strings, "
              "same order and length.\n" + json.dumps(batch, ensure_ascii=False))
    body = json.dumps({"model": "gemma4:12b", "prompt": prompt, "stream": False, "think": False, "format": "json",
                       "options": {"temperature": 0.1, "num_ctx": 16384}}).encode()
    r = urllib.request.urlopen(urllib.request.Request("http://127.0.0.1:11434/api/generate", body,
                                                      {"Content-Type": "application/json"}), timeout=600)
    out = json.loads(json.loads(r.read())["response"])
    if isinstance(out, dict):
        out = next(v for v in out.values() if isinstance(v, list))
    if len(out) != len(batch):
        raise ValueError("uzunluk")
    return out


PH = re.compile(r"\$\{[^}]*\}|\{\{?[^{}\s]*\}?\}|%[sd]|<[^>]+>")


def ok(s, t, q):
    return (sorted(PH.findall(t)) == sorted(PH.findall(s)) and "`" not in t and "\\" not in t.replace("\\" + q, "")
            and t.count("{") == s.count("{") and t.count("}") == s.count("}") and not CYR.search(t))


def ask1(s):
    prompt = ("Translate this Russian UI string to Turkish. Copy EVERY token like ${...}, {name}, {{x}}, %s, <tag> "
              "EXACTLY as-is (same count). No backticks, no backslashes, no quotes around. Output only the Turkish text.\n" + s)
    import os
    if os.environ.get("TR_BULUT"):  # 3. tur: LiteLLM bulut havuzu
        key = next(l.split("=", 1)[1].strip() for l in (pathlib.Path.home() / "hippi/.env").read_text().splitlines()
                   if l.startswith("LITELLM_MASTER_KEY="))
        body = json.dumps({"model": "hippi-bulut-guclu", "temperature": 0,
                           "messages": [{"role": "user", "content": prompt}]}).encode()
        r = urllib.request.urlopen(urllib.request.Request("http://127.0.0.1:4000/v1/chat/completions", body,
                                                          {"Content-Type": "application/json",
                                                           "Authorization": "Bearer " + key}), timeout=300)
        return json.loads(r.read())["choices"][0]["message"]["content"].strip().strip('"').strip("'")
    body = json.dumps({"model": "qwen3.6:35b-a3b", "prompt": prompt, "stream": False, "think": False,
                       "options": {"temperature": 0, "num_ctx": 4096}}).encode()
    r = urllib.request.urlopen(urllib.request.Request("http://127.0.0.1:11434/api/generate", body,
                                                      {"Content-Type": "application/json"}), timeout=300)
    return json.loads(r.read())["response"].strip().strip('"').strip("'")


def translate(strings):
    todo = [s for s in dict.fromkeys(strings) if s not in cache]
    for i in range(0, len(todo), 25):
        b = todo[i:i + 25]
        try:
            res = ask(b)
        except Exception:
            res = []
            for s in b:
                try:
                    res.append(ask([s])[0])
                except Exception:
                    res.append(s)
        for s, t in zip(b, res):
            cache[s] = str(t)
        CACHE.write_text(json.dumps(cache, ensure_ascii=False), "utf-8")
        print(f"  {i + len(b)}/{len(todo)}", flush=True)


def conv_name(text):
    text = re.sub(r"\bru([A-Z_])", r"tr\1", text)
    text = re.sub(r"export const ru\b", "export const tr", text)
    text = re.sub(r"(['\"]\./)ru(_|['\"])", r"\1tr\2", text)
    return text


for src in sorted(I18N.glob("ru*.ts")):
    if src.name.endswith(".test.ts"):
        continue
    text = src.read_text("utf-8")
    found = [m.group(m.lastindex) for m in LIT.finditer(text) if m.lastindex and CYR.search(m.group(m.lastindex))]
    print(src.name, len(found), flush=True)
    translate(found)

    def rep(m):
        g = m.lastindex
        s = m.group(g) if g else None
        if not s or not CYR.search(s):
            return m.group(0)
        q = m.group(0)[0]
        t = cache.get(s, s)
        if not ok(s, t, q):
            t2 = cache.get("§" + s)
            if t2 is None:
                try:
                    t2 = str(ask1(s))
                except Exception:
                    t2 = s
                cache["§" + s] = t2
                CACHE.write_text(json.dumps(cache, ensure_ascii=False), "utf-8")
            t = t2 if ok(s, t2, q) else s
        if q != "`":
            t = t.replace("\\" + q, q).replace(q, "\\" + q)
        return q + t + q

    out = conv_name(LIT.sub(rep, text))
    (I18N / ("tr" + src.name[2:])).write_text(out, "utf-8")
print("BITTI")
