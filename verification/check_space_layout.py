"""Your space ordering/visibility regression on LauncherVerify only; preserve content."""
import json,time,xml.etree.ElementTree as E
from widget_probe import adb,tap,dump as raw_dump
assert 'LauncherVerify' in adb('emu','avd','name')
def dump():
    for attempt in range(3):
        try:return raw_dump()
        except RuntimeError:
            if attempt==2:raise
            time.sleep(1)
def prefs():
    root=E.fromstring(adb('shell','run-as','com.alexmollard.launcher','cat','shared_prefs/launcher.xml'))
    return {n.get('name'):n.text for n in root}
def home():
    adb('shell','am','start','-a','android.intent.action.MAIN','-c','android.intent.category.HOME','-n','com.alexmollard.launcher/.MainActivity');dump()
def space():
    home();adb('shell','input','swipe','100','1000','950','1000','350');dump()
def arrange():tap('Your space options');dump();tap('Arrange sections');dump()
space();arrange();tap('Restore default layout');dump()
before=prefs();tap('Move Worth a look up');dump();tap('Show Today');dump()
changed=prefs();assert json.loads(changed['spaceOrder'])[-2]=='news';assert 'tasks' in json.loads(changed['hiddenSpaceSections'])
tap('Close menu');dump();adb('shell','am','force-stop','com.alexmollard.launcher');space()
restarted=prefs();assert restarted['spaceOrder']==changed['spaceOrder'];assert restarted['hiddenSpaceSections']==changed['hiddenSpaceSections']
assert restarted.get('tasks')==before.get('tasks');assert restarted.get('tramStops')==before.get('tramStops')
print('PASS move/hide persists across restart without losing tasks or stops',flush=True)
arrange();tap('Restore default layout');dump()
for name in ['Trams','Calendar','Today','App widgets','Proton Mail','AI model releases','Worth a look']:
    tap('Show '+name)
dump();assert len(json.loads(prefs()['hiddenSpaceSections']))==7
tap('Close menu');dump();labels={n.get('text') or n.get('content-desc') for n in dump().iter('node')}
assert 'Your space options' in labels
assert not any(s in labels for s in ['Trams','Worth a look','AI model releases','Explore shader ideas'])
arrange();tap('Restore default layout');dump();tap('Close menu');dump()
assert json.loads(prefs()['hiddenSpaceSections'])==[]
print('PASS all-hidden view keeps management accessible; default layout restores content',flush=True)
home()
