"""Run the launcher UI checks on the dedicated disposable AVD, never the owner's phone."""
import argparse
import json
import os
from pathlib import Path
import re
import subprocess
import time
import uuid
import xml.etree.ElementTree as ET

PACKAGE = 'com.alexmollard.launcher'
parser = argparse.ArgumentParser()
parser.add_argument('--serial', default='emulator-5556')
args = parser.parse_args()
if not args.serial.startswith('emulator-'):
    raise SystemExit('These checks are restricted to an emulator.')
ADB = str(Path(os.environ['LOCALAPPDATA']) / 'Android/Sdk/platform-tools/adb.exe')
OUT = Path(__file__).parent / 'screenshots'
OUT.mkdir(exist_ok=True)

def raw(*parts):
    return subprocess.check_output([ADB, '-s', args.serial, *parts], timeout=25)

def adb(*parts):
    return raw(*parts).decode('utf-8', errors='replace').strip()

if 'LauncherVerify' not in adb('emu', 'avd', 'name'):
    raise SystemExit('Use the dedicated LauncherVerify AVD; another AVD may hold user data or other tests.')

def tree():
    name = '/sdcard/launcher-check-' + uuid.uuid4().hex + '.xml'
    adb('shell', 'uiautomator', 'dump', name)
    value = adb('shell', 'cat', name)
    adb('shell', 'rm', name)
    return ET.fromstring(value)

def find(label, snapshot=None):
    matches = [n for n in (snapshot if snapshot is not None else tree()).iter('node') if label in (n.get('text'), n.get('content-desc'))]
    if not matches:
        raise AssertionError('Missing UI label: ' + label)
    # Prefer an app's accessibility target over a search field containing the same text.
    return next((n for n in matches if n.get('content-desc') == label), matches[0])

def wait_for(label):
    for attempt in range(4):
        try:
            return find(label)
        except AssertionError:
            if attempt == 3:
                raise
            time.sleep(.6)

def tap(label):
    n = find(label)
    xy = list(map(int, re.findall(r'\d+', n.get('bounds', ''))))
    adb('shell', 'input', 'tap', str((xy[0] + xy[2]) // 2), str((xy[1] + xy[3]) // 2))
    time.sleep(.4)

def home():
    adb('shell', 'am', 'start', '-W', '-a', 'android.intent.action.MAIN', '-c', 'android.intent.category.HOME', '-n', PACKAGE + '/.MainActivity')
    for attempt in range(4):
        labels = [n.get('text', '') for n in tree().iter('node')]
        if any('°' in label or label == 'Set up weather' for label in labels):
            break
        if attempt == 3:
            raise AssertionError('Home weather affordance missing')
        time.sleep(.6)
    time.sleep(.5)

def swipe(x1,y1,x2,y2):
    adb('shell', 'input', 'swipe', str(x1),str(y1),str(x2),str(y2),'320')
    time.sleep(.6)

def shot(name):
    (OUT / (name + '.png')).write_bytes(raw('exec-out', 'screencap', '-p'))

results = []
home()
shot('home')
swipe(220, 1980, 220, 1000)
wait_for('Apps')
find('Find an app')
assert 'mInputShown=true' not in adb('shell','dumpsys','input_method')
results.append('Left upward gesture opens Apps without automatic keyboard')
shot('apps')
edit = next(n for n in tree().iter('node') if n.get('class') == 'android.widget.EditText')
xy = list(map(int,re.findall(r'\d+',edit.get('bounds'))))
adb('shell','input','tap',str((xy[0]+xy[2])//2),str((xy[1]+xy[3])//2))
adb('shell','input','text','Camera')
time.sleep(.5)
wait_for('Camera')
adb('shell','input','keyevent','KEYCODE_BACK')
tap('Camera')
resumed = '\n'.join(line for line in adb('shell','dumpsys','activity','activities').splitlines() if 'ResumedActivity' in line)
assert 'com.android.camera2' in resumed, resumed
time.sleep(1)
results.append('Explicit search and real Camera launching')
home()
swipe(850, 1980, 850, 1000)
swipe(850, 1000, 200, 1000)
wait_for('Recents')
wait_for('Camera')
shot('recents')
results.append('Swipe up then sideways opens Recents containing actual app launch')
home()
swipe(200, 1000, 850, 1000)
wait_for('Your space')
tap('Add task')
# Focus the actual text field rather than relying on a fixed dialog position.
edit = next(n for n in tree().iter('node') if n.get('class') == 'android.widget.EditText')
xy = list(map(int,re.findall(r'\d+',edit.get('bounds'))))
adb('shell','input','tap',str((xy[0]+xy[2])//2),str((xy[1]+xy[3])//2))
adb('shell','input','text','Launcher%stest%stask')
tap('Save')
find('Launcher test task')
shot('space')
results.append('Left horizontal gesture opens Your space; adding a task updates the screen')
home()
adb('shell','am','force-stop',PACKAGE)
home()
swipe(200, 1000, 850, 1000)
find('Launcher test task')
results.append('Task survives launcher process restart')
crash = adb('logcat','-b','crash','-d')
assert not re.search(r'Process: '+re.escape(PACKAGE)+r'[,\s]',crash)
results.append('No launcher fatal exception in crash buffer')
Path(__file__).with_name('ui-results.json').write_text(json.dumps(results,indent=2)+'\n',encoding='utf-8')
print('\n'.join('PASS ' + r for r in results))
