# Release metrics and the APK budget

Cold start needs a phone. These facts do not:

| Fact | How it is measured |
| --- | --- |
| APK size | `stat` / `wc -c` on the signed release APK |
| APK SHA-256 | `sha256sum` |
| Dex classes | `dexdump -f` on every `classes*.dex`, summing `class_defs_size` |
| APK entries | `unzip -Z1` |
| Release build time | wall-clock seconds around `./gradlew assembleRelease` in CI |

`scripts/release-metrics.sh` prints all of them. CI writes the same output to
`release-metrics.txt`, uploads it as the **release-metrics** artifact, and uses
the measured build time from its own release step. Hardware differs, so the
seconds are a CI fact, not a promise for a laptop.

## The gate

The release APK must stay at or below **3,050,000 bytes**:

```console
$ ./gradlew :app:verifyReleaseApkSize
```

The task builds the release APK, prints its byte count, and fails when the
budget is exceeded. CI runs it after the signed release build. The threshold
lives in `app/build.gradle.kts` next to the task.

## Results

### 1.22.0 — baseline

Source: the signed asset published on GitHub.

| Metric | Value |
| --- | ---: |
| APK bytes | 2,941,137 |
| APK MiB | 2.80 |
| Dex classes | 3,275 |
| APK entries | 111 |

### 1.23.0 — this release

Source: a clean `:app:assembleRelease :app:verifyReleaseApkSize --no-build-cache`
on the build machine, then `scripts/release-metrics.sh`. The 168 seconds are
wall-clock for that run. The APK is unsigned locally because the release key
exists only in CI.

| Metric | 1.22.0 signed | 1.23.0 local unsigned |
| --- | ---: | ---: |
| APK bytes | 2,941,137 | 2,932,949 |
| APK MiB | 2.80 | 2.80 |
| Dex classes | 3,275 | 3,277 |
| APK entries | 111 | 111 |
| Clean build seconds | — | 168 |

The two extra classes are `TweakUndo` and `UndoOutcome`; the four-byte growth is
the code for the extracted undo path. The signed artifact is measured by the
same script in CI. Its exact SHA-256 and byte count are in the GitHub release
body and in the `release-metrics` artifact. A build that fails the size gate
never reaches a release.

## Cold start

The Macrobenchmark test is not executed here. It needs a phone and it is not a
CI measurement. `docs/PERFORMANCE.md` and the release notes say so; no startup
milliseconds are claimed.
