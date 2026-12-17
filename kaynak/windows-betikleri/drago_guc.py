# Drago gerçek güç ölçümü: LibreHardwareMonitor (127.0.0.1:8085) sensörlerinden
# prizden çekilen gücü hesaplar ve http://0.0.0.0:8790/guc adresinde JSON verir (HA rest sensörü okur).
# Ölçülen: işlemci paketi, ekran kartı (kart toplamı), SSD etkinliği, fan/pompa devri.
# Ölçülemeyen (sabit, üretici değerleri): RAM, anakart yonga seti, USB çevre birimleri.
# Son adım: güç kaynağı verim eğrisi (750 W, 80+ Gold) ile priz gücüne çevrilir.
import json, threading, time, urllib.request
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

LHM = "http://127.0.0.1:8085/data.json"
RAM_W = 2 * 3.0          # 2x DDR5 16 GB, modül başına ~3 W
ANAKART_W = 9.0          # B650 yonga seti + ses + Wi-Fi/BT + LAN
USB_W = 5.0              # klavye, fare, mikrofon, kulaklık
SSD_BOS, SSD_TAM = 0.5, 6.0  # NVMe boşta / tam etkinlik (W, disk başına)
son = {"durum": "baslatiliyor"}
BASLANGIC = time.time()


def sayi(v):
    try:
        return float(str(v).split()[0].replace(",", "."))
    except Exception:
        return 0.0


def dolas(n, yol, out):
    for c in n.get("Children", []):
        p = yol + "/" + c.get("Text", "")
        if c.get("Value"):
            out.append((p, c["Value"]))
        dolas(c, p, out)


def verim(dc):
    # 80+ Gold, 750 W: düşük yükte verim düşer
    yuk = dc / 750
    if yuk < 0.05: return 0.78
    if yuk < 0.10: return 0.84
    if yuk < 0.20: return 0.88
    if yuk < 0.50: return 0.91
    return 0.89


def olc():
    j = json.load(urllib.request.urlopen(LHM, timeout=4))
    s = []; dolas(j, "", s)
    cpu = sum(sayi(v) for p, v in s if p.endswith("/Powers/Package") and "Ryzen" in p)
    gpu = sum(sayi(v) for p, v in s if p.endswith("/Powers/GPU Package"))
    ssd_n, ssd = 0, 0.0
    for p, v in s:
        if p.endswith("/Load/Total Activity"):
            ssd_n += 1; ssd += SSD_BOS + (SSD_TAM - SSD_BOS) * sayi(v) / 100
    if ssd_n == 0: ssd = 2 * SSD_BOS
    fan = 0.0
    for p, v in s:
        if "/Fans/" in p and "GPU" not in p:
            r = sayi(v)
            if r > 2200: fan += 4.0      # sıvı soğutma pompası
            elif r > 0: fan += 0.6 + r / 2000 * 1.4
    vrm = cpu * 0.12                     # anakart voltaj regülatörü kaybı
    dc = cpu + gpu + RAM_W + ANAKART_W + USB_W + ssd + fan + vrm
    ac = dc / verim(dc)
    return {"guc": round(ac, 1), "dc": round(dc, 1), "islemci": round(cpu, 1), "ekran_karti": round(gpu, 1),
            "ram": RAM_W, "ssd": round(ssd, 1), "fan_pompa": round(fan, 1), "anakart": round(ANAKART_W + vrm, 1),
            "usb": USB_W, "verim": verim(dc), "zaman": int(time.time())}


def dongu():
    global son
    while True:
        try: son = olc(); son["kaynak"] = "LibreHardwareMonitor"
        except Exception:
            try: son = olc_yedek()
            except Exception as e: son = {"durum": "hata", "hata": str(e)[:100]}
        son["bosta"] = bosta
        time.sleep(5)


# --- Yedek ölçüm (LibreHardwareMonitor yoksa; yönetici izni gerekmez) ---
import ctypes, subprocess, os
from ctypes import wintypes
_k32 = ctypes.windll.kernel32
_onceki = None
CPU_BOS_W, CPU_TAM_W = 25.0, 120.0   # Ryzen paket gücü: boşta / tam yük (yaklaşık)

def cpu_yuzde():
    global _onceki
    i, k, u = wintypes.FILETIME(), wintypes.FILETIME(), wintypes.FILETIME()
    _k32.GetSystemTimes(ctypes.byref(i), ctypes.byref(k), ctypes.byref(u))
    f = lambda x: (x.dwHighDateTime << 32) | x.dwLowDateTime
    s = (f(i), f(k) + f(u))
    if _onceki is None: _onceki = s; time.sleep(1); return cpu_yuzde()
    di, dt = s[0] - _onceki[0], s[1] - _onceki[1]; _onceki = s
    return max(0.0, min(100.0, 100.0 * (1 - di / dt))) if dt else 0.0

def gpu_olc():
    try:
        o = subprocess.run(["nvidia-smi", "--query-gpu=power.draw,utilization.gpu", "--format=csv,noheader,nounits"],
                           capture_output=True, text=True, timeout=5, creationflags=0x08000000).stdout.split(",")
        return float(o[0]), float(o[1])
    except Exception:
        return 0.0, 0.0

def olc_yedek():
    yuk = cpu_yuzde(); gpu, gpu_yuk = gpu_olc()
    cpu = CPU_BOS_W + (CPU_TAM_W - CPU_BOS_W) * yuk / 100
    dc = cpu + gpu + RAM_W + ANAKART_W + USB_W + 2 * SSD_BOS + 3.0 + cpu * 0.12
    return {"guc": round(dc / verim(dc), 1), "dc": round(dc, 1), "islemci": round(cpu, 1), "ekran_karti": round(gpu, 1),
            "islemci_yuk": round(yuk), "ekran_karti_yuk": round(gpu_yuk), "kaynak": "tahmin (LHM kapalı)",
            "verim": verim(dc), "zaman": int(time.time())}


# --- Boşta kapanma bekçisi ---
# Ayar: %LOCALAPPDATA%\HIPPI\bosta.json  {"aktif": true, "dakika": 60}
AYAR = os.path.join(os.environ.get("LOCALAPPDATA", "."), "HIPPI", "bosta.json")
ENGEL = {"obs64.exe", "streamlabs obs.exe", "streamlabs desktop.exe", "tiktok live studio.exe", "resolve.exe",
         "adobe premiere pro.exe", "afterfx.exe", "photoshop.exe", "illustrator.exe", "acad.exe", "fusion360.exe",
         "steam.exe_oyun", "valorant-win64-shipping.exe", "spider-man2.exe", "handbrake.exe", "blender.exe"}
bosta = {"dakika": 0, "durum": "izliyor", "son_islem": ""}

class LASTINPUTINFO(ctypes.Structure):
    _fields_ = [("cbSize", ctypes.c_uint), ("dwTime", ctypes.c_uint)]

def girdisiz_dk():
    li = LASTINPUTINFO(); li.cbSize = ctypes.sizeof(li)
    ctypes.windll.user32.GetLastInputInfo(ctypes.byref(li))
    return (_k32.GetTickCount() - li.dwTime) / 60000.0

def engel_var():
    try:
        o = subprocess.run(["tasklist", "/fo", "csv", "/nh"], capture_output=True, text=True, timeout=10, creationflags=0x08000000).stdout.lower()
        return next((e for e in ENGEL if f'"{e}"' in o), None)
    except Exception:
        return None

def ayar():
    try: return {"aktif": True, "dakika": 60, **json.load(open(AYAR, encoding="utf-8"))}
    except Exception: return {"aktif": True, "dakika": 60}

AI_SURECLER = "claude,node,vmmemWSL,vmmem,ollama,ollama app,python,pythonw"

def ai_cpu_sn():
    """Claude Code, HIPPI (WSL) ve Ollama süreçlerinin toplam işlemci süresi (sn)."""
    try:
        o = subprocess.run(["powershell", "-NoProfile", "-Command",
            f"(Get-Process {AI_SURECLER} -ErrorAction SilentlyContinue | Measure-Object CPU -Sum).Sum"],
            capture_output=True, text=True, timeout=20, creationflags=0x08000000).stdout.strip().replace(",", ".")
        return float(o or 0)
    except Exception:
        return None

def hippi_mesgul():
    """HIPPI şu an bir iş yürütüyor mu (son 3 dk'da model çağrısı)?"""
    try:
        o = subprocess.run(["wsl.exe", "-d", "Ubuntu", "-u", "hippi", "--", "bash", "-c",
            "find ~/.hermes/logs/agent.log -mmin -3 2>/dev/null | wc -l"],
            capture_output=True, text=True, timeout=20, creationflags=0x08000000).stdout.strip()
        return o.startswith("1")
    except Exception:
        return False

def telefona(m):
    """Telegram 'Hippi Bildirim' botu ile sahibine bildirim (anahtar WSL içinde kalır)."""
    try:
        subprocess.run(["wsl.exe", "-d", "Ubuntu", "-u", "hippi", "--", "bash", "-c",
            "cd ~ && ~/.local/bin/hermes send -t telegram >/dev/null 2>&1"], input=m.encode("utf-8"),
            timeout=30, creationflags=0x08000000)
    except Exception:
        pass

def bekci():
    kapaniyor = False; sakin = 0; onceki = ai_cpu_sn(); bildirildi = False
    while True:
        time.sleep(60)
        try:
            a = ayar(); dk = girdisiz_dk(); bosta["dakika"] = round(dk)
            simdi = ai_cpu_sn(); ai_yuk = None
            if simdi is not None and onceki is not None:
                ai_yuk = max(0.0, (simdi - onceki) / 60 * 100 / os.cpu_count())  # tüm çekirdeklere göre %
            onceki = simdi
            bosta["ai_yuk"] = round(ai_yuk, 1) if ai_yuk is not None else None
            if kapaniyor:
                if dk < 2:
                    subprocess.run(["shutdown", "/a"], creationflags=0x08000000); kapaniyor = False; sakin = 0; bildirildi = False
                    bosta["durum"] = "iptal edildi (kullanıcı döndü)"; bosta["son_islem"] = time.strftime("%F %T")
                    telefona("Drago kapanması iptal edildi, bilgisayara dönmüşsün.")
                continue
            if not a["aktif"]: bosta["durum"] = "kapalı (ayar)"; continue
            saat = time.localtime().tm_hour
            gece = saat >= 1 and saat < 8
            esik = a.get("gece_dakika", 20) if gece else a["dakika"]
            yuk = son.get("islemci_yuk", cpu_yuzde()); gpu = son.get("ekran_karti", 0) or 0
            e = engel_var()
            ai_calisiyor = (ai_yuk is not None and ai_yuk > a.get("ai_esik", 3.0)) or hippi_mesgul()
            ertele = a.get("erteleme_bitis", 0) > time.time()  # HIPPI'ye "Drago'yu kapatma" denince yazılır
            mesgul = e or ai_calisiyor or yuk > 25 or gpu > 70 or ("ertelendi" if ertele else None)
            try:  # elektrik kesintisinden sonra devam_et.py okur
                json.dump({"zaman": int(time.time()), "ai_calisiyor": bool(ai_calisiyor), "mesgul": bool(mesgul)},
                          open(os.path.join(os.path.dirname(AYAR), "calisma_durumu.json"), "w"))
            except Exception:
                pass
            if time.time() - BASLANGIC < 25 * 60:  # açılıştan sonra 25 dk HIPPI/Claude'un işe dönmesine süre tanı
                sakin = 0
            sakin = 0 if (dk < esik or mesgul) else sakin + 1
            if mesgul:
                neden = e or ("Claude/HIPPI çalışıyor" if ai_calisiyor else f"işlemci %{round(yuk)}")
                bosta["durum"] = f"meşgul ({neden})"; bildirildi = False
            else:
                bosta["durum"] = "izliyor" if dk < esik else f"boşta, {sakin}/10 dk sakin" + (" (gece)" if gece else "")
            if sakin >= 5 and not bildirildi:
                telefona(f"💤 Drago {round(dk)} dakikadır kullanılmıyor (≈{son.get('guc','?')} W). "
                         f"Claude: çalışmıyor · HIPPI: iş yapmıyor · ağır program: yok.\n"
                         f"5 dakika içinde cevap gelmezse KAPATACAĞIM.\n"
                         f"• Açık kalsın: HIPPI'ye 'Drago'yu kapatma' yaz (2 saat ertelenir)\n"
                         f"• Hemen kapat: HIPPI'ye 'Drago'yu kapat' yaz")
                bildirildi = True
            if sakin >= 10:
                subprocess.run(["shutdown", "/s", "/t", "120", "/c",
                                "HIPPI: Drago boşta. 2 dakika içinde kapanacak. Fareyi oynatırsan iptal olur."],
                               creationflags=0x08000000)
                kapaniyor = True; bosta["durum"] = "kapanıyor (2 dk)"; bosta["son_islem"] = time.strftime("%F %T")
                telefona(f"Drago kapanıyor ({round(dk)} dk boşta, ≈{son.get('guc','?')} W tasarruf).")
        except Exception as ex:
            bosta["durum"] = "hata: " + str(ex)[:60]


EKRAN = {"/ekran/genislet": "/extend", "/ekran/tek": "/internal"}  # yalnız bu iki sabit komut


class H(BaseHTTPRequestHandler):
    def do_GET(self):
        if self.path in EKRAN:
            import subprocess
            subprocess.Popen([r"C:\Windows\System32\DisplaySwitch.exe", EKRAN[self.path]])
            b = json.dumps({"ekran": self.path.rsplit("/", 1)[1]}).encode()
            self.send_response(200); self.send_header("Content-Type", "application/json"); self.end_headers(); self.wfile.write(b)
            return
        if self.path == "/bagis":  # yayın bağış durumu (yalnız okuma): son bildirim + hedef
            try:
                d = json.load(urllib.request.urlopen("http://127.0.0.1:8788/api/durum", timeout=3))
                b = json.dumps({"bildirim": d.get("bildirim") or {}, "hedef": d.get("hedef") or {}}, ensure_ascii=False).encode()
            except Exception as e:
                b = json.dumps({"hata": str(e)[:80]}).encode()
            self.send_response(200); self.send_header("Content-Type", "application/json; charset=utf-8"); self.end_headers(); self.wfile.write(b)
            return
        b = json.dumps(son).encode()
        self.send_response(200); self.send_header("Content-Type", "application/json"); self.end_headers(); self.wfile.write(b)
    def log_message(self, *a): pass


threading.Thread(target=dongu, daemon=True).start()
threading.Thread(target=bekci, daemon=True).start()
ThreadingHTTPServer(("0.0.0.0", 8790), H).serve_forever()
