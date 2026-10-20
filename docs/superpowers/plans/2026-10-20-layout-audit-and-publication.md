# Layout audit and GitHub publication

Publish the full existing project and commit history to AlexMollard/Launcher. Preserve the launcher style and behavior while fixing demonstrated layout issues; document the actual app and its limitations. No automated CI workflows or paid services.

## Focused changes

1. Adapt shared menus, section controls and gesture help to narrow windows, enlarged text and the keyboard.
2. Give Apps, Recents and the AI inbox scrolling headers; choose app columns from usable width and font scale, with regression tests.
3. Replace the stale README with current setup, navigation, integrations and privacy documentation. Add clean emulator screenshots.
4. Record verification evidence, review tracked assets and credential exclusions, then publish the existing history plus focused commits to the empty remote.

## Verification

- Build debug APK, unit tests and Android lint.
- LauncherVerify emulator only: stock density/font, stock density with 200% text, 540 density with 200% text, plus portrait keyboard cases. Per the user's update, lock Launcher to portrait and verify that rotation does not rotate its pages or settings; launched apps retain their own orientation.
- Inspect main screens, settings categories and shared popup forms; prove content and dismissal controls remain reachable. Inspect real screenshots as well as UI bounds.
- Restore density, text size and rotation settings with readback.
- Inspect staged diff, ignored private data, historical credential patterns and remote state before publishing. Do not squash or force-push.
