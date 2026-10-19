# Launcher

A native Android launcher with a wallpaper-first home, small favourites, a longer app history, automatically grouped apps, and a personal dashboard with real app widgets and a finite reading selection.

## Use it

Install `app/build/outputs/apk/debug/app-debug.apk` on Android 12 or newer. Open **Launcher** from your existing app drawer to inspect it. Long press the wallpaper for navigation and **Appearance & settings**. Choose **Choose default home app** when you want Android's Home gesture to use it.

- Swipe up on the lower **left**: grouped Apps. Search appears with the keyboard closed until tapped.
- Swipe up on the lower **right**: Recents, with optional larger app rows.
- Swipe **right**: Your space, which follows your finger in from the left. Swipe left to return.
- Swipe **down on Home**: system notifications. Inside Apps/Recents, drag down from the heading or the top of the list to close.
- Back returns to Home. Drag downward on the Apps/Recents heading to dismiss. Upward launch gestures begin above the system navigation region.
- Long press an app to change its group, edit the four favourites, or open app info. Tap a group heading to collapse it.

Home uses the current system wallpaper without replacing it. To use that same artwork behind the blurred pages, select its original image in settings. Android can restrict reading the system wallpaper pixels, so the other pages otherwise use a matching translucent theme surface. Warm, cool, light and wallpaper-derived palettes are included. Icons use each app's monochrome adaptive icon when available, with its real icon as a fallback.

## Your space

Tasks are editable and local. Calendar access is optional and read-only. Weather uses a city you choose rather than device location; readings show their update time and can be refreshed in settings. Weather is provided by [Open-Meteo](https://open-meteo.com/) under its applicable non-commercial API terms; review these before distributing commercially.

**Add widget** hosts actual Android widgets, including Ironvellum's workout widget. Android may request consent and the provider may open its setup screen. Each widget keeps its own styling and actions. **Edit** exposes ordering, resizing where the provider supports it, and removal. The launcher creates a separate widget instance; existing Samsung home-screen widgets remain untouched.

Reading uses public RSS/Atom feeds: GamingOnLinux, GPUOpen and Hugging Face by default. Sources can be added/removed. Each edition contains at most six deduplicated stories balanced across categories, with a featured article and supporting entries. Bookmarks are saved separately from the current edition. Headlines open at the original publisher; article bodies are not republished. Refresh failures retain cached content and show a stale/offline message. No AI service or account is required.

Recents is this launcher's local app-launch history, with a small bounded frequency boost. Optional Android Usage Access incorporates launches made elsewhere. It does not replace Samsung's system task switcher, and the larger view is not a live screenshot of another app. Personal-profile apps are supported; work/private profiles are outside this version's scope.

## Build

JDK 21 or newer, Android SDK platform 37 and an SDK path in ignored `local.properties` are required. The project pins AGP 9.4.0, Kotlin Compose 2.4.20, Compose BOM 2026.09.00 and Gradle 9.7.1. Minimum SDK 31; target SDK 36. The wrapper uses Gradle's verified distribution mechanism.

```powershell
# Example local.properties line (forward slashes, escaped drive colon):
# sdk.dir=C\:/Users/yourname/AppData/Local/Android/Sdk
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

From the Windows Codex desktop process, Java's Unix-domain selector can fail before Gradle compiles. `tools/build.ps1` applies a process-local TCP fallback and restores its environment afterwards; it changes no installed JDK or global setting.

```powershell
powershell -ExecutionPolicy Bypass -File tools/build.ps1
```

Install explicitly onto one device; do not run unscoped connected tests when the owner's phone is attached:

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" devices -l
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" -s emulator-5554 install -r app/build/outputs/apk/debug/app-debug.apk
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" -s emulator-5554 shell am start -W -n com.alexmollard.launcher/.MainActivity
```

The debug build includes a **Launcher test widget** with a real native counter and required configuration screen, allowing widget hosting to be verified without installing or changing Ironvellum. It is absent from release builds. This is a development APK signed with the local debug key, not a store release.

The showcase wallpaper is included at `assets/wallpapers/amber-bridge.png`. Select it through Settings → Choose wallpaper image and choose the Warm palette to reproduce the amber demo.

## Verification

See [verification/results.md](verification/results.md) for the current build, unit-test, lint and emulator evidence. Device screenshots are local, ignored files under `verification/screenshots/`. The physical S25 Ultra was disconnected during implementation; physical-device verification is not claimed.

Source layout: `core` contains ranking, gestures and local state; `platform` handles installed apps and usage; `content` handles weather/calendar/feeds; `widgets` hosts providers; `ui` renders the four pages and settings. No login, analytics, paid backend or automatic CI is included.
