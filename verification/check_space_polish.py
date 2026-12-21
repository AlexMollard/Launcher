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
# Journeys come from the device's saved stops (first two), so no real stop is written into the repo.
import json
prefs={n.get('name'):n.text for n in E.fromstring(adb('shell','run-as','com.alexmollard.launcher','cat','shared_prefs/launcher.xml'))}
names=json.loads(prefs.get('tramNames') or '{}')
def tab(s):return names.get(f"{s['route']}:{s['number']}") or ('City' if s['destination']=='Flinders Street Station' else s['destination'])
a,b=json.loads(prefs['tramStops'])[:2]
space();tap_text(tab(a));ls=labels();assert a['name'] in ls and b['name'] not in ls
shot('space-compact-first')
tap_text(tab(b));ls=labels();assert b['name'] in ls and a['name'] not in ls
space();ls=labels();assert b['name'] in ls and a['name'] not in ls
for i in range(3):tap_text(tab(a));tap_text(tab(b))
assert b['name'] in labels()
shot('space-compact-second')
print('PASS journey tabs show one journey, survive restart and repeated switching',flush=True)
tap_text('City')
