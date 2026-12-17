"""HIPPI hesap havuzu: abonelik CLI'larını (Claude Code, Codex, Gemini) hesap hesap çalıştırır,
limit dolunca sıradakine geçer, dolma/yenilenme zamanını kaydeder, yenilenince geri döner.

Kullanım:
  python pool.py run "<görev>" [--tier strong|cheap] [--cwd DIR]
  python pool.py status
  python pool.py login <hesap_id>      # hesabın kendi klasöründe resmî giriş ekranı
"""
import json, os, re, subprocess, sys, time, datetime as dt, pathlib

try:
    import yaml  # type: ignore
except ImportError:
    yaml = None

HOME = pathlib.Path(os.environ.get("HIPPI_POOL_HOME", pathlib.Path.home() / ".hippi-pool"))
CFG = HOME / "accounts.json"
STATE = HOME / "state.json"
LOG = HOME / "events.log"

# Her sağlayıcı için: hesap klasörünü belirten ortam değişkeni ve tek seferlik çalışma komutu
PROVIDERS = {
    "claude": {"env": "CLAUDE_CONFIG_DIR", "cmd": ["claude", "-p", "{task}", "--dangerously-skip-permissions"],
               "login": ["claude", "/login"]},
    "codex": {"env": "CODEX_HOME", "cmd": ["codex", "exec", "--full-auto", "{task}"], "login": ["codex", "login"]},
    "gemini": {"env": "GEMINI_CLI_HOME", "cmd": ["gemini", "-y", "-p", "{task}"], "login": ["gemini"]},
}
LIMIT_RE = re.compile(r"usage limit|rate limit|quota|limit reached|too many requests|429|resets? (at|in)", re.I)
RESET_AT_RE = re.compile(r"resets?\s+(?:at\s+)?(\d{1,2})(?::(\d{2}))?\s*(am|pm)?", re.I)
RESET_IN_RE = re.compile(r"(?:resets?|try again)\s+in\s+(?:(\d+)\s*h\w*)?\s*(?:(\d+)\s*m\w*)?", re.I)

DEFAULT = {"accounts": [
    # {"id": "claude-1", "provider": "claude", "tier": "strong", "priority": 1, "window_hours": 5},
]}


def now():
    return dt.datetime.now().astimezone()


def load(p, d):
    return json.loads(p.read_text("utf-8")) if p.exists() else d


def save(p, d):
    HOME.mkdir(parents=True, exist_ok=True)
    tmp = p.with_suffix(".tmp")
    tmp.write_text(json.dumps(d, ensure_ascii=False, indent=2, default=str), "utf-8")
    tmp.replace(p)


def log(msg):
    HOME.mkdir(parents=True, exist_ok=True)
    with LOG.open("a", encoding="utf-8") as f:
        f.write(f"{now():%Y-%m-%d %H:%M:%S} {msg}\n")


def parse_reset(text, window_hours):
    t = now()
    m = RESET_IN_RE.search(text)
    if m and (m.group(1) or m.group(2)):
        return t + dt.timedelta(hours=int(m.group(1) or 0), minutes=int(m.group(2) or 0))
    m = RESET_AT_RE.search(text)
    if m:
        h, mi, ap = int(m.group(1)), int(m.group(2) or 0), (m.group(3) or "").lower()
        if ap == "pm" and h < 12:
            h += 12
        if ap == "am" and h == 12:
            h = 0
        r = t.replace(hour=h % 24, minute=mi, second=0, microsecond=0)
        return r if r > t else r + dt.timedelta(days=1)
    return t + dt.timedelta(hours=window_hours)


def available(acc, st):
    s = st.get(acc["id"], {})
    ra = s.get("reset_at")
    if ra and dt.datetime.fromisoformat(ra) > now():
        return False
    if ra:  # yenilendi
        s.pop("reset_at", None)
        s["renewed_at"] = now().isoformat()
        log(f"{acc['id']} yenilendi, tekrar kullanımda")
    return acc.get("enabled", True)


def acc_home(acc):
    return HOME / "homes" / acc["id"]


def run(task, tier="strong", cwd=None):
    cfg, st = load(CFG, DEFAULT), load(STATE, {})
    order = sorted(cfg["accounts"], key=lambda a: (a.get("tier") != tier, a.get("priority", 99)))
    for acc in order:
        if not available(acc, st):
            continue
        p = PROVIDERS[acc["provider"]]
        env = dict(os.environ, **{p["env"]: str(acc_home(acc))})
        cmd = [c.replace("{task}", task) for c in p["cmd"]]
        log(f"{acc['id']} ile başlıyor")
        try:
            r = subprocess.run(cmd, env=env, cwd=cwd, capture_output=True, text=True, timeout=6 * 3600)
            out = (r.stdout or "") + (r.stderr or "")
        except Exception as e:  # noqa
            out, r = str(e), None
        s = st.setdefault(acc["id"], {})
        s["last_run"] = now().isoformat()
        if r is not None and r.returncode == 0 and not LIMIT_RE.search(out[-2000:]):
            s["last_ok"] = now().isoformat()
            s["uses"] = s.get("uses", 0) + 1
            save(STATE, st)
            log(f"{acc['id']} tamamladı")
            print(out)
            return 0
        if LIMIT_RE.search(out):
            s["limit_hit_at"] = now().isoformat()
            s["reset_at"] = parse_reset(out, acc.get("window_hours", 5)).isoformat()
            log(f"{acc['id']} limit doldu, yenilenme {s['reset_at']}")
        else:
            s["last_error"] = out[-500:]
            log(f"{acc['id']} hata: {out[-200:]!r}")
        save(STATE, st)
    log("uygun hesap yok")
    print("HIPPI_POOL: uygun hesap yok; en erken yenilenme:", next_reset(cfg, st))
    return 75


def next_reset(cfg, st):
    rs = [st.get(a["id"], {}).get("reset_at") for a in cfg["accounts"]]
    rs = [r for r in rs if r]
    return min(rs) if rs else None


def status():
    cfg, st = load(CFG, DEFAULT), load(STATE, {})
    for a in cfg["accounts"]:
        s = st.get(a["id"], {})
        durum = "DOLU" if s.get("reset_at") and dt.datetime.fromisoformat(s["reset_at"]) > now() else "HAZIR"
        print(f"{a['id']:<14} {a['provider']:<7} {a.get('tier','-'):<7} {durum:<6} "
              f"doldu={s.get('limit_hit_at','-')} yenilenme={s.get('reset_at','-')} kullanım={s.get('uses',0)}")


def login(acc_id):
    cfg = load(CFG, DEFAULT)
    acc = next(a for a in cfg["accounts"] if a["id"] == acc_id)
    p = PROVIDERS[acc["provider"]]
    acc_home(acc).mkdir(parents=True, exist_ok=True)
    os.execvpe(p["login"][0], p["login"], dict(os.environ, **{p["env"]: str(acc_home(acc))}))


if __name__ == "__main__":
    HOME.mkdir(parents=True, exist_ok=True)
    if not CFG.exists():
        save(CFG, DEFAULT)
    a = sys.argv[1:]
    if not a or a[0] == "status":
        status()
    elif a[0] == "run":
        tier = a[a.index("--tier") + 1] if "--tier" in a else "strong"
        cwd = a[a.index("--cwd") + 1] if "--cwd" in a else None
        sys.exit(run(a[1], tier, cwd))
    elif a[0] == "login":
        login(a[1])
