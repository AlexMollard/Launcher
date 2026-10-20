# Right-side pinned apps panel implementation plan

> **For agentic workers:** Use executing-plans or subagent-driven-development for tasks below.

**Goal:** Move existing pins from Recents to a slim right-side panel opened by swiping left on Home, with finger-tracking motion and preserved app choices.

**Architecture:** Add Page.Pins to the existing single-progress PageMotion. Pins use panel width as their horizontal motion extent; Space remains the full-width left page. Reuse installed app icons, app actions, persisted recentsPins JSON key and launcher sheet controls. Rename Kotlin property/constant for clarity without changing stored data.

**Tech stack:** Existing Kotlin, Compose, SharedPreferences, JUnit; no new dependencies.

**Spec:** User-approved chat description: slim right-side panel, existing pinned apps moved out of Recents, small themed icons and stable positions, drag follows finger, swipe right or tap outside to close. Recents becomes history only.

## Constraints

- Preserve five-app dock, all existing pins/order (up to 12), wallpaper/theme, app groups, Recents history, hidden state and Your space.
- Pinning and Recents visibility are independent; hiding history never removes panel pins.
- Keep the stored recentsPins key for backwards compatibility. No data migrations that clear or overwrite choices.
- Reuse motion/release spring and velocity rules. Left/right panel and existing vertical drawers must not conflict.
- Panel is a narrow flat surface attached to right edge, scrollable vertical rows. Normal view has no add/setup chrome; management is in More and long-press app actions.
- Only use LauncherVerify emulator-5556 and S25 DEVICE_SERIAL; never emulator-5554. Do not clear user data. Leave README change unstaged.

## Tasks

- [x] Add gesture and pin-visibility policy tests; prove RED before implementation.
- [x] Add Page.Pins, panel-width extent and direction-aware Home/open/dismiss handling; keep Home visible behind narrow overlay and outside-tap dismissal.
- [x] Build pinned panel using existing theme/icons and stable IDs. Remove pinned grid/pin management from Recents; update app actions/property naming and preserve storage key.
- [x] Build/unit/lint and emulator checks: half-open finger tracking, short flick, cancel/reverse, swipe/outside/Back dismissal, app launch/long-press, persisted pins/order, no Recents duplicates, independent hide state, existing Apps/Recents/Space gestures, large text. Inspect screenshots, install on S25, source review, update graph/results and commit.

## Review focus

- Empty pins, missing/uninstalled apps, all 12 entries and font 200 percent remain usable.
- Opening pointer stream remains mounted while panel appears; no delayed animation after release.
- Back/Home/app launch closes overlay. Dock stays visible but background cannot launch apps while panel is open.
- Vertical list scroll does not trigger close; horizontal swipe right does.
- Pins and history data stay intact across replacement install/restart.

## Evidence and rulings

- Preserved original recentsPins storage key under the clearer pinnedApps Kotlin property; no migration or data clearing. Pin capacity remains 12. Hidden history no longer filters or removes pins.
- Reused single PageMotion and release spring. Shared axis/extent rules distinguish right-side Pins from left-side Space and vertical app drawers. Home stays visible behind the narrow flat 176dp overlay.
- Red unit compilation exposed missing Pins/helpers. Implemented and passed all 75 unit tests and lintDebug. Initial emulator check confirmed partially revealed panel tracks the held finger before release, plus reverse swipe/outside/Back dismissal and independent hidden history.
- UI regression found More > Pin apps opening Recents: pager was remembered while the side panel was shown. Key pager memory by horizontal/vertical mode so entering Apps initializes the correct page without resetting drawer swipes. Final assembleDebug/unit/lint passed.
- Fresh review found an inherited capacity trap with uninstalled pinned IDs. Added explicit unavailable-pin removal only in management, retaining stored choices during ordinary loading; added loading guard. Updated first-run Home gesture guide. Follow-up source review found no further actionable issues.
- Emulator fixture tests record and restore the recentsPins/hiddenRecents preference keys and system font scale; preserve all other launcher preferences and widget data.

- Final-APK core panel checks passed: held-finger partial reveal and correct displacement, reverse swipe/outside/Back dismissal, paused short-drag cancellation, long-press Unpin, independent Hide/Show in Recents, More > Pin apps opens All apps, and Recents no longer exposes pin controls/grid.
- Remaining checks passed: pinned app launch resets overlay before returning to launcher, explicit unavailable removal preserves 11 valid pins, all 12 entries accessible at 200 percent font with vertical swipes not dismissing the panel. Fixture keys and font scale restored and read back. The test inspector was corrected for current Android topResumedActivity naming and asynchronous SharedPreferences.apply persistence.
- Final APK installed successfully on S25; launcher Home inspected with original dock/weather retained. USB dropped again before physical panel gestures could be inspected. Gesture screenshots and runtime checks use LauncherVerify.

- Final regression check passed Apps/Recents paging in both directions, short page cancellation, vertical dismissal and direct Recents entry. Your space still opens with swipe right and dismisses left.
