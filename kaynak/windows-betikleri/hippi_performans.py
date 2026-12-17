# HIPPI performans modu (Drago ve ROG). Görünmez çalışır (pythonw), pencere açmaz.
#  oyun : önde oyun var  -> oyun "Yüksek" öncelik, HIPPI/AI süreçleri "Normalin altı",
#         Ollama modelleri ekran kartı belleğinden boşaltılır, WSL içindeki HIPPI işleri nice 15.
#  is   : ağır iş programı (Blender, DaVinci, Premiere, HandBrake...) açık -> "Normalin üstü" öncelik,
#         HIPPI süreçleri "Normalin altı" (iş programına yer açılır).
#  normal: her şey eski önceliğine döner.
# Güvenlik: "Gerçek zamanlı" öncelik ASLA kullanılmaz; işlemci 92 °C'yi geçerse yükseltme geri alınır;
# OBS ve sistem süreçlerine dokunulmaz. Durum: %LOCALAPPDATA%\HIPPI\mod.json (WSL işleri okur).
import ctypes, json, os, subprocess, time, urllib.request
import psutil

D = os.path.join(os.environ.get("LOCALAPPDATA", "."), "HIPPI")
DURUM = os.path.join(D, "mod.json")
AYAR = os.path.join(D, "performans.json")  # {"aktif": true}
GIZLI = 0x08000000
OYUN_YOL = ("\\steamapps\\common\\", "\\epic games\\", "\\xboxgames\\", "\\riot games\\", "\\ea games\\",
            "\\ubisoft game launcher\\games\\", "\\gog galaxy\\games\\", "\\rockstar games\\", "\\battle.net\\")
OYUN_AD = {"valorant-win64-shipping.exe", "spider-man2.exe", "cs2.exe", "gta5.exe", "gta5_enhanced.exe",
           "fortniteclient-win64-shipping.exe", "rocketleague.exe", "eldenring.exe",
           "minecraft.windows.exe", "javaw.exe_minecraft", "leagueoflegends.exe", "league of legends.exe",
           "r5apex.exe", "overwatch.exe", "cod.exe", "fc25.exe", "fc26.exe", "forzahorizon5.exe"}
IS_AD = {"blender.exe", "resolve.exe", "adobe premiere pro.exe", "afterfx.exe", "photoshop.exe",
         "illustrator.exe", "indesign.exe", "handbrake.exe", "acad.exe", "fusion360.exe", "inkscape.exe",
         "gimp-2.10.exe", "gimp-3.0.exe", "gimp.exe", "kdenlive.exe", "shotcut.exe", "melt.exe",
         "unity.exe", "unrealeditor.exe", "freecad.exe", "prusaslicer.exe", "bambu studio.exe",
         "orcaslicer.exe", "cura.exe", "ultimaker-cura.exe", "audacity.exe", "reaper.exe", "fl64.exe"}
DOKUNMA = {"obs64.exe", "obs32.exe", "explorer.exe", "dwm.exe", "csrss.exe", "winlogon.exe", "system",
           "lsass.exe", "services.exe", "svchost.exe", "audiodg.exe", "streamlabs obs.exe"}
TAM_EKRAN_HARIC = {"chrome.exe", "msedge.exe", "firefox.exe", "hippi.exe", "vlc.exe", "mpc-hc64.exe",
                   "explorer.exe", "applicationframehost.exe", "lockapp.exe", "searchhost.exe", "claude.exe",
                   "shellexperiencehost.exe", "startmenuexperiencehost.exe", "textinputhost.exe"}
AI_AD = {"ollama.exe", "ollama app.exe", "claude.exe", "node.exe", "python.exe"}  # kendi pythonw'muz hariç
OLLAMA = "http://127.0.0.1:11434"
u32 = ctypes.windll.user32
eski = {}      # pid -> önceki öncelik sınıfı
mod_son = "normal"


class RECT(ctypes.Structure):
    _fields_ = [("l", ctypes.c_long), ("t", ctypes.c_long), ("r", ctypes.c_long), ("b", ctypes.c_long)]


def on_surec():
    h = u32.GetForegroundWindow()
    if not h: return None, False
    pid = ctypes.c_ulong(); u32.GetWindowThreadProcessId(h, ctypes.byref(pid))
    r = RECT(); u32.GetWindowRect(h, ctypes.byref(r))
    w, hh = u32.GetSystemMetrics(0), u32.GetSystemMetrics(1)
    tam = r.l <= 0 and r.t <= 0 and r.r >= w and r.b >= hh
    try: return psutil.Process(pid.value), tam
    except Exception: return None, False


def oyun_mu(p, tam):
    try: ad, yol = p.name().lower(), (p.exe() or "").lower()
    except Exception: return False
    if ad in DOKUNMA or ad in TAM_EKRAN_HARIC: return False
    return ad in OYUN_AD or any(k in yol for k in OYUN_YOL) or (tam and ad not in IS_AD and "\\windows\\" not in yol)


def sicaklik():
    try:
        j = json.load(urllib.request.urlopen("http://127.0.0.1:8085/data.json", timeout=2)); en = 0.0
        def gez(n, yol):
            nonlocal en
            for c in n.get("Children", []):
                p = yol + "/" + c.get("Text", "")
                if "/Temperatures/" in p and ("Tctl" in p or "Package" in p or "Tdie" in p):
                    try: en = max(en, float(str(c.get("Value", "0")).split()[0].replace(",", ".")))
                    except Exception: pass
                gez(c, p)
        gez(j, ""); return en or None
    except Exception:
        return None


def oncelik(p, sinif):
    try:
        if p.name().lower() in DOKUNMA or p.pid == os.getpid(): return
        if p.pid not in eski: eski[p.pid] = p.nice()
        if p.nice() != sinif: p.nice(sinif)
    except Exception:
        pass


def geri_al():
    for pid, s in list(eski.items()):
        try: psutil.Process(pid).nice(s)
        except Exception: pass
    eski.clear()


def wsl(komut):
    try: subprocess.run(["wsl.exe", "-d", "Ubuntu", "-u", "root", "--", "bash", "-c", komut],
                        timeout=20, creationflags=GIZLI, capture_output=True)
    except Exception: pass


def ollama_bosalt():
    try:
        ps = json.load(urllib.request.urlopen(OLLAMA + "/api/ps", timeout=3)).get("models", [])
        for m in ps:
            q = urllib.request.Request(OLLAMA + "/api/generate", json.dumps({"model": m["name"], "keep_alive": 0}).encode(),
                                       {"Content-Type": "application/json"})
            urllib.request.urlopen(q, timeout=10).read()
        return len(ps)
    except Exception:
        return 0


def yaz(d):
    try: json.dump(d, open(DURUM, "w", encoding="utf-8"), ensure_ascii=False)
    except Exception: pass


def tur():
    global mod_son
    try: aktif = json.load(open(AYAR, encoding="utf-8")).get("aktif", True)
    except Exception: aktif = True
    p, tam = on_surec()
    isler = [q for q in psutil.process_iter(["name"]) if (q.info["name"] or "").lower() in IS_AD]
    mod = "kapali" if not aktif else ("oyun" if p and oyun_mu(p, tam) else ("is" if isler else "normal"))
    t = sicaklik(); sicak = t is not None and t >= 92
    ai = [q for q in psutil.process_iter(["name"]) if (q.info["name"] or "").lower() in AI_AD]
    if mod in ("normal", "kapali"):
        if mod_son not in ("normal", "kapali"):
            geri_al()
            if mod_son == "oyun": wsl("for p in $(pgrep -u hippi); do renice -n 0 -p $p; done >/dev/null 2>&1")
    elif mod == "oyun":
        if mod_son != "oyun":
            geri_al(); n = ollama_bosalt()
            wsl("renice -n 15 -u hippi >/dev/null 2>&1")
        oncelik(p, psutil.NORMAL_PRIORITY_CLASS if sicak else psutil.HIGH_PRIORITY_CLASS)
        for q in ai: oncelik(q, psutil.BELOW_NORMAL_PRIORITY_CLASS)
    else:  # is
        if mod_son == "oyun": geri_al(); wsl("for p in $(pgrep -u hippi); do renice -n 0 -p $p; done >/dev/null 2>&1")
        for q in isler: oncelik(q, psutil.NORMAL_PRIORITY_CLASS if sicak else psutil.ABOVE_NORMAL_PRIORITY_CLASS)
        for q in ai: oncelik(q, psutil.BELOW_NORMAL_PRIORITY_CLASS)
    ad = None
    try: ad = p.name() if mod == "oyun" else (", ".join(sorted({q.info["name"] for q in isler})) if mod == "is" else None)
    except Exception: pass
    yaz({"mod": mod, "program": ad, "sicaklik": t, "sicak_koruma": sicak, "zaman": int(time.time())})
    mod_son = mod


if __name__ == "__main__":
    os.makedirs(D, exist_ok=True)
    while True:
        try: tur()
        except Exception as e: yaz({"mod": "hata", "hata": str(e)[:80], "zaman": int(time.time())})
        time.sleep(10)
