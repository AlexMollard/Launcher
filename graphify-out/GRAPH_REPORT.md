# Graph Report - Launcher  (2026-10-20)

## Corpus Check
- 85 files · ~746,601 words
- Verdict: corpus is large enough that graph structure adds value.

## Summary
- 763 nodes · 1229 edges · 61 communities (52 shown, 9 thin omitted)
- Extraction: 91% EXTRACTED · 9% INFERRED · 0% AMBIGUOUS · INFERRED: 115 edges (avg confidence: 0.8)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `f584a2f7`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- [[_COMMUNITY_Community 0|Community 0]]
- [[_COMMUNITY_Community 1|Community 1]]
- [[_COMMUNITY_Community 2|Community 2]]
- [[_COMMUNITY_Community 3|Community 3]]
- [[_COMMUNITY_Community 4|Community 4]]
- [[_COMMUNITY_Community 5|Community 5]]
- [[_COMMUNITY_Community 6|Community 6]]
- [[_COMMUNITY_Community 7|Community 7]]
- [[_COMMUNITY_Community 8|Community 8]]
- [[_COMMUNITY_Community 9|Community 9]]
- [[_COMMUNITY_Community 10|Community 10]]
- [[_COMMUNITY_Community 11|Community 11]]
- [[_COMMUNITY_Community 12|Community 12]]
- [[_COMMUNITY_Community 13|Community 13]]
- [[_COMMUNITY_Community 14|Community 14]]
- [[_COMMUNITY_Community 15|Community 15]]
- [[_COMMUNITY_Community 16|Community 16]]
- [[_COMMUNITY_Community 17|Community 17]]
- [[_COMMUNITY_Community 18|Community 18]]
- [[_COMMUNITY_Community 19|Community 19]]
- [[_COMMUNITY_Community 20|Community 20]]
- [[_COMMUNITY_Community 25|Community 25]]
- [[_COMMUNITY_Community 26|Community 26]]
- [[_COMMUNITY_Community 28|Community 28]]
- [[_COMMUNITY_Community 29|Community 29]]
- [[_COMMUNITY_Community 30|Community 30]]
- [[_COMMUNITY_Community 31|Community 31]]
- [[_COMMUNITY_Community 32|Community 32]]
- [[_COMMUNITY_Community 33|Community 33]]
- [[_COMMUNITY_Community 35|Community 35]]
- [[_COMMUNITY_Community 36|Community 36]]
- [[_COMMUNITY_Community 37|Community 37]]
- [[_COMMUNITY_Community 38|Community 38]]
- [[_COMMUNITY_Community 39|Community 39]]
- [[_COMMUNITY_Community 40|Community 40]]
- [[_COMMUNITY_Community 41|Community 41]]
- [[_COMMUNITY_Community 42|Community 42]]
- [[_COMMUNITY_Community 43|Community 43]]
- [[_COMMUNITY_Community 44|Community 44]]
- [[_COMMUNITY_Community 45|Community 45]]
- [[_COMMUNITY_Community 46|Community 46]]
- [[_COMMUNITY_Community 47|Community 47]]
- [[_COMMUNITY_Community 48|Community 48]]
- [[_COMMUNITY_Community 49|Community 49]]
- [[_COMMUNITY_Community 50|Community 50]]
- [[_COMMUNITY_Community 51|Community 51]]
- [[_COMMUNITY_Community 52|Community 52]]
- [[_COMMUNITY_Community 53|Community 53]]
- [[_COMMUNITY_Community 54|Community 54]]
- [[_COMMUNITY_Community 56|Community 56]]
- [[_COMMUNITY_Community 57|Community 57]]

## God Nodes (most connected - your core abstractions)
1. `LocalStore` - 28 edges
2. `WidgetController` - 27 edges
3. `Verification record` - 21 edges
4. `MainActivity` - 18 edges
5. `ContentRepository` - 17 edges
6. `MenuAction()` - 17 edges
7. `LauncherSheet()` - 14 edges
8. `PinnedPanel()` - 14 edges
9. `dump()` - 14 edges
10. `PageMotion` - 13 edges

## Surprising Connections (you probably didn't know these)
- `parseReleasePage()` --calls--> `safeHttpsUrl()`  [INFERRED]
  app/src/main/java/com/alexmollard/launcher/releases/ReleaseRepository.kt → app/src/main/java/com/alexmollard/launcher/content/FeedParser.kt
- `saved()` --calls--> `safeHttpsUrl()`  [INFERRED]
  app/src/main/java/com/alexmollard/launcher/releases/ReleaseRepository.kt → app/src/main/java/com/alexmollard/launcher/content/FeedParser.kt
- `saved()` --calls--> `JSONArray`  [INFERRED]
  app/src/main/java/com/alexmollard/launcher/releases/ReleaseRepository.kt → app/src/main/java/com/alexmollard/launcher/core/LocalStore.kt
- `ProtonSection()` --calls--> `message()`  [INFERRED]
  app/src/main/java/com/alexmollard/launcher/proton/ProtonSection.kt → app/src/main/java/com/alexmollard/launcher/ui/LauncherApp.kt
- `ReleaseSection()` --calls--> `groupReleases()`  [INFERRED]
  app/src/main/java/com/alexmollard/launcher/releases/ReleaseSection.kt → app/src/main/java/com/alexmollard/launcher/releases/ReleaseRules.kt

## Import Cycles
- None detected.

## Communities (61 total, 9 thin omitted)

### Community 0 - "Community 0"
Cohesion: 0.12
Nodes (12): Boolean, Bundle, Int, Intent, List, StateFlow, String, AppWidgetHostView (+4 more)

### Community 1 - "Community 1"
Cohesion: 0.34
Nodes (17): apps(), bounds(), configure(), dump(), find(), home(), matches(), passed() (+9 more)

### Community 2 - "Community 2"
Cohesion: 0.14
Nodes (15): Boolean, City, FeedSource, Int, LaunchRecord, List, Long, Set (+7 more)

### Community 3 - "Community 3"
Cohesion: 0.07
Nodes (34): Boolean, ByteArray, CalendarEntry, City, FeedSource, Int, JSONObject, List (+26 more)

### Community 4 - "Community 4"
Cohesion: 0.14
Nodes (17): Boolean, MainActivity, Palette, Story, String, Boolean, Page, String (+9 more)

### Community 5 - "Community 5"
Cohesion: 0.13
Nodes (9): Boolean, Bundle, Intent, LocalStore, WidgetController, Apps, ComponentActivity, ContentRepository (+1 more)

### Community 6 - "Community 6"
Cohesion: 0.18
Nodes (11): Boolean, Float, Int, List, Long, String, AppEntry, LaunchRecord (+3 more)

### Community 7 - "Community 7"
Cohesion: 0.10
Nodes (35): AppEntry, Boolean, LaunchRecord, List, AppEntry, Boolean, List, MainActivity (+27 more)

### Community 8 - "Community 8"
Cohesion: 0.20
Nodes (5): Boolean, Int, widgetHeight(), WidgetSetupAction, WidgetRulesTest

### Community 9 - "Community 9"
Cohesion: 0.13
Nodes (3): Int, AdditionalRulesTest, RulesTest

### Community 10 - "Community 10"
Cohesion: 0.20
Nodes (11): Activity, Bundle, Int, IntArray, Intent, AppWidgetManager, AppWidgetProvider, Context (+3 more)

### Community 11 - "Community 11"
Cohesion: 0.17
Nodes (11): Concrete behaviour, Delivery and verification, Implementation choices delegated to the builder, Intent and agreed design, Native functionality and data, Out of scope, Personal Android launcher, Primary platform references (+3 more)

### Community 12 - "Community 12"
Cohesion: 0.25
Nodes (4): Boolean, Long, readingRefreshDue(), ReadingRefreshPolicyTest

### Community 13 - "Community 13"
Cohesion: 0.24
Nodes (5): ByteArray, Int, readLimited(), BoundedInputTest, InputStream

### Community 14 - "Community 14"
Cohesion: 0.20
Nodes (9): Execution ledger, Global Constraints, Launcher Implementation Plan, Review Focus, Task 1: App foundation and domain rules, Task 2: Live content, Task 3: Native widget hosting, Task 4: Four-screen UI and settings (+1 more)

### Community 15 - "Community 15"
Cohesion: 0.36
Nodes (10): adb(), find(), home(), Run the launcher UI checks on the dedicated disposable AVD, never the owner's ph, raw(), shot(), swipe(), tap() (+2 more)

### Community 17 - "Community 17"
Cohesion: 0.22
Nodes (8): Appearance, Build from source, Development and verification, Install and permissions, Launcher, Navigation, Privacy and data, Your space

### Community 18 - "Community 18"
Cohesion: 0.39
Nodes (8): android, Int, String, Color, launcherPalette(), LauncherTheme(), Palette, wallpaperAccent()

### Community 19 - "Community 19"
Cohesion: 0.09
Nodes (21): Apps performance, Proton, and UV, Automated checks, Compact journeys, dashboard rhythm and AI release inbox, Consistent interaction motion and Home-aligned pager, Content-first screens and explicit management controls, Direct gesture navigation, Five-app dock, weather target, hidden history and pinned apps, One-minute early tram countdown (+13 more)

### Community 20 - "Community 20"
Cohesion: 0.09
Nodes (22): home(), Capture settled native screens on the dedicated emulator after UI verification., shot(), dump(), home(), labels(), Recents/Apps paging regression on LauncherVerify only., swipe() (+14 more)

### Community 28 - "Community 28"
Cohesion: 0.22
Nodes (5): Int, IntArray, find(), PixelBounds, PixelBoundsTest

### Community 29 - "Community 29"
Cohesion: 0.26
Nodes (6): androidx, Float, Page, Job, PageMotion, panelDismissGestures()

### Community 31 - "Community 31"
Cohesion: 0.27
Nodes (5): Boolean, Float, Long, Page, DrawerRules

### Community 32 - "Community 32"
Cohesion: 0.15
Nodes (10): Boolean, List, String, NotificationListenerService, ProtonAlertTest, acceptsProtonAlert(), MailAlert, ProtonAlerts (+2 more)

### Community 33 - "Community 33"
Cohesion: 0.08
Nodes (33): MainActivity, Palette, MainActivity, Palette, String, Boolean, String, Unit (+25 more)

### Community 35 - "Community 35"
Cohesion: 0.50
Nodes (3): home(), menu(), Menu/navigation animation smoke test on the dedicated emulator.

### Community 36 - "Community 36"
Cohesion: 0.50
Nodes (3): dump(), home(), Five-slot dock drag/persistence regression on LauncherVerify only.

### Community 37 - "Community 37"
Cohesion: 0.60
Nodes (4): dump(), home(), labels(), Normal content versus explicit management controls on LauncherVerify.

### Community 38 - "Community 38"
Cohesion: 0.16
Nodes (13): JSONObject, List, String, TramStop, Boolean, List, MainActivity, TramStop (+5 more)

### Community 39 - "Community 39"
Cohesion: 0.18
Nodes (10): Boolean, List, Long, String, TramStop, TramDeparture, TramDirection, TramRules (+2 more)

### Community 40 - "Community 40"
Cohesion: 0.10
Nodes (22): List, Long, Set, Story, String, Boolean, List, Set (+14 more)

### Community 41 - "Community 41"
Cohesion: 0.33
Nodes (6): Int, List, Set, String, SpaceSection, SpaceSections

### Community 42 - "Community 42"
Cohesion: 0.48
Nodes (5): arrange(), dump(), home(), Your space ordering/visibility regression on LauncherVerify only; preserve conte, space()

### Community 45 - "Community 45"
Cohesion: 0.40
Nodes (4): Evidence and rulings, Global constraints and examples, Tasks, Tram card and Your space layout implementation plan

### Community 47 - "Community 47"
Cohesion: 0.36
Nodes (5): dump(), inbox(), labels(), Release inbox interaction on LauncherVerify only; never edits phone data., tap_text()

### Community 48 - "Community 48"
Cohesion: 0.43
Nodes (5): dump(), labels(), Compact journey tabs and persistence on dedicated LauncherVerify; preserve conte, space(), tap_text()

### Community 49 - "Community 49"
Cohesion: 0.33
Nodes (5): Constraints, Evidence and rulings, Tasks, Verification focus, Your space polish implementation plan

### Community 51 - "Community 51"
Cohesion: 0.29
Nodes (11): bounds(), dump(), home(), labels(), long_text(), open_pins(), prefs(), Pinned rail gestures and persistence on LauncherVerify; restore only fixture pin (+3 more)

### Community 52 - "Community 52"
Cohesion: 0.33
Nodes (5): Constraints, Evidence and rulings, Review focus, Right-side pinned apps panel implementation plan, Tasks

### Community 53 - "Community 53"
Cohesion: 0.38
Nodes (11): Long, MainActivity, Palette, String, TramStop, clock(), openTracker(), TramCard() (+3 more)

### Community 54 - "Community 54"
Cohesion: 0.40
Nodes (3): Float, Int, LayoutRules

### Community 57 - "Community 57"
Cohesion: 0.50
Nodes (3): Focused changes, Layout audit and GitHub publication, Verification

## Knowledge Gaps
- **148 isolated node(s):** `AppWidgetManager`, `Int`, `Bundle`, `Bundle`, `StateFlow` (+143 more)
  These have ≤1 connection - possible missing edges or undocumented components.
- **9 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `JSONArray` connect `Community 3` to `Community 40`, `Community 0`, `Community 2`?**
  _High betweenness centrality (0.126) - this node is a cross-community bridge._
- **Why does `SpaceSectionSettings()` connect `Community 33` to `Community 0`, `Community 7`?**
  _High betweenness centrality (0.112) - this node is a cross-community bridge._
- **What connects `AppWidgetManager`, `Int`, `Bundle` to the rest of the system?**
  _166 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `Community 0` be split into smaller, more focused modules?**
  _Cohesion score 0.12312312312312312 - nodes in this community are weakly interconnected._
- **Should `Community 2` be split into smaller, more focused modules?**
  _Cohesion score 0.14015151515151514 - nodes in this community are weakly interconnected._
- **Should `Community 3` be split into smaller, more focused modules?**
  _Cohesion score 0.06994535519125683 - nodes in this community are weakly interconnected._
- **Should `Community 4` be split into smaller, more focused modules?**
  _Cohesion score 0.14285714285714285 - nodes in this community are weakly interconnected._