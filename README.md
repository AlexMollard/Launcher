# Launcher

A wallpaper-first Android launcher built with Kotlin and Jetpack Compose. Five small favourites stay on Home; apps, recent history, extra pins and a personal dashboard are a gesture away.

Launcher is an early development project for phones running Android 12 and newer. It uses local preferences and optional public data sources, with no Launcher account or paid backend.

| Home | Apps | Pins |
| --- | --- | --- |
| <img src="docs/images/home.png" width="230" alt="Home with Alpine horizon wallpaper, weather and five small dock icons"> | <img src="docs/images/apps.png" width="230" alt="All apps with themed icons and search"> | <img src="docs/images/pins.png" width="230" alt="Pinned apps anchored to the right edge over the wallpaper"> |

Emulator screenshots with an included wallpaper and example setup.

## Navigation

| From Home | Opens |
| --- | --- |
| Swipe up from the left | Apps: automatic groups, optional All apps view and search |
| Swipe up from the right | Recents: app-launch history |
| Swipe right | Your space: personal dashboard |
| Swipe left | Pins: a slim panel along the right edge |
| Swipe down | Android notifications, where supported by the device |
| Long press the wallpaper | Home options and settings |

On phone-sized screens, Launcher stays in portrait, including settings and menus. [Android may override this preference on larger displays](https://developer.android.com/develop/adaptive-apps/guides/app-orientation-aspect-ratio-resizability). Apps opened from it keep their own rotation behaviour.

Drawers and side panels follow your finger. Swipe down to dismiss Apps or Recents; swipe sideways between them. Close Pins by swiping right, tapping outside or pressing Back. Search keeps the keyboard closed until you tap the field.

Long press an app for its actions: choose a group, add it to the five-app dock, pin it, hide it from Recents, or open Android app info. Hidden recent apps remain in All apps. Drag dock apps directly on Home to rearrange them; accessible move actions are also available. Pins supports up to 12 extra apps, separately from the dock and recent history.

Apps opens with up to one row of **Suggested** apps: the ones you usually open around this time of day, counted on the phone from your own launches (and Usage Access, if allowed). Dock apps are never suggested, and the row appears once an app has a few launches near the current hour.

Recents combines local launch history with a bounded frequency boost. Optional Usage Access includes launches made outside Launcher. It is separate from Android's running-task switcher; its alternative larger view does not show live app previews. Work and private profiles are outside this version's scope.

## Appearance

Choose an included wallpaper, select your own photo, or keep the system wallpaper under **Settings → Appearance**. **Match wallpaper** derives the accent from the image; Warm, Cool and Light palettes are available too. These choices affect Launcher without replacing the system or lock-screen wallpaper.

App icons use monochrome adaptive artwork where the app provides it, with normal icons as a fallback. **Settings → Appearance → Icon pack** uses any installed pack in the common Nova / ADW format instead; apps the pack doesn't cover keep their own icon. Times follow Android's 12/24-hour setting unless you choose one under **Settings → Appearance → Time**. The included gallery contains anime-style city, mountain and night scenes. If Android restricts access to the system wallpaper image, choosing its original photo lets Launcher use it behind the other pages too.

<img src="docs/images/wallpapers.png" width="300" alt="Included wallpaper gallery with matching colour choices">

## Your space

Open **Your space → ⋯ → Arrange sections** to reorder or hide sections. Hiding a section keeps its saved data. Setup and editing controls live in menus so the dashboard stays focused on content.

- **Trams:** save stops and directions, switch between journeys and refresh from the card. Journeys to Flinders Street Station show as City; others show their destination unless you name them (for example Home or Work). Names are stored only on the phone and in backups you make; they are never sent anywhere. Departures come from the public [tramTRACKER web service](https://tramtracker.com.au/), without an account or API key. Live countdowns include a one-minute early buffer and clamp to “Due”. Cached offline results show clock times and their age instead. Public web endpoints can change or become unavailable.
- **Calendar and tasks:** optional read-only Android calendar access for your next appointment, alongside editable local tasks. Calendar apps must expose events through Android's calendar provider; this is not a direct Proton Calendar account integration.
- **App widgets:** host real Android widgets, grouped by their provider app in the picker. Add them from the Your space menu, then enter edit mode to arrange, resize where supported, or remove them. Widgets keep their provider's appearance, actions and setup flow.
- **Proton Mail alerts:** optionally show recent active notifications from the installed Proton Mail app after granting Android notification access. This is a notification summary, not a full inbox or Proton account API. Calendar and VPN widgets depend on what the installed Proton apps provide.
- **Worth a look:** a finite edition of up to six deduplicated stories, balanced across categories, with thumbnails where available and local bookmarks. Default RSS sources are GamingOnLinux, GPUOpen and Hugging Face. Add or remove RSS/Atom sources in settings. Articles open at their publisher.
- **AI model releases:** a latest-announcement preview and an unread inbox, with duplicate grouping and explicit Mark read controls. Opening an article does not mark it read. Eight sources cover OpenAI, Google DeepMind, Google AI, Mistral, Hugging Face, NVIDIA, Anthropic and Meta AI. Checks run when Your space opens or resumes, at most hourly, with manual refresh available. Feed availability and headline filtering make coverage best effort; releases can be missed. There are no background release notifications. An [Artificial Analysis leaderboard](https://artificialanalysis.ai/leaderboards/models) link is provided; live scores are not embedded.

Home weather uses a city chosen in settings, without requesting device location. It includes temperature, conditions, today's high and low, feels-like, maximum UV index and when rain is next likely (an hour counts as wet at a 50% chance or more). Your space shows the next six hours with their rain chance; tap the strip or **Week** for seven days. Tapping Home weather opens your selected weather app, preferring Samsung Weather automatically when available. Pollen is not included. Weather and city search use [Open-Meteo](https://open-meteo.com/); review its applicable service terms before commercial distribution.

## Install and permissions

Build the release APK using the instructions below, then install `app/build/outputs/apk/release/app-release.apk`. It is about a sixth of the debug build's size and starts roughly four times faster. Open **Launcher** from your current app drawer to try it. To make the system Home gesture return to Launcher, use **Settings → Apps & gestures → Default home app** and select it in Android's chooser. You can change the default back through Android settings.

The development APK uses your local debug signing key. Updating an existing installation requires the same signing key; otherwise Android rejects the update. Uninstalling removes local Launcher data.

| Optional access | Purpose |
| --- | --- |
| Calendar | Read the next appointment from Android's calendar provider |
| Usage Access | Include app launches made outside Launcher in Recents |
| Widget binding | Let Android approve each hosted widget; providers may request configuration |
| Notification access | Show active Proton Mail alerts and notification dots on app icons |
| Contacts | Include contacts in search results; off until you turn it on |
| Uninstall requests | Ask Android to uninstall an app from its actions; Android confirms each one |
| Accessibility service | Lock the screen on a double tap of Home; it reads no screen content |
| Photo picker | Read the wallpaper image you choose |

Native widgets are separate instances from widgets on another launcher. Their provider apps retain their own accounts, permissions, data and network behaviour.

## Privacy and data

Settings, dock order, pins, tasks, reading state and caches are stored locally. There is no Launcher login, analytics service or application backend. Android backup is disabled for Launcher; Settings → Your data writes a backup only to a file you choose, and it leaves out app history. Proton alert previews are held in memory and cleared when the notification listener disconnects.

Online features contact their respective providers directly: Open-Meteo, tramTRACKER, selected feeds and publisher sites, and image hosts for story thumbnails. Those services receive normal network request information. External article and leaderboard links open in a browser. Cached content is retained after refresh failures, with stale or unavailable status where applicable.

## Build from source

Requirements:

- JDK 21 and Android SDK platform 37, with Android platform-tools for installation.
- An SDK path configured through `ANDROID_HOME` or an ignored `local.properties` file.
- Network access for the Gradle wrapper and dependencies on the first build.

The project pins Gradle **9.7.1**, Android Gradle Plugin **9.4.0**, Kotlin Compose plugin **2.4.20** and Compose BOM **2026.09.00**. Minimum SDK is **31**; target SDK is **36**. The wrapper distribution has a pinned SHA-256 checksum.

```powershell
git clone https://github.com/AlexMollard/Launcher.git
cd Launcher
# Example local.properties entry:
# sdk.dir=C\:/Users/yourname/AppData/Local/Android/Sdk
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
.\gradlew.bat :app:assembleRelease
```

The release build is shrunk with R8 and carries a baseline profile, so Android compiles startup and scrolling code ahead of time. It is signed with your own key, read from `%USERPROFILE%\.android\launcher-release.properties` (or the path in `LAUNCHER_SIGNING`):

```properties
storeFile=C:/Users/you/.android/launcher-release.jks
storePassword=...
keyAlias=launcher
keyPassword=...
```

Create the keystore once with `keytool -genkeypair -keystore <storeFile> -storetype PKCS12 -alias launcher -keyalg RSA -keysize 4096 -validity 36500`. Keep a copy of both files somewhere safe: Android only updates an installed app in place when the new build is signed with the same key, so building on another PC needs these two files too. Without the properties file, `assembleRelease` produces an unsigned APK.

To refresh the baseline profile after large UI changes, connect one device or emulator running Android 13 or later and run `.\gradlew.bat :app:generateBaselineProfile`, then commit `app/src/release/generated/baselineProfiles/`. On Windows the checkout path must be short: the test APK path has to stay under 260 characters for `adb` to install it.

This checkout uses Windows CRLF line endings. On macOS or Linux, convert `gradlew` to LF line endings, make it executable with `chmod +x gradlew`, then use `./gradlew` for the same tasks. The Unix build has not been verified here.

For Windows environments where Java's Unix-domain selector prevents Gradle from starting, the helper applies a process-local TCP fallback and restores its environment afterward:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File tools/build.ps1
```

Install onto an explicitly selected device:

```powershell
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
& $adb devices -l
$serial = "YOUR_DEVICE_SERIAL" # Copy the intended device's serial from the list.
& $adb -s $serial install -r app/build/outputs/apk/release/app-release.apk
& $adb -s $serial shell am start -W -n com.alexmollard.launcher/.MainActivity
```

## Development and verification

```text
app/src/main/java/com/alexmollard/launcher/
├── core/       Local preferences, ranking and gesture rules
├── platform/   Installed apps, icons, icon packs and usage history
├── ui/         Home, drawers, Pins, dashboard, themes and settings
├── content/    Weather, calendar and RSS/Atom reading
├── tram/       Stop selection, predictions, cache and countdowns
├── releases/   AI announcement sources and unread state
├── proton/     Proton Mail notification listener and UI
└── widgets/    Android widget hosting and management
```

Unit tests live in `app/src/test/`; the `baselineprofile/` module only drives the app to record the startup profile. [Verification results](verification/results.md#portrait-layout-audit-and-github-publication) record manual and automated checks; Python interaction scripts are under `verification/`. Inspect their device-selection requirements before running them. Personal captures and fixture data are ignored. The debug build also includes a native test widget with a configuration screen; release builds omit it. No automatic CI workflow is configured.

If a widget is missing, confirm its app is installed and offers Android widgets, then complete Android's binding/configuration prompts. If a data section is empty, check its setup and visibility in Your space. If the Home gesture returns elsewhere, select Launcher as Android's default home app. Network failures retain available caches; they cannot provide fresh departures, weather or announcements while offline.
