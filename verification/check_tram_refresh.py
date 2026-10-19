"""Verify live tram refresh and provider countdown with the one-minute early buffer on LauncherVerify."""
import json,re,time,xml.etree.ElementTree as E
from widget_probe import adb,dump,tap
assert 'LauncherVerify' in adb('emu','avd','name')
adb('shell','am','start','-W','-a','android.intent.action.MAIN','-c','android.intent.category.HOME','-n','com.alexmollard.launcher/.MainActivity')
time.sleep(1)
if not any(n.get('content-desc')=='Your space options' for n in dump().iter('node')):
    adb('shell','input','swipe','100','1000','950','1000','350');time.sleep(2)
tap('Refresh tram departures');time.sleep(4)
labels=[n.get('text','') for n in dump().iter('node')]
assert 'Stop 44 Example St' in labels and 'Stop 1 Flinders Street Station' in labels
raw=E.fromstring(adb('shell','run-as','com.alexmollard.launcher','cat','shared_prefs/tram.xml'))
now=int(adb('shell','date','+%s'))*1000
expected=[]
for n in raw:
 if n.get('name','').startswith('departures:'):
  j=json.loads(n.text)
  arrivals=sorted(int(re.search(r'-?\d+',r['PredictedArrivalDateTime']).group()) for r in j['responseObject'] if str(r.get('RouteNo'))=='99')
  expected += ['Due' if a-now<120000 else str((a-now)//60000-1)+' min' for a in arrivals if a>=now-60000][:2]
assert expected and all(x in labels for x in expected),(expected,labels)
assert not any('unavailable' in x for x in labels)
print('PASS visible countdowns match fresh provider timestamps with the one-minute early buffer',expected,flush=True)
