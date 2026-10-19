import subprocess, os, sys, re, time, uuid, xml.etree.ElementTree as ET
from pathlib import Path
ADB = str(Path(os.environ['LOCALAPPDATA']) / 'Android/Sdk/platform-tools/adb.exe')
def adb(*args):
    return subprocess.run([ADB, '-s', 'emulator-5556', *args], capture_output=True, check=False).stdout.decode('utf-8', errors='replace').strip()
def dump():
    time.sleep(0.8)
    path = '/sdcard/launcher-widget-' + uuid.uuid4().hex + '.xml'
    adb('shell','uiautomator','dump',path)
    raw = adb('shell','cat',path)
    adb('shell','rm','-f',path)
    if not raw.startswith('<?xml'): raise RuntimeError('Fresh UI dump unavailable; check competing instrumentation')
    return ET.fromstring(raw)
def nodes():
    tree=dump()
    for n in tree.iter('node'):
        if n.get('text') or n.get('content-desc'):
            print(n.get('text') or n.get('content-desc'), n.get('bounds'), 'enabled='+str(n.get('enabled')))
def tap(label, index=0):
    matches=[n for n in dump().iter('node') if n.get('text') == label or n.get('content-desc') == label]
    if len(matches)<=index: raise RuntimeError('Missing label: '+label)
    xy=list(map(int,re.findall(r'\d+',matches[index].get('bounds'))))
    print('Tap', label, xy)
    print(adb('shell','input','tap',str((xy[0]+xy[2])//2),str((xy[1]+xy[3])//2)))
if __name__=='__main__':
    action=sys.argv[1]
    if action=='nodes': nodes()
    elif action=='tap': tap(sys.argv[2],int(sys.argv[3]) if len(sys.argv)>3 else 0)
    elif action=='prefs': print(adb('shell','run-as','com.alexmollard.launcher','cat','shared_prefs/hosted_widgets.xml'))
    elif action=='shot':
        raw=subprocess.check_output([ADB,'-s','emulator-5556','exec-out','screencap','-p'])
        Path(sys.argv[2]).write_bytes(raw)
        print('Saved',sys.argv[2],len(raw),'bytes')
