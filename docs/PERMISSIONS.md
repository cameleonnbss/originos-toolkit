# Permissions

This is the complete permission set of the Android app. It is **locked**: the CI workflow
`.github/workflows/android.yml` greps `AndroidManifest.xml` and fails the build if a new
`uses-permission` appears that is not listed here. That is how
[SECURITY.md](../SECURITY.md) keeps its promise that privilege never grows silently.

| Permission | Why it exists | Used by | Optional? |
| --- | --- | --- | --- |
| `android.permission.INTERNET` | Read the latest GitHub release once per launch (for the Home banner), and again when the user taps *Check for updates* in Settings → About. It sends no device data. | `UpdateChecker`, `ToolkitViewModel` | Yes — a failed read stays silent and the rest of the app works offline |
| `android.permission.SYSTEM_ALERT_WINDOW` | Draw the floating frame-rate readout over other apps. | `FpsOverlayService` | Yes — the overlay switch prompts for it and does nothing until granted |
| `android.permission.WRITE_SETTINGS` | Write the public keys of the `system` settings namespace in-process, which is what makes the toolkit work **without Shizuku**: 7 tweaks (24-hour clock, rotation lock, font scale, timeout, sounds, haptics, adaptive brightness) live there. Android still refuses private keys such as `peak_refresh_rate` or `show_touches` to an ordinary app; those need Shizuku. | `SettingsShell` | Yes — only the no-Shizuku path needs it, and it is off until you tap *Grant modify system settings* |
| `android.permission.PACKAGE_USAGE_STATS` | Know which app is in the foreground, so per-app refresh profiles know what to apply. | `PerAppRefreshService` | Yes — only the per-app watcher needs it |
| `android.permission.QUERY_ALL_PACKAGES` | Show the real package list in the debloat screen and the per-app picker. | `DebloatScreen`, `RefreshScreen` | No, but it grants no privilege: any app can list packages it can see, this just removes the API 30+ visibility filter |
| `android.permission.FOREGROUND_SERVICE` | Keep the overlay and the refresh watcher alive while you use other apps. | both services | Structural |
| `android.permission.FOREGROUND_SERVICE_SPECIAL_USE` | Android 14+ requires a declared type for these two services. | both services | Structural |
| `android.permission.POST_NOTIFICATIONS` | Show the foreground-service notification on Android 13+, and the "restored" notice with **Annuler la restauration**. | both services, `RestoreNotification` | Yes — the services and the restore still work; only the notice is missing |
| `android.permission.ACCESS_NOTIFICATION_POLICY` | Turn do not disturb on and off from the notifications tile. | `Toggles` | Yes — that chip opens the system grant screen until it is allowed |
| `android.permission.ACCESS_WIFI_STATE` | Read whether Wi-Fi is on, so the tile can draw the real state instead of guessing. | `Toggles` | No, but it is install-time and read-only |
| `android.permission.EXPAND_STATUS_BAR` | Open the notification shade from the tile, which is what a notifications tile is for. | `Toggles` | No, but it is install-time and asks for no dialog |
| `moe.shizuku.manager.permission.API_V23` | Speak to Shizuku's binder API. | `ShizukuShell` | Required for any tweak |
| notification access (user grant, not a `uses-permission`) | Read the notifications of the apps the user picked on the Island tab, to re-post them as island casts. The listener service requires `android.permission.BIND_NOTIFICATION_LISTENER_SERVICE`, which only the system can hold. | `IslandCastListener` | Yes — everything else works without it; the grant is requested from the Island tab |

## Permissions that are deliberately **not** requested

| Not requested | Consequence |
| --- | --- |
| `android.permission.ACCESS_NETWORK_STATE` | Nothing to report: the update check catches the connection failure itself. |
| `android.permission.READ_EXTERNAL_STORAGE`, `WRITE_EXTERNAL_STORAGE` | The app only writes to its own `SharedPreferences`. |
| `android.permission.REQUEST_INSTALL_PACKAGES` | It never installs anything. |
| `android.permission.WRITE_SECURE_SETTINGS` | This is the one that would matter, and it is absent. `WRITE_SETTINGS` (which *is* requested) reaches only the public keys of the `system` namespace; private system keys, `Settings.Secure` and `Settings.Global` remain out of reach. So the app can change rotation, font scale or screen timeout, but not private or secure state — everything that does need those goes through Shizuku's mediated binder instead. |
| `android.permission.REBOOT`, `android.permission.MOUNT_*`, … | Nothing here reboots or remounts anything. |
| `android.permission.RECEIVE_BOOT_COMPLETED` | Nothing auto-starts. You decide when a service runs. |

## Adding a permission

1. Justify it in the pull request against the table above.
2. Add the row to this file.
3. Add the permission name to the `allowed` regex in `.github/workflows/android.yml`.

A pull request that adds a permission without all three will fail CI, on purpose.
