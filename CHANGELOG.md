# Changelog

All notable changes to this project are documented here.
The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the project
adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.35.0] — 2026-12-19

A state-safety release on `main`: the copy confirmations, a pending journal
export and a tweak's action menu now survive a rotation or a look change.

### Added

- **Four captures in `docs/screenshots/release135/`.** `Release135ProofTest`
  records the Diagnostic page, the About copy blocks, the Journal export row
  and the tweaks list in French.

### Fixed

- **The Diagnostic copy confirmation survives a recreation.** `DiagnosticScreen`
  saves the copied/failed result instead of losing it on rotation;
  `DiagnosticCopyRestoreTest` checks the message stays on screen.
- **The About copy confirmations survive a recreation.** The SHA-256 copy
  confirmation and the diagnostic report copy result are saved in
  `rememberSaveable`; `AboutCopyRestoreTest` checks both after a restore.
- **A pending journal export survives a recreation.** The export text stays
  saved while the system document picker is open, so the picker launches again
  after rotation and the write still lands in the chosen file;
  `JournalExportRestoreTest` checks the second launch.
- **The tweak action menu survives a recreation.** The long-press `DropdownMenu`
  stays open on the same tweak; `TweaksMenuRestoreTest` checks it after a
  restore.

### Changed

- Version `1.35.0`, version code 57, channel **Bêta**.
- `scripts/verify-install.sh` defaults to baseline 1.34.0 (code 56) and
  expects 1.35.0 (code 57).

### Issues

- Issue #12 remains open for a real phone retest; this release makes no new
  claim about vivo hardware or a real Shizuku binder.

## [1.34.0] — 2026-12-19

A state-safety release on `main`: the remaining dialogs and messages that
closed on a rotation or a look change now keep their state.

### Added

- **Four captures in `docs/screenshots/release134/`.** `Release134ProofTest`
  records the profile export and import reports, the backup restore
  confirmation and the emergency rollback confirmation in three looks.

### Fixed

- **Profile report dialogs survive a recreation.** `ProfileFilesScreen` now
  saves the raw export and import JSON, the open-dialog flag, the export
  message, any read error and the pending document launchers. The same report
  reopens and its button still launches the file picker or applies the tweak;
  `ProfileFilesRestoreTest` covers both paths.
- **The backup restore confirmation survives a recreation.** In Settings →
  Maintenance, the backup already read from the file stays in
  `rememberSaveable`; `BackupRestoreConfirmTest` checks the restored dialog
  still calls `restoreBackup` with the same content.
- **The emergency rollback confirmation survives a recreation.**
  `EmergencyRollbackScreen` saves its confirmation; `EmergencyRollbackConfirmRestoreTest`
  checks the restored dialog still calls `panicReset`.
- **The launcher icon result survives a recreation.** The line that says the
  icon was applied or refused is saved in Appearance;
  `IconOutcomeRestoreTest` checks it is still shown after a restore.

### Changed

- Version `1.34.0`, version code 56, channel **Bêta**.
- `scripts/verify-install.sh` defaults to baseline 1.33.0 (code 55) and
  expects 1.34.0 (code 56).

### Issues

- Issue #12 remains open for a real phone retest; this release makes no new
  claim about vivo hardware or a real Shizuku binder.

## [1.33.0] — 2026-12-19

A state-safety and Island fix release on `main`: the per-app Island template
chooser opens from the `template ›` label again, and the danger, compatibility,
profile and journal restore dialogs stay open across a recreation.

### Added

- **Four captures in `docs/screenshots/release133/`.** `Release133ProofTest`
  records the Island `template ›` label, the tweak danger confirmation, the
  profile danger warning and the journal restore picker in three looks.

### Fixed

- **The Island template chooser opens.** Tapping `template ›` on a picked app
  only toggled the app off because `onTemplateRequest` was never called. The
  label now opens the six-template chooser, keeps the app picked and saves the
  chosen template; the sheet also stays open across a recreation.
  `IslandTemplateChooserTest` covers both paths.
- **Tweak confirmations survive a recreation.** The danger and compatibility
  warnings stored an in-memory `PendingApply`; a rotation or look change closed
  them. They now save the tweak id and forced flag and resolve the tweak from
  the catalog again; `TweaksConfirmRestoreTest` confirms the restored dialogs
  still apply the same tweak.
- **The Home profile warning survives a recreation.** `DashboardScreen` keeps
  the risky profile id in `rememberSaveable`; `DashboardProfileConfirmRestoreTest`
  confirms the restored dialog still applies that profile.
- **The journal restore picker survives a recreation.** `JournalScreen` saves
  the open picker; `JournalRestoreDialogTest` confirms a restored picker still
  restores the chosen snapshot.

### Changed

- Version `1.33.0`, version code 55, channel **Bêta**.
- `scripts/verify-install.sh` defaults to baseline 1.32.0 (code 54) and
  expects 1.33.0 (code 55).

### Issues

- Issue #12 remains open for a real phone retest; this release makes no new
  claim about vivo hardware or a real Shizuku binder.

## [1.32.0] — 2026-12-18

A search and state-safety release on `main`: accents no longer hide results in
Discover and the app lists, the dark-schedule draft and the refresh dialogs
survive a recreation, and clearing the console transcript asks first. The
emulator CI also runs `scripts/verify-install.sh` from 1.31.0 to 1.32.0 and the
issue #19 row-band test on the signed release APK.

### Added

- **Search ignores accents everywhere.** Discover, the per-app refresh picker
  and Debloat compared raw strings, so `reglages` missed `Réglages`. The NFD
  normalisation already used by `TweakSearch` is now `SearchText.normalize`,
  shared by all four searches. `AwesomeFilterTest`, `AppOrderTest` and
  `DebloatAccentSearchTest` cover accented names, descriptions, tags, section
  headings and package labels.
- **The console asks before clearing its journal.** **Effacer** opens a
  confirmation naming the number of commands lost; **Annuler** leaves the
  transcript intact and **Effacer** clears it. English, French and Chinese
  strings; `ConsoleClearConfirmTest` drives both paths.
- **Four captures in `docs/screenshots/release132/`.** `Release132ProofTest`
  records an accent-less Discover search finding `Écran adaptatif` in OriginOS
  light, and the transcript confirmation in OriginOS light, Expressive light
  and Liquid Glass dark.
- **Emulator CI proves the upgrade and #19.** The emulator job now downloads
  the signed release APK, runs `scripts/verify-install.sh` (1.31.0 then the new
  APK with `adb install -r`) and runs `EmulatorJourneyTest`,
  including `issue19DebloatInstalledRowsKeepTheirOwnBands`.

### Fixed

- **The dark-schedule draft survives a recreation.** `darkStart`, `darkEnd`
  and `darkError` were plain `remember` values, so a rotation or a look change
  erased the typed times before Apply. They are `rememberSaveable`;
  `DarkScheduleRestoreTest` replays valid and invalid drafts and checks that
  Apply is the only writer.
- **Refresh dialogs stay open on their app.** The per-app rate picker and the
  clear-all confirmation were plain `remember` booleans/objects. They now keep
  the selected package name and the confirmation across recreation;
  `RefreshRestoreTest` picks a rate and confirms a clear after the restore.

### Changed

- Version `1.32.0`, version code 54, channel **Bêta**.
- `scripts/verify-install.sh` defaults to baseline 1.31.0 (code 53) and
  expects 1.32.0 (code 54). Its failure log now captures stderr in CI.
- The x86_64 API 34 emulator uses the `google_apis` image, whose ARM64 native
  bridge can install the ARM-only signed release APK; the plain `default`
  image refused it with `INSTALL_FAILED_NO_MATCHING_ABIS`.

### Issues

- Issue #19: the instrumented row-band and paging test passed on the API 34
  emulator; the 439-package Vivo retest still needs the phone.
- Issue #12: the helper bind timing, cold-start recovery and retry paths remain
  covered by `ShizukuHelperTest` and `HelperRecoveryUiTest`; a real Shizuku
  binder on a Vivo phone still needs the phone.

## [1.31.0] — 2026-12-17

An ergonomics and state-restore release on `main`: Discover is searchable and
keeps its no-root filter, the console keeps a typed command and refuses sends
while an action runs, Refresh asks before clearing every per-app rate, and the
Island playground keeps its preview across a rotation.

### Added

- **Discover is searchable.** The **Discover** index has a search field under
  its intro card that matches the name, description, repository, URL, access
  badge and tags of each tool, plus a section heading and its blurb. Empty
  sections stay hidden, the counter says how many tools remain
  (`Affichés : 4 sur 35 outils`) and an unmatched query shows a clear message.
  Both the query and the **Entrées sans root uniquement** switch survive a
  rotation. `AwesomeFilter` holds the matching rules; `AwesomeFilterTest`
  covers case, access badges, tags, hidden empty sections and no match, and
  `AwesomeSearchUiTest` drives the real screen.
- **Five captures in `docs/screenshots/release131/`.** `Release131ProofTest`
  records Discover with a query in OriginOS light and Liquid Glass dark, the
  no-match state in Expressive light, and the clear-all confirmation in
  OriginOS light and Liquid Glass dark.

### Fixed

- **The console keeps the command being typed.** The input was plain
  `remember`, so a rotation or a look change lost it. It is now
  `rememberSaveable`. The send button, the keyboard action and the quick
  commands share one `send`: nothing is sent for a blank command, and the send
  controls and quick buttons are disabled while an action runs.
  `ConsoleInputRestoreTest` replays the restore and both guards.
- **Refresh asks before clearing every per-app rate.** **Tout effacer** now
  opens a confirmation that names the number of apps affected and only clears
  after **Tout effacer** in the dialog; **Annuler** leaves the rates alone.
  The body is a plural resource (singular and plural in English and French) so
  `1 appli a sa propre fréquence` reads correctly. `RefreshClearConfirmTest`
  covers both the cancel and confirm paths.
- **The Island playground keeps its edits.** The title, content, template and
  progress were plain `remember` values, so a rotation or a look change reset
  the preview. They are now `rememberSaveable`; an untouched content follows a
  language change, while an edited one is kept. `IslandPreviewRestoreTest`
  replays the recreate and finds the title, content, progress template and
  80 % progress.

### Changed

- Version `1.31.0`, version code 53, channel **Bêta**.
- `AwesomeScreen` accepts `initialQuery` for captures, the same way
  `TweaksScreen` accepts `initialQuery` and `initialCategory`.
- The unit-test JVM gets 1.5 GB of heap: the 150-row render benchmark draws a
  400 × 42000 frame and exhausted the default worker heap once the full suite
  ran in one JVM.

### Issues

- Issues #12 and #19 remain open for a phone retest of 1.30.9; 1.31.0 keeps
  both fixes and makes no new claim about vivo hardware.

## [1.30.9] — 2026-12-17

A long-list and helper-reliability release on `main`: Debloat and Refresh show
every package or app in pages, the Refresh search survives a rotation, and the
shell helper gets a full cold start with an immediate Home recovery link.

### Added

- **Paged Debloat and Refresh lists.** Debloat's *Tous les paquets installés*
  list no longer stops at 200 rows: it opens on 80 rows and **Afficher N de
  plus** adds the next page until the last package. Refresh's per-app picker
  opens on 60 apps and reaches the rest the same way, with pinned apps first.
  A new filter or query starts again at the first page. Issue #19's
  439-package list is therefore complete and its first frame composes far fewer
  rows.
- **Geometry tests for row overlap.** `RowOverlapTest` mounts the real Debloat
  installed list and a long `GroupRow` at 130 % text, and asserts that rows keep
  their own vertical band and that the button moves below the description.
- **Eight captures in `docs/screenshots/release1309/`.** `Release1309ProofTest`
  records Home with a helper failure and its restart link, the Debloat installed
  list and the Refresh per-app list in OriginOS light and Liquid Glass dark,
  plus a close-up of the paged section and **Afficher 5 de plus**.

### Fixed

- **The shell helper gets a full cold start (issue #12).** A command now waits
  8 s for the asynchronous helper bind instead of 2.5 s, the same budget as an
  explicit restart. The wait returns at once when a bind ends without a binder
  instead of sleeping out the timeout, `restartHelper()` records why it failed
  and releases the stuck bind on timeout, and a failed helper command copies its
  reason into the UI state so Home shows **Redémarrer l'assistant shell** right
  away. `ShizukuHelperTest` drives the real client with a fake bind (slow cold
  bind, no callback, null binder, Shizuku off) and `HelperRecoveryUiTest` taps
  the Home restart link.
- **The Refresh search survives a rotation.** The per-app query was plain
  `remember`, so a rotation, look change or new locale cleared it. It is now
  `rememberSaveable`; `RefreshRestoreTest` replays the saved-state restore.

### Changed

- Version `1.30.9`, version code 52, channel **Bêta**.
- `DebloatScreen` accepts `initialMode` for captures, the same way
  `TweaksScreen` accepts `initialCategory`.

### Issues

- Answered **#19** with the paged installed list, the geometry tests and the
  1.30.9 APK to retest; answered **#12** with the cold-start, early-failure and
  restart fixes and the 1.30.9 APK to retest. Both stay open until a phone
  confirms the result.

## [1.30.8] — 2026-12-17

A legibility and comfort release on `main`: a high-contrast switch that
reaches every screen, live battery / storage / RAM tiles on Home, a single
shared glass animation, app lists sorted by the name people see, and a
screenshot of the passing emulator journey.

### Added

- **Contraste renforcé** (Settings → Appearance → *Legibility*). One switch
  applies to all three looks: pure white or black pages and cards, WCAG AAA
  text (7:1), 2 dp ink borders, no aura, no glass or shadow, and no floating
  glass dock. Each look keeps its accent hue. The choice is saved in `Prefs`,
  restores after a restart and travels in the Backup file.
- **Live status tiles on Home.** Under the hero card, three tiles show the
  battery percentage with its charging state, free storage out of the total
  and free memory out of the total. They read only public Android APIs, so
  they work with or without Shizuku and refresh on every resume. They stack
  in one column on narrow screens or when the font scale is at 125 % or more.
- **Screenshot of the passing emulator journey.** `scripts/emulator-journey.sh`
  now brings the dashboard back and saves `/tmp/emulator-journey.png` on
  success too, not only on failure. The `emulator-journey` artifact carries
  the image on green runs, and `docs/EMULATOR.md` shows the last one.

### Changed

- **App lists sort by their visible name.** Debloat (installed and disabled)
  and the Refresh app picker sort by the app label instead of the reverse-DNS
  package id, falling back to the package id when no label is known. The
  Refresh list computes its filter, order and 120-row cap once per change and
  still puts pinned apps first.
- **One shared Liquid Glass drift.** A single `rememberInfiniteTransition` in
  `ToolkitTheme` feeds every glass panel through `LocalGlassDrift` instead of
  one loop per pane. It is created only for the Liquid Glass look and is frozen
  when Android removes animations.
- **High-contrast pods stay readable at 200 %.** `OverflowAuditTest` now feeds
  the real dashboard the live metrics and audits the new high-contrast section
  and tiles in all three looks and all three languages at 200 % text.
- Version `1.30.8`, version code 51, channel **Bêta**.

### Issues

- Answered open reports **#19** (UI overlaps on 1.8.4; fixed in 1.8.5 and
  1.12.0), **#12** (Shizuku helper start; fixed in 1.6.1) and **#13**
  (`UserService` cast and Vivo detection; confirmed fixed by the reporter on
  1.8.4) on GitHub with the 1.30.8 APK to retest, and closed #13.

## [1.30.7] — 2026-12-17

Follow-up on `main`: a real instrumented journey now runs on a headless
Android emulator in CI, the bugs it exposed are fixed, About gains a
**Diagnostic** button, and a startup crash shows a recovery screen instead
of closing the app.

### Added

- **Real journey on an Android emulator in CI.** `EmulatorJourneyTest` runs
  in the `emulator` job after the build: it starts `MainActivity`, closes the
  first-steps page, binds a real widget with `AppWidgetHost`, searches and
  applies `clock-24-hour` through the real `Settings.System` provider, checks
  `time_12_24 = 24`, then opens the Journal and exports it through the system
  document picker. `scripts/emulator-journey.sh` grants notifications and
  `write_settings`, checks the AppOps value, reads the `am instrument` report
  and fails on `FAILURES!!!`. The job uses KVM on GitHub-hosted runners
  (x86_64 API 34 `default` image, `pixel_5`, 4 cores, 4 GB), with an arm64 API
  29 fallback when KVM is missing. `docker/emulator/` provides a reproducible
  Linux/KVM image and entrypoint; `docs/EMULATOR.md` documents both paths.
- **Diagnostic button in About.** `AboutDiagnostic` builds a plain-text
  report with the app version, channel, device model, density, theme,
  language and the last 20 journal lines. The About page has a **Diagnostic**
  button that copies the report and shows a confirmation. Settings also has a
  Diagnostic section to open, export or copy the longer report.
- **Startup recovery screen.** When the app crashes on startup,
  `CrashReportActivity` opens in the `:crash` process with **Réinitialiser les
  réglages** (after a confirmation, clears only `settings` and keeps the
  journal) and **Exporter le journal** through the system document picker,
  beside copying the trace and opening the app anyway.

### Fixed

- **Les premiers pas s'ouvrent après la première frame.** L'ouverture
  automatique attend la frame suivante avant de naviguer, pour que l'écran ne
  reste pas bloqué sur le tableau de bord au premier lancement.
- **A failed settings write is no longer journalised.** `TweakEngine.apply`
  keeps the previous journal when every action fails; the UI no longer shows
  a tweak as applied and then reverts it. A partial success still keeps the
  inverse actions for the actions that worked.
- **`SettingsShell.write` checks the real result.** It verifies the boolean
  returned by `Settings.System.putString` and reads the value back instead of
  ignoring a refusal.
- **Private `system` settings require Shizuku.** Android refuses private keys
  such as `show_touches`, `peak_refresh_rate`, `min_refresh_rate`,
  `show_refresh_rate` and `status_bar_show_battery_percent` from a
  non-privileged app even with *modify system settings*. `Access`, the CLI
  `ops` module and the catalog now classify them as `shell`; the four affected
  tweaks (`force-max-refresh-rate`, `refresh-rate-overlay`,
  `show-battery-percentage`, `show-touches`) require Shizuku or adb.

### Changed

- **7 tweaks work without Shizuku**, all on public `system` keys: 24-hour
  clock, rotation lock, font scale, screen timeout, adaptive brightness,
  touch sounds and haptics. The *Works without Shizuku* filter, CLI catalog and
  docs match this list.
- Version `1.30.7`, version code 50, channel **Bêta**.

## [1.30.6] — 2026-12-16

Follow-up on `main`: widgets and the quick-settings tile stay usable on a
third-party launcher, the journal export goes through the Android document
picker on Android 10 and 14, the 1.30.4 → 1.30.5 upgrade is checked with real
data and a phone command, the TalkBack path and 200 % text are audited, and
About shows the signing certificate, the APK SHA-256 and a copy button.

### Added

- **Journal export through the Storage Access Framework.** `JournalExport`
  now declares `text/plain` and writes only to the `content://` URI returned by
  the system document picker through `ContentResolver.openOutputStream`, in
  `"wt"` mode so an older, longer file is truncated; it never opens a
  filesystem path of its own. `JournalScreen` passes the URI from
  `CreateDocument` directly to `JournalExport.write`. The backup writer uses the
  same truncating mode, and the app's receiver registration uses
  `RECEIVER_NOT_EXPORTED` on Android 13+ while keeping the API 29–32 signature.
  `JournalExportSafTest` runs four tests on SDK 29 (Android 10) and SDK 34
  (Android 14): the picker action, MIME type and suggested title, plus a write
  and overwrite through a `content://` URI that checks the old text is gone.
- **Real 1.30.4 → 1.30.5 migration check.** Five real 1.30.4
  `SharedPreferences` fixtures (`settings`, `journal`, `config_snapshots`,
  `modification_history`, `failures`) live in
  `app/src/test/resources/migration/v1304/shared_prefs/`. `Migration1305Test`
  replays the upgrade with four tests: every preference is still read, the
  journal, snapshots, history and failures survive, a normal theme change keeps
  everything else, and an export after the upgrade carries the old choices and
  journal. On a phone, `scripts/verify-migration.sh` builds debug APKs from the
  `v1.30.4` and `v1.30.5` tags, seeds the same files with `adb run-as`, installs
  1.30.5 over 1.30.4 with `adb install -r`, compares every value and opens the
  **Journal** screen to see the migrated row. The command and expected output
  are in `docs/VERIFY-INSTALL.md`.
- **TalkBack and 200 % text path completed.** Nine `Switch` controls now carry
  their row name (Dashboard ×2, Settings ×4, Refresh, Origin Island, Awesome),
  the icon picker and the refresh-rate dialog expose a radio group with a
  selected state, the island app chips are named checkboxes, and refresh rows
  are tagged per package. `comp_ok` is gone: dialogs close with **Fermer** /
  **Close** / **关闭**. `TalkBackJourneyTest` adds nine scenarios for switches,
  radio choices, chips and dialogs; `OverflowAuditTest` now also requires every
  clickable node to have a useful label and a state for
  Switch/RadioButton/Checkbox, across 21 surfaces × 3 looks × 3 languages at
  200 %.
- **About shows the installed signature and APK SHA-256.**
  `AboutFactsReader` reads the signing certificate through `PackageManager` and
  hashes the installed APK from `ApplicationInfo.sourceDir`. The About page has
  a **Signature de l’installation** section with the certificate fingerprint
  (uppercase colon bytes, eight per line), the 64-char APK SHA-256 (four lines
  of 16) and a **Copier le SHA-256** button that copies the unbroken lowercase
  hash and shows a politely announced confirmation. Missing facts show
  **Indisponible** with no copy button. `AboutInfoTest` checks the formatting
  and a known file digest; `AboutPageUiTest` checks the certificate, the hash,
  the clipboard content and the confirmation. The certificate is
  `DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D`.

### Fixed

- **Widgets and the tile refresh reliably after a reboot.** `MainActivity.onStart`
  passes a widget-refresh callback to `StartupRecovery.resume`, so the saved
  look and state are redrawn after a reboot or force-stop even when a fresh
  process opens the app. `WidgetUpdater.refreshAll` also asks
  `FavoriteTileService.requestRefresh`, and the missing-size path now tries the
  declared minimum, then maximum, then the default. `widget_notif_info.xml`
  declares a 180 dp minimum resize width. `WidgetRobustnessTest` adds three
  checks: providers write the dark palette when the launcher context stays
  light, opening the app after a simulated reboot redraws a placed widget from
  the newly saved look, and every provider is readable at its declared minimum
  size with the `MAX` fallback. No `RECEIVE_BOOT_COMPLETED` permission is added.

### Changed

- Version `1.30.6`, version code 49, channel **Bêta**. `AboutInfoTest`, the
  diagnostic fixture in `OverflowAuditTest` and the six About captures in
  `docs/screenshots/release126/` read 1.30.6 / 49.
- `scripts/verify-install.sh` expects 49 / 1.30.6 over the 1.30.5 baseline (48).
  `scripts/verify-migration.sh` and the migration section of
  `docs/VERIFY-INSTALL.md` keep the 1.30.4 → 1.30.5 pair by default.

### Verified

- **546 JVM tests, 0 failures** (520 in 1.30.5, 26 added): `WidgetRobustnessTest`
  (+3), `JournalExportSafTest` (4), `Migration1305Test` (4),
  `TalkBackJourneyTest` (9), `AboutInfoTest` (+3) and `AboutPageUiTest` (+3).
  `lintDebug` reports **0 errors** (181 warnings).
- Local unsigned release: **1,681,600 bytes**, **318,400 bytes under the
  2,000,000-byte gate**; `:app:verifyReleaseApkSize` passes.
- **Published signed release** `v1.30.6`
  ([release](https://github.com/cameleonnbss/originos-toolkit/releases/tag/v1.30.6),
  CI run `49699480092`): **1,689,792 bytes** (310,208 bytes under the gate),
  SHA-256
  `c91ab0224b01b80bab05b6d7aa6e4fe4e1a44d1645828e542483a4fbe71d6c4b`.
  Measured on the downloaded asset with `wc -c`, `sha256sum`,
  `apksigner verify --print-certs` and `aapt dump badging`: versionCode **49**,
  versionName **1.30.6**, certificate
  `DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D`.
  The release notes carry the same size and SHA-256.

### Not verified

- No phone and no KVM: real third-party launcher widgets and quick-settings
  tile under the real system dark mode, the real Android document picker on
  Android 10 and 14, `scripts/verify-migration.sh` and `adb install -r` on a USB
  phone, real TalkBack speech at 200 %, and reading the certificate and APK
  hash from a real installed signed APK still need the test phone.

## [1.30.5] — 2026-12-16

Follow-up on `main`: the recovery path after a restart is testable, widgets and
the tile survive dark mode, small sizes and another launcher, first steps
explain the app and reopen from Settings, the journal exports a readable text
file, and all screens pass the 200 % text audit.

### Added

- **Startup recovery as a testable coordinator.** `StartupRecovery.resume`
  applies `StartupPolicy` to the watcher and the overlay: start when the saved
  switch is on and the grant is present, wait without clearing the switch when
  the grant is missing, do nothing when it was never on. `MainActivity.onStart`
  calls it. `StartupRecoveryTest` simulates a reboot and a force-stop with a
  fresh `Prefs` plus a revoked-then-restored grant, checking the saved rates,
  theme, language, favorites and the restoration of pending originals.
  `docs/VERIFY-INSTALL.md` now has the exact on-phone procedure with `adb`
  commands, the three cases and the expected results; it still adds no
  `RECEIVE_BOOT_COMPLETED`.
- **Widgets and tile robust to dark mode, small sizes and another launcher.**
  `WidgetSkin` chooses explicit light/dark plates and literal colours from the
  phone's night mode, so a launcher whose own configuration differs still gets
  a readable widget. All six widgets read the host width and height,
  re-render in `onAppWidgetOptionsChanged` and shrink type and padding at their
  minimum size. `FavoriteTileCopy` gives the quick-settings tile a short label
  (the tweak name) with state in the active colour, subtitle and TalkBack
  description. `WidgetRobustnessTest` covers dark/light cross-host, minimum
  sizes, fr/en/zh and the tile copy.
- **First steps clarified.** The page now opens with **Ce que fait l’appli**,
  the order to follow and the exact permission steps, including turning on
  *Allow modifying system settings* and coming back. A **Revoir les premiers
  pas** row in the Settings root reopens it, next to the existing About row.
  `FirstStepsUiTest` checks the new content and the Settings button.
- **Readable journal export.** `JournalExport` writes a localised UTF-8 text
  file with the export date, active filters, each row’s date, action, tweak
  name, before/after values and undo availability. The Journal has an
  **Exporter** button; its document picker is composed only after the tap.
  `JournalExportTest` checks the content in English and French, and
  `JournalScreenTest` checks the button.

### Fixed

- **Origin Island fields no longer truncate or overlap at 200 %.** The title
  and content fields put their labels above multi-line fields, and the
  decorative island preview stops cutting its sample text. `OverflowAuditTest`
  now mounts all 21 surfaces (all 15 screens, with the six extra settings
  panes) in three looks and fr/en/zh at 200 % text: it adds Profile Files,
  Emergency Rollback and Origin Island.

### Changed

- Version `1.30.5`, version code 48, channel **Bêta**. `AboutInfoTest`, the
  diagnostic fixture and the six About captures in
  `docs/screenshots/release126/` read 1.30.5 / 48.
- `scripts/verify-install.sh` expects 48 / 1.30.5 over the 1.30.4 baseline (47).

### Verified

- **520 JVM tests, 0 failures** (492 in 1.30.4, 28 added), `lintDebug` reports
  0 errors, and `:app:verifyReleaseApkSize` passes.
- Local unsigned release: **1,680,236 bytes**, **319,764 bytes under the
  2,000,000-byte gate**.
- **Published signed release** `v1.30.5`
  ([release](https://github.com/cameleonnbss/originos-toolkit/releases/tag/v1.30.5),
  CI run `49690129668`): **1,688,428 bytes** (311,572 bytes under the gate),
  SHA-256
  `68163209c76de8ea221d0b11267540c39eef009266fc9272c0722bf9891882c5`.
  Measured on the downloaded asset with `wc -c`, `sha256sum`,
  `apksigner verify --print-certs` and `aapt dump badging`: versionCode **48**,
  versionName **1.30.5**, certificate
  `DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D`.
  The release notes carry the same size and SHA-256.

### Not verified

- No phone and no KVM: the real procedure in `docs/VERIFY-INSTALL.md` (reboot,
  force-stop, revoked permission), real launcher widgets and tile on a third-party
  launcher or under a real dark system, TalkBack at 200 %, the Android document
  picker for the journal export and `adb install -r` over 1.30.4 still need the
  test phone.

## [1.30.4] — 2026-12-15

Follow-up on `main`: complete theme accents on the home screen, clearer empty
states and action results, a saved switch that survives a revoked grant, and
captures for all six settings panes.

### Fixed

- **A revoked grant no longer loses the watcher or overlay choice.** Opening
  the app with a missing permission cleared `refreshWatcherEnabled` or
  `overlayEnabled`, forgetting what the user asked for and the originals the
  watcher still held. `StartupPolicy` now returns `WAIT_FOR_GRANT` and leaves
  the saved switch untouched; when the grant comes back, the next start
  resumes the service and restores the pending originals. `StartupPolicyTest`
  checks both the waiting and the resumed case.
- **All six widgets use every accent of the chosen look.** Expressive and Glass
  cards already changed, but their chips, action fills and favorite status still
  used the blue OriginOS accent. Widgets now pick their card, quiet chip, active
  action, action text and accent colour from the saved style, day and night.
  `WidgetThemeAccentTest` mounts every component in all three looks and checks
  the drawables and accent colour.
- **Every list has an empty state and every action answers.** Discover says when
  the no-root filter leaves nothing, profile files says when the catalog has no
  profile, and the Island picker explains when no launchable app is loaded.
  Rate, watcher, overlay, package, animation, console, profile and revert
  actions now show a localized done or failed sentence instead of staying
  silent or answering in hard-coded English. `EmptyScreensTest` drives the
  filter and profile empty states; `LocalizedFeedbackTest` checks all 25 new
  messages differ from English in French and Chinese.
- **Long text wraps everywhere and the dark-schedule labels no longer overlap.**
  Remaining line caps on page headers, badges, key/value rows, brand text,
  quick tiles, console hints and recent-search chips are gone. The two dark
  schedule time fields moved their labels above the fields because the floating
  labels covered the value at 200 % in all three looks and languages.
  `OverflowAuditTest` now also mounts all six settings panes, for 18 screens × 3
  looks × fr/en/zh at 200 % text.

### Changed

- Version `1.30.4`, version code 47, channel **Bêta**. `AboutInfoTest` and the
  About captures now read 1.30.4 / 47.
- **Settings captures added.** `SettingsPanesPreviewTest` records Appearance,
  Access, Behaviour, Language, Tools and Maintenance in French in all three
  looks; the 18 images are in [`docs/screenshots/settings/`](docs/screenshots/settings/)
  and linked from [docs/LAYOUT-CHECKS.md](docs/LAYOUT-CHECKS.md).

### Verified

- **492 JVM tests, 0 failures** (480 in 1.30.3, 12 added): `WidgetThemeAccentTest`
  (2), `EmptyScreensTest` (2), `LocalizedFeedbackTest` (1),
  `SettingsPanesPreviewTest` (1), and `OverflowAuditTest` grew from 12 to 18
  cases. `lintDebug` reports 0 errors.
- Local unsigned release: **1,653,385 bytes**, **346,615 bytes under the
  2,000,000-byte gate**.
- **GitHub release `v1.30.4` published**, tag at `85dc342`. The signed asset
  `originos-toolkit-1.30.4-release.apk` is **1,661,577 bytes** (338,423 bytes
  under the gate), SHA-256
  `9b62d64f3d24cc28208040c57cb9295af8abd2192bea62b2a680118d1df6b90b`,
  versionCode **47**, versionName **1.30.4**. The downloaded asset passes
  `apksigner verify --print-certs` with the same certificate as 1.22.0–1.30.3.
  The debug asset is 17,515,688 bytes, and the notes carry the same SHA-256 and
  size. CI run `49681246349` passed the build/test/lint job and the publish job.

### Not verified

- No phone and no KVM: the watcher after a real reboot, force-stop or revoked
  permission, real launcher widgets and tiles, genuine TalkBack at 200 % text,
  and `adb install -r` over 1.30.3 still need the test phone.

## [1.30.3] — 2026-12-15

Follow-up on `main`: the remaining refresh-rate edge cases, the last theme
leak in the favorites widget, and large-font text in About and Discover.
Published as `v1.30.3`.

### Fixed

- **No refresh-rate original is lost.** A refused settings read used to be
  stored as an empty original, which a later restore turned into a delete.
  `WatcherOriginals.capture` now stops on a failed read and never overwrites a
  saved value. A partial apply rolls back, a failed pause keeps the pin, and a
  pending original makes the next poll retry the restore even when the app
  follows the system or no foreground app is known. `WatcherOriginalsTest`
  covers a failed read and a partial restore; `WatcherPolicyTest` covers the
  pending-original retries.
- **The favorites widget follows the chosen look.** The other five home-screen
  components already read the saved style, but the favorites plate kept the
  OriginOS card in every theme. It now uses the same card, and changing the look
  redraws placed widgets immediately. `FavoritesWidgetRemoteViewsTest` checks
  all three card drawables.
- **Long labels stay whole at 200 % text.** The two About badges were measured
  in a plain Row, so the channel badge was squeezed to 110 px and ellipsised;
  a FlowRow now gives each badge the card width. Discover repository paths were
  cut after two lines and now take the lines they need. `OverflowAuditTest`
  mounts twelve screens in all three looks and fr/en/zh at 200 % text and fails
  on ellipsis, height overflow or overlapping text.

### Changed

- Version `1.30.3`, version code 46, channel **Bêta**. The About page reads the
  current version and still shows the beta channel.
- `AboutInfoTest` checks the current `BuildConfig.VERSION_NAME` and
  `VERSION_CODE` (1.30.3 / 46).

### Verified

- **480 JVM tests, 0 failures** (460 in 1.30.2, 20 added): `WatcherOriginalsTest`
  (2), `WatcherPolicyTest` (5), `FavoritesWidgetRemoteViewsTest` (1) and
  `OverflowAuditTest` (12).
- Local unsigned release: **1,645,756 bytes**, **354,244 bytes under the
  2,000,000-byte gate**. `:app:verifyReleaseApkSize` passes and `lintDebug`
  reports 0 errors.
- **GitHub release `v1.30.3` published**, tag at `0ad11b2`. The signed asset
  `originos-toolkit-1.30.3-release.apk` is **1,653,948 bytes** (346,052 bytes
  under the gate), SHA-256
  `c0b47c4de56fd7b754d94b8282a31bedf5d478f3a234e6c7246e37524feeb57a`,
  versionCode **46**, versionName **1.30.3**. The downloaded asset passes
  `apksigner verify --print-certs` with the same certificate as 1.22.0–1.30.2.
  The debug asset is 17,506,946 bytes, and the notes carry the same SHA-256 and
  size. CI run `49674996806` passed the build/test/lint job and the publish job.

### Not verified

- No phone and no KVM: the real watcher with a revoked grant, a reboot or
  force-stop, a real launcher widget, and real TalkBack at 200 % text still need
  the test phone.

## [1.30.2] — 2026-12-15

Published as `v1.30.2` on 2026-12-15: three runtime corrections found after
1.30.1.

### Fixed

- **Permissions and device state refresh on return.** Returning from Android's
  settings screens paused the activity without re-reading the ViewModel state,
  so a new modify-system-settings or usage grant stayed invisible. `OnResumeRefresh`
  in `AppNav` now calls `viewModel.refresh()` on every `RESUMED` transition.
  `ResumeRefreshTest` moves a lifecycle through CREATED → RESUMED → STARTED →
  RESUMED and checks the refresh runs once per foreground visit.
- **Refresh watcher works without Shizuku.** `PerAppRefreshService` sent raw
  command strings, which `SettingsShell` refuses because it only accepts typed
  argv calls. With only the modify-system-settings grant, the watcher could not
  read, apply or restore a refresh rate. `WatcherSettings` now builds typed
  `ShellCall.Argv` calls for get, put and delete; `WatcherSettingsTest` runs them
  through the real `SettingsShell` and checks the device values.
- **Original refresh rates survive a failed restore.** `restoreOriginals`
  cleared the saved peak and min values even when the writes were refused, so
  the phone's own rates were lost. `WatcherOriginals.restore` clears each
  original only after its command succeeds, and the service retries a failed
  restore on the next poll. `WatcherOriginalsTest` covers a refused restore
  followed by a granted one.

### Changed

- Version `1.30.2`, version code 45, channel **Bêta**. The About page reads the
  current version and still shows the beta channel.
- `AboutInfoTest` checks the current `BuildConfig.VERSION_NAME` and
  `VERSION_CODE` (1.30.2 / 45), and builds the release-notes URL from that
  version instead of a hard-coded tag.

### Verified

- **460 JVM tests, 0 failures** (457 in 1.30.1, 3 added): `ResumeRefreshTest`,
  `WatcherSettingsTest`, `WatcherOriginalsTest`.
- Local unsigned release: **1,645,756 bytes**, **354,244 bytes under the
  2,000,000-byte gate**. `:app:verifyReleaseApkSize` passes and `lintDebug`
  reports 0 errors. The byte size is identical to 1.30.1 because the version
  strings keep the same length and the fixes add no resource or dependency.
- **GitHub release `v1.30.2` published**, tag at `e7991e8`. The signed asset
  `originos-toolkit-1.30.2-release.apk` is **1,653,948 bytes** (346,052 bytes
  under the gate), SHA-256
  `40285320051fea1cf0f5cdfa915b0a1bb28cdc3b4b7c5c27ac9a2171871d0154`,
  versionCode **45**, versionName **1.30.2**. The downloaded asset passes
  `apksigner verify --print-certs` with the same certificate as 1.22.0–1.30.1.
  CI run `49668456087` passed 460 tests, lint, the signed build, the size gate,
  the signature check, the version check and the release job.

### Not verified

- No phone and no KVM: returning from a real Android settings screen, the real
  watcher with only the settings grant, a reboot or force-stop, and real
  TalkBack on the About page still need the test phone.

## [1.30.1] — 2026-12-15

The first follow-up release: restart and persistence fixes plus a dedicated
About page. Published as `v1.30.1`.

### Added

- **Dedicated About page.** Settings → **À propos** now opens its own route
  (`AppRoutes.ABOUT`) with its own header, back arrow and scroll, showing the
  same facts as before: version, version code, package id, build date, release
  notes link, update check, **Premiers pas**, licence and links. The top badges
  show `Version 1.30.1` and `Canal : Bêta`, and the Version group has a
  **Canal** row set to **Bêta** (English **Beta**, Chinese **测试版**).
  `AboutPageUiTest` mounts the real page in French and checks the version, the
  beta channel, **Premiers pas** and the back-arrow route.
- **Startup rules for both foreground services.** `StartupPolicy` decides
  whether the refresh watcher and the FPS overlay start again or clear their
  saved switch when the permission was revoked. `StartupPolicyTest` covers the
  on/granted, never-on and revoked cases for both.

### Fixed

- **Safety snapshots load at launch.** `ToolkitUiState.snapshots` is now filled
  from disk at start and on every state refresh, instead of staying empty until
  an unrelated action. `RestartPersistenceTest` checks the saved snapshots are
  in the initial state.
- **Restoring a backup applies look, language and icon.** When the restored
  preferences change `themeStyle`, `themeMode`, `languageTag` or `iconStyle`,
  `RestoreReport.restartRequired` is true; the app applies the launcher icon
  alias, consumes the flag and recreates once. A restore with no visual change
  does not recreate. `RestartPersistenceTest` covers both paths.
- **Favorites redraw on star.** `toggleFavorite` now calls
  `WidgetUpdater.refreshAll` and `FavoriteTileService.requestRefresh`, so the
  widget and quick-settings tile follow a star immediately.
- **Watcher and overlay restart on app start.** `MainActivity.onStart` restarts
  `PerAppRefreshService` and `FpsOverlayService` when their switch is on and
  the permission is still granted; it clears the switch when Android revoked
  the grant.
- **No duplicate vsync loop.** `FpsOverlayService.onStartCommand` posts the
  `Choreographer` callback only once when the running service is started
  again.
- The restore row in settings now says that look, language and icon apply
  immediately.

### Changed

- Version `1.30.1`, version code 44, channel **Bêta**.
- `AboutInfoTest` now expects `1.30.1` and code `44`.

### Verified

- **457 JVM tests, 0 failures** (449 in 1.30.0, 8 added): `AboutPageUiTest`
  (2), `StartupPolicyTest` (3), `RestartPersistenceTest` (3).
- Local unsigned release: **1,645,756 bytes**, **354,244 bytes under the
  2,000,000-byte gate**. `:app:verifyReleaseApkSize` passes and `lintDebug`
  reports 0 errors.
- **GitHub release `v1.30.1` published**, tag at `15bf486`. The signed asset
  `originos-toolkit-1.30.1-release.apk` is **1,653,948 bytes** (346,052 bytes
  under the 2,000,000-byte gate), SHA-256
  `59fe6e4d6e32e4569f055f179390bd395988b693ae2c0ecd1eea2fcb4c699f61`,
  versionCode **44**, versionName **1.30.1**. `apksigner verify --print-certs`
  on the downloaded asset shows the same certificate as 1.22.0–1.30.0
  (`DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D`).
  The signed file is 8,192 bytes larger than the local unsigned build (signature
  block and alignment).
- The About page renders are recorded in `docs/screenshots/release126/` for
  the three looks in light and dark.

### Not verified

- No phone and no KVM: the recreated activity on a real device, a real
  process restart, the real widget and quick-settings tile refresh, the
  overlay and watcher restart after a real reboot, and real TalkBack on the
  new About page still need the test phone.

## [1.30.0] — 2026-12-15

The guidance release: every tweak says whether it fits the phone, the journal
can search and filter itself, and a first-steps page explains the setup once.

### Added

- **Per-tweak compatibility.** Each tweak already declared its OriginOS
  versions in the catalog. `TweakCompatibility` now turns that list, the
  Android version, the maker and the helper into three states: **Fonctionne**,
  **À vérifier** and **Non pris en charge**, with one reason sentence. The card
  shows the state and the reason. An unsupported tweak opens an explicit
  warning before the danger dialog; **Appliquer quand même** is a separate
  choice. A profile with no phone identity stays **À vérifier**, never a false
  rejection. `CompatibilityTest` checks that all 42 catalog tweaks declare a
  version list, then covers a supported Vivo, a Google phone, a
  Vivo without the helper, an unreadable version, an unlisted version, an
  unverified tweak, Android 9 and an empty profile. `CompatibilityWarningTest`
  checks the bad-phone warning, cancel and confirm, and that the right phone
  has no warning.
- **Journal search and filters.** `JournalSearch` searches the tweak name
  without case or accents and filters **Aujourd’hui**, **Cette semaine**,
  **Tout** and **Appliqué**, **Retiré**, **Annulé**. The screen adds one search
  field, two pill rows, a result count and an empty result that clears every
  filter. `JournalFilterTest` uses a known four-row set around Monday and
  covers each period, each action and `reglages` → **Réglages**;
  `JournalFilterUiTest` types in the real field, taps a real pill and clears a
  real empty state.
- **First-steps page.** Three steps — helper, system-settings permission, first
  tweak — each show their real state and a button to the permission screen,
  the Shizuku guide or the tweak list. The page opens by itself once, is
  dismissible, never returns after the three steps are true, and Settings →
  About opens it again. `FirstStepsTest` checks the gate; `FirstStepsUiTest`
  checks three **Fait** rows and the About entry.
- **Single-row undo proof.** `SingleJournalUndoTweakTest` applies three tweaks,
  undoes the middle history row and checks that its value returns while the
  first and third stay applied and in the journal. The row button and the
  snackbar **Annuler** already existed since 1.27; this release proves the
  isolation.

### Changed

- Version `1.30.0`, version code 43.
- The release budget is now **2,000,000 bytes**, not 3,050,000.
- **200 % proof for the new pages.** `Release130ProofTest` records
  `docs/screenshots/release130/compat-200.png`, `journal-filter-200.png` and
  `firststeps-200.png`.

### Verified

- **449 JVM tests, 0 failures** (420 in 1.29.0, 29 added), in GitHub Actions
  on `main` (`ecc549e`).
- Local unsigned release: **1,645,188 bytes**, **354,812 bytes under the
  2,000,000-byte gate**. `:app:verifyReleaseApkSize` passes.
- **GitHub release `v1.30.0` published**, tag at `ecc549e`. The signed asset
  `originos-toolkit-1.30.0-release.apk` is **1,653,380 bytes** (346,620 bytes
  under the 2,000,000-byte gate), SHA-256
  `f5d5e87215e595a7b4e9925ed92b58919f3e0e44afbbdea1543c13a2643fc30b`,
  versionCode **43**, versionName **1.30.0**. `apksigner verify --print-certs`
  on the downloaded asset shows the certificate
  `DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D`.
  The signed file is 8,192 bytes larger than the local unsigned one (signature
  block and alignment); that is why its SHA-256 differs from the local
  unsigned SHA-256
  `cf3e6d8ba9bd503386fee2cd45248642f5826af9eb154714dfc783a415dae5e5`.
- The four GitHub secrets (`RELEASE_KEYSTORE_BASE64`,
  `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD`)
  were already present; none was missing. CI built with them, verified the
  signature, the version, the APK size and every JVM test.
- Captures are in `docs/screenshots/release130/` at 200 %.

### Not verified

- No phone and no KVM: the real warning spoken by TalkBack, a real Shizuku
  reconnect, the permission screen returning to the app and the automatic
  first-steps visit across a real reinstall still need the test phone.

## [1.29.0] — 2026-12-14

The widget rewrite: Glance is gone, the favorites widget is classic
`RemoteViews`, and the app now finishes the accessibility work it started.

### Added

- **Long-press menu on a tweak.** A small menu offers **Appliquer** or **Retirer**,
  **Ajouter aux favoris** / **Retirer des favoris**, and **Voir le détail**. It
  contains nothing else. The menu is a Compose `DropdownMenu` with a `paneTitle`,
  and the header exposes a named long-click action, so TalkBack says
  *Ouvrir le menu d’actions pour …* before the menu opens.
  `TweakMenuTest` opens it by a real long press in both states and checks the
  three labels, the pane title and the apply call; the off state must not offer
  **Retirer**, and the on state must not offer **Appliquer**.
- **Reduced motion.** `Motion.isReduced` reads the three system animation scales
  (`ANIMATOR_DURATION_SCALE`, `TRANSITION_ANIMATION_SCALE`,
  `WINDOW_ANIMATION_SCALE`); any zero means the system asked for no animation.
  `rememberReduceMotion` watches the settings while the app is open, and
  `LocalReduceMotion` is provided by `ToolkitTheme`. Navigation, the press
  scale, the tweak marker and chevron, the search clear button, the busy bar,
  the glass drift and the Help scroll use a snap or no transition. `MotionTest`
  covers all-off, one-off and normal; `ReduceMotionUiTest` mounts the real theme
  and bar with the setting at zero.
- **200 % proof for Home and Diagnostic.** `Release129ProofTest` records
  `docs/screenshots/release129/main-200.png` and `diagnostic-200.png`;
  `FontScaleAccessibilityTest` also mounts both pages at 200 % and fails if any
  laid-out text is ellipsised or overflows its height.

### Changed

- **The favorites widget is now classic `RemoteViews`.** The same three rows,
  **Activé** / **Désactivé**, tap to apply or revert, title opens the app, and a
  favorite that cannot run opens the app instead. One `widget_favorites.xml`
  serves 2×1 and 4×1: the three rows use `layout_weight=1`, and the provider
  reduces type and padding below 200 dp. Every colour is an XML resource with a
  `values-night` counterpart and no colour is stored in a RemoteViews action, so
  the launcher can re-apply the tree when the system theme changes. A
  configuration-change receiver in `OriginOsApp` also asks the provider to
  refresh placed instances. `FavoritesWidgetRemoteViewsTest` applies the real
  tree at 110 dp and 250 dp, measures the 2×1 case, checks the three rows, the
  state labels, the empty state and the night colours.
- Version `1.29.0`, version code 42.

### Removed

- `androidx.glance:glance-appwidget`, its Material artifact, its ProGuard keep
  rules and `FavoritesGlanceWidget.kt`. The widget no longer starts a Compose
  runtime inside the launcher.

### Verified

- **420 JVM tests, 0 failures** (402 in 1.28.0, 18 added); `verifyPaparazziDebug`
  is green and the two 200 % renders are recorded. `:app:lintDebug` is clean.
- Local unsigned release: **1,619,500 bytes** (3,050,000-byte gate), **1,430,500
  bytes** of headroom, **3,372 dex classes** and **114 APK entries**. Against the
  1.28.0 local build that is **−767,060 bytes**, **−568 classes** and **−970
  entries**.
- Published signed release: **1,627,696 bytes**, **1,422,304 bytes** under the
  3,050,000-byte gate, **3,372 classes**, **114 entries**, versionCode **42**,
  versionName **1.29.0**, built in CI in **166 s**. SHA-256
  `9444e049c65bf152fc49f5cfef9b5cf00ff246512fa364736f86ff7125e04a7f`. Against the
  signed 1.28.0 APK that is **−771,152 bytes**; the signed build is only 8,196
  bytes larger than the local unsigned build.
- **Why the recovery is 771 kB, not 0.8 MB.** The measured Glance cost in 1.27.0
  was 795,796 signed bytes, 615 classes and 972 entries versus 1.26.0. The
  replacement and the other 1.29 code add 24,644 signed bytes, so the net against
  1.28.0 is 771,152 bytes. Glance itself was only 795,796 bytes: even a free
  replacement could not reach 800,000 bytes without deleting another feature.
  The 24,644 bytes buy the resize handling, the night resources, the theme
  refresh, the long-press menu and the reduced-motion plumbing.

### Not verified

- **No phone and no KVM.** The real launcher with the widget at 2×1 and 4×1, a
  real system light/dark switch with the app closed, the long-press menu spoken
  by TalkBack, the Android *Remove animations* switch while the app is open, and
  the signed install over 1.28.0 still need the test phone.
- No cold-start number: the Macrobenchmark still needs a phone.

## [1.28.0] — 2026-12-14

The support release: one tap from the quick-settings panel, a page that says
exactly what the helper is doing, an undo action after a whole restore, and a
quiet update banner. No new dependency.

### Added

- **Quick-settings tile for favorite 1.** `FavoriteTileModel` uses the first starred
  tweak in catalog order, the same rule as the first widget row. The tile shows
  **Activé** / **Désactivé**, applies or reverts through `FavoritesWidgetToggle` and
  the real engine, and has an explicit TalkBack label naming the tweak and the
  action. It opens the app when no favorite can run. `FavoriteTileTest` checks the
  model against the real catalog and toggles 0 → 1 → 0.
- **Diagnostic du helper.** Settings → Maintenance opens a page with the Shizuku
  connection state, its version, how it was started (root, ADB or wireless, not
  exposed), the Shizuku error, the four permissions the app uses, the app version
  and Android version. **Reconnecter Shizuku** refreshes the binder, asks for the
  permission if needed and rebuilds the helper off the main thread; **Copier le
  rapport** puts the same report as Settings into the clipboard. `DiagnosticStatusTest`
  covers absent and present values; `DiagnosticScreenTest` reads them from the
  mounted French page.
- **Annuler la restauration.** After **Tout restaurer**, a notification names up to
  three restored tweaks and counts the rest. Its action carries the id of the
  **Avant Tout restaurer** snapshot and restores that whole state in a receiver, so
  a process restart before the tap loses nothing. `RestoreNoticeTest` applies three
  tweaks, restores an empty snapshot, then restores the safety snapshot exactly as
  the receiver does and checks all three values return.
- **Discreet update banner.** Home reads the latest GitHub release once per launch.
  A newer version adds one row with **Ouvrir** and a dismiss button; an offline
  phone, a failed read and a current install show nothing. It reuses `UpdateChecker`
  and adds no dependency. `UpdateBannerTest` covers current, newer, offline and
  failed outcomes.
- **French renders** of the absent/present Diagnostic page and the update row in
  `docs/screenshots/release128/`.

### Changed

- Version `1.28.0`, version code 41.
- The update policy is now one check per launch plus the manual About check. The
  manifest, `SECURITY.md`, `docs/PERMISSIONS.md`, FAQ and data-source page say so;
  the check still sends no device data, and no background service was added.
- `POST_NOTIFICATIONS` now also covers the restore notice. If it is denied, the
  restore still works; only the notice with its undo button is absent.

### Verified

- **402 JVM tests, 0 failures** (391 in 1.27.0, 11 added); `verifyPaparazziDebug`
  is green and the three 1.28 renders are recorded. `:app:lintDebug` is clean.
  `ThemeContrastTest` still checks the semantic colours used by the new pills.
- Local unsigned release: **2,386,560 bytes** (3,050,000-byte gate), **663,440
  bytes** of headroom. That is **26,696 bytes** more than the 1.27.0 local unsigned
  build; the tile, page, banner and notification add no dependency.
- Published signed release: **2,398,848 bytes**, **651,152 bytes** under the
  3,050,000-byte gate, versionCode **41**, versionName **1.28.0**, signed with the
  same certificate as 1.22.0–1.27.0. SHA-256
  `547e12b7656f7714c23ce7c25d0ecc41b0b23ee4349531b8be8a98b813313f67`. The signed
  APK is 26,644 bytes larger than 1.27.0 and 12,288 bytes larger than the local
  unsigned build. It has 3,940 classes and 1,084 entries, against 3,914 and 1,083
  in 1.27.0: +26 classes and one XML entry, the 1.28 code and channels, not a
  dependency. CI built it in 188 s.
- The 1.27.0 Glance widget remains the only large dependency: it costs **+795,796
  signed bytes**, 615 extra dex classes and 972 extra APK entries versus 1.26.0.
  Replacing Glance with classic `RemoteViews` is the one real simplification, worth
  roughly 0.8 MB, but it is a widget rewrite with no new user feature, so it is not
  part of 1.28.0.

### Not verified

- **No phone and no KVM.** The real quick-settings panel, its TalkBack speech, the
  POST_NOTIFICATIONS grant, the notification action after a process restart, the
  actual GitHub banner on a device, the real Shizuku version/start method and the
  signed install over 1.27.0 still need the test phone.
- No cold-start number: the Macrobenchmark still needs a phone.

## [1.27.0] — 2026-12-14

The safety-net release: every change can now be undone as a whole configuration,
a three-favorite Glance widget sits on the home screen, and dark mode follows a
schedule across all three looks.

### Added

- **Configuration snapshots and Tout restaurer.** Before each apply, `TweakEngine`
  records the whole journal as a `ConfigSnapshot` — date, tweak name, and the ids and
  names of applied tweaks. `SharedPrefsSnapshotStore` keeps the last ten, newest first.
  **Tout restaurer** at the top of the journal opens the ten, and restoring one reverts
  the current journal then reapplies the chosen set from the catalog. The restore is a
  `ModificationKind.RESTORE` row with its own inverse and is preceded by an
  **Avant Tout restaurer** snapshot. `SafetySnapshotTest` applies `show-touches`,
  `show-battery-percentage` and `clock-24-hour`, restores the empty snapshot taken
  before the first one, asserts all three original values, the empty journal, the
  `RESTORE` row and the undo snapshot.
- **Tweaks favoris, a Glance widget.** It shows three starred tweaks with **Activé** /
  **Désactivé** and a tap that applies or reverts through the same engine and journal.
  The title opens the app; a favorite that cannot run says **Ouvrir l'appli**. The
  testable `FavoritesWidgetModel` is covered by `FavoritesWidgetTest` (three rows,
  exposed state, action, and the real toggle path); the launcher rendering is not.
- **Sombre automatique.** Settings has a switch, a start time and an end time, kept in
  `Prefs`. `DarkSchedule` handles a window that crosses midnight, `Appearance.read`
  resolves it to light or dark for all three looks, and `MainActivity.onResume`
  recreates the screen when the resolved window changes. `DarkScheduleTest` checks
  23:00 → dark and 12:00 → light for 21:00–07:00, a new `Prefs` instance, and the three
  looks.
- **A safety-net card at the top of Journal**, in the three looks, with the snapshot
  count and **Tout restaurer**. French before/after renders are in
  `docs/screenshots/release127/` (the before image is the 1.26 journal).

### Changed

- Version `1.27.0`, version code 40.
- The widget uses `androidx.glance:glance-appwidget:1.1.1`; the unused Material 3 Glance
  artifact is not shipped. R8 keeps the Glance callback and receiver by name.

### Verified

- **391 JVM tests, 0 failures** (385 in 1.26.0, 6 added); `verifyPaparazziDebug` is green
  and the three new Journal renders are recorded. `ThemeContrastTest` still checks every
  text/icon pair against the real aura colours. `:app:lintDebug` is clean.
- Published signed release: **2,372,204 bytes**, **677,796 bytes** under the
  3,050,000-byte gate, versionCode **40**, versionName **1.27.0**, signed with the same
  `DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D`
  certificate as 1.22.0–1.26.0. SHA-256
  `c1c66e1ae45bcf43120f2126afa0e2fd4e7399841c00f88b8ffdac7d9f4dda84`.
- The local unsigned build measured 2,359,864 bytes and the CI-signed asset 2,372,204
  bytes; both have the same screens. The signed APK has 3,914 classes and 1,083 entries
  (the Glance runtime and its Material resources), against 3,299 and 111 in 1.26.0.

### Not verified

- **No phone and no KVM.** A real widget on a launcher (add, resize, tap, process restart),
  the real auto-dark switch at 23:00 and at noon, an activity recreation at the exact
  boundary, the restore on the device and the signed install over 1.26.0 still need the
  test phone.
- No cold-start number: the Macrobenchmark still needs a phone.

## [1.26.0] — 2026-12-14

The release that makes the APK small again, adds a real undo bar after every
change, fills the About page with build facts, and keeps the five last searches.

### Added

- **Quick undo bar.** Every successful apply, revert and reapply now ends with a bottom
  bar that names what changed and shows **Annuler** on the right. Tapping it undoes the
  exact row that was just written, not a guessed value. `QuickUndoSnackbarTest` applies
  `show-touches` for real, taps **Annuler** in the mounted bar, and asserts the device
  value is back to 0. `QuickUndoBar` is the Material 3 widget the app itself hosts.
- **About, with facts and a read-only update check.** Settings → About shows the version,
  versionCode, package id, build date, a link to the matching GitHub release notes, the
  licence, source and bug links. **Vérifier les mises à jour** reads the latest GitHub
  release markers and compares the tag with the installed version; it downloads nothing.
  A missing network becomes the clear `Outcome.NoNetwork` sentence instead of a spinner
  that never stops. `AboutInfoTest` checks the tag URL and the build facts;
  `UpdateCheckerTest` covers the offline path.
- **Five recent searches.** With an empty query, the last five searches appear as chips
  under the search field; tapping one fills the field, and **Effacer l'historique** clears
  the list. The history is persisted in `Prefs`, deduplicated, newest first, and capped at
  five. `SearchHistoryTest` and `SearchHistoryUiTest` cover storage, order, the chip and
  the clear button.

### Changed

- **APK size: 1,576,408 bytes signed, 1,473,592 bytes under the 3,050,000-byte gate.**
  The 1.25.0 signed APK was 2,985,345 bytes, so the download is 1,408,937 bytes smaller.
  The main cause was packaging, not code: AGP stored `classes.dex` uncompressed
  (2,701,488 bytes in 1.25.0). `packaging.dex.useLegacyPackaging = true` now deflates it
  to 1,305,137 bytes, a 52 % saving, with no code or UI change. The 2,352 uncompressed bytes of
  `DebugProbesKt.bin` (1,728 B) and `kotlin-tooling-metadata.json` (624 B) are excluded
  from the APK. R8 minification and `shrinkResources` were already on, `res/raw/keep.xml`
  was already in strict mode, and the resource audit found no bitmaps, no fonts and no
  density duplicates to remove: all 71 shipped resources are XML vectors or values.
- Version `1.26.0`, version code 39.
- The About package row uses a full-width description line so the long id is no longer
  split inside a 132 dp trailing column.

### Verified

- **385 JVM tests, 0 failures** (376 in 1.25.0, 9 added); `verifyPaparazziDebug` is green,
  the 12 existing journal/empty renders are unchanged, and 18 new French renders (About,
  recent searches and the undo bar × three looks × light/dark) are in
  `docs/screenshots/release126/`.
- Published signed release: **1,576,408 bytes**, **1,473,592 bytes** under the
  3,050,000-byte gate, versionCode **39**, versionName **1.26.0**, signed with the same
  `DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D`
  certificate as 1.22.0–1.25.0. SHA-256
  `304c9825a0fe9e7834b8b0b9f8219c397c887bd97175b8ac171519df84e934da`.
- The local unsigned build measured 1,584,600 bytes and the CI-signed asset 1,576,408
  bytes; both have 3,299 classes and 111 entries. The signed numbers are in
  [docs/RELEASE-METRICS.md](docs/RELEASE-METRICS.md). `:app:lintDebug` is clean.

### Not verified

- **No phone and no KVM.** Installing 1.26.0 over 1.25.0, the real snackbar duration and
  touch, TalkBack speech, a launcher long-press, the share sheet, a real `ACTION_VIEW`
  and a real process restart still need the test phone. The undo path, the About facts
  and the search history are proven in the JVM, not on a device.
- No cold-start number: the Macrobenchmark still needs a phone.

## [1.25.0] — 2026-12-13

The day-to-day layer: a history you can undo row by row, a configuration you can
share and open from a file manager, three launcher shortcuts, and empty states that
tell you what to do next.

### Added

- **Modification history, not just a revert list.** `ModificationHistory` keeps an
  append-only row for every apply, revert, reapply and history undo: tweak name, ISO
  date and time, old value, new value, and both the inverse and redo actions. The
  dedicated **Journal** screen shows newest first and has **Annuler cette modification**
  on every row with an inverse. A row carries its own inverse, so an older change can
  still be restored after a newer one. The log is a separate `SharedPreferences` file
  and survives a relaunch. `ModificationHistoryTest` applies `show-touches` (0 → 1),
  undoes the row, checks the device value is 0, reads the log through a **new store**,
  and asserts the undo row is still there with `1 → 0`.
- **Share the configuration through FileProvider.** Settings → Maintenance has
  **Partager la configuration**; it writes `originos-toolkit-<time>.json` under
  `cache/shared/`, exposes only that directory through `FileProvider`, and opens the
  Android share sheet with a `content://` URI and a read grant. No raw path reaches the
  chooser. `ConfigTransferTest` reads the URI back through the content resolver, decodes
  the JSON and checks the version, theme, app rate and three journal rows.
- **Import by `ACTION_VIEW`.** The manifest accepts a JSON/text file opened from a file
  manager; `MainActivity` reads it through the content resolver, asks for confirmation,
  restores it and shows a report with **recognised / unknown / ignored** tweaks. The
  preview is computed before the merge, so an already-present row is not mislabelled as
  ignored. `ConfigTransferTest` builds a real `ACTION_VIEW` content intent, parses it and
  asserts one recognised id, one unknown id and one duplicate as ignored.
- **Three static App Shortcuts.** Long-press the launcher icon for **Rechercher un tweak**
  (opens Tweaks with the search field focused), **Mes favoris** (opens Tweaks filtered to
  favourites) and **Journal** (opens the new screen). Each shortcut uses a private
  `originostoolkit://shortcut/...` URI because static shortcut intents cannot carry
  extras. `AppShortcutsTest` parses the shipped `res/xml/shortcuts.xml`, checks all three
  targets, and reads the manifest to prove the metadata, FileProvider and VIEW filter are
  present.
- **Useful empty states.** A search with no match and a filter with no match now render a
  real panel: what happened, a body sentence, and **Effacer la recherche** or
  **Réinitialiser les filtres**. An empty catalog offers **Recharger le catalogue**. The
  actions are tested in French at 400 dp by `EmptyStateUiTest`; the old all-text hint is
  gone.

### Changed

- Version `1.25.0`, version code 38.
- `AppRoutes` knows the `journal` page and gives it the standard back arrow.
- Backup restore now routes through `importConfig`, so a restore from the system picker
  and an import from an `ACTION_VIEW` intent show the same report.

### Verified

- **376 JVM tests, 0 failures** (364 in 1.24.0, 12 added); `verifyPaparazziDebug` and the
  full golden set are green. The 12 new French renders (journal and empty state × three
  looks × light/dark) are in `docs/screenshots/history/`.
- Published signed release: **2,985,345 bytes**, **64,655 bytes** under the
  3,050,000-byte gate, versionCode **38**, versionName **1.25.0**, signed with the same
  `DB:D2:98:E8:…:57:7D` release certificate as 1.22.0–1.24.0. SHA-256
  `1cc8e9fba467272f2dd19efa598d2e7ebe7f6d61925cd46522c213bf68aba082`.
- Lint clean after marking the file-open VIEW filter as not an App Link.

### Not verified

- **No phone and no KVM.** Real long-press shortcut behaviour on a launcher, the Android
  share sheet, a real file manager sending `ACTION_VIEW`, installing 1.25.0 over 1.24.0,
  and a real process restart still need the test phone. The JVM proves the URI, the
  parser, the report and the persisted log, not those system surfaces.
- No cold-start number: the Macrobenchmark still needs a phone.

## [1.24.0] — 2026-12-13

The app is now checked for the way it is used on a phone: TalkBack labels that name
the control, three font scales with no truncation, AA contrast over the aura, state
that survives recreation, and one deliberately improved surface per look.

### Added

- **TalkBack names, not technical ids.** The search field exposes its full description,
  the star says **Ajouter/Retirer <nom> aux favoris**, Apply/Revert/Re-apply/Commands
  include the tweak name, the details chevron names the tweak, filters expose
  `selected`, and the four quick tiles keep a button role with their visible label.
  `InteractiveLabelsTest` reads the same semantics tree TalkBack uses.
- **Three font scales.** `FontScaleProofTest` renders the real Tweaks page at 100, 130
  and 200 %; `FontScaleAccessibilityTest` lays it out at each scale and fails on an
  ellipsised last line, a clipped height, or two intersecting buttons. The page header
  is now a wrapping row, so “Retour d’urgence” is complete at every scale. The search
  hint switches to the complete short word instead of ellipsising a sentence; the
  content description keeps the full text.
- **Aura-aware contrast.** `ThemeContrastTest` now composites each real aura glow and
  checks the outline there. Four borders were below 3:1 and are fixed: OriginOS light
  `#7F8B99` → `#6B7785`, OriginOS dark `#606B79` → `#74808F`, Liquid Glass light
  `#7C8EA3` → `#66798E`, Liquid Glass dark `#5A6D80` → `#78899D`. All text and icon
  pairs are at or above 4.5:1 / 3:1; the full before/after table is in
  `docs/ACCESSIBILITY.md`.
- **State that survives recreation.** `TweaksScreen` keeps `query`, `category` and
  `filter` in `rememberSaveable`; Debloat keeps its mode/query and OriginIsland its app
  filter. `ConfigurationChangeTest` replays saved instance state and asserts the list,
  filter, category, query and starred row are still there. `InFlightApplyTest` blocks a
  write in a fake shell, asks the same `ViewModelStore` for the ViewModel a recreated
  Activity receives, and asserts it is the same instance with `busy=true`; releasing
  the write completes the apply. Favorites are read back from `Prefs` after a new
  `ViewModelStore`.
- **Liquid Glass search field.** The last flat, outlined control on the Glass page is
  now a capsule drawn with the same pane as the cards: refracted aura, prismatic rim,
  transparent input. Before/after pairs are in `docs/ACCESSIBILITY.md`.
- **Expressive filter pills.** The stock outlined buttons became tonal Material 3
  Expressive blocks: `secondaryContainer` plus a check and 2 dp lift for the selected
  choice, `surfaceContainerHigh` with no outline for the rest.

### Changed

- Version `1.24.0`, version code 37.
- The README upgrade table gains the 1.24.0 row; `verify-install.sh` now expects
  37 / 1.24.0 and uses 1.23.0 as its baseline.

### Verified

- **364 JVM tests, 0 failures** (341 in 1.23.0, 23 added); `verifyPaparazziDebug` and the
  full golden set are green.
- Local unsigned release: **2,917,497 bytes**, **3,267 dex classes**, **111 entries**,
  132,503 bytes under the 3,050,000-byte gate.
- Published signed release: **2,925,689 bytes**, SHA-256
  `94d5b9892db8fec6d2eabb26f4e52652ef99399531ecc5fa913a5b2e8db843dd`, versionCode **37**,
  versionName **1.24.0**, same certificate as 1.23.0, **3,267** dex classes, **111** entries.
  Run 119 built and published it; the downloaded APK was checked again with `apksigner`,
  `aapt`, `dexdump` and `unzip`.

### Not verified

- **No phone and no KVM.** Real TalkBack speech, a hardware rotation, a system locale
  change, an in-flight Shizuku helper across recreation, and installing 1.24.0 over
  1.23.0 still need the test phone. `./scripts/verify-install.sh --apk
  ~/Downloads/originos-toolkit-1.24.0-release.apk` is the install check.
- **No cold-start number.** The benchmark needs a phone and was not run.

## [1.23.0] — 2026-12-13

The behavior that needed a phone is now proven in the JVM, the phone install has one
command, the release has a size budget and real metrics, and the Liquid Glass quick panel
matches the cards around it.

### Added

- **Undo as a unit, not as a screen.** The inverse write moved out of the ViewModel into
  `core/TweakUndo.kt`, so `RestoreThreeTweaksTest` exercises the real catalog on
  `show-touches`, `show-battery-percentage` and `clock-24-hour`: each old value comes back,
  the French message names `key=old`, and the fake journal is empty after the three
  undos. The message path is also mounted as Compose: `SnackbarUndoTest` renders the real
  `MessageSnackbarEffect` and `SnackbarHost` and waits for the restored value to appear.
- **Favorites, filters and empty states are covered by named tests.**
  `FavoritesPersistenceTest` reads the starred ids through a new `Prefs` on the same file;
  `TweaksFilterTest` checks **Sans Shizuku**, **Favoris** and **Déjà appliqués** plus search
  composition; `TweaksFilterUiTest` clicks each filter in French at 400 dp and asserts its
  own empty sentence. `ResultDialogUndoTest` still pins the undo button to a working
  callback. The mapping is in `docs/PROVEN-WITHOUT-A-PHONE.md`, including what a JVM cannot
  prove.
- **One-command install check.** `scripts/verify-install.sh` installs the previous release
  with `adb install -r -d`, reads `versionCode` and `versionName` from `dumpsys package`,
  installs the new release over it with `adb install -r`, then fails unless the package is
  still present with code 36 and name 1.23.0. `docs/VERIFY-INSTALL.md` has the exact command
  and the failure table.
- **A real APK budget.** `:app:verifyReleaseApkSize` fails above **3,050,000 bytes**; CI runs
  it after the signed release build. `scripts/release-metrics.sh` prints APK bytes, SHA-256,
  dex class count and entry count, and CI adds its own release build seconds. The real
  numbers and the cold-start limit are in `docs/RELEASE-METRICS.md`.
- **Liquid Glass quick panel.** The four dashboard tiles used flat fills while every card
  around them used the drawn pane. They now use the same `glassPanel` shape: translucent
  cool-to-warm fill, prismatic rim and a soft outer shadow. Only Liquid Glass changes;
  OriginOS and Expressive snapshots are byte-identical. `LookProofTest` renders the same
  four tiles before and after at 400 × 460 dp; the pairs are in `docs/LAYOUT-CHECKS.md`.

### Changed

- Version `1.23.0`, version code 36.
- README links the proof map, the install script and the metrics page; the upgrade table
  gains the 1.23.0 row.

### Verified

- **341 JVM tests, 0 failure**; `lintDebug`, `assembleRelease` and
  `:app:verifyReleaseApkSize` are green.
- Local unsigned release: **2,932,949 bytes**, **3,277 dex classes**, **111 entries**, and
  **168 s** for a clean, no-build-cache build. The gate passes with 117,051 bytes to spare.
- Published signed release: **2,941,141 bytes**, SHA-256
  `5c7eeaade9fe9a6f15409f3ee09143c8835740ef8ae531ae4156f4941759a278`, versionCode **36**,
  versionName **1.23.0**, same certificate as 1.22.0, **3,277** dex classes. The CI release
  step took 16 s with a warm Gradle cache (124 s on the first run).
- `ThemeAuditPreviewTest`: only the two Liquid Glass dashboard goldens changed after the
  tile update. `LookProofTest` produced the before/after pairs from the same state.

### Not verified

- **No phone and no KVM in the build VM.** Installing 1.23.0 over 1.22.0 or 1.21.0,
  Shizuku, touch targets, snackbar animation and a real process restart were not performed.
  `scripts/verify-install.sh` is ready for the test phone; no result is claimed here.
- **The cold-start Macrobenchmark was not executed.** It compiles, but no startup time is
  measured or announced. Size, class count and build seconds are the only new measurements.

## [1.22.0] — 2026-12-13

A reversible tweak can now be undone from its own result, the list is searchable and
filterable, favorites survive a restart, and the release APK is smaller.

### Added

- **Annuler on a successful apply.** `ResultDialog` offers **Annuler** only when the tweak
  is reversible and still has a journal entry. The button restores the exact inverse the
  journal recorded, then a snackbar names the values that went back — including keys that
  did not exist before. `RestoreThreeTweaksTest` proves it on `show-touches`,
  `show-battery-percentage` and `clock-24-hour`; `ResultDialogUndoTest` proves the action is
  present only when it can work.
- **Search and three filters.** The existing accent-folding search still matches names and
  descriptions; one row adds **Sans Shizuku**, **Favoris** and **Déjà appliqués**. Each
  filter has a unit test, a Robolectric Compose test, and its own empty sentence instead of
  showing the whole catalog.
- **Persistent favorites.** The star in each card writes the id to `Prefs`, favorites are
  restored at launch and sorted above the rest without breaking catalog order inside each
  group. `FavoritesPersistenceTest` reads the value back through a new `Prefs` instance.
- **A real cold-start benchmark, not a fake one.** `:benchmark` is a separate
  macrobenchmark APK using `StartupTimingMetric` with `StartupMode.COLD`, targeting a
  release-like `benchmark` variant. It force-stops the app between the ten iterations.
- **Smaller release APK.** Same local release configuration: **2,964,381 → 2,932,945
  octets** (−31,436). Resource shrinking is now strict (`res/raw/keep.xml`), and the APK no
  longer carries the catalog README (2,583 bytes), Kotlin metadata used only by
  kotlin-reflect (29,886 bytes uncompressed) or the x86/x86_64 copies of
  `libandroidx.graphics.path.so` (20,044 bytes uncompressed). The 32-bit and 64-bit ARM
  copies stay.

### Changed

- Version `1.22.0`, version code 35.
- The README documents the filter row, the undo message and the `:benchmark` command.

### Verified

- **338 JVM tests, 0 failure**; `lintDebug` and `assembleRelease` are green.
- `:benchmark:assembleBenchmark` builds the benchmark APK.
- The regenerated Paparazzi renders show the filter pills at 320 dp / 2× font; the updated
  proofs are in `docs/screenshots/`.

### Not verified

- **The cold-start benchmark was not executed**: no phone and no KVM in the build VM. The
  test exists and compiles, but this release claims no startup time.
- Undo, filters and favorites were not touched on a phone, and installing 1.22.0 over
  1.21.0 was not performed. Export a backup in Settings → About before updating.

## [1.21.0] — 2026-12-13

Shizuku failures now have a way forward, the applied selection travels as a JSON file,
and three settings-only tweaks join the catalog.

### Added

- **Three Shizuku recovery states on screen.** A stopped Shizuku, a connection lost while a
  command runs, and a refused command each get a plain explanation plus **Réessayer** and
  **Ouvrir les réglages Shizuku**. The empty state now offers Retry on every dependent
  screen. A lost command is retried from its own panel, after a bounded reconnect attempt;
  a refused one asks for the permission again. No path blocks the main thread or throws.
- **Recovery tests for all three cases.** `ShizukuRecoveryTest` mounts the real console in
  Robolectric, checks the localized title and body, and verifies that Retry calls the
  view-model action for that state. The detector is also tested with the real runner text.
- **Selection export and import.** The current journal is written as a small JSON file with
  `kind: "selection"` and tweak ids only. Importing it applies the same set on a different
  state, and a post-apply report separates **applied**, **ignored** and **refused** with the
  real engine error for a refusal. The pre-flight dialog still shows what is blocked here.
- **A real-file round-trip test.** `SelectionTransferTest` writes and reads the file, applies
  the selection on a second state with opposite values, and asserts the journal ids and
  the resulting settings are identical. Another test checks the three report buckets.
- **Three new low-risk tweaks, all without Shizuku:** show taps and swipes
  (`show_touches`), show the battery percentage (`status_bar_show_battery_percent`) and use
  a 24-hour clock (`time_12_24`). Each has a Help section, an automatic journal inverse,
  and a catalog test that keeps it settings-only, reversible and honestly unverified.
- Catalog now has 42 tweaks; 11 of them need no Shizuku.

### Changed

- Version `1.21.0`, version code 34.
- The generic release notes and README now say 11 of 42 Shizuku-free tweaks, and the
  update table includes 1.21.0.

### Verified

- 324 JVM tests, 0 failure; `lintDebug` (0 errors) and the release build are green.
- **Not verified on a device:** TalkBack speech, the Android 200 % font setting, a real
  process kill, Shizuku's actual binder and permission dialog, and installing 1.21.0 over
  1.20.0. The upgrade keeps the package and signing key and raises the version code, but
  data retention across the install is an Android behaviour, not something this build can
  prove without a phone. Export a backup before updating.

## [1.20.0] — 2026-12-13

The console tells you what happened, Help answers for every tweak, and the look you
picked is still there after the app restarts.

### Changed

- **The look is a saved choice with a test behind it.** The picker writes the choice to
  `SharedPreferences`, and `MainActivity` resolves it through `Appearance.read` on every
  launch and recreation. A new Robolectric test uses a real preferences file and a real
  activity recreation: the saved look is read back after a recreation and after the
  previous activity is destroyed. The three choices are one `selectableGroup` of radio
  buttons, so TalkBack says which one is selected.
- **Console rows are complete.** Every run shows its command, exit code, duration and
  time; stdout and stderr are shown as separate blocks, and a failure always shows the
  real error text instead of an empty box. A blank failure falls back to the exit code.
- **The console history survives a restart.** The last 40 runs are stored as JSON and
  restored on launch; tapping a stored command puts it back in the field. Clear removes
  both the screen and the stored history.
- **Help is now a reference for every tweak.** Each catalog entry answers what it changes,
  its risk and how to return: the localized warning and recovery for guarded tweaks, the
  exact revert commands when the catalog names them, or the undo-journal route. The page
  has a search field, and the list is built from the running catalog, so a new tweak
  cannot ship without a section.
- **Each tweak has a link to its help section.** `help?tweak=<id>` opens the page at that
  entry and marks it. Back still returns to the screen that opened Help.

### Added

- **Accessibility tests for the three surfaces.** Robolectric mounts the real console,
  Help page and look selector and queries Compose's merged semantics tree: the console
  reads input → run → history and names every run with its code and duration; the help
  entry reads title → what → risk → return and uses the localized warning; the look
  selector is one radio group with three named, selected/unselected choices.
- **Renders of the new screens at 320 dp / 2× font, in French:**
  `docs/screenshots/console/console-proof-fr-320-2x.png`,
  `docs/screenshots/help/help-tweak-fr-320-2x.png` and
  `docs/screenshots/themes/look-selector-fr-320-2x.png`.
- `ThemeChoiceTest` stays as the id round-trip test; `ThemePersistenceTest`,
  `ConsoleLogTest`, `TweakHelpTest` and `NewScreensAccessibilityTest` cover the new rules.

### Fixed

- **A long console command wraps at its separators**, not in the middle of a token at
  200 % font; the stored command is unchanged.
- **The console field keeps a name after typing.** It has a persistent label, so TalkBack
  does not announce an unnamed edit box once the placeholder disappears.
- **A guarded tweak in Help no longer repeats the same undo sentence twice.** When the
  localized recovery already names the route, the generic sentence is omitted.

### Verified

- 314 JVM tests, `lintDebug` (0 errors) and the signed release build. The renders above
  were opened and checked one by one.
- **Not verified on a device:** real TalkBack, the Android 200 % font setting, a process
  kill and cold start, Shizuku, and installing the APK over 1.19.0. The JVM tests use a
  real preferences file and a real activity recreation, but not a real phone process.

## [1.19.0] — 2026-12-13

Every risky action asks first, every page knows the way back, and no Shizuku is a
screen with a next step instead of a dead end.

### Changed

- **Nine tweaks now ask before they write.** Density, Private DNS, wireless debugging,
  developer options and fixed performance mode each show a confirmation, and so do the
  four one-shots that cannot be undone (cache trim, kill-all, Doze, frame sample). The
  dialog names the tweak, the risk, the way back and an **Annuler** button. Nothing runs
  until the confirm button is tapped. A profile that contains a risky tweak now shows the
  same warning before it runs from Home.
- **The danger text follows the interface language.** The catalogue keeps the English
  notice for the CLI and docs; the app resolves French and Chinese sentences for every
  guarded tweak. The 2x French renders are in `docs/screenshots/safety/`.

### Added

- **An explicit Shizuku empty state on every dependent screen:** Home, Tweaks, Refresh,
  Debloat, Profiles, Settings, Console and Emergency rollback. It names the state (stopped
  or not authorised), the three setup steps, and has **Ouvrir Shizuku** and **Voir les
  étapes**. The open button falls back to the Play Store page and then the setup guide, so
  it always has a next step. The rest of each screen stays usable.
- **A tested back policy** (`AppRoutes`) for all eleven routes, with six JVM tests covering
  the five tabs, Settings, Profiles, Help, Console and the two maintenance pages. Settings
  now returns to the tab it was opened from instead of always Home, and its arrow closes
  the current pane before it leaves Settings. The chosen pane survives the activity
  recreation that a look change performs.
- **Accessibility renders** for the new empty state in all three looks, Profiles at 320 dp /
  2x, both danger dialogs, and French danger/Shizuku screens (`AccessibilityPreviewTest`,
  `FrenchSafetyPreviewTest`).

### Fixed

- **Inline help links no longer lose their first letter at 2x.** `InlineLink` lays the
  sentence out in a full-width 48 dp target instead of a centred `TextButton`; this also
  fixes "How to grant settings access" on Refresh.
- **Long badges wrap to a second line** instead of ellipsising, and key/value values get
  four lines at 200 % font.
- **TalkBack reads one label per bottom tab.** The icon no longer repeats the visible label
  as a second content description; labels stay available when the icons are shown alone at
  large font. Section captions and page titles are headings, and row links expose a button
  role.
- The Help back button says **Retour**, not "Back to Settings": the page can be opened from
  more than Settings.

### Verified

- 290 unit tests, `lintDebug` and the signed release build. TalkBack itself and a real
  200 % font setting were **not** run: no phone or emulator is available here. The
  320 dp / 2x renders and the semantics changes are the checks that could run.

## [1.18.0] — 2026-12-13

The failure paths get a screen, a file, and a way out.

### Added

- **A danger confirmation before a risky tweak.** Density, Private DNS, wireless
  debugging and fixed performance mode now carry a warning and a recovery route in the
  catalog. Apply opens a dialog that names what can happen and how to go back; the import
  report repeats the warning for a profile that contains one.
- **Emergency rollback** is its own page: it lists `wm density reset` / `wm size reset`, then
  every applied tweak newest first with its undo commands. The button only appears after
  that list. Reachable from Home's journal and from Settings → Maintenance.
- **Diagnostic file export.** Settings writes the same report as a `.txt`, next to the
  existing copy action. The report now has a **Recent failures** section fed by a small,
  capped log of failed commands.
- **Restart-required notes.** A tweak can be marked `requiresReboot` in the catalog; the
  card, the result dialog and the profile result say the value is stored, not active, until
  the next boot. `max-cached-processes` is the first entry.
- `docs/PERFORMANCE.md`: the 150-row render benchmark and its numbers.

### Changed

- **Tweaks list:** the filtered list is memoised, the lazy rows share one content type, and
  hidden details are composed only after a tap. The 150-row worst-case render fell from
  **3,147 ms to 2,535 ms** in Paparazzi; a 150-item 1200 dp viewport renders in **630 ms**.
  No device is available, so this is a JVM software render, not a phone frame time.

### Verified

- 269 unit tests, `lintDebug` and a signed release build. The diagnostic test writes a real
  file, reads it back, and checks the version, phone, failure and applied tweaks.
- The emulator is still unavailable; no tap-through on a phone is claimed.

## [1.17.0] — 2026-12-13

The three looks become three designs, and the daily tools become honest about what
they can do.

### Changed

- **OriginOS, Liquid Glass and Material 3 Expressive are now different surfaces, not three
  palettes.** Each look has its own panel elevation (0 dp flat, 4 dp glass, 6 dp tonal), its
  own corner geometry (the glass pane has one tighter corner), and its own type weight. The
  choice is still written to `Prefs` and survives a restart.
- **Tweak search filters names, summaries, details and ids, without accents.** `TweakSearch`
  normalises NFD and strips combining marks, so `frequence` finds `Fréquence`. An empty
  result says what was searched and offers _Clear the search_.
- **The Dashboard offers Undo for the last change**, above Profiles, with the same journal
  that the list already used. When the route that recorded it is no longer available the
  button is disabled and says so; a tweak that never read a previous state carries a visible
  _No undo_ note, and the engine refuses the revert instead of pretending.

### Added

- **Profile files as JSON.** Export writes `originos-<profile>.json` with every tweak id and
  the blocked ones listed; import reads the file, resolves it against this catalog and shows
  what will apply and what will be ignored, with the reason, before enabling Apply.
- `TweakSearchTest`, `ProfileFileTest` (a real file written, read back, decoded and resolved),
  undo tests in `TweakEngineTest`, and `ProfileFilesPreviewTest` renders.
- Screenshots: six look renders at 320 dp and 2x font in `docs/screenshots/themes/`, the
  search result and empty state in `docs/screenshots/search/`, the profile list and import
  report in `docs/screenshots/profiles/`, and the last-change row in
  `docs/screenshots/undo/`.

### Verified

- 259 unit tests, `lintDebug`, and the release build are green. The emulator is still not
  available in this environment, so no tap-through on a device is claimed.

## [1.16.1] — 2026-12-13

A patch for the large-font pass over the access screens, plus a guide that a person can
follow on a real phone.

### Fixed

- **The console's Shizuku line no longer collapses at 2x.** The badge and the
  "How to enable Shizuku" link were side by side; the button had no weight and its label was
  squeezed into a one-character column that ran over the header. They are now stacked.
- **Long tweak names and descriptions hyphenate** instead of splitting a word such as
  "background-network" mid-syllable at a 320 dp width and 2x font.
- The steps on the help page have a small gap, so they no longer read as one paragraph.

### Added

- Eight Paparazzi renders of the four access screens at 320 dp, 2x font, light and dark:
  `docs/screenshots/access/large-font/`.
- `docs/VERIFIER.md`: eight steps a person can follow on a phone, each with the expected
  result. The README links to it.
- README proof that 1.16.1 installs over 1.15.0 and 1.16.0: version codes 27 → 28 → 29 and
  one signing certificate across all three APKs.

## [1.16.0] — 2026-12-13

The app now says what the phone allows before it asks for it.

### Added

- **A capability header at the top of Settings.** It reads Shizuku's state, root presence,
  the Android release and SDK, and the manufacturer and model on start, then shows each one
  in plain words. Root is reported, never used.
- **Badges on every `TweakCard`:** `REQUIRES SHIZUKU`, `NO SHIZUKU NEEDED` or `UNAVAILABLE`.
  A card that cannot run shows the reason and a link to Help next to the badge; its action
  and its Reapply button are disabled.
- **An in-app Help page** (`help`) from Settings and from every disabled card. It lists what
  works without Shizuku, the steps to enable it, the settings grant, what still needs the
  shell, and what root would change.
- Tests for the state layer and the no-access walkthrough: `RootCheckTest`,
  `NoShizukuStateTest`, and `NoShizukuWalkthroughTest`, which plans every catalog tweak,
  checks every status and applies every tweak that needs access against a refusing shell.
- Four renders in `docs/screenshots/access/`: the Settings header, disabled tweak cards,
  the Debloat banner and the Help page, all with Shizuku off.

### Fixed

- **Debloat no longer accepts taps that cannot work.** Package rows and bundle buttons need
  the shell user, not just the settings grant. The page shows the `REQUIRES SHIZUKU` badge
  and the Help link instead of looking editable.
- **A profile no longer looks applied when steps failed.** `applyIds` keeps every result,
  counts the failures and shows `vm_profile_failed`; the Apply button is disabled when a
  profile needs access the phone does not have.
- **Failures say why.** A shell preview or console command that fails without Shizuku gets a
  message that names Shizuku, and the console shows the badge and Help link above the field.
- **The dashboard's "grant Shizuku" suggestion** opens Help when Shizuku is not running,
  instead of calling a permission request that would do nothing. Its timings button is
  disabled without the shell.
- **Refresh controls** are disabled without write access: the frame-lock pills and the
  watcher switch, with the existing explanation and a Help link.

## [1.15.0] — 2026-12-13

The release APK is now signed and installable, and Settings can check for a newer release.

### Added

- **A signed release APK.** CI signs `assembleRelease` with a project RSA-4096 key held in
  four GitHub Actions secrets. A missing secret stops the workflow before the build and names
  it; `apksigner verify` runs before the artifact is uploaded and again before the release is
  created. The asset is `originos-toolkit-<version>-release.apk`, not `-unsigned-release.apk`.
- **Check for updates** in Settings → About. It reads the latest GitHub release tag, compares
  it with the installed version, and offers to open the release page. It runs only on tap and
  reports "no network" as a sentence.
- `INTERNET`, for that one call. No analytics, no account, no background request.

### Changed

- README documents the four signing secrets and how to sign a release locally.
- The permission table, FAQ, security policy and data-source page now say what the one
  network call does instead of claiming the app has no network permission.

## [1.14.0] — 2026-12-12

A new launcher mark, a themed-icon layer that follows the wallpaper, and a dark splash
screen that hands off to the first frame without a white flash.

### Changed

- **The launcher icon is a bolder gauge.** The closed ring, the three 2.6-unit scale ticks
  and the outlined hub are gone. The mark is now an open 240° white arc, a 7.5-unit coral
  needle and one solid 8-unit hub. Nothing is thinner than 7.5 units, so the shape survives
  a 48 dp launcher and every mask without turning into a grey smear. The foreground, the
  background and the monochrome layer are all redrawn on the same geometry.
- **The in-app brand mark follows the same gauge.** The arc keeps the brand sweep because it
  sits on the app's own surface; the needle and hub are coral. The dashboard lockup and the
  widget mark update with it.
- **The notification icon is the same gauge.** It was a different ring geometry, so the
  status bar and the launcher showed two marks. It is now the open arc, needle and hub as a
  24 dp white silhouette, with no stroke thinner than 2.3 units.

### Added

- **A dark Android 12+ splash.** `windowSplashScreenBackground` is the app's near-black,
  the icon is the launcher foreground on a cobalt plate, and the launch window uses the
  same colour in both modes. `windowDisablePreview` is removed so the system can draw the
  splash; the window is opaque, so the old ghosting reason no longer applies.
- **Proof renders** for the icon in a circle, a rounded square and a squircle, at 108 and
  48 dp; the monochrome layer under two wallpaper tints; the notification icon next to the
  launcher; and the splash composition. `BrandPreviewTest` and `SplashPreviewTest` keep
  them as goldens.

## [1.13.0] — 2026-12-12

A light/dark audit of every screen, a readability floor for small type, and proof that the
look selector survives a restart.

### Fixed

- **Discover entry titles were cut at a large font.** The access badge sat in the same row
  as the name and was measured first, so at 2× font "Android Platform Tools" became
  "Android Platfor…". The badge now drops under the name at `fontScale >= 1.15` or below
  360 dp. The repository path gets two lines instead of one.
- **The Island page had no page padding.** Its section captions started at 8 dp and the
  panels touched the left and right screen edges, alone among the tabs. It now uses the
  same 16 dp page inset as the other screens.
- **Search hints wrapped inside a single-line field.** At 2× font the placeholder became a
  three-line paragraph inside a one-line `OutlinedTextField`. It is now one ellipsised line
  on every screen that uses `SearchField`.
- **"Works without Shizuku" was black on the dark page.** The label is on the page, not on
  a panel, so it inherited Compose's default content colour (black). It was unreadable in
  dark mode and fine in light, which is why the earlier light-only renders missed it. The
  row now names `onSurface` instead of relying on the default.

### Changed

- **Small type is no longer below the Material 3 scale.** `labelSmall` was 10 sp,
  `labelMedium` 11 sp and `titleSmall` 13 sp. They now use 11, 12 and 14 sp, so badges,
  quick-panel labels, repo names and app chips keep the platform minimum on a 320 dp
  phone. Line heights follow the same ramp.

### Added

- **Dark and per-look renders.** `ThemeAuditPreviewTest` renders the dashboard in all three
  looks and both modes, plus every other screen in dark mode at 320 dp / 2× font. Dark
  text and the glass and expressive panels are now checked by a golden, not by eye only.
- **`ThemeChoiceTest`.** The three looks, their ids and the light/dark/system modes are
  tested as a round trip, including the fallback for an unknown stored value. The write to
  `SharedPreferences` and the read in `MainActivity.onCreate` are not exercised by a JVM
  test: layoutlib's preference editor is a stub. A real restart is on the device checklist.
- **`docs/screenshots/audit-before/` and `audit-after/`** hold the paired evidence for this
  audit; `docs/LAYOUT-CHECKS.md` lists the findings and the fixes.

## [1.12.0] — 2026-12-12

A layout pass for large fonts and narrow screens, a one-tap look selector, a new gauge
icon, and a checked source for the package data.

### Fixed

- **Stacked text in grouped rows, at the root.** `GroupRow` measured its trailing control
  before the weighted text column. At a large font a value, badge or button could take the
  whole width and leave the title at 0 dp, so the title, description and next row shared
  coordinates. At `fontScale >= 1.15` or below 360 dp the trailing control now sits on its
  own line under the text; above that width it is capped at 132 dp. Rows align at the top
  and use paragraph line-breaking with automatic hyphenation.
- Section cards no longer run `animateContentSize`. During the 220 ms animation a card kept
  its old height while its content grew, which is the same collision seen as text drawn
  over a card edge. Every card is measured at its real content height now.
- Removed the staggered `AppearIn` entrance from the Discover list. It is no longer needed,
  and a list entry can never be invisible on its first frame.
- The quick panel becomes a 2×2 grid below 340 dp or at 1.15× font. The bottom navigation
  hides its labels at 1.3× font and the OriginOS title drops to `titleLarge` there, so the
  bar and the title stop competing for the same width.
- Choice pills now wrap instead of scrolling: at 2× font the last refresh option (144 Hz)
  was half outside the card. Filter and template rows in Discover and the Island screen wrap
  for the same reason.
- Console preset commands break at `.`, `_`, `/` and `-` with zero-width spaces. At 2× font
  `peak_refresh_rate` was wider than the card and both ends were clipped; the command that
  runs is unchanged. The console field and Run button are stacked, and its placeholder is
  one ellipsised line instead of a four-line block.
- Brand lockup, the Frequency dialog, the section captions and the entry cards all follow
  the same rule: a control that cannot fit moves below the text, and a text block is never
  given a fixed height.

### Added

- **A look selector at the top of Settings.** OriginOS, Liquid Glass and Material 3
  Expressive are one tap away, not one pane deeper. The choice is written to `Prefs` and
  applied to the whole activity immediately; it survives a restart. Appearance still has
  the larger preview rows and the light/dark/system choice.
- **A new launcher icon: a gauge.** A closed white dial, three coral scale ticks and a
  coral needle on a cobalt field. The adaptive foreground, background and monochrome
  layers are all new, so themed icons and the round mask work from the same geometry. The
  in-app brand mark uses the same gauge with the brand sweep, because a white ring would
  disappear on the app's light surface.
- **`docs/DATA-SOURCES.md`** records the online sources, their revisions and their licences:
  package IDs were checked against UAD-ng, and the no-root index against awesome-shizuku.
  No upstream prose is copied into the APK, and the app still has no network permission.
- **`scripts/check_online_data.py`** prints every bundled `pm_disable` package and whether
  UAD-ng knows it. It is read-only and is run before a release that changes package data.
- **Paparazzi layout proofs** for Dashboard, Refresh, Console, Settings, Tweaks, Debloat,
  Discover, the Island, the long-text rows, the quick panel and the icon at 320 dp / 2×
  font. Goldens live in `app/src/test/snapshots/images` and are checked by
  `testDebugUnitTest`; `docs/LAYOUT-CHECKS.md` shows the rendered screens.

### Changed

- The README points at the layout and data-source pages, and the icon description now
  matches the gauge rather than the old brush-like mark.

## [1.11.0] — 2026-12-11

Three complete looks — and a contrast budget that is measured, not eyeballed.

### Added

- **Liquid Glass, rebuilt as a pane instead of a grey card.** The fill is translucent
  (76% light, 84% dark), the aura behind it is resampled through a 1.35× lens, a second
  wider pass is the soft out-of-focus bloom, the rim is a brand-sweep hairline with a
  top highlight, and a specular band drifts across the surface. A light/dark legibility
  wash and a faint inner shadow keep captions readable over a saturated glow.
- **An OriginOS quick panel on Home:** four tiles (Tweaks, Refresh, Debloat, Island) on
  the G2 plate in OriginOS, tonal pebbles in Expressive and wafers in Glass. The labels
  are short on purpose so four columns fit a 320 dp screen without a second line.
- **A floating glass dock** for the five daily tabs in Liquid Glass; the other looks keep
  the painted bar, so the glass effect is not spent on a surface that has nothing behind it.
- **A miniature panel preview** next to each look in Settings, cut with that look's own
  corner and palette, instead of three colour dots that said nothing about the surface.
- **Press feedback that can be felt:** rows, entries and quick tiles scale by 1.5% on a
  stiff spring, and every one keeps the system ripple for mouse and keyboard input.
- `ThemeContrastTest`: three JVM tests that pin WCAG AA for every text role on every
  surface, the composited glass fill over each brand hue plus pure white and black, and
  every semantic badge colour in both modes.

### Changed

- One `PanelCard` now draws the section plates, the hero and the Tweak/Awesome entries,
  so all three looks reach every screen instead of only the dashboard. The glass pane is
  drawn outside the card's clip, so its lit rim keeps its full width.
- Badge and state colours are semantic (`riskColor`, `stateColor`, `accessColor`) and are
  tuned per mode; the old mid-greens and greys measured 2.0–3.6:1 and are gone.
- The primary accent is darker (OriginOS `#0F5ED9`, Glass `#075FBF`) so it still passes
  4.5:1 as text on its own 14% badge tint, not only as a button fill with white on it.
- Outlines are 3:1 against their surface, including the dark OriginOS and Glass schemes.
- Tweak badges wrap on a `FlowRow`; animation and debloat button rows wrap; dialogs and
  the preview scroll instead of pushing their buttons off a short screen; key/value rows
  ellipsize their value instead of squeezing the label.
- The Glass widget tile is frosted (about 90% at the top, fading to 82%) with a brighter
  hairline. `RemoteViews` cannot blur the wallpaper, so the text gets a reliable backdrop
  rather than a see-through rectangle that fails on a busy home screen.
- French refresh tab is now "Fréquence": "Rafraîchissement" was ellipsized in five tabs
  at 320 dp, and the page itself still says what the rate is.
- Look descriptions in Settings now say what each style actually changes, in English,
  French and Chinese.

### Fixed

- A suggestion's action and dismiss buttons could overlap its description on a narrow
  screen; the action is now a separate row below the text.
- Settings still painted two "on/ready" badges with the old green; they follow the
  scheme now.
- Settings' old `swatches()` colour dots are replaced by the panel preview.

## [1.10.0] — 2026-12-11

One button that says what this phone is, what it can do, and what you changed — with
nothing personal in it.

### Added

- **A diagnostic report, copied in one tap.** Settings → Maintenance → Diagnostics builds
  one plain-text report and puts it on the clipboard, ready to paste into a GitHub issue.
  It has the model and the Android version, the app version and build, the OriginOS
  version when it is readable, every access grant (Shizuku, *modify system settings*,
  usage access, overlay, notification access), the shell mode and helper state, the
  current settings, the per-app rates and the revert journal with its inverse commands.
- The report is written to be read when nothing is wrong, not only when something is:
  every fact carries a value (`granted`, `not running`, `none`, `not pinned`), an empty
  journal says so in words, and no section is a blank heading.
- **Built to leave the phone.** It carries no account, serial number, Android ID, IP
  address, notification content or build fingerprint, and journal notes — free text that
  a restored file could carry — are left out. Every value is flattened onto one line and
  capped, so a crafted tweak name cannot forge a section. App package names stay where
  they are the setting being reported (the per-app rates and the journaled steps); they
  are app identifiers, not account or device identifiers, and the row says to review the
  report before pasting it.
- 11 JVM tests pin the shape and the redaction rules: healthy report, missing grants,
  empty journal and empty rates, OriginOS read without a guess, note suppression,
  fingerprint suppression, newline flattening, and the 25-row and 4-step caps.

### Changed

- `SpecialAccess` now reports notification access, read through the same
  colon-separated-list parser the Island tab and the notifications tile use.

## [1.9.0] — 2026-12-11

Your choices now survive a wipe, and a file from an older build cannot break them.

### Added

- **Backup and restore**, in Settings → Maintenance. Export writes the interface
  choices, the per-app refresh rates and the revert journal to one JSON file
  through the system save dialog; Restore reads it back after a data wipe or a
  reinstall. No new permission: the picker owns the file, and nothing is
  uploaded.
- The file is versioned (`format` + `version`). The reader accepts a file with no
  version at all, ignores unknown keys and wrong-typed values, skips a broken
  journal row instead of the whole file, and refuses a file from a newer build
  whole rather than half-applying it.
- A restore never deletes. Settings named in the file replace the current value,
  app rates are merged over the existing map, and journal rows are appended only
  when the same tweak and timestamp are not already there.
- The per-app watcher switch comes back as an intention, then reconciled: the
  service starts when usage access and a writer are available, and the switch is
  cleared when they are not — the same honesty 1.8.8 gave it.
- 13 JVM tests pin the format: round trip, version 0, foreign file, newer
  version, broken JSON, unknown keys, bad journal rows, out-of-range rates, and
  the rule that an absent section stays absent.

### Changed

- `Prefs` gained a bulk setter for the island templates and a per-app rate merge,
  so a restore writes each section once instead of once per app.

## [1.8.8] — 2026-12-11

The watcher now tells the truth, and gives the panel back when nobody is looking.

### Fixed

- **The per-app switch could say "on" over a watcher that was not running.** A
  foreground service does not survive a reboot or a force-stop, but the
  preference did, so the switch reported what the user had asked for as if it
  were the current state. Opening the app now starts the watcher again when it
  is wanted and usage access is still granted; if that grant was revoked, the
  switch is cleared instead. Nothing starts at boot: this happens because the
  user opened the app.
- **The watcher no longer polls with the screen off.** Nothing is drawn then, so
  a pinned rate bought nothing while the loop still queried the usage log every
  2.5 s. Screen off now restores the values captured when the watcher started,
  and screen on recaptures them and pins the app in front before the first
  frame. A rate chosen for a game is therefore not left on the lock screen.
- A service destroyed by Android no longer clears the user's choice: the
  preference is cleared by the switch, not by a process ending.

### Changed

- Tapping either foreground-service notification opens the app instead of doing
  nothing.
- The watcher's remaining English sentences moved into the three string
  catalogs, so its notification follows the interface language like the rest of
  the app.
- The Refresh tab reports a missing write grant before it reports "Running": a
  watcher that cannot write is not doing its job.

### Added

- `WatcherPolicy`, the poll decision as a pure function — idle, restore, or
  apply. Nine JVM tests pin the rules: screen off, own app, an app with no rate,
  a changed rate, and an unchanged one.

## [1.8.7] — 2026-12-11

The notifications tile now shows the message, not only who sent it.

### Added

- The tile prints the notification **body** under its title, and **how long ago**
  it arrived ("now", "3 min. ago") next to the source app. A title alone says
  who wrote; the body is what "what did I miss?" actually asks.
- The **do-not-disturb chip follows** changes made from Quick Settings. The
  notification listener reports interruption-filter changes, so the two controls
  cannot disagree.

### Changed

- The count badge stops at **99+**, so a busy day cannot widen the header past
  the tile on a narrow 4×2 cell.
- Tighter spacing keeps the extra body line inside the tile; the switches stay
  at the bottom and are never the part that gets clipped.

### Fixed

- An empty tile no longer leaves a blank app line above "No new notifications".

## [1.8.6] — 2026-12-10

The tile the home screen was missing: what just arrived, and the four switches
you reach for most.

### Added

- **A 4×2 *Notifications & toggles* tile.** It shows the live notification count
  and the newest notification (app name and title), and four one-tap switches:
  **torch**, **do not disturb**, **Wi-Fi** and the **notification shade**. Every
  label is left-aligned with a text inset, so the row reads as a panel rather
  than four centred words.
- The notification line is fed by the existing notification listener: the same
  grant that casts apps to the island now also keeps a small in-memory digest
  for the tile. Without the grant the tile says so and its tap opens the system
  screen — it never shows an empty list as if there were no notifications.
- Tapping the newest notification opens its source app; if that app has no
  launcher entry, it opens the shade instead of doing nothing.
- **Wi-Fi toggles itself through Shizuku** (*svc wifi enable/disable*). Without
  Shizuku the same chip opens Android's Wi-Fi panel, so one tap still gets the
  job done and the chip never claims a change that did not happen. Do not
  disturb uses the standard policy grant, and the torch needs no permission.
- **A Discover section for island projects.** Origin Isle, Smart Island,
  Dynamic Island for Android, OmniLand and LiveBridge, each with its access
  requirement, so the island tab is no longer the only place to learn what else
  exists.

### Changed

- The notification digest is memory-only. A message can carry a one-time code,
  and a home-screen tile is not a reason to write it to disk.

## [1.8.5] — 2026-12-09

The pass that removes the last places where two texts could sit on one spot.

### Fixed

- **Doubled text in the header.** The page title cross-faded the old and the new
  label on top of each other for 180 ms. It now swaps instantly, so only one
  title is ever drawn.
- **Doubled text between tabs.** Pages no longer cross-fade. A cross-fade leaves
  two full screens at the same coordinates while it runs; pages now slide past
  each other, so the old page is out of the way before the new one arrives.
- **A tile route replayed on rotation.** Opening a tab from a home-screen
  component is now a one-shot request. Before, a rotation or a theme change sent
  the app back to that tab.
- **A crash report is shown once.** The trace was only cleared when the user
  tapped “Open the app anyway”, so backing out of the crash screen made it
  return on every launch. It is now cleared as soon as it is on screen.
- Widget chips ellipsize instead of clipping when a translation is longer than
  the tile.

### Changed

- The tweaks catalog is a lazy list. It used to compose all ~90 expandable cards
  at once; now only the rows on screen are composed, which keeps the page light.

## [1.8.4] — 2026-12-08

The second pass on the ghosted text.

### Fixed

- **Text still reading as doubled/stacked.** The opaque page layer was there, but on some
  devices the system's launch animation and the two NavHost screens mid-transition still let
  a second copy of every label show through. The window animation is now disabled, the page
  colour is also drawn by a dedicated solid modifier (not only inside the draw pass), and the
  screen transition is a plain cross-fade with no scale, so the two layers can never disagree
  on where a line sits.

## [1.8.3] — 2026-12-08

The fix for the crash the crash screen itself reported.

### Fixed

- **`IllegalArgumentException: ending radius must be > 0` on open.** `AuraBackground` built its
  radial glows from a `Size.Zero` canvas on the first frame, so each glow's radius was `0` and
  `RadialGradient` rejected it before the first pixel was drawn. The aura now derives its glows
  from the actual draw size, bails out when the canvas is still empty, and coerces every radius
  to a positive value; the same guards are applied to the glass pane's refracted glows. This is
  the exact trace captured by the 1.8.2 crash screen (Theme.kt:669).

## [1.8.2] — 2026-12-08

The release that stops the app from being a black box when it dies.

### Fixed

- **A crash on open no longer leaves nothing to report.** A fatal exception is now written to
  the app's own files directory from inside the uncaught-exception handler, and the next launch
  opens a plain crash screen — its own process, platform views, no Compose, no view model —
  with the trace, a copy button and a way to continue into the app. If the app cannot start at
  all, that screen still starts, which is exactly the case it exists for.
- **Preferences can no longer crash the startup.** Every typed read goes through a helper that
  treats a wrong-typed stored value as absent instead of throwing `ClassCastException`; that
  exception used to surface while the view model built its first state, i.e. before the first
  frame, on an upgrade that changed a preference's type.
- Notification-channel set-up at startup is now best effort, like every other optional step in
  `Application.onCreate`.

### Added

- `CrashLog`: versioned header (build, Android release, model, timestamp, thread) plus the
  stack trace, capped at 6000 characters, one file, overwritten by the next crash.

## [1.8.1] — 2026-12-08

The fix release for the ghosted interface, plus a fourth home-screen tile.

### Fixed

- **The doubled, unreadable text.** `AuraBackground` painted only translucent glows and the
  scaffolds above it are transparent, so the window had no opaque backing layer at all: the
  previous frame stayed visible through the whole app, which showed as two screens of text
  stacked on each other on the Home tab and through the launcher's open animation. The page
  colour is now painted opaquely before the glows, and every pane reads at full contrast
  again.
- **The Discover page titled itself "Island".** The header title fell back to the island label
  for any route it did not know; the fallback is Home now.

### Added

- **A 4×2 shortcuts tile.** Four chips — Tweaks, Island, Refresh, Debloat — each opening the
  app on that screen. It holds no state, so it can never show a stale number.

### Changed

- The quick-actions chips are left-aligned with a proper text inset instead of being centred
  in a pill, so the three labels read as a row of actions rather than three floating words.

## [1.8.0] — 2026-12-08

The release that makes the app speak, look through the glass instead of painting it, and
read the phone before it says anything.

### Added

- **Advice at launch.** Home opens with a *For this phone* card built from what the app just
  read: an OriginOS version the firmware hides, a display advertising a faster mode than the
  one in use, an access route that is still closed, a non-Vivo build, and up to three
  verified low-risk starting points this device can actually run. Nothing is applied from
  the card — a suggestion opens the command preview — and each entry is dismissed by id, so
  a dismissed recommendation stays dismissed.
- **A complete French and Chinese interface.** Every screen, dialog, console label, empty
  state, notification and widget string now resolves from resources (`strings_dashboard.xml`,
  `strings_settings_ui.xml`, `strings_refresh.xml`, `strings_tweaks.xml`, `strings_island.xml`,
  `strings_shell_ui.xml`), 458 keys per language, so **Settings → Language** changes the whole
  app rather than the tab names. Messages composed by the view model (verdicts, panic reset,
  access prompts, preview placeholders) moved out of Kotlin and into the same catalog.

### Changed

- **Liquid Glass is now an optical pane instead of a translucent fill.** Each card resamples
  the background's own light field through a 1.35× lens, adds a dispersive hairline of the
  brand sweep on the rim and a specular band drifting on a nine-second loop. Brushes only:
  no render effect, no offscreen buffer, no new dependency.
- The aura publishes its glows as data (`LocalAuraField`) so the background and every pane
  are computed from one geometry, and cannot disagree.
- Refresh-rate labels, the watchdog notification's fallback and every view-model sentence now
  follow the interface language instead of being formatted in English.

## [1.7.0] — 2026-12-08

Three looks, a switchable icon, an in-app console and a frame-rate lock: the
release that turns the toolkit from a set of forms into an app.

### Added

- **Three themes, chosen in Settings → Appearance.** *OriginOS* is the original G2 look;
  *Expressive* is Material 3 Expressive — chromatic tonal surfaces, much rounder corners,
  heavier type, the brand's coral and amber promoted to real secondary/tertiary roles;
  *Liquid Glass* is translucent panes with a bright rim and a cool luminous background, so
  the aura shows through every card. A theme changes the colour scheme, the shapes, the
  panel treatment and the type scale together, not just the accent colour.
- **Light / dark / system**, independent of the theme, persisted and applied at launch.
- **A launcher-icon picker.** Three adaptive icons — Gauge (default), Prism (a glass pane
  over a deep gradient) and Hairline (one thin ring on ink) — switched through
  `activity-alias` components, so it takes effect on the home screen without reinstalling.
  The target alias is enabled before the others are disabled, so there is never a window
  with no launcher entry.
- **An in-app console** (Settings → Console & developer options). Runs any command through
  the same shell the tweaks use, accepts `adb shell ` prefixes, keeps a transcript, and
  offers read-only presets (`getprop`, `settings get`, `wm size`, `pm list packages -3`,
  `dumpsys SurfaceFlinger --list`). The badge on the transcript says whether commands are
  running as uid 2000 or as the app.
- **A frame-rate lock.** Pins `peak_refresh_rate` and `min_refresh_rate` to one rate — 60 to
  cap a 120 Hz panel, 90/120/144 to stop it dipping — through the journal, so it reverts to
  whatever the phone had, including "the key did not exist". Unlike the catalog's
  force-maximum entry, this one only needs the settings grant, not Shizuku.
- **A third home-screen component.** A 4×1 *Quick actions* row: **Cap 60** (and *Uncap*),
  **Pin max** (and *Unpin*), and **Undo** the last journaled change — all through the engine,
  so each tap is as revertible as one made in the app. Its status line reads the journal back
  ("60 Hz · max · 3 undo"), because a row of buttons with no state is a guessing game.
- **Themed home-screen plates.** All three tiles now follow the look chosen in Settings:
  the OriginOS hairline plate, the Expressive tonal card, or the translucent Glass pane.
- **An advanced-tools switch** (Settings → Behaviour). Off by default, which keeps the
  Settings index short and hides the console and the developer shortcuts until they are
  asked for. It changes nothing about what the app can do.
- **Shortcuts to Android's own hidden screens**: developer options, app info, and Shizuku.

### Changed

- **Settings is an index of pages**, not one long scroll: Appearance, Access, Behaviour,
  Language, Console & developer options, Maintenance, About. System back closes the page
  rather than the app.
- The refresh screen's rate picker no longer offers "System default" twice.
- The home-screen components and the navigation bar now pick up the active theme's panel
  treatment instead of a hard-coded surface colour.

## [1.6.1] — 2026-12-08

A new mark, the animation scales the catalog could not reach, and the last of
the silent failures.

### Added

- **A real launcher icon.** The old mark was a ring with a gear, a wrench and a sphere
  stacked on it — five elements at three scales, illegible at the 48dp a launcher actually
  draws, and a gear-and-wrench is the stock "developer tool" cliché: it said nothing about
  a refresh rate. The icon is now a gauge: a thick ring in the brand's sweep, opened at the
  top right, with a needle through the opening, on a deep ink plate lit by the same warm and
  cool glows as the app's own background. The themed-icon layer, the notification icon and
  the in-app mark all use the same geometry, so the app looks like one thing on the home
  screen, in the status bar and inside itself.
- **An animation-speed picker.** The catalog only ever had two fixed values (0.5× and off),
  because that is all a catalog entry can express. Settings → *Animation speed* now offers
  the whole range in 0.25× steps from off to 1.5×, reads back the scale the phone is
  actually using, and applies through the same probe → journal → write path as everything
  else — so “reset to 1×” is a revert to the captured value, not a guess at the factory one.

### Fixed

- **A revert that failed was reported as done.** `revertAll` dropped every failure on the
  floor with `mapNotNull { runCatching { … }.getOrNull() }`, so the app could announce
  "Reverted 3 tweak(s)" after undoing two. Failures now come back as results, the message
  counts them, and the entries stay in the journal.
- **A half-started shell helper was permanent.** Shizuku's bind is asynchronous; when the
  helper never called back, the client kept its "bind in flight" flag set and every later
  command waited out the timeout and failed — the dead end issue #12 reported, arriving
  late. A timed-out bind is now torn down, and the Home tab offers **Restart the shell
  helper**, which starts a fresh helper and waits eight seconds for it instead of two and a
  half.
- **Panic reset did not refresh the page.** It called `refresh()` while already holding the
  single work permit, so the follow-up read was silently dropped and the old density stayed
  on screen. Both now share one read path.
- **The default-rate filter listed "System default" twice** on the Refresh tab: once as the
  pill row's own null option, once as a `0` option that did the same thing.
- **A Vivo phone is no longer told it is not a Vivo phone** (issue #13). The vendor check
  reads brand, manufacturer, model and fingerprint together, so a build that does not publish
  `ro.vivo.os.version` still reports as Vivo, with the version left blank rather than guessed.

## [1.6.0] — 2026-12-05

The interface rebuild: rows instead of panels, five tabs instead of seven.

### Changed

- **The interface is built from rows, not from a stack of titled cards.** Every screen had
  become a column of outlined panels with the section name set inside the panel, competing
  with the content for the same weight. Titles are now quiet uppercase captions above each
  plate, and the plates hold rows: a name, one line explaining it, a control on the right,
  a hairline between neighbours. This is how OriginOS, iOS and Material 3's own grouped
  lists are built, and it is what makes a long settings page scannable instead of a
  headline per screenful.
- **The bottom bar has five tabs, not seven.** Discover and Settings pushed the count past
  anything a bottom bar can carry: at seven every label was truncated and the icons stopped
  being distinguishable. Both moved to the header, where they read as "go somewhere else".
- **Cards are opaque.** Half the plate colours were translucent (`0xE6FFFFFF` and friends),
  so every panel took its final colour from whatever happened to be behind it and the whole
  app read as washed out. They are solid now, with one background behind them.
- **The type scale is tightened.** Body copy was 16sp on a 24sp line box with default
  tracking, which is legible and slack. Rows are slightly smaller with pulled-in line
  heights, titles carry negative tracking, captions positive tracking — the contrast
  between a row's title and its caption is what makes one readable at a glance.
- **A tweak is one row that opens.** Ninety tweaks each rendered three buttons at once, so
  the list read as a control panel rather than a catalogue. The row now shows the name, the
  summary and its badges; tapping it opens the details and the actions, and the chevron
  turns to say so.
- **The selected filter is filled.** In every pill row the chosen option was simply a
  disabled outline, which reads as "unavailable"; it is now a filled pill and the rest are
  quiet.
- **Per-app refresh overrides sort to the top** of the app list, because the apps you have
  already set are the ones you come back to.
- **A rate dialog shows a real check mark** instead of the characters `●` and `○` set as
  text.

## [1.5.1] — 2026-12-05

The release where no single command can hang the app, and the interface stops
snapping.

### Added

- **Search boxes can be cleared.** Four screens each rolled their own text field and none of
  them had a clear button: filtering a 90-tweak catalog or a 400-package list meant holding
  backspace. They now share one `SearchField` with a leading magnifier and a clear action
  that fades in only once there is something to clear.
- **Motion.** Tab switches cross-fade instead of cutting, the header title crossfades with
  the page, lists assemble with a short stagger, a tweak's *Details* block expands rather
  than snapping, panels resize smoothly when a row appears inside them, the busy bar slides
  in instead of jolting the header, and the applied marker animates when it changes.

### Changed

- **Transient messages are snackbars, not dialogs.** Every "Reverted 3 tweak(s)" or refused
  tap used to open a modal that had to be dismissed before anything else could be done. They
  now appear at the bottom and get out of the way, with a dismiss action only when the text
  is long enough to need one.
- **One action at a time.** Apply, revert, panic reset and package toggles now refuse a
  second tap while the first is still running, instead of racing two commands through the
  same single-connection shell helper and journaling an entry that does not describe what
  the device did.

### Fixed

- **A hung command could freeze every later command in the app.** The helper read its
  process's output to completion before checking anything else, so a command that never
  returned — a tool waiting on stdin, a daemon run in the foreground — held that process
  forever. The app waits on the binder, so it waited forever too, and only a force-stop
  recovered it. Output is now drained on its own thread behind a 45-second budget; a
  command that overruns is killed, its partial output is kept, and the result is marked
  timed out rather than failed.
- **The shell helper can no longer be made to wait on itself.** Every command blocks briefly
  for the asynchronous Shizuku bind, which only completes on the main thread. A command sent
  from the main thread while the helper was still binding would therefore wait out the whole
  timeout and then report a failure it had caused itself; it is now refused immediately with
  a clear message.
- **The Island tab said the notification grant was missing after it had been given.**
  `enabled_notification_listeners` is a colon-separated list of every enabled listener, and
  the check unflattened the whole string, which parses only the first entry. Anyone who
  already had another listener enabled was told to grant access forever. It now checks every
  entry, and there is a test for each shape of that setting.
- **The Island tab kept asking for the grant, and never noticed it.** The value was read once
  when the card first composed, and granting happens on a system screen that returns to the
  same composition. It is now re-read whenever the screen resumes, as the Settings tab's
  permission rows also do now — they had the same bug, keyed to a route that never changed.
- **The Island app picker stalled the first frame.** It queried every launcher app on the
  main thread, re-queried the whole list on every app pick, and decoded each visible icon
  again on every recomposition. The list is read once off the main thread and icons are
  cached.
- **The debloat list claimed to list all packages and stopped at 200.** It now says how many
  it is showing and how many there are.

## [1.5.0] — 2026-12-05

The release where the shell helper actually starts, and the debloat list learns to read the
phone by itself.

### Fixed

- **Shizuku's helper could never start, so every privileged command failed — issue #13.** A
  Shizuku *user service* is not a bound Android `Service`. Shizuku starts a bare
  `app_process`, loads the class out of the installed APK, instantiates it and casts the
  result to `IBinder`: `attachBaseContext`, `onCreate` and `onBind` are never called. Ours
  extended `Service` and returned its binder from `onBind`, so the cast threw
  `ClassCastException` inside Shizuku's own starter and the helper exited before the app ever
  saw a connection — Debloat stayed empty, and nothing said why. The helper is now
  `core.shell.ShellBinder`, a `Binder` subclass with the `Context` and no-argument
  constructors Shizuku looks for, and it implements Shizuku's `destroy` transaction so an
  upgrade does not leave an orphaned uid-2000 process behind.
- **The helper is now kept in release builds.** Nothing in `proguard-rules.pro` pinned the
  class, and Shizuku resolves it *by name* from the installed package — a shrunk or renamed
  helper fails only at runtime, on a device, with no build error. Both constructors and
  `onTransact` are kept explicitly, and the class is no longer declared as a `<service>` in
  the manifest, which invited exactly the fix that caused #13.
- **The first command after opening the app always failed — issue #12.** `bindUserService`
  returns long before `onServiceConnected` runs; a command sent in between found no binder and
  reported "the helper process is still starting". Commands now wait a bounded 2.5 s for the
  helper, rebind once if the binder dies mid-call, and say precisely what happened when they
  cannot — instead of the same generic sentence for a stopped Shizuku, an unauthorised app and
  a helper that crashed.
- **`connect()` became a silent no-op after a Shizuku restart.** `onServiceDisconnected`
  cleared the binder but left the "bind requested" flag set, so every later attempt returned
  early and the app never rebound until it was force-stopped.
- **A Vivo phone was told it was not a Vivo phone — issue #13.** The Home tab decided the
  vendor from whether `ro.vivo.os.version` was readable, so a vivo V2547A whose firmware does
  not publish that property was labelled "Not a Vivo/iQOO build". Vendor detection now reads
  brand, manufacturer, model and fingerprint, independently of whether the version can be
  read — and the two facts are reported separately, because they are separate facts.
- **A refused confirmation crashed the CLI instead of refusing.** On Windows, and with a
  redirected or closed stdin anywhere, `sys.stdin.isatty()` can still answer true; the prompt
  then raised `EOFError` and printed a traceback. It now reads as a refusal, as it does on a
  terminal, and the behaviour is covered by a test.

### Added

- **The debloat list reads itself, with or without Shizuku.** The app already holds
  `QUERY_ALL_PACKAGES`, so `PackageManager` is enough to enumerate what is installed and which
  packages are disabled — `pm list packages` was never the only way. Shizuku is still
  preferred when it is up (it is what system settings itself reads), and the footer says which
  source the list came from. Reading needs no privilege; only enabling and disabling does.
- **App names in the debloat list.** Every row now shows the name the launcher shows, with the
  package id underneath, and the search box matches either — nobody searches for
  "com.vivo.gamewatch", they search for "Game".
- **The Home tab reports a failed helper.** When Shizuku is running and authorised but the
  shell helper could not start, the status card says so, with the reason, instead of
  "Ready" followed by an unexplained failure on the next tap.
- **A committed Gradle wrapper.** `./gradlew` pins Gradle 8.9, the same version CI runs, so a
  contributor no longer has to install a matching Gradle first. `.github/workflows/android.yml`
  builds through it.

### Changed

- The helper class is `core.shell.ShellBinder` rather than `core.shell.UserService`, and it is
  no longer an Android `Service`. `docs/ARCHITECTURE.md` explains the contract, because it is
  the kind of trap that gets "fixed" back.
- `docs/ARCHITECTURE.md` and the README no longer claim the wrapper is deliberately absent.
- The CLI suite is 155 tests: the extra one covers the refused-confirmation path.

## [1.4.0] — 2026-09-17

The island learns to show media, and the meter learns to say why.

### Added

- **Media casting.** A music app's cast now carries the app's own launcher icon
  in the island bundles — the way OriginOS renders its media pills — and prefers
  the artist–title line (`bigText`) over the shade's truncated fragment. Google
  Maps-style navigation notifications cast the same way, progress bar included.
- **Quick filters in the app picker**: All / Music / Navigation, bucketed by the
  app's own label and package (no permissions, no heuristics beyond strings).
  Picking a recognised media app defaults its template to text + icon, the shape
  OriginOS media pills use; overriding per app stays one tap. Picked apps show a
  `media` badge, and a filtered view never hides an already-picked app.

### Fixed

- **"Could not tell which app is in front" says what to do now.** When
  `dumpsys activity activities` comes back unparseable, the sampler falls back
  to the window manager's `mCurrentFocus` / `mFocusedApp` lines — the ones that
  survive on OriginOS builds that summarise the activity dump — before giving
  up, and the failure message now walks through the actual fix instead of
  dead-ending: Shizuku that reports running but answers with empty dumps is the
  common cause, and a half-started Shizuku is exactly what a reboot clears.

## [1.3.0] — 2026-09-17

The Island tab becomes a caster, not just a playground.

### Added

- **App casting.** Flip one switch on the Island tab, grant notification access,
  and tap the apps whose notifications should ride the island — a music player,
  a navigation app. Each picked app casts with its own template (tap `template ›`
  on its chip), and a live progress bar in the source notification switches the
  cast to the progress template automatically, so a track's position and a
  route's leg render as the ring they are. A new cast replaces the previous one;
  removing the source notification unmounts the island. The app's own
  notifications are never re-cast into themselves.
- `service/IslandCastListener`, a `NotificationListenerService` bound by the
  system only (`BIND_NOTIFICATION_LISTENER_SERVICE` in the manifest, notification
  access granted by the user in system settings — documented in
  [docs/PERMISSIONS.md](docs/PERMISSIONS.md)). The cast decision itself is pure
  Kotlin (`core/IslandRecast.kt`), covered by JVM tests.
- The Island tab is redesigned around the picker: an OriginOS-style horizontal
  chip row with real app icons, picked apps first, per-app templates in a
  compact dialog, the manual playground reduced to title, content, template
  chips and a progress slider — the verbose protocol prose moved to the docs.

## [1.2.0] — 2026-09-17

The release that gives the app its own **OriginIsland playground** — an Island tab
next to Tweaks and Refresh, driving vivo's island around the camera cutout the way
CunnyPlayground drives the HyperIsland.

### Added

- **The Island tab.** Type a payload (title, content, optional subtext, per-side
  island texts), pick one of the six right-side templates the OriginOS 6 framework
  resolves — rhythm pulse, progress ring (0–100 slider), loading spinner, text +
  icon, icon + text, capsule — and post it. A shape-level preview draws the chosen
  template with your values, honestly labelled as a shape, not vivo's renderer. A
  status card reads the device before you send: `VIVO` / `GENERIC ANDROID` from
  `Build.BRAND`, with the OriginOS version when the property is readable (it is
  usually not, from an ordinary app, and the app says so instead of guessing).
- **`core/OriginIslandTemplates.kt`** — a faithful port of the sender in
  CunnyPlayground's `originos-experimental` branch: every
  `notification.superx.*` / `island.superx.*` key upstream writes, in the same
  layout (operation / showNotify / template / scene / baseInfos / capsule / infos /
  shortInfos / island), plus the graceful `operation = 2` unmount the framework
  expects before a cancel. Writes go through a small sink interface so the wire
  format is pinned by 13 JVM tests (`OriginIslandTest`) without an emulator.
- **`service/OriginIslandSender.kt`** — channel management, the shared-icon
  discipline upstream uses (one `Icon` instance into every bundle), the hidden
  `setSuperXInfosSceneList` registration vivo's own apps perform, and a cancel
  path that unmounts before cancelling. Nothing it does can throw into the UI.
- **[docs/ORIGINISLAND.md](docs/ORIGINISLAND.md)** — the setup page: what to
  grant (one notification permission — the island *is* a notification), the full
  extra table, the six templates, the upstream credit with its images committed
  under `docs/images/`, and the honest limits: the renderer is vivo's and
  closed-source, unimplemented keys are ignored silently, non-vivo devices show
  an ordinary notification. The link checker now covers the new page.

### Changed

- Navigation grew to six tabs. Discover stays a deliberate overflow.

## [1.1.0] — 2026-09-17

A release about telling the truth in the curated index.

### Fixed

- **The CunnyPlayground entry claimed the app's island half does nothing on a Vivo phone.**
  Reading the upstream source says otherwise: the `originos-experimental` branch implements a
  vivo OriginIsland caster that drives OriginOS 6's island around the camera cutout through
  the `notification.superx.*` notification extras — a fixed left template, one right template
  among six, and a progress variant — alongside the AOSP Live Updates half and the
  HyperIsland (`miui.focus.param`) half, which do target HyperOS builds. The entry now
  describes all three casters, says which one targets which ROM, and links the branch in its
  tags. The main-branch README itself only ever mentions HyperIsland, which is how the wrong
  claim got in.

### Changed

- Test counts in the README and this changelog corrected: the CLI suite has grown to 154
  tests since the "128" figures were written.

## [1.0.1] — 2026-09-17

- **Two home-screen components** — the OriginOS word for them is *atomic components*: a 2×2
  refresh-rate tile whose chip pins or releases `force-max-refresh-rate` in one tap, and a 4×2
  status tile with the model, Android version, density, panel rate, applied count and access
  level. The tile goes through the same engine as the app, journal included, so a tap on the
  home screen reverts exactly like one made in the app. `RemoteViews` only: no Glance, no new
  dependency, and no new permission — the refresh tile's chip sends an explicit intent at this
  package from a `PendingIntent` this app created, so nothing outside can trigger it.
- **G2 corners** (`ui/theme/G2Shape.kt`): every surface is now drawn with a
  curvature-continuous corner — a superellipse of exponent 4 with the same tangent points a
  circular corner would have — instead of a quarter circle. The theme's radii move up with it
  (`medium` 22 → 24 dp) because a G2 corner reads tighter than a circular one of the same
  radius.
- **[docs/ORIGINOS-LOOK.md](docs/ORIGINOS-LOOK.md)**, the design note behind both: the
  sources, the pixel measurements taken from vivo's own OriginOS 6 plates, what those
  measurements do *not* establish, and which file implements which rule.
- **[scripts/design-probe.html](scripts/design-probe.html)**, the instrument used for those
  measurements, committed so the numbers can be checked rather than believed: it fetches the
  plates, fits a circle to a panel's corners, and draws the fitted arcs back over the crop at
  3×.

### Changed

- Panels, badges and dialogs are cut with the G2 shape, and the chip radius goes from 6 dp to
  8 dp for the same reason the card radii go up: a G2 corner needs a larger number to look as
  round as a circular one.

## [1.0.1] — 2026-09-17

A correctness release. The headline: **the toolkit no longer needs Shizuku for everything**,
and two things that claimed to work did not.

### Added

- **A real no-Shizuku path.** 8 of the 39 tweaks only touch the `system` settings namespace,
  which an ordinary app may write with the *modify system settings* special access. They are
  now executed in-process by `SettingsShell` through the app's own `ContentResolver` — no
  Shizuku, no root, no computer, no background process. This includes
  `force-max-refresh-rate`, the reason most people install the app.
- `requires: "settings"` as a fourth access level in the catalog, plus a lint rule that
  rejects a declaration its own actions contradict. The catalog previously declared all 39
  tweaks as needing Shizuku, which was false for these 8.
- The engine now checks access for the whole tweak *before* executing any of it. A tweak
  mixing a `system` write with a `global` one is refused outright instead of half applying
  and leaving the journal holding an inverse it can never run.
- The Android app learns the difference: a *Works without Shizuku* filter, a `NO SHIZUKU`
  badge computed from the actions, per-tweak guidance instead of a global "Shizuku is off"
  warning, and an **Access** card that offers the settings grant first.
- `originos-toolkit catalog --no-shizuku`, a `withoutShizuku` field in `--json`, an `access`
  line in `show`, and a no-Shizuku count in `doctor`.
- `scripts/check_links.py`, run in CI: every published link is resolved, and a repository that
  has been renamed is reported so the link can be updated. A curated list with dead links is
  worse than no list.
- `scripts/check_links.py` is also honest about its own limits: an unverified link (API rate
  limit) is reported as an incomplete check rather than folding into a passing run.

### Changed

- **The FPS overlay no longer claims to measure frames when it measures vsync.** It now reads
  `SurfaceFlinger`'s present timestamps for the app in front — resolved to that app's own layer
  — and reports the real frame rate plus a **1% low**. Without the shell user it shows the
  panel refresh rate by name. The vsync figure, when shown, is a median of measured intervals
  rather than a frame count divided by a sampling window.
- `dumpsys SurfaceFlinger --latency` sampling without a layer name — which returns an arbitrary
  system layer — is gone from the dashboard, replaced by the same real measurement.
- Device detection no longer needs a shell. Model, brand, density, resolution and refresh-rate
  settings come from the app's own APIs; the Vivo-specific `ro.vivo.os.version` is reported as
  *unreadable without Shizuku* rather than guessed at.
- The per-app refresh watcher works without Shizuku too: it writes a `system` namespace key, so
  the settings grant is now sufficient (previously it insisted on Shizuku).
- CI: the CLI smoke test can no longer pass by printing nothing — `set -o pipefail` plus an
  explicit non-empty-output check, because `| head` was masking failures.

### Fixed

- **`python -m originos_toolkit.cli <anything>` did nothing.** The module had no
  `__main__` block, so it exited 0 and printed nothing — which means the Makefile targets
  (`make lint`, `make catalog`, `make doctor`) and the CI smoke test were checking nothing at
  all while looking green. `cli/tests/test_entrypoints.py` now spawns the real process so this
  cannot regress silently again.
- Two dead links in the curated index: `zacharee/SystemUITuner` (now
  `zacharee/SystemUITunerRedesign`) and `0x192/universal-android-debloater-next-generation`
  (now under `Universal-Debloater-Alliance`). Renamed repositories are updated to their
  canonical slugs, and the link checker skips code fences so schema examples are not mistaken
  for links.
- `export -o <file>` no longer depends on `Path.write_text(newline=...)`, which only exists
  on Python 3.10 and up. The generated script is now written as bytes, so the `LF` of a `.sh`
  export and the `CRLF` of a `.ps1` export survive verbatim on every platform.
- `WRITE_SETTINGS` is declared in the manifest and documented in `docs/PERMISSIONS.md`, with
  the narrowing spelled out: it reaches `system` and nothing else, and `WRITE_SECURE_SETTINGS`
  is still not requested.

[1.4.0]: https://github.com/cameleonnbss/originos-toolkit/releases/tag/v1.4.0

[1.3.0]: https://github.com/cameleonnbss/originos-toolkit/releases/tag/v1.3.0

[1.2.0]: https://github.com/cameleonnbss/originos-toolkit/releases/tag/v1.2.0

[1.1.0]: https://github.com/cameleonnbss/originos-toolkit/releases/tag/v1.1.0

[1.0.1]: https://github.com/cameleonnbss/originos-toolkit/releases/tag/v1.0.1

## [1.0.0] — 2026-09-16

First public release. No-root tweaking for Vivo / iQOO OriginOS devices, built around one
rule: *read the previous value, journal the inverse, and only then write.*

### Added

**Android app** (`dev.cameleonnbss.originostoolkit`)

- Per-app refresh rate: a foreground watcher that polls the foreground app and pins
  `peak_refresh_rate` / `min_refresh_rate` to a rate you choose per app, restoring the
  originals when you leave it.
- A floating frame-rate overlay driven by `Choreographer`, plus a manual
  `dumpsys SurfaceFlinger --latency` sample for real compositor timings.
- Compose UI with six sections: Home, Tweaks, Refresh, Debloat, Discover and Settings.
- Debloat screen using `pm disable-user --user 0` only — never uninstall — with live
  installed/disabled state.
- Discover screen shipping the curated no-root index (34 tools, labelled by access level).
- Revert journal with per-tweak revert, revert-all, and a panic reset that restores factory
  display metrics before replaying the journal.
- English and French string resources.

**Tweak catalog** (`catalog/`)

- 39 tweaks across 8 categories: display, performance, battery, privacy, debloat, input,
  system and experimental.
- 6 one-click profiles: `daily-balanced`, `gaming-max`, `battery-max`, `privacy-hardened`,
  `clean-slate`, `smooth-navigation`.
- 34 curated tools across 6 sections, each labelled `NO-ROOT`, `ADB`, `SHIZUKU` or `ROOT`.
- Every tweak declares a risk level, its access requirement, the OriginOS versions it applies
  to, whether it is verified on hardware, and how it is undone.

**CLI** (`cli/`, stdlib only)

- `doctor`, `devices`, `info`, `catalog`, `show`, `profiles`, `apply`, `revert`, `status`,
  `debloat`, `awesome`, `export` and `lint`.
- `--dry-run` everywhere, an exportable `sh`/`ps1` ADB script, and colour output that respects
  `NO_COLOR`.
- 128 unit tests covering the catalog, the op layer and the engine.

**Engineering**

- One catalog shared by the app and the CLI (Gradle `assets.srcDirs`), linted in CI.
- Documentation generated from the catalog (`scripts/generate_docs.py`), with a CI check that
  fails when it is stale.
- CI: Android build + unit tests + manifest permission guard + tagged releases with APKs;
  catalog lint and CLI tests on Python 3.9, 3.11 and 3.13; CLI wheel build and smoke test.

### Security

- No `INTERNET` permission: the app cannot reach the network.
- Every privileged action goes through Shizuku (`shell`, uid 2000); there is no `su` call and
  no write to a read-only partition.
- The permission set is locked by a CI guard against
  [docs/PERMISSIONS.md](docs/PERMISSIONS.md).
- Experimental, hardware-unverified tweaks are opt-in and labelled in the UI.

[1.0.0]: https://github.com/cameleonnbss/originos-toolkit/releases/tag/v1.0.0
