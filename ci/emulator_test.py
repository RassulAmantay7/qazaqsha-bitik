"""Эмуляторда пернетақтаны қосып, нақты пернелерді басып тексереді."""
import io, os, re, subprocess, sys, time
from PIL import Image

PKG = "kz.bitik.keyboard"
OUT = "shots"
os.makedirs(OUT, exist_ok=True)

def adb(*a, raw=False):
    r = subprocess.run(["adb", *a], capture_output=True, timeout=60)
    return r.stdout if raw else (r.stdout + r.stderr).decode("utf-8", "replace")

def shot(name):
    im = Image.open(io.BytesIO(adb("exec-out", "screencap", "-p", raw=True))).convert("RGB")
    im.save(f"{OUT}/{name}.png")
    return im

def ui():
    for _ in range(5):
        adb("shell", "uiautomator", "dump", "/sdcard/u.xml")
        x = adb("exec-out", "cat", "/sdcard/u.xml", raw=True).decode("utf-8", "replace")
        if "<hierarchy" in x:
            return x
        time.sleep(1)
    return ""

def node(rid):
    m = re.search(r"<node[^>]*resource-id=\"%s:id/%s\"[^>]*>" % (PKG, rid), ui())
    if not m:
        return None, None
    n = m.group(0)
    b = list(map(int, re.findall(r"\d+", re.search(r'bounds="([^"]*)"', n).group(1))))
    import html
    return html.unescape(re.search(r' text="([^"]*)"', n).group(1)), ((b[0] + b[2]) // 2, (b[1] + b[3]) // 2)

def tap(x, y):
    adb("shell", "input", "tap", str(int(x)), str(int(y)))
    time.sleep(0.35)

print(adb("install", "-r", "app/build/outputs/apk/debug/app-debug.apk"))
for _ in range(20):
    # Жүйе жаңа пернетақтаны орнатқаннан кейін бірден көрмеуі мүмкін
    r = adb("shell", "ime", "enable", f"{PKG}/.BitikKeyboard")
    if "Unknown" not in r:
        break
    time.sleep(1)
print(r, adb("shell", "ime", "set", f"{PKG}/.BitikKeyboard"))
adb("shell", "settings", "put", "secure", "show_ime_with_hard_keyboard", "1")
adb("logcat", "-c")
adb("shell", "settings", "put", "global", "hide_error_dialogs", "1")
time.sleep(15)  # жүйенің өзі толық іске қосылсын
print(adb("shell", "am", "start", "-W", "-n", f"{PKG}/.MainActivity"))
time.sleep(3)
shot("1-app")
_, pos = node("sample")
tap(*pos)
time.sleep(3)
im = shot("2-keyboard")
W, H = im.size
density = int(re.findall(r"\d+", adb("shell", "wm", "density"))[-1]) / 160
board = (0x7F, 0xD0, 0xE6)
def top_of(im):
    ys = [y for y in range(H // 3, H) if sum(abs(a - b) for a, b in zip(im.getpixel((2, y)), board)) < 12]
    print("size", W, H, "density", density, "board", ys[:1], ys[-1:])
    return ys[0] + 6 * density

top = top_of(im)
ROWS = ["әіңғүұқөһъ", "йцукенгшщзх", "фывапролджэ", "ячсмитьбюё"]

def key(c):
    pad = 3 * density
    if c == " ":
        # 𐰀𐰉 1.5, 123 1.5, ⌨ 1.2, «,» 1, бос орын 3.5, «.» 1, «?» 1, ↵ 1.5
        x, r = (1.5 + 1.5 + 1.2 + 1 + 1.75) / 12.2, 4
    elif c == "⌫":
        x, r = (10 + 0.7) / 11.4, 3
    else:
        r = next(i for i, s in enumerate(ROWS) if c in s)
        x = (ROWS[r].index(c) + 0.5) / (11.4 if r == 3 else len(ROWS[r]))
    tap(pad + x * (W - 2 * pad), top + (r + 0.5) * 48 * density)

ok = True
def expect(name, want):
    global ok
    time.sleep(1)
    got, _ = node("sample")
    good = got == want
    ok &= good
    print("OK" if good else "FAIL", name, repr(got), "want", repr(want))

for c in "сонда сен":
    key(c)
expect("type", "𐰽𐰆𐰣𐰑𐰀:𐰾𐰀𐰤")
shot("3-typed")
key("⌫"); key("⌫"); key("м"); key("е"); key("н")
expect("delete", "𐰽𐰆𐰣𐰑𐰀:𐰾𐰢𐰀𐰤")
key(" "); key("⌫"); key("⌫")
expect("delete rune", "𐰽𐰆𐰣𐰑𐰀:𐰾𐰢𐰀")
pad = 3 * density
tap(pad + 0.75 / 12.2 * (W - 2 * pad), top + 4.5 * 48 * density)
time.sleep(1)
im = shot("4-runes")
tap(pad + 1.5 / 8 * (W - 2 * pad), top_of(im) + 24 * density)
expect("rune key", "𐰽𐰆𐰣𐰑𐰀:𐰾𐰢𐰀𐰁")
adb("shell", "input", "keyevent", "4")
time.sleep(1)
_, pos = node("converter")
tap(*pos)
time.sleep(5)
shot("5-converter")
crash = [l for l in adb("logcat", "-d", "-b", "crash").splitlines() if l.strip()]
print("\n".join(crash[-40:]))
sys.exit(0 if ok and not any(PKG in l for l in crash) else 1)
