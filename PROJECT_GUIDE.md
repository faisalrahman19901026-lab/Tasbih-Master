# PROJECT_GUIDE

Practical guide to the current implementation of the TASBIH MASTER Android app.
Derived from the actual source tree; update it when behaviour changes.

---

## 1. App Overview & Package Name

| Item | Value |
| --- | --- |
| App name | Tasbih Master - Tasbeeh, Zikr counter |
| Package / namespace / applicationId | `com.tasbi_master.app` |
| Language / UI | Kotlin 2.2.10, Jetpack Compose, Material 3 |
| Build | AGP 9.5.3, KSP 2.3.10, Compose BOM 2026.02.01 |
| SDK | `minSdk 29`, `targetSdk 37`, `compileSdk 37` |
| Version | `versionCode 1`, `versionName "1.0"` (About shows "Version 1.0.0") |
| Entry point | `MainActivity` (edge-to-edge Compose app) |
| Local storage | Room database `tasbi.db` (v1) + Preferences DataStore `tasbi_preferences` |
| Optional cloud | Google Sign-In → Firebase Auth → Cloud Firestore; WorkManager scheduling |

The app is **offline-first**: all counting, history, and settings work with no
account and no network. Google/Firebase and cloud backup are optional; the local
Room database remains the source of truth.

The project is a personal release (no ads, analytics, or Play Store plan).
`google-services.json` contains public Android/Firebase client configuration;
keystores, passwords, service-account keys, and personal data are never committed.

---

## 2. Current Features & UI Screens/Flows

### Startup flow
- `Splash` is the start destination.
- If no sync preference is stored (`syncChoice == null`) → `Welcome`; otherwise → `Home`.
- `Welcome` (first run only) contains:
  - Intro + backup-preference copy.
  - **Mandatory consent checkbox**; both actions stay disabled until it is ticked.
  - Privacy Policy / Terms & Conditions links that open the repository Markdown
    files in a browser and fall back to the in-app legal screens.
  - **Continue with Gmail** (stores `SyncChoice.GMAIL`, launches Google Sign-In).
  - **Continue offline** (stores `SyncChoice.OFFLINE`, no sign-in).
- On `Home`, a first-launch/post-clear-data language popup appears while
  `language_selected` is false. Choosing a language persists it; dismissing
  defaults to English and records the choice so it never re-prompts.

### Home / main counter
- Five starter dhikr counters, seeded once when the database is created:
  SubhanAllah (33), Alhamdulillah (33), Allahu Akbar (34),
  La ilaha illallah (33), Astaghfirullah (33).
- Tap the ring to count; plus/minus buttons; **Undo**; **Reset** (confirmation,
  saved history is kept); **Set target** between 1 and 1,000,000.
- Shows rounds, progress, percentage, total count, and session time according to
  the Display settings.
- Previous/next dhikr navigation; sound on/off shortcut; per-count/round sound
  and vibration feedback.
- **Auto counter**: configurable interval with start / pause / resume / stop.
- **Volume-button counting**: when enabled, Volume Up increments and Volume Down
  undoes (handled in `MainActivity`).

### Counter list and editor
- Search, add, edit, delete, reset, reorder, and "reset to default" (recreates the
  five starter counters).
- Active-counter badge, per-counter count/target, and a shortcut to that
  counter's statistics.
- Editor fields: name, optional Arabic text, and target per round. Editing keeps
  the existing count, rounds, and running session timer.
- Deleting the active counter selects a neighbouring counter.

### Statistics
- Scope: **All counters** or one specific counter.
- Periods: Today, Week, Month, 3M, 6M, 1Y.
- Summary metrics: today, rounds, best/current streak, lifetime, average per day,
  active days, time.
- Activity chart, daily details, monthly calendar view (previous/next month,
  selected-day details), and a **Share** action via the Android share sheet.
- Statistics are derived at read time from stored sessions and count events; there
  is no precomputed statistics table.

### Settings
Sections, in order:
1. **Sound** — count sound, round-complete sound.
2. **Vibration** — count, round-complete, completion alert, intensity.
3. **Display** — show counter name, rounds, lap limit, percent.
4. **Input** — volume-button counting.
5. **Reminder** — enable daily reminder, 12h/24h format, reminder time.
   `POST_NOTIFICATIONS` is requested at runtime on Android 13+.
6. **Backup & sync** — connected Gmail address, Back up now, Restore from cloud,
   operation status, and **Switch account** with a confirmation dialog.
7. **More** — Theme, Font, Language, Privacy Policy, Terms & Conditions, About,
   Share app.

### Appearance, language, legal, about
- Colour themes: Ocean, Sunset, Forest, Lavender, Slate.
- Brightness: System, Light, Dark.
- Fonts: Digital, Roboto, Hollow, EBG, Font Light.
- Languages: English (International) and Bengali. The Bengali resource file
  currently translates only the Welcome/consent block; missing keys fall back to
  English.
- Legal screens render built-in documents; the Welcome links prefer the GitHub
  Markdown sources and fall back in-app.
- About: app name/version, description, privacy/local-storage explanation,
  "no ads/account" note, cloud-sync note, developer, and repository link.
- Share app via the Android share sheet.

### Reminder notifications
- A stable "Daily Reminder" notification channel, daily alarm scheduling, and
  rescheduling after boot/app update.
- `BootReceiver` also posts the reminder when the alarm fires and reschedules the
  next day; tapping the notification opens `MainActivity`.

### Present but not surfaced in the UI
- `data/update/GitHubUpdateChecker.kt` and `data/update/ApkUpdateInstaller.kt`
  implement GitHub release checks and APK download/install (HTTPS-only), but no
  screen or navigation currently invokes them.

---

## 3. Architecture & Working Modules

### Package map

| Package | Responsibility |
| --- | --- |
| `core.model` | Domain models (`DhikrCounter`, `SyncChoice`, `ThemeMode`, `TimeFormat`) |
| `core.policy` | Legal document text/URLs and repository constants |
| `data.local.db` | Room database, entities, DAOs |
| `data.local.datastore` | Preferences DataStore wrapper (`PreferencesDataSource`) |
| `data.local.backup` | Snapshot model/codec, local apply, runner, scheduler, worker |
| `data.local` | Google Sign-In manager, Firestore backup service, task awaiters |
| `data.repository` | `LocalCounterRepository` (transactional counter engine) |
| `data.statistics` | Statistics queries derived from sessions/events |
| `data.update` | GitHub release checker and APK installer (not wired to UI) |
| `ui.navigation` | `TasbiDestination` routes and `TasbiNavHost` |
| `ui.screens.*` | Compose screens (splash, welcome, counter, statistics, settings, theme, legal) |
| `ui.components`, `ui.theme` | Ocean design system, theme, spacing, localization helpers |
| `ui.viewmodel` | Settings state, auth/backup orchestration, volume-button setting |
| `ui.notification` | Reminder notification helper and boot receiver |
| `audio` | Count sound player |

### State and data flow
- `MainActivity` owns activity-scoped `CounterViewModel`, `VolumeButtonViewModel`,
  `ThemeViewModel`, and `SettingsViewModel`, so the main counter, list, editor,
  and statistics share one state.
- Compose screens read state from ViewModels and stay largely stateless.
- `SettingsViewModel` combines DataStore preferences with Google/Firebase flows
  into `SettingsState`. Two pure helpers are unit-tested:
  - `resolveSignInSyncAction(previousUid, newUid, hasCloudBackup)`
  - `resolveConnectedAccount(googleSignInConnected, firebaseUid, firebaseEmail, googleEmail)`

### Persistence
- **Room v1** (`TasbiDatabase`, schema exported to `app/schemas/.../1.json`):
  - `counters` (`id` PK, name, optional Arabic, target, count, completedRounds,
    sortOrder, isActive, isArchived, timestamps).
  - `sessions` (FK to counter, cascade delete; open session = `endedAt == null`).
  - `count_events` (FK to counter, cascade delete; append-only; undo marks the
    original event non-undoable instead of deleting it).
- **DataStore keys** include: theme mode, colour theme, font, language,
  language-selected flag, sound/vibration/display/reminder settings, time format,
  sync choice, backup dirty flag + UID, last backup success time, and
  last signed-in UID.
- `CounterRepositoryProvider` exposes `LocalCounterRepository`. All count
  mutations run in Room transactions; crossing the target increments
  `completedRounds` and wraps the count; sessions and count events are recorded
  for statistics and undo.

### Google Sign-In, session recovery, account switching (current behaviour)
- `GoogleSignInManager` builds the client with the generated web client id
  (`default_web_client_id`) and requests email + **ID token**; a built-in fallback
  web client id is used when the resource is missing.
- Sign-in flow: Google account picker → `SettingsViewModel.signInWithGoogle` →
  `completeGoogleSignIn` caches the Google email/state immediately, exchanges the
  ID token with `GoogleAuthProvider` + `FirebaseAuth.signInWithCredential`, then
  updates the Firebase uid/email and runs the sign-in sync.
- **Session recovery**: on ViewModel init, if Google Sign-In reports a connected
  account but `FirebaseAuth.currentUser` is null, the app silently re-authenticates
  (`silentSignIn()`) and rebuilds the Firebase session, then runs the normal sync.
  This runs at most once per process, is skipped during account switching, and
  previously failed restores are retried on a later sign-in.
- **Account switching**: Settings shows a confirmation dialog; the ViewModel
  flushes the outgoing account's pending backup best-effort, signs out Firebase
  and Google, clears the cached Google email, blocks the silent re-auth, clears
  restore-attempt guards, then launches the account picker. The next successful
  sign-in runs the normal restore/keep/reset decision.
- Settings treats a connected Google account as "signed in" for display (so the
  Gmail address is visible) but backup actions require a Firebase uid. While the
  Firebase session is being re-established, the card shows
  "Connecting your Google account to backup…" instead of the offline-mode message.

### Cloud Backup & Sync
- Firestore path: `users/{uid}/backup/state` (one document per account).
  It stores the DataStore settings map, counter rows, gzip+Base64 session and
  event history, metadata, and a small observability summary.
- `BackupSnapshot` + `BackupCodec` define the wire format;
  `LocalBackupStore` captures the local state and applies a snapshot back into
  Room + DataStore. Apply replaces the counters table in one transaction
  (cascade-deleting old sessions/events), closes open sessions at backup time,
  drops orphan references, and assigns fresh Room primary keys; DataStore is
  written after the database transaction succeeds.
- `BackupRunner` serialises every backup/restore with a mutex and exposes
  `restoreInProgress`; the debounced in-app upload, manual buttons, and the
  WorkManager worker all go through it, preventing upload/restore races.
- **Automatic backup**: `SettingsViewModel` observes settings, counter, session,
  and count-event fingerprints, persists a dirty flag immediately, debounces for
  2.5 s, then uploads through `BackupRunner`. A 4 s suppression window after a
  restore prevents the restored data from being re-uploaded or looping.
- **WorkManager fallback**: a unique 1-hour periodic job
  (`tasbi_periodic_backup`) plus a one-shot flush (`tasbi_flush_backup`) when the
  app goes to the background. `BackupWorker` uploads only when signed in, online,
  and the dirty flag is set.
- **Manual actions**: "Back up now" forces an upload; "Restore from cloud" fetches
  and applies the current account's snapshot.
- **Sign-in sync rules** (at most once per uid per process; retried on failure):
  1. Cloud backup exists → restore it.
  2. No backup, first-ever sign-in or same uid → keep local data and upload it.
  3. No backup, different previous uid → reset local counters/settings to fresh
     defaults; never upload an empty snapshot.
- Offline/no account: no cloud work; statuses report offline and the dirty flag is
  kept for a later retry.

### Other modules
- **Theme/localization**: `ThemeViewModel` + DataStore drive `TasbiTheme` and a
  localized context; custom components implement the Ocean visual system.
- **Statistics**: computed from Room queries over sessions and count events.
- **Reminder**: `NotificationHelper` (channel, alarm, notification) +
  `BootReceiver` (reschedule after boot/update and on alarm).
- **Updates**: GitHub release checker and APK installer exist in the data layer
  but are not connected to the UI.

---

## 4. Do Not Break Rules

Treat the following as protected unless the owner explicitly asks for a change:

### Core behaviour
- **Offline-first must remain true**: counting, undo, reset, counters, statistics,
  and settings must work with no Google session and no network.
- **Room is the source of truth.** Keep the v1 schema/entity semantics and the
  append-only count-event model (undo marks events; it does not delete history).
  Schema changes require an explicit migration and schema export update.
- Keep the DataStore keys/defaults, especially `sync_choice`,
  `language_selected`, the backup dirty flag/UID, and `last_signed_in_uid`.
- Keep the five seeded counters and their targets (33/33/34/33/33). Seeding must
  happen only on database creation, never after a user deletes all counters.
- Keep `MainActivity` volume-key behaviour: Volume Up increments, Volume Down
  undoes when the setting is enabled.

### Google Sign-In, recovery, switching, backup
- Keep the ID-token bridge to Firebase, the web OAuth client id resolution
  (`default_web_client_id` with fallback), and `app/google-services.json`.
- Do not remove or weaken session recovery (silent re-auth for an already
  connected Google account) or the account-switch guards that prevent the old
  account being silently signed back in.
- Keep the cloud path `users/{uid}/backup/state`, the snapshot/codec format, the
  BackupRunner mutex, the dirty-flag + debounce behaviour, the post-restore
  suppression, and the restore/keep/reset decision rules. Never upload an empty
  snapshot over a real backup.
- Keep Firebase BOM `34.12.0` and the existing dependency set unless the owner
  explicitly approves an upgrade.

### Welcome screen and onboarding
- The consent checkbox is **mandatory**; both onboarding actions stay disabled
  until it is ticked.
- Keep the exact English and Bengali consent/legal strings, including the
  existing Bengali consent label (do not "improve" or retranslate it
  unprompted). Keep the GitHub Markdown links and their in-app fallback.
- Keep a **single** Welcome/intro screen and the first-launch language popup
  behaviour (dismiss → English; choice persisted so it never reappears).
- Welcome **Light** palette is fixed and must not be replaced by the general
  light theme: background `#F3FCFE`, text `#000000`, links `#00D3D3`, primary
  button `#146B8C` on white, quiet-button text `#146B8C` with border `#7FCBD6`
  (plus the disabled variants in `WelcomeScreen.kt`). Dark mode must keep the
  existing Ocean Dark scheme exactly.
- Keep the About screen, in-app Privacy Policy / Terms screens, and the
  Settings spacing/centering and section order.
- Keep the theme options (Ocean, Sunset, Forest, Lavender, Slate), brightness
  options (System, Light, Dark), fonts (Digital, Roboto, Hollow, EBG, Font
  Light), and the English/Bengali language options.

### Release hygiene
- Never commit keystores, `keystore.properties`, service-account keys, OAuth
  client secrets, real personal data, or real counter history.
- Do not change `applicationId`/`namespace` (`com.tasbi_master.app`) without a
  deliberate migration plan; Firebase apps and signing are tied to it.

---

## 5. Release & Signing Workflow

### Current repository state
- No release `signingConfig` or keystore is checked in.
- `.gitignore` excludes `*.jks`, `*.keystore`, `*.pepk`, `*.p12`, `*.pfx`,
  `keystore.properties`, and `local.properties`.
- Debug builds use the machine's default Android debug keystore.

### External keystore (conceptual)
Keep the release keystore **outside the repository** in a private, backed-up
location (secure folder or password vault). Give it a memorable alias such as
`tasbi-release`. Retrieve the keystore path, alias, and passwords from the vault
or environment at build time. They must never appear in source, committed Gradle
files, logs, screenshots, or this guide.

### Signing options
- **Android Studio**: Build → Generate Signed Bundle/APK, select the external
  keystore and alias, then choose release.
- **Command line**: `.\gradlew.bat :app:assembleRelease` (or `bundleRelease`).
- Alternatively, add a **local, untracked** `keystore.properties` plus a local
  `signingConfigs` block; this is not present today, so add it only when the
  owner asks and never commit the file.
- Verify the result with `apksigner verify --print-certs <apk>`.

Note: debug and release builds use different signatures. Installing a release
build over a debug install (or vice versa) requires uninstalling first.

### Firebase SHA-1 / google-services.json
1. Obtain the **debug SHA-1** from the default debug keystore
   (`%USERPROFILE%\.android\debug.keystore`).
2. Obtain the release **SHA-1 and SHA-256** from the external release keystore.
3. In the Firebase console: Project settings → Your apps → Android app
   `com.tasbi_master.app` → add the debug and release fingerprints.
4. Enable the **Google** provider in Firebase Authentication and make sure the
   project has a web OAuth client so the plugin can generate
   `default_web_client_id` (otherwise the manager's fallback id is used).
5. Download the updated `google-services.json` into `app/google-services.json`
   (the Google Services Gradle plugin uses the app-module copy); rebuild.
6. Firestore: keep `users/{uid}/backup/state` readable/writable only by that
   uid. Security rules are managed in the Firebase console, not stored here.

### Versioning and pre-release checks
- Bump `versionCode`/`versionName` in `app/build.gradle.kts` per release; keep the
  About version text in sync if desired. Tag the Git release.
- Build and test:
  `.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest --rerun-tasks --console=plain`
- Device smoke test: force-stop, install, launch; verify offline counting,
  settings persistence, sign-in/session recovery, account switch, backup and
  restore, reminder scheduling, and light/dark + English/Bengali rendering.

---

## 6. Guidelines for Future Feature Additions

1. **Read before writing.** Trace the feature through screen → ViewModel →
   repository → Room/DataStore. Reuse existing state holders and components.
2. **Make the smallest surgical change** that satisfies the request. Do not
   rewrite unrelated files, reformat code, rename symbols, or bump dependencies
   as a side effect.
3. **Respect the layering.** Composables render state and send events; ViewModels
   coordinate; repositories own transactions; data sources own persistence. No
   direct I/O or Firebase calls from composables.
4. **Use the existing stores.** New settings go through `PreferencesDataSource`;
   new counter/history data goes through the Room entities/DAOs and
   `LocalCounterRepository` transactions. Adding DB fields requires a migration
   and schema export.
5. **Strings and localization.** Add user-visible text to `values/strings.xml`;
   add a Bengali translation only where the project already translates that area
   (currently the Welcome/consent block). Never hard-code UI copy.
6. **Navigation.** Register new destinations in `TasbiDestination` and
   `TasbiNavHost`; keep transitions and single-top behaviour consistent.
7. **Backup safety.** If a feature changes persisted data, update
   `BackupSnapshot`/`BackupCodec`/`LocalBackupStore` and their tests. Preserve
   the dirty flag, 2.5 s debounce, 4 s post-restore suppression, BackupRunner
   mutex, and restore rules. Never upload empty or partially captured snapshots.
8. **Auth safety.** If touching sign-in, preserve the ID-token exchange, the
   silent session recovery, and the switch-account guards; test a real account
   switch with and without a cloud backup.
9. **Design consistency.** New UI should use the Ocean components, support light
   and dark mode, all colour themes, both languages, and accessible content
   descriptions. Do not alter the protected Welcome palette.
10. **Tests first where practical.** Extract pure logic into testable functions
    (as with `resolveSignInSyncAction` and `resolveConnectedAccount`) and add
    JUnit tests. Then run the build + unit tests and verify on a device.
11. **No surprise dependencies or permissions.** Avoid adding SDKs,
    analytics, tracking, or broad permissions unless explicitly requested. Keep
    the app offline-capable and personal-use oriented.
12. **Keep the working tree clean.** Do not commit build logs, APKs, `.hprof`
    files, keystores, signing properties, or local configuration.

---

*This guide describes the current code. When code and guide disagree, the code
wins — update the guide as part of the change.*
