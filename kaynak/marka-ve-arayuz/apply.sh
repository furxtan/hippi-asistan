#!/usr/bin/env bash
# HIPPI marka katmanı: Hermes güncellemesinden sonra tekrar çalıştır.
set -e
D=~/.hermes/hermes-agent/apps/desktop
cd "$D"
sed -i "s/const WORDMARK = 'HERMES AGENT'/const WORDMARK = 'HIPPI'/" src/components/chat/intro.tsx
sed -i "s/display: 'Hermes', kebab/display: 'HIPPI', kebab/; s/display: 'Hermes Agent'/display: 'HIPPI'/" product-identity.cjs
sed -i -E "s#<title>[^<]*</title>#<title>HIPPI</title>#" index.html
for f in public/*.webmanifest public/manifest*.json; do [ -f "$f" ] && sed -i 's/"Hermes[^"]*"/"HIPPI"/g' "$f"; done
B="$(dirname "$(readlink -f "$0")")"
[ -f "$B/icon.png" ] && cp "$B/icon.png" public/hermes.png && cp "$B/icon.png" public/apple-touch-icon.png
# PWA: Windows/Android/Mac'te "uygulama olarak yükle"
cp "$B/manifest.webmanifest" public/manifest.webmanifest
cp "$B/icon.svg" public/hippi-icon.svg
for s in 192 512; do [ -f "$B/icon-$s.png" ] && cp "$B/icon-$s.png" public/hippi-icon-$s.png; done
[ -f "$B/icon-512.png" ] && cp "$B/icon-512.png" public/hermes.png && cp "$B/icon-512.png" public/apple-touch-icon.png
grep -q manifest.webmanifest index.html || sed -i 's#</head>#  <link rel="manifest" href="/manifest.webmanifest">\n  <meta name="theme-color" content="\#17110a">\n  <link rel="icon" href="/hippi-icon.svg">\n</head>#' index.html
echo "marka uygulandı"
# Giriş sayfası (Türkçe + HIPPI)
L=~/.hermes/hermes-agent/hermes_cli/dashboard_auth/login_page.py
sed -i 's#<div class="brand">Nous<span class="dot"></span>Research</div>#<div class="brand">HIPPI<span class="dot"></span>AI</div>#;
 s/— Hermes Agent/— HIPPI/g;
 s#<h1>Sign in</h1>#<h1>Giriş</h1>#;
 s#Choose a sign-in method to continue to the Hermes Agent dashboard.#HIPPI asistanına devam etmek için giriş yapın.#;
 s#Sign in with {plabel}#Kullanıcı adı ve şifre#;
 s#field-label">Username#field-label">Kullanıcı adı#;
 s#field-label">Password#field-label">Şifre#;
 s#type="submit">Sign in</button>#type="submit">Giriş yap</button>#' "$L"
echo "giriş sayfası uygulandı"
# PWA dosyaları girişsiz erişilebilsin (manifest ve simgeler; içerik içermez)
M=~/.hermes/hermes-agent/hermes_cli/dashboard_auth/middleware.py
grep -q '"/manifest.webmanifest"' "$M" || sed -i -E 's#frozenset\(\{"/apple-touch-icon.png"#frozenset({"/apple-touch-icon.png", "/manifest.webmanifest", "/hippi-icon.svg", "/hippi-icon-192.png", "/hippi-icon-512.png", "/favicon.ico"#' "$M"
grep -c manifest.webmanifest "$M" || echo "UYARI: middleware yaması tutmadı (Hermes sürümü değişmiş olabilir)"
# Sunulan derlenmiş web klasörüne simgeleri de kopyala
for W in ~/.hermes/hermes-agent/hermes_cli/web_dist ~/.hermes/hermes-agent/apps/desktop/dist-webapp ~/.hermes/hermes-agent/.build/webapp-workspace/apps/desktop/public; do [ -d "$W" ] || continue
for f in hippi-icon.svg hippi-icon-192.png hippi-icon-512.png hermes.png apple-touch-icon.png manifest.webmanifest; do [ -f "$D/public/$f" ] && cp "$D/public/$f" "$W/$f"; done
[ -f "$B/hippi.ico" ] && cp "$B/hippi.ico" "$W/favicon.ico"; done
echo "web_dist simgeleri güncellendi"
# Giriş sayfası: HIPPI renkleri, logo ve aura
python3 - "$L" <<'PY'
import sys,re
p=sys.argv[1]; s=open(p).read()
s=s.replace("#170d02","#171213").replace("#ffac02","#ff7a59").replace("'Oswald'","'Plus Jakarta Sans'")
css="""
  /* HIPPI */
  body{{background:radial-gradient(55% 45% at 12% 10%,rgba(255,122,69,.55),transparent 70%),radial-gradient(45% 40% at 95% 35%,rgba(255,92,138,.42),transparent 70%),radial-gradient(55% 45% at 35% 98%,rgba(255,179,71,.40),transparent 72%),#1a0f16!important;background-attachment:fixed!important;min-height:100vh}}
  html{{min-height:100%;background:#1a0f16}}
  .hippi-logo{{display:block;width:84px;height:84px;margin:0 auto 14px;filter:drop-shadow(0 8px 24px rgba(255,110,90,.35))}}
  button[type=submit]{{background:linear-gradient(135deg,#ff5c8a,#ffb347)!important;color:#1a0f10!important;border:0!important;border-radius:12px!important;letter-spacing:.02em}}
  input{{border-radius:10px!important}}
"""
s=s.split("  /* HIPPI */")[0]+"</style>"+s.split("  /* HIPPI */",1)[1].split("</style>",1)[1] if "  /* HIPPI */" in s else s
if "/* HIPPI */" not in s:
    s=s.replace("</style>\n</head>\n<body>\n", css+"</style>\n</head>\n<body>\n",1)
if "hippi-logo" not in s.split("/* HIPPI */")[-1] or 'class="hippi-logo"' not in s:
    s=s.replace('<div class="brand">HIPPI','<img class="hippi-logo" src="/hippi-icon.svg" alt="">\n  <div class="brand">HIPPI',1)
open(p,"w").write(s); print("giris temasi", s.count("hippi-logo"))
PY
grep -q '"/hippi-icon.svg"' "$M" || echo "UYARI: logo girişsiz erişilebilir değil"
for s in hermes-gateway hermes-gateway-anne hermes-gateway-baba hermes-gateway-kardes hermes-gateway-abla; do systemctl --user restart $s; done
echo "servisler yeniden başlatıldı"
# Varsayılan tema HIPPI; Türkçe arayüzde "Hermes" adı yerine HIPPI
sed -i "s/export const DEFAULT_SKIN_NAME = '[a-z]*'/export const DEFAULT_SKIN_NAME = 'hippi'/" "$D/src/themes/presets.ts"
sed -i -E 's/Hermes (Agent|Desktop|masaüstü uygulaması)/HIPPI/g; s/\bHermes\b/HIPPI/g' "$D"/src/i18n/tr*.ts
echo "tema ve isim: $(grep -c "DEFAULT_SKIN_NAME = 'hippi'" "$D/src/themes/presets.ts") / kalan Hermes: $(grep -o '\bHermes\b' "$D"/src/i18n/tr*.ts | wc -l)"
sed -i 's#<title>Sign in — HIPPI</title>#<title>Giriş — HIPPI</title>#; s#Public bind · Auth required#Güvenli giriş gerekli#; s#Public bind &middot; Auth required#Güvenli giriş gerekli#' "$L"
# Karşılama ekranı: dev serif yazı yerine HIPPI logosu + gradyan yazı
I="$D/src/components/chat/intro.tsx"
grep -q 'hippi-intro' "$I" || sed -i 's#<Wing className="mb-3" />#<div className="hippi-intro mb-4 flex flex-col items-center gap-3"><img src="/hippi-icon.svg" alt="" className="size-20 drop-shadow-[0_10px_30px_rgba(255,110,90,0.35)]" /><div className="bg-gradient-to-r from-[\#ff5c8a] to-[\#ffb347] bg-clip-text text-5xl font-bold tracking-tight text-transparent">HIPPI</div></div>#' "$I"
grep -c hippi-intro "$I"
# Tüm profillerde arayüz dili Türkçe
export PATH=$HOME/.local/bin:$PATH
hermes config set display.language tr >/dev/null 2>&1; for p in anne baba kardes abla; do hermes -p $p config set display.language tr >/dev/null 2>&1; done
grep -A1 -n '^display:' ~/.hermes/config.yaml | head -2; grep -c 'language: tr' ~/.hermes/config.yaml
# Türkçe dil kaydı (Hermes güncellemesi siliyor) ve karşılama logosu satır içi (masaüstü uygulamasında da görünsün)
bash "$B/tr_register.sh" >/dev/null 2>&1 || true
# İngilizce kalan ~1200 metnin Türkçesi (tr_ek.py üretir; güncellemeden sonra yeniden yamalanır)
python3 "$B/tr_ek.py" --yamala || true
python3 - "$I" "$B/icon.svg" <<'PY'
import sys,base64
p,s=sys.argv[1],sys.argv[2]; t=open(p).read(); u="data:image/svg+xml;base64,"+base64.b64encode(open(s,'rb').read()).decode()
t=t.replace('src="/hippi-icon.svg"','src="'+u+'"'); open(p,'w').write(t)
PY
echo "tr kayit: $(grep -c "id: 'tr'" "$D/src/i18n/languages.ts") logo inline: $(grep -c 'data:image/svg' "$I")"
# HIPPI temasını tema listesine ekle; eski varsayılan seçimleri (nous vb.) HIPPI'ye düşür
P="$D/src/themes/presets.ts"
python3 - "$P" "$B/tema_hippi.ts" <<'PY'
import sys,re
p,t=sys.argv[1],sys.argv[2]; s=open(p).read(); th=open(t).read()
s=re.sub(r"/\*\*\n \* HIPPI.*?\n\}\n(?=\nexport const BUILTIN_THEMES)","",s,flags=re.S)
s=s.replace("  hippi: hippiTheme,\n","")
s=s.replace("export const BUILTIN_THEMES: Record<string, DesktopTheme> = {\n", th+"\nexport const BUILTIN_THEMES: Record<string, DesktopTheme> = {\n  hippi: hippiTheme,\n",1)
open(p,'w').write(s)
PY
sed -i "s/export const RETIRED_SKINS = new Set(\['nous-light', 'default', 'gold'\])/export const RETIRED_SKINS = new Set(['nous-light', 'default', 'gold', 'nous', 'classic'])/" "$P"
echo "tema: $(grep -c 'hippi: hippiTheme' "$P") retired: $(grep -c "'nous', 'classic'" "$P")"
sed -i "s/display: 'Hermes Light'/display: 'HIPPI'/" "$D/product-identity.cjs"
grep -rl "document.title = 'Hermes'\|document.title = \`Hermes" "$D/src" 2>/dev/null | xargs -r sed -i "s/document.title = 'Hermes'/document.title = 'HIPPI'/"
# Karşılama cümleleri ve yazı kutusu ipuçları Türkçe (dil yüklenmeden önce de)
cp "$B/intro-copy-tr.jsonl" "$D/src/components/chat/intro-copy.jsonl"
python3 - "$D/src/i18n/en.ts" <<'PY'
import sys,re
p=sys.argv[1]; t=open(p).read()
t=re.sub(r"newSessionPlaceholders: \[.*?\]","newSessionPlaceholders: [\n      'Ne yapalım?',\n      'HIPPI’ye görev ver',\n      'Ne düşünüyorsun?',\n      'İhtiyacını anlat',\n      'Her şeyi sor'\n    ]",t,count=1,flags=re.S)
t=re.sub(r"followUpPlaceholders: \[.*?\]","followUpPlaceholders: [\n      'Devamını yaz',\n      'Bağlam ekle',\n      'Sırada ne var?'\n    ]",t,count=1,flags=re.S)
t=t.replace("NEW_SESSION_TITLE = 'New session'","NEW_SESSION_TITLE = 'Yeni oturum'")
open(p,'w').write(t)
PY
sed -i "s/NEW_SESSION_TITLE = 'New session'/NEW_SESSION_TITLE = 'Yeni oturum'/" "$D/src/lib/chat-runtime.ts"
sed -i "s/HIPPI\\'e görev ver/HIPPI\\'ye görev ver/" "$D/src/i18n/tr.ts"
# Yalnız HIPPI teması: diğer hazır temaları emekliye ayır (kayıtlı eski seçim HIPPI'ye düşer)
python3 - "$D/src/themes/presets.ts" <<'PY'
import sys,re
p=sys.argv[1]; t=open(p).read()
m=re.search(r"export const BUILTIN_THEMES: Record<string, DesktopTheme> = \{(.*?)\n\}",t,re.S)
names=re.findall(r"^\s*'?([\w-]+)'?\s*:",m.group(1),re.M)
t=t[:m.start(1)]+"\n  hippi: hippiTheme"+t[m.end(1):]
olds=[n for n in names if n!='hippi']
t=re.sub(r"export const RETIRED_SKINS = new Set\(\[(.*?)\]\)",lambda x:"export const RETIRED_SKINS = new Set(["+", ".join(repr(s) for s in sorted(set(re.findall(r"'([\w-]+)'",x.group(1))+olds)))+"])",t,count=1)
open(p,'w').write(t)
PY
# Sade karşılama: düz serif başlık, hafif logo gölgesi; sekme başlığı HIPPI
sed -i 's#className="bg-gradient-to-r from-\[\#ff5c8a\] to-\[\#ffb347\] bg-clip-text text-5xl font-bold tracking-tight text-transparent">HIPPI#className="text-4xl font-medium tracking-tight text-foreground" style={{fontFamily:"Lora, Georgia, serif"}}>HIPPI#; s#drop-shadow-\[0_10px_30px_rgba(255,110,90,0.35)\]#drop-shadow-[0_6px_16px_rgba(0,0,0,0.18)] size-14#' "$D/src/components/chat/intro.tsx"
sed -i "s/document.title = 'Hermes HUD'/document.title = 'HIPPI'/" "$D/src/main.tsx"
sed -i "s/'Hermes'/'HIPPI'/g" "$D/src/store/browser-tab-title.ts"
# Giriş sayfası: sade, sıcak koyu, serif başlık
python3 - "$L" "$B/giris_stil.css" <<'PY'
import sys,re
p,c=sys.argv[1],sys.argv[2]; s=open(p).read(); css=open(c).read()
s=re.sub(r"  /\* HIPPI2 \*/.*?(?=</style>)","",s,count=1,flags=re.S)
s=s.replace("</style>\n</head>\n<body>\n<main>\n  <img class=\"hippi-logo\"",css+"</style>\n</head>\n<body>\n<main>\n  <img class=\"hippi-logo\"",1)
s=s.replace("family=Mona+Sans:wght@200..900&amp;family=Oswald:wght@200..700","family=Inter:wght@400;500;600&amp;family=Lora:wght@500",1)
open(p,'w').write(s)
PY
sed -i 's#HIPPI<span class="dot"></span>AI#HIPPI#' "$L"

# furxtan imzası + Claude benzeri adlar
bash "$B/imza.sh"
