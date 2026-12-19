<div align="center">

# OriginOS Toolkit

**No-root tweaks, per-app refresh rate, debloat and a curated no-root tool index —
for Vivo / iQOO phones running OriginOS (FuntouchOS works too).**

[![Android](https://github.com/cameleonnbss/originos-toolkit/actions/workflows/android.yml/badge.svg)](https://github.com/cameleonnbss/originos-toolkit/actions/workflows/android.yml)
[![CLI & catalog](https://github.com/cameleonnbss/originos-toolkit/actions/workflows/cli.yml/badge.svg)](https://github.com/cameleonnbss/originos-toolkit/actions/workflows/cli.yml)
[![Release](https://img.shields.io/github/v/release/cameleonnbss/originos-toolkit?include_prereleases&sort=semver)](https://github.com/cameleonnbss/originos-toolkit/releases)
[![License: MIT](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)
![No root](https://img.shields.io/badge/root-not%20required-brightgreen)
![No telemetry](https://img.shields.io/badge/telemetry-none-brightgreen)
![Platform](https://img.shields.io/badge/Android-10%2B%20(API%2029%2B)-informational)

[Features](#features) · [Quick start](#quick-start) · [No-root setup](#no-root-setup-in-5-minutes) ·
[The revert guarantee](#the-revert-guarantee) · [CLI](#command-line) · [Catalog format](#catalog-format) ·
[Build](#build-from-source) · [FAQ](docs/FAQ.md) · [Awesome list](docs/AWESOME-ORIGINOS.md) ·
[The look](docs/ORIGINOS-LOOK.md) · [Icon and splash](docs/BRAND.md) · [Data sources](docs/DATA-SOURCES.md) · [Accessibility](docs/ACCESSIBILITY.md) · [Layout checks](docs/LAYOUT-CHECKS.md) · [Proven without a phone](docs/PROVEN-WITHOUT-A-PHONE.md)

</div>

---

## What this is

OriginOS hides a lot of behaviour behind a whitelist. The panel does 144 Hz, but your
game is clamped to 60. Wi-Fi keeps scanning for location in the background. The Vivo
browser and its push notifications run whether you asked for them or not. The settings
that control all of this exist — they are just not exposed, and the usual way to reach
them is root.

**OriginOS Toolkit reaches them without root.** Every change goes through
[Shizuku](https://github.com/RikkaApps/Shizuku), which runs commands as the `shell` user —
the same identity `adb shell` gives you. That is *less* privileged than root: it cannot
read `/data/data`, cannot mount filesystems, and cannot touch verified boot.

Three things make it more than a wrapper around `settings put`:

1. **Nothing is written before its previous value is read and stored.** Reverting restores
   the exact state — including "this key did not exist before".
2. **The catalog is data, not code.** 42 tweaks, 6 profiles and 35 curated tools live in
   [`catalog/*.json`](catalog/), shared verbatim by the Android app and the CLI, and linted
   in CI. A tweak without a documented inverse fails the build.
3. **There is no telemetry.** The app has one network permission, `INTERNET`, and one call
   that uses it: the update check. It reads the latest GitHub release tag once when the app
   opens, so a small banner can appear on Home, and again when you tap **Check for updates**.
   No analytics, no account, no background service.

> **You do not need a computer after setup.** Shizuku can be started from Android's own
> wireless debugging — no ADB, no cable, no root.

---

## Features

### Per-app refresh rate — the headline feature
OriginOS decides for you which apps may run above 60/90 Hz. This watcher decides instead:
pick a rate per app (or a default for everything), and it pins `peak_refresh_rate` /
`min_refresh_rate` while that app is in the foreground, restoring your original values the
moment you leave it. Rates are read from the panel itself, so 120/144/165 Hz all work on
whichever device you have. With the screen off the watcher rests and gives your originals
back, so the lock screen never inherits a rate picked for a game; opening the app restarts
the watcher if Android stopped it.

### 42 reversible tweaks across 8 categories
| Category | What is in it |
| --- | --- |
| **Display & refresh rate** | Force max refresh rate, refresh-rate overlay, dark mode, animation speed, rotation lock, font scale, density |
| **Performance & gaming** | GPU rendering, disable window blurs, larger cached-process pool |
| **Battery & power** | Stop Wi-Fi/BT background scanning, disable mobile-data-always-on, App Standby, saver threshold, NFC |
| **Privacy & network** | Ad-tracking opt-out, private DNS with ad blocking, lock-screen notification privacy |
| **Debloat** | Vivo Store/Browser, Vivo analytics, Game Center, Google extras — reversible, per user |
| **Navigation, audio & haptics** | Gesture navigation, extra-wide back gesture, immersive-mode prompts, click sounds, haptics |
| **System & developer** | Developer options, wireless-debugging flag, keep-awake while charging, cache trimming |
| **Experimental** | Fixed performance mode, forced Doze, SurfaceFlinger sampling — flagged, opt-in, unverified |

Full command-level reference: **[docs/TWEAKS.md](docs/TWEAKS.md)** (generated from the catalog).

### Find, favorite, undo

Search folds accents, so `haptique` finds *Retour haptique* and `blur` finds a tweak whose
summary mentions it. One row of filters narrows the list to **Sans Shizuku**, **Favoris**
or **Déjà appliqués**; each filter has its own empty message instead of showing the full
catalog. The star on a row marks a **favori**, kept in `SharedPreferences` and restored at
the next launch, and starred tweaks sort above the rest without losing catalog order inside
each group. After a reversible tweak succeeds, its result dialog offers **Annuler**: the
journal restores the exact previous values and a message names them, including keys that
did not exist before.

**Settings → Shortcuts → Journal** (or long-press the launcher icon) opens the full
modification history: every apply, revert and reapply, newest first, with the date, time,
tweak name, old value and new value. Any row with a recorded inverse has **Annuler cette
modification**, including a row that has since been followed by another change. The log
is append-only and survives a relaunch.

**The safety net.** Just before every apply, the app stores a snapshot of the whole
configuration with its date and the tweak name; the last ten are kept. **Tout restaurer**
at the top of the journal opens that list and puts the complete chosen state back — every
tweak, not one row. The restore is itself journaled and takes its own snapshot, so it can
be inspected and undone. `SafetySnapshotTest` applies three tweaks, restores the snapshot
taken before the first one, checks all three original values and the saved undo snapshot.
The three before/after renders are in
[docs/screenshots/release127](docs/screenshots/release127/).

**Settings → Maintenance** has both **Partager la configuration** and **Restaurer depuis
un fichier**. Sharing writes the JSON through a `FileProvider` and opens Android's share
sheet; it never puts a `file://` path in the intent. A JSON file opened from a file manager
arrives as an `ACTION_VIEW` intent and asks for confirmation before restoring. Its report
separates recognised tweaks, unknown ids and ignored rows.

### Home-screen components
Five tiles ship with the app: a 2×2 refresh-rate switch, a 4×1 *Quick actions* row — cap at
60 Hz, pin at the panel maximum, undo the last change — a 4×2 status tile, a 4×2 shortcuts
tile, and a 4×2 *Notifications & toggles* tile. Every tap goes through the same engine and
the same revert journal as the app, and all five follow the theme you picked.

A sixth, **Tweaks favoris**, is classic `RemoteViews`: it lists three starred tweaks with
**Activé** or **Désactivé**, and one tap applies or reverts that tweak. Tapping the title
opens the app. A favorite that needs a missing grant says **Ouvrir l'appli** instead of
doing nothing. The same layout serves 2×1 and 4×1; below 200 dp the type and padding shrink.
All colours are XML resources with `values-night` variants, so the launcher follows the
system theme even when the app is closed. `FavoritesWidgetTest` proves the model and the
real toggle path; `FavoritesWidgetRemoteViewsTest` applies the tree at both widths and in
night mode. The launcher rendering itself needs a phone.

### Three launcher shortcuts
Long-press the app icon for **Rechercher un tweak**, **Mes favoris** or **Journal**. Search
opens Tweaks with the field focused, Favorites applies the starred filter, and Journal
opens the history. The three entries are static `res/xml/shortcuts.xml` records so they are
available before the app has run once; each one uses a private URI instead of an extra,
because a static shortcut intent cannot carry extras.

### Three looks, one tap away
**Settings opens with a look selector** for *OriginOS* (G2 tiles, hairline plates, large
titles and a vivid blue accent), *Material 3 Expressive* (big tonal shapes, heavy type,
press motion) and *Liquid Glass* (translucent panes that refract the aura behind them).
The choice is written to `Prefs` and applies to the whole activity at once; it survives a
restart. **Sombre automatique** adds a start and end time; outside that window the app is
light, inside it all three looks turn dark, including a window that crosses midnight
(21:00–07:00). The times and the switch are saved and resolved again at every launch and
resume, so the mode follows the clock without a background service. Appearance still
carries the larger preview rows, the light/dark/system choice and
the icon picker. A look changes the colour scheme, the shapes, the panel treatment and the
type scale together — not just the accent, and the launcher icon switches between *Gauge*,
*Prism* and *Hairline* through `activity-alias` components, so the home screen updates
without a reinstall.

The default *Gauge* is a closed white dial with three coral scale ticks and a coral needle
on a cobalt field. It is built as an adaptive foreground/background pair with a monochrome
layer, so the round mask, the squircle mask and a themed-icon launcher all use the same
geometry. The old open rainbow ring with a long needle read as a brush stroke at 48 dp;
a closed ring has no stroke end to suggest one.

*Liquid Glass* is drawn, not faked with a grey fill: each card samples the same light field
the background paints and resamples it through a 1.35× lens, so the glow behind it visibly
bends; a second wider pass is the soft bloom; a hairline of the brand sweep runs along the
rim for dispersion, and a soft specular band drifts across the pane on an eleven-second
loop. It is all brushes — no offscreen buffer, no blur pass, no extra dependency — so it
costs the same as the flat plate it replaces. Home gets a floating glass dock, while
OriginOS and Expressive keep a painted bar.

**Contraste renforcé** (Settings → Appearance → *Legibility*) is a fourth switch
that works with all three looks: pure white or black pages, AAA text at 7:1 or more,
2 dp ink borders, and no aura, glass, shadow or floating dock. Each look keeps its
accent hue, so the switch changes the contrast contract, not the identity. It is
saved with the look, survives a restart and travels in Backup; `HighContrastTest`
measures every text and control pair in both modes, and `HighContrastUiTest` mounts
the real settings switch and theme.

The three looks reach every screen, not only the dashboard: one shared panel draws the
section plates, the hero and the Tweak/Awesome entries, and Home's four-tile quick panel
follows the same shapes. Text roles, the glass fill over every brand hue plus white and
black, and each semantic badge colour are pinned at WCAG AA by JVM tests, so a palette
change that drops a caption to 4.2:1 fails the build instead of shipping. Every row and
tile answers a press with a small spring scale; dialogs scroll and badges wrap on narrow
screens.

### Readable when the font grows
Every screen was rendered at **320 dp and 2× font**, with long French and English strings,
not only eyeballed at the default size. Group rows move their trailing value, badge or
button below the text at 1.15× font (or below 360 dp), so a long value can never squeeze
the title to zero width. Cards are measured at their content height instead of animating
from the old one, choice pills wrap instead of clipping their last option, and console
presets can break inside a long shell token. The rendered proof and the list of what
changed are in **[docs/LAYOUT-CHECKS.md](docs/LAYOUT-CHECKS.md)**.

### Live numbers on Home
Under the hero card, Home shows three live tiles: the battery percentage and whether
the phone is charging, free storage out of the total, and free memory out of the
total. They use only public Android APIs, so they work with or without Shizuku and
refresh on every resume; on a narrow phone or with large text they stack into one
column. `LiveStatusTest` mounts the real screen in French and checks the values,
`DeviceMetrics` converts bytes to GB/Go, and `Release1308ProofTest` records the
tiles in all three looks and in high contrast.

### Read at launch, then suggested
Opening the app re-reads the phone and puts what it found in one card at the top of Home:
an unreadable OriginOS version, a panel advertising a faster mode than the one in use, an
access route that is still closed, and a couple of verified low-risk starting points that
this particular device can actually run. Nothing is applied from there — a suggestion opens
the usual command preview — and each one can be dismissed on its own, by id, so the
recommendation does not come back on the next launch.

### Three languages, not a language switch that does nothing
English, French and Chinese ship complete: every screen, dialog, console label, widget and
notification goes through `stringResource`, so **Settings → Language** changes the whole
interface — including the launcher-provided label of the activity — and not just the tab
names. Policy keys are per file (`strings_dashboard.xml`, `strings_settings_ui.xml`, …) so a
new screen adds one file per locale instead of a merge conflict.

### A console, without the computer
Turn on **Settings → Behaviour → Advanced tools**, then **Settings → Console & developer
options** runs any command through the same shell the
tweaks use — `adb shell ` prefixes accepted — with a transcript and read-only presets
(`getprop`, `settings get`, `wm size`, `pm list packages -3`, `dumpsys SurfaceFlinger
--list`). It also opens Android's own developer-options and app-info screens, which the
system otherwise hides seven taps deep. The command being typed survives a rotation, a
blank command is never sent, and the send controls wait while an action runs.

### A frame-rate lock
Pinning `peak_refresh_rate` and `min_refresh_rate` to the same number is how you cap a
120 Hz panel at 60 for battery, or stop it dipping to 60 mid-game. The **Refresh** tab
offers 60/90/120/144/165, writes through the journal, and reverts to whatever the phone had
— including a key that did not exist. Because `peak_refresh_rate` and `min_refresh_rate`
are private system keys, those writes need Shizuku or adb on modern Android.

### Animation speed, on a slider
The catalog can only carry fixed values, which is why it shipped 0.5× and off and nothing
in between. **Settings → Animation speed** covers the whole range in 0.25× steps up to 1.5×,
reads back the scale the phone is actually using, and writes all three Android scales
(`window_animation_scale`, `transition_animation_scale`, `animator_duration_scale`) through
the same probe → journal → write path as everything else. *Reset to 1×* is therefore a revert
to the value captured on the way in, not a guess at what Android shipped with.

### One-click profiles
`daily-balanced` · `gaming-max` · `battery-max` · `privacy-hardened` · `clean-slate` ·
`smooth-navigation`. No profile bundles a high-risk tweak, and every one can be previewed
command-by-command before it runs.

### Debloat that cannot brick anything
`pm disable-user --user 0`, never `pm uninstall`: the APK stays on the read-only partition,
the data stays put, and re-enabling restores everything. The app shows what is installed,
what is disabled, and what each package does. Package IDs are cross-checked against
[UAD-ng](https://github.com/Universal-Debloater-Alliance/universal-android-debloater-next-generation);
descriptions and risk notes are this project's own. The installed and disabled lists
are sorted by the app name people see, falling back to the package id, and search
covers both; the per-app refresh picker does the same, keeps pinned apps on top, and
keeps its search across a rotation. Both lists show every entry without a dead end:
Debloat opens on 80 rows and **Afficher N de plus** adds the next page until the last
package (the 439-package phone from issue #19 is now browsable in full), and the Refresh
picker opens on 60 apps. A new filter or query starts again at the first page.
**Tout effacer** on the per-app picker asks for confirmation and names how many apps are
affected.
See [`docs/DATA-SOURCES.md`](docs/DATA-SOURCES.md).

### A curated *no-root* index, built in
The **Discover** screen ships the [Awesome OriginOS](docs/AWESOME-ORIGINOS.md) list — 35
tools, each labelled `NO-ROOT`, `ADB`, `SHIZUKU` or `ROOT`, so nobody installs a rooted
Magisk module by accident. The index is cross-checked against
[awesome-shizuku](https://github.com/timschneeb/awesome-shizuku); the provenance and the
share-alike terms are in [`docs/DATA-SOURCES.md`](docs/DATA-SOURCES.md). The index has a
search field that matches names, descriptions, links, access badges and tags, counts the
tools still shown, hides empty sections and says when nothing matches; both the query and
the no-root switch survive a rotation.

### An OriginIsland playground, for the Vivo phones that have one

OriginOS 6 grows an island around the front camera cutout to show a timer, a charge, a
recording — vivo's answer to the Dynamic Island, and something third-party apps can
drive. The **Island** tab posts exactly the `notification.superx.*` extras the
framework resolves into that island: a title, a content line, and one of the six
right-side templates the protocol exposes (rhythm pulse, progress ring, loading
spinner, text + icon, icon + text, capsule), plus the graceful unmount on the way out.

It is a faithful port of the sender CunnyPlayground reverse-engineered on its
`originos-experimental` branch, wire format included, and it degrades honestly: on a
Vivo / iQOO it renders; anywhere else the payload rides an ordinary notification and the
system ignores it. Pick your music and navigation apps and their notifications cast
themselves — progress bars included — or type a payload by hand. The playground keeps the
title, content, template and progress across a rotation; an untouched content still follows
the interface language. Setup is one
notification permission, no Shizuku: **[docs/ORIGINISLAND.md](docs/ORIGINISLAND.md)**
documents the whole protocol and its limits.

### Home-screen components, cut like the system's own

Five *atomic components* — OriginOS's word for a home-screen widget — ship with the app:

- a **2×2 refresh-rate tile** that shows the panel maximum and pins or releases
  `force-max-refresh-rate` with one tap,
- a **4×1 quick-actions row** — cap at 60 Hz, pin at the panel maximum, undo the last change —
  with a status line that reads the journal back,
- a **4×2 status tile** with the model, the Android version, the density, the panel rate, the
  number of applied tweaks and the access level the app is running with, and
- a **4×2 shortcuts tile** with one chip per daily screen: tweaks, island, refresh, debloat, and
- a **4×2 notifications + toggles tile**: the newest notification, a live count, and one-tap
  torch, do not disturb, Wi-Fi and notification-shade switches, all left-aligned.

The refresh tile and the quick-actions row are a second door into the same engine, not a
shortcut around it: a change is read, journalled and only then written, exactly as in the app,
so a tap on the home screen reverts from **Settings → Revert journal** like anything else. All
all six are `RemoteViews` — no Glance, no extra dependency — and none asks for a runtime
permission. The notifications tile needs the same one-time notification access the Island tab
uses to read a notification line, its do-not-disturb switch opens the standard special-access
screen until that grant is given, and Wi-Fi toggles through Shizuku when it is up (otherwise
the chip opens Android's own Wi-Fi panel). Widgets still read only what an unprivileged app can
read, so a tile never makes Shizuku wake up just to draw a label. The shortcuts tile reads
nothing at all, so it can never show a stale number.

They are shaped the way the system shapes its own components, which is measured rather than
copied by eye: see **[docs/ORIGINOS-LOOK.md](docs/ORIGINOS-LOOK.md)** for the plates, the pixel
measurements, and the one part of the look a widget cannot have (a `RemoteViews` panel carries
a shape drawable, never a path, so its corner is circular where the app's is G2).

### Works without Shizuku

7 of the 42 tweaks never need the `shell` user. They write *public* keys in the `system`
settings namespace, which an ordinary app may write as soon as you grant *modify system
settings* — one switch in Android Settings, nothing else to install:
*24-hour clock*, *Lock rotation*, *Font scale*, *Screen timeout*, *Adaptive brightness*,
*Touch and lock sounds* and *Haptic feedback*.

They apply and revert like any other tweak, they are journalled the same way, and the
**Tweaks** screen has a *Works without Shizuku* filter that shows exactly this set.
Android refuses every other `system` key from a non-privileged app, even after that grant:
private keys such as `peak_refresh_rate`, `min_refresh_rate`, `show_refresh_rate`,
`show_touches` and `status_bar_show_battery_percent` need the shell user, so forcing the
refresh rate, the refresh-rate overlay, the battery percentage and show-taps require
[Shizuku](https://github.com/RikkaApps/Shizuku) on the phone or adb from a computer, like
debloat, phone config and display density.

### An honest FPS overlay
A floating readout that does not lie about what it measures. The number comes from
`SurfaceFlinger`'s own present timestamps for the app in front — the real frame rate, plus a
**1% low** — not from counting vsync callbacks and calling the result "fps". When the shell
user is not available it shows the panel refresh rate and says so, instead of inventing a
frame rate it cannot see.

### A revert journal, and a panic button
Everything applied is listed in **Settings → Revert journal** with the exact inverse that was
captured before the change. **Panic reset** restores factory display density and window size
first, then replays the whole journal backwards — reachable even if a bad density made the
UI awkward.

### A backup you can keep
**Settings → Maintenance → Backup** writes your choices, the per-app refresh rates and the
revert journal into one JSON file, through Android's own save dialog — no storage permission,
nothing uploaded. **Restore** reads it back after a wipe or a reinstall: settings named in the
file replace the current ones, app rates are merged, and journal rows are appended when they
are not already there. Nothing is deleted, and the journal is what lets **Revert** keep working
afterwards.

The file is versioned (`format: originos-toolkit-backup`, `version: 1`). A file from an older
build is read tolerantly: a section it does not carry stays untouched. A file written by a
newer build is refused whole instead of half-applied.

### One tap for favorite 1
A **quick-settings tile** applies or reverts the first starred tweak without opening the app.
It shows **Activé** / **Désactivé** from the real journal, names the tweak, and its TalkBack
label says both the state and the next tap. If no favorite can run, the tile opens the app
instead of pretending it can apply something. After **Tout restaurer**, a notification names
the restored tweaks and its **Annuler la restauration** action puts the pre-restore state back
from the saved **Avant Tout restaurer** snapshot.

### A diagnostic report and a diagnostic page
**Settings → Maintenance → Diagnostic du helper** opens the live page: Shizuku connected or
not, its version and start method, every permission the app uses, the app and Android
versions, a **Reconnecter Shizuku** retry and **Copier le rapport**. The copy is one plain-text
report for a GitHub issue: the phone model, the Android, OriginOS and app versions, every
access grant and the shell helper's state, the current settings and per-app rates, and the
revert journal with its inverse commands.

It reads as answers even when nothing is wrong — `granted`, `not running`, `none`, `not
pinned` — so an issue never starts with blank sections. And it is built to leave the phone:
no account, serial number, Android ID, IP address, notification content or build fingerprint,
and no free-text journal note. App package names appear where they are the setting being
reported, in the per-app rates and the journaled steps; the row says to review the report
before pasting it. The report itself is English on purpose, so every report in the issue
tracker reads the same.

### A shell helper that gets a full cold start
A command now waits 8 s for Shizuku's asynchronous helper bind — the same budget as an
explicit restart — instead of 2.5 s. The wait stops at once when a bind returns without a
binder, a failed restart records its reason and releases the stuck bind, and after a failed
command Home shows the reason with **Redémarrer l'assistant shell** immediately (issue #12).
`ShizukuHelperTest` drives the real client with a fake bind and `HelperRecoveryUiTest` taps
the Home link.

### An update check with no surprises
At most once per launch, Home reads the latest GitHub release and compares its tag with the
installed version. A newer one adds a discreet banner with **Ouvrir**; an offline phone sees
nothing. **Settings → About → Check for updates** runs the same read on a tap and shows the
outcome. It is the only network call in the app: it sends no device data, and "no network"
is a sentence instead of a spinner.

### Built to be poked at
Every list is searchable, and every search box clears in one tap. Tabs cross-fade rather than
cut, results arrive as snackbars you can ignore instead of dialogs you must dismiss, and an
action that is already running refuses a second tap rather than sending two commands racing at
the same shell.

---

## Quick start

### The app

1. Grab the APK from [Releases](https://github.com/cameleonnbss/originos-toolkit/releases)
   (`originos-toolkit-*-release.apk` is signed and installs directly).
2. On **Home → Access**, tap **Grant modify system settings**. That is the whole setup for the
   7 Shizuku-free tweaks (24-hour clock, rotation lock, font scale, screen timeout, adaptive
   brightness, touch sounds and haptics).
3. Optional, for everything else: install and start [Shizuku](https://github.com/RikkaApps/Shizuku),
   then grant this app the Shizuku permission.
4. Follow **Premiers pas** once: it shows the helper, the permission and a first tweak, each with its real state.
5. Open the **Tweaks** tab, read the compatibility line, hit **Commands** on anything you are unsure about, then **Apply**.

The **Home** tab tells you exactly what it detected: model, OriginOS build, current density
and the refresh rate in use right now.

### Updating from 1.15.0 through 1.35.0

1.35.0 installs over the earlier builds. Android accepts the update because every APK
carries the same signing key and the version code goes up:

| APK | versionCode | versionName | Certificate SHA-256 |
| --- | --- | --- | --- |
| 1.15.0 | 27 | 1.15.0 | `DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D` |
| 1.16.0 | 28 | 1.16.0 | `DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D` |
| 1.16.1 | 29 | 1.16.1 | `DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D` |
| 1.17.0 | 30 | 1.17.0 | `DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D` |
| 1.18.0 | 31 | 1.18.0 | `DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D` |
| 1.19.0 | 32 | 1.19.0 | `DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D` |
| 1.20.0 | 33 | 1.20.0 | `DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D` |
| 1.21.0 | 34 | 1.21.0 | `DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D` |
| 1.22.0 | 35 | 1.22.0 | `DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D` |
| 1.23.0 | 36 | 1.23.0 | `DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D` |
| 1.24.0 | 37 | 1.24.0 | `DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D` |
| 1.25.0 | 38 | 1.25.0 | `DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D` |
| 1.26.0 | 39 | 1.26.0 | `DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D` |
| 1.27.0 | 40 | 1.27.0 | `DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D` |
| 1.28.0 | 41 | 1.28.0 | `DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D` |
| 1.29.0 | 42 | 1.29.0 | `DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D` |
| 1.30.0 | 43 | 1.30.0 | `DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D` |
| 1.30.1 | 44 | 1.30.1 | `DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D` |
| 1.30.2 | 45 | 1.30.2 | `DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D` |
| 1.30.3 | 46 | 1.30.3 | `DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D` |
| 1.30.4 | 47 | 1.30.4 | `DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D` |
| 1.30.5 | 48 | 1.30.5 | `DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D` |
| 1.30.6 | 49 | 1.30.6 | `DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D` |
| 1.30.7 | 50 | 1.30.7 | `DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D` |
| 1.30.8 | 51 | 1.30.8 | `DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D` |
| 1.30.9 | 52 | 1.30.9 | `DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D` |
| 1.31.0 | 53 | 1.31.0 | `DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D` |
| 1.32.0 | 54 | 1.32.0 | `DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D` |
| 1.33.0 | 55 | 1.33.0 | `DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D` |
| 1.34.0 | 56 | 1.34.0 | `DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D` |
| 1.35.0 | 57 | 1.35.0 | `DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D` |

The published 1.34.0 release APK is **1,713,952 bytes** with SHA-256
`421689b2de7f01b92aa0855c45858e6de1965376d2f32c0893e31316f7d28561`.
It keeps the profile export and import reports, the backup restore and
emergency rollback confirmations, and the launcher icon result line across a
recreation, and proves the 1.33.0 → 1.34.0 upgrade plus the issue #19 row-band
test on the CI emulator.

This was checked with `apksigner verify --print-certs` and `aapt dump badging` on the
published release APKs. The version code is higher and the certificate is identical, so the
package manager will replace the old app instead of refusing the install. Keeping the app's
settings, console history and look across that replacement is expected from Android's normal
upgrade behaviour. This release does **not** claim a phone test: run the exact install check
below on the test phone. Export a backup in Settings → About before updating if the data matters.

```console
$ ./scripts/verify-install.sh --apk ~/Downloads/originos-toolkit-1.35.0-release.apk
```

The script installs 1.34.0, then 1.35.0 over it with `adb install -r`, and checks the version
code and name. See **[docs/VERIFY-INSTALL.md](docs/VERIFY-INSTALL.md)**. The on-phone manual
walkthrough remains **[docs/VERIFIER.md](docs/VERIFIER.md)** (in French).

If Android refuses anyway, it is not the key: report the exact message. Do not uninstall the
old app first, because that deletes its data.

### The command line

```console
$ pip install -e cli/          # or run it with PYTHONPATH=cli python -m originos_toolkit
$ originos-toolkit doctor      # checks adb, device, Shizuku, shell access
$ originos-toolkit catalog --no-shizuku   # what works without Shizuku: 7 of 42
$ originos-toolkit apply force-max-refresh-rate --dry-run
$ originos-toolkit apply gaming-max
$ originos-toolkit revert --all
```

No Shizuku and no phone? Everything still works as a generator:

```console
$ originos-toolkit export gaming-max --format sh -o apply-gaming.sh
$ originos-toolkit show force-max-refresh-rate --commands
```

---

## No-root setup in 5 minutes

The short version — the full walkthrough with screenshots of the Android menus is in
**[docs/NO-ROOT-SETUP.md](docs/NO-ROOT-SETUP.md)**.

**Option A — no computer at all (Android 11+)**

1. Settings → About phone → tap *Build number* 7 times to unlock Developer options.
2. Developer options → **Wireless debugging** → on.
3. Install Shizuku, open it, choose **Start via Wireless debugging**, and follow its pairing
   prompt (it opens the pairing dialog for you).
4. Back in OriginOS Toolkit, tap **Grant access**.

**Option B — one-time ADB from a computer**

```console
$ adb shell sh /storage/emulated/0/Android/data/moe.shizuku.privileged.api/start.sh
```

Either way, Shizuku has to be restarted after a reboot; the app tells you when it is not
running instead of failing silently.

---

## The revert guarantee

This is the part worth reading before you trust the app with your phone.

```
1. read     settings get system peak_refresh_rate     →  "60.0"
2. journal  {"tweakId": "force-max-refresh-rate",
             "inverse": [{"op":"settings_put", ... "value":"60.0"}]}      ← written to disk
3. write    settings put system peak_refresh_rate 144.0                 ← only now
```

Because the inverse is persisted **before** the first write, a revert is exact even if:

- the phone reboots between applying and reverting;
- the app is killed, updated or reinstalled;
- **the catalog later changes what the tweak does** — the journal wins, not the catalog.

And when undoing would be wrong, the engine refuses. If a package was already disabled
before you touched it, reverting the debloat bundle leaves it disabled rather than
"helpfully" re-enabling something you had deliberately turned off. The same goes for
overlays, and for settings keys that did not exist before — those are deleted again rather
than set to a made-up default.

Both engines (Python and Kotlin) implement this identically, and both are tested for it:

```console
$ cd cli && python -m unittest discover -s tests -t .    # 156 tests
$ ./gradlew testDebugUnitTest                            # the same invariants in Kotlin
```

---

## Safety model

| Guarantee | How it is enforced |
| --- | --- |
| No root, ever | Only Shizuku's `shell` identity is used; there is no `su` call anywhere in the tree |
| No over-broad settings access | `WRITE_SETTINGS` reaches only the public keys of the `system` namespace. Private system keys, `Settings.Secure` and `Settings.Global` remain out of reach and go through Shizuku instead. `WRITE_SECURE_SETTINGS` is not requested at all |
| No lying numbers | The FPS overlay reads SurfaceFlinger present timestamps, and falls back to reporting the refresh rate by name when it cannot see frames |
| No silent privilege growth | CI fails if a new `uses-permission` appears that is not listed in [docs/PERMISSIONS.md](docs/PERMISSIONS.md) |
| No telemetry | No analytics, no account, no background service. `INTERNET` exists only for the update check: once per launch and on the About tap. |
| No fake tweaks | Tweaks that are not verified on real hardware are marked `UNVERIFIED` and kept in an opt-in category |
| No data loss | Debloat disables packages; it never uninstalls them |
| No permanent modification | Nothing writes to `/system`, `/vendor` or the boot image |

What it cannot protect you from, and what is explicitly out of scope, is documented in
[SECURITY.md](SECURITY.md).

---

## Command line

The CLI is the reference implementation of the engine: no dependencies beyond Python 3.9+
and an `adb` binary.

| Command | What it does |
| --- | --- |
| `doctor` | Checks adb, the device, Shizuku and shell access |
| `info` | Model, OriginOS build, density, resolution, refresh-rate settings |
| `catalog` | Lists every tweak (`--category`, `--risk`, `--json`, `--no-shizuku`) |
| `show <id>` | Full description; `--commands` prints the exact ADB lines |
| `profiles` | Lists the six bundles |
| `apply <id…>` | Applies tweaks and/or profiles (`--dry-run`, `--yes`, `--force`, `--allow-experimental`) |
| `revert <id…>` | Restores from the journal (`--all`, `--dry-run`) |
| `status` | Shows which tweaks look applied on the device |
| `debloat` | Inspects and disables/re-enables OEM packages |
| `awesome` | Browses the curated list (`--section`, `--json`, `--root-only`) |
| `export <id…>` | Writes a standalone `sh`/`ps1` ADB script |
| `lint` | Validates the catalog (what CI runs) |

Details and environment variables: [`cli/README.md`](cli/README.md).

---

## Catalog format

A tweak is data. This is the whole of one:

```json
{
  "id": "force-max-refresh-rate",
  "name": "Force maximum refresh rate (120 / 144 / 165 Hz)",
  "category": "display",
  "risk": "low",
  "requires": "shizuku",
  "verified": true,
  "originOs": ["originos4", "originos5", "originos6"],
  "summary": "Pins Android's peak and minimum refresh rate to the panel maximum…",
  "details": "OriginOS ships a per-app high-refresh whitelist…",
  "actions": [
    { "op": "settings_put", "ns": "system", "key": "peak_refresh_rate", "value": "144.0" },
    { "op": "settings_put", "ns": "system", "key": "min_refresh_rate", "value": "144.0" }
  ]
}
```

There is no `revert` field because the engine derives one: it reads the previous value of
every key first and rebuilds the inverse from that. Ops that *cannot* be inverted
(`shell`, `cmd`) must either declare an explicit `revert` array or set
`"reversible": false` — and `originos-toolkit lint` rejects the catalog otherwise.

Adding a tweak means editing JSON, running `lint`, and regenerating the docs:

```console
$ python -m originos_toolkit.cli lint          # from cli/, or PYTHONPATH=cli
$ python scripts/generate_docs.py
$ cd cli && python -m unittest discover -s tests -t .
```

The documented op set, the auto-inverse rules and the risk levels are described in
[docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

---

## Repository layout

```
catalog/            tweaks.json · profiles.json · awesome.json   ← single source of truth
app/                Android app (Kotlin, Jetpack Compose, Shizuku)
  core/             models, catalog parser, op layer, engine, journal, backup
  service/          per-app refresh watcher, FPS overlay
  ui/               Compose screens and view model
  src/test/         JVM tests mirroring the Python suite
cli/                Python CLI (stdlib only) + 155 unit tests
docs/               TWEAKS.md · AWESOME-ORIGINOS.md · NO-ROOT-SETUP.md · ARCHITECTURE.md ·
                    ORIGINOS-LOOK.md · …
scripts/            generate_docs.py — keeps the docs honest; design-probe.html — the
                    corner measurements behind docs/ORIGINOS-LOOK.md
.github/workflows/  Android build/test/lint/release · catalog + CLI tests
```

The catalog is wired into the APK through Gradle's `assets.srcDirs`, so the app and the CLI
read the same bytes. There is exactly one copy of every definition.

---

## Build from source

```console
$ git clone https://github.com/cameleonnbss/originos-toolkit
$ cd originos-toolkit
$ ./gradlew assembleDebug        # or open the folder in Android Studio
$ adb install app/build/outputs/apk/debug/app-debug.apk
```

Requirements: JDK 17 and Android SDK 35 — the SDK Manager can install the platform, and
Gradle itself comes from the committed wrapper, so there is nothing else to set up.

> **A note on release builds.** `ShellBinder` is instantiated by Shizuku *by name*, from the
> installed package. `app/proguard-rules.pro` keeps the class and both of its constructors;
> if you add a field or a constructor Shizuku has to reach, add it there too. A renamed
> helper fails only at runtime, on a device, with no build error to warn you.

> **Windows:** build from a path that is pure ASCII and free of spaces. Gradle passes its test
> worker classpath through an `@argfile`, and a non-ASCII character anywhere in that path (an
> accented user name, for instance) makes every test worker die with
> `ClassNotFoundException: GradleWorkerMain`. See [CONTRIBUTING.md](CONTRIBUTING.md#troubleshooting-the-local-build).

Run everything CI runs:

```console
$ python scripts/generate_docs.py --check
$ cd cli && python -m unittest discover -s tests -t . -v
$ cd .. && ./gradlew testDebugUnitTest lint assembleDebug
```

The cold-start number needs a real phone, not an emulator: `:benchmark` is a separate
macrobenchmark APK with `StartupTimingMetric` and `StartupMode.COLD`. It force-stops the
app between iterations and prints the first-frame time for the release-like `benchmark`
variant (release shrinking, debug signature).

```console
$ ./gradlew :benchmark:connectedBenchmarkAndroidTest   # phone attached, API 29+
```

CI can still gate the download size and report the measurable build facts:

```console
$ ./gradlew :app:verifyReleaseApkSize
$ ./scripts/release-metrics.sh
```

The size budget, the class count and the real build-time results are in
**[docs/RELEASE-METRICS.md](docs/RELEASE-METRICS.md)**. The exact list of what the JVM
tests prove, and what they do not, is in **[docs/PROVEN-WITHOUT-A-PHONE.md](docs/PROVEN-WITHOUT-A-PHONE.md)**.

---

## Release signing

The release APK is signed in CI with a project key. The keystore and its passwords are
GitHub Actions secrets; they are never in the repository, and `.gitignore` refuses `*.jks`
and `*.keystore`.

| Secret | What it holds |
| --- | --- |
| `RELEASE_KEYSTORE_BASE64` | the PKCS#12 keystore, base64-encoded: `base64 -w0 release.jks` |
| `RELEASE_KEYSTORE_PASSWORD` | the store password |
| `RELEASE_KEY_ALIAS` | `originos` |
| `RELEASE_KEY_PASSWORD` | the key password (the store password, for PKCS#12) |

If one is missing, the workflow stops before the build and names it. It never publishes an
unsigned APK: `apksigner verify` runs on the release APK before the artifact is uploaded and
again before the release is created.

### Sign a release locally

```console
$ keytool -genkeypair -keystore release.jks -alias originos \
    -keyalg RSA -keysize 4096 -validity 10000 -storetype PKCS12
$ export RELEASE_KEYSTORE_PATH="$PWD/release.jks"
$ export RELEASE_KEYSTORE_PASSWORD='…'
$ export RELEASE_KEY_ALIAS=originos
$ export RELEASE_KEY_PASSWORD='…'
$ ./gradlew assembleRelease
$ "$ANDROID_HOME/build-tools/35.0.0/apksigner" verify --print-certs \
    app/build/outputs/apk/release/app-release.apk
```

Keep an offline backup of the keystore and its passwords. GitHub secrets cannot be read
back. If the key is lost, a new key is a new app identity: Android refuses to update an
installed app with an APK signed by a different key, so users must uninstall first.

---

## Credits

This project exists because of work other people published first. The
[Awesome OriginOS](docs/AWESOME-ORIGINOS.md) list gives each of them a proper entry; the
ones that shaped the design are:

- **[RikkaApps/Shizuku](https://github.com/RikkaApps/Shizuku)** — the entire no-root ecosystem
  rests on it.
- **[ewfawfasdf/VivoIQOO144FPSUnlocker](https://github.com/ewfawfasdf/VivoIQOO144FPSUnlocker)**
  — the proof that the 144 Hz whitelist is reachable without root.
- **[Astreas-Core/otweak](https://github.com/Astreas-Core/otweak)** — a clean example of
  layering ADB commands behind a Kotlin UI.
- **[0x192/universal-android-debloater](https://github.com/0x192/universal-android-debloater)**
  and **[MuntashirAkon/AppManager](https://github.com/MuntashirAkon/AppManager)** — the
  benchmark for safe, reversible package management.
- **[timschneeb/awesome-shizuku](https://github.com/timschneeb/awesome-shizuku)** — the map of
  what Shizuku can do.

---

## Contributing

Bug reports with a `logcat` and your OriginOS build are the most valuable thing you can
send. Tweaks must arrive with a documented inverse and a targeted device to test on — see
[CONTRIBUTING.md](CONTRIBUTING.md) and the [Code of Conduct](CODE_OF_CONDUCT.md).

## License

[MIT](LICENSE). Not affiliated with Vivo, iQOO, OriginOS or FuntouchOS.

**Tweaks change device behaviour.** Everything here is reversible and nothing requires root,
but you are responsible for your own phone: read the `details` on a tweak, use
`--dry-run`/`Commands` first, and start with a profile rather than the whole catalog.
