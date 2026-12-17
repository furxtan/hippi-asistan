# HIPPI: Elektrik kesintisi/beklenmedik kapanma sonrası "kaldığı yerden devam".
# Oturum açılınca (HIPPI-Devam görevi) 1 kez çalışır.
# Kapanmadan hemen önce Claude/HIPPI çalışıyorduysa (drago_guc.py -> calisma_durumu.json):
#   1) Telegram'a bildirir  2) Claude masaüstünü açar  3) HIPPI'ye "yarım işlerine devam" komutu verir
#   4) Claude Code'u (komut satırı) GECE_RAPORU.md'deki SIRADAKİ listesiyle arka planda başlatır.
# Hiçbir iş yoksa hiçbir şey yapmaz; drago_guc.py bekçisi 25 dk sonra boşta kalırsa bilgisayarı kapatır.
import json, os, subprocess, time, ctypes

H = os.path.join(os.environ["LOCALAPPDATA"], "HIPPI")
DURUM = os.path.join(H, "calisma_durumu.json")
LOG = os.path.join(H, "devam_et.log")
PROJE = r"H:\22.11.26 hippi aşamaları"
GIZLI = 0x08000000
CLAUDE_PROMPT = ("GECE ÇALIŞMASI DEVAM (bilgisayar elektrik kesintisinden sonra yeniden açıldı). "
                 r"H:\22.11.26 hippi aşamaları\GECE_RAPORU.md dosyasındaki SIRADAKİ listesini oku, en üstteki işi yap, "
                 "raporu güncelle (yapılan, kanıt, sıradaki), sonra bir sonrakine geç. Kurallar: şifre/ödeme/aile/sipariş/"
                 "gerçek mesaj yok; uydurma yok, her iddiaya kanıt; kota hatasında dur.")
HIPPI_PROMPT = ("Bilgisayar elektrik kesintisinden sonra yeniden açıldı. Yarım kalan işlerin varsa "
                "~/hippi-depo/ortak/yapilacaklar.md dosyasına bak ve kaldığın yerden devam et; yoksa 'iş yok' de.")

def log(m):
    with open(LOG, "a", encoding="utf-8") as f: f.write(time.strftime("%F %T ") + m + "\n")

def acilis_zamani():
    return time.time() - ctypes.windll.kernel32.GetTickCount64() / 1000.0

def beklenmedik_kapanma():
    """Bu açılışta 'önceki kapanış beklenmiyordu' (6008) ya da Kernel-Power 41 kaydı var mı?"""
    try:
        o = subprocess.run(["wevtutil", "qe", "System", "/q:*[System[(EventID=6008 or EventID=41)]]",
                            "/c:1", "/rd:true", "/f:text"], capture_output=True, text=True, timeout=30,
                           creationflags=GIZLI).stdout
        import re
        m = re.search(r"Date:\s*(\S+)", o)
        if not m: return False
        from datetime import datetime
        t = datetime.fromisoformat(m.group(1)[:19]).timestamp()
        return t >= acilis_zamani() - 120
    except Exception as e:
        log(f"olay okunamadı: {e}"); return False

def telefona(m):
    subprocess.run(["wsl.exe", "-d", "Ubuntu", "-u", "hippi", "--", "bash", "-lc",
        "cd ~ && ~/.local/bin/hermes send -t telegram >/dev/null 2>&1"], input=m.encode("utf-8"),
        timeout=60, creationflags=GIZLI)

def telegram_isleri():
    """AMPA bulut ajanının Drago'ya devrettiği, henüz yapılmamış işler."""
    try:
        r = subprocess.run(["wsl.exe", "-d", "Ubuntu", "-u", "hippi", "--", "bash", "-lc",
                            "grep -F -- \"- [ ] (\" ~/hippi-depo/ortak/yapilacaklar.md | grep -F \"Telegram'dan\""],
                           capture_output=True, timeout=60, creationflags=GIZLI)
        return [l for l in r.stdout.decode("utf-8", "ignore").splitlines() if l.strip()]
    except Exception as e:
        log(f"yapılacaklar okunamadı: {e}"); return []

AMPA_PROMPT = ("AMPA seni Drago'yu gerektiren işler için uyandırdı. ~/hippi-depo/ortak/yapilacaklar.md içinde "
               "\"- [ ] (... Telegram'dan)\" ile başlayan maddeleri sırayla yap. Her birinin sonucunu kısa Türkçe olarak "
               "`hermes send -t telegram` ile sahibine gönder ve maddeyi \"- [x]\" yap. Ödeme, sipariş, şifre, "
               "başkasına mesaj yok; onay gerekiyorsa taslak hazırla ve Telegram'dan sor. Bitince 'bitti' de.")

def hippi_calistir(istem):
    """Metin dosyaya yazılır, betik okur (wsl.exe komutu yeniden yorumlayıp tırnakları bozuyordu)."""
    with open(os.path.join(H, "istem.txt"), "w", encoding="utf-8", newline="\n") as f: f.write(istem)
    return subprocess.Popen(["wsl.exe", "-d", "Ubuntu", "-u", "hippi", "--", "bash",
                             "/mnt/c/Users/<KULLANICI>/AppData/Local/HIPPI/hippi_istem.sh"], creationflags=GIZLI)

def main():
    time.sleep(60)  # ağ, WSL ve HIPPI servisleri ayağa kalksın
    isler = telegram_isleri()
    if isler:
        log(f"AMPA'dan devredilen {len(isler)} iş → HIPPI başlatılıyor")
        telefona(f"🖥️ Drago açıldı. Telegram'dan gelen {len(isler)} iş HIPPI'ye verildi; sonuçları buraya yazacak.\n"
                 "İş bitince bilgisayar boşta kalırsa önce sana soracağım, cevap yoksa kapatacağım.")
        hippi_calistir(AMPA_PROMPT)
        return
    try: d = json.load(open(DURUM))
    except Exception: log("durum dosyası yok, çık"); return
    acilis = acilis_zamani()
    calisiyordu = d.get("ai_calisiyor") and 0 < acilis - d.get("zaman", 0) < 30 * 60
    kesinti = beklenmedik_kapanma()
    neden = "elektrik kesintisi / beklenmedik kapanma sonrası" if kesinti else "normal açılış"
    if not (calisiyordu and kesinti):
        log(f"devam gerekmez (ai={d.get('ai_calisiyor')}, fark={int(acilis - d.get('zaman', 0))} sn)")
        telefona(f"🖥️ Drago açıldı ({neden}). Kapanmadan önce yarım iş yoktu.\n"
                 "25 dk içinde Claude/HIPPI bir iş yapmazsa ve bilgisayar kullanılmazsa önce sana soracağım, "
                 "cevap gelmezse kapatacağım. Açık kalsın istersen HIPPI'ye 'Drago'yu kapatma' yaz.")
        return
    log("beklenmedik kapanma + iş vardı → devam başlatılıyor")
    telefona(f"⚡ Drago açıldı ({neden}). Kapanırken Claude/HIPPI çalışıyordu → ikisi de kaldıkları yerden devam ediyor.\n"
             "Claude: GECE_RAPORU.md SIRADAKİ listesi · HIPPI: yapilacaklar.md\n"
             "İş biterse ve bilgisayar boşta kalırsa önce sana soracağım, cevap yoksa kapatacağım.")
    try:
        subprocess.Popen([r"C:\Program Files\Google\Chrome\Application\chrome.exe", "--profile-directory=Default"],
                         creationflags=GIZLI)
    except Exception as e: log(f"Chrome açılamadı: {e}")
    try:
        subprocess.Popen(["explorer.exe", "shell:AppsFolder\\Claude_pzs8sxrjxfjjc!Claude"], creationflags=GIZLI)
    except Exception as e: log(f"Claude masaüstü açılamadı: {e}")
    hippi_calistir(HIPPI_PROMPT)
    claude = os.path.join(os.environ["USERPROFILE"], ".local", "bin", "claude.exe")
    if os.path.exists(claude):
        with open(os.path.join(H, "devam_claude.log"), "a", encoding="utf-8") as out:
            subprocess.Popen([claude, "-p", "--permission-mode", "auto", CLAUDE_PROMPT], cwd=PROJE,
                             stdout=out, stderr=out, creationflags=GIZLI)
    log("başlatıldı")

if __name__ == "__main__":
    main()
