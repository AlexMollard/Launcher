"""Layout matrix on LauncherVerify. No app data changes; restore display settings."""
import sys,time,re,json,subprocess
from pathlib import Path
from widget_probe import adb,ADB,dump as raw_dump
PKG='com.alexmollard.launcher'
assert 'LauncherVerify' in adb('emu','avd','name')
OUT=Path('verification/screenshots');OUT.mkdir(exist_ok=True)
original={k:adb('shell','settings','get','system',k) for k in ['font_scale','user_rotation','accelerometer_rotation']}
density=adb('shell','wm','density')
results=[]
last_tree=None
def dump():
    global last_tree
    for attempt in range(3):
        try:
            last_tree=raw_dump()
            return last_tree
        except RuntimeError:
            if attempt==2:raise
            time.sleep(1)
def bounds(n):return list(map(int,re.findall(r'\d+',n.get('bounds'))))
def matches(label):return [n for n in (last_tree if last_tree is not None else dump()).iter('node') if n.get('text')==label or n.get('content-desc')==label]
def size():
    display=adb('shell','dumpsys','window','displays')
    match=re.search(r'cur=(\d+)x(\d+)',display)
    assert match, 'Actual display dimensions unavailable'
    return tuple(map(int,match.groups()))

def swipe(x,y,xx,yy):adb('shell','input','swipe',str(x),str(y),str(xx),str(yy),'280');dump()
def scroll():
    w,h=size()
    frames=re.findall(r'type=ime frame=\[(-?\d+),(-?\d+)\]\[(-?\d+),(-?\d+)\][^\n]*? visible=true',adb('shell','dumpsys','window'))
    ime_top=min([int(frame[1]) for frame in frames if int(frame[1])>0]+[h])
    if ime_top<h:
        # Gesture inside the form's actual visible viewport, above the keyboard.
        start=ime_top-12;end=max(int(h*.1),start-int((ime_top-h*.1)*.8))
        adb('shell','input','swipe',str(w//2),str(start),str(w//2),str(end),'140');dump()
    else:swipe(w//2,int(h*.78),w//2,int(h*.36))
def find(label,scrollable=False):
    for attempt in range(9 if scrollable else 1):
        ns=matches(label)
        if ns:return ns[0]
        if scrollable:scroll()
    raise AssertionError('Missing '+label)
def tap(label,scrollable=False):
    x1,y1,x2,y2=bounds(find(label,scrollable));assert x2>x1 and y2>y1,label
    adb('shell','input','tap',str((x1+x2)//2),str((y1+y2)//2));dump()
def shot(name):
    (OUT/(name+'.png')).write_bytes(subprocess.check_output([ADB,'-s','emulator-5556','exec-out','screencap','-p']))
def home():
    adb('shell','am','force-stop',PKG)
    adb('shell','am','start','-W','-a','android.intent.action.MAIN','-c','android.intent.category.HOME','-n',PKG+'/.MainActivity');time.sleep(1);dump()
def space():
    home();w,h=size();swipe(int(w*.22),int(h*.45),int(w*.94),int(h*.45));find('Your space options')
def settings():
    home();w,h=size();adb('shell','input','swipe',str(w//2),str(h//2),str(w//2),str(h//2),'700');dump();tap('Launcher settings',True)
def apps():
    home();w,h=size();swipe(int(w*.26),int(h*.82),int(w*.26),int(h*.36));find('Apps')
def configure(font,override=None,landscape=False):
    adb('shell','wm','density',str(override) if override else 'reset')
    for k,v in [('font_scale',str(font)),('accelerometer_rotation','0'),('user_rotation','1' if landscape else '0')]:adb('shell','settings','put','system',k,v)
    time.sleep(1)
def passed(text):results.append(text);print('PASS '+text,flush=True)
def portrait(name,font,override=None):
    configure(font,override);home();shot(name+'-home')
    apps();shot(name+'-apps');tap('All apps');shot(name+'-all-apps')
    assert any(n.get('content-desc')=='Chrome' for n in dump().iter('node'))
    # Search keeps actual results in the keyboard-constrained viewport.
    tap('Find an app');adb('shell','input','text','Chrome');dump();find('Chrome');shot(name+'-app-search-ime')
    passed(name+' Apps/grid/search with keyboard')
    home();w,h=size();swipe(int(w*.77),int(h*.82),int(w*.77),int(h*.36));swipe(int(w*.8),int(h*.45),int(w*.2),int(h*.45));find('Recents');shot(name+'-recents')
    swipe(int(w*.24),int(h*.45),int(w*.87),int(h*.45));find('Apps')
    home();swipe(int(w*.85),int(h*.45),int(w*.22),int(h*.45));find('Pins');shot(name+'-pins')
    passed(name+' Recents, sideways paging and pinned panel')
    space();shot(name+'-space');tap('Your space options');tap('Arrange sections',True)
    shot(name+'-section-layout');find('Show Trams');find('Restore default layout',True);tap('Close menu')
    passed(name+' section names, controls, footer and dismissal reachable')
    space();tap('Your space options');tap('Add a task',True);tap('What needs doing?')
    shot(name+'-task-ime');find('Close menu');find('Cancel',True);tap('Close menu')
    passed(name+' task form remains scrollable with keyboard')
    settings();tap('Apps & gestures',True);shot(name+'-gestures');find('Hidden from Recents',True)
    passed(name+' gesture help and lower settings reachable')
    space();find('Open AI model releases',True);tap('Open AI model releases');shot(name+'-ai-inbox')
    find('AI release options',True);tap('AI release options');find('Intelligence Index leaderboard');tap('Close menu')
    passed(name+' AI inbox toolbar/options reachable')
try:
    if '--extras' in sys.argv:
        configure(1);apps();tap('All apps');x1,y1,x2,y2=bounds(find('Camera'))
        x=(x1+x2)//2;y=(y1+y2)//2;adb('shell','input','swipe',str(x),str(y),str(x),str(y),'700');dump();shot('audit-app-actions');find('App info',True)
        tap('Move to group',True);shot('audit-app-group');find('Other',True);tap('Back');tap('Choose dock slot',True);shot('audit-dock-slot-picker');find('Dock slot 5',True);tap('Close menu')
        home();w,h=size();swipe(int(w*.77),int(h*.82),int(w*.77),int(h*.36));swipe(int(w*.8),int(h*.45),int(w*.2),int(h*.45));find('Recents');shot('audit-stock-recents');tap('Recents options');shot('audit-recents-options');tap('Close menu')
        home();swipe(int(w*.85),int(h*.45),int(w*.22),int(h*.45));find('Pins');shot('audit-stock-pins');tap('Pinned apps options');shot('audit-pin-options');tap('Close menu')
        space();tap('Your space options');tap('Trams',True);shot('audit-tram-settings');tap('Close menu')
        space();tap('Your space options');tap('Proton',True);shot('audit-proton-options');tap('Close menu')
        passed('app actions, group/dock selectors, Recents/Pins options, tram and Proton menus')
    elif '--stock' in sys.argv:
        portrait('audit-stock',1)
        for category in ['Appearance','Weather','Your space','Apps & gestures','Reading sources','Saved stories']:
            settings();tap(category,True);shot('audit-settings-'+category.lower().replace(' ','-').replace('&','and'))
            if category=='Appearance':tap('Choose wallpaper');shot('audit-wallpapers');find('Choose your own photo',True);tap('Close menu')
            if category=='Weather':tap('Weather app');shot('audit-weather-picker');find('Automatic');tap('Close menu')
            if category=='Apps & gestures':tap('Hidden from Recents',True);shot('audit-hidden-picker');tap('Close menu')
            if category=='Reading sources':tap('Add a source',True);tap('Source name');shot('audit-source-ime');find('Add source',True);tap('Close menu')
            passed('stock '+category+' settings')
        space();tap('Your space options');tap('Add app widgets',True);shot('audit-widget-picker');find('Search apps or widgets');tap('Close menu')
        passed('stock widget picker')
    elif '--rotation' in sys.argv:
        configure(2,540,True);home();w,h=size();assert h>w, 'Launcher must stay portrait'
        apps();shot('audit-portrait-lock-apps');assert size()[1]>size()[0]
        settings();tap('Reading sources',True);tap('Add a source',True);tap('Source name')
        adb('shell','input','text','Sample');dump();assert find('Sample').get('focused')=='true'
        shot('audit-portrait-lock-source-ime');find('Close menu');find('Add source',True);tap('Close menu')
        assert size()[1]>size()[0], 'Settings must stay portrait with keyboard'
        passed('portrait lock and form focus with rotated-device setting and 200% text')
        home();assert size()[1]>size()[0]
    else:
        portrait('audit-font200',2)
        portrait('audit-320-font200',2,540)
finally:
    match=re.search(r'Override density: (\d+)',density);adb('shell','wm','density',match.group(1) if match else 'reset')
    for k,v in original.items():
        if v=='null':adb('shell','settings','delete','system',k)
        else:adb('shell','settings','put','system',k,v)
    assert adb('shell','wm','density')==density
    for k,v in original.items():assert adb('shell','settings','get','system',k)==v
    home();print('RESTORED density/font/rotation with readback',flush=True)
    Path('verification/layout-audit-'+('extras' if '--extras' in sys.argv else 'stock' if '--stock' in sys.argv else 'rotation' if '--rotation' in sys.argv else 'large')+'.json').write_text(json.dumps(results,indent=2)+'\n',encoding='utf-8')
