# Building Launcher

[Back to the README](../README.md)

## Requirements

- JDK 21
- Android SDK platform 37 and platform-tools
- `ANDROID_HOME`, or a `local.properties` file containing `sdk.dir=C\:/Users/you/AppData/Local/Android/Sdk`

Minimum SDK is 31 and target SDK is 36. The Gradle wrapper is pinned by checksum.

## Build and test

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

If Java's Unix-domain selector stops Gradle from starting on Windows, use the helper, which falls back to TCP for that process only:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File tools/build.ps1
```

The repository uses CRLF line endings. On macOS or Linux, convert `gradlew` to LF and run `chmod +x gradlew` first; that build has not been tested.

## Release build

The release build is shrunk with R8 and carries a baseline profile, so Android compiles startup and scrolling code ahead of time.

1. Create a signing key once:

   ```powershell
   keytool -genkeypair -keystore "$env:USERPROFILE\.android\launcher-release.jks" -storetype PKCS12 -alias launcher -keyalg RSA -keysize 4096 -validity 36500
   ```

2. Describe it in `%USERPROFILE%\.android\launcher-release.properties`, or in a file named by `LAUNCHER_SIGNING`:

   ```properties
   storeFile=C:/Users/you/.android/launcher-release.jks
   storePassword=...
   keyAlias=launcher
   keyPassword=...
   ```

3. Build and install:

   ```powershell
   .\gradlew.bat :app:assembleRelease
   adb install -r app/build/outputs/apk/release/app-release.apk
   ```

Without the properties file the APK is unsigned and will not install.

**Back up the key and the properties file.** Android only updates an installed app when the new build has the same signature. Changing keys, including moving from a debug build to a release build, means uninstalling first, which deletes Launcher's data. Make a backup in **Settings → Back up & restore** before you do.

## Baseline profile

Refresh it after large interface changes, with one device or emulator on Android 13 or newer connected:

```powershell
.\gradlew.bat :app:generateBaselineProfile
```

Commit the result in `app/src/release/generated/baselineProfiles/`. On Windows, use a short checkout path: `adb` cannot install the test APK if its full path is over 260 characters.

## Code layout

```text
app/src/main/java/com/alexmollard/launcher/
├── core/       Settings storage, ranking, search sums and gesture rules
├── platform/   Installed apps, icons, icon packs and usage history
├── ui/         Home, Apps, Recents, Pins, Your space and settings
├── content/    Weather, calendar and feeds
├── tram/       Stops, departures and countdowns
├── releases/   AI announcement sources and unread state
├── proton/     Proton Mail notification alerts
└── widgets/    Android widget hosting
```

- Unit tests are in `app/src/test/`.
- `baselineprofile/` only drives the app to record its startup profile.
- `verification/` holds emulator interaction scripts and [their results](../verification/results.md). Check which device a script selects before running it.
- Debug builds include a small test widget; release builds leave it out.
- There is no automatic CI.
