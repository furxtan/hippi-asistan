"""HIPPI uyandırma kelimesi (Windows): mikrofonu yerelde dinler, "hippi" duyunca bip çalar ve HIPPI uygulamasını öne getirir.
Tamamen çevrimdışı (Vosk Türkçe küçük model); ses hiçbir yere gönderilmez.
Kurulum: uyandirma_kur.ps1
"""
import json, os, queue, subprocess, sys, time, winsound
import sounddevice as sd
from vosk import Model, KaldiRecognizer

L = os.path.join(os.environ["LOCALAPPDATA"], "HIPPI")
MODEL = os.path.join(L, "vosk-tr")
EXE = os.path.join(L, "masaustu", "HIPPI.exe")
KELIMELER = ("hippi", "hipi")
ESIK = 0.97  # yanlış tetiklenmeyi önler
q: "queue.Queue[bytes]" = queue.Queue()


def ac():
    winsound.Beep(880, 120); winsound.Beep(1320, 120)
    # Açıksa öne getir, değilse başlat
    ps = "$p=Get-Process HIPPI -ea 0|select -f 1; if($p){(New-Object -ComObject WScript.Shell).AppActivate($p.Id)|Out-Null}else{Start-Process '%s'}" % EXE
    subprocess.Popen(["powershell", "-NoProfile", "-WindowStyle", "Hidden", "-Command", ps], creationflags=0x08000000)


def main():
    rec = KaldiRecognizer(Model(MODEL), 16000, json.dumps(list(KELIMELER) + ["[unk]"]))
    rec.SetWords(True)
    son = 0.0
    with sd.RawInputStream(samplerate=16000, blocksize=4000, dtype="int16", channels=1,
                           callback=lambda d, *_: q.put(bytes(d))):
        while True:
            if rec.AcceptWaveform(q.get()):
                r = json.loads(rec.Result())
                iyi = [w for w in r.get("result", []) if w["word"] in KELIMELER and w["conf"] >= ESIK]
                if iyi and len(r.get("result", [])) <= 2 and time.time() - son > 3:
                    son = time.time(); ac()


if __name__ == "__main__":
    try:
        main()
    except Exception as e:  # mikrofon yoksa sessizce bekle, tekrar dene
        time.sleep(30); os.execv(sys.executable, [sys.executable] + sys.argv)
