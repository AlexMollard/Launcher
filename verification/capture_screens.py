"""Capture settled native screens on the dedicated emulator after UI verification."""
from pathlib import Path
import subprocess
import time
from widget_probe import ADB, adb, dump, tap

assert 'LauncherVerify' in adb('emu','avd','name')
out = Path(__file__).parent / 'screenshots'
def shot(name):
    dump()  # Wait for a fresh idle snapshot so transition frames are not presented as the UI.
    time.sleep(.5)
    (out / (name + '.png')).write_bytes(subprocess.check_output([ADB,'-s','emulator-5556','exec-out','screencap','-p']))
def home():
    adb('shell','am','start','-W','-a','android.intent.action.MAIN','-c','android.intent.category.HOME','-n','com.alexmollard.launcher/.MainActivity')
    dump()
home()
shot('home')
adb('shell','input','swipe','200','1980','200','1000','320')
shot('apps')
home()
adb('shell','input','swipe','850','1980','850','1000','320')
shot('recents')
home()
adb('shell','input','swipe','850','1000','200','1000','320')
dump()
try:
    tap('Refresh stories')
    time.sleep(4)
except RuntimeError:
    pass
shot('space')
adb('shell','input','swipe','600','1960','600','750','500')
shot('reading')
print('Captured Home, Apps, Recents, Your space and reading detail from the running native APK.')
