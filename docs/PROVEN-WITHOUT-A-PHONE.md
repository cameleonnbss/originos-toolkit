# What CI proves without a phone

A JVM test can prove the engine, the stored values, the localised sentences and
the Compose tree. It cannot prove a real Shizuku binder, a real process death or
an install accepted by a phone's package manager. This page keeps the line
visible.

CI runs `./gradlew testDebugUnitTest` and `./gradlew lint` on every push. The
tests below use Robolectric and the real catalog, not mocks of the result.

| Behavior | Test | What the test actually does |
| --- | --- | --- |
| Undo restores the old value | `RestoreThreeTweaksTest` | Applies `show-touches`, `show-battery-percentage` and `clock-24-hour` to a fake settings store, then undoes each and asserts the exact old value. |
| Undo message names the value | `RestoreThreeTweaksTest`, `SnackbarUndoTest` | The French message must contain `Valeurs remises` and `key=oldValue`, built from the journal inverse. |
| The undo reaches the snackbar | `SnackbarUndoTest` | Mounts the real `MessageSnackbarEffect` and `SnackbarHost` with the message from a real undo, then waits until the text is in the Compose tree. |
| The bottom bar really undoes the last row | `QuickUndoSnackbarTest` | Applies `show-touches` (0 → 1) through the real engine, mounts the real `QuickUndoBar` with **Annuler**, taps it, and asserts the device value is 0 again. |
| About shows the real build facts | `AboutInfoTest` | Reads `BuildConfig.VERSION_NAME` 1.35.0, `VERSION_CODE` 57 and the non-blank build date, checks the release-notes URL is exactly the current version's tag, formats a certificate fingerprint (`DB:D2:…`, eight bytes per line), folds a 64-char SHA-256 into four lines, and hashes `abc` to the known SHA-256. |
| About is its own page with version, channel, certificate and SHA-256 | `AboutPageUiTest` | Mounts the real `AboutScreen` in French, finds **Version 1.35.0**, **Canal : Bêta**, **Premiers pas**, the wrapped signing certificate and APK SHA-256, taps **Copier le SHA-256** and checks the clipboard holds the unbroken lowercase hash plus the spoken confirmation; missing facts show **Indisponible** with no copy button. |
| A revoked grant keeps the saved service switch | `StartupPolicyTest` | With the switch on and its grant missing, the policy returns `WAIT_FOR_GRANT` instead of clearing the preference; with the grant back it returns `START` for both the watcher and the overlay. |
| Reboot, force-stop and revoked grant recover the saved choices | `StartupRecoveryTest` | A fresh `Prefs` simulates a new process after reboot and force-stop, and a revoked then restored grant: the saved watcher and overlay choices, per-app rates, default rate, theme, language and favorites stay, and the pending originals are restored when the service starts again. |
| Widgets stay readable in dark mode, at minimum size and in another launcher | `WidgetRobustnessTest` | Mounts all six widgets under a dark system with a light launcher context and the reverse, checks the explicit dark/light plates and text colours, compares type sizes and padding at minimum width/height, checks the declared minimum size and the min → max → default size fallback, checks all three languages, checks every provider re-renders on resize, and checks the startup refresh path redraws a placed widget from the newly saved look after a simulated reboot. |
| The quick-settings tile keeps a short truthful label | `WidgetRobustnessTest` | Builds `FavoriteTileCopy` from the real catalog in English, French, Chinese and night mode: the label is just the tweak name, the subtitle and content description carry the state, and the empty state says so in every language. |
| First steps say what the app does, what to do first and how to grant the right | `FirstStepsUiTest` | Mounts the real page, finds the "Ce que fait l’appli" card, the order line and the exact permission instructions, and clicks **Revoir les premiers pas** in the Settings root. |
| The journal exports a readable localised text file | `JournalExportTest`, `JournalScreenTest` | Formats two rows and checks the header, date, localised action, tweak name, before/after, undo availability, active filters and empty list; checks the French wording and the timestamped `.txt` name; the mounted Journal offers an enabled **Exporter** button. |
| About's Diagnostic button copies a compact report | `AboutDiagnosticTest`, `AboutDiagnosticReaderTest`, `AboutPageUiTest` | Builds the report with version, code, channel, device, Android/SDK, density, theme, language and exactly the last 20 journal rows (oldest first, one line each, values flattened); the reader test fills real preferences and 25 history rows and checks only rows 6–25 appear; the mounted About page taps **Diagnostic**, checks the clipboard text and the spoken confirmation. |
| High contrast clears WCAG AAA in all three looks | `HighContrastTest`, `HighContrastUiTest` | Builds the high-contrast scheme for OriginOS, Expressive and Liquid Glass in light and dark, measures every text role, container, primary button, badge and outline at 7:1 (text) or 4.5:1 (badge) / 3:1 (border), checks pages are pure white or black and the three accents stay distinct; mounts the real Settings → Appearance pane in French, taps `prefs.high_contrast` and reads the saved preference, then mounts `ToolkitTheme(highContrast = true)` with reduced motion and checks `LocalHighContrast`, a frozen glass drift and the 2 dp border with no glass sheen. |
| Home shows live battery, storage and memory | `LiveStatusTest`, `Release1308ProofTest` | Mounts the real `DashboardScreen` in French at 400 dp with an 85 % charging battery, 51/128 GiB storage and 4/8 GiB RAM, checks the three tags and the French values (`85 %`, `En charge`, `51,0 Go`, `sur 128,0 Go`), checks an empty snapshot draws no tile, and checks the GiB-to-Go conversion; `Release1308ProofTest` records the ten dashboard captures in `docs/screenshots/release1308/`. |
| App lists sort by the visible label and ignore accents | `AppOrderTest` | Sorts Debloat packages by label with package-id fallback (blank or identical label), keeps case-insensitive order, puts pinned Refresh apps first, sorts the rest by label, searches label and package id with a trimmed accent-insensitive query (`reglages` matches `Réglages`), and keeps every row when the query is empty. |
| A startup crash shows reset and export instead of closing | `CrashRecoveryScreenTest` | Seeds a real crash through `CrashLog.record`, mounts `CrashReportActivity`, checks the trace and all four buttons, confirms reset (settings return to defaults while the journal rows stay, then MainActivity starts with `EXTRA_IGNORE_CRASH`), checks cancel changes nothing, checks export opens `ACTION_CREATE_DOCUMENT` with `text/plain` and writes the journal newest-first, checks a failed export shows a toast, and checks the immediate-launch guard is false in `:crash`. |
| Discover search ignores accents | `AwesomeFilterTest` | A query without accents (`economiseur`, `ECRAN`, `frequence`, `reglages`) matches accented entry names, descriptions, tags, section names and section blurbs. |
| Debloat search ignores accents in the real list | `DebloatAccentSearchTest` | Mounts Debloat on installed packages labelled `Réglages`, `Écran` and `Horloge`; `reglages` keeps only `com.example.settings` and `ECRAN` keeps only `com.example.screen`. |
| Console clear asks first | `ConsoleClearConfirmTest` | Mounts the real Console with two transcript rows, taps `console.clear`, checks the French title and plural body, cancels (no `clearConsole()` call), reopens and confirms (one call, dialog closed). |
| Dark-schedule draft survives recreation | `DarkScheduleRestoreTest` | Mounts Settings → Appearance with the schedule enabled, types `21:30` and `06:15`, restores state and checks the fields, then taps Apply and checks the saved preferences; a second test types `99:99`, sees the error, restores and checks the text and error remain. |
| Refresh picker and clear confirmation survive recreation | `RefreshRestoreTest` | Replays the search restore, then opens the rate picker for an app, restores and picks 120 Hz (verified on `setPerAppRate`), and opens the clear-all confirmation, restores and confirms (verified on `clearPerAppRates`). |
| A real device journey runs in CI on an emulator | `EmulatorJourneyTest`, `scripts/emulator-journey.sh` | The CI job boots an Android emulator headless with KVM (x86_64 API 34 image `google_apis`, udev rule for `/dev/kvm`; arm64 API 29 fallback if KVM is missing), installs debug + androidTest APKs, starts the app, closes first steps, waits for the three live status tiles (`dash.status.battery`, `dash.status.storage`, `dash.status.ram`), binds and inflates a real widget through `AppWidgetManager`/`AppWidgetHost`, applies `clock-24-hour` through the real Settings provider and reads `time_12_24=24` back, then exports the journal through the system DocumentsUI picker and inspects the created file; a second test, `issue19DebloatInstalledRowsKeepTheirOwnBands`, opens Debloat's installed list, checks each row keeps its own vertical band and **Afficher N de plus** adds the next page. `scripts/verify-install.sh` then installs the signed 1.34.0 APK and the new signed APK over it with `adb install -r`, checks versionCode 56 → 57 and versionName 1.34.0 → 1.35.0, and appends the result to `/tmp/verify-install.log`. `emulator-journey.sh` also brings back the dashboard and saves `/tmp/emulator-journey.png` on success for the `emulator-journey` artifact. See [EMULATOR.md](EMULATOR.md). |
| Journal export uses the system document picker on Android 10 and 14 | `JournalExportSafTest` | Runs on SDK 29 and SDK 34: checks the `CreateDocument` contract (`text/plain`, title), then writes and overwrites a longer file through a `content://` URI with the same `JournalExport.write` path the picker result uses, checking that the old content is truncated. |
| Every widget follows the chosen look | `WidgetThemeAccentTest` | Mounts the refresh, quick, shortcuts, notification, toolkit and favorites RemoteViews in Origin, Expressive and Glass, and checks each card, quiet chip, action drawable and favorite accent colour. |
| Empty lists explain themselves | `EmptyScreensTest` | Turns on the Discover no-root filter when only root entries exist and checks the empty message and the way back; mounts Profile Files with no catalog profile and checks the empty message and the import row. |
| Actions answer in the user's language | `LocalizedFeedbackTest` | Checks 25 feedback messages (rates, watcher, overlay, packages, animation, profile, console, revert, lock, helper, empty lists) are non-blank and different from English in both French and Chinese. |
| Every settings pane survives 200 % text and every control is labelled | `OverflowAuditTest` | Twenty-one surfaces (all 15 screens, with the six extra settings panes) in all three looks and fr/en/zh at 200 %: no ellipsised line, clipped height or overlapping text; each clickable node must carry a useful label (not empty, not the raw id) and a state for Switch/RadioButton/Checkbox. |
| TalkBack path for switches, radio choices, chips and dialogs | `TalkBackJourneyTest` | Nine Robolectric scenarios drive the real screens: switches carry their names and checked state, icon and rate selectors expose a radio role and selection, island app chips expose a checkbox role, refresh rows are tagged per package, and long dialogs use **Fermer** instead of **OK**. |
| Upgrade 1.30.4 → 1.30.5 keeps every saved value | `Migration1305Test` | Loads the real 1.30.4 `SharedPreferences` fixtures (settings, journal, config snapshots, modification history, failures), reads them through the 1.30.5 stores, changes the theme and exports a backup, and checks every value is intact; `scripts/verify-migration.sh` replays the same files on a phone with `adb install -r`. |
| Settings panes have current captures | `SettingsPanesPreviewTest` | Records Appearance, Access, Behaviour, Language, Tools and Maintenance in French in all three looks, 18 images in `docs/screenshots/settings/`. |
| The shell helper gets a full cold start and retries cleanly | `ShizukuHelperTest`, `HelperRecoveryUiTest` | Drives the real `ShizukuShell` with an injected fake bind: a slow cold bind is awaited and the command returns ok; a bind with no callback times out after the 8 s budget, records its reason and the next restart binds again; a null binder ends the wait at once; Shizuku off names the reason. The Home helper card shows the failure and the **Redémarrer l'assistant shell** link calls `retryHelper()`. |
| Long package and app lists reach the end in pages | `PackagePagingTest`, `RefreshPagingTest`, `RowOverlapTest` | Mounts the real Debloat and Refresh screens: 85 packages show 80 rows, **Afficher 5 de plus** then reveals 85 and hides the button, a new category or query restarts at the first page; 70 apps show 60 rows and the next page shows all 70 with pinned apps first; Debloat's rows keep separate vertical bands at 130 % text and the button moves below a long description. |
| Refresh keeps its search across recreation | `RefreshRestoreTest` | Types a query in the Refresh per-app field, saves and restores the state the way a rotation does, and checks the query and filtered rows come back. |
| Discover can be searched and keeps its filters | `AwesomeFilterTest`, `AwesomeSearchUiTest` | Matches names, descriptions, repositories, URLs, access badges and tags through `AwesomeFilter`, hides empty sections and returns none on an unmatched query; mounts the real Discover screen, types a query, checks the result count and the no-match message, and checks the query and no-root switch survive a recreation. |
| The console keeps a typed command and refuses sends while busy | `ConsoleInputRestoreTest` | Saves and restores the console command through the real screen, checks a blank command cannot be sent, and checks send and quick controls are disabled while the shell helper is busy. |
| Clearing every per-app rate asks first | `RefreshClearConfirmTest` | Mounts the real Refresh screen with two per-app overrides, taps **Tout effacer**, checks the confirmation opens without clearing, cancels and checks the rates stay, then confirms and checks the clear runs; also checks the action is absent with no overrides. |
| The Island playground keeps its edits across recreation | `IslandPreviewRestoreTest` | Mounts the real Island screen, edits the title and content, selects the progress template, saves and restores the state the way a rotation does, and finds the title, content, template and 80 % progress again. |
| The Island template label opens the chooser and keeps its choice | `IslandTemplateChooserTest` | Mounts the real Island screen with recast on, taps the picked app's `template ›` label, checks the sheet opens without unpicking the app, taps the progress template and checks the saved preference; restores state and checks the sheet is still open. |
| Tweak, profile and journal confirmations survive recreation | `TweaksConfirmRestoreTest`, `DashboardProfileConfirmRestoreTest`, `JournalRestoreDialogTest` | Opens a dangerous-tweak dialog, an unsupported-tweak dialog, the Home risky-profile dialog and the journal restore picker, restores state like a rotation, and confirms each restored dialog still reaches its action. |
| Profile reports, backup and emergency confirmations and the icon result survive recreation | `ProfileFilesRestoreTest`, `BackupRestoreConfirmTest`, `EmergencyRollbackConfirmRestoreTest`, `IconOutcomeRestoreTest` | Opens each report or dialog, restores state like a rotation, and confirms the same report or dialog is still shown and its action still launches the picker, applies the tweak, restores the backup or calls `panicReset`; the launcher icon result line stays visible. |
| Copy confirmations, pending export and tweak menu survive recreation | `DiagnosticCopyRestoreTest`, `AboutCopyRestoreTest`, `JournalExportRestoreTest`, `TweaksMenuRestoreTest` | Taps the Diagnostic copy button and both About copy buttons, restores state like a rotation and checks the spoken confirmation stays; taps Journal export, restores while the document picker is open and checks the picker launches again; long-presses a tweak, restores and checks the action menu is still open. |
| Returning from Android settings refreshes the state | `ResumeRefreshTest` | Moves a real `LifecycleRegistry` through CREATED → RESUMED → STARTED → RESUMED and checks the refresh callback runs once per foreground visit, not while stopped. |
| The watcher uses `SettingsShell` correctly | `WatcherSettingsTest` | Grants `WRITE_SETTINGS` through AppOps, runs `WatcherSettings` put, get and delete through the real `SettingsShell`, and checks both refresh-rate keys and their values. Robolectric does not enforce Android's public-key allowlist; `AccessTest` pins those private keys to Shizuku, and the emulator journey exercises the real provider with a public key. |
| A refused restore keeps the saved originals | `WatcherOriginalsTest` | Saves originals, revokes the write grant, checks `restore` returns false and the prefs stay; then grants it again and checks the originals are written back and cleared. A failed read is never stored as an empty original, and a partial restore clears only the key that succeeded. |
| A pending original is retried | `WatcherPolicyTest` | With an original still saved and nothing pinned, the next poll restores it when the app follows the system, the screen is off, or no foreground app is known; a pinned app stays pinned. |
| Startup restarts or clears both services | `StartupPolicyTest` | Covers the watcher and the overlay with switch on + grant, never on, and switch on + revoked grant: `START`, `NONE` and `CLEAR_PREFERENCE`. |
| Safety snapshots load and visual restores recreate once | `RestartPersistenceTest` | A fresh ViewModel reads saved snapshots at launch; restoring look/language/icon writes the prefs and sets `restoreRestartPending`; restoring a non-visual preference leaves the flag false. |
| A tweak says whether it fits this phone | `CompatibilityTest` | Checks that all 42 catalog tweaks declare an OriginOS list, then evaluates a Vivo, a Google phone, a Vivo without the helper, an unreadable version, an unlisted version, an unverified tweak, Android 9 and an empty profile. The empty profile stays **À vérifier**. |
| The bad profile gets a warning, the good one does not | `CompatibilityWarningTest` | Mounts the real card, asserts **Non pris en charge**, opens the warning, cancels once and confirms once; on the Vivo profile the warning never appears. |
| One journal row can be undone alone | `SingleJournalUndoTweakTest` | Applies three settings tweaks, undoes the middle history row, and checks only its old value returns; the other two values and journal rows stay. |
| Journal search and filters select the right rows | `JournalFilterTest`, `JournalFilterUiTest` | A fixed four-row week covers today, this week, all, applied, removed and undone; `reglages` finds **Réglages** without accents. The UI test types in the real field and taps the real pills. |
| First steps opens once and comes back from About | `FirstStepsTest`, `FirstStepsUiTest` | The gate refuses an automatic visit after completion or a manual close, and the About row calls the page from the mounted theme. |
| An offline update check says so | `UpdateCheckerTest` | Injects a fetch that throws `IOException` and asserts `Outcome.NoNetwork`; a successful fetch is compared with the installed version. |
| Five recent searches, newest first | `SearchHistoryTest` | Records six queries, checks the first five, deduplicates a repeat to the front, reads them through a new `Prefs`, and clears them. |
| The chips fill the field and the clear button empties it | `SearchHistoryUiTest` | Mounts the real `RecentSearches` rows in French, clicks a chip and verifies the query, then clicks **Effacer l'historique**. |
| The undo button exists only when it can work | `ResultDialogUndoTest` | The Annuler action calls the callback when present, and is absent when the caller passes no revert action. |
| A history row survives a relaunch and really restores | `ModificationHistoryTest` | Applies `show-touches` to a stateful fake shell (0 → 1), checks the row's name, time and values, undoes it from the row, asserts the device value is 0, then reads the log through a **new** `SharedPrefsModificationStore` and finds the apply and undo rows in order. |
| Reapply is its own row | `ModificationHistoryTest` | Forces a second apply and asserts a `REAPPLY` row, then reverts and asserts the restored value and a `REVERT` row. |
| The row button undoes that row | `JournalScreenTest` | Mounts the real Journal screen with one row, clicks its **Annuler cette modification** button and verifies `undoModification(row)` received that row. |
| Three tweaks come back as one state | `SafetySnapshotTest` | Applies `show-touches`, `show-battery-percentage` and `clock-24-hour` to a stateful settings fake, restores the snapshot taken before the first apply, asserts all three original values and an empty journal, then finds the `RESTORE` row and the **Avant Tout restaurer** snapshot. |
| Three favorites expose state and action | `FavoritesWidgetTest` | Builds `FavoritesWidgetModel` from the real catalog, checks three rows, titles, **Activé** / **Désactivé** state and APPLY/REVERT actions. |
| A widget tap reaches the engine | `FavoritesWidgetTest` | Calls the same `FavoritesWidgetToggle.run` the provider uses, applies `show-touches` (0 → 1), then reverts it (1 → 0) and checks the journal. |
| The widget tree is readable at both sizes | `FavoritesWidgetRemoteViewsTest` | Applies the real `RemoteViews` at 110 dp and 250 dp, measures the 2×1 plate, checks three visible rows, the state labels, the empty state and the night colours. The favorites plate also uses the OriginOS, Expressive or Glass card saved in `Prefs`. |
| The long-press menu has exactly three actions | `TweakMenuTest` | A real long press in both states checks the labels, the pane title, the named long-click action and the apply call. |
| The system animation setting is respected | `MotionTest`, `ReduceMotionUiTest` | All three scales at zero, one at zero, normal; the theme exposes the choice and the busy bar mounts with the reduction on. |
| The quick-settings tile follows the real value | `FavoriteTileTest` | Builds `FavoriteTileModel` from the real catalog and journal, then calls the same `FavoritesWidgetToggle.run` as the tile: 0 → 1 changes the action to REVERT, and 1 → 0 changes it back to APPLY. |
| Diagnostic exposes absent and present values | `DiagnosticStatusTest`, `DiagnosticScreenTest` | An absent helper has no version and NONE; a present one exposes Shizuku 13, uid 2000 → ADB, app version and Android 15 (SDK 35). The French screen test reads the same strings from the mounted page. |
| The restore notice can put the old state back | `RestoreNoticeTest` | Applies three tweaks, restores an empty snapshot, reads the newest **Avant Tout restaurer** snapshot exactly as the receiver does, restores it, and asserts all three device values return. |
| Only a newer release shows the banner | `UpdateBannerTest` | 1.28.0 against 1.28.0 and UpToDate → no banner; 1.29.0 → banner with its URL; NoNetwork and Failed → no banner. |
| 21:00–07:00 is dark at 23:00, light at noon | `DarkScheduleTest` | Checks the cross-midnight arithmetic at 23:00, 12:00, 06:00 and 21:00. |
| The dark preference survives a new `Prefs` | `DarkScheduleTest` | Writes 21:00–07:00, reads it through a new `Prefs` on the same file, and resolves DARK/LIGHT for all three looks. |
| The shared config is a readable content URI, not a path | `ConfigTransferTest` | Builds the real share intent, asserts its scheme is `content`, its authority is `<package>.files` and its read flag is set, reads the JSON back through the content resolver, and decodes the version, theme, app rate and journal rows. |
| A file opened by `ACTION_VIEW` is parsed and reported | `ConfigTransferTest` | Creates a real FileProvider URI, makes a VIEW intent with `setDataAndType`, parses it with `ConfigImport`, and checks the report: one recognised id, one unknown id, one duplicate ignored. |
| All three shortcuts land where they say | `AppShortcutsTest` | Parses the shipped `res/xml/shortcuts.xml`, resolves each private URI through `ShortcutRoutes`, asserts the route, filter and search focus, and checks the manifest carries the shortcut metadata, FileProvider and VIEW filter. |
| An empty search/filter has a working action | `EmptyStateUiTest` | In French, opens Tweaks with no-match query and with Favorites empty, asserts the panel, clicks **Effacer la recherche** / **Réinitialiser les filtres**, and asserts the matching row comes back. |
| Favorites survive a new launch | `FavoritesPersistenceTest` | Writes the ids through `Prefs`, reads them through a new `Prefs` on the same real preferences file, and checks removal of the last id. |
| Favorites sort first | `TweaksFilterTest` | Starred ids move above unstarred ones without changing catalog order inside each group. |
| The star is one action | `TweaksFilterUiTest` | Clicks the real star and verifies `toggleFavorite(id)` is called once. |
| The three filters select the right rows | `TweaksFilterTest` | **Sans Shizuku** keeps settings-only rows, **Favoris** keeps starred rows, **Déjà appliqués** reads the journal. Search and filter compose. |
| Each filter has a clear empty state | `TweaksFilterUiTest` | In French at 400 dp, clicks each filter and asserts its own sentence instead of an empty list or the full catalog. |
| A control says what it does | `InteractiveLabelsTest` | Reads the Compose semantics of the search field, star, apply/revert/commands buttons, details chevron and four quick tiles. The star and the buttons include the tweak name; the raw id is never the label. |
| Filters announce their state | `InteractiveLabelsTest`, `ConfigurationChangeTest` | Clicks **Favoris** and asserts the `selected` semantics, not only the colour. |
| No text is truncated at 1.0 / 1.3 / 2.0× | `FontScaleAccessibilityTest` | Lays out the real tweaks screen at 320 dp, expands a long card, and fails on an ellipsised last line or a clipped height at each scale. The apply and commands buttons must not intersect. |
| The page title wraps | `FontScaleAccessibilityTest.headerAt*` | “Retour d’urgence” at 1.0, 1.3 and 2.0×, with the back and action targets still present. |
| The quick panel does not collide | `FontScaleAccessibilityTest.quickPanelAt200` | At 2×, checks every tile pair's bounds and all text. |
| Every screen survives 200 % text in every look and language | `OverflowAuditTest` | Mounts twenty-one surfaces in OriginOS, Expressive and Glass, in French, English and Chinese at 2× text, and fails on an ellipsised line, a clipped height or overlapping text. |
| Borders clear 3:1 over the aura | `ThemeContrastTest.controlsAndCaptionsStayReadableOverTheAura` | Composites each real aura glow peak (coral, violet, gold or blue) over the page and checks the outline, caption and inactive star. |
| Query, category and filter survive recreation | `ConfigurationChangeTest` | `StateRestorationTester` replays saved instance state after a query, **Affichage** and **Favoris** are selected; all three and the fixture are still there. |
| Favorites survive a new ViewModel | `InFlightApplyTest.favoritesSurviveANewViewModel` | Toggles a star, clears the `ViewModelStore`, creates a new ViewModel, and reads the star back through the real `Prefs`. |
| An apply in flight survives recreation | `InFlightApplyTest.anInFlightApplyKeepsTheSameViewModelAndTheBusyState` | A fake shell blocks inside `settings put`; the same `ViewModelStore` returns the same ViewModel and `busy=true`; releasing the write completes the apply. |

## Measured in CI, no phone

`scripts/release-metrics.sh` reports APK bytes, SHA-256, dex class count and entry
count. CI also reports the release build seconds and runs
`:app:verifyReleaseApkSize`. The uploaded `release-metrics.txt` artifact holds
the real numbers. See [RELEASE-METRICS.md](RELEASE-METRICS.md).

## Not proven here

- **Cold start time.** The Macrobenchmark test compiles, but `StartupMode.COLD`
  needs a phone. No millisecond value is claimed.
- **A real touch, scroll or snackbar timing.** The snackbar text is proven in the
  Compose tree; its animation and duration on a phone are not.
- **A real process restart.** `FavoritesPersistenceTest` uses a new `Prefs`
  instance on the same file, not a killed process.
- **Real TalkBack, a hardware rotation or a system locale change.**
  `InteractiveLabelsTest` reads the same semantics tree TalkBack reads, and
  `ConfigurationChangeTest` replays the saved state a recreation receives. The
  screen reader's speech, the physical sensor and the system language list are
  not available here.
- **An in-flight write through a real Shizuku helper.** `InFlightApplyTest`
  proves the app half: the same ViewModel and the busy flag. Whether the helper
  process stays alive across the recreation still needs the phone.
- **A real RemoteViews widget on a launcher.** `FavoritesWidgetTest` and
  `FavoritesWidgetRemoteViewsTest` prove the model and the applied tree,
  the three rows, their state and the shared toggle path. `EmulatorJourneyTest`
  binds and inflates the toolkit widget with a real `AppWidgetHost` on the CI
  emulator, but adding it from a launcher, resizing it, the real tap in the
  launcher and the process restart after it still need a phone.
- **A real quick-settings tile and a real system notification.** `FavoriteTileService`
  and `RestoreNotification` compile and their models are tested, but the tile panel,
  TalkBack speech, the notification action and the POST_NOTIFICATIONS grant need a phone.
- **A launcher's long-press menu, the Android share sheet and a file manager's
  `ACTION_VIEW`.** `AppShortcutsTest`, `ConfigTransferTest` and
  `ModificationHistoryTest` prove the URIs, the parser, the JSON and the stored
  rows; the system surfaces and a process kill are not available here.
- **Real Shizuku.** The JVM fake runner has no binder, no permission dialog and
  no `app_process`. `ShizukuHelperTest` proves the bind timing against a fake bind;
  a real cold Shizuku helper on the test phone still needs the phone.
- **Installing over the previous release.** `scripts/verify-install.sh` now
  runs in the CI emulator job (signed 1.34.0 → signed 1.35.0 with
  `adb install -r`, versionCode 56 → 57). A real Vivo phone still needs the
  same command because its package manager and vendor apps differ from the
  emulator. See [VERIFY-INSTALL.md](VERIFY-INSTALL.md).
- **The real Android document picker and `adb install -r` on the device.**
  `JournalExportSafTest` proves the contract and write path on SDK 29 and 34,
  and `Migration1305Test` proves the 1.30.4 → 1.30.5 data formats; the system
  picker on a phone and `scripts/verify-migration.sh` on USB still need the
  test phone.

## The phone checks, in one command each

```console
# Install 1.35.0 over 1.34.0, then over 1.21.0 separately if wanted.
$ ./scripts/verify-install.sh --apk ~/Downloads/originos-toolkit-1.35.0-release.apk

# Replay the 1.30.4 -> 1.30.5 data migration on a USB test phone.
$ ./scripts/verify-migration.sh

# Optional cold-start number, after the install.
$ ./gradlew :benchmark:connectedBenchmarkAndroidTest
```

The second command prints the real startup timings; it does not run in the build
VM.
