"""Menu/navigation animation smoke test on the dedicated emulator."""
from widget_probe import adb, tap, dump
assert 'LauncherVerify' in adb('emu','avd','name')
def home():
    adb('shell','am','start','-a','android.intent.action.MAIN','-c','android.intent.category.HOME','-n','com.alexmollard.launcher/.MainActivity');dump()
def menu():
    home();adb('shell','input','swipe','500','800','500','800','1100');dump()
def has(label): return any(n.get('text')==label or n.get('content-desc')==label for n in dump().iter('node'))
menu();tap('Launcher settings');dump()
for label in ['Appearance','Weather','Your space','Apps & gestures','Reading sources','Saved stories']:
    tap(label);dump();tap('Back');dump()
    assert has('Settings')
print('PASS animated Settings sections and Back',flush=True)
tap('Back');dump();menu();tap('Apps');dump()
adb('shell','input','swipe','174','800','174','800','1000');dump()
tap('Move to group');dump();tap('Back');dump();tap('Close menu');dump();assert has('Apps')
print('PASS app press/long-press, submenu and animated close',flush=True)
menu();tap('Add widgets');dump();tap('Calendar');dump();assert has('Collapse');tap('Calendar');dump();tap('Close menu');dump()
print('PASS widget expand/collapse and close',flush=True)
original=adb('shell','settings','get','global','animator_duration_scale')
try:
    adb('shell','settings','put','global','animator_duration_scale','0')
    menu();tap('Launcher settings');dump();tap('Weather');dump();tap('Back');dump();tap('Back');dump()
    print('PASS navigation with animations disabled',flush=True)
finally:
    if original=='null':adb('shell','settings','delete','global','animator_duration_scale')
    else:adb('shell','settings','put','global','animator_duration_scale',original)
    print('Restored animator duration scale: '+adb('shell','settings','get','global','animator_duration_scale'),flush=True)
    home()
