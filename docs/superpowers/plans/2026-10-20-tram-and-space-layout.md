# Tram card and Your space layout implementation plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [x]`) syntax for tracking.

**Goal:** Add live saved-stop tram departures and persistent section order/visibility in the established quiet launcher style.

**Architecture:** Fixed section IDs stored in LocalStore; keyed lazy content follows the saved order. A separate tram repository fetches the same public HTTPS endpoints used by tramTRACKER's website. Tram state and setup dialogs stay mounted outside lazy sections; refresh only while the launcher is resumed and the tram section is enabled.

**Tech Stack:** Existing Kotlin/Compose, coroutines, Android SharedPreferences, HttpURLConnection and org.json. No new libraries, paid service, API key or background location.

**Spec:** User-approved chat request: tram card plus reorder/hide controls, clean and in the same style. One route: stop 44 Example St/Example Rd towards City and stop 1 Flinders Street Station towards Example Terminus. Normal views have no permanent add/setup controls.

## Global constraints and examples

- Move AI releases above widgets: only section order changes, including after restart.
- Hide tasks: existing tasks are retained and return when shown again. All sections may be hidden; the options menu remains available.
- Save a tram stop/direction: show the next two departures, route and destination. Cache is visibly marked if stale; offline data never looks live.
- Use the connected S25 for replacement install/launch, verification and the explicitly requested saved-stop setup through launcher UI. Dedicated emulator is emulator-5556; do not touch emulator-5554 or user workout data.
- Keep existing wallpaper, dock, widget bindings and notification access.

## Tasks

- [x] Add tested section normalization/move rules, tram timestamp/countdown/freshness rules, and persistence.
- [x] Build section-management sheet and keyed Your space rendering; preserve existing dialogs outside the lazy list.
- [x] Add live tram repository, lifecycle-aware card state, route/direction/stop picker and tram menu; verify actual endpoint data and failures.
- [x] Run build/unit/lint plus dedicated-emulator persistence, hide/show, menu and tram checks; inspect screenshots and install final APK on S25; update graph and verification notes.

## Evidence and rulings

- Public official web client: https://tramtracker.com.au/js/dataService.js; route/direction listing and stop predictions verified over HTTPS without credentials.
- One route destinations returned: Flinders Street Station and Example Terminus. Stop lists contain 38 stops in each direction. Test stop 1003 returned three valid departures; this is a test, not the user's configured stop.
- Ruling: section controls use labelled visibility switches and accessible Move up/down buttons in a management sheet. Normal content remains free of rearrangement controls.
- Ruling: up to three saved stop/direction combinations, two departures each; saved data remains intact when a section is hidden.

- Verified user journeys against the public service: stop 1001 (a route, up=true) and stop 1002 (a route, up=false). Saved both through launcher menus on S25; confirmed live departure text and inspected screenshot.
- Provider timestamp was approximately 805 ms ahead of the device. A red/green regression covers 15-second future-clock tolerance; larger jumps remain invalid.
- Final assembleDebug, 70 unit tests and lintDebug passed with zero failures/errors. Emulator verified reorder/hide persistence, all-hidden recovery, preserved tasks/stops, real endpoint results and offline cache labelling; network settings restored and read back.
- Independent source review found no actionable defects.

Added an accessible refresh button beside the Trams heading, disabled with a progress indicator while checking. Final refresh-button build passed assembleDebug, all 70 unit tests and lintDebug. Inspected card and management sheet at 200 percent font: labels wrap without clipping; restored font_scale to its original 1.0 and confirmed readback.

User reported countdowns ahead of the native tracker. Verified official pid-viewmodel.js uses whole-minute floor rounding; replaced our ceiling rule and changed visible clock ticks from 15 seconds to one second (network requests remain at most once per minute unless manually refreshed). Added exact boundary assertions; the changed test failed against ceiling rounding before the fix.

Final countdown-fix build passed all 70 tests and lint. check_tram_refresh.py passed against fresh on-device cached provider timestamps and visible countdowns. Short-flick Apps/Recents and paused-drag cancellation checks passed on rerun. Final APK replacement install succeeded on emulator and S25.
