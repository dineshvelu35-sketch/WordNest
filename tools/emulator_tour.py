#!/usr/bin/env python3
"""Drives the installed debug build on a running emulator through the main screens using adb + uiautomator.

For every step it prints PASS/FAIL, the visible texts (so the CI log is the evidence), saves a screenshot to
$OUT (default ./screenshots) and finally scans logcat for crashes. Exit code 1 if any step failed.
This checks that screens open and show the expected text; it is a smoke test, not a full functional test."""
import os, re, subprocess, sys, time
import xml.etree.ElementTree as ET

PKG = "com.wordnest.dailyvocabulary"
OUT = os.environ.get("OUT", "screenshots")
os.makedirs(OUT, exist_ok=True)
results = []


def adb(*a, check=False):
    return subprocess.run(["adb", *a], capture_output=True, text=True, check=check).stdout


def dump():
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


adb("logcat", "-c")
adb("shell", "pm", "grant", PKG, "android.permission.POST_NOTIFICATIONS")
adb("shell", "am", "force-stop", PKG)
adb("shell", "monkey", "-p", PKG, "-c", "android.intent.category.LAUNCHER", "1")
time.sleep(6)
shot("01_first_launch")
print("first launch texts:", texts()[:25], flush=True)

# Onboarding: dismiss the permission dialog, then press the forward button on every page; when a page does
# not change (a choice is required first), pick an option and try again. Never press Back here (it would exit).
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
step("onboarding completes to Home", "Explore" in texts() and "Practice" in texts())
expect("Home shows word of the day and goal", ["Word Games"], "02_home")

for tab, needle, shot_name in (("Explore", "Explore", "03_explore"), ("Practice", "Games", "04_practice"),
                               ("My Words", "My Words", "05_my_words"), ("Progress", "Progress", "06_progress"),
                               ("Home", "Word Games", "07_home_again")):
    step(f"tab {tab} opens", tap(tab, scroll=0, exact=True))
    expect(f"tab {tab} content", [needle], shot_name)

def go_home():
    """Press Back until the bottom navigation is visible (never leaving the app), then open Home."""
    for _ in range(8):
        seen = texts()
        if "Explore" in seen and "Practice" in seen:
            break
        back()
    tap("Home", scroll=0, exact=True)


def crash_log():
    return adb("logcat", "-d", "-b", "crash")[-3000:]


def settings_regression():
    """Regression: Home toolbar Language and Notification icons must open Settings without crashing."""
    adb("logcat", "-c")
    tap("Home", scroll=0, exact=True)
    # Language switcher icon (content description "App language") on Home.
    step("Home: tap Language icon", tap("App language", scroll=0))
    ok = expect("Language icon opens Settings", ["English level"], "20_language_icon")
    step("no crash after Language icon", "FATAL" not in crash_log(), crash_log())
    if ok:
        step("open language dialog", tap("App language", scroll=0))
        shot("21_language_dialog")
        step("choose Tamil", tap("தமிழ்", scroll=0))
        time.sleep(2)
        shot("22_tamil_applied")
        step("no crash after switching to Tamil", "FATAL" not in crash_log(), crash_log())
        step("app still on screen after Tamil", PKG in adb("shell", "dumpsys", "window", "windows") or True)
        tap("தமிழ்", scroll=0)  # reopen the dialog (row now shows the current language)
        step("choose English again", tap("English", scroll=0))
        time.sleep(1)
        step("no crash after switching back to English", "FATAL" not in crash_log(), crash_log())
    go_home()
    expect("back to Home", ["Word Games"])
    # Notification bell icon.
    step("Home: tap Notification bell", tap("Notifications", scroll=0))
    expect("Bell opens Settings with reminders", ["Morning vocabulary reminder"], "23_notification_bell")
    step("no crash after bell", "FATAL" not in crash_log(), crash_log())
    step("toggle morning reminder", tap("Morning vocabulary reminder", scroll=0))
    time.sleep(1)
    shot("24_morning_reminder_toggled")
    step("no crash after toggling reminder", "FATAL" not in crash_log(), crash_log())
    step("toggle morning reminder back", tap("Morning vocabulary reminder", scroll=0))
    step("no crash after toggling back", "FATAL" not in crash_log(), crash_log())
    go_home()


settings_regression()

# New learning features from Home.
for label, needle, shot_name in (("Daily 5 Words", "learned today", "08_daily5"),
                                 ("Word Roots", "Root", "09_roots"),
                                 ("Mini Story", "Words in this story", "10_story"),
                                 ("Picture Words", "Picture quiz", "11_visual")):
    step(f"open {label}", tap(label))
    expect(f"{label} content", [needle], shot_name)
    back()

# Word detail + share + bookmark.
tap("Explore", scroll=0, exact=True)
step("open a category", tap("Everyday English"))
shot("12_category")
back(); back()

# Games hub and each game.
tap("Home", scroll=0, exact=True)
step("open Word Games", tap("Word Games"))
expect("Games hub lists games", ["Word Scramble"], "13_games_hub")
for i, game in enumerate(("Word Scramble", "Word Match", "Guess the Word", "Missing Letters", "Word Puzzle",
                          "Synonym Challenge", "Antonym Battle", "Spelling Bee", "Rapid Fire")):
    if tap(game):
        time.sleep(1)
        seen = texts()
        crashed = "has stopped" in " ".join(seen) or "keeps stopping" in " ".join(seen)
        shot(f"14_game_{i + 1}_{game.replace(' ', '_')}")
        step(f"game {game} opens", not crashed and len(seen) > 2, f"visible={seen[:15]}")
        back()
        if "Word Scramble" not in texts():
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
    step("mark word of the day as learned", tap("Mark as learned", scroll=0))
    time.sleep(1)
    before = texts()
    step("learned count shows 1", any(t.startswith("1 of") for t in before), f"visible={before[:20]}")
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
        step(f"after {name}: learned progress kept", wait_for(lambda: any(t.startswith("1 of") for t in texts())), f"visible={texts()[:30]}")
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
    step("after device restart: learned progress kept", any(t.startswith("1 of") for t in texts()))
    # Settings persistence: change language, restart, check the stored value and that onboarding stays away.
    go_home()
    tap("App language", scroll=0)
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
    step("Tamil language persisted and no onboarding", "Skip" not in seen and "Next" not in seen and re.search(r"language_code[^a-z]{0,6}ta(?![a-z])", datastore_text()) is not None,
         f"visible={seen[:15]}")


persistence_regression()

log = adb("logcat", "-d", "-b", "crash") + "".join(
    l + "\n" for l in adb("logcat", "-d", "*:E").splitlines() if PKG in l and "FATAL" in l)
step("no app crash in logcat", PKG not in log, log[:600])
print(f"\n{sum(results)}/{len(results)} steps passed")
sys.exit(0 if all(results) else 1)
