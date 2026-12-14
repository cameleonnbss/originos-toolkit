# Verify an install over the previous release

This check runs on Florian's computer, with a phone connected over USB. It does
not need Shizuku. It proves that Android accepts the new signed APK as an
**update**, not as a fresh install.

The script:

1. installs the previous release with `adb install -r -d`;
2. reads `versionCode` and `versionName` from `dumpsys package`;
3. installs the new release over it with `adb install -r`;
4. reads the same two values again and fails if they are not the expected ones,
   or if the version code did not increase.

`-r` keeps the app data. `-d` is used only for the first install, so an already
newer build on the phone can be replaced by the older baseline. The script never
uninstalls the app.

## One command

From the repository root, with one authorised phone connected:

```console
$ ./scripts/verify-install.sh --apk ~/Downloads/originos-toolkit-1.27.0-release.apk
```

The script downloads `1.26.0` as the baseline if `--previous` is not given.

Expected end of output:

```text
PASS
  baseline: 39 / 1.26.0
  after:    40 / 1.27.0
  package:  /data/app/.../base.apk

The app was updated with `adb install -r`; it was not uninstalled.
```

## Test 1.21.0 directly

```console
$ ./scripts/verify-install.sh \
    --apk ~/Downloads/originos-toolkit-1.27.0-release.apk \
    --previous ~/Downloads/originos-toolkit-1.21.0-release.apk
```

The baseline line then shows `34 / 1.21.0`. The expected new values stay
`40 / 1.27.0`.

## Requirements

- `adb` on `PATH`, with USB debugging enabled.
- One device in the `device` state. If several are connected, add
  `--serial SERIAL` (see `adb devices`).
- A test phone. The script downgrades and reinstalls the app; use a phone where
  losing the current test data would be acceptable, even though `-r` keeps it.
- About 10 MB of free space for the two APKs and the install.

## If it fails

| Message | What to do |
| --- | --- |
| `expected one authorised device, found 0` | Unlock the phone and accept the USB debugging prompt. |
| `expected one authorised device, found 2` | Add `--serial` with the serial from `adb devices`. |
| `INSTALL_FAILED_VERSION_DOWNGRADE` | The first install lacked `-d`; use the script unchanged. |
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | The installed app has a different signing key. Uninstall it once, then run the script again. This deletes the app data. |
| `versionCode is ... expected ...` | The APK is not the 1.27.0 release, or the version was not bumped. Check the file name and SHA-256 in the release notes. |

This script checks installation and version metadata. It does **not** check
Shizuku, undo, favorites, filters, the launcher shortcuts, the share sheet, an
`ACTION_VIEW` import or the snackbar; those are covered by the JVM tests in CI,
and the system surfaces that need a phone are listed in the release notes.
