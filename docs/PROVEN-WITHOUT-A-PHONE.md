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
| The undo button exists only when it can work | `ResultDialogUndoTest` | The Annuler action calls the callback when present, and is absent when the caller passes no revert action. |
| Favorites survive a new launch | `FavoritesPersistenceTest` | Writes the ids through `Prefs`, reads them through a new `Prefs` on the same real preferences file, and checks removal of the last id. |
| Favorites sort first | `TweaksFilterTest` | Starred ids move above unstarred ones without changing catalog order inside each group. |
| The star is one action | `TweaksFilterUiTest` | Clicks the real star and verifies `toggleFavorite(id)` is called once. |
| The three filters select the right rows | `TweaksFilterTest` | **Sans Shizuku** keeps settings-only rows, **Favoris** keeps starred rows, **Déjà appliqués** reads the journal. Search and filter compose. |
| Each filter has a clear empty state | `TweaksFilterUiTest` | In French at 400 dp, clicks each filter and asserts its own sentence instead of an empty list or the full catalog. |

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
- **Real Shizuku.** The JVM fake runner has no binder, no permission dialog and
  no `app_process`.
- **Installing over the previous release.** `scripts/verify-install.sh` is ready
  for a phone but is not run in CI. See [VERIFY-INSTALL.md](VERIFY-INSTALL.md).

## The phone checks, in one command each

```console
# Install 1.23.0 over 1.22.0, then over 1.21.0 separately if wanted.
$ ./scripts/verify-install.sh --apk ~/Downloads/originos-toolkit-1.23.0-release.apk

# Optional cold-start number, after the install.
$ ./gradlew :benchmark:connectedBenchmarkAndroidTest
```

The second command prints the real startup timings; it does not run in the build
VM.
