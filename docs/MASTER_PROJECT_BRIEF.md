# TASBI --- Personal Android App

## Master Project Brief & Product Specification

**Document purpose:** This is the single source of truth for explaining
the TASBI app to ChatGPT, Gemini, Claude, OpenCode, or another AI
assistant. It records the decisions made so far, the features visible in
the supplied reference PDF, the agreed design direction, and the
technical plan.

**Project status:** Planning / Blueprint\
**App name:** TASBI (working name; can be renamed later)\
**Owner:** Personal-use project\
**Platform:** Android only\
**Distribution:** Install APK directly on the owner's phones; no Play
Store publication planned\
**Repository:** Private GitHub repository\
**Ads / monetization:** None\
**Cloud sync:** Deferred to a later phase\
**Primary language for development:** Kotlin\
**UI framework:** Jetpack Compose

------------------------------------------------------------------------

# 1. Project Overview

TASBI is a personal, ad-free Islamic Dhikr/Tasbih counter application.
It should combine the practical functionality of the user's supplied
11-page reference-app PDF with a new, original, modern interface.

The app must be: - Beautiful, modern, minimal, and comfortable to use. -
Ocean-inspired in colour and atmosphere. - Glassmorphism-inspired, but
not dependent on expensive/heavy visual effects. - Lightweight,
responsive, and battery-conscious. - Fully usable offline from the first
release. - Reliable: counts and history must not disappear after app
closure or device restart. - Designed so cloud synchronization can be
added later without rewriting the whole app.

This is a **personal application**, not a commercial launch. Do not add
advertising, subscriptions, analytics SDKs, public user accounts, or
Play Store-specific features unless the owner explicitly changes the
scope.

## 1.1 Main product principle

**Functionality reference = the supplied Tasbi Counter PDF.\
Visual direction = the later Ocean Blue + Cyan + Aqua + Glassmorphism
storyboard.**

Do not copy the reference app's old visual design. Recreate its useful
functionality with an original visual identity.

------------------------------------------------------------------------

# 2. Decisions Confirmed by the Owner

These are explicit decisions, not suggestions:

1.  Build an Android-native application using **Kotlin + Jetpack
    Compose**.
2.  Do not use React, React Native, or a WebView-based app.
3.  Create a custom, modern, minimalistic UI; do not imitate the
    reference app's traditional look.
4.  Use an **Ocean colour theme**: deep ocean blue, navy, cyan, aqua,
    and restrained glow accents.
5.  Use tasteful **glassmorphism**: translucent panels/cards, subtle
    borders, soft highlights, and restrained blur.
6.  The app must be lightweight. The reference APK is approximately
    **4.8 MB**, and the owner wants our APK to be as small as reasonably
    possible. Treat 4.8 MB as an aspiration/benchmark, **not a
    guaranteed requirement**.
7.  The first version must work completely offline.
8.  Google/Gmail sign-in and cloud synchronization are **deferred until
    a later phase**. Do not make login or internet mandatory for V1.
9.  The app is for the owner's personal use. No Play Store upload is
    planned.
10. A **private GitHub repository** may be used for source-code backup
    and version history.
11. The following extra features are required in V1:
    -   Volume-button counting
    -   Daily reminder
    -   Automatic counter
    -   Undo last count
12. All features identified in the supplied reference PDF are required.
    Do not silently drop features or label them optional.
13. The app must have no ads.

------------------------------------------------------------------------

# 3. Reference PDF: Source-Based Feature Inventory

The owner supplied an 11-page scanned PDF named `tasbi counter.pdf`. The
following inventory is based on the visible screens in that PDF. Some
labels/icons are small or unclear; where exact behaviour is not shown,
the specification below describes the visible capability without
pretending that hidden implementation details are known.

## 3.1 Main Counter Screen --- PDF pages 1 and 11

Visible elements and capabilities: - Dhikr name/text displayed above the
counter. - Previous/next Dhikr navigation arrows. - Large circular
counter area. - Large digital/segment-style count display. - Count and
limit display (example shown: `0 / 33`). - Round count display (example
shown: `Rounds: 0`). - Timer display and timer controls. - Play/start
control for timer/automatic operation. - Edit control. - Statistics
shortcut. - Overflow/menu access. - Sound control. - Vibration
control. - Main count interaction. - Bottom navigation/action controls.

Required implementation: - Tap the main counter area to increment the
active counter. - Provide explicit increment and decrement controls. -
Show current count, target/limit, round number, and
progress/percentage. - Allow previous/next counter navigation. - Provide
Undo Last Count. - Provide reset with confirmation or a safe
undo/recovery path. - Show elapsed session/counting time accurately. -
Provide access to the counter list, statistics, and settings. - Give
clear visual feedback when a target/round is completed.

## 3.2 Counter List / Counter Management --- PDF page 2

Visible elements: - Screen title: Counter List. - Search icon. - Add
(`+`) control. - Overflow menu. - Multiple Dhikr cards/items. - Dhikr
name, including Arabic text. - Count value. - Lap value. - Limit
value. - Timer value. - Per-item edit icon. - Per-item reset icon. -
Per-item statistics/chart shortcut. - Delete icon on list items (the
first item appears selected/active and shows a selection indicator).

Required implementation: - Create multiple independent counters. - List
all saved counters. - Search counters by name. - Add a counter. - Edit a
counter. - Delete a counter, with confirmation. - Select/set an active
counter. - Reset an individual counter without accidentally resetting
other counters. - Display each counter's current count, lap/round,
target/limit, and timer. - Open individual counter statistics. -
Preserve each counter's own settings and history.

## 3.3 Statistics --- PDF pages 3 and 4

Visible summary cards: - Today - Streak - Lifetime

Visible period filters: - Today - Week - Month - 3M - 6M - 1Y

Visible statistics/chart information: - Period activity chart. -
Count/activity by day. - Average/day. - Active-day information. -
Calendar tab. - Month navigation. - Calendar day selection. - Monthly
summary including total, active days, and streak-related information.

Required implementation: - Today count. - Current streak. - Lifetime
total. - Period filters: Today, Week, Month, 3 Months, 6 Months, 1
Year. - Period activity chart. - Daily count/activity details. - Average
count per day. - Active days. - Calendar view with previous/next month
navigation. - Select a calendar date and inspect its activity. - Monthly
total and active-day summary. - Best streak. - Total rounds. - Total
counting time. - Individual-counter statistics. - Combined/all-counter
statistics. - Share/export a statistics summary.

Important: Do not fabricate data for dates before the app was installed
or before tracking began. Clearly distinguish zero activity from
unavailable historical data.

## 3.4 Main Menu --- PDF page 5

Visible menu entries: - Counter List - Settings - Theme - Change
Language - Rate us - Share app - About

Required personal-app adaptation: - Counter List: required. - Settings:
required. - Theme: required. - Change Language: required. - Share app:
provide Android share-sheet functionality for sharing the app APK or app
information where appropriate. - About: required. - Rate us: **do not
implement a Play Store rating link**, because the owner does not plan to
publish on Play Store. It may be omitted or replaced with a simple
app-information item. Do not invent a Play Store destination.

## 3.5 Settings --- PDF pages 6 and 7

Visible settings and controls: - Change Language. - Notification
reminder toggle. - Reminder time (example visible: 6:00 am). - Round
Complete Sound toggle. - Count Sound toggle. - Round Complete Vibration
toggle. - Count Vibration toggle. - Vibration intensity slider, with
minimum/maximum labels. - Volume button control toggle. - Round complete
alert toggle. - Timer toggle. - Auto Counter toggle. - Show counter name
toggle. - Rounds toggle. - Lap limit toggle. - Show percent toggle.

Required implementation: - Every visible setting must be functional, not
decorative. - Persist settings after app restart. - Reminder on/off and
configurable reminder time. - Separate count sound and round-completion
sound controls. - Separate count vibration and round-completion
vibration controls. - Vibration intensity control where supported by the
Android device. - Volume-button control. - Round-completion alert
control. - Timer enable/disable. - Auto Counter enable/disable. -
Show/hide counter name. - Show/hide rounds. - Show/hide lap limit. -
Show/hide percentage.

## 3.6 Theme and Font Customization --- PDF pages 8 and 9

Visible theme screen: - Theme selection grid with multiple colour
choices. - Change Font entry. - Font selection sheet/list.

Visible font labels: - Digital - Roboto - Hollow - EBG - Font Light

Required implementation: - Theme selection screen. - Multiple built-in
colour themes, including the app's Ocean theme and other colour
variations represented in the reference. - Persist selected theme. -
Font selection screen. - Include the five reference font choices by name
where licensing/availability permits. - If an exact font asset cannot
legally or technically be included, use a suitable bundled/openly
licensed alternative and document the substitution. - Persist selected
font. - Ensure fonts render digits and supported scripts correctly.

## 3.7 Language Selection --- PDF page 10

Visible entries in the reference screenshot: - Default - English -
Arabic (`عربي`) - Afrikaans - `shqiptar` (as displayed in the
screenshot) - Azərbaycan - Eusk\[a\]l / Basque (the screenshot label
appears as `Euskal`) - беларусki - বাংলা - български - Español -
Deutsche - Português

Required implementation: - Include the languages visible in the
reference screenshot, subject to accurate translations and available
resources. - Default language option. - English. - Arabic with
right-to-left (RTL) support. - Bengali. - Preserve correct native
spelling/script in the language picker. - Do not claim a language is
fully translated until all app strings have been translated and
reviewed. - If any language cannot be completed for V1, report it as an
explicit blocker rather than silently omitting it.

Note: The source screenshot is a partial scrollable list; this inventory
records the entries that are visibly readable in the supplied image. It
does not prove that these are the only languages supported by the
reference app.

## 3.8 About and General App Information

Required: - About screen. - App name and version. - Short app
description. - Privacy/data-storage explanation: V1 data is stored
locally on the device. - No ads and no mandatory account. - Acknowledge
that cloud sync is planned for a later phase, not available in offline
V1.

------------------------------------------------------------------------

# 4. Additional Owner-Requested Features

These are required in addition to the reference PDF features.

## 4.1 Undo Last Count

-   Undo the most recent count action.
-   Restore the previous count/round state correctly.
-   Do not delete unrelated history.
-   Handle repeated undo actions safely.
-   Define and test behaviour after app restart.
-   Undo should operate on a well-defined recent-action history.

## 4.2 Volume Button Counting

-   Allow a physical volume button to trigger counting while the app is
    in the foreground, where Android permits.
-   Provide an enable/disable setting.
-   Avoid Accessibility Service permission unless the owner explicitly
    approves a justified need.
-   Do not interfere with normal system volume behaviour more than
    necessary.
-   Document Android-version/device limitations.
-   Test on the owner's actual phone.
-   Do not promise volume-button counting while the app is closed or in
    the background unless a compliant, tested implementation is
    demonstrated.

## 4.3 Daily Reminder

-   User can enable/disable a daily reminder.
-   User can choose reminder time.
-   Show a notification at the configured time.
-   Handle notification permission requirements on Android versions that
    require them.
-   Handle device reboot and rescheduling.
-   Respect battery and background-execution restrictions.
-   Make reminder behaviour clear if exact delivery time can be delayed
    by Android power management.

## 4.4 Automatic Counter

-   Start, pause, resume, and stop.
-   Configurable counting interval.
-   Clearly display that automatic counting is active.
-   Correctly handle target/round completion.
-   Provide a safe stop control.
-   Do not continue counting unexpectedly after the user leaves or
    closes the relevant screen.
-   Define lifecycle behaviour and test it.
-   Avoid unnecessary permanent background services.

------------------------------------------------------------------------

# 5. Design Direction and UI/UX Rules

## 5.1 Official visual direction

**Ocean Blue + Cyan + Aqua + Modern Minimalism + Glassmorphism**

The owner rejected the traditional tasbih/bead-like visual style and
approved the newer ocean-inspired aesthetic as the preferred direction.

Design characteristics: - Deep ocean blue / navy backgrounds. - Cyan and
aqua highlights. - Subtle gradients and atmospheric lighting. -
Translucent glass-style cards/panels. - Thin, low-contrast borders and
restrained highlights. - Modern typography and clean hierarchy. - Large,
readable counter digits. - Minimal, consistent icons. - Smooth,
restrained transitions. - Generous spacing and uncluttered layouts. -
Comfortable one-handed operation.

Avoid: - Traditional tasbih bead illustrations. - Old-fashioned
ornamental Islamic UI. - Excessive gold/green traditional styling. -
Cluttered screens. - Heavy blur/glow on every element. - Unnecessary
decorative animation. - Tiny controls or low-contrast text. - Copying
the reference app's exact visual layout.

## 5.2 Glassmorphism performance rule

Glassmorphism is a visual direction, not permission to use expensive
effects everywhere.

Prefer: - Semi-transparent solid surfaces. - Gradient overlays. - Thin
borders. - Small, selective blur regions only where valuable. - Static
or low-cost shadows. - Vector icons.

Avoid large full-screen real-time blur effects and continuously animated
backgrounds. The UI must remain smooth on modest Android hardware.

## 5.3 Splash-screen / wallpaper concept

A separate generated visual concept showed a serene night ocean,
moonlight, stars, reflective water, and a mosque silhouette. The owner
liked this image and wanted to use a logo-free version as a phone
wallpaper.

This is a **visual inspiration / optional brand asset**, not a
requirement to place a large raster background image on every app
screen. If used in the app: - Keep it primarily for splash/onboarding or
a carefully optimized hero background. - Do not make it a mandatory
full-screen asset if it harms APK size. - The app's core screens should
remain usable with lightweight native gradients and shapes. - Keep the
same ocean-night atmosphere without sacrificing readability.

------------------------------------------------------------------------

# 6. Proposed Screen Map

The following is the proposed V1 navigation structure, based on the
source features and owner decisions.

1.  **Splash / App Launch**
    -   Minimal TASBI wordmark.
    -   Ocean-inspired visual treatment.
    -   Fast launch; avoid unnecessary delay.
2.  **Main Counter**
    -   Active Dhikr name.
    -   Large count display and circular progress.
    -   Target/limit, round/lap, percentage.
    -   Increment, decrement, undo, reset.
    -   Timer and auto-counter controls.
    -   Sound/vibration indicators.
    -   Navigation to other screens.
3.  **Counter List**
    -   Search.
    -   Add.
    -   Counter cards.
    -   Edit, reset, delete, select.
    -   Individual statistics.
4.  **Add/Edit Counter**
    -   Dhikr name.
    -   Optional Arabic text.
    -   Target/limit.
    -   Lap/round configuration.
    -   Relevant display options.
5.  **Statistics**
    -   Today, streak, lifetime.
    -   Period filters.
    -   Chart.
    -   Individual/all-counter selector.
    -   Calendar tab and date detail.
    -   Share summary.
6.  **Settings**
    -   Language.
    -   Reminder.
    -   Sound.
    -   Vibration/intensity.
    -   Volume-button control.
    -   Round-completion alert.
    -   Timer.
    -   Auto Counter.
    -   Display toggles.
7.  **Theme**
    -   Theme grid.
    -   Ocean theme.
    -   Other built-in themes.
8.  **Font Selection**
    -   Digital.
    -   Roboto.
    -   Hollow.
    -   EBG.
    -   Font Light.
9.  **Language Selection**
    -   All reference-visible languages.
    -   Correct script and RTL support.
10. **About**
    -   Version and app information.
    -   Local storage/privacy explanation.

------------------------------------------------------------------------

# 7. Technical Architecture

## 7.1 V1 technology choices

  -----------------------------------------------------------------------
  Area                                Planned technology
  ----------------------------------- -----------------------------------
  Platform                            Android

  Language                            Kotlin

  UI                                  Jetpack Compose

  Design components                   Material 3 + custom components

  Local relational storage            Room

  Preferences                         DataStore

  Background scheduling               WorkManager / Android scheduling
                                      APIs as appropriate

  Notifications                       Android Notification APIs

  Sound                               Lightweight Android audio APIs
                                      (e.g. SoundPool where appropriate)

  Vibration                           Android Vibrator APIs

  Charts                              Custom Compose Canvas or
                                      lightweight native drawing

  Navigation                          Navigation Compose or a suitably
                                      lightweight alternative

  Build                               Gradle with Kotlin DSL

  Version control                     Git + private GitHub repository
  -----------------------------------------------------------------------

The exact dependency versions should be selected at project setup based
on current stable Android tooling. Do not blindly use old version
numbers from this document.

## 7.2 Architecture principles

Use a maintainable, modular structure without overengineering a small
personal app.

Recommended separation: - `ui`: Compose screens, components, theme,
navigation. - `domain`: counting rules, target/round calculations,
statistics rules. - `data`: Room entities, DAOs, repositories,
DataStore. - `services`: reminder/notification and other Android
integrations. - `core`: shared utilities, formatting, date/time helpers.

Use ViewModels and repositories where they improve separation and
testability. Keep UI state predictable.

## 7.3 Local-first data flow

Compose UI → ViewModel / use cases → Repository → Room / DataStore.

All core counter operations must work without internet. Room is the
source of truth for V1. No Firebase SDK or network dependency is
required for the first offline release.

## 7.4 Future cloud-sync readiness

Cloud sync is postponed. Do not implement Firebase Authentication or
Firestore in V1 unless the owner explicitly changes this decision.

However, prepare the data model for future synchronization: - Use stable
IDs for counters and count events. - Store timestamps. - Store
sufficient event information to reconcile changes. - Avoid relying only
on a single mutable total. - Keep repositories abstract enough that a
remote data source can be added later. - Document a future sync
strategy, including duplicate-event prevention and conflict handling.

Future planned service: Google Sign-In / Firebase Authentication + Cloud
Firestore (subject to review of current free quotas and pricing at the
time of implementation).

Do not claim cloud sync is available in V1.

------------------------------------------------------------------------

# 8. Data Model and Data Integrity Requirements

Proposed logical data groups:

## 8.1 Counter

-   Stable counter ID.
-   Name.
-   Optional Arabic/display text.
-   Target/limit.
-   Current count.
-   Current round/lap.
-   Creation/update timestamps.
-   Active/archived state.
-   Per-counter display/configuration options.

## 8.2 Count event / action history

Record count-related actions so undo and statistics can be reliable: -
Stable event ID. - Counter ID. - Action type (increment, decrement,
undo, reset, automatic increment, round completion, etc.). -
Amount/delta. - Timestamp. - Session ID where relevant. - Metadata
needed to restore previous state safely.

## 8.3 Session

-   Session ID.
-   Counter ID.
-   Start/end timestamps.
-   Duration.
-   Counts and rounds in the session, as needed.

## 8.4 Daily statistics

Daily summaries may be cached for performance, but must be
rebuildable/validatable from the underlying event history.

## 8.5 Preferences

-   Theme.
-   Font.
-   Language.
-   Sound settings.
-   Vibration settings.
-   Reminder configuration.
-   Volume-button configuration.
-   Timer/auto-counter settings.
-   Display preferences.

## 8.6 Non-negotiable integrity rules

-   A successful user count must be persisted promptly.
-   App process death must not silently erase counts.
-   Resetting a counter must not erase lifetime history.
-   Undo must reverse the intended latest action without corrupting
    unrelated records.
-   Database writes that update count and event history must be
    transactional.
-   Prevent accidental double increments from rapid taps or duplicated
    callbacks.
-   Handle date boundaries and timezone changes carefully.
-   Statistics must be derived from reliable records and tested against
    known examples.
-   Provide confirmation for destructive actions.

------------------------------------------------------------------------

# 9. Lightweight and Performance Requirements

The reference app's APK is approximately 4.8 MB. The owner wants a
similarly lightweight result.

Treat **approximately 4.8 MB as a target/benchmark**, not a promise.
Room, Compose, font assets, notification support, and other required
features may make the final APK larger.

Optimization requirements: - Avoid React Native and WebView. - Avoid
unnecessary third-party libraries. - Prefer native APIs and custom
lightweight components. - Use vector assets where appropriate. -
Optimize font assets and include only necessary font files. - Avoid
large background images in the APK. - Avoid heavy charting libraries;
use lightweight drawing. - Enable R8/code shrinking and resource
shrinking for release builds where compatible. - Build an APK for the
owner's device architecture when appropriate. - Measure both APK file
size and installed storage size. - Measure cold start, memory use,
battery use, and UI smoothness. - Record actual measurements in a
performance report.

Do not remove required features merely to hit the 4.8 MB target. If the
target cannot be met without unacceptable compromises, report the
measured size and explain the largest contributors.

------------------------------------------------------------------------

# 10. Permissions and Privacy

The app is personal and offline-first.

Use only permissions genuinely required by implemented features.
Potential permissions/capabilities may include: - Notifications (for
daily reminders, depending on Android version). - Vibration. - Exact
alarm scheduling only if truly necessary and justified by Android
policy/device behaviour.

Do not request: - Contacts. - Location. - Microphone. - Camera. -
Phone/SMS. - Broad file access. - Accessibility Service for volume
controls unless a necessary, justified design is presented and the owner
explicitly approves it.

No analytics, ad SDK, tracking SDK, or mandatory internet access in V1.

Explain clearly in the About screen that V1 stores data locally on the
device. The user should understand that uninstalling the app or clearing
app data can remove local data unless a backup/export mechanism is
implemented.

------------------------------------------------------------------------

# 11. Development Workflow and AI Agent Responsibilities

The project may be developed using OpenCode Desktop and available free
AI models. The owner may also consult ChatGPT, Gemini, or Claude using
this document as shared context.

AI model/API availability, rate limits, and free quotas can change. Do
not assume any particular model is always available.

Suggested agent roles:

  -----------------------------------------------------------------------
  Agent                               Responsibility
  ----------------------------------- -----------------------------------
  Project Manager                     Break down work, assign tasks,
                                      track milestones, coordinate
                                      reviews

  Lead Android Developer              Kotlin architecture, app
                                      integration, core implementation

  UI/UX Developer                     Ocean design system, Compose
                                      screens, accessibility/readability

  Database Developer                  Room, DataStore, migrations,
                                      integrity

  QA Engineer                         Test plans, functional tests,
                                      regression tests, evidence

  Security Reviewer                   Permissions, local data handling,
                                      dependency and secret review
  -----------------------------------------------------------------------

The PM should handle routine technical decisions within the approved
scope. Ask the owner only for genuine product-owner decisions, such
as: - Scope changes. - Major architecture or technology changes. - Paid
tools/dependencies or budget. - Material privacy/security risks. -
Irreversible data decisions. - Acceptance of the final release.

Do not repeatedly ask the owner to approve routine implementation
details or send unnecessary progress questions. Continue autonomously
within the approved scope and report meaningful blockers with evidence.

Never claim a feature is complete or verified without actual
implementation and test evidence.

------------------------------------------------------------------------

# 12. Proposed GitHub Repository

Suggested repository name: `personal-tasbi-android`

Suggested top-level structure:

``` text
personal-tasbi-android/
├── AGENTS.md
├── README.md
├── CHANGELOG.md
├── .gitignore
├── docs/
│   ├── MASTER_PROJECT_BRIEF.md
│   ├── architecture.md
│   ├── feature_specification.md
│   ├── database_schema.md
│   ├── ui_design_system.md
│   ├── testing_strategy.md
│   └── release_checklist.md
├── app/
│   └── src/
└── reports/
    ├── implementation/
    ├── qa/
    ├── security/
    └── performance/
```

Use a private repository. Never commit: - Service-account private
keys. - OAuth client secrets. - Signing keystores or passwords. - API
keys that are genuinely secret. - Personal data or real counter history.

Android client configuration values that are designed to be public are
not equivalent to private service credentials; still apply
provider-recommended restrictions and never commit private keys.

------------------------------------------------------------------------

# 13. Development Milestones

All required features must be implemented before V1 is accepted. The
phases are a sequence, not a way to downgrade scope.

## M01 --- Project Foundation

-   Create Android project.
-   Configure Kotlin and Compose.
-   Establish package structure.
-   Configure Git and private repository.
-   Add project documentation and coding rules.

## M02 --- Ocean Design System

-   Colours, typography, shapes, spacing.
-   Glass-style components.
-   Buttons, cards, dialogs, navigation.
-   Theme persistence.

## M03 --- Main Counter

-   Main counter UI.
-   Increment/decrement.
-   Target, rounds/laps, percentage.
-   Timer display.
-   Undo and reset behaviour.

## M04 --- Counter Management

-   Create, edit, delete, search, select.
-   Per-counter configuration.
-   Per-counter reset and statistics entry.

## M05 --- Database and Persistence

-   Room schema and migrations.
-   Count-event history.
-   Transaction-safe updates.
-   Restart/process-death tests.

## M06 --- Timer, Auto Counter and Volume Control

-   Timer.
-   Auto start/pause/resume/stop.
-   Interval configuration.
-   Volume-button handling within Android constraints.
-   Device testing.

## M07 --- Statistics and Calendar

-   Today, streak, lifetime.
-   All period filters.
-   Charts and calendar.
-   Individual and combined summaries.
-   Share statistics.

## M08 --- Settings and Feedback

-   Sound.
-   Vibration and intensity.
-   Round-completion alert.
-   Display toggles.
-   Reminder settings.
-   Volume-button settings.

## M09 --- Themes, Fonts and Languages

-   Theme picker.
-   Font picker.
-   Required reference font choices or documented substitutes.
-   Language picker and translations.
-   Arabic RTL and Bengali rendering.

## M10 --- Reminder and Notifications

-   Scheduling.
-   Notification permission.
-   Reboot/rescheduling.
-   Delivery and battery-policy testing.

## M11 --- About and App Sharing

-   About screen.
-   Version information.
-   Privacy/local-storage explanation.
-   Share app information/APK via Android share sheet where supported.

## M12 --- QA, Security and Optimization

-   Full feature tests.
-   Data-integrity tests.
-   Accessibility/readability checks.
-   Permission review.
-   Dependency review.
-   Performance and APK-size measurement.
-   Bug fixing and regression tests.

## M13 --- Personal Release

-   Release APK.
-   Install on owner's Android phone.
-   Verify all required features.
-   Verify app restart and offline behaviour.
-   Create final release notes and evidence.
-   Tag the Git version.

------------------------------------------------------------------------

# 14. Final V1 Acceptance Checklist

V1 is not complete until all applicable items below have been
implemented and verified.

## Counter

-   [ ] Main counter screen matches approved Ocean visual direction.
-   [ ] Increment works.
-   [ ] Decrement works.
-   [ ] Undo works.
-   [ ] Reset works safely.
-   [ ] Target/limit works.
-   [ ] Round/lap works.
-   [ ] Percentage works.
-   [ ] Previous/next counter navigation works.
-   [ ] Timer works.
-   [ ] Completion feedback works.

## Counter management

-   [ ] Add counter.
-   [ ] Edit counter.
-   [ ] Delete counter with confirmation.
-   [ ] Search counter.
-   [ ] Select active counter.
-   [ ] Reset an individual counter.
-   [ ] Open individual statistics.

## Extra features

-   [ ] Volume-button counting works within documented Android
    limitations.
-   [ ] Daily reminder works.
-   [ ] Auto Counter start/pause/resume/stop works.
-   [ ] Auto Counter interval and target behaviour are tested.

## Statistics

-   [ ] Today.
-   [ ] Week.
-   [ ] Month.
-   [ ] 3 Months.
-   [ ] 6 Months.
-   [ ] 1 Year.
-   [ ] Current streak.
-   [ ] Best streak.
-   [ ] Lifetime total.
-   [ ] Average/day.
-   [ ] Active days.
-   [ ] Calendar and month navigation.
-   [ ] Daily activity details.
-   [ ] Total rounds.
-   [ ] Total counting time.
-   [ ] Individual and combined statistics.
-   [ ] Statistics sharing.

## Settings and appearance

-   [ ] Count sound.
-   [ ] Round-completion sound.
-   [ ] Count vibration.
-   [ ] Round-completion vibration.
-   [ ] Vibration intensity where supported.
-   [ ] Round-completion alert.
-   [ ] Timer toggle.
-   [ ] Auto Counter toggle.
-   [ ] Volume-button toggle.
-   [ ] Show/hide counter name.
-   [ ] Show/hide rounds.
-   [ ] Show/hide lap limit.
-   [ ] Show/hide percentage.
-   [ ] Theme selection and persistence.
-   [ ] Font selection and persistence.
-   [ ] Language selection.
-   [ ] Arabic RTL.
-   [ ] Bengali rendering.
-   [ ] About screen.
-   [ ] App sharing.

## Reliability and release

-   [ ] Works without internet.
-   [ ] Data survives app restart.
-   [ ] Data survives process death.
-   [ ] Reset does not destroy lifetime history.
-   [ ] Undo does not corrupt history.
-   [ ] No duplicate count from a single action.
-   [ ] Reminder behaviour tested.
-   [ ] No unnecessary permissions.
-   [ ] No ads or tracking SDK.
-   [ ] Performance measured.
-   [ ] APK size measured and reported.
-   [ ] Release APK installed and tested on owner's phone.
-   [ ] QA and security reports completed.

Cloud sync is intentionally not a V1 acceptance requirement; it belongs
to a later phase.

------------------------------------------------------------------------

# 15. Future Phase --- Google Account and Multi-Phone Sync

This is a planned future enhancement, not part of the offline V1.

Expected future capabilities: - Google sign-in. - Same account on two
personal Android phones. - Cloud backup. - Automatic two-way
synchronization. - Restore data on a replacement phone. - Conflict
handling for simultaneous changes. - Secure per-user data access.

Potential backend: Firebase Authentication + Cloud Firestore, after
reviewing current free-tier quotas, billing requirements, and security
rules.

The app must continue to work offline if the user signs out or has no
internet. Do not make cloud access a dependency of the counting engine.

------------------------------------------------------------------------

# 16. Important Rules for Any AI Assistant Working on TASBI

When this file is provided as context:

1.  Treat this document as the current project brief and approved scope.
2.  Do not omit any required feature from the reference PDF or the
    owner's extra-feature list.
3.  Do not redesign the app in a traditional tasbih style.
4.  Preserve the Ocean Blue + Cyan + Aqua + minimal glassmorphism design
    direction.
5.  Prioritize lightweight native Android implementation.
6.  Use Kotlin + Jetpack Compose; do not switch to React Native or
    WebView without explicit owner approval.
7.  V1 is offline-first. Do not add mandatory login or cloud
    dependencies.
8.  Cloud sync is a later phase.
9.  Do not add ads, subscriptions, analytics, or unrelated features.
10. Do not promise a 4.8 MB APK; measure and optimize.
11. Do not claim Android volume-button behaviour beyond what has been
    tested on actual devices.
12. Do not claim features are complete without implementation evidence
    and test results.
13. Preserve data integrity and user privacy.
14. If a requirement is technically impossible or restricted by Android,
    explain the limitation and propose the closest compliant
    implementation. Do not silently remove it.
15. If a conflict or ambiguity exists, identify it explicitly. Do not
    invent an owner decision.
16. Keep documentation updated as implementation decisions are made.

------------------------------------------------------------------------

# 17. Open Decisions / Items to Confirm During Implementation

These details have not yet been explicitly finalized by the owner. The
AI team should propose sensible defaults and ask only when a genuine
product decision is required.

-   Final app name and logo.
-   Exact final screen layouts and navigation details.
-   Exact set of additional theme colours beyond the Ocean theme.
-   Actual font files and their licenses/availability.
-   Complete translation quality for every reference-listed language.
-   Exact Auto Counter interval choices and target-completion behaviour.
-   Exact Volume Up/Down mapping and device-specific behaviour.
-   Whether app data export/import should be included in V1.
-   Whether the app should support Android tablets or only phones.
-   Minimum Android version.
-   Final APK size after all required features are included.
-   Future cloud-sync conflict-resolution policy.

Do not treat these open items as permission to remove already approved
features.

------------------------------------------------------------------------

# 18. Short Context Summary for New AI Chats

I am building a personal Android app called TASBI. It is an
offline-first, ad-free Islamic Dhikr/Tasbih counter. I supplied an
11-page PDF of an existing Tasbi app and want every feature visible in
that PDF recreated functionally, but with a completely original modern
UI. The approved visual direction is deep Ocean Blue, Cyan and Aqua with
restrained Glassmorphism, minimal layouts, and a premium modern
feel---not a traditional tasbih/bead design.

The app will use Kotlin + Jetpack Compose, Room, and DataStore. It must
be lightweight; the reference app is around 4.8 MB, which is an
optimization target, not a guaranteed maximum. V1 must work entirely
offline. Google/Gmail sign-in and cloud sync are deferred to a later
phase. Required extra features are volume-button counting, daily
reminder, auto counter, and undo last count. All PDF-derived features
are required: main counter, multiple counter management,
search/add/edit/delete/reset, statistics and calendar with
Today/Week/Month/3M/6M/1Y, streak/lifetime/active
days/averages/rounds/time, settings, sound/vibration/intensity, volume
control, reminder, timer, auto counter, display toggles, themes, fonts
(Digital, Roboto, Hollow, EBG, Font Light), visible language choices,
About and app sharing. No ads, subscriptions, analytics, or Play Store
release are planned. A private GitHub repository may be used. Use this
document as the project source of truth and do not silently omit scope.

------------------------------------------------------------------------

**End of Master Project Brief**
