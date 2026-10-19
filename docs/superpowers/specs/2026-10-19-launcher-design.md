# Personal Android launcher

## Intent and agreed design

Build the launcher developed in this conversation as an installable native Android application for the owner's Samsung Galaxy S25 Ultra. The home screen should preserve the wallpaper and make frequent actions quick. Cohesive typography, restrained surfaces and matching icons matter more than decorative animation. The approved four-screen mockups are the visual reference, with the later magazine treatment for Your space and real Android widget hosting.

This repository currently contains only a captured phone screenshot. There is no existing application to extend.

## Concrete behaviour

1. Unlock to the existing wallpaper with small weather text and four small, unlabelled favourites. Swipe upward on the left to browse automatically grouped apps. The keyboard appears only after tapping search. Tapping an app launches its real installed activity.
2. Swipe upward on the right to see app-launch history beyond eight apps. A just-used app appears first; frequent apps receive a modest boost below that immediate entry. Apps removed from the phone disappear from the list without errors. History survives restarting the launcher.
3. Swipe right to open Your space: next appointment, a couple of tasks, actual Android widgets, and a finite selection of news. Add Ironvellum's existing widget using Android's consent/configuration flow; its controls remain functional and its appearance belongs to Ironvellum. Cancelling widget setup must leave no empty tile or leaked widget ID.

## Screens and gestures

- Home: mostly wallpaper, understated weather near the top, four small icons near the bottom. No large clock, icon labels, dock container, separators or icon backplates. Visible glyphs approximately 22–24 dp inside touch targets at least 48 dp. Favourite selection is editable.
- Apps: full-screen softened wallpaper treatment, search, automatic groups, expanded sections or compact folders per group, optional alphabetical All apps view. Group assignment and presentation are editable and persisted. No automatic keyboard, floating sheet, top grab handle or rounded sheet edge.
- Recents: full-screen app icons with labels, scrollable history, no artificial eight-item limit. Recency dominates frequency; an explicitly just-used app stays first. Provide an optional larger preview-style layout using app icons and labels, without promising live task screenshots unavailable to an ordinary launcher.
- Your space: a vertically scrollable personal dashboard plus a curated reading section. A next-event summary and local checkable tasks lead into user-added app widgets. News uses one featured story and a few supporting stories, with an explicit end. Do not invent live appointments, weather, exercises or headlines.
- From Home: upward swipe starting in the lower left opens Apps; upward swipe from the lower right opens Recents; swipe right opens Your space. Recognise gestures above Android's system-navigation inset. Downward dismissal or Back returns Apps/Recents to Home; swipe left or Back returns Your space to Home. Scrolling content, interacting with a widget or typing in search must not accidentally navigate.
- Provide accessible alternative navigation in the Home long-press menu for users who cannot perform the gestures. App accessibility descriptions retain their names even when visual labels are hidden.
- Motion is brief, responsive and interruptible. Apps and Recents move upward and settle into continuous full-screen surfaces.

## Themes and wallpaper

Support warm dark, cool dark, warm light and wallpaper-derived colours, keeping one layout across them. Use the current system wallpaper behind Home without changing it. Do not ship a screenshot with the old launcher UI baked into it. Permit choosing a wallpaper image through Android's photo picker for a dependable shared backdrop and blur on the other pages; retain access to that selected image. If the platform prevents reading the current wallpaper pixels, keep Home's system wallpaper and use a matching translucent theme background elsewhere until an image is selected.

Keep characters unobstructed on Home. Match the original warm amber/charcoal version first; the rainy and coastal images are theme references rather than required bundled artwork. System monochrome adaptive icons are preferred where available, with a consistent treatment and recognisable original-icon fallback where not. Do not replace one app's icon with an unrelated symbol merely to match a theme.

## Native functionality and data

- Applications: enumerate launchable personal-profile activities through supported Android launcher/package APIs. Refresh on install, uninstall, rename and resume; handle activities that no longer exist. Do not assume work/private profiles are supported in this first version.
- History: persist launches made through this launcher. Offer Android Usage Access so history can also reflect launches from notifications and other apps. Explain missing permission and retain launcher-only history when denied. Keep local deduplicated history and a decayed frequency score; do not collect browsing or message contents. A clear-history action is available.
- Widgets: use AppWidgetHost and AppWidgetHostView, including consent, provider configuration, size negotiation, saved IDs, process recreation, updates, reordering, resizing within supported dimensions and removal. Account for cancelled setup and missing providers. Start/stop listening with the activity lifecycle. Host each widget independently; do not move or modify the owner's existing Samsung widget instance. Provider-specific controls retain their native behaviour.
- Tasks: local editable tasks, completion, deletion and persistent state. Default to empty rather than fabricated tasks.
- Appointment: optional read-only calendar access, next non-cancelled upcoming event with its local time, a way to open the calendar, and a clear empty/denied state. Honour timezone and all-day events. No calendar writes.
- Weather: user-selected city, fetched current weather with cached timestamp, tap for details/refresh. No location permission required initially. Use Open-Meteo with visible attribution and follow its applicable usage terms. Offline or unconfigured state is honest; never hardcode a live-looking temperature.
- Reading: use a small user-editable selection of public RSS/Atom feeds covering games, graphics development and AI. Fetch direct source feeds, use titles/link/category/date and permitted thumbnails; no account or paid API needed. Deduplicate, favour recent entries and balance categories into at most six items per edition. This is deterministic selection, not a claim of AI editorial judgment. Users can refresh, bookmark and open originals. Cache the edition and show source attribution, loading, empty and offline states. Do not download full article bodies or imply fictional mockup headlines are real.
- Store settings, tasks, history, widget positions and bookmarks locally. No login, analytics, cloud sync or background service required. Cache network results and refresh while the relevant page is used rather than running an always-on poller.

## Implementation choices delegated to the builder

Use Kotlin, Jetpack Compose for the launcher UI, and Android view interop for hosted widgets. Use a stable compatible Android Gradle Plugin/Gradle/Kotlin toolchain and pin dependency versions. Minimum Android 12 (API 31); target a stable supported SDK. Builder chooses lightweight persistence and feed parsing tools, concrete typography, group heuristics, responsive spacing and animation timings. Separate domain rules, platform integration and screen rendering so ranking and grouping can be meaningfully tested without a device. Working name: Launcher; application ID com.alexmollard.launcher.

Prefer a complete local-first implementation with a small dependency set. Real native functionality takes precedence over matching every generated icon or a mockup's fictional content.

## Delivery and verification

Deliver source, a reproducible Gradle wrapper, setup instructions and a debug APK. Verify ranking beyond eight apps, package removal, permission denial, widget binding/configuration cancellation and recreation, persisted settings/tasks, offline behaviour, feed selection limit, and gesture directions. Run build, unit tests and Android lint. Exercise app launching, navigation, search and a real hosted widget on the emulator; inspect screenshots rather than relying on compilation.

The physical S25 Ultra was connected earlier but was absent from the latest adb inventory; only emulator-5554 was connected. Do not claim physical-device verification without reconnecting it. Target every adb command by serial. Do not clear other apps, replace Ironvellum, modify the current wallpaper or force a new default Home app. The user can open the launcher for inspection and choose it as default through Android's standard selector. Real widget binding, Usage Access and calendar access remain Android user-controlled consent steps.

News/weather require internet; the app grid, launching, local history, tasks and cached content remain usable offline. Third-party icon coverage and widget resizing depend on their providers. Samsung's system Recents/task switcher and navigation remain system-controlled.

## Out of scope

Root access, replacement of Samsung's system task switcher, live screenshots of other apps, work/private profiles, launcher sync accounts, full article republication, automatic CI, Play Store publication and changing the Ironvellum application itself.

## Primary platform references

- Android widget hosting: https://developer.android.com/develop/ui/views/appwidgets/host
- Usage events and access: https://developer.android.com/reference/android/app/usage/UsageStatsManager
- Wallpaper access: https://developer.android.com/reference/android/app/WallpaperManager

## Review status

Independent builder check completed: nothing important left unresolved. Approved by the user in chat before implementation. Visual and interaction design above comes from the approved conversation; implementation defaults are called out separately.

Gesture refinement approved on 19 October: Apps/Recents and Your space track the finger continuously and settle on release. Your space sits left of Home. Home swipe-down opens the system notification shade; Home swipe-left remains unassigned pending discussion.
