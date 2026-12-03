# Release APKs

Prebuilt APKs for **Gibson Screensaver Reborn** (Android + Android TV), kept here for
convenience. The canonical downloads live on the
[GitHub Releases page](https://github.com/MarshMeadow/GibsonScreensaver/releases) —
these are the same files.

| File | Version | Notes |
|---|---|---|
| `GibsonReborn-v0.3.0.apk` | 0.3.0 | Latest — advanced graphics settings, updater, rendering fixes |
| `GibsonReborn-v0.2.0.apk` | 0.2.0 | Settings screen, themes, endless-city fix |
| `GibsonReborn-v0.1.0.apk` | 0.1.0 | First working Android port |
| `GibsonReborn-latest-debug.apk` | — | Fresh debug build of `main`; may be newer than the tagged releases |

## Install

    adb install GibsonReborn-v0.3.0.apk

or copy to the device and open it — enable "install unknown apps" when prompted.

> Debug-signed APKs may trip antivirus heuristics (e.g. Avast) — a known false
> positive; they are built straight from this repo's source.
