# Release APKs

Prebuilt APKs for **Gibson Screensaver Reborn** (Android + Android TV). The canonical
downloads live on the
[GitHub Releases page](https://github.com/MarshMeadow/GibsonScreensaver/releases) —
these are the same files.

## Latest

| File | Version | Notes |
|---|---|---|
| `GibsonReborn-v0.3.0.apk` | 0.3.0 | Current — advanced graphics settings, updater, rendering fixes |

## Older versions

Kept in [`archive/`](archive/) for history/testing:

| File | Version |
|---|---|
| `archive/GibsonReborn-v0.2.0.apk` | 0.2.0 — settings screen, themes, endless-city fix |
| `archive/GibsonReborn-v0.1.0.apk` | 0.1.0 — first working Android port |

## Install

    adb install GibsonReborn-v0.3.0.apk

or copy to the device and open it — enable "install unknown apps" when prompted.

> Debug-signed APKs may trip antivirus heuristics (e.g. Avast) — a known false
> positive; they are built straight from this repo's source.
