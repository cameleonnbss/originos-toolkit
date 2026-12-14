# Data sources and licences

OriginOS Toolkit has **one network call**: the update check. It runs once per
launch for the Home banner, and again when the user taps *Check for updates* in
Settings → About. Everything else it shows is either read from the phone or
bundled in the APK. That is a deliberate security choice, and it means an online source
is used at **build time**, not at runtime.

This page records every outside source the data comes from, the exact revision
that was checked, and what was and was not copied.

## Debloat package IDs

| Source | Revision checked | Licence | What we use |
| --- | --- | --- | --- |
| [Universal Android Debloater Next Generation](https://github.com/Universal-Debloater-Alliance/universal-android-debloater-next-generation) | `61fda8ba7b07aff0fb1351e705455ae3961fb868` (2026-11-21) | GPL-3.0 | Package identifiers and their OEM/AOSP/Google classification, used as a **cross-check only** |

The catalog in [`catalog/tweaks.json`](../catalog/tweaks.json) contains our own
short descriptions, labels and risk notes. No UAD-ng description, label or
rating text is copied into the app. Package identifiers are facts; the prose
around them is ours. This avoids mixing a GPL data set into a separately
licensed application.

One bundled ID, `com.vivo.gamestore`, is not present in the upstream list at the
revision above. It is kept because it is reported on Vivo devices; it is not
presented as upstream-verified. Run:

```sh
python scripts/check_online_data.py
```

to print every bundled `pm_disable` package and whether UAD-ng currently knows
it. The script is read-only.

## No-root tool index

The curated index in [`catalog/awesome.json`](../catalog/awesome.json) is
maintained by this project. It was cross-checked against:

| Source | Revision checked | Licence | What we use |
| --- | --- | --- | --- |
| [awesome-shizuku](https://github.com/timschneeb/awesome-shizuku) | `d5863e8ef43cf1c510cf62a2b9ae81e697fd607e` (2026-12-07) | CC-BY-SA-3.0 | Project names, repository links and access routes, for verification |

The list is not a copy of awesome-shizuku and does not imply endorsement by its
maintainer. If an adapted entry is ever taken from that list, the adaptation is
shared under CC-BY-SA-3.0 and the source is named here.

## Vivo / iQOO package names

Vivo does not publish a public catalog of system package names. The public
developer site documents app packaging and review rules, not the OEM package
list. The authoritative source for a specific phone is the phone itself:

```sh
adb shell pm list packages
```

The app reads that list through the shell user when Shizuku is available, and
falls back to its own package query otherwise. A package is never disabled just
because it appears in a community list.

## Icons and fonts

- Interface icons: [Material Symbols / Material Icons](https://fonts.google.com/icons), Apache-2.0, through `androidx.compose.material:material-icons-extended`.
- Launcher icon and in-app brand mark: original vectors in this repository, MIT (the project licence).
- No font is downloaded. The app uses the platform font.

## Refresh policy

The source revisions above are the ones checked for this release. Before a
release that changes package data, run `python scripts/check_online_data.py`
and update the revision in this table if the upstream list moved. Do not copy
upstream prose into the catalog.
