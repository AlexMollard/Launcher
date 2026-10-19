# Your space polish implementation plan

> **For agentic workers:** Use executing-plans or subagent-driven-development to implement tasks below.

**Goal:** Compact the tram card, improve dashboard rhythm and make AI releases feel like a readable inbox.

**Architecture:** Keep existing Compose screens, stable section IDs and data repositories. Persist selected tram stop by key in LocalStore; a small selection policy resolves missing/deleted stops. Reuse palette and serif section heading treatment. Release presentation groups announcements conservatively without deleting source entries.

**Tech Stack:** Existing Kotlin, Compose, SharedPreferences and JUnit; no new dependencies.

**Spec:** User approved recommendations 1, 2 and 3 in chat: City / Home selector remembering choice, consistent spacing/headings across Your space, related release announcements grouped, new releases easy to spot and unread retained until explicit dismissal. Preserve current visual style.

## Constraints

- Preserve existing saved stops, early countdown buffer, refresh/offline behavior, tasks, widget bindings, theme and read IDs.
- No recurring notifications, new feed providers, API accounts or fabricated intelligence scores.
- Both journey tabs remain accessible with large text. Extra saved stops use destination names; deleted selection safely falls back.
- Section reordering/hiding continues to work. Do not add always-visible setup controls.
- Use only emulator-5556 (LauncherVerify) and connected S25 DEVICE_SERIAL; leave emulator-5554 alone.
- User's existing README change remains unstaged.

## Tasks

- [x] Add tested selected-stop resolution and persistent choice; compact animated City / Home selector and single journey view.
- [x] Normalize dashboard heading sizes and spacing while preserving native widget content and clean empty sections.
- [x] Improve release inbox presentation and conservative grouping, preserve unread until explicitly marked read; test grouping/data retention.
- [x] Build/unit/lint, dedicated emulator interaction/persistence/font checks and screenshots; install final build on S25, review changes, update graph and results.

## Verification focus

- No saved stop, one stop, third stop, deleted remembered stop.
- City/Home persistence after restart, quick repeated switches, offline status remains clear.
- Related groups never merge different models or versions; source articles remain accessible.
- Opening releases does not silently dismiss them; read state remains available under All.
- Large text wraps and sheets remain scrollable.

## Evidence and rulings

- Ruling: City / Home aliases apply to the existing Flinders Street Station and Example Terminus destinations. Other destinations retain their names. Persist stop key rather than row position; a missing key falls back safely without deleting stops.
- Ruling: grouping is deliberately conservative duplicate grouping (same publisher and normalized headline), not speculative model-family clustering. Every source article and ID remains available. Different versions and publishers remain distinct.
- Red test compilation exposed missing selection/grouping helpers; implemented them and passed all 73 tests. Final assembleDebug and lintDebug passed with zero errors.
- Dedicated-emulator checks passed single-journey City/Home rendering, persisted selection after restart, repeated switches, unchanged unread IDs on browser launch, explicit read persistence, All view, options/coverage and 200 percent font. Font scale restored to original 1.0 with readback. Screenshots inspected for wrapping and clipping.
- Fresh source review found no blocking defects; it highlighted the grouping scope above.
- Final replacement install succeeded on S25 DEVICE_SERIAL. Phone locked during visual validation; screenshots/interactions use LauncherVerify. Existing user data retained.
