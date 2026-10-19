"""Short flick regression on the dedicated emulator only."""
import time
from widget_probe import adb, dump
assert 'LauncherVerify' in adb('emu', 'avd', 'name')
def ui():
    for attempt in range(3):
        try: return dump()
        except RuntimeError:
            if attempt == 2: raise
            time.sleep(1)
def home():
    adb('shell','am','start','-a','android.intent.action.MAIN','-c','android.intent.category.HOME','-n','com.alexmollard.launcher/.MainActivity')
    ui()
def visible(title):
    return any(n.get('text') == title for n in ui().iter('node'))
for x,title in [(200,'Apps'),(850,'Recents')]:
    home()
    adb('shell','input','swipe',str(x),'1980',str(x),'1800','120')
    assert visible(title), title + ' short flick failed'
    print('PASS short flick opens ' + title, flush=True)
home()
adb('shell','input','motionevent','DOWN','200','1980')
adb('shell','input','motionevent','MOVE','200','1800')
time.sleep(.3)
adb('shell','input','motionevent','UP','200','1800')
assert not visible('Apps'), 'Paused short drag should close'
print('PASS paused short drag returns Home', flush=True)
