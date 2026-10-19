"""Exercise live drawer movement and list handoff only on the dedicated emulator."""
from pathlib import Path
import re, subprocess, time
from widget_probe import ADB, adb, dump
assert 'LauncherVerify' in adb('emu', 'avd', 'name')
out = Path(__file__).parent / 'screenshots'

def home():
    adb('shell','am','start','-W','-a','android.intent.action.MAIN','-c','android.intent.category.HOME','-n','com.alexmollard.launcher/.MainActivity')
    dump()

def title_y(title):
    found = [n for n in dump().iter('node') if n.get('text') == title]
    return int(re.findall(r'\d+', found[0].get('bounds'))[1]) if found else None

def move(x, first, last):
    step = 60 if last > first else -60
    for y in range(first + step, last, step):
        adb('shell','input','motionevent','MOVE',str(x),str(y))
    adb('shell','input','motionevent','MOVE',str(x),str(last))

def shot(name):
    (out / (name + '.png')).write_bytes(subprocess.check_output([ADB,'-s','emulator-5556','exec-out','screencap','-p']))

home()
adb('shell','input','motionevent','DOWN','200','1980')
try:
    move(200,1980,1380)
    y = title_y('Apps')
    assert y is not None and 1700 < y < 2100, ('No live opening',y)
    shot('drawer-opening-held')
    move(200,1380,1960)
finally:
    adb('shell','input','motionevent','UP','200','1960')
assert title_y('Apps') is None, 'Reversing the opening should return Home'
print('PASS visible before release; reversed opening cancels', flush=True)

adb('shell','input','swipe','200','1980','200','500','350')
y0=title_y('Apps'); assert y0 is not None and y0 < 300
# A normal list scroll keeps the drawer open. Downward motion first returns the list.
adb('shell','input','swipe','500','1800','500','1100','350')
assert title_y('Apps') == y0
adb('shell','input','motionevent','DOWN','500','1000')
try:
    move(500,1000,1100)
    assert title_y('Apps') == y0, 'Scrolled list should consume downward movement first'
finally:
    adb('shell','input','motionevent','UP','500','1100')
# The heading can close even when the app list is scrolled.
adb('shell','input','motionevent','DOWN','500','300')
try:
    move(500,300,1700)
    y=title_y('Apps')
    assert y is not None and 1250 < y-y0 < 1450, ('Downward movement must track the finger', y,y0)
    shot('drawer-closing-held')
finally:
    adb('shell','input','motionevent','UP','500','1700')
assert title_y('Apps') is None
print('PASS normal list scrolling; downward drag follows finger and closes',flush=True)

for x,title in [(200,'Apps'),(850,'Recents')]:
    adb('shell','input','swipe',str(x),'1980',str(x),'500','300')
    assert title_y(title) is not None, title + ' did not open'
    adb('shell','input','swipe','500','800','500','2000','300')
    assert title_y(title) is None, title + ' did not dismiss from the top of its list'
    print('PASS ' + title + ' opens and pulls down from the list',flush=True)
home()
