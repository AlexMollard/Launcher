# Launcher

An Android home screen that stays out of the way: your wallpaper, five apps and the weather. Everything else is one swipe away.

Built with Kotlin and Jetpack Compose for Android 12 and newer. No account, no analytics, no backend.

![Three Launcher screens: Apps with suggestions and groups, Home with five dock icons over a sunset wallpaper, and Your space with trams, calendar, weather and tasks](docs/images/hero.webp)

## Getting around

| From Home | Opens |
| --- | --- |
| Swipe up | **Apps**, with **Recents** in the next tab |
| Swipe right | **Your space**, a personal dashboard |
| Swipe left | **Pins**, up to 12 more apps along the edge |
| Swipe down | Android notifications |
| Long press | Home options and settings |
| Double tap | Locks the screen, if you turn it on |

![Four Launcher screens: the Pins panel, Recents, the seven-day forecast in Your space, and the actions for one app](docs/images/details.webp)

## What it does

**Apps.** Sorted into groups, A–Z or by most used, with a row of suggestions for the time of day. Long press an app to dock, pin, rename, group, hide or uninstall it.

**Search.** Finds apps, shortcuts, settings, contacts and saved stories, and works out sums. Contacts are off until you allow them.

**Your space.** Reorder or hide any section:

- **Trams:** live Melbourne departures from [tramTRACKER](https://tramtracker.com.au/)
- **Calendar and tasks:** your next appointment and a simple to-do list
- **Weather:** the next six hours, rain chance and a seven-day view, from [Open-Meteo](https://open-meteo.com/)
- **Widgets:** real Android widgets from your other apps
- **AI model releases:** an unread inbox of announcements from eight sources
- **Worth a look:** up to six stories from RSS or Atom feeds you choose
- **Proton Mail:** recent alerts from the installed app

**Your look.** Four included wallpapers, your own photo or the system wallpaper, with an accent colour matched to the image. Icons can be monochrome, full colour or from a Nova or ADW icon pack.

![Home with each included wallpaper: Amber rooftops, City afterglow, Moonlit garden and Alpine horizon](docs/images/wallpapers.webp)

## Install

There is no published download yet, so build it yourself. You need JDK 21 and Android SDK platform 37.

```powershell
git clone https://github.com/AlexMollard/Launcher.git
cd Launcher
.\gradlew.bat :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Open **Launcher**, then choose **Settings → Apps & gestures → Default home app** to make it your Home screen.

For daily use, build the signed release version instead: it is much smaller and faster. See [Building Launcher](docs/building.md).

## Privacy

Settings, tasks and app history stay on your phone. Android's cloud backup is off; **Settings → Back up & restore** writes a file only where you choose, and leaves out app history.

Launcher contacts Open-Meteo, tramTRACKER, and the feeds and image hosts behind your stories directly. It never asks for your location.

<details>
<summary><strong>Optional permissions</strong></summary>

| Access | Used for |
| --- | --- |
| Calendar | Showing your next appointment (read only) |
| Contacts | Including contacts in search |
| Usage access | Counting apps opened outside Launcher in Recents and suggestions |
| Notification access | Notification dots and Proton Mail alerts |
| Accessibility service | Double tap to lock; it reads no screen content |

Android asks you to confirm each widget you add and each app you uninstall.

</details>

<details>
<summary><strong>Known limits</strong></summary>

- Work and private profiles are not supported.
- Recents shows apps you opened, not Android's running tasks.
- Trams, feeds and announcements rely on public endpoints that can change. Saved results stay visible when they fail.
- AI model releases are checked when Your space opens, at most hourly. There are no background alerts, and some releases can be missed.
- Icon packs only change the apps they cover.

</details>

## Development

[Building Launcher](docs/building.md) covers release signing, the baseline profile, tests and the code layout. Test records are in [verification/results.md](verification/results.md).

Launcher is an early personal project (0.1). Screenshots use an emulator with example data.
