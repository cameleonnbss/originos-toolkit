#!/usr/bin/env python3
"""Check the bundled debloat package IDs against the maintained upstream list.

The app only reaches the network for the manual update check, so its package
data is bundled (a fact, not a choice). This script is how the bundled IDs stay honest without pulling
upstream descriptions into the app: it reads the catalog, downloads UAD-ng's
public list, and reports which IDs the upstream list knows.

It never writes the catalog. Run it before a release:

    python scripts/check_online_data.py

Exit code is 0 even when an ID is missing upstream, because a package can be
real on a device and not yet in UAD-ng. A network or JSON failure exits 1.
"""

from __future__ import annotations

import json
import sys
import urllib.request
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parents[1]
CATALOG = REPO_ROOT / "catalog" / "tweaks.json"
UAD_URL = (
    "https://raw.githubusercontent.com/Universal-Debloater-Alliance/"
    "universal-android-debloater-next-generation/main/resources/assets/uad_lists.json"
)


def bundled_packages() -> list[str]:
    catalog = json.loads(CATALOG.read_text(encoding="utf-8"))
    packages: set[str] = set()
    for tweak in catalog.get("tweaks", []):
        for action in tweak.get("actions", []):
            if action.get("op") == "pm_disable":
                package = action.get("pkg")
                if isinstance(package, str) and package:
                    packages.add(package)
    return sorted(packages)


def main() -> int:
    try:
        with urllib.request.urlopen(UAD_URL, timeout=45) as response:
            upstream = json.load(response)
    except Exception as exc:  # noqa: BLE001 - a maintainer tool prints the cause
        print(f"could not read UAD-ng: {exc}", file=sys.stderr)
        return 1
    if not isinstance(upstream, dict):
        print("UAD-ng returned an unexpected shape", file=sys.stderr)
        return 1

    packages = bundled_packages()
    missing: list[str] = []
    print(f"bundled debloat packages: {len(packages)}")
    for package in packages:
        entry = upstream.get(package)
        if entry is None:
            missing.append(package)
            print(f"  {package:48} not in UAD-ng")
        else:
            labels = entry.get("labels") or []
            label = f" [{', '.join(labels)}]" if labels else ""
            print(f"  {package:48} {entry.get('list', '?')}{label}")

    if missing:
        print()
        print("Not upstream (check against a real device before removing):")
        for package in missing:
            print(f"  {package}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
