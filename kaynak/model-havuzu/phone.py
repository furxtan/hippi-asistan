"""HIPPI telefon kontrolü (ADB). Ek uygulama gerekmez.

  python3 phone.py ekran            # görünür öğeleri numaralı listeler (metin, id, konum)
  python3 phone.py dokun <no|metin> # öğeye dokun
  python3 phone.py xy <x> <y>       # koordinata dokun
  python3 phone.py yaz "<metin>"    # odaktaki alana yaz
  python3 phone.py tus geri|ana|enter|son
  python3 phone.py kaydir yukari|asagi
  python3 phone.py ac <paket>       # uygulamayı aç (örn. com.whatsapp)
  python3 phone.py uygulamalar [filtre]
  python3 phone.py goruntu [dosya]  # ekran görüntüsü PNG
"""
import json, re, subprocess, sys, pathlib, xml.etree.ElementTree as ET

CACHE = pathlib.Path.home() / ".hippi-pool" / "phone_last.json"
SERIAL = []  # gerekirse ["-s", "SERI"]


def adb(*a, binary=False):
    r = subprocess.run(["adb", *SERIAL, *a], capture_output=True, timeout=60)
    return r.stdout if binary else r.stdout.decode("utf-8", "replace")


def ekran():
    adb("shell", "uiautomator", "dump", "/sdcard/hippi_ui.xml")
    root = ET.fromstring(adb("shell", "cat", "/sdcard/hippi_ui.xml") or "<x/>")
    items = []
    for n in root.iter("node"):
        t, d, rid = n.get("text", ""), n.get("content-desc", ""), n.get("resource-id", "")
        clickable = n.get("clickable") == "true" or n.get("focusable") == "true"
        if not (t or d or (clickable and rid)):
            continue
        m = re.findall(r"\d+", n.get("bounds", ""))
        if len(m) != 4:
            continue
        x1, y1, x2, y2 = map(int, m)
        items.append({"t": t or d, "id": rid.split("/")[-1], "x": (x1 + x2) // 2, "y": (y1 + y2) // 2,
                      "tik": clickable, "edit": n.get("class", "").endswith("EditText")})
    CACHE.parent.mkdir(parents=True, exist_ok=True)
    CACHE.write_text(json.dumps(items, ensure_ascii=False), "utf-8")
    pkg = re.search(r"mCurrentFocus=.*?\s(\S+)/", adb("shell", "dumpsys", "window", "windows"))
    print("uygulama:", pkg.group(1) if pkg else "?")
    for i, it in enumerate(items):
        print(f"[{i}] {'✎' if it['edit'] else ('•' if it['tik'] else ' ')} {it['t'][:70]!r} id={it['id']} @({it['x']},{it['y']})")


def dokun(hedef):
    items = json.loads(CACHE.read_text("utf-8")) if CACHE.exists() else []
    it = items[int(hedef)] if hedef.isdigit() and int(hedef) < len(items) else \
        next((i for i in items if hedef.lower() in i["t"].lower()), None)
    if not it:
        sys.exit(f"bulunamadı: {hedef} (önce 'ekran' çalıştır)")
    adb("shell", "input", "tap", str(it["x"]), str(it["y"]))
    print("dokunuldu:", it["t"])


def yaz(metin):
    # Türkçe karakter: ADBKeyBoard (com.android.adbkeyboard) kuruluysa onunla; değilse ASCII'ye çevir.
    # (Eski pano yöntemi Android 12'de çalışmıyor ve panodaki ALAKASIZ metni yapıştırıyordu.)
    if not all(ord(c) < 128 for c in metin):
        if "com.android.adbkeyboard" in adb("shell", "pm", "list", "packages", "adbkeyboard"):
            import base64
            onceki = adb("shell", "settings", "get", "secure", "default_input_method").strip()
            adb("shell", "ime", "set", "com.android.adbkeyboard/.AdbIME")
            adb("shell", "am", "broadcast", "-a", "ADB_INPUT_B64", "--es", "msg",
                base64.b64encode(metin.encode()).decode())
            if onceki:
                adb("shell", "ime", "set", onceki)
            print("yazıldı (Türkçe)")
            return
        metin = metin.translate(str.maketrans("çğıöşüÇĞİÖŞÜâî", "cgiosuCGIOSUai"))
        print("uyarı: Türkçe karakterler ASCII'ye çevrildi (ADBKeyBoard kurulu değil)")
    parca = metin.replace(" ", "%s")
    for ch in "'\"()&;<>|*`$\\":
        parca = parca.replace(ch, "\\" + ch)
    adb("shell", "input", "text", parca)
    print("yazıldı")


KEYS = {"geri": "4", "ana": "3", "enter": "66", "son": "187", "sil": "67"}

if __name__ == "__main__":
    a = sys.argv[1:] or ["ekran"]
    c = a[0]
    if c == "ekran":
        ekran()
    elif c == "dokun":
        dokun(a[1])
    elif c == "xy":
        adb("shell", "input", "tap", a[1], a[2])
    elif c == "yaz":
        yaz(a[1])
    elif c == "tus":
        adb("shell", "input", "keyevent", KEYS.get(a[1], a[1]))
    elif c == "kaydir":
        adb("shell", "input", "swipe", "500", "1600" if a[1] == "yukari" else "600", "500",
            "600" if a[1] == "yukari" else "1600", "300")
    elif c == "ac":
        adb("shell", "monkey", "-p", a[1], "-c", "android.intent.category.LAUNCHER", "1")
    elif c == "uygulamalar":
        out = [l.replace("package:", "") for l in adb("shell", "pm", "list", "packages", "-3").split()]
        print("\n".join(p for p in out if len(a) < 2 or a[1] in p))
    elif c == "goruntu":
        f = a[1] if len(a) > 1 else "/tmp/telefon.png"
        pathlib.Path(f).write_bytes(adb("exec-out", "screencap", "-p", binary=True))
        print(f)
