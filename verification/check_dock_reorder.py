"""Five-slot dock drag/persistence regression on LauncherVerify only."""
import json,re,time,xml.etree.ElementTree as E
from widget_probe import adb,dump as raw_dump
def dump():
    for attempt in range(3):
        try:return raw_dump()
        except RuntimeError:
            if attempt==2:raise
            time.sleep(1)
assert 'LauncherVerify' in adb('emu','avd','name')
def saved():
    root=E.fromstring(adb('shell','run-as','com.alexmollard.launcher','cat','shared_prefs/launcher.xml'))
    return json.loads(root.find("string[@name='favourites']").text)
def home():
    adb('shell','am','start','-a','android.intent.action.MAIN','-c','android.intent.category.HOME','-n','com.alexmollard.launcher/.MainActivity');dump()
home()
before=saved();assert len(before)==5,'Prepare five favourites on this test emulator first'
icons=[]
for n in dump().iter('node'):
    bounds=list(map(int,re.findall(r'\d+',n.get('bounds',''))))
    if n.get('content-desc') and len(bounds)==4 and bounds[1]>2000:icons.append(bounds)
icons.sort();assert len(icons)==5
first,last=icons[0],icons[-1]
x=(first[0]+first[2])//2;end=(last[0]+last[2])//2;y=(first[1]+first[3])//2
adb('shell','input','motionevent','DOWN',str(x),str(y));time.sleep(.8)
adb('shell','input','motionevent','MOVE',str((x+end)//2),str(y))
adb('shell','input','motionevent','MOVE',str(end),str(y))
adb('shell','input','motionevent','UP',str(end),str(y));dump()
assert saved()==before[1:]+before[:1], 'Drag must save all five IDs in the new order'
adb('shell','am','force-stop','com.alexmollard.launcher');home()
assert saved()==before[1:]+before[:1]
assert not any(n.get('content-desc')=='Browse apps' for n in dump().iter('node'))
print('PASS five-slot drag, restart persistence and populated dock',flush=True)
