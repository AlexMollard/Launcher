"""Verify stale-reading feedback on the disposable LauncherVerify AVD, restoring connectivity."""
import json
import time
import xml.etree.ElementTree as ET
from pathlib import Path
from widget_probe import adb, tap

assert 'LauncherVerify' in adb('emu', 'avd', 'name')
def prefs():
    root = ET.fromstring(adb('shell','run-as','com.alexmollard.launcher','cat','shared_prefs/content.xml'))
    return {x.get('name'): x.get('value') if x.get('value') is not None else x.text for x in root}

before = prefs()
wifi = adb('shell','settings','get','global','wifi_on')
data = adb('shell','settings','get','global','mobile_data')
try:
    adb('shell','svc','wifi','disable')
    adb('shell','svc','data','disable')
    tap('Refresh stories')
    time.sleep(11)
    after = prefs()
    assert after.get('readingStatus'), 'Missing stale-reading feedback'
    assert after.get('editionTime') == before.get('editionTime'), 'Failed refresh changed successful timestamp'
    assert len(json.loads(after['edition'])) > 0, 'Offline refresh erased saved stories'
    result = 'PASS Offline refresh preserves edition and successful timestamp; status: ' + after['readingStatus']
    Path(__file__).with_name('offline-results.txt').write_text(result+'\n',encoding='utf-8')
    print(result)
finally:
    adb('shell','svc','wifi','enable' if wifi == '1' else 'disable')
    adb('shell','svc','data','enable' if data == '1' else 'disable')
    print('Connectivity restored:', adb('shell','settings','get','global','wifi_on'), adb('shell','settings','get','global','mobile_data'))
