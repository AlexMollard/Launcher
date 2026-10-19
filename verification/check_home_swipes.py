"""Verify Space is on the left, follows touch, and Home down opens the native shade."""
from pathlib import Path
import re, subprocess, time
from widget_probe import ADB, adb, dump
assert 'LauncherVerify' in adb('emu','avd','name')

def home():
    adb('shell','am','start','-W','-a','android.intent.action.MAIN','-c','android.intent.category.HOME','-n','com.alexmollard.launcher/.MainActivity');dump()

def close_x():
    ns=[n for n in dump().iter('node') if n.get('content-desc')=='Home']
    return int(re.findall(r'\d+',ns[0].get('bounds'))[0]) if ns else None

def move(first,last):
    for x in range(first,last,60 if last>first else -60):adb('shell','input','motionevent','MOVE',str(x),'1000')
    adb('shell','input','motionevent','MOVE',str(last),'1000')

def shot(name):
    Path('verification/screenshots/'+name+'.png').write_bytes(subprocess.check_output([ADB,'-s','emulator-5556','exec-out','screencap','-p']))

home()
adb('shell','input','swipe','850','1000','200','1000','300')
assert close_x() is None,'Home left must remain unassigned'
adb('shell','input','motionevent','DOWN','100','1000')
try:
    move(100,950)
    x=close_x();assert x is not None and 500<x<850,('Space should be partway in from the left',x)
    shot('space-opening-held')
finally:adb('shell','input','motionevent','UP','950','1000')
x0=close_x();assert x0 is not None and x0>900
print('PASS right swipe reveals Space before release and settles open',flush=True)
adb('shell','input','motionevent','DOWN','850','1000')
try:
    move(850,250)
    x=close_x();assert x is not None and 550<x0-x<650,('Space closing should follow finger',x0,x)
    shot('space-closing-held')
finally:adb('shell','input','motionevent','UP','250','1000')
assert close_x() is None
print('PASS left drag tracks finger and closes Space',flush=True)
adb('shell','input','swipe','500','700','500','1300','350')
time.sleep(1)
focus='\n'.join(line for line in adb('shell','dumpsys','window').splitlines() if 'mCurrentFocus=' in line)
assert 'NotificationShade' in focus, focus
print('PASS Home down opens native notification shade',flush=True)
adb('shell','input','keyevent','4');home()
