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


## Your space density and Home bleed-through

Home content fades with panel progress while its pointer handler remains mounted. Empty tasks use a single Add a task row. Proton setup actions moved into the themed options sheet; actual mail alerts remain inline. Calendar labels now include the event date, using the repository's normalized local timestamps. Widget configuration/data are unchanged.

Build, lint and all 56 unit tests passed. Physical-phone and emulator visual checks are recorded after installation below.

Free pollen research: Atmospore offers a no-card free account with 3,000 monthly requests and claims a global GFS/vegetation/observations model. Its public Sydney widget rendered a forecast, but authenticated Australian API data was not verified. AirHealth is paid. The user chose to leave pollen out; no account, key or billing was created. UV remains enabled.

Dedicated emulator: check_flick.py and check_home_swipes.py passed. Compact Proton options opened and dismissed with Calendar/VPN actions present only in the sheet. Updated APK installed on S25 retaining widget and settings. Live screen verified November 11 all-day date, compact task/mail sections, and first full headline plus next story visible. Home ghost controls gone. Screenshot: screenshots/phone-space-refined.png. No runtime/refresh errors in current process log.


## Wallpaper gallery and AI release inbox

Four bundled image choices: Amber rooftops, Moonlit garden, Alpine horizon, City afterglow. Gallery is a scrollable two-column sheet. Built-in selection enables image-derived accents; own photos retain the selected colour mode. WallpaperColors extraction uses the selected decoded bitmap off the main thread, with bounded saturation/lightness for readability. System wallpaper colour changes refresh through the platform listener and resume tick. Existing settings persist. The user-supplied Amber rooftops attachment was confirmed pixel-identical to the bundled image.

Dedicated emulator verified gallery scrolling, mountain/city selection, different derived accents, persistence after force-stop/relaunch, and selecting an external document through Android's photo/document picker. Screenshots: wallpaper-gallery.png, alpine-home.png, alpine-settings.png, city-home.png, city-settings.png.

AI release inbox is separate from the six-story news selection. Eight live sources: OpenAI, Google DeepMind, Google AI, Mistral, Hugging Face, NVIDIA, Anthropic, Meta AI. All eight fetched successfully on Android; initial archive contained 110 filtered announcements. Unread entries are retained locally; Mark read persistence and Include read were checked. Refresh is owned by SpaceScreen before its lazy list, so scrolling past the entry cannot cancel/defer it. Coverage and controls scroll inside the inbox sheet. Checks run on Space opening/resume with an hourly throttle, or manual Refresh; no background worker and no notifications. Feeds/headline matching are best effort, not coverage of every company.

The user chose a direct Artificial Analysis leaderboard link instead of a keyed score API. No inline score bars or fabricated scores. Emulator verified the link opens Chrome (its first-run screen prevents a full page load in this test). Inbox screenshot: ai-release-inbox.png.

Build and lint succeeded, 60 unit tests passed, final short-flick regression passed for both drawers and a paused drag. Final APK is on the dedicated emulator. Physical S25 disconnected before final wallpaper/inbox installation; awaiting reconnection. Earlier compact Your space layout was installed and visually checked.

Final emulator pass also verified Warm/Cool manual selection and Use system wallpaper, then returned to Alpine horizon with automatic accents.

Physical-phone follow-up: reconnected S25 DEVICE_SERIAL, replacement install succeeded and Home launched. Your space screenshot confirms original wallpaper, existing Pull Strength widget, compact sections and populated AI inbox (110 initial unread releases). No runtime or refresh errors in process log. Final screenshot: screenshots/phone-final-update.png. Final wallpaper/inbox installation is complete.

## Settings and menu UX redesign

Settings now opens a six-section hub: Appearance, Weather, Your space, Apps & gestures, Reading sources, and Saved stories. Home long-press shortcuts lead directly to appearance and widget picking. App actions separate dock-slot and group choices into submenus with explicit Back controls. Shared flat, handle-free sheets use full-width action rows, wrapping labels, a single close control, and optional form footers. Widget search groups providers by app with icons/counts; widget management separates sizing, position, and removal. Proton options, task editing, source editing and wallpaper selection use the same layout.

Reproduced AI leaderboard text clipping on emulator: a zero-padding rounded TextButton clipped its label/subtitle corners. Replaced it and adjacent controls with padded flat rows; release headers/titles also have explicit line heights and font padding. Screenshot before: screenshots/ai-menu-before.png; after: screenshots/ai-menu-refined.png.

assembleDebug, testDebugUnitTest (60 tests, zero failures/errors), and lintDebug passed. Dedicated emulator LauncherVerify/emulator-5556: all six Settings routes and Back, clear-history cancellation, source validation/cancellation, app group/dock submenu Back and system dismissal, Home-to-widget picker, widget search/expansion, widget management controls, and Proton options checked. Home menu and Settings visually verified at font scale 2.0, then restored/read back 1.0. No phone preferences or widget data were changed.

Physical S25 disconnected before this menu update could be installed. Reconnection requested; APK is ready at app/build/outputs/apk/debug/app-debug.apk.

AI panel also visually verified at font scale 2.0: header wraps cleanly, leaderboard title/subtitle have no clipped corners, and controls remain scrollable. Font scale restored and read back as 1.0. Screenshot: screenshots/ai-menu-font2.png.

Final short-flick regression passed for Apps, Recents, and paused short-drag return to Home.

## Recents and Apps horizontal paging

Added a finger-tracking two-page pager: left from Recents opens Apps, right from Apps returns to Recents. Each list keeps its own position; vertical dismissal observes the visible list and retains stationary pointer coordinates. Sideways gestures lock out vertical dismissal. check_app_pager.py passed both directions, short-drag cancellation, swipe-down close and direct Apps entry. Build/lint and 60 unit tests passed.

Replacement install on S25 DEVICE_SERIAL succeeded, retaining data, and MainActivity launched successfully. This includes the previous menu/text-clipping update. Physical gesture inspection was obstructed by system UI, so gesture verification is from LauncherVerify.

## Consistent interaction motion and Home-aligned pager

The user clarified the spatial order: Apps is the left page and Recents the right page, matching Home's swipe-up zones. Swipe left from Apps to Recents; swipe right from Recents to Apps. Updated check_app_pager.py passed both directions, direct entry from both Home zones, short-drag cancellation and vertical dismissal.

Added short Settings entry/exit and section transitions, app-menu subsection crossfades, app icon press/release scale, animated group/Recents list changes, widget-group expand/collapse, AI read-item removal, smooth palette changes and animated sheet Close controls. Existing Material touch ripples, switches/checkboxes, platform app launches and finger-tracking drawers remain in use; no artificial wait is added before actions. Third-party widget contents and Android-owned screens retain their own interaction behavior.

Final assembleDebug, 60 unit tests and lintDebug passed (zero test failures/errors; zero lint errors). Installed final APK on S25 DEVICE_SERIAL with replacement install, retaining app data. MainActivity started successfully; no AndroidRuntime errors in its process log.

Menu-motion smoke checks passed all six Settings sections/Back, app submenu and animated Close, widget expand/collapse, and navigation with animator duration scale 0. The emulator's original unset animation-scale value was restored.

## Five-app dock, weather target, hidden history and pinned apps

Dock capacity is shared at five across default selection, persistence and menus. Existing choices remain intact. Home supports long-press drag reorder with lifted feedback, animated neighbouring slots, save-on-drop and cancellation rollback; accessible Move left/right actions are available. Added policy tests for five-slot order/capacity, preserving existing four selections, and reorder bounds.

Weather clicks open the selected app. Settings > Weather provides a searchable app picker, with Automatic preferring Samsung Weather. An unavailable explicit selection reports that state instead of silently changing apps. An unconfigured weather tile still opens location setup. Physical S25 package resolution confirmed Samsung's launcher activity, and tapping Home weather opened com.sec.android.daemonapp/.app.MainActivity after installation. Emulator picker was verified using Calendar as the chosen target.

App actions now support Hide/Show in Recents and Pin/Unpin from Recents. Hiding affects the Recents view and removes any explicit pin; All apps stays unchanged. Settings > Apps & gestures lists hidden apps for restoration. Recents has a separate four-column pinned grid capped at 12, after its recent-history section. The plus action opens Apps for selection. Home favourites and pins are independent. Emulator verified pin display, hiding from history while remaining in All apps, and restoration. Screenshot: screenshots/recents-pinned.png.

Fixed the transient dock grid icon: Browse apps is shown only after app discovery completes and the dock is actually empty, not while its app list is loading. Final replacement APK installed successfully on S25 and launched; existing settings/data were retained.

Final dock-loading build passed assembleDebug, lintDebug and 63 unit tests. check_dock_reorder.py passed five-slot drag and persistence after restart. check_flick.py passed both short-flick drawer openings and paused-drag cancellation.

## Content-first screens and explicit management controls

Removed persistent pin capacity/setup captions, the pinned-grid plus button, normal-view task/widget add buttons, unconnected Proton prompts, empty calendar/task setup sections, duplicate reading-management links and story-count/refresh controls. Normal screens show content; Recents and Your space menus expose pinning, view selection, task/widget creation, Proton/calendar setup, refresh and settings. Your space has an explicit edit mode for widget management and task controls with a Done action. Existing app/widget/task/news state is retained.

Build, lint and all 63 unit tests passed. Replacement install succeeded on S25 DEVICE_SERIAL. Phone was locked during attempted visual inspection; visual/interaction verification uses LauncherVerify only.

Emulator checks passed: clean Recents with Pin apps available in its menu; Your space without normal-view add/setup prompts; task creation, edit-mode widget controls and Done; and Proton setup. Widget picker and Proton options were moved outside lazy content so menu actions are available independently of section visibility; final targeted checks opened and dismissed both. Removed the generic normal-view widget heading and explanatory AI-inbox caption. Final build/lint and all 63 tests passed; final APK replacement install and Home launch succeeded on S25. Screenshot: screenshots/space-content-only.png.

## Tram departures and configurable Your space sections

Added persistent section order and visibility, managed through Your space options > Arrange sections. All-hidden view retains the options menu; restoring defaults preserves tasks, widgets and saved stops. check_space_layout.py passed reorder/hide across restart and hide-all recovery.

Tram setup uses the public HTTPS service used by the official tramTRACKER website, without accounts or API keys. Route/destination and stop selection are fetched from the service; cards show two departures per saved stop, timetable/disruption indicators where supplied, and clearly labelled cached clock times after refresh failures. Lifecycle polling pauses when backgrounded or hidden.

Final assembleDebug, 70 unit tests and lintDebug passed (zero failures/errors). Clock-skew regression failed before the fix and passed after it. Dedicated LauncherVerify emulator retained both stops through replacement install, returned live results, and passed offline cache checks. Wi-Fi/mobile data restored from 0 during the offline test to their original values of 1, with readback. Independent source review found no actionable defects.

Final replacement APK installed on S25 DEVICE_SERIAL. Saved the two user-selected a route stops through the launcher menus: 1001 (stop 44 Example St, Flinders Street Station direction) and 1002 (stop 1 Flinders Street Station, Example Terminus direction). Both live cards and existing calendar/workout widget were visually verified. Screenshots: screenshots/phone-tram-card.png, screenshots/tram-card-final.png and screenshots/space-section-manager.png. No private preferences were written, and no app data was cleared.

Added an accessible refresh button beside the Trams heading, disabled with a progress indicator while checking. Final refresh-button build passed assembleDebug, all 70 unit tests and lintDebug. Inspected card and management sheet at 200 percent font: labels wrap without clipping; restored font_scale to its original 1.0 and confirmed readback.

User reported countdowns ahead of the native tracker. Verified official pid-viewmodel.js uses whole-minute floor rounding; replaced our ceiling rule and changed visible clock ticks from 15 seconds to one second (network requests remain at most once per minute unless manually refreshed). Added exact boundary assertions; the changed test failed against ceiling rounding before the fix.

Final countdown-fix build passed all 70 tests and lint. check_tram_refresh.py passed against fresh on-device cached provider timestamps and visible countdowns. Short-flick Apps/Recents and paused-drag cancellation checks passed on rerun. Final APK replacement install succeeded on emulator and S25.

## One-minute early tram countdown

At user request, live countdowns subtract one whole minute as a walking buffer and clamp to Due. Raw provider arrival timestamps, cache freshness and offline clock times remain unchanged. Boundary tests cover expired arrivals, sub-minute arrivals, the two-minute transition, and longer countdowns. Updated real-provider UI check to verify the buffer.

Build, all 70 unit tests and lint passed. The boundary regression failed before implementation and passed afterwards. Dedicated-emulator live-provider check confirmed the one-minute buffer against actual cached timestamps. Replacement install succeeded on S25 and LauncherVerify.

## Compact journeys, dashboard rhythm and AI release inbox

Added a single-journey tram card with underlined City / Home tabs, short crossfade and persisted selected stop key. Stops remain saved; deleted/unknown selection falls back safely. Refresh, one-minute early buffer, disruption markers and offline states retain their existing behavior. Normalized serif20/27 section headings, spacing and text line heights, and removed empty Proton lazy rows so hidden content leaves no blank gap. Native app widget internals remain unchanged.

AI releases now show one compact latest-unread preview. The inbox leads with full article titles, source/date and NEW indicators, plus compact Unread/All, refresh and a themed options sheet for leaderboard/coverage. Conservative duplicate grouping combines only matching publisher/headline rows, retaining all source IDs/links. Different models/versions remain separate. Opening articles leaves unread untouched; explicit Mark read removes them from Unread and preserves them under All.

Final assembleDebug, all 73 unit tests and lintDebug passed with zero failures/errors. Missing-helper red compilation preceded the green implementation. check_space_polish.py passed City/Home single rendering, restart persistence and repeated switching. check_release_inbox.py passed unchanged unread IDs after article launch, explicit read persistence, All, options and coverage. check_space_polish_font.py passed card, inbox and options accessibility at 200 percent font; screenshot inspection confirmed readable wrapping. Restored font_scale to original 1.0 with readback. Fresh source review reported no blocking bugs; duplicate-grouping scope is explicit above.

Final APK replacement install succeeded on S25 DEVICE_SERIAL. Phone was locked during final visual checks; emulator screenshots are screenshots/space-compact-city.png, screenshots/space-compact-home.png, screenshots/ai-inbox-polished.png, screenshots/space-polish-font-200.png and screenshots/ai-inbox-font-200.png. No phone preferences were directly edited or app data cleared.

Final check_tram_refresh.py passed for the selected journey against fresh on-device provider timestamps, retaining the one-minute early buffer. Final normal-size dashboard screenshot: screenshots/space-compact-final.png.

## Right-side pinned apps panel

Moved the 12-pin list from Recents to a slim 176dp flat panel attached to the right edge. Swipe left on Home reveals it in direct proportion to finger movement; swipe right, outside tap or Back dismisses it. Home wallpaper remains visible. Rows use small themed icons, readable names, press feedback and existing app long-press actions. Normal view has no add/setup buttons; More exposes Pin apps and unavailable-pin cleanup.

Preserved the original recentsPins preference key and saved ordering under the pinnedApps property. Recents now shows history only. Pinning and hidden history are independent, and old unavailable IDs are retained until explicitly removed. Opening a pinned app closes the overlay. Updated app action wording and Home/settings gesture guidance. Fixed pager memory so Pin apps opens All apps rather than reusing Recents from the previous overlay mode.

Final assembleDebug, 75 unit tests and lintDebug passed with zero failures/errors. Red tests preceded new gesture/selection helpers. Dedicated LauncherVerify checks passed held-finger partial reveal/displacement, short-drag cancellation, swipe/outside/Back dismissal, persisted ordering, independent Hide/Show in Recents, long-press Unpin, More > Pin apps, history-only Recents, pinned launch returning to Home, explicit unavailable removal preserving valid pins, and all 12 entries at 200 percent font. Emulator fixture pin/hidden keys and font scale were restored and read back. Screenshots inspected: screenshots/pinned-right-panel.png, screenshots/pins-follow-finger.png, screenshots/pins-font-200.png and screenshots/pins-font-200-scrolled.png.

Existing Apps/Recents pager regression passed both directions, short cancellation, vertical dismissal and direct Recents entry. Your space opening/dismissal also passed. Fresh source review and follow-up review found no remaining actionable issues.

Final APK replacement install succeeded on S25 DEVICE_SERIAL. Launcher Home was inspected with original weather/dock retained; intermittent USB disconnection prevented a physical panel gesture capture. Gesture and visual verification above used LauncherVerify. No phone preferences were directly written and no app data was cleared.


## Portrait layout audit and GitHub publication

2026-10-20. Locked MainActivity to portrait on phone-sized displays, covering Home, Apps, Recents, Pins, Your space, settings and Launcher menus. Launched apps and external widget configuration retain their own activity policies. Android may override orientation restrictions on larger displays; this version is designed for phones. Landscape launcher layouts are outside the supported scope.

Fixed section labels being squeezed beside three controls by stacking labels above the controls when width or font size requires it. Gesture guidance stacks in constrained layouts. Shared sheets use the actual window height and IME insets, with long headings and form actions joining the scrollable content when needed. Apps/Recents headers scroll with their lists, app grids adapt from two to four columns using usable width and font scale, and the AI inbox uses one scrolling list with a wrapping toolbar. Input focus stays in one stable form subtree.

Final assembleDebug, all 77 unit tests and lintDebug passed. Lint reports 0 errors and 53 warnings, including existing resource/deprecation warnings and platform guidance about the requested portrait lock. New column-policy tests cover normal, narrow, enlarged-text and wide-window behavior.

LauncherVerify on emulator-5556 passed the following portrait matrix:

| Display density | Font scale | Checks |
| --- | --- | --- |
| 420 (stock, about 411dp wide) | 100% | Home, Apps/search with keyboard, Your space, section controls, tasks, gesture help, AI inbox; all six settings categories, wallpaper gallery, weather/hidden-app pickers, source form and grouped widget picker |
| 420 | 200% | App grids/search with keyboard, Recents paging, Pins, section names/controls/footer, task form, gesture help and AI inbox/options |
| 540 (320dp wide) | 200% | The same main-screen and keyboard checks; controls and lower content remain reachable by scrolling |
| 540, device rotation requested | 200% | Launcher and settings remain portrait; typing in the source form retains focus across keyboard resizing |

Additional final checks passed long-press app actions, group and five-slot dock selectors, Recents/Pins options, tram settings and Proton options. The existing app-pager regression passed both directions, short-drag cancellation, downward dismissal and direct Recents entry. Original emulator density (420, no override), font scale (1.0), rotation and auto-rotation preferences were restored and read back after the matrix. No phone app data was cleared or directly edited.

Inspected actual screenshots as well as UI labels/bounds, including normal and enlarged app grids, keyboard search, section controls, task/source forms, AI inbox, wallpaper/widget pickers, app actions and the dock selector. Public example screenshots are in docs/images; other captures remain ignored under verification/screenshots. Reproduce the matrix with check_layout_audit.py (--stock, default large-text matrix, --rotation, --extras) and check_app_pager.py on the guarded LauncherVerify emulator. These scripts need the example Google-app emulator setup and five existing dock choices for the dock-selector check.

Publication retains the existing commit history and separates shared layout fixes, drawer/inbox changes, portrait verification and repository documentation into focused commits. Historical credential-pattern and private-file checks found no credential hits or tracked signing/local configuration files. No automatic GitHub Actions workflow was added. Generated graph outputs are marked for GitHub Linguist, and README local links/images were checked.
