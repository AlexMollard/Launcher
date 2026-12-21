"""Recents/Apps paging regression on LauncherVerify only."""
from widget_probe import adb, dump as raw_dump
import time
def dump():
    for attempt in range(3):
        try: return raw_dump()
        except RuntimeError:
            if attempt == 2: raise
            time.sleep(1)
assert 'LauncherVerify' in adb('emu', 'avd', 'name')
def labels():
    return {n.get('text') for n in dump().iter('node')}
def home():
    adb('shell','am','start','-a','android.intent.action.MAIN','-c','android.intent.category.HOME','-n','com.alexmollard.launcher/.MainActivity')
    dump()
def swipe(x,y,endx,endy,ms=300):
    adb('shell','input','swipe',str(x),str(y),str(endx),str(endy),str(ms))
    dump()
home()
swipe(200,1980,200,1100)
assert 'Apps' in labels()
swipe(850,1000,200,1000)
assert 'Recents' in labels(), 'Left from Apps must open Recents'
swipe(200,1000,850,1000)
assert 'Apps' in labels(), 'Right from Recents must open Apps'
print('PASS both paging directions',flush=True)
swipe(850,1000,790,1000,600)
assert 'Apps' in labels(), 'Short slow drag should return to Apps'
swipe(850,1000,200,1000)
swipe(500,280,500,1500)
assert 'Recents' not in labels(), 'Swipe down must still close Recents'
print('PASS cancelled short page drag and vertical dismissal',flush=True)
home()
swipe(850,1980,850,1100);swipe(850,1000,200,1000)
assert 'Recents' in labels(), 'Swipe up then sideways must reach Recents'
swipe(200,1000,850,1000)
assert 'Apps' in labels()
home()
print('PASS direct Recents entry and paging back',flush=True)
