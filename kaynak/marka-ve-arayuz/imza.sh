#!/usr/bin/env bash
# HIPPI imzası: "Geliştirici: furxtan · Powered by furxtan" + Claude benzeri adlandırma.
# apply.sh çağırır; tekrar çalıştırılabilir (her yamanın koruması var). Hermes güncellemesinden sonra da çalışır.
H=~/.hermes/hermes-agent; D=$H/apps/desktop/src; L=$H/hermes_cli/dashboard_auth/login_page.py
python3 - "$D" "$L" <<'PY'
import sys, re, os
D, L = sys.argv[1], sys.argv[2]
IMZA = 'Geliştirici: furxtan · Powered by furxtan'
def yama(p, eski, yeni, koruma):
    if not os.path.exists(p): print('YOK', p); return
    s = open(p, encoding='utf-8').read()
    if koruma in s: print('zaten', os.path.basename(p)); return
    if eski not in s: print('BULUNAMADI', os.path.basename(p), eski[:40]); return
    open(p, 'w', encoding='utf-8').write(s.replace(eski, yeni, 1)); print('tamam', os.path.basename(p))
# 1) Ana ekran (karşılama altı)
yama(f'{D}/components/chat/intro.tsx',
     '<p className="m-0 text-center leading-normal tracking-tight">{body}</p>',
     '<p className="m-0 text-center leading-normal tracking-tight">{body}</p>\n        <p className="hippi-imza m-0 mt-3 text-center text-[0.7rem] tracking-wide opacity-55">' + IMZA + '</p>',
     'hippi-imza')
# 2) Ayarlar ▸ Hakkında (iki görünüm)
yama(f'{D}/app/settings/about-settings.tsx',
     '<VersionHero version={version} />',
     '<VersionHero version={version} />\n      <p className="hippi-imza mt-2 text-center text-sm text-muted-foreground">HIPPI · ' + IMZA + '</p>',
     'hippi-imza mt-2')
yama(f'{D}/app/settings/about-settings.tsx',
     '<SettingsPageDescription>{pages.intro.about}</SettingsPageDescription>',
     '<SettingsPageDescription>{pages.intro.about}</SettingsPageDescription>\n      <p className="hippi-imza2 mb-3 text-sm text-muted-foreground">HIPPI · ' + IMZA + '</p>',
     'hippi-imza2')
# 3) Web giriş sayfası alt bilgisi
yama(L, 'Güvenli giriş gerekli<span class="sep"></span>',
     'Güvenli giriş gerekli<span class="sep"></span>' + IMZA, 'Powered by furxtan')
# 4) Claude benzeri adlar (Türkçe)
t = f'{D}/i18n/tr.ts'; s = open(t, encoding='utf-8').read(); s0 = s
s = s.replace("'session.new': 'Yeni Oturum'", "'session.new': 'Yeni sohbet'")
s = s.replace("'new-session': 'Yeni Oturum'", "'new-session': 'Yeni sohbet'")
s = s.replace("'session.newTab': 'Yeni Oturum Sekmesi'", "'session.newTab': 'Yeni sohbet sekmesi'")
s = s.replace("newChat: { title: 'Yeni Oturum', detail: 'Yeni oturumu başlat' }", "newChat: { title: 'Yeni sohbet', detail: 'Yeni sohbet başlat' }")
s = s.replace("'HIPPI\\'e görev ver'", "'HIPPI\\'ye görev ver'")
s = s.replace("      'Ne yapalım?',\n", "      'Bugün nasıl yardımcı olabilirim?',\n", 1)
if s != s0: open(t, 'w', encoding='utf-8').write(s); print('tamam tr.ts adlar')
else: print('zaten tr.ts adlar')
PY
