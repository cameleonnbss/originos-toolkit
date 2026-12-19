# Large-font layout checks

This page records the layout bug that shipped before 1.12.0, the root fix, and the
renders that prove it at **320 dp and 2× font**. The renders are made with Paparazzi
from the same Composables the app uses; they are not mock-ups.

## The cause

`GroupRow` is the unit most screens are built from. It laid out its trailing value,
badge or button as an **unweighted child of a `Row`**, next to a weighted text column.
Compose measures unweighted children first. At a large font, a long button or a value
such as "144 Hz" could take the whole row width and leave the text column at **0 dp**.
The title and description had no line box to grow into, and the next row was measured
at the collapsed height — so their drawing overlapped.

Two more things made it look worse:

- `SectionGroup` animated its height with `animateContentSize`. For 220 ms the card kept
  its old height while its content grew, which put later cards on top of the content.
- The old list entrance (`AppearIn`) offset the drawing during a slide. It did not move
  the next item while the slide was in progress.

## The fix

- `GroupRow` moves the trailing control onto its **own line below the text** at
  `fontScale >= 1.15` or below 360 dp. Above that, the trailing box is capped at 132 dp
  and aligned to the top. The text column keeps the full width, and every row is measured
  at its real height.
- `SectionGroup` and `PanelCard` no longer animate their height. The old `AppearIn`
  entrance was removed; Discover entries are present on the first frame.
- The quick panel becomes 2×2 below 340 dp or at 1.15× font; the bottom navigation hides
  its labels at 1.3×; the hero lockup stacks at 1.3×.
- Choice pills (`PillRow`) wrap instead of scrolling. At 2× font the last refresh option
  was half outside the card.
- Console presets get a zero-width break after `.`, `_`, `/` and `-`; the executed command
  is unchanged.
- Buttons that used to share a row with a text field or a label now stack or use
  `FlowRow`. The frequency dialog scrolls.

## Renders

All renders use `Paparazzi`, a Pixel 5 frame with `density = 160`, `screenWidth = 320`,
`fontScale = 2f`, and the OriginOS light theme, unless a section says otherwise. The output
image is scaled down by layoutlib; the layout itself is 320 dp wide.

### Dashboard, suggestions and quick panel

![Dashboard at 320 dp and 2x font](screenshots/dashboard-320-2x.png)

![The suggestions card at 320 dp and 2x font](screenshots/suggestions-320-2x.png)

![The quick panel at 320 dp and 2x font](screenshots/quick-panel-320-2x.png)

The suggestions card is the one from the report: every description now has room, and the
dismiss button sits on its own line instead of on top of the action.

### Long grouped rows

![Long rows at 320 dp and 2x font](screenshots/long-text-rows-320-2x.png)

`Fréquence`, `Fréquence max`, `Blocage des réglages` and an access row, with the exact
long strings that used to collide. No row shares a baseline or a coordinate with another.

### Refresh, console, settings

![Refresh at 320 dp and 2x font](screenshots/refresh-320-2x.png)

All six refresh choices are visible: the pills wrap instead of clipping 144 Hz.

![Console at 320 dp and 2x font](screenshots/console-320-2x.png)

The placeholder is one ellipsised line, and the preset commands wrap at separators rather
than being cut on both sides.

![Settings at 320 dp and 2x font](screenshots/settings-320-2x.png)

The look selector is the first card: OriginOS, Expressive and Liquid Glass all fit at 2×
font.

### Tweaks, debloat, Discover, Island

![Tweaks at 320 dp and 2x font](screenshots/tweaks-320-2x.png)

![Debloat at 320 dp and 2x font](screenshots/debloat-320-2x.png)

![Discover at 320 dp and 2x font](screenshots/awesome-320-2x.png)

![OriginIsland at 320 dp and 2x font](screenshots/origin-island-320-2x.png)

These four screens are included because they carry the longest labels: category names,
package descriptions, tool descriptions and template names.

### Launcher icon

The icon has its own page now: [`BRAND.md`](BRAND.md). It shows the gauge in a circle, a
rounded square and a squircle at 108 and 48 dp, the monochrome layer under two wallpaper
tints, the notification silhouette and the splash composition.

![The gauge in three masks](screenshots/brand/icon-masks.png)

## 1.19.0: help links, Shizuku states and the 200 % font pass

The new screens were rendered at 320 dp / 2× font and inspected one by one. Two old
clippings were reproduced and fixed in the same pass:

- An `InlineLink` was a centred `TextButton`. A long label inside a weighted row was
  measured at its narrowest and its first letter was cut (`Help` drew as `elp`). It is now a
  full-width clickable box with a 48 dp target, so the sentence wraps on the full row.
- The Help back button said "Back to Settings" although the page opens from more screens.
  It now says "Retour" / "Back".

### French danger screens

![Confirm a risky tweak in French](screenshots/safety/danger-confirm-fr-2x.png)

![A profile with a risky tweak, in French at 320 dp / 2x](screenshots/safety/danger-profile-320-2x.png)

### Shizuku empty state

![Shizuku stopped, in French at 320 dp / 2x](screenshots/safety/shizuku-empty-fr-2x.png)

### Other screens refreshed in this pass

![Dashboard at 320 dp / 2x](screenshots/dashboard-320-2x.png)

![Tweaks at 320 dp / 2x](screenshots/tweaks-320-2x.png)

![Profiles at 320 dp / 2x](screenshots/profiles-320-2x.png)

![Refresh at 320 dp / 2x](screenshots/refresh-320-2x.png)

![Settings at 320 dp / 2x](screenshots/settings-320-2x.png)

TalkBack was not run and the Android font setting was not changed on a device: neither is
available in this environment. The checks here are the golden renders and the semantics
changes (headings, button roles, one label per tab).

## Audit: light, dark and the three looks (1.13.0)

`ThemeAuditPreviewTest` renders every screen again in **dark mode**, and the dashboard in
all three looks and both modes (six renders). That is 14 new goldens on top of the 12
above. No render shows two text blocks on the same coordinates.

### Three looks, six renders

| OriginOS, light | Liquid Glass, light | Expressive, light |
| --- | --- | --- |
| ![OriginOS light](screenshots/audit-after/look-origin-light.png) | ![Liquid Glass light](screenshots/audit-after/look-glass-light.png) | ![Expressive light](screenshots/audit-after/look-expressive-light.png) |

| OriginOS, dark | Liquid Glass, dark | Expressive, dark |
| --- | --- | --- |
| ![OriginOS dark](screenshots/audit-after/look-origin-dark.png) | ![Liquid Glass dark](screenshots/audit-after/look-glass-dark.png) | ![Expressive dark](screenshots/audit-after/look-expressive-dark.png) |

The three are real schemes, not colour swaps: each changes its palette, corner geometry,
panel fill and type ramp. The selector at the top of Settings is rendered in the light and
dark Settings images above and below.

### Findings and fixes

**Discover cut the tool name.** The access badge was measured before the weighted title, so
at 2× font "Android Platform Tools (adb)" showed as "Android Platfor…". The badge now drops
below the name at `fontScale >= 1.15` or below 360 dp, and the repository path gets two
lines. See [before](screenshots/audit-before/awesome-dark.png) and
[after](screenshots/audit-after/awesome-dark.png), or the
[side-by-side pair](screenshots/audit-after/compare-awesome.png).

**The Island page touched the screen edge.** It was the only tab without page padding: its
first caption began at 8 dp from the edge and its panels ran to both edges. It now uses the
same 16 dp inset as every other tab. See
[before](screenshots/audit-before/island-dark.png) and
[after](screenshots/audit-after/island-dark.png), or the
[side-by-side pair](screenshots/audit-after/compare-island.png).

**The search hint wrapped inside a single-line field.** At 2× font, "Search tweaks, ids and
summaries" became a three-line paragraph inside a one-line field. `SearchField` now draws
one ellipsised line. The same pair of images shows a fourth dark-only fault: the "Works
without Shizuku" label was black, because it sits on the page and inherited Compose's
default content colour. It now names `onSurface`. See
[before](screenshots/audit-before/tweaks-dark.png) and
[after](screenshots/audit-after/tweaks-dark.png), or the
[side-by-side pair](screenshots/audit-after/compare-contrast.png).

**Small type was below the Material 3 floor.** `labelSmall` was 10 sp, `labelMedium` 11 sp
and `titleSmall` 13 sp. Badges, quick-panel labels, app chips and repository names used
them. They are now 11, 12 and 14 sp, with matching line heights. This changes every render
on this page; the images above and below are the re-recorded set.

### The other dark screens

![Dashboard, dark](screenshots/audit-after/dark-dashboard.png)

![Refresh, dark](screenshots/audit-after/dark-refresh.png)

![Settings, dark](screenshots/audit-after/dark-settings.png)

![Tweaks, dark](screenshots/audit-after/dark-tweaks.png)

![Debloat, dark](screenshots/audit-after/dark-debloat.png)

![Discover, dark](screenshots/audit-after/dark-awesome.png)

![Island, dark](screenshots/audit-after/dark-origin-island.png)

![Console, dark](screenshots/audit-after/dark-console.png)

## 1.20.0: console, help and the look selector

Three new surfaces were rendered at 320 dp / 2× font in French and inspected. The
accessibility tests next to them query the same composables' semantics tree, not a picture.

### Console: output, code and duration

![Console with a successful and a failed command, in French at 320 dp / 2x](screenshots/console/console-proof-fr-320-2x.png)

Both runs show `Code de retour`, `Durée` and the time. The failure keeps its stderr visible
in an **Erreur** block; the command wraps at its underscores instead of being cut.

### Help: one complete tweak entry

![The wireless-debugging help entry, in French at 320 dp / 2x](screenshots/help/help-tweak-fr-320-2x.png)

The entry answers the three questions in order: what it changes, the risk (with the
localized warning), and how to return. Every catalog tweak has the same entry; `TweakHelpTest`
checks the coverage.

### Look selector: three named choices

![The three looks at 320 dp / 2x, Liquid Glass selected](screenshots/themes/look-selector-fr-320-2x.png)

All three names and descriptions fit at 2× font. The selected row is a checked radio
choice; `NewScreensAccessibilityTest` checks the group, the role and the reading order.

## 1.21.0: Shizuku recovery, selection report and three more help entries

The Shizuku panel gained **Réessayer** and **Ouvrir les réglages Shizuku** next to
**Voir les étapes**. Three buttons must wrap instead of squeezing their labels, so the panel
uses a `FlowRow`; at 320 dp / 2× font each action gets its own line. The same two recovery
buttons sit on a failed console run, with the command kept above them.

The Profiles page gained a **Sélection actuelle** card, an export dialog and a post-import
report with three sections: applied, ignored and refused. Each line is one name plus one
reason; the raw engine error appears under a failed write. The report uses the same
vertical-scrolling dialog as the existing profile report, so a long selection stays usable
at 2× font.

The three new tweaks (`show-touches`, `show-battery-percentage`, `clock-24-hour`) have no
new controls of their own: they appear in Tweaks and each has a Help entry from the same
generated model. `TweakHelpTest` now covers all 42 sections.

## 1.22.0: filters, favorites and undo

The tweak page now has one row of filter pills instead of the old *Works without Shizuku*
switch. At 320 dp / 2× font the pills wrap: **All** and **No Shizuku** share the first line,
then **Favorites** and **Already applied** take their own lines. No label is clipped and each
pill keeps a full-height touch target. The star sits in the card header beside the expand
chevron; it has its own content description and does not take the header press.

![The filter row at 320 dp / 2x](screenshots/tweaks-320-2x.png)

The result dialog keeps **Annuler** and **Fermer** in one row while a long command log still
scrolls above it. `ResultDialogUndoTest` checks that Annuler is present only when a reversible
journal entry exists, and that its callback is the one the screen passes.

## 1.23.0: the quick panel joins Liquid Glass

Before, the four quick tiles were the only flat surfaces left in Liquid Glass: a solid
white (or near-black) fill with a plain hairline. They sat next to cards that had a drawn
pane, so the first screen read as two materials. The tiles now use the same `glassPanel`
as the cards, with the same 18 dp shape.

| Liquid Glass, light | Liquid Glass, dark |
| --- | --- |
| **Before** ![Quick panel before, light](screenshots/themes/quick-panel-glass-light-before.png) | **Before** ![Quick panel before, dark](screenshots/themes/quick-panel-glass-dark-before.png) |
| **After** ![Quick panel after, light](screenshots/themes/quick-panel-glass-light-after.png) | **After** ![Quick panel after, dark](screenshots/themes/quick-panel-glass-dark-after.png) |

What changes on screen:

- the flat white fill becomes a translucent pane with a cool-to-warm vertical shift;
- a prismatic 1 dp rim replaces the plain border, visible on all four sides;
- a soft outer shadow lifts each tile off the backdrop instead of pasting it on;
- the icon disc and labels are unchanged, so only the material moved.

`LookProofTest` renders these two pairs at 400 × 460 dp / 1× from the same composable and
the same empty state; the only difference between the before and after images is the tile
surface. The full dashboard goldens for Liquid Glass were re-recorded too. OriginOS and
Expressive did not change: their snapshots are byte-identical.

## 1.24.0: 100 / 130 / 200 % and the two look surfaces

The full accessibility pass has its own page: **[ACCESSIBILITY.md](ACCESSIBILITY.md)**.
The three font renders and the header are below; the search-field and filter pairs are in
that page with the contrast table.

![The tweaks page at 100 %](screenshots/accessibility/font-scale-100.png)

![The tweaks page at 130 %](screenshots/accessibility/font-scale-130.png)

![The tweaks page at 200 %](screenshots/accessibility/font-scale-200.png)

At 200 % the section heading, the long summary, the star, the two filters and the help link
all keep their own space. The page bar grew from a fixed 64 dp `TopAppBar` to a wrapping
row specifically because “Retour d’urgence” was ellipsised at normal size on a 360 dp
phone:

![The page header at 200 %](screenshots/accessibility/font-header-200.png)

`FontScaleProofTest` records the pictures; `FontScaleAccessibilityTest` fails the build on
an ellipsised last line, a clipped height or two intersecting buttons at each scale. It
also covers the quick panel at 2×. The old `hasVisualOverflow` flag is not used alone: it
can be true for a fractional-pixel width that no one can see.

### Liquid Glass search field

| Liquid Glass, light | Liquid Glass, dark |
| --- | --- |
| **Before** ![Search field before, light](screenshots/accessibility/glass-search-light-before.png) | **Before** ![Search field before, dark](screenshots/accessibility/glass-search-dark-before.png) |
| **After** ![Search field after, light](screenshots/accessibility/glass-search-light-after.png) | **After** ![Search field after, dark](screenshots/accessibility/glass-search-dark-after.png) |

### Expressive filter pills

| Expressive, light | Expressive, dark |
| --- | --- |
| **Before** ![Filters before, light](screenshots/accessibility/expressive-filters-light-before.png) | **Before** ![Filters before, dark](screenshots/accessibility/expressive-filters-dark-before.png) |
| **After** ![Filters after, light](screenshots/accessibility/expressive-filters-light-after.png) | **After** ![Filters after, dark](screenshots/accessibility/expressive-filters-dark-after.png) |

The four pairs come from `SurfaceProofTest` at 420 × 420 dp / 1×. The two surface
goldens join the existing set, and every settings/tweaks golden was re-recorded because
the field border colour and the Expressive pills changed on several screens.

## 1.25.0: history and the empty page, in French

`JournalEmptyProofTest` mounts the real `JournalScreen` and the real
`TweaksScreen` at 360 × 1000 dp / 1×, with a query that matches nothing, in
light and dark for each of the three looks. The full twelve-image set is in
[`screenshots/history/`](screenshots/history/).

### Journal

| Look | Light | Dark |
| --- | --- | --- |
| OriginOS | ![Journal, OriginOS, light](screenshots/history/journal-origin-light.png) | ![Journal, OriginOS, dark](screenshots/history/journal-origin-dark.png) |
| Expressive | ![Journal, Expressive, light](screenshots/history/journal-expressive-light.png) | ![Journal, Expressive, dark](screenshots/history/journal-expressive-dark.png) |
| Liquid Glass | ![Journal, Liquid Glass, light](screenshots/history/journal-glass-light.png) | ![Journal, Liquid Glass, dark](screenshots/history/journal-glass-dark.png) |

### Empty search

| Look | Light | Dark |
| --- | --- | --- |
| OriginOS | ![Empty search, OriginOS, light](screenshots/history/empty-origin-light.png) | ![Empty search, OriginOS, dark](screenshots/history/empty-origin-dark.png) |
| Expressive | ![Empty search, Expressive, light](screenshots/history/empty-expressive-light.png) | ![Empty search, Expressive, dark](screenshots/history/empty-expressive-dark.png) |
| Liquid Glass | ![Empty search, Liquid Glass, light](screenshots/history/empty-glass-light.png) | ![Empty search, Liquid Glass, dark](screenshots/history/empty-glass-dark.png) |

The history has two rows in this render: an apply (0 → 1) and an undo of it
(1 → 0), newest first, each with **Annuler cette modification**. The empty page
shows the action **Effacer la recherche** rather than a blank list.

## 1.26.0: About, recent searches and the undo bar

`Release126ProofTest` mounts the real `AboutPane`, `RecentSearches` and `QuickUndoBar`
at 360 × 1800 dp / 1×, in light and dark for each of the three looks. The full
18-image set is in [`screenshots/release126/`](screenshots/release126/). The About
render shows the debug package id (`…originostoolkit.debug`) because Paparazzi builds
the debug variant; the release APK shows `dev.cameleonnbss.originostoolkit`.

### About

| Look | Light | Dark |
| --- | --- | --- |
| OriginOS | ![About, OriginOS, light](screenshots/release126/about-fr-origin-light.png) | ![About, OriginOS, dark](screenshots/release126/about-fr-origin-dark.png) |
| Expressive | ![About, Expressive, light](screenshots/release126/about-fr-expressive-light.png) | ![About, Expressive, dark](screenshots/release126/about-fr-expressive-dark.png) |
| Liquid Glass | ![About, Liquid Glass, light](screenshots/release126/about-fr-glass-light.png) | ![About, Liquid Glass, dark](screenshots/release126/about-fr-glass-dark.png) |

### Five recent searches

| Look | Light | Dark |
| --- | --- | --- |
| OriginOS | ![Recent searches, OriginOS, light](screenshots/release126/recent-fr-origin-light.png) | ![Recent searches, OriginOS, dark](screenshots/release126/recent-fr-origin-dark.png) |
| Expressive | ![Recent searches, Expressive, light](screenshots/release126/recent-fr-expressive-light.png) | ![Recent searches, Expressive, dark](screenshots/release126/recent-fr-expressive-dark.png) |
| Liquid Glass | ![Recent searches, Liquid Glass, light](screenshots/release126/recent-fr-glass-light.png) | ![Recent searches, Liquid Glass, dark](screenshots/release126/recent-fr-glass-dark.png) |

### Bottom undo bar

| Look | Light | Dark |
| --- | --- | --- |
| OriginOS | ![Undo bar, OriginOS, light](screenshots/release126/quick-undo-fr-origin-light.png) | ![Undo bar, OriginOS, dark](screenshots/release126/quick-undo-fr-origin-dark.png) |
| Expressive | ![Undo bar, Expressive, light](screenshots/release126/quick-undo-fr-expressive-light.png) | ![Undo bar, Expressive, dark](screenshots/release126/quick-undo-fr-expressive-dark.png) |
| Liquid Glass | ![Undo bar, Liquid Glass, light](screenshots/release126/quick-undo-fr-glass-light.png) | ![Undo bar, Liquid Glass, dark](screenshots/release126/quick-undo-fr-glass-dark.png) |

## 1.27.0: the safety net on the Journal

`JournalSafetyProofTest` mounts the real `JournalScreen` at 360 × 1000 dp / 1× with three
snapshots and two rows, in the three looks. The before images are the 1.26 journal; the
after images are in [`screenshots/release127/`](screenshots/release127/). The card at the
top is the new **Filet de sécurité** surface with **Tout restaurer**.

| Look | Before (1.26) | After (1.27) |
| --- | --- | --- |
| OriginOS | ![Journal before, OriginOS](screenshots/release127/before-origin-light.png) | ![Journal after, OriginOS](screenshots/release127/after-origin-light.png) |
| Expressive | ![Journal before, Expressive](screenshots/release127/before-expressive-light.png) | ![Journal after, Expressive](screenshots/release127/after-expressive-light.png) |
| Liquid Glass | ![Journal before, Liquid Glass](screenshots/release127/before-glass-light.png) | ![Journal after, Liquid Glass](screenshots/release127/after-glass-light.png) |

## What was not checked

- **No physical device or emulator was available.** The renders use Android's layoutlib,
  not a phone's renderer. Font metrics and the launcher's mask can differ slightly on a
  device.
- Touch, scrolling, the actual theme switch and the icon alias switch were not exercised.
  The screenshot tests render the screens; they do not click them.
- **The cold-start benchmark was not run.** `:benchmark` compiles and its test APK is built,
  but `StartupMode.COLD` needs a phone (the VM has no KVM and no device). No millisecond
  number is claimed in this release.
- **Undo, filters and favorites were not exercised on a phone.** They are proven in the
  JVM now: `RestoreThreeTweaksTest`, `SnackbarUndoTest`, `FavoritesPersistenceTest`,
  `TweaksFilterTest` and `TweaksFilterUiTest`. Touch targets, snackbar animation and a real
  process restart still need a phone. See [PROVEN-WITHOUT-A-PHONE.md](PROVEN-WITHOUT-A-PHONE.md).
- The look choice is written to `SharedPreferences` and read again through
  `Appearance.read` on every launch and recreation. `ThemePersistenceTest` now performs the
  write against a **real preferences file** and a **real activity recreation** under
  Robolectric. A cold process start on a phone was still **not** performed: no device or
  emulator was available.
- **Installing 1.21.0 over 1.20.0 was not performed.** The package name and signing key are
  unchanged and the version code rises to 34, but keeping the settings, console history
  and look through a real package-manager upgrade needs a phone. Do not read the upgrade
  table in the README as a device test.
- **The three new tweaks were not applied to an OriginOS phone.** Their commands are
  settings-only and reversible by the journal, but the catalog marks them unverified so
  the claim stays honest.
- Dark mode was checked on renders, not on an OLED panel. Pure-black surroundings can make
  a dark grey caption harder to read than it looks in a screenshot.
- The **onboarding card** from the report is not a screen in this build. The dashboard
  advice card is the closest equivalent and is covered above.

## 1.28.0: the Diagnostic page and the update row

`Release128ProofTest` mounts the real `DiagnosticScreen` twice in French, absent and
present, and the real Dashboard with an `UpdateBanner`. The absent page shows
**Non connecté**, **Non exposée**, **Aucune**, the four permissions and the versions;
the present page shows **Connecté et autorisé**, **Shizuku 13**, **ADB ou débogage sans
fil**, **Accordée** and the app/Android versions. The dashboard render has the one-line
banner between the header and the Shizuku card: **Version 1.29.0 disponible**, **Ouvrir**
and a dismiss target. At 360 dp and 1× font nothing is clipped; the title wraps to two
lines, which is the intended compact layout. The three images are in
[`screenshots/release128/`](screenshots/release128/).

## 1.29.0: Home and Diagnostic at 200 %

`Release129ProofTest` records the main page and Diagnostic at 360 dp with the font at
200 %. `FontScaleAccessibilityTest` mounts the same two pages at 200 % and checks every
laid-out text for an ellipsised last line or a height overflow. The captures are in
[`screenshots/release129/`](screenshots/release129/). The widget has its own measurements:
`FavoritesWidgetRemoteViewsTest` lays out the real tree at 110 × 60 dp and asserts that
each title stays inside the plate and never overlaps its state label.

## 1.30.0: compatibility, filtered journal and first steps at 200 %

`Release130ProofTest` records the three new surfaces at 360 dp with the font at
200 %: the tweak cards with all three compatibility states, the journal with the
search field and both pill rows, and the first-steps page with one step done.
The captures are in [`screenshots/release130/`](screenshots/release130/).

## 1.30.4: the six settings panes in every look

`SettingsPanesPreviewTest` records the six settings panes that had no capture
before 1.30.4, in French and in all three looks: Appearance, Access, Behaviour,
Language, Tools and Maintenance (18 images in
[`screenshots/settings/`](screenshots/settings/)).

| Pane | OriginOS | Liquid Glass | Expressive |
| --- | --- | --- | --- |
| Appearance | ![Appearance OriginOS](screenshots/settings/settings-appearance-origin.png) | ![Appearance Liquid Glass](screenshots/settings/settings-appearance-glass.png) | ![Appearance Expressive](screenshots/settings/settings-appearance-expressive.png) |
| Access | ![Access OriginOS](screenshots/settings/settings-access-origin.png) | ![Access Liquid Glass](screenshots/settings/settings-access-glass.png) | ![Access Expressive](screenshots/settings/settings-access-expressive.png) |
| Behaviour | ![Behaviour OriginOS](screenshots/settings/settings-behaviour-origin.png) | ![Behaviour Liquid Glass](screenshots/settings/settings-behaviour-glass.png) | ![Behaviour Expressive](screenshots/settings/settings-behaviour-expressive.png) |
| Language | ![Language OriginOS](screenshots/settings/settings-language-origin.png) | ![Language Liquid Glass](screenshots/settings/settings-language-glass.png) | ![Language Expressive](screenshots/settings/settings-language-expressive.png) |
| Console & developer options | ![Tools OriginOS](screenshots/settings/settings-tools-origin.png) | ![Tools Liquid Glass](screenshots/settings/settings-tools-glass.png) | ![Tools Expressive](screenshots/settings/settings-tools-expressive.png) |
| Maintenance | ![Maintenance OriginOS](screenshots/settings/settings-maintenance-origin.png) | ![Maintenance Liquid Glass](screenshots/settings/settings-maintenance-glass.png) | ![Maintenance Expressive](screenshots/settings/settings-maintenance-expressive.png) |

`OverflowAuditTest` also mounts all six panes at 200 % text, in all three looks
and in fr/en/zh, and caught the dark-schedule labels that covered their time
fields (fixed in 1.30.4). The About captures in
[`screenshots/release126/`](screenshots/release126/) were re-recorded for
version 1.30.4 / code 47.

## 1.30.5: all screens at 200 % and About 1.30.5

`OverflowAuditTest` now mounts 21 surfaces in all three looks and in fr/en/zh at
200 % text: it adds Profile Files, Emergency Rollback and Origin Island to the
18 earlier surfaces. On Origin Island the floating field labels became labels
above multi-line fields, and the decorative preview no longer truncates its
sample text. The About captures in
[`screenshots/release126/`](screenshots/release126/) were re-recorded for
version 1.30.5 / code 48.

## 1.30.6: About certificate and APK SHA-256

`OverflowAuditTest` keeps the 21-surface 200 % audit and now feeds the About
screen a full signing certificate and 64-char APK hash; the two values wrap
inside the card without ellipsis or clipping, and the copy button is checked
for a useful label. `Release126ProofTest` mounts both values plus the button;
the About captures in [`screenshots/release126/`](screenshots/release126/) were
re-recorded for version 1.30.6 / code 49.

## 1.30.7: About avec Diagnostic et récupération après crash

`AboutPane` porte maintenant le bouton **Diagnostic** qui copie le rapport
(app version, canal, appareil, densité, thème, langue et les 20 dernières
lignes du journal) et confirme la copie ; le crash de démarrage ouvre l'écran
de récupération dans le processus `:crash`. Les captures About de
[`screenshots/release126/`](screenshots/release126/) ont été ré-enregistrées
pour la version 1.30.7 / code 50.

## 1.30.8: état en direct, contraste renforcé et About 1.30.8

`Release1308ProofTest` produit dix captures 360 dp en français dans
[`screenshots/release1308/`](screenshots/release1308/) : le tableau de bord avec
les trois tuiles d'état en direct dans les trois styles et les deux modes
(`dashboard-live-fr-{origin,expressive,glass}-{light,dark}.png`) et le mode
contraste renforcé sur chaque style, clair, plus Liquid Glass sombre
(`contrast-fr-{origin,expressive,glass}-light.png`, `contrast-fr-glass-dark.png`).
`OverflowAuditTest` fournit désormais les métriques réelles au tableau de bord et
audite les tuiles ainsi que la section « Lisibilité » à 200 % dans les trois styles
et les trois langues. Les captures About de
[`screenshots/release126/`](screenshots/release126/) ont été ré-enregistrées pour
la version 1.30.8 / code 51.

| Contraste renforcé OriginOS | Contraste renforcé Liquid Glass (sombre) |
| --- | --- |
| ![Contraste renforcé OriginOS](screenshots/release1308/contrast-fr-origin-light.png) | ![Contraste renforcé Liquid Glass sombre](screenshots/release1308/contrast-fr-glass-dark.png) |

## 1.30.9: paliers Debloat et Refresh, erreur du helper sur Home

`Release1309ProofTest` produit huit captures 360 dp en français dans
[`screenshots/release1309/`](screenshots/release1309/) : Home avec l'échec du
helper et **Redémarrer l'assistant shell** dans les trois styles
(`home-helper-fr-{origin,expressive}-light.png`, `home-helper-fr-glass-dark.png`),
la liste « Tous les paquets installés » de Debloat
(`debloat-installed-fr-{origin-light,glass-dark}.png`), la liste par appli de
Refresh avec les applis épinglées en tête
(`refresh-apps-fr-{origin-light,glass-dark}.png`) et le détail de la section
paginée avec **Afficher 5 de plus** et sa légende
(`debloat-paging-fr-origin-light.png`). `RowOverlapTest` vérifie en plus la
géométrie réelle : chaque ligne de la liste installée garde sa bande verticale à
130 % de texte et le bouton passe sous une description longue. Les captures
About de [`screenshots/release126/`](screenshots/release126/) ont été
ré-enregistrées pour la version 1.30.9 / code 52.

| Home, erreur du helper (OriginOS clair) | Section paginée (OriginOS clair) |
| --- | --- |
| ![Home avec l'erreur du helper](screenshots/release1309/home-helper-fr-origin-light.png) | ![Section Installés avec Afficher 5 de plus](screenshots/release1309/debloat-paging-fr-origin-light.png) |

| Debloat, tous les paquets installés (OriginOS clair) | Refresh, applis par ordre et épinglées (Liquid Glass sombre) |
| --- | --- |
| ![Debloat installés](screenshots/release1309/debloat-installed-fr-origin-light.png) | ![Refresh applis](screenshots/release1309/refresh-apps-fr-glass-dark.png) |

## 1.31.0: recherche Discover, confirmation d'effacement et aperçu Island

`Release131ProofTest` produit cinq captures 360 dp en français dans
[`screenshots/release131/`](screenshots/release131/) : Discover filtré par la
recherche « shizuku » avec son compteur « Affichés : 4 sur 6 outils » en
OriginOS clair et Liquid Glass sombre, l'état sans résultat en Expressive clair,
et la confirmation avant **Tout effacer** des fréquences par appli en OriginOS
clair et Liquid Glass sombre. Les captures About de
[`screenshots/release126/`](screenshots/release126/) ont été ré-enregistrées
pour la version 1.31.0 / code 53.

| Discover filtré (OriginOS clair) | Discover filtré (Liquid Glass sombre) |
| --- | --- |
| ![Discover filtré en clair](screenshots/release131/discover-search-fr-origin-light.png) | ![Discover filtré en sombre](screenshots/release131/discover-search-fr-glass-dark.png) |

| Aucun résultat (Expressive clair) | Confirmation d'effacement (OriginOS clair) |
| --- | --- |
| ![Aucun résultat](screenshots/release131/discover-empty-fr-expressive-light.png) | ![Confirmation d'effacement](screenshots/release131/refresh-clear-fr-origin-light.png) |

## 1.32.0: accents ignorés, journal de console et brouillons conservés

`Release132ProofTest` produit quatre captures 360 dp en français dans
[`screenshots/release132/`](screenshots/release132/) : Discover avec la requête
sans accent « ecran » qui trouve `Écran adaptatif` en OriginOS clair, et la
confirmation avant d'effacer le journal de la console en OriginOS clair,
Expressive clair et Liquid Glass sombre. Les captures About de
[`screenshots/release126/`](screenshots/release126/) ont été ré-enregistrées
pour la version 1.32.0 / code 54.

| Recherche sans accent (OriginOS clair) | Confirmation du journal (OriginOS clair) |
| --- | --- |
| ![Discover sans accent](screenshots/release132/discover-accents-fr-origin-light.png) | ![Confirmation d'effacement du journal](screenshots/release132/console-clear-fr-origin-light.png) |

| Confirmation du journal (Expressive clair) | Confirmation du journal (Liquid Glass sombre) |
| --- | --- |
| ![Confirmation Expressive](screenshots/release132/console-clear-fr-expressive-light.png) | ![Confirmation Liquid Glass sombre](screenshots/release132/console-clear-fr-glass-dark.png) |

## 1.33.0: sélecteur de modèle Island et confirmations conservées

`Release133ProofTest` produit quatre captures 360 dp en français dans
[`screenshots/release133/`](screenshots/release133/) : le libellé
`template ›` d'une appli épinglée en OriginOS clair, la confirmation de danger
d'un tweak en OriginOS clair, l'avertissement d'un profil risqué en Expressive
clair et le sélecteur de restauration du journal en Liquid Glass sombre. Les
captures About de [`screenshots/release126/`](screenshots/release126/) sont
ré-enregistrées pour la version 1.33.0 / code 55.

| Libellé template (OriginOS clair) | Confirmation de danger (OriginOS clair) |
| --- | --- |
| ![Libellé template](screenshots/release133/island-template-fr-origin-light.png) | ![Confirmation de danger](screenshots/release133/tweak-danger-fr-origin-light.png) |

| Profil risqué (Expressive clair) | Restauration du journal (Liquid Glass sombre) |
| --- | --- |
| ![Profil risqué](screenshots/release133/profile-danger-fr-expressive-light.png) | ![Restauration du journal](screenshots/release133/journal-restore-fr-glass-dark.png) |

## 1.34.0: rapports de profil et confirmations conservés

`Release134ProofTest` produit quatre captures 360 dp en français dans
[`screenshots/release134/`](screenshots/release134/) : le rapport d’export d’un
profil en OriginOS clair, le rapport d’import en Expressive clair, la
confirmation de restauration d’une sauvegarde en Liquid Glass sombre et la
confirmation de restauration d’urgence en OriginOS clair. Les captures About de
[`screenshots/release126/`](screenshots/release126/) sont ré-enregistrées pour
la version 1.34.0 / code 56.

| Rapport d’export (OriginOS clair) | Rapport d’import (Expressive clair) |
| --- | --- |
| ![Rapport d’export](screenshots/release134/profiles-export-fr-origin-light.png) | ![Rapport d’import](screenshots/release134/profiles-import-fr-expressive-light.png) |

| Sauvegarde (Liquid Glass sombre) | Urgence (OriginOS clair) |
| --- | --- |
| ![Restauration d’une sauvegarde](screenshots/release134/backup-confirm-fr-glass-dark.png) | ![Restauration d’urgence](screenshots/release134/emergency-confirm-fr-origin-light.png) |

## 1.35.0: confirmations, export et menu conservés

`Release135ProofTest` produit quatre captures 360 dp en français dans
[`screenshots/release135/`](screenshots/release135/) : la page Diagnostic avec
son bouton de copie en OriginOS clair, la page À propos avec le SHA-256 et le
rapport de diagnostic en Expressive clair, la ligne d’export du journal en
Liquid Glass sombre et la liste des tweaks en OriginOS clair. Les captures
About de [`screenshots/release126/`](screenshots/release126/) sont
ré-enregistrées pour la version 1.35.0 / code 57.

| Diagnostic (OriginOS clair) | À propos (Expressive clair) |
| --- | --- |
| ![Diagnostic](screenshots/release135/diagnostic-copy-fr-origin-light.png) | ![À propos](screenshots/release135/about-copy-fr-expressive-light.png) |

| Journal (Liquid Glass sombre) | Tweaks (OriginOS clair) |
| --- | --- |
| ![Export du journal](screenshots/release135/journal-export-fr-glass-dark.png) | ![Liste des tweaks](screenshots/release135/tweaks-list-fr-origin-light.png) |

## Reproduce or update

The layout tests live in `app/src/test/kotlin/.../LayoutPreviewTest.kt`,
`ScreenPreviewTest.kt`, `NewScreensProofTest.kt`, `Release128ProofTest.kt`, `Release129ProofTest.kt`,
`Release130ProofTest.kt`, `Release1308ProofTest.kt`, `Release1309ProofTest.kt`, `Release131ProofTest.kt`,
`Release132ProofTest.kt`, `Release133ProofTest.kt`, `Release134ProofTest.kt`, `Release135ProofTest.kt`,
`LookProofTest.kt`, `FontScaleProofTest.kt` and `SurfaceProofTest.kt`; the Shizuku recovery and selection
report tests are `ShizukuRecoveryTest` and `SelectionTransferTest`; the goldens are in
`app/src/test/snapshots/images/`. The persistence and TalkBack tests are
`ThemePersistenceTest`, `NewScreensAccessibilityTest`, `InteractiveLabelsTest`,
`ConfigurationChangeTest`, `InFlightApplyTest` and `FontScaleAccessibilityTest`.

```sh
# verify (also runs in CI's testDebugUnitTest)
./gradlew :app:testDebugUnitTest --tests '*PreviewTest*'

# re-record after an intentional layout change
./gradlew :app:recordPaparazziDebug --tests '*PreviewTest*'
```

The About render includes the version name, so re-record `Release126ProofTest` when the
version changes. `SettingsPanesPreviewTest` records the six settings panes; re-run
`recordPaparazziDebug --tests '*SettingsPanesPreviewTest'` after a pane layout change and
copy its images from `app/src/test/snapshots/images/` to `docs/screenshots/settings/`.
