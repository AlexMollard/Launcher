"""Normal content versus explicit management controls on LauncherVerify."""
import time
from widget_probe import adb,tap,dump as raw_dump
assert 'LauncherVerify' in adb('emu','avd','name')
def dump():
    for attempt in range(3):
        try:return raw_dump()
        except RuntimeError:
            if attempt==2:raise
            time.sleep(1)
def labels():return {n.get('text') or n.get('content-desc') for n in dump().iter('node')}
def home():
    adb('shell','am','start','-a','android.intent.action.MAIN','-c','android.intent.category.HOME','-n','com.alexmollard.launcher/.MainActivity');dump()
home();adb('shell','input','swipe','850','1980','850','1000','300');dump()
assert 'Pin an app' not in labels()
assert not any('separate from your Home dock' in (s or '') for s in labels())
tap('Recents options');dump();assert 'Pin apps' not in labels();tap('Close menu')
home();adb('shell','input','swipe','950','1000','200','1000','350');dump()
tap('Pinned apps options');dump();tap('Pin apps');dump();assert 'Apps' in labels()
print('PASS clean Recents with pin management in the right panel',flush=True)
home();adb('shell','input','swipe','100','1000','950','1000','350');dump()
normal=labels()
for forbidden in ['Add task','Add a task','Add widget','Edit widgets','Connect your mail alerts','Connect your calendar','Sources & saved stories']:
    assert forbidden not in normal, 'Normal view exposed '+forbidden
print('PASS Your space normal view hides editing/setup prompts',flush=True)
tap('Your space options');dump();tap('Add a task');dump();assert 'What needs doing?' in labels();tap('Close menu');dump()
tap('Your space options');dump();tap('Edit Your space');dump();assert 'Done editing' in labels();assert 'Add widget' in labels()
tap('Done editing');dump();assert 'Add widget' not in labels()
print('PASS task creation and edit-mode widget controls remain available',flush=True)
tap('Your space options');dump();tap('Add app widgets');dump();assert 'Search apps or widgets' in labels();tap('Close menu');dump()
print('PASS widget picker opens from Your space menu',flush=True)
tap('Your space options');dump();tap('Proton');dump();assert 'Connect mail alerts' in labels();tap('Close menu');dump()
print('PASS Proton setup remains in Your space options',flush=True)
home()
