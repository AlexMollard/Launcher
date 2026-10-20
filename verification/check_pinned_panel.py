"""Pinned rail gestures and persistence on LauncherVerify; restore only fixture pin/hidden keys."""
import sys,time,re,json,subprocess,xml.etree.ElementTree as E
from pathlib import Path
from widget_probe import adb,dump as raw_dump,ADB,tap
PKG='com.alexmollard.launcher'
assert 'LauncherVerify' in adb('emu','avd','name')
def dump():
    for attempt in range(3):
        try:return raw_dump()
        except RuntimeError:
            if attempt==2:raise
            time.sleep(1)
def labels():return {n.get('text') or n.get('content-desc') for n in dump().iter('node')}
def prefs():return E.fromstring(adb('shell','run-as',PKG,'cat','shared_prefs/launcher.xml'))
def value(key):return next((n.text for n in prefs() if n.get('name')==key),None)
def set_fixture(values):
    adb('shell','am','force-stop',PKG);root=prefs()
    for key,text in values.items():
        for n in list(root):
            if n.get('name')==key:root.remove(n)
        if text is not None:E.SubElement(root,'string',name=key).text=text
    data=E.tostring(root,encoding='utf-8',xml_declaration=True)
    subprocess.run([ADB,'-s','emulator-5556','exec-in','run-as',PKG,'tee','shared_prefs/launcher-test.xml'],input=data,stdout=subprocess.PIPE,stderr=subprocess.PIPE,check=True)
    adb('shell','run-as',PKG,'mv','shared_prefs/launcher-test.xml','shared_prefs/launcher.xml')
def home():
    adb('shell','am','start','-W','-a','android.intent.action.MAIN','-c','android.intent.category.HOME','-n',PKG+'/.MainActivity');time.sleep(2);dump()
def swipe(x,y,xx,yy,ms=300):adb('shell','input','swipe',str(x),str(y),str(xx),str(yy),str(ms));dump()
def open_pins():
    home();swipe(920,1000,240,1000);assert 'Pins' in labels()
def bounds(text):
    n=next(n for n in dump().iter('node') if n.get('text')==text)
    return list(map(int,re.findall(r'\d+',n.get('bounds'))))
def long_text(text):
    x1,y1,x2,y2=bounds(text);x=(x1+x2)//2;y=(y1+y2)//2
    adb('shell','input','swipe',str(x),str(y),str(x),str(y),'700');dump()
def shot(name):Path('verification/screenshots/'+name+'.png').write_bytes(subprocess.check_output([ADB,'-s','emulator-5556','exec-out','screencap','-p']))
original={key:value(key) for key in ['recentsPins','hiddenRecents']}
font=adb('shell','settings','get','system','font_scale')
components=re.findall(r'^\s*([a-z][^\s/]+/[^\s]+)\s*$',adb('shell','cmd','package','query-activities','--brief','-a','android.intent.action.MAIN','-c','android.intent.category.LAUNCHER'),re.M)
ids=[]
for component in components:
    package,cls=component.split('/',1)
    if package==PKG:continue
    ids.append(package+'/'+(package+cls if cls.startswith('.') else cls))
ids=ids[:12];assert len(ids)==12
try:
    if '--remaining' not in sys.argv:
        set_fixture({'recentsPins':json.dumps(ids),'hiddenRecents':'[]'});home()
        adb('shell','input','motionevent','DOWN','900','1000')
        adb('shell','input','motionevent','MOVE','680','1000');time.sleep(.2)
        partial=bounds('Pins')[0];shot('pins-follow-finger')
        adb('shell','input','motionevent','UP','680','1000');dump();assert 'Pins' in labels()
        full=bounds('Pins')[0];assert partial>full+100,(partial,full)
        shot('pinned-right-panel');print('PASS panel follows finger before release',flush=True)
        swipe(740,1200,1060,1200);assert 'Pins' not in labels()
        open_pins();adb('shell','input','tap','180','1000');dump();assert 'Pins' not in labels()
        open_pins();adb('shell','input','keyevent','4');dump();assert 'Pins' not in labels()
        print('PASS swipe-right, outside tap and Back dismissal',flush=True)
        home();adb('shell','input','motionevent','DOWN','900','1000');adb('shell','input','motionevent','MOVE','860','1000');time.sleep(.3);adb('shell','input','motionevent','UP','860','1000');dump();assert 'Pins' not in labels()
        open_pins();assert json.loads(value('recentsPins'))==ids
        long_text('Chrome');tap('Hide from Recents');dump();assert 'Chrome' in labels();assert json.loads(value('recentsPins'))==ids
        assert any(x.startswith('com.android.chrome/') for x in json.loads(value('hiddenRecents')))
        long_text('Chrome');tap('Show in Recents');dump();assert json.loads(value('hiddenRecents'))==[]
        print('PASS saved pin order survives restart; hidden history is independent',flush=True)
        long_text('Chrome');assert 'Unpin from panel' in labels();tap('Unpin from panel');dump();assert 'Chrome' not in labels()
        tap('Pinned apps options');tap('Pin apps');dump();assert 'Apps' in labels()
        print('PASS panel app actions and pin-management entry',flush=True)
        home();swipe(850,1980,850,1100);assert 'Recents' in labels();assert 'Pinned apps' not in labels()
        tap('Recents options');assert 'Pin apps' not in labels();tap('Close menu')
        print('PASS Recents contains history only',flush=True)
    set_fixture({'recentsPins':json.dumps(ids)});open_pins();tap('Calendar');time.sleep(2)
    resumed=adb('shell','dumpsys','activity','activities')
    assert any('com.google.android.calendar' in line for line in resumed.splitlines() if 'ResumedActivity' in line)
    adb('shell','am','start','-W','-a','android.intent.action.MAIN','-n',PKG+'/.MainActivity');dump()
    assert 'Pins' not in labels(), 'Launching a pinned app must reset the panel'
    print('PASS pinned launch returns to Home with panel closed',flush=True)
    missing='example.uninstalled/example.uninstalled.MainActivity'
    set_fixture({'recentsPins':json.dumps(ids[:11]+[missing])});open_pins()
    tap('Pinned apps options');assert 'Remove example.uninstalled' in labels()
    tap('Remove example.uninstalled');dump();assert json.loads(value('recentsPins'))==ids[:11]
    tap('Close menu');print('PASS unavailable pin can be removed without dropping valid pins',flush=True)
    # Restore 12 fixture pins for scroll/large-font verification.
    set_fixture({'recentsPins':json.dumps(ids)});open_pins()
    swipe(850,1700,850,650);assert 'Pins' in labels()
    adb('shell','settings','put','system','font_scale','2.0');time.sleep(2);home();open_pins();shot('pins-font-200')
    for _ in range(3):swipe(850,1800,850,650)
    assert 'Pins' in labels() and 'Phone' in labels();shot('pins-font-200-scrolled')
    print('PASS all 12 pins remain scrollable at 200 percent font',flush=True)
finally:
    adb('shell','input','motionevent','UP','860','1000')
    if font=='null':adb('shell','settings','delete','system','font_scale')
    else:adb('shell','settings','put','system','font_scale',font)
    set_fixture(original)
    assert all(value(k)==v for k,v in original.items())
    assert adb('shell','settings','get','system','font_scale')==font
    home();print('PASS restored original pin/hidden keys and font scale',flush=True)
