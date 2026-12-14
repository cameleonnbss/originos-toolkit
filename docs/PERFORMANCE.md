# Performance

## Cold start on a phone

`benchmark/src/main/kotlin/.../ColdStartBenchmark.kt` measures the real launch with
Macrobenchmark: `StartupTimingMetric` and `StartupMode.COLD`, ten iterations, each one after
a force-stop. It targets `app`'s release-like `benchmark` variant (minified, resources
shrunk, debug signature), not the debug build and not an activity kept in memory by the test
runner.

```sh
./gradlew :benchmark:connectedBenchmarkAndroidTest
```

**This was not run for 1.23.0:** the build machine has no phone and no KVM, so the test APK
was compiled but no millisecond value is reported. Do not read the render numbers below as
startup times.

What CI can measure without a phone — APK bytes, dex classes, entry count and release build
seconds — is in [RELEASE-METRICS.md](RELEASE-METRICS.md). The release APK has a hard budget
of 2,000,000 bytes enforced by `:app:verifyReleaseApkSize`.

## Tweaks list render time

### What was measured

`TweaksRenderBenchmarkTest` builds a catalog of **150 tweaks** from the real
catalog, then renders `TweaksScreen` twice:

- the **normal viewport**, 400 dp wide and 1200 dp tall, where `LazyColumn`
  composes only the visible rows;
- the **full list**, a 400 × 42,000 px viewport tall enough to force every row
  to compose and draw. That is the worst case, not what the screen does on a
  phone.

Both are Paparazzi renders with software drawing in the JVM. Each number is
the time around `paparazzi.snapshot` after a warm-up render. No phone and no
emulator are available in this environment, so this is not a frame-time
measurement on a device.

### Result

| Render | Before | After |
| --- | ---: | ---: |
| 150 rows, all composed (400 × 42,000) | 3,147 ms | **2,535 ms** |
| 150-item catalog, 1200 dp viewport | — | **630 ms** |

The full-list render went down about 19 %. Single renders vary by a few hundred
milliseconds on this machine, so treat the number as a scale, not a guarantee.

### What changed

- The filtered tweak list is memoised with `remember`; it used to run on every
  recomposition of the page, including every journal update.
- The lazy rows declare one `contentType`, so Compose can reuse a row slot when
  one scrolls out and another scrolls in.
- The hidden details are composed only after an expansion. Every closed row
  used to create an `AnimatedVisibility` transition even though it showed
  nothing; the chevron still turns, and the row now opens in one frame.

The screen was already a `LazyColumn` with stable keys. On a phone it composes
the rows on screen, not 150 at once.
