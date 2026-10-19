"""Release inbox interaction on LauncherVerify only; never edits phone data."""
import sys,time,json,re,subprocess,xml.etree.ElementTree as E
from pathlib import Path
from widget_probe import adb,dump as raw_dump,ADB,tap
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
    adb('shell','input','tap',str((x1+x2)//2),str((y1+y2)//2));time.sleep(.5)
def read_ids():
    root=E.fromstring(adb('shell','run-as','com.alexmollard.launcher','cat','shared_prefs/model_releases.xml'))
    return {x.text for n in root if n.get('name')=='read' for x in n}
def shot(name):Path('verification/screenshots/'+name+'.png').write_bytes(subprocess.check_output([ADB,'-s','emulator-5556','exec-out','screencap','-p']))
def inbox():
    for i in range(5):
        if any(n.get('content-desc')=='Open AI model releases' for n in dump().iter('node')):break
        adb('shell','input','swipe','500','1850','500','650','350')
    tap('Open AI model releases');dump()
adb('shell','am','force-stop','com.alexmollard.launcher')
adb('shell','am','start','-W','-a','android.intent.action.MAIN','-c','android.intent.category.HOME','-n','com.alexmollard.launcher/.MainActivity');dump()
adb('shell','input','swipe','100','1000','950','1000','350');dump()
inbox();ls=labels();assert 'Unread' in ls and 'All' in ls and 'NEW' in ls
shot('ai-inbox-polished')
root=E.fromstring(adb('shell','run-as','com.alexmollard.launcher','cat','shared_prefs/model_releases.xml'))
entries=json.loads(next(n.text for n in root if n.get('name')=='items'))
title=next(e['title'] for e in sorted(entries,key=lambda e:e.get('date',0),reverse=True) if e['title'] in ls)
before=read_ids();tap_text(title);time.sleep(2);assert read_ids()==before
adb('shell','input','keyevent','4');dump();tap_text('Mark read');after=read_ids();assert after>before
print('PASS opening article retains unread; explicit Mark read persists IDs',flush=True)
tap_text('All');assert title in labels()
tap('AI release options');assert 'Intelligence Index leaderboard' in labels();tap_text('Sources & coverage');dump();shot('ai-release-options')
tap('Close menu');tap('Close model releases')
