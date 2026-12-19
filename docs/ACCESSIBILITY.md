# Accessibility and configuration changes — 1.24.0

This release is about using the app on a real phone with TalkBack, large text and
a rotation. The proofs below run in CI. They are not claims about a device that
was never connected.

## 1. TalkBack labels

A label is useful when it names the object. “Add to favorites” does not say
which of ninety rows the star belongs to; the raw tweak id is worse.

| Control | What TalkBack receives | Test |
| --- | --- | --- |
| Search field | The full description, even when the visible hint is shortened at 200 % | `InteractiveLabelsTest.searchStarApplyAndCommandsSayWhatTheyDo` |
| Favorite star | `Ajouter <nom> aux favoris` / `Retirer <nom> des favoris` | same, plus `TweaksFilterUiTest` for the click |
| Apply / revert / re-apply | `Appliquer <nom>`, `Annuler <nom>`, `Réappliquer <nom>` | `InteractiveLabelsTest` |
| Commands | `Voir les commandes de <nom>` | `InteractiveLabelsTest` |
| Details chevron | `Afficher/Masquer le détail de <nom>` | `InteractiveLabelsTest.theCollapsedDetailsControlNamesTheTweak` |
| Filter pills | The visible label, plus the `selected` state on the active one | `InteractiveLabelsTest`, `ConfigurationChangeTest` |
| Quick-panel tiles | The visible destination name, with a button role and a click action | `InteractiveLabelsTest.quickTilesHaveAUsefulTextLabelAndAClickAction` |
| Page title | A heading; the row wraps up to three lines instead of ellipsising | `FontScaleAccessibilityTest.headerAt*` |

The technical ids (`fixture`, `tweak.apply.fixture`) stay in code and test tags,
never in the spoken label. The tests read the same semantics tree that
TalkBack's node inspector reads.

## 2. Large text, 100 / 130 / 200 %

All three renders use the real `TweaksScreen`, the same fixture with a long
French title and summary, 360 dp width, and the OriginOS light look. The
`FontScaleProofTest` snapshots are the pictures; `FontScaleAccessibilityTest`
is the gate: every laid-out text must have an unellipsised last line and an
unclipped height, and the two buttons of an expanded card must not intersect.

![Tweaks at 100 %](screenshots/accessibility/font-scale-100.png)

![Tweaks at 130 %](screenshots/accessibility/font-scale-130.png)

![Tweaks at 200 %](screenshots/accessibility/font-scale-200.png)

The page header is not a fixed-height Material bar any more. “Retour d’urgence”
fits on one line at 100 %, wraps at 200 %, and the back / Discover / Settings
targets stay 48 dp and centred:

![The page header at 200 %](screenshots/accessibility/font-header-200.png)

What was fixed in this pass:

- `SearchField` switches to the complete short labels (“Rechercher”, “Search”,
  “搜索”) at `fontScale >= 1.3` or below 360 dp. The full sentence remains the
  content description, so no information is lost. At 100 % the old long hint
  already needed an ellipsis on a 320 dp phone.
- `TweaksScreen` keeps its query, category and filter. They were plain
  `remember` values before, so every rotation rebuilt an unfiltered list.
- `DebloatScreen` keeps its mode and query; `OriginIslandScreen` keeps its app
  filter; `RefreshScreen` keeps its per-app search query (and restarts the app
  list at its first page when the query changes).
- 1.31.0: `AwesomeScreen` keeps its query and no-root switch; `ConsoleScreen`
  keeps its typed command and disables the send and quick controls while busy;
  `OriginIslandScreen` keeps the playground title, content, template and
  progress across recreation.
- 1.32.0: Settings → Appearance keeps the dark-schedule times and their format
  error while they are being typed, before **Appliquer**; Refresh keeps the
  per-app rate picker open on the same app and keeps the clear-all confirmation
  open across recreation; the Console's **Effacer** asks before clearing a
  transcript whose output cannot be recovered; Discover, Refresh and Debloat
  searches ignore accents and case.
- 1.35.0: les confirmations de copie du diagnostic et de la page À propos,
  l’export du journal en attente et le menu d’actions d’un tweak restent
  affichés après une recréation.
- 1.34.0: les rapports d’export et d’import des fichiers de profil, la
  confirmation de restauration d’une sauvegarde, la confirmation de
  restauration d’urgence et le message d’icône du lanceur restent affichés
  après une recréation.
- 1.33.0: `OriginIslandScreen` opens the per-app template chooser from the
  picked app's `template ›` label and keeps the sheet open across recreation;
  the Tweaks danger and compatibility dialogs, the Home risky-profile warning
  and the journal restore picker also stay open across recreation.
- `PillRow` wraps at large text (already true in 1.22.0); the quick panel uses
  its 2×2 layout at `fontScale >= 1.15`.
- Long page titles wrap instead of being cut. The previous `TopAppBar` was
  64 dp high with `maxLines = 1`.

The checks deliberately do not use `hasVisualOverflow` alone: a text whose
measured width is 233.3 px and laid-out size is 233 px reports a one-pixel width
overflow that nobody can see. The assertion is an ellipsised last line or a
clipped height, which are the two ways text actually becomes unreadable.

## 3. Contrast, before and after

WCAG 2.2 AA asks 4.5:1 for normal text and 3:1 for large text, icons and control
boundaries. The aura is a stack of translucent radial glows, so the border of a
field must clear 3:1 at the **peak** of each glow, not only on the page colour.

The values below are computed with the WCAG relative-luminance formula. “Before”
is 1.23.0; “after” is this release. Only the field/outline colour changed: text
and icon roles already passed.

| Look | Main text | Secondary text | Link / accent | Error | Accent icon on 14 % tint | Field border before | Field border after |
| --- | --- | --- | --- | --- | --- | --- | --- |
| OriginOS light | 18.16:1 | 6.14:1 | 5.69:1 | 6.42:1 | 4.64:1 | 2.65:1 ❌ | **3.49:1** ✅ |
| OriginOS dark | 15.44:1 | 9.12:1 | 6.73:1 | 10.79:1 | 5.46:1 | 2.90:1 ❌ | **3.92:1** ✅ |
| Expressive light | 17.55:1 | 8.22:1 | 6.89:1 | 6.54:1 | 5.52:1 | 3.42:1 ✅ | 3.42:1 ✅ |
| Expressive dark | 14.03:1 | 10.67:1 | 10.50:1 | 10.54:1 | 7.80:1 | 3.37:1 ✅ | 3.37:1 ✅ |
| Liquid Glass light | 18.72:1 | 8.40:1 | 6.18:1 | 6.54:1 | 5.01:1 | 2.48:1 ❌ | **3.31:1** ✅ |
| Liquid Glass dark | 15.53:1 | 10.42:1 | 9.37:1 | 10.69:1 | 7.14:1 | 2.39:1 ❌ | **3.57:1** ✅ |

Changed colours:

| Look | Before | After |
| --- | --- | --- |
| OriginOS light | `#7F8B99` | `#6B7785` |
| OriginOS dark | `#606B79` | `#74808F` |
| Liquid Glass light | `#7C8EA3` | `#66798E` |
| Liquid Glass dark | `#5A6D80` | `#78899D` |

`ThemeContrastTest.controlsAndCaptionsStayReadableOverTheAura` now composites each
aura glow at its real alpha over the page and checks the outline there, plus the
caption and inactive-star icon. The existing surface tests stay in place.

## 4. Rotation, light/dark and language changes

All three events destroy and recreate the Activity with the same saved instance
state. `ConfigurationChangeTest` drives that restore directly:

- type a query, choose a category and choose **Favoris**;
- assert the selected state and the query;
- replay the saved state with `StateRestorationTester`;
- assert the same query, category and filter, and that the fixture is still in
  the list.

`InFlightApplyTest` covers the apply that is still running when the Activity is
recreated. It builds a real `AppContainer` with a test engine, starts a write
that blocks inside the fake shell, then asks the **same `ViewModelStore`** for
the ViewModel the recreated Activity would receive:

- it is the same `ToolkitViewModel` instance;
- `busy` is still true while the write is blocked;
- when the write is released, the apply finishes and the journal contains it.

Favorites are stored in `Prefs`, not in the ViewModel. A second test creates a
new `ViewModelStore` and asserts the star is back from disk.

What this does **not** prove: a hardware rotation, a locale change through the
system UI, or Shizuku's helper process staying alive across them. Those need a
phone; the exact command is in [PROVEN-WITHOUT-A-PHONE.md](PROVEN-WITHOUT-A-PHONE.md).

## 5. The two surfaces

### Liquid Glass: the search field

The field was the last flat, outlined control on the Glass page: a white
rectangle with a `#7C8EA3` hairline, next to glass cards. It is now a capsule
with the same drawn pane as the cards: refracted aura, prismatic rim, and a
transparent input so the material is the field.

| Liquid Glass, light | Liquid Glass, dark |
| --- | --- |
| **Before** ![Search field before, light](screenshots/accessibility/glass-search-light-before.png) | **Before** ![Search field before, dark](screenshots/accessibility/glass-search-dark-before.png) |
| **After** ![Search field after, light](screenshots/accessibility/glass-search-light-after.png) | **After** ![Search field after, dark](screenshots/accessibility/glass-search-dark-after.png) |

### Expressive: the filter pills

The filter row was stock outlined buttons, with the selected one filled with the
purple accent. Material 3 Expressive treats a choice as a tonal block. The
selected pill now uses `secondaryContainer` (the coral role), a check icon and
a 2 dp lift; the other choices sit on `surfaceContainerHigh` with no outline.

| Expressive, light | Expressive, dark |
| --- | --- |
| **Before** ![Filters before, light](screenshots/accessibility/expressive-filters-light-before.png) | **Before** ![Filters before, dark](screenshots/accessibility/expressive-filters-dark-before.png) |
| **After** ![Filters after, light](screenshots/accessibility/expressive-filters-light-after.png) | **After** ![Filters after, dark](screenshots/accessibility/expressive-filters-dark-after.png) |

Both pairs come from `SurfaceProofTest`, at 420 × 420 dp / 1×, from the same
composables the screens use. The only difference between a before and an after
image is the component under review.

## 6. Reduced motion

When Android is set to **Remove animations**, `Motion.isReduced` reads the three
system animation scales and `ToolkitTheme` provides the result as
`LocalReduceMotion`. Navigation uses `EnterTransition.None` / `ExitTransition.None`,
the press scale and the tweak marker use `snap()`, the search clear button and the
busy bar appear without `AnimatedVisibility`, the glass drift is frozen and the
Help scroll jumps. `ReduceMotionUiTest` mounts the real theme with all three scales
at zero; `MotionTest` also covers one scale at zero and the normal case.

| Home at 200 % | Diagnostic at 200 % |
| --- | --- |
| ![Home at 200 %](screenshots/release129/main-200.png) | ![Diagnostic at 200 %](screenshots/release129/diagnostic-200.png) |

Both captures come from `Release129ProofTest`; `FontScaleAccessibilityTest`
mounts the same two screens at 200 % and fails on an ellipsised line or a
height overflow.

## 7. High contrast (contraste renforcé)

Settings → Appearance → *Legibility* holds one **High contrast** switch that applies
to all three looks. It replaces the pages and cards with pure white or black, moves
text to WCAG AAA (7:1), draws a 2 dp ink border around every panel, and turns off
the aura, the glass panes, the shadows and the floating dock. Each look keeps its
accent hue, pushed until it clears 7:1 on the strongest container. The preference
is saved in `Prefs`, restored after a restart and included in Backup.

`HighContrastTest` measures every text role, tonal container, primary button, badge
and outline in the six schemes (three looks × light/dark); `HighContrastUiTest`
mounts the real Settings pane, taps `prefs.high_contrast`, checks it is saved, and
mounts `ToolkitTheme(highContrast = true)` with reduced motion to verify the flag,
the frozen glass drift and the 2 dp border without sheen. Captures:
[`screenshots/release1308/`](screenshots/release1308/).

## 8. Reproduce

```sh
# Labels, state restore, in-flight apply and contrast
./gradlew :app:testDebugUnitTest \
  --tests '*InteractiveLabelsTest*' \
  --tests '*ConfigurationChangeTest*' \
  --tests '*AwesomeSearchUiTest*' \
  --tests '*ConsoleInputRestoreTest*' \
  --tests '*RefreshClearConfirmTest*' \
  --tests '*IslandPreviewRestoreTest*' \
  --tests '*InFlightApplyTest*' \
  --tests '*ThemeContrastTest*' \
  --tests '*HighContrastTest*' \
  --tests '*HighContrastUiTest*' \
  --tests '*FontScaleAccessibilityTest*' \
  --tests '*MotionTest*' \
  --tests '*ReduceMotionUiTest*'

# The three font-scale images and the two surface pairs
./gradlew :app:recordPaparazziDebug \
  --tests '*FontScaleProofTest*' \
  --tests '*SurfaceProofTest*' \
  --tests '*Release129ProofTest*'
```
