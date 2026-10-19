# Verification record

Build date: 19 October 2026. Application: `com.alexmollard.launcher`, debug 0.1.0. Final device under test: dedicated LauncherVerify AVD, emulator-5556, Android API 35, 1080 x 2340. The physical S25 Ultra was not connected.

## Automated checks

- `:app:assembleDebug`: passed.
- `:app:testDebugUnitTest`: 43 tests, zero failures.
- `:app:lintDebug`: zero errors. Non-blocking findings concern KTX suggestions, intentional synchronous widget journals, development-fixture strings, target/toolchain update suggestions and minor API conventions.
- Tests cover long/deduplicated recents, removed apps, bounded frequency weighting, gesture regions/directions, group coverage, empty/custom favourites, weather freshness, bounded image reads, RSS/Atom input and malformed XML, balanced finite editions, stale-refresh policy, widget cancellation/configuration, provider sizing, and monochrome-icon visible bounds.
- A fresh independent review identified stale weather, stale news feedback, and empty favourites being reset. Regression tests were added and all three behaviours corrected. Settings lists and Recents also capture the observed store revision before memoized screen lambdas.

## Runtime checks

- Installed and launched the debug APK without changing the default Home app or system wallpaper.
- Left upward gesture opened Apps with no automatic keyboard. Explicit search found Camera and tapping the actual app result launched the real Camera activity.
- Right upward gesture opened Recents with the actual Camera launch, and left horizontal swipe opened Your space.
- Added a task through the native UI; it updated immediately and survived a launcher process restart.
- Widget host: denied consent and cancelled configuration both removed pending allocations; completed configuration published a real RemoteViews instance.
- Native widget button incremented its own counter from 0 to 1; height controls changed the hosted widget size.
- Widget configuration survived rotation. Added a second native widget, resized and reordered it, then killed and restarted the launcher process. IDs, heights, order and the widget's own counter were restored; the restored button remained interactive. Removing the extra instance released its host ID.
- A previous shared emulator session was interrupted by a VM exit and subsequently overlapped another application's instrumentation. Final verification used the separate LauncherVerify AVD without interfering with that test run.
- City search and selection returned real Open-Meteo weather for the explicitly selected test city; settings and Home displayed the current reading with a fetched time. Manual refresh was exercised.
- Warm, cool and light appearance controls changed the theme. At font_scale=2.0, Apps, search, Home and scrolling content remained available; font_scale was restored to 1.0 afterwards.
- With emulator connectivity temporarily disabled, refreshing reading preserved the six cached stories and last successful fetch time, while displaying a stale-source warning. Original Wi-Fi and mobile-data settings were restored and a subsequent online refresh returned to a fresh edition.
- Device cache inspection confirmed a six-story edition balanced across Games, Graphics and AI. Publishers may omit thumbnails or return missing-image errors; these entries fall back to typography rather than an empty hero block.
- Applied the bundled amber anime wallpaper through the actual image picker, selected the warm palette, configured four favourites, and populated Recents by launching real installed apps. Showcase captures use the running APK rather than rendered mockups.
- No launcher fatal exception occurred during the accepted final UI checks.

See `widget-results.txt`, `ui-results.json`, `offline-results.txt` and `font-results.txt` for device evidence. Screenshots are kept locally under `verification/screenshots/`. `verify_launcher.py`, `check_offline.py`, `check_font.py` and `capture_screens.py` reproduce the focused checks on the dedicated AVD.

## Practical limits

The real Ironvellum Today provider was also installed and bound on the dedicated emulator. Its native widget displays a local Full-Body Barbell demo plan (Full Body A, 3 exercises, 9 sets, about 30 minutes); no workout was started and no physical-phone data was used. The separate native debug provider covers configuration, size negotiation and interaction. Other providers can expose different fixed dimensions or configuration requirements. Physical-phone validation is still outstanding. Samsung navigation/task switching is unchanged. Work/private profiles and live task screenshots are not implemented.

## Visual refinement

The approved refinement replaces heavy page titles with lighter serif headings, exposes more of the blurred wallpaper, pairs small app categories, and uses quieter widget-management controls. Recents now leads with the app grid, with the optional usage-access link below it. Dashboard spacing brings the first headline onto the initial screen alongside the native workout widget.

The refined APK passed all 43 unit tests, assembled successfully, and reported zero lint errors. The 2x-font check passed and the emulator font scale was restored to 1.0. Updated captures are from the dedicated emulator running this APK.

On the refined emulator build, verified category collapse/expand, the All apps toggle, explicit search, widget edit controls, and the restored Ironvellum widget.

## Direct gesture navigation

The final gesture build passed 51 unit tests and lint with zero errors. Regression tests first reproduced delayed drawer recognition and the old Space direction. Apps and Recents now track upward movement before release and support downward dismissal, including from the list once it reaches the top. Your space is now on the left of Home, opening with a rightward drag and closing with a leftward drag. Motion reverses before release and settles using distance and velocity. Home swipe-down expands the native notification shade with EXPAND_STATUS_BAR; Home swipe-left remains unassigned.

Dedicated-emulator checks in `check_drawer.py` and `check_home_swipes.py` passed: captured panels while the pointer remained down; verified reversal/cancellation, one-to-one closing distance, normal app-list scrolling before dismissal, both drawer directions, Space opening/closing, unused Home-left, and the actual SystemUI NotificationShade window. Evidence screenshots are `drawer-opening-held.png`, `drawer-closing-held.png`, `space-opening-held.png`, and `space-closing-held.png` under the ignored screenshots directory. No physical-phone data was used. The S25 disconnected during this iteration; this gesture build has not yet been installed there.


## Phone feedback: gestures, Recents, and article images

The S25 was still using One UI Home as its default. The user selected Personal Launcher in Android Home settings and confirmed the Home gesture works; the HOME role was then verified as com.alexmollard.launcher.

Panel translation now uses a graphics layer. Home gesture routing uses the original touch-down coordinates, correcting an observed missed fast opening in the emulator. Recents initially shows 12 entries with extra row spacing and a Show more history control; stored history is unchanged. Back on Home stays on Home.

Feed description images and publisher Open Graph/Twitter images are supported. Image fetches use the existing bounded HTTPS redirect handling and decoded images have a 12 MB memory cache. Two new parser tests cover embedded images, relative metadata URLs, HTML entities, and unsafe image rejection. Real publisher images were visually confirmed on the dedicated emulator (screenshots/polish-reading.png); stories without an available publisher image remain text-only.

Final build: 53 unit tests passed, lint passed, and both check_drawer.py and check_home_swipes.py passed on emulator-5556. The APK was installed with replacement on the S25 and launched successfully, with no AndroidRuntime errors for its process. Perceived smoothness still needs the user's assessment on the physical phone.


## Refresh warning, short flicks, reading layout, and menus

Normal coroutine cancellation now propagates through the phone refresh instead of displaying a failure snackbar. Genuine failures remain logged as LauncherRefresh. Rapid Settings/Home transitions on the dedicated emulator returned Home without the warning; real Samsung-provider failures remain distinguishable through the new log.

A short 180 px / 120 ms opening reproduced the bounce. Motion tracking now keeps moving/historical samples, handles sparse samples, uses rendered idle frames to distinguish a real pause from blocked rendering, and accepts 300 dp/s flicks. check_flick.py verifies both drawers open on that short gesture and a paused short drag returns Home. New unit coverage checks sparse samples, pauses, reversal, and short flick thresholds.

Worth a look uses consistent image/headline rows, complete headlines, quiet source/save footers, and fixed thumbnail footprints to prevent loading shifts. Screenshot: screenshots/reading-refined-rows.png.

All launcher-owned dialogs use LauncherSheet with a flat bottom anchor, scrollable content, accessible dismissal, and a fixed action footer. Widget selection groups by app, searches both app/widget names, expands matching choices, and displays widget grid dimensions. App category selection uses chips. Emulator evidence: screenshots/widget-picker-grouped.png, widget-picker-search.png, home-menu-sheet.png, app-actions-sheet.png. Android's own permission/provider configuration screens remain managed by Android or the widget app.

Build and lint passed; 55 unit tests passed with zero failures.


## Apps performance, Proton, and UV

Apps now composes individual lazy rows rather than whole categories. Icon rasterization and monochrome alpha trimming run in Apps.load on Dispatchers.IO; UI tiles reuse prepared bitmaps. In the same four-opening debug-emulator sample, median frame time improved from 42 ms to 28 ms, p95 from 85 ms to 69 ms, and reported janky frames from 49/81 to 30/106. These are emulator measurements, not physical-phone FPS guarantees. Short-flick and pause checks passed after the performance change.

Your space now offers filtered Proton Calendar/VPN widget pickers plus an opt-in Proton Mail notification panel. Only exact ch.protonmail.android notifications are accepted; grouped summaries are excluded. Previews and PendingIntents stay in process memory, disappear on removal/disconnect, and are never logged/persisted. The panel shows up to three active alerts and opens the original content intent. The dedicated emulator verified connection, rejection of a shell notification, and clearing/disconnection after notification access was revoked. The physical phone requires the user's grant; its Android notification settings were opened after installation.

Home shows the selected location's forecast UV maximum labelled UV peak today, using Open-Meteo daily uv_index_max with timezone=auto. Sydney's live forecast returned and displayed 8.0 in the emulator. Existing weather caches without UV migrate by refreshing.

Pollen provider research: Google Pollen API supports Australia (grass/trees), has a 5,000 monthly free usage cap, and requires billing plus a key. Ambee also supports Australian pollen but requires a provider account/key. No pollen rating is fabricated; no billing/account was created and pollen integration is pending provider setup.

Build, lint, and 56 unit tests passed. APK installed on S25 with existing data retained; no launch/runtime or refresh errors appeared in its process log.
