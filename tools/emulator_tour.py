#!/usr/bin/env python3
"""Drives the installed debug build on a running emulator through the main screens using adb + uiautomator.

For every step it prints PASS/FAIL, the visible texts (so the CI log is the evidence), saves a screenshot to
$OUT (default ./screenshots) and finally scans logcat for crashes. Exit code 1 if any step failed.
This checks that screens open and show the expected text; it is a smoke test, not a full functional test."""
import os, re, struct, subprocess, sys, time
import xml.etree.ElementTree as ET

PKG = "com.wordnest.dailyvocabulary"
OUT = os.environ.get("OUT", "screenshots")
os.makedirs(OUT, exist_ok=True)
results = []


def wait_card_two():
    time.sleep(1.5)
    return any("Card 2 of" in t for t in texts())


def adb(*a, check=False):
    out = subprocess.run(["adb", *a], capture_output=True, check=check).stdout
    return out.decode("utf-8", errors="replace")


def dump():
    nodes = _dump()
    # A slow CI emulator sometimes shows "Pixel Launcher isn't responding" over everything.
    # That is the emulator's own launcher, not WordNest: tap Wait and read the screen again.
    for _ in range(3):
        if not any("isn't responding" in t for t, _, _ in nodes):
            break
        wait = [(x, y) for t, x, y in nodes if t == "Wait"]
        if wait:
            adb("shell", "input", "tap", str(wait[0][0]), str(wait[0][1]))
        else:
            adb("shell", "input", "keyevent", "KEYCODE_BACK")
        time.sleep(2)
        nodes = _dump()
    return nodes


def _dump():
    for _ in range(3):
        adb("shell", "uiautomator", "dump", "/sdcard/ui.xml")
        xml = adb("exec-out", "cat", "/sdcard/ui.xml")
        if "<hierarchy" in xml:
            break
        time.sleep(1)
    nodes = []
    try:
        for n in ET.fromstring(xml).iter("node"):
            t = n.get("text") or n.get("content-desc") or ""
            m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", n.get("bounds") or "")
            if t and m:
                x1, y1, x2, y2 = map(int, m.groups())
                nodes.append((t, (x1 + x2) // 2, (y1 + y2) // 2))
    except ET.ParseError:
        pass
    return nodes


def texts():
    return [t for t, _, _ in dump()]


def shot(name):
    with open(f"{OUT}/{name}.png", "wb") as f:
        f.write(subprocess.run(["adb", "exec-out", "screencap", "-p"], capture_output=True).stdout)


def tap(label, scroll=4, exact=False):
    for i in range(scroll + 1):
        for t, x, y in dump():
            if (t == label) if exact else (label.lower() in t.lower()):
                adb("shell", "input", "tap", str(x), str(y))
                time.sleep(1.5)
                return True
        if i < scroll:
            adb("shell", "input", "swipe", "540", "1700", "540", "700", "300")
            time.sleep(0.8)
    return False


def back():
    adb("shell", "input", "keyevent", "4")
    time.sleep(1)


def step(name, ok, detail=""):
    results.append(ok)
    print(f"{'PASS' if ok else 'FAIL'}  {name}  {detail}", flush=True)


def expect(name, needles, shot_name=None):
    seen = texts()
    ok = all(any(n.lower() in t.lower() for t in seen) for n in needles)
    if shot_name:
        shot(shot_name)
    step(name, ok, f"expected={needles} visible={seen[:25]}")
    return ok


NEW_APK = os.environ.get("APK", "apk/app-debug.apk")
BASE_APK = os.environ.get("BASE_APK", "")  # the APK from main, for the update test


def onboard():
    """Dismiss the permission dialog, then press the forward button on every page; when a page does
    not change (a choice is required first), pick an option and try again. Never press Back here."""
    adb("shell", "pm", "grant", PKG, "android.permission.POST_NOTIFICATIONS")
    adb("shell", "am", "force-stop", PKG)
    adb("shell", "monkey", "-p", PKG, "-c", "android.intent.category.LAUNCHER", "1")
    time.sleep(6)
    prev = None
    for _ in range(30):
        seen = texts()
        if "Explore" in seen and "Practice" in seen:
            break
        if "WordNest" in seen and "Gmail" in seen:  # fell back to the launcher: reopen the app
            adb("shell", "monkey", "-p", PKG, "-c", "android.intent.category.LAUNCHER", "1")
            time.sleep(4)
            continue
        if tap("Allow", scroll=0, exact=True):
            continue
        stalled = seen == prev
        prev = seen
        labels = ("Get started", "Next", "Continue", "Finish", "Done")
        if stalled:
            labels = ("Beginner", "5 words a day", "English") + labels
        for label in labels:
            if tap(label, scroll=0):
                break
        else:
            tap("Skip", scroll=0)
    return "Explore" in texts() and "Practice" in texts()


def learned_count():
    for t in texts():
        m = re.match(r"(\d+) of \d+ words today", t)
        if m:
            return int(m.group(1))
    return -1


def log_line(prefix, seconds=120):
    """Waits for a WordNest log line starting with prefix and returns it."""
    end = time.time() + seconds
    while time.time() < end:
        for line in adb("logcat", "-d", "-s", "WordNest:*").splitlines():
            if prefix in line:
                return line
        time.sleep(3)
    return ""


# ---- Airplane mode: everything below runs with no network at all ----
step("airplane mode is on", adb("shell", "settings", "get", "global", "airplane_mode_on").strip() == "1")

# ---- Update test: install the APK from main, make some progress, install this APK over it ----
if BASE_APK and os.path.exists(BASE_APK):
    adb("uninstall", PKG)
    adb("install", BASE_APK)
    step("update test: old version onboarded", onboard())
    time.sleep(4)
    tap("Mark as learned", scroll=0)
    time.sleep(2)
    before_count = learned_count()
    before_words = [t for t in texts() if t not in ("Mark as learned",)][:12]
    print("update test, before:", before_count, before_words, flush=True)
    r = subprocess.run(["adb", "install", "-r", NEW_APK], capture_output=True)
    out = (r.stdout + r.stderr).decode("utf-8", "replace")
    step("update test: new APK installs over the old one", "Success" in out, out[-300:])
    if "Success" not in out:
        # Never carry on with the old build installed: the rest of the tour must test this APK.
        adb("uninstall", PKG)
        adb("install", NEW_APK)
    adb("shell", "monkey", "-p", PKG, "-c", "android.intent.category.LAUNCHER", "1")
    time.sleep(10)
    seen = texts()
    step("update test: no onboarding after the update", "Explore" in seen and "Skip" not in seen, f"visible={seen[:15]}")
    after_count = learned_count()
    step("update test: learned progress kept", before_count >= 1 and after_count == before_count,
         f"before={before_count} after={after_count}")
    word = next((t for t in before_words if re.fullmatch(r"[A-Z][a-z]+( [a-z]+)*", t) and t not in ("Explore", "Practice", "Settings", "WordNest")), None)
    step("update test: today's words kept", word is not None and word in texts(), f"word={word} visible={texts()[:15]}")
    adb("shell", "pm", "clear", PKG)  # start the fresh-install tour from empty data
else:
    print("no BASE_APK: update test skipped", flush=True)

adb("logcat", "-c")
step("onboarding completes to Home", onboard())
shot("01_first_launch")
time.sleep(3)
expect("Home shows today's words", ["Today's words"], "02_home")

# ---- The whole vocabulary database loads offline (fresh install, airplane mode) ----
def asset_rows(name):
    import gzip
    with gzip.open(f"app/src/main/assets/seed/{name}", "rt", encoding="utf-8") as f:
        return sum(1 for line in f if line.strip()) - 1


import json
expected = {
    "wordnet": asset_rows("wordnet_words.tsv.gz"),
    "phrases": asset_rows("phrases.tsv.gz"),
    "wiktionary": asset_rows("wiktionary_words.tsv.gz"),
}
expected["words"] = len(json.load(open("app/src/main/assets/seed/seed_words.json"))) + sum(expected.values())
line = log_line("seed counts", seconds=240)
got = dict(re.findall(r"(\w+)=(\d+)", line.split("seed counts", 1)[-1]))
step("offline: full vocabulary database loaded", all(int(got.get(k, -1)) == v for k, v in expected.items()),
     f"expected={expected} got={got}")


def pixel_brightness(x=None, y=None):
    """Median brightness of the window background: points in the left margin, which no card
    covers, so the reading does not depend on what Home shows that day."""
    # A system "isn't responding" dialog dims the whole screen by 60% (246 reads as 98); dump()
    # dismisses it, so read the screen through dump() first.
    seen = [t for t, _, _ in dump()]
    print("  brightness read on:", seen[:8], flush=True)
    if x is None:
        vals = sorted(one_pixel(8, yy) for yy in (500, 800, 1100, 1400, 1700, 2000))
        return vals[len(vals) // 2]
    return one_pixel(x, y)


def one_pixel(x, y):
    """Average RGB of one screen pixel, read from a raw screencap (no image library needed)."""
    raw = subprocess.run(["adb", "exec-out", "screencap"], capture_output=True).stdout
    if len(raw) < 16:
        return -1
    w, h = struct.unpack("<II", raw[:8])
    header = len(raw) - w * h * 4
    off = header + (min(y, h - 1) * w + min(x, w - 1)) * 4
    r, g, b = raw[off], raw[off + 1], raw[off + 2]
    return (r + g + b) // 3


def go_home():
    """Press Back until the bottom navigation is visible (never leaving the app), then open Home."""
    for _ in range(5):
        seen = texts()
        if "Explore" in seen and "Practice" in seen:
            break
        back()
    tap("Home", scroll=0, exact=True)


def crash_log():
    return adb("logcat", "-d", "-b", "crash")[-3000:]


# ---- tabs, including the reported bug: Home did nothing when tapped from Explore ----
for tab, needle, shot_name in (("Explore", "Explore", "03_explore"), ("Home", "Today's words", "03b_home_from_explore"),
                               ("Practice", "Practice", "04_practice"), ("Home", "Today's words", "04b_home_from_practice"),
                               ("My Words", "My Words", "05_my_words"), ("Progress", "Progress", "06_progress"),
                               ("Home", "Today's words", "07_home_again")):
    step(f"tab {tab} opens", tap(tab, scroll=0, exact=True))
    expect(f"tab {tab} content", [needle], shot_name)
# Explore -> category -> Home tab must also land on Home
tap("Explore", scroll=0, exact=True)
step("open a category", tap("Everyday English"))
expect("category has a quiz button", ["Quiz on this topic"], "12_category")
back()
step("Explore -> Home after a category", tap("Home", scroll=0, exact=True))
expect("Home after category", ["Today's words"])

# ---- Settings: one gear button, no bell or language icons ----
adb("logcat", "-c")
seen = texts()
step("no bell / language icons on Home", "Notifications" not in seen and "App language" not in seen, f"visible={seen[:20]}")
step("Home: tap Settings", tap("Settings", scroll=0, exact=True))
expect("Settings opens", ["English level", "Theme"], "20_settings")
step("Settings: tap a reminder to change its time", tap("Morning word", scroll=3))
time.sleep(1)
expect("reminder time picker opens", ["Reminder time"], "20b_reminder_time")
tap("Cancel", scroll=0, exact=True)
time.sleep(1)
step("Settings: Refer a friend opens the share sheet", tap("Refer a friend", scroll=4))
time.sleep(2)
# Close the share sheet. It can open late, so keep pressing Back until Settings is visible again.
for _ in range(4):
    if "Refer a friend" in texts():
        break
    adb("shell", "input", "keyevent", "4")
    time.sleep(2)
expect("Settings lists Explore more apps", ["Explore more apps"], "20c_settings_more")
step("Settings has a back button", tap("Back", scroll=0, exact=True))
expect("Back returns to Home", ["Today's words"])
step("no crash in settings round trip", "FATAL" not in crash_log(), crash_log())


def set_theme(label):
    tap("Settings", scroll=0, exact=True)
    tap("Theme", scroll=2)
    ok = tap(label, scroll=0, exact=True)
    time.sleep(1.5)
    back()
    time.sleep(1.5)
    return ok


# ---- Theme: the reported bug was Light looking inverted when the phone is in dark mode ----
adb("shell", "cmd", "uimode", "night", "yes")
time.sleep(3)
step("set Light while phone is dark", set_theme("Light"))
b = pixel_brightness()
shot("21_light_on_dark_phone")
step("Light theme stays light on a dark phone", b > 200, f"brightness={b}")
step("set Dark", set_theme("Dark"))
b = pixel_brightness()
shot("22_dark")
step("Dark theme is dark", 0 <= b < 70, f"brightness={b}")
step("set System default while phone is dark", set_theme("System default"))
b = pixel_brightness()
shot("23_system_dark")
step("System default follows dark phone", 0 <= b < 70, f"brightness={b}")
adb("shell", "cmd", "uimode", "night", "no")
time.sleep(3)
b = pixel_brightness()
shot("24_system_light")
step("System default follows light phone", b > 200, f"brightness={b}")
set_theme("Light")
step("no crash after theme switching", "FATAL" not in crash_log(), crash_log())

# ---- Today's words pager, quiz, flashcards ----
go_home()
first = texts()
adb("shell", "input", "swipe", "900", "900", "200", "900", "250")
time.sleep(1.5)
shot("25_second_word")
step("swiping shows the next word", texts() != first)

go_home()
step("open today's quiz", tap("Daily Quiz", scroll=3, exact=True))
time.sleep(3)
expect("quiz shows a question", ["Question 1 of"], "26_quiz")
seen = dump()
options = [n for n in seen if n[2] > 700 and n[0] not in ("Back",) and not n[0].startswith("Question")]
if options:
    adb("shell", "input", "tap", str(options[0][1]), str(options[0][2]))
    time.sleep(1.5)
expect("answer shows explanation and Next", ["Next"], "27_quiz_answered")
back()

go_home()
step("open Flashcards", tap("Flashcards", scroll=6, exact=True))
time.sleep(2)
expect("flashcards show the two answers", ["I knew it", "New to me"], "28_flashcards")
tap("Tap to flip", scroll=0)
time.sleep(1)
shot("29_flashcard_back")
step("I knew it moves to the next card", tap("I knew it", scroll=0, exact=True) and wait_card_two())  # noqa
back()

# ---- Picture words ----
go_home()
step("open Picture words", tap("Picture words", scroll=8))
expect("Picture words content", ["Picture quiz"], "11_visual")
back()

# ---- every game opens ----
go_home()
step("open Word Games", tap("Word Games", scroll=8, exact=True))
expect("Games hub lists games", ["Which word fits"], "13_games_hub")
GAMES = ("Which word fits", "True or false", "Word Match", "Synonym Challenge", "Antonym Battle", "Odd one out",
         "Fill the gap", "Spelling Bee", "Missing Letters", "Word Scramble", "Guess the Word", "Idiom meaning",
         "Finish the phrasal verb", "Rapid Fire", "Word Puzzle", "Name the picture")
def on_games_hub():
    seen = texts()
    return any(g in seen for g in GAMES) and not any(t.startswith("Question ") for t in seen)


for i, game in enumerate(GAMES):
    if not on_games_hub():
        # A back press too many (for example one that only closed the keyboard) left the hub.
        go_home()
        tap("Word Games", scroll=8, exact=True)
    if tap(game, scroll=8, exact=True):
        time.sleep(2.5)
        seen = texts()
        crashed = "has stopped" in " ".join(seen) or "keeps stopping" in " ".join(seen)
        enough = not any("enough words" in t for t in seen)
        shot(f"14_game_{i + 1:02d}_{game.replace(' ', '_')}")
        step(f"game {game} opens with content", not crashed and enough and len(seen) > 3, f"visible={seen[:15]}")
        back()
        time.sleep(1)
        if "Which word fits" not in texts() and "Word Puzzle" not in texts():
            back()
    else:
        step(f"game {game} found in hub", False)

APK = os.environ.get("APK", "apk/app-debug.apk")


def launch():
    adb("shell", "monkey", "-p", PKG, "-c", "android.intent.category.LAUNCHER", "1")
    time.sleep(7)


def wait_for(pred, seconds=25):
    """Polls the UI: a cold start after an APK update can take longer than the fixed 7 s launch wait."""
    end = time.time() + seconds
    while time.time() < end:
        if pred():
            return True
        time.sleep(2)
    return pred()


def on_home_without_onboarding():
    seen = texts()
    return "Explore" in seen and "Practice" in seen and "Skip" not in seen and "Next" not in seen


def datastore_text():
    raw = subprocess.run(["adb", "exec-out", "run-as", PKG, "cat", "files/datastore/wordnest_settings.preferences_pb"],
                         capture_output=True).stdout
    return raw.decode("latin-1")


def persistence_regression():
    """Regression: onboarding shows once; learned words, XP and settings survive every kind of restart."""
    go_home()

    def learned_today():
        for t in texts():
            m = re.match(r"(\d+) of \d+ words today", t)
            if m:
                return int(m.group(1))
        return -1

    start_count = learned_today()
    step("mark word of the day as learned", tap("Mark as learned", scroll=0))
    time.sleep(1.5)
    learned = learned_today()
    before = texts()
    step("learned count goes up by one", learned == start_count + 1, f"before={start_count} after={learned} visible={before[:20]}")
    stored = datastore_text()
    step("DataStore has onboarding_complete", "onboarding_complete" in stored, repr(stored[:200]))
    restarts = {
        "force-stop": lambda: adb("shell", "am", "force-stop", PKG),
        "process death": lambda: (adb("shell", "input", "keyevent", "3"), time.sleep(1), adb("shell", "am", "kill", PKG)),
        "APK update (install -r)": lambda: adb("install", "-r", APK),
    }
    for name, action in restarts.items():
        action()
        time.sleep(2)
        launch()
        shot(f"30_after_{name.split()[0]}")
        step(f"after {name}: Home opens directly (no onboarding)", on_home_without_onboarding(), f"visible={texts()[:15]}")
        step(f"after {name}: learned progress kept", wait_for(lambda: learned_today() == learned), f"visible={texts()[:30]}")
    # Device restart.
    adb("reboot")
    time.sleep(20)
    subprocess.run(["adb", "wait-for-device"], capture_output=True, timeout=300)
    for _ in range(90):
        if adb("shell", "getprop", "sys.boot_completed").strip() == "1":
            break
        time.sleep(3)
    time.sleep(15)
    adb("shell", "input", "keyevent", "82")
    launch()
    shot("31_after_device_restart")
    step("after device restart: Home opens directly", on_home_without_onboarding(), f"visible={texts()[:15]}")
    step("after device restart: learned progress kept", wait_for(lambda: learned_today() == learned))
    # Settings persistence: change language, restart, check the stored value and that onboarding stays away.
    go_home()
    tap("Settings", scroll=0, exact=True)
    tap("App language", scroll=0)
    print("before choosing Tamil:", texts()[:20], flush=True)
    step("choose Tamil to test persistence", tap("தமிழ்", scroll=0))
    time.sleep(3)
    print("after choosing Tamil:", texts()[:20], flush=True)
    print("datastore after choosing Tamil:", repr(datastore_text()[:160]), flush=True)
    adb("shell", "am", "force-stop", PKG)
    time.sleep(2)
    launch()
    shot("32_tamil_after_restart")
    seen = texts()
    import gzip
    ta_file = "app/src/main/assets/translations/ta.tsv.gz"
    ta_rows = sum(1 for _ in gzip.open(ta_file, "rt", encoding="utf-8")) - 1 if os.path.exists(ta_file) else 0
    tl = log_line("translations ta rows=", seconds=120)
    m = re.search(r"rows=(\d+)", tl)
    step("offline: Tamil translations bundled and loaded", ta_rows > 0 and m is not None and int(m.group(1)) >= ta_rows,
         f"bundled={ta_rows} log={tl[-120:]}")
    step("Tamil language persisted and no onboarding", "Skip" not in seen and "Next" not in seen and re.search(r"language_code[^a-z]{0,6}ta(?![a-z])", datastore_text()) is not None,
         f"visible={seen[:15]}")


persistence_regression()

print("---- WordNest log ----")
wn_log = adb("logcat", "-d", "-s", "WordNest:*").splitlines()
print("\n".join(l for l in wn_log if "seed " in l or "Exception" in l or "Caused by" in l)[-6000:])
log = adb("logcat", "-d", "-b", "crash") + "".join(
    l + "\n" for l in adb("logcat", "-d", "*:E").splitlines() if PKG in l and "FATAL" in l)
step("no app crash in logcat", PKG not in log, log[:600])
print(f"\n{sum(results)}/{len(results)} steps passed")
sys.exit(0 if all(results) else 1)
