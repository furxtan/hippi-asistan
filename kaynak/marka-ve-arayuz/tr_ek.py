"""Masaüstü/web arayüzünde Türkçesi olmayan (İngilizce kalan) metinleri yerel modelle çevirir.

Adımlar: tr_fark.ts ile eksikleri bul → Ollama (qwen3.6) ile çevir, tr_ek_cache.json'da sakla →
i18n/tr_ek.ts üret → tr.ts'nin son satırını trEk'i en üste katacak şekilde yamala.
Kullanım (WSL, hippi): python3 tr_ek.py [--sadece-uret]
"""
import json, pathlib, re, subprocess, sys, urllib.request

B = pathlib.Path(__file__).resolve().parent
H = pathlib.Path.home() / ".hermes/hermes-agent"
I18N = H / "apps/desktop/src/i18n"
CACHE = B / "tr_ek_cache.json"
NODE = pathlib.Path.home() / ".hermes/tools/node-26.12.1-linux-x64/bin/node"
ESBUILD = H / "ui-tui/node_modules/.bin/esbuild"
MODEL = "qwen3.6:35b-a3b"
PH = re.compile(r"\$\{[^}]*\}|\{\{?[^{}\s]*\}?\}|%[sd]|<[^>]+>|`[^`]*`")
cache = json.loads(CACHE.read_text("utf-8")) if CACHE.exists() else {}


def eksikleri_bul():
    tmp = pathlib.Path("/tmp/trf"); tmp.mkdir(exist_ok=True)
    (tmp / "stub.cjs").write_text('module.exports = new Proxy(function(){return null}, {get: (t,k) => k === "__esModule" ? false : '
                                  '(k === "default" ? t : function(){return null})});\n')
    gecici = I18N / "zz_tr_fark_gecici.ts"
    gecici.write_text((B / "tr_fark.ts").read_text("utf-8"), "utf-8")
    # Eksikleri trEk OLMADAN ölç: yoksa tr_ek.ts yalnız kalan birkaç metinle yeniden yazılır
    ek = I18N / "tr_ek.ts"
    eski_ek = ek.read_text("utf-8") if ek.exists() else None
    ek.write_text("export const trEk: Record<string, unknown> = {}\n", "utf-8")
    try:
        r = subprocess.run([str(ESBUILD), str(gecici), "--bundle", "--platform=node", "--format=cjs", "--outfile=/tmp/trf/out.cjs",
                            "--alias:@tabler/icons-react=/tmp/trf/stub.cjs", "--log-level=error", "--external:react", "--external:react-dom",
                            "--loader:.svg=empty", "--loader:.png=empty", "--loader:.css=empty"], cwd=H / "apps/desktop", capture_output=True, text=True)
        if r.returncode:
            sys.exit("esbuild hatası:\n" + r.stderr[-2000:])
    finally:
        gecici.unlink(missing_ok=True)
        if eski_ek is not None:
            ek.write_text(eski_ek, "utf-8")
    print(subprocess.run([str(NODE), "/tmp/trf/out.cjs"], capture_output=True, text=True, cwd="/tmp/trf").stdout.strip())
    return (json.loads(pathlib.Path("/tmp/trf/ingilizce.json").read_text()),
            json.loads(pathlib.Path("/tmp/trf/fonksiyonlar.json").read_text()))


FN_CACHE = B / "tr_ek_fn_cache.json"
fn_cache = json.loads(FN_CACHE.read_text("utf-8")) if FN_CACHE.exists() else {}
DENE = r"""
const kaynaklar = JSON.parse(require('fs').readFileSync(0, 'utf8'));
const ornek = ['Örnek', 2, 'İkinci', 3, 'x'];
console.log(JSON.stringify(kaynaklar.map(([en, tr]) => {
  try {
    const e = eval('(' + en + ')'), t = eval('(' + tr + ')');
    if (typeof t !== 'function' || t.length !== e.length) return false;
    for (const a of [ornek, [1, 1, 1, 1], ['', 0, '', 0]]) { const r = t(...a); if (typeof r !== typeof e(...a)) return false }
    return !/\b(the|your|and|with)\b/i.test(t(...ornek) || '');
  } catch { return false }
})));
"""


def fn_dogrula(ciftler):
    r = subprocess.run([str(NODE), "-e", DENE], input=json.dumps(ciftler), capture_output=True, text=True)
    try:
        return json.loads(r.stdout)
    except Exception:
        return [False] * len(ciftler)


def fn_cevir(kaynaklar):
    todo = [s for s in dict.fromkeys(kaynaklar) if s not in fn_cache]
    print(f"çevrilecek fonksiyon {len(todo)}", flush=True)
    for i in range(0, len(todo), 10):
        b = todo[i:i + 10]
        prompt = ("Each item is a small JavaScript arrow function that returns an English UI string of a desktop AI assistant app. "
                  "Rewrite each so it returns natural, short Turkish (informal 'sen' form). Keep EXACTLY the same parameters and JS logic, "
                  "keep ${...} expressions as they are, only translate the English words. Turkish nouns stay singular after numbers "
                  "(2 dosya, not 2 dosyalar) so plural branches may return the same word. Product name Hermes -> HIPPI. "
                  'Return ONLY JSON {"t": [..]} with the rewritten source strings, same order and length.\n' + json.dumps(b, ensure_ascii=False))
        try:
            out = json.loads(ollama(prompt, 12288))
            out = out.get("t") if isinstance(out, dict) else out
            if not isinstance(out, list) or len(out) != len(b):
                raise ValueError("uzunluk")
        except Exception as e:
            print("fonksiyon toplu hata:", e, flush=True); continue
        oklar = fn_dogrula([[s, t if isinstance(t, str) else ""] for s, t in zip(b, out)])
        for s, t, ok in zip(b, out, oklar):
            if ok:
                fn_cache[s] = t.strip()
        FN_CACHE.write_text(json.dumps(fn_cache, ensure_ascii=False, indent=0), "utf-8")
        print(f"fonksiyon {min(i + 10, len(todo))}/{len(todo)} (geçerli {sum(oklar)})", flush=True)


def ollama(prompt, num_ctx=8192):
    body = json.dumps({"model": MODEL, "prompt": prompt, "stream": False, "think": False, "format": "json",
                       "options": {"temperature": 0.1, "num_ctx": num_ctx}}).encode()
    r = urllib.request.urlopen(urllib.request.Request("http://127.0.0.1:11434/api/generate", body,
                                                      {"Content-Type": "application/json"}), timeout=900)
    return json.loads(r.read())["response"]


def gecerli(s, t):
    return isinstance(t, str) and t.strip() and sorted(PH.findall(t)) == sorted(PH.findall(s)) \
        and t.count("{") == s.count("{") and t.count("}") == s.count("}")


def cevir(metinler):
    todo = [s for s in dict.fromkeys(metinler) if s not in cache]
    print(f"çevrilecek {len(todo)} (önbellekte {len(metinler) - len(todo)})", flush=True)
    for i in range(0, len(todo), 20):
        b = todo[i:i + 20]
        prompt = ("Translate each English UI string of a desktop AI assistant app to natural, short Turkish (informal 'sen' form, "
                  "standard app terminology: Settings=Ayarlar, Session=Oturum, Skill=Beceri, Tool=Araç, Plugin=Eklenti, "
                  "Profile=Profil, Gateway=Ağ geçidi, Cron job=Zamanlanmış görev). Product name Hermes -> HIPPI. Keep EVERY token like "
                  "${...}, {name}, {{x}}, %s, <tag>, `code` exactly as-is. Keep keyboard keys, file paths, commands and URLs unchanged. "
                  'Return ONLY a JSON object {"t": [..]} with the same order and length.\n' + json.dumps(b, ensure_ascii=False))
        try:
            out = json.loads(ollama(prompt))
            out = out.get("t") if isinstance(out, dict) else out
            if not isinstance(out, list) or len(out) != len(b):
                raise ValueError("uzunluk")
        except Exception as e:
            print("toplu çeviri hatası, tek tek:", e, flush=True)
            out = []
            for s in b:
                try:
                    o = json.loads(ollama("Translate this English UI string to short natural Turkish. Hermes -> HIPPI. Keep every token like "
                                          "${...}, {name}, %s, <tag>, `code` exactly. Return JSON {\"t\": \"...\"}.\n" + json.dumps(s), 2048))
                    out.append(o.get("t") if isinstance(o, dict) else None)
                except Exception:
                    out.append(None)
        for s, t in zip(b, out):
            if gecerli(s, t):
                cache[s] = t.strip()
        CACHE.write_text(json.dumps(cache, ensure_ascii=False, indent=0), "utf-8")
        print(f"{min(i + 20, len(todo))}/{len(todo)}", flush=True)


class Kod(str):
    """Ağaçta JS kaynağı olarak (tırnaksız) yazılacak değer."""


def ts_yaz(d, girinti=1):
    ic = " " * girinti
    satirlar = []
    for k, v in d.items():
        ad = json.dumps(k, ensure_ascii=False)
        if isinstance(v, dict):
            satirlar.append(f"{ic}{ad}: {ts_yaz(v, girinti + 1)}")
        elif isinstance(v, Kod):
            satirlar.append(f"{ic}{ad}: {v}")
        else:
            satirlar.append(f"{ic}{ad}: {json.dumps(v, ensure_ascii=False)}")
    return "{\n" + ",\n".join(satirlar) + "\n" + " " * (girinti - 1) + "}"


def uret(eksikler, fonksiyonlar):
    agac, n, nf = {}, 0, 0
    girdiler = [(yol, cache.get(s)) for yol, s in eksikler] + [(yol, Kod(fn_cache[s]) if s in fn_cache else None) for yol, s in fonksiyonlar]
    for yol, t in girdiler:
        if not t:
            continue
        d = agac
        for k in yol[:-1]:
            d = d.setdefault(k, {})
            if not isinstance(d, dict):
                break
        else:
            d[yol[-1]] = t
            if isinstance(t, Kod): nf += 1
            else: n += 1
    if n < 100:
        sys.exit(f"GÜVENLİK: yalnız {n} metin üretildi, tr_ek.ts yazılmadı (eksik ölçümü yanlış olabilir)")
    (I18N / "tr_ek.ts").write_text("// @ts-nocheck\n// HIPPI: tr_ek.py üretti — tr.ts'de eksik kalan metinlerin ve dinamik metinlerin Türkçesi\n"
                                   "export const trEk: Record<string, unknown> = " + ts_yaz(agac) + "\n", "utf-8")
    (B / "tr_ek.ts").write_text((I18N / "tr_ek.ts").read_text("utf-8"), "utf-8")
    yamala()
    print(f"tr_ek.ts: {n} metin, {nf} dinamik metin")


def yamala():
    """tr.ts'yi trEk'i en üste katacak şekilde değiştirir (Hermes güncellemesinden sonra apply.sh tekrar çağırır)."""
    p = I18N / "tr.ts"
    s = p.read_text("utf-8")
    if "trEk" in s:
        return
    s = s.replace("export const tr = defineLocale(trOverrides)",
                  "export const tr = mergeTranslations<TrTipi>(defineLocale(trOverrides), trEk as never)")
    s = "import { mergeTranslations as trEkBirlestir } from '@hermes/shared/i18n'\n\nimport { trEk } from './tr_ek'\nimport type { Translations as TrTipi } from './types'\n" + s
    s = s.replace("mergeTranslations<TrTipi>(", "trEkBirlestir<TrTipi>(")
    p.write_text(s, "utf-8")


if __name__ == "__main__":
    if "--yamala" in sys.argv:
        if (B / "tr_ek.ts").exists():
            (I18N / "tr_ek.ts").write_text((B / "tr_ek.ts").read_text("utf-8"), "utf-8"); yamala(); print("tr_ek uygulandı")
        sys.exit()
    eksikler, fonksiyonlar = eksikleri_bul()
    if "--sadece-uret" not in sys.argv:
        cevir([s for _, s in eksikler])
        fn_cevir([s for _, s in fonksiyonlar])
    uret(eksikler, fonksiyonlar)
