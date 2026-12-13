# Brand: the gauge, the masks and the splash

The app has one mark: a **gauge**. An open white arc, one coral needle. It is the
same drawing on the launcher, in the status bar, in the app's own lockup and on
the splash screen. This page records the geometry, the files and the renders
that prove it.

## The mark

| Part | Geometry (108 dp canvas) |
| --- | --- |
| Dial | circle radius 26 at (54,54), stroke 9, 240° of arc, round caps, 120° gap at the bottom |
| Needle | from (54,54) to the 300° mark, length 17, stroke 7, round caps |
| Colour | white dial, coral `#FF5E4A` needle, cobalt plate |

Nothing is thinner than 7 units. That is the rule that keeps the mark readable
at 48 dp: the previous icon had three 2.6-unit scale ticks and a 5.6-unit hub
ring, and at launcher size those became a grey smear. The needle's own round cap
is the pivot, so there is no second shape to blur into it.

Every point is inside radius 30.5 from the centre. The adaptive-icon safe circle
is 33 (66 dp of the 108 dp canvas), so the mark survives the crop and the
launcher's parallax.

## Adaptive icon

`mipmap-anydpi-v26/ic_launcher.xml` and `ic_launcher_round.xml` point at:

| Layer | File |
| --- | --- |
| Background | `drawable/ic_launcher_background.xml` — cobalt gradient, one soft light from the top-left |
| Foreground | `drawable/ic_launcher_foreground.xml` — the gauge |
| Monochrome | `drawable/ic_launcher_monochrome.xml` — the same gauge in one colour |

An adaptive icon is 108 dp of artwork with only the central 72 dp visible. The
render below clips a 72 dp window over the 108 dp layers, which is exactly what a
launcher does, then applies the three masks a phone is likely to use. Each mask
is shown at 108 dp and at 48 dp.

![The gauge in a circle, a rounded square and a squircle, at 108 and 48 dp](screenshots/brand/icon-masks.png)

The squircle is a real superellipse (`n = 4.2`), not a rounded rectangle: that is
the curve Android's adaptive mask uses, and a rounded rectangle would hide the
corner behaviour the proof is meant to show.

## Monochrome layer (Android 13+)

The monochrome layer is the same arc and needle with no colour. The launcher
keeps the alpha channel and tints it from the wallpaper, so the icon follows a
Material You theme instead of staying cobalt. The render shows the layer under a
dark and a light wallpaper tint, at 108 and 48 dp.

![The monochrome gauge under two wallpaper tints](screenshots/brand/icon-monochrome.png)

The layer is drawn at 1.5× inside the mask in the proof, because the launcher
scales the 108 dp layer to the icon and shows its central 72 dp. Drawing it at
1:1 would make the glyph look smaller than it is on a home screen.

## Splash screen (Android 12+)

`values-v31/themes.xml` sets:

- `windowSplashScreenBackground` = `#07090C`, the app's near-black;
- `windowSplashScreenAnimatedIcon` = the launcher foreground;
- `windowSplashScreenIconBackgroundColor` = `#0C4EB4`, the cobalt plate.

The platform lays the 108 dp drawable out at 240 dp and shows the central 160 dp
circle, so the gauge sits whole with a margin. The launch window
(`android:windowBackground`) is the same near-black in **both** modes, and
`windowDisablePreview` is gone: the system can draw the splash, and the window
behind it is opaque, so there is no white flash and no ghost of the previous app.

![The splash: dark background, cobalt plate, centred gauge](screenshots/brand/splash-screen.png)

This is a render of the same resources and the same 240/160 ratio, not a capture
of a phone. Paparazzi draws Compose, not the system splash window.

## Notification icon

`drawable/ic_notification.xml` is the gauge as a 24 dp white silhouette: same
angles, same proportions, no stroke thinner than 2.2 units. The status bar keeps
only the alpha channel and repaints it, so a colour icon would arrive as a grey
blob. The render puts the launcher and the notification mark side by side.

![Launcher and notification marks side by side](screenshots/brand/icon-notification-consistency.png)

The status-bar copy fills more of its 24 dp box than the launcher copy fills its
icon: a status icon has no bleed margin, and a mark at 55% of 24 dp would be too
small to read. The shape and the angles are the same.

## Files

| File | Role |
| --- | --- |
| `drawable/ic_launcher_background.xml` | adaptive background |
| `drawable/ic_launcher_foreground.xml` | adaptive foreground |
| `drawable/ic_launcher_monochrome.xml` | themed-icon layer |
| `drawable/ic_logo_ring.xml` | in-app lockup and widget mark, brand sweep |
| `drawable/ic_notification.xml` | status-bar silhouette |
| `values/colors.xml` | `splash_background`, `splash_icon_background` |
| `values/themes.xml` | dark launch window, base theme |
| `values-v31/themes.xml` | Android 12 splash attributes |

The two alternative launcher icons (Prism and Hairline) are unchanged and remain
selectable in Settings → Appearance. The default alias uses the gauge.

## Regenerate the proofs

```sh
./gradlew :app:recordPaparazziDebug --tests '*BrandPreviewTest*' --tests '*SplashPreviewTest*'
./gradlew :app:testDebugUnitTest --tests '*BrandPreviewTest*' --tests '*SplashPreviewTest*'
```

The goldens are in `app/src/test/snapshots/images/`; the copies on this page are
in `docs/screenshots/brand/`.

## What was not checked

- No phone or emulator was available. The launcher's real mask, its parallax and
  the themed-icon tint were not observed on a device.
- The system splash was not captured. Its timing, the status-bar icons during it
  and the hand-off to the first Compose frame are untested on hardware.
- The notification icon was rendered, not posted to a real status bar.
