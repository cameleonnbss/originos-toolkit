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

The release APK must stay at or below **2,000,000 bytes** since 1.30.0:

```console
$ ./gradlew :app:verifyReleaseApkSize
```

The task builds the release APK, prints its byte count, and fails when the
budget is exceeded. CI runs it after the signed release build. The threshold
lives in `app/build.gradle.kts` next to the task.

## Results

### 1.34.0 — published release

Source: `:app:verifyReleaseApkSize` on the local unsigned build; the signed
numbers were measured on the downloaded GitHub release asset
`originos-toolkit-1.34.0-release.apk` with `wc -c`, `sha256sum`,
`apksigner verify --print-certs` and `aapt dump badging`.

| Metric | 1.33.0 signed | 1.34.0 local unsigned | 1.34.0 signed, CI |
| --- | ---: | ---: | ---: |
| APK bytes | 1,713,952 | 1,705,760 | **1,713,952** |
| APK MiB | 1.63 | 1.63 | **1.63** |
| Headroom under 2,000,000 | 286,048 | 294,240 | **286,048** |
| SHA-256 | `3de4a9ff…e871fdc9f` | — | `421689b2…f7d28561` |

The signed SHA-256 is
`421689b2de7f01b92aa0855c45858e6de1965376d2f32c0893e31316f7d28561`.
The signed file is 8,192 bytes larger than the local unsigned build (signature
block and alignment). It reports versionCode **56**, versionName **1.34.0**, and
the same certificate as 1.22.0–1.33.0
(`DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D`).
It declares no `RECEIVE_BOOT_COMPLETED` permission. CI run `50422294113` built
and published it with all three jobs green: **Build, test and lint**,
**Publish release**, and **Real journey on Android emulator** (x86_64 API 34
`google_apis` with KVM, `OK (2 tests)` in 59.2 s, and
`scripts/verify-install.sh` passing 55 / 1.33.0 → 56 / 1.34.0 with
`adb install -r`). Its release metrics record 130 APK entries, 3,427 dex
classes and a 16 s release build. The dashboard capture attached to that run
is saved in
[`screenshots/emulator/emulator-journey.png`](screenshots/emulator/emulator-journey.png).

### 1.33.0 — published release

Source: `:app:verifyReleaseApkSize` on the local unsigned build; the signed
numbers were measured on the downloaded GitHub release asset
`originos-toolkit-1.33.0-release.apk` with `wc -c`, `sha256sum`,
`apksigner verify --print-certs` and `aapt dump badging`.

| Metric | 1.32.0 signed | 1.33.0 local unsigned | 1.33.0 signed, CI |
| --- | ---: | ---: | ---: |
| APK bytes | 1,713,952 | 1,705,760 | **1,713,952** |
| APK MiB | 1.63 | 1.63 | **1.63** |
| Headroom under 2,000,000 | 286,048 | 294,240 | **286,048** |
| SHA-256 | `d6c5a300…a36f4f4c3` | — | `3de4a9ff…e871fdc9f` |

The signed SHA-256 is
`3de4a9ffac951401c8af4de0be62bd7320e47e5770d69e1377c0530e871fdc9f`.
The signed file is 8,192 bytes larger than the local unsigned build (signature
block and alignment). It reports versionCode **55**, versionName **1.33.0**, and
the same certificate as 1.22.0–1.32.0
(`DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D`).
It declares no `RECEIVE_BOOT_COMPLETED` permission. CI run `50416269606` built
and published it with all three jobs green: **Build, test and lint**,
**Publish release**, and **Real journey on Android emulator** (x86_64 API 34
`google_apis` with KVM, `OK (2 tests)` in 44.1 s, and
`scripts/verify-install.sh` passing 54 / 1.32.0 → 55 / 1.33.0 with
`adb install -r`). Its release metrics record 130 APK entries, 3,426 dex
classes and a 20 s release build. The dashboard capture attached to that run
is saved in
[`screenshots/emulator/emulator-journey.png`](screenshots/emulator/emulator-journey.png).

### 1.32.0 — published release

Source: `:app:verifyReleaseApkSize` on the local unsigned build; the signed
numbers were measured on the downloaded GitHub release asset
`originos-toolkit-1.32.0-release.apk` with `wc -c`, `sha256sum`,
`apksigner verify --print-certs` and `aapt dump badging`.

| Metric | 1.31.0 signed | 1.32.0 local unsigned | 1.32.0 signed, CI |
| --- | ---: | ---: | ---: |
| APK bytes | 1,712,992 | 1,705,760 | **1,713,952** |
| APK MiB | 1.63 | 1.63 | **1.63** |
| Headroom under 2,000,000 | 287,008 | 294,240 | **286,048** |
| SHA-256 | `0dab62f1…e0e84b7f3` | — | `d6c5a300…a36f4f4c3` |

The signed SHA-256 is
`d6c5a3004fc71967ee35b1c8e69e89f92ac7c09e00c1c9c4d91416ca36f4f4c3`.
The signed file is 8,192 bytes larger than the local unsigned build (signature
block and alignment). It reports versionCode **54**, versionName **1.32.0**, and
the same certificate as 1.22.0–1.31.0
(`DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D`).
It declares no `RECEIVE_BOOT_COMPLETED` permission. CI run `50406892260` built
and published it with all three jobs green: **Build, test and lint**,
**Publish release**, and **Real journey on Android emulator** (x86_64 API 34
`google_apis` with KVM, `OK (2 tests)` in 46.7 s, and
`scripts/verify-install.sh` passing 53 / 1.31.0 → 54 / 1.32.0 with
`adb install -r`). Its release metrics record 130 APK entries, 3,427 dex
classes and a 141 s release build. The dashboard capture attached to that run
is saved in
[`screenshots/emulator/emulator-journey.png`](screenshots/emulator/emulator-journey.png).

### 1.31.0 — published release

Source: `:app:verifyReleaseApkSize` on the local unsigned build; the signed
numbers were measured on the downloaded GitHub release asset
`originos-toolkit-1.31.0-release.apk` with `wc -c`, `sha256sum`,
`apksigner verify --print-certs` and `aapt dump badging`.

| Metric | 1.30.9 signed | 1.31.0 local unsigned | 1.31.0 signed, CI |
| --- | ---: | ---: | ---: |
| APK bytes | 1,710,920 | 1,704,800 | **1,712,992** |
| APK MiB | 1.63 | 1.63 | **1.63** |
| Headroom under 2,000,000 | 289,080 | 295,200 | **287,008** |
| SHA-256 | `821ec1fd…59c95a8f9d` | — | `0dab62f1…e0e84b7f3` |

The signed SHA-256 is
`0dab62f1f9c50f67701e57e780dff6ee46bda0d06f3d733f2e2efceb0e84b7f3`.
The signed file is 8,192 bytes larger than the local unsigned build (signature
block and alignment). It reports versionCode **53**, versionName **1.31.0**, and
the same certificate as 1.22.0–1.30.9
(`DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D`).
It declares no `RECEIVE_BOOT_COMPLETED` permission. CI run `50010840309` built
and published it with all three jobs green: **Build, test and lint**,
**Publish release**, and **Real journey on Android emulator** (x86_64 API 34
with KVM, `OK (1 test)` in 12.6 s). Its release metrics record 130 APK entries,
3,422 dex classes and a 180 s release build. The dashboard capture attached to
that run is saved in
[`screenshots/emulator/emulator-journey.png`](screenshots/emulator/emulator-journey.png).

### 1.30.9 — published release

Source: `:app:verifyReleaseApkSize` on the local unsigned build; the signed
numbers were measured on the downloaded GitHub release asset
`originos-toolkit-1.30.9-release.apk` with `wc -c`, `sha256sum`,
`apksigner verify --print-certs` and `aapt dump badging`.

| Metric | 1.30.8 signed | 1.30.9 local unsigned | 1.30.9 signed, CI |
| --- | ---: | ---: | ---: |
| APK bytes | 1,710,864 | 1,702,728 | **1,710,920** |
| APK MiB | 1.63 | 1.62 | **1.63** |
| Headroom under 2,000,000 | 289,136 | 297,272 | **289,080** |
| SHA-256 | `71042ead…8afda1cf74` | — | `821ec1fd…59c95a8f9d` |

The signed SHA-256 is
`821ec1fd7a5c7ecb70afe9484a672d93946c51659c8f93e19b6d6d59c95a8f9d`.
The signed file is 8,192 bytes larger than the local unsigned build (signature
block and alignment). It reports versionCode **52**, versionName **1.30.9**, and
the same certificate as 1.22.0–1.30.8
(`DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D`).
It declares no `RECEIVE_BOOT_COMPLETED` permission. CI run `49999670239` built
and published it with all three jobs green: **Build, test and lint**,
**Publish release**, and **Real journey on Android emulator** (x86_64 API 34
with KVM, `OK (1 test)` in 15.0 s). Its release metrics record 130 APK entries,
3,420 dex classes and a 118 s release build. The screenshot that CI attached to
that run caught the launch icon instead of the dashboard; the script now waits
for the splash window to close, and the follow-up green run `50001697102`
(Build and emulator job, Publish release skipped; `OK (1 test)` in 12.2 s)
produced the dashboard capture saved in
[`screenshots/emulator/emulator-journey.png`](screenshots/emulator/emulator-journey.png).

### 1.30.8 — published release

Source: `:app:verifyReleaseApkSize` on the local unsigned build; the signed
numbers were measured on the downloaded GitHub release asset
`originos-toolkit-1.30.8-release.apk` with `wc -c`, `sha256sum`,
`apksigner verify --print-certs` and `aapt dump badging`.

| Metric | 1.30.7 signed | 1.30.8 local unsigned | 1.30.8 signed, CI |
| --- | ---: | ---: | ---: |
| APK bytes | 1,692,388 | 1,702,672 | **1,710,864** |
| APK MiB | 1.61 | 1.62 | **1.63** |
| Headroom under 2,000,000 | 307,612 | 297,328 | **289,136** |
| SHA-256 | `f5d7eee4…a6c4e57437` | — | `71042ead…8afda1cf74` |

The signed SHA-256 is
`71042ead2a46454eb6484827e7e43dbc2aae08b70dd448f5393cff8afda1cf74`.
The signed file is 8,192 bytes larger than the local unsigned build (signature
block and alignment). It reports versionCode **51**, versionName **1.30.8**, and
the same certificate as 1.22.0–1.30.7
(`DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D`).
It declares no `RECEIVE_BOOT_COMPLETED` permission. CI run `49982556370` built
and published it with all three jobs green: **Build, test and lint**,
**Publish release**, and **Real journey on Android emulator** (x86_64 API 34
with KVM, `OK (1 test)` in 12.5 s). The emulator job's screenshot shows the live
tiles on the dashboard; it is saved in
[`screenshots/emulator/emulator-journey.png`](screenshots/emulator/emulator-journey.png).

### 1.30.7 — published release

Source: `:app:verifyReleaseApkSize` on the local unsigned build; the signed
numbers were measured on the downloaded GitHub release asset
`originos-toolkit-1.30.7-release.apk` with `wc -c`, `sha256sum`,
`apksigner verify --print-certs` and `aapt dump badging`.

| Metric | 1.30.6 signed | 1.30.7 local unsigned | 1.30.7 signed, CI |
| --- | ---: | ---: | ---: |
| APK bytes | 1,689,792 | 1,684,196 | **1,692,388** |
| APK MiB | 1.61 | 1.61 | **1.61** |
| Headroom under 2,000,000 | 310,208 | 315,804 | **307,612** |
| SHA-256 | `c91ab022…e71d6c4b` | — | `f5d7eee4…a6c4e57437` |

The signed SHA-256 is
`f5d7eee4d776efdd2c3512be2087fcbe57fd8fd4af2f7a745a8de7a6c4e57437`.
The signed file is 8,192 bytes larger than the local unsigned build (signature
block and alignment). It reports versionCode **50**, versionName **1.30.7**, and
the same certificate as 1.22.0–1.30.6
(`DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D`).
It declares no `RECEIVE_BOOT_COMPLETED` permission. CI run `49963102481` built
and published it, with the real emulator journey green (`OK (1 test)`).

### 1.30.6 — published release

Source: `:app:verifyReleaseApkSize` on the local unsigned build; the signed
numbers were measured on the downloaded GitHub release asset
`originos-toolkit-1.30.6-release.apk` with `wc -c`, `sha256sum`,
`apksigner verify --print-certs` and `aapt dump badging`.

| Metric | 1.30.5 signed | 1.30.6 local unsigned | 1.30.6 signed, CI |
| --- | ---: | ---: | ---: |
| APK bytes | 1,688,428 | 1,681,600 | **1,689,792** |
| APK MiB | 1.61 | 1.60 | **1.61** |
| Headroom under 2,000,000 | 311,572 | 318,400 | **310,208** |
| SHA-256 | `68163209…891882c5` | — | `c91ab022…e71d6c4b` |

The signed SHA-256 is
`c91ab0224b01b80bab05b6d7aa6e4fe4e1a44d1645828e542483a4fbe71d6c4b`.
The signed file is 8,192 bytes larger than the local unsigned build (signature
block and alignment). It reports versionCode **49**, versionName **1.30.6**, and
the same certificate as 1.22.0–1.30.5
(`DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D`).
CI run `49699480092` built and published it. The five fix commits add no
dependency.

### 1.30.5 — published release

Source: `:app:verifyReleaseApkSize` on the local unsigned build; the signed
numbers were measured on the downloaded GitHub release asset
`originos-toolkit-1.30.5-release.apk` with `wc -c`, `sha256sum`,
`apksigner verify --print-certs` and `aapt dump badging`.

| Metric | 1.30.4 signed | 1.30.5 local unsigned | 1.30.5 signed, CI |
| --- | ---: | ---: | ---: |
| APK bytes | 1,661,577 | 1,680,236 | **1,688,428** |
| APK MiB | 1.58 | 1.60 | **1.61** |
| Headroom under 2,000,000 | 338,423 | 319,764 | **311,572** |
| SHA-256 | `9b62d64f…1df6b90b` | — | `68163209…891882c5` |

The signed SHA-256 is
`68163209c76de8ea221d0b11267540c39eef009266fc9272c0722bf9891882c5`.
The signed file is 8,192 bytes larger than the local unsigned build (signature
block and alignment). It reports versionCode **48**, versionName **1.30.5**, and
the same certificate as 1.22.0–1.30.4
(`DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D`).
CI run `49690129668` built and published it. The six code commits add no
dependency.

### 1.30.4 — published release

Source: `:app:verifyReleaseApkSize` on the local unsigned build; the signed
numbers were measured on the downloaded GitHub release asset
`originos-toolkit-1.30.4-release.apk` with `wc -c`, `sha256sum`,
`apksigner verify --print-certs` and `aapt dump badging`.

| Metric | 1.30.3 signed | 1.30.4 local unsigned | 1.30.4 signed, CI |
| --- | ---: | ---: | ---: |
| APK bytes | 1,653,948 | 1,653,385 | **1,661,577** |
| APK MiB | 1.58 | 1.58 | **1.58** |
| Headroom under 2,000,000 | 346,052 | 346,615 | **338,423** |
| SHA-256 | `c0b47c4d…4feeb57a` | — | `9b62d64f…1df6b90b` |

The signed SHA-256 is
`9b62d64f3d24cc28208040c57cb9295af8abd2192bea62b2a680118d1df6b90b`.
The signed file is 8,192 bytes larger than the local unsigned build (signature
block and alignment). It reports versionCode **47**, versionName **1.30.4**, and
the same certificate as 1.22.0–1.30.3
(`DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D`).
CI run `49681246349` built and published it. The five code commits add no
dependency.

### 1.30.3 — published release

Source: `:app:verifyReleaseApkSize` and `scripts/release-metrics.sh` on the
local unsigned build; the signed numbers were measured on the downloaded
GitHub release asset `originos-toolkit-1.30.3-release.apk` with `wc -c`,
`sha256sum`, `apksigner verify --print-certs` and `aapt dump badging`.

| Metric | 1.30.2 signed | 1.30.3 local unsigned | 1.30.3 signed, CI |
| --- | ---: | ---: | ---: |
| APK bytes | 1,653,948 | 1,645,756 | **1,653,948** |
| APK MiB | 1.58 | 1.57 | **1.58** |
| Headroom under 2,000,000 | 346,052 | 354,244 | **346,052** |
| SHA-256 | `40285320…1d0154` | — | `c0b47c4d…4feeb57a` |

The signed SHA-256 is
`c0b47c4de56fd7b754d94b8282a31bedf5d478f3a234e6c7246e37524feeb57a`.
The signed file is 8,192 bytes larger than the local unsigned build (signature
block and alignment). It reports versionCode **46**, versionName **1.30.3**, and
the same certificate as 1.22.0–1.30.2
(`DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D`).
CI run `49674996806` built and published it. The three fixes are pure code,
tests and documentation; no dependency changed.

### 1.30.2 — published release

Source: `:app:verifyReleaseApkSize` and `scripts/release-metrics.sh` on the
local unsigned build; the signed numbers were measured on the downloaded
GitHub release asset `originos-toolkit-1.30.2-release.apk` with `wc -c`,
`sha256sum`, `apksigner verify --print-certs` and `aapt dump badging`.

| Metric | 1.30.1 signed | 1.30.2 local unsigned | 1.30.2 signed, CI |
| --- | ---: | ---: | ---: |
| APK bytes | 1,653,948 | 1,645,756 | **1,653,948** |
| APK MiB | 1.58 | 1.57 | **1.58** |
| Headroom under 2,000,000 | 346,052 | 354,244 | **346,052** |
| SHA-256 | `59fe6e4d…c699f61` | — | `40285320…1d0154` |

The signed SHA-256 is
`40285320051fea1cf0f5cdfa915b0a1bb28cdc3b4b7c5c27ac9a2171871d0154`.
The signed file is 8,192 bytes larger than the local unsigned build (signature
block and alignment). It reports versionCode **45**, versionName **1.30.2**, and
the same certificate as 1.22.0–1.30.1
(`DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D`).
CI run `49668456087` built and published it.

### 1.30.1 — published release

Source: `:app:verifyReleaseApkSize` and `scripts/release-metrics.sh` on the local
unsigned build; the signed numbers were measured on the downloaded GitHub
release asset `originos-toolkit-1.30.1-release.apk` with `wc -c`, `sha256sum`,
`apksigner verify --print-certs` and `aapt dump badging`.

| Metric | 1.30.0 signed | 1.30.1 local unsigned | 1.30.1 signed, CI |
| --- | ---: | ---: | ---: |
| APK bytes | 1,653,380 | 1,645,756 | **1,653,948** |
| APK MiB | 1.58 | 1.57 | **1.58** |
| Headroom under 2,000,000 | 346,620 | 354,244 | **346,052** |
| SHA-256 | `f5d5e872…2643fc30b` | — | `59fe6e4d…c699f61` |

The signed SHA-256 is
`59fe6e4d6e32e4569f055f179390bd395988b693ae2c0ecd1eea2fcb4c699f61`.
The signed file is 8,192 bytes larger than the local unsigned build (signature
block and alignment) and 568 bytes larger than the 1.30.0 signed APK. It
reports versionCode **44**, versionName **1.30.1**, and the same certificate as
1.22.0–1.30.0
(`DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D`).

### 1.30.0 — published release

Source: `:app:verifyReleaseApkSize` and `scripts/release-metrics.sh` on the local
unsigned build; the signed numbers were measured on the downloaded GitHub
release asset `originos-toolkit-1.30.0-release.apk` with `wc -c`, `sha256sum`,
`apksigner verify --print-certs` and `aapt dump badging`.

| Metric | 1.29.0 signed | 1.30.0 local unsigned | 1.30.0 signed, CI |
| --- | ---: | ---: | ---: |
| APK bytes | 1,627,696 | 1,645,188 | **1,653,380** |
| APK MiB | 1.55 | 1.57 | **1.58** |
| Headroom under 2,000,000 | — | 354,812 | **346,620** |
| SHA-256 | `9444e049…25e04a7f` | `cf3e6d8b…15dae5e5` | `f5d5e872…2643fc30b` |

The signed SHA-256 is
`f5d5e87215e595a7b4e9925ed92b58919f3e0e44afbbdea1543c13a2643fc30b`.
The signed file is 8,192 bytes larger than the local unsigned build (signature
block and alignment), which explains why its hash differs from the local
unsigned hash
`cf3e6d8ba9bd503386fee2cd45248642f5826af9eb154714dfc783a415dae5e5`.
It reports versionCode **43**, versionName **1.30.0**, and the same certificate
as 1.22.0–1.29.0
(`DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D`).

The dependency set did not change. The 1.30 code is four pure models, three
screens and their strings and tests. The 2,000,000-byte gate is stricter than
the old 3,050,000-byte gate, so a later change cannot cross 2 MB unnoticed.

### 1.29.0 — previous release

Source: `:app:verifyReleaseApkSize` and `scripts/release-metrics.sh` on the local
unsigned build; the signed columns are filled from the published asset.

| Metric | 1.28.0 signed | 1.29.0 local unsigned | 1.29.0 signed, CI |
| --- | ---: | ---: | ---: |
| APK bytes | 2,398,848 | 1,619,500 | **1,627,696** |
| APK MiB | 2.29 | 1.54 | **1.55** |
| Dex classes | 3,940 | 3,372 | **3,372** |
| APK entries | 1,084 | 114 | **114** |
| SHA-256 | `547e12b7…13313f67` | — | `9444e049…25e04a7f` |
| Headroom under 3,050,000 | 651,152 | 1,430,500 | **1,422,304** |

The signed build is **771,152 bytes smaller** than 1.28.0, with **568 fewer
classes** and **970 fewer entries**; it is 8,196 bytes larger than the local
unsigned build, the signature block and alignment. The complete signed SHA-256
is `9444e049c65bf152fc49f5cfef9b5cf00ff246512fa364736f86ff7125e04a7f`.
It reports versionCode **42**, versionName **1.29.0**, and the same certificate
as 1.22.0–1.28.0
(`DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D`).
CI built it in 166 s.

The gross Glance cost measured in 1.27.0 was 795,796 signed bytes, 615 classes and
972 entries. The replacement and the other 1.29 code add 24,644 signed bytes, so
the net recovery is 771,152 bytes. Glance was only 795,796 bytes in this APK, so
0.8 MB is above the maximum this rewrite can recover while keeping the widget.
The remaining 24,644 bytes buy the 2×1/4×1 sizing, the night resources, the theme
refresh, the long-press menu and the reduced-motion plumbing.

### 1.28.0 — previous release

Source: the signed asset on GitHub for v1.28.0, downloaded again and checked with
`apksigner` and `aapt`; the local unsigned column comes from
`:app:verifyReleaseApkSize` on the build machine.

| Metric | 1.27.0 signed | 1.28.0 local unsigned | 1.28.0 signed, CI |
| --- | ---: | ---: | ---: |
| APK bytes | 2,372,204 | 2,386,560 | **2,398,848** |
| APK MiB | 2.26 | 2.28 | **2.29** |
| Dex classes | 3,914 | — | **3,940** |
| APK entries | 1,083 | — | **1,084** |
| SHA-256 | `c1c66e1a…9f4dda84` | — | `547e12b7…13313f67` |
| Headroom under 3,050,000 | 677,796 | 663,440 | **651,152** |

The signed APK is 26,644 bytes larger than 1.27.0 and 12,288 bytes larger than the
local unsigned build. The increase is the 1.28 code and its one new XML entry: 26
more classes, no new dependency. The complete signed SHA-256 is
`547e12b7656f7714c23ce7c25d0ecc41b0b23ee4349531b8be8a98b813313f67`. It reports
versionCode **41**, versionName **1.28.0**, and the same certificate as
1.22.0–1.27.0
(`DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D`).
The CI release build took 188 s.

**The Glance widget remains the large item.** Against 1.26.0 it still costs
+795,796 signed bytes, 615 classes and 972 entries. Replacing Glance with classic
`RemoteViews` is the one credible simplification, worth roughly 0.8 MB, but it is a
widget rewrite with no new user feature; 1.28.0 did not take that risk. It was removed
in 1.29.0, which recovered 767,060 local bytes.

### 1.27.0 — previous release

Source: the signed asset published on GitHub for v1.27.0, downloaded again and checked
with `apksigner`, `aapt`, `dexdump` and `unzip`; the local unsigned column comes from
`:app:assembleRelease :app:verifyReleaseApkSize` on the build machine.

| Metric | 1.26.0 signed | 1.27.0 local unsigned | 1.27.0 signed, CI |
| --- | ---: | ---: | ---: |
| APK bytes | 1,576,408 | 2,359,864 | **2,372,204** |
| APK MiB | 1.50 | 2.25 | **2.26** |
| Dex classes | 3,299 | — | **3,914** |
| APK entries | 111 | — | **1,083** |
| SHA-256 | `304c9825…84e934da` | — | `c1c66e1a…9f4dda84` |
| Headroom under 3,050,000 | 1,473,592 | 690,136 | **677,796** |

The signed APK is 795,796 bytes larger than 1.26.0 and 12,340 bytes larger than the
local unsigned build (signature block and alignment). The increase is the Glance widget
runtime and its Material resources, not a removed compression setting:
`packaging.dex.useLegacyPackaging = true` is unchanged, and every 1.26 screen remains.
The complete signed SHA-256 is
`c1c66e1ae45bcf43120f2126afa0e2fd4e7399841c00f88b8ffdac7d9f4dda84`. It reports
versionCode **40**, versionName **1.27.0**, and the same certificate as 1.22.0–1.26.0
(`DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D`).

### 1.26.0 — previous release

Source: the signed asset published on GitHub for v1.26.0, downloaded again and
checked with `apksigner`, `aapt`, `dexdump` and `unzip`; the local unsigned column
comes from `:app:assembleRelease :app:verifyReleaseApkSize` on the build machine.

| Metric | 1.25.0 signed | 1.26.0 local unsigned | 1.26.0 signed, CI |
| --- | ---: | ---: | ---: |
| APK bytes | 2,985,345 | 1,584,600 | **1,576,408** |
| APK MiB | 2.85 | 1.51 | **1.50** |
| Dex classes | 3,297 | 3,299 | **3,299** |
| APK entries | 113 | 111 | **111** |
| SHA-256 | `1cc8e9fb…68aba082` | `687c7858…b19892a3` | `304c9825…84e934da` |
| Headroom under 3,050,000 | 64,655 | 1,465,400 | **1,473,592** |

The signed APK is 1,408,937 bytes smaller than 1.25.0 and 8,192 bytes smaller than
the local unsigned build; the CI R8 output has the same 3,299 classes and 111
entries, and the difference is in the dex and zip bytes, not in a removed feature.
The complete signed SHA-256 is
`304c9825a0fe9e7834b8b0b9f8219c397c887bd97175b8ac171519df84e934da`. It reports
versionCode **39**, versionName **1.26.0**, and the same certificate as
1.22.0–1.25.0
(`DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D`).

The drop is packaging, not deleted features. `classes.dex` was stored at 2,701,488
bytes in 1.25.0; in the signed 1.26.0 APK it is 2,708,840 bytes of dex deflated to
1,305,137 bytes, a 52 % saving. `resources.arsc` is 180,088 bytes stored. The two
entries removed from the APK are `DebugProbesKt.bin` (1,728 B) and
`kotlin-tooling-metadata.json` (624 B). R8 and `shrinkResources` were already on;
all 71 shipped resources are XML, so there was no bitmap, font or density duplicate
to remove.

### 1.25.0 — previous release

Source: the signed asset published on GitHub for v1.25.0.

### 1.22.0 — baseline

Source: the signed asset published on GitHub.

| Metric | Value |
| --- | ---: |
| APK bytes | 2,941,137 |
| APK MiB | 2.80 |
| Dex classes | 3,275 |
| APK entries | 111 |

### 1.25.0 — details

Source: the signed asset published on GitHub for v1.25.0, downloaded again and
checked with `apksigner`, `aapt`, `dexdump` and `unzip`; the local unsigned column
comes from `:app:assembleRelease :app:verifyReleaseApkSize` on the build machine.

| Metric | 1.24.0 signed | 1.25.0 local unsigned | 1.25.0 signed, CI |
| --- | ---: | ---: | ---: |
| APK bytes | 2,925,689 | 2,976,937 | **2,985,345** |
| APK MiB | 2.79 | 2.84 | **2.85** |
| Dex classes | 3,267 | 3,297 | **3,297** |
| APK entries | 111 | 113 | **113** |
| SHA-256 | `94d5b989…db843dd` | `63abe017…a8a3b4b6` | `1cc8e9fb…68aba082` |
| Headroom under 3,050,000 | 124,311 | 73,063 | **64,655** |

The signed APK is 7,408 bytes larger than the local unsigned build, with the same
3,297 classes and 113 entries. It reports versionCode **38**, versionName
**1.25.0**, and the same certificate as 1.22.0–1.24.0
(`DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D`).
The two extra entries over 1.24.0 are `res/xml/shortcuts.xml` and
`res/xml/file_paths.xml`; the 30 extra classes are the history model/store, the
config share/import path and the new Journal screen. The complete signed SHA-256
is `1cc8e9fba467272f2dd19efa598d2e7ebe7f6d61925cd46522c213bf68aba082`.

### 1.24.0

Source: the signed asset published on GitHub for v1.24.0, downloaded again and
checked with `apksigner`, `aapt`, `dexdump` and `unzip`. The local unsigned
number comes from `:app:assembleRelease :app:verifyReleaseApkSize` on the build
machine.

| Metric | 1.23.0 signed | 1.24.0 local unsigned | 1.24.0 signed, CI |
| --- | ---: | ---: | ---: |
| APK bytes | 2,941,141 | 2,917,497 | **2,925,689** |
| APK MiB | 2.80 | 2.78 | 2.79 |
| Dex classes | 3,277 | 3,267 | **3,267** |
| APK entries | 111 | 111 | **111** |
| SHA-256 | `5c7eeaad…59a278` | — | **`94d5b989…db843dd`** |

The signed APK reports versionCode **37**, versionName **1.24.0**, the same
certificate as 1.22.0 and 1.23.0 (`DB:D2:98:E8:…:57:7D`), and **124,311
bytes** of headroom under the gate. The 10 fewer dex classes come from R8 after
the new accessibility code; no dependency was added. The complete SHA-256 is
`94d5b9892db8fec6d2eabb26f4e52652ef99399531ecc5fa913a5b2e8db843dd`.

### 1.23.0

Source: a clean `:app:assembleRelease :app:verifyReleaseApkSize --no-build-cache`
on the build machine, then `scripts/release-metrics.sh`. The 168 seconds are
wall-clock for that run. The APK is unsigned locally because the release key
exists only in CI.

| Metric | 1.22.0 signed | 1.23.0 local unsigned | 1.23.0 signed, CI |
| --- | ---: | ---: | ---: |
| APK bytes | 2,941,137 | 2,932,949 | 2,941,141 |
| APK MiB | 2.80 | 2.80 | 2.80 |
| Dex classes | 3,275 | 3,277 | 3,277 |
| APK entries | 111 | 111 | 111 |
| Build seconds | — | 168 clean | 16 warm / 124 first run |

The two extra classes are `TweakUndo` and `UndoOutcome`; the four-byte growth is
the code for the extracted undo path. The published APK was downloaded again and
checked: SHA-256 `5c7eeaad…59a278`, version code 36, version name 1.23.0, and the
same certificate as 1.22.0 (`DB:D2:98:E8:…:57:7D`). Its exact SHA-256 and byte
count are in the GitHub release body and in the `release-metrics` artifact. A
build that fails the size gate never reaches a release.

The CI build step is wall-clock around `assembleRelease` only. Run 115 needed
124 s; run 116 needed 16 s because the Gradle cache from the previous run was
warm. The 168 s local figure is a clean build with `--no-build-cache`, so it is
the closest one to a cold machine.

## Cold start

The Macrobenchmark test is not executed here. It needs a phone and it is not a
CI measurement. `docs/PERFORMANCE.md` and the release notes say so; no startup
milliseconds are claimed.
