# Graph Report - Launcher  (2026-10-19)

## Corpus Check
- 44 files · ~106,162 words
- Verdict: corpus is large enough that graph structure adds value.

## Summary
- 418 nodes · 690 edges · 32 communities (28 shown, 4 thin omitted)
- Extraction: 90% EXTRACTED · 10% INFERRED · 0% AMBIGUOUS · INFERRED: 66 edges (avg confidence: 0.8)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `5398410c`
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

## God Nodes (most connected - your core abstractions)
1. `LocalStore` - 27 edges
2. `WidgetController` - 25 edges
3. `MainActivity` - 18 edges
4. `ContentRepository` - 16 edges
5. `PageMotion` - 13 edges
6. `String` - 11 edges
7. `HomeScreen()` - 11 edges
8. `RecentsScreen()` - 11 edges
9. `SpaceScreen()` - 11 edges
10. `Personal Android launcher` - 11 edges

## Surprising Connections (you probably didn't know these)
- `fetch()` --calls--> `ByteArray`  [INFERRED]
  app/src/main/java/com/alexmollard/launcher/content/ContentRepository.kt → app/src/main/java/com/alexmollard/launcher/core/BoundedInput.kt
- `SettingsScreen()` --calls--> `safeHttpsUrl()`  [INFERRED]
  app/src/main/java/com/alexmollard/launcher/ui/Settings.kt → app/src/main/java/com/alexmollard/launcher/content/FeedParser.kt
- `HomeScreen()` --calls--> `navigate()`  [INFERRED]
  app/src/main/java/com/alexmollard/launcher/ui/Screens.kt → app/src/main/java/com/alexmollard/launcher/ui/LauncherApp.kt
- `SettingsScreen()` --calls--> `PageHeader()`  [INFERRED]
  app/src/main/java/com/alexmollard/launcher/ui/Settings.kt → app/src/main/java/com/alexmollard/launcher/ui/Screens.kt
- `shot()` --calls--> `dump()`  [INFERRED]
  verification/capture_screens.py → verification/widget_probe.py

## Import Cycles
- None detected.

## Communities (32 total, 4 thin omitted)

### Community 0 - "Community 0"
Cohesion: 0.12
Nodes (13): Activity, Boolean, Bundle, Int, Intent, List, StateFlow, String (+5 more)

### Community 1 - "Community 1"
Cohesion: 0.12
Nodes (30): AppEntry, Boolean, LaunchRecord, List, AppEntry, Boolean, CalendarEntry, Int (+22 more)

### Community 2 - "Community 2"
Cohesion: 0.15
Nodes (14): Boolean, City, FeedSource, Int, LaunchRecord, List, Long, Set (+6 more)

### Community 3 - "Community 3"
Cohesion: 0.16
Nodes (16): Boolean, CalendarEntry, City, FeedSource, Int, List, Set, StateFlow (+8 more)

### Community 4 - "Community 4"
Cohesion: 0.12
Nodes (14): Int, List, String, Long, String, CalendarEntry, canonicalUrl(), City (+6 more)

### Community 5 - "Community 5"
Cohesion: 0.13
Nodes (9): Boolean, Bundle, Intent, WidgetController, Apps, ComponentActivity, ContentRepository, MainActivity (+1 more)

### Community 6 - "Community 6"
Cohesion: 0.18
Nodes (11): Boolean, Float, Int, List, Long, String, AppEntry, LaunchRecord (+3 more)

### Community 7 - "Community 7"
Cohesion: 0.16
Nodes (14): Boolean, Page, String, MainActivity, Palette, String, Weather, message() (+6 more)

### Community 8 - "Community 8"
Cohesion: 0.20
Nodes (5): Boolean, Int, widgetHeight(), WidgetSetupAction, WidgetRulesTest

### Community 9 - "Community 9"
Cohesion: 0.13
Nodes (3): Int, AdditionalRulesTest, RulesTest

### Community 10 - "Community 10"
Cohesion: 0.22
Nodes (10): Bundle, Int, IntArray, Intent, AppWidgetManager, AppWidgetProvider, Context, FixtureWidgetConfigurationActivity (+2 more)

### Community 11 - "Community 11"
Cohesion: 0.17
Nodes (11): Concrete behaviour, Delivery and verification, Implementation choices delegated to the builder, Intent and agreed design, Native functionality and data, Out of scope, Personal Android launcher, Primary platform references (+3 more)

### Community 12 - "Community 12"
Cohesion: 0.25
Nodes (4): Boolean, Long, readingRefreshDue(), ReadingRefreshPolicyTest

### Community 13 - "Community 13"
Cohesion: 0.27
Nodes (5): Int, ByteArray, readLimited(), BoundedInputTest, InputStream

### Community 14 - "Community 14"
Cohesion: 0.20
Nodes (9): Execution ledger, Global Constraints, Launcher Implementation Plan, Review Focus, Task 1: App foundation and domain rules, Task 2: Live content, Task 3: Native widget hosting, Task 4: Four-screen UI and settings (+1 more)

### Community 15 - "Community 15"
Cohesion: 0.36
Nodes (10): adb(), find(), home(), Run the launcher UI checks on the dedicated disposable AVD, never the owner's ph, raw(), shot(), swipe(), tap() (+2 more)

### Community 17 - "Community 17"
Cohesion: 0.33
Nodes (5): Build, Launcher, Use it, Verification, Your space

### Community 18 - "Community 18"
Cohesion: 0.60
Nodes (4): String, launcherPalette(), LauncherTheme(), Palette

### Community 19 - "Community 19"
Cohesion: 0.33
Nodes (5): Automated checks, Practical limits, Runtime checks, Verification record, Visual refinement

### Community 20 - "Community 20"
Cohesion: 0.13
Nodes (13): home(), Capture settled native screens on the dedicated emulator after UI verification., shot(), home(), Exercise live drawer movement and list handoff only on the dedicated emulator., title_y(), close_x(), home() (+5 more)

### Community 28 - "Community 28"
Cohesion: 0.22
Nodes (5): Int, IntArray, find(), PixelBounds, PixelBoundsTest

### Community 29 - "Community 29"
Cohesion: 0.26
Nodes (6): androidx, Float, Page, Job, PageMotion, panelDismissGestures()

### Community 31 - "Community 31"
Cohesion: 0.40
Nodes (3): Boolean, Float, DrawerRules

## Knowledge Gaps
- **77 isolated node(s):** `AppWidgetManager`, `Int`, `Bundle`, `Bundle`, `StateFlow` (+72 more)
  These have ≤1 connection - possible missing edges or undocumented components.
- **4 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `safeHttpsUrl()` connect `Community 3` to `Community 4`, `Community 7`?**
  _High betweenness centrality (0.132) - this node is a cross-community bridge._
- **Why does `JSONArray` connect `Community 3` to `Community 0`, `Community 2`?**
  _High betweenness centrality (0.131) - this node is a cross-community bridge._
- **Why does `SettingsScreen()` connect `Community 7` to `Community 1`, `Community 3`?**
  _High betweenness centrality (0.106) - this node is a cross-community bridge._
- **What connects `AppWidgetManager`, `Int`, `Bundle` to the rest of the system?**
  _83 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `Community 0` be split into smaller, more focused modules?**
  _Cohesion score 0.12222222222222222 - nodes in this community are weakly interconnected._
- **Should `Community 1` be split into smaller, more focused modules?**
  _Cohesion score 0.11740890688259109 - nodes in this community are weakly interconnected._
- **Should `Community 2` be split into smaller, more focused modules?**
  _Cohesion score 0.14717741935483872 - nodes in this community are weakly interconnected._