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
swipe(850,1980,850,1100)
assert 'Recents' in labels()
swipe(850,1000,200,1000)
assert 'Apps' in labels(), 'Left from Recents must open Apps'
swipe(200,1000,850,1000)
assert 'Recents' in labels(), 'Right from Apps must open Recents'
print('PASS both paging directions',flush=True)
swipe(850,1000,790,1000,600)
assert 'Recents' in labels(), 'Short slow drag should return to Recents'
swipe(850,1000,200,1000)
swipe(500,280,500,1500)
assert 'Apps' not in labels(), 'Swipe down must still close Apps'
print('PASS cancelled short page drag and vertical dismissal',flush=True)
home()
swipe(200,1980,200,1100)
assert 'Apps' in labels(), 'Home left-side swipe must open Apps directly'
swipe(200,1000,850,1000)
assert 'Recents' in labels()
home()
print('PASS direct Apps entry and paging back',flush=True)
