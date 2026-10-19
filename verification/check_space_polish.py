"""Compact journey tabs and persistence on dedicated LauncherVerify; preserve content."""
import sys,time,re,xml.etree.ElementTree as E,subprocess
from pathlib import Path
from widget_probe import adb,dump as raw_dump,ADB
assert 'LauncherVerify' in adb('emu','avd','name')
def dump():
    for attempt in range(3):
        try:return raw_dump()
        except RuntimeError:
            if attempt==2:raise
            time.sleep(1)
def labels():return [n.get('text','') for n in dump().iter('node')]
def tap_text(text):
    n=next((n for n in dump().iter('node') if n.get('text')==text),None)
    assert n is not None, 'Missing text: '+text
    x1,y1,x2,y2=map(int,re.findall(r'\d+',n.get('bounds')))
    adb('shell','input','tap',str((x1+x2)//2),str((y1+y2)//2));time.sleep(.3)
def space():
    adb('shell','am','force-stop','com.alexmollard.launcher')
    adb('shell','am','start','-W','-a','android.intent.action.MAIN','-c','android.intent.category.HOME','-n','com.alexmollard.launcher/.MainActivity');dump()
    adb('shell','input','swipe','100','1000','950','1000','350');dump()
def shot(name):Path('verification/screenshots/'+name+'.png').write_bytes(subprocess.check_output([ADB,'-s','emulator-5556','exec-out','screencap','-p']))
space();tap_text('City');ls=labels();assert 'Stop 44 Example St' in ls and 'Stop 1 Flinders Street Station' not in ls
shot('space-compact-city')
tap_text('Home');ls=labels();assert 'Stop 1 Flinders Street Station' in ls and 'Stop 44 Example St' not in ls
space();ls=labels();assert 'Stop 1 Flinders Street Station' in ls and 'Stop 44 Example St' not in ls
for i in range(3):tap_text('City');tap_text('Home')
assert 'Stop 1 Flinders Street Station' in labels()
shot('space-compact-home')
print('PASS City/Home shows one journey, survives restart and repeated switching',flush=True)
tap_text('City')
