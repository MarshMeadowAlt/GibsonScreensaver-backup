> **Backup/clone of [MarshMeadow/GibsonScreensaver](https://github.com/MarshMeadow/GibsonScreensaver)** — mirrored copy for archival; development happens on the original repo.

---

> **Backup/clone of [MarshMeadow/GibsonScreensaver](https://github.com/MarshMeadow/GibsonScreensaver)** — mirrored copy for archival; development happens on the original repo.

---

# Gibson Screensaver Reborn

> The supercomputer city from *Hackers* (1995) — the preserved original Windows `.scr`, plus **Gibson Screensaver Reborn**: modern ports for Android, Android TV, Linux, and the web.

![Platform](https://img.shields.io/badge/platform-Windows%20%7C%20Android%20%7C%20Android%20TV%20%7C%20Linux%20%7C%20Web-00c8c8)
![Status](https://img.shields.io/badge/status-actively%20maintained-brightgreen)
![License](https://img.shields.io/badge/license-MIT%20(new%20ports)-green)

If you've seen *Hackers*, you know the scene: the Gibson, a supercomputer whose filesystem is visualized as a luminous city of translucent towers covered in scrolling code, flown through like a neon metropolis.

This repository preserves the rare ~2005 freeware screensaver that recreated that fly-through — and reimplements it faithfully for modern platforms, using the actual textures extracted from the original binary.

**▶ [Try it live in your browser](https://gibson-reborn-n3k0.netlify.app)**

![Gibson city flythrough](docs/screenshots/web-city-2.png)

## Contents

| Folder | What |
|---|---|
| `original/` | The original `Gibson.Screen.Saver.scr` (~2005 freeware) + extracted resources |
| `android/` | Android port — Daydream screensaver, live wallpaper, preview app, Android TV (Kotlin, OpenGL ES) |
| `linux/` | Linux port — GLX/X11, xscreensaver-compatible (C, OpenGL 2.1) |
| `web/` | Web port — single-page WebGL version, runs in any browser |
| `docs/` | Reverse-engineering notes on the original binary |

All three renderers share the same constants and nearly identical GLSL — each is a readable spec of the others.

### Screenshots

| | | |
|---|---|---|
| ![city flythrough](docs/screenshots/web-city.png) | ![code towers](docs/screenshots/web-city-2.png) | ![neon floor & skyline](docs/screenshots/web-city-3.png) |

*Captured from the WebGL port — translucent code-towers, neon circuit floor, data pulses in the lanes.*

**Every port here is an inspired modern recreation of the original ~2005 freeware `.scr` (author unknown)** — none of them are made by or affiliated with the original author or the film. The original binary is preserved untouched in `original/`.

## Downloads

- **Original Windows .scr**: grab it from the [`vnotavalable` release](../../releases/tag/vnotavalable), or from `original/` in this repo
- **Android APK**: [latest release](../../releases)
- **Linux**: `cd linux && make && ./gibson_screensaver` — see [`linux/README.md`](linux/README.md)
- **Web**: **https://gibson-reborn-n3k0.netlify.app** — or self-host with `cd web && python -m http.server` → `localhost:8000`

### Installing the original on Windows

1. Right-click `Gibson.Screen.Saver.scr` → **Install**. Windows opens Screen Saver Settings with it selected.
2. Manual: copy it to `C:\Windows\System32`, then **Settings → Personalization → Lock screen → Screen saver** and pick it from the list.

It's a Windows XP-era binary — works on modern Windows but mileage may vary. Vintage binaries deserve a scan; this one is clean as far as we can tell.

## Building the Android port

```bash
cd android
./gradlew assembleDebug
adb install app/build/outputs/apk/debug/app-debug.apk
```

| Platform | How to enable |
|---|---|
| Phone / tablet (screensaver) | Settings → Display → **Screen saver** → *Gibson Reborn* |
| Phone / tablet (wallpaper) | Long-press home → Wallpapers → Live wallpapers → *Gibson Reborn* |
| Android TV | Settings → **Screen saver**, or launch *Gibson Reborn* from the app row |

### Android settings & features

Tap **Settings** in the app (or the gear in Daydream/wallpaper settings):

- **Fly speed** — camera forward speed
- **Skyline survey** — periodic rise above the city, like the original's flyover moments
- **Straight flight** — fly a fixed lane with no drifting
- **Tower density** — how many towers per block
- **Code scroll speed** — glyph scroll rate on tower faces
- **Number of pulses** — data pulses streaming down the lanes (0–40)
- **Themes** — Classic Cyan, Matrix Green, Amber Terminal, Da Vinci Magenta, Ice White — applied live
- **Brightness** — overall scene brightness
- **FPS limit** — cap at 30/45/60/90/120 or uncapped (battery saver)
- **Show FPS** — live frame-rate overlay, like the original's option
- **Orientation** — auto, portrait, or landscape lock
- **Graphics quality** — Low/Medium/High/Ultra presets
- **Render scale** — internal resolution scaling
- **Anti-aliasing** — MSAA off/2x/4x (EGL auto-fallback)
- **Distance fog** — toggleable
- **Built-in updater** — checks GitHub releases and downloads the newest APK
- **Drag to look around** on touchscreens — camera eases back on release

## Documentation

- **[Guides](docs/GUIDES.md)** — install & setup for Windows `.scr`, Android (phone + TV), live wallpaper, Linux/xscreensaver, and self-hosting the web build
- **[FAQ](docs/FAQ.md)** — provenance, safety, usage, and development questions
- **[Reverse engineering](docs/REVERSE-ENGINEERING.md)** — what's inside the 2005 binary and how its resources were extracted
- **[Contributing](CONTRIBUTING.md)** — how to help (especially: author info and new ports)

## Related projects & resources

- **[paulkiernan/gibson-screensaver](https://github.com/paulkiernan/gibson-screensaver)** — from-scratch Rust/wgpu recreation (originally a 2015 port of John Serafino's Irrlicht version); native hosts for macOS/Windows/Linux/web
- **[XScreenSaver — "Gibson" hack](https://www.jwz.org/xscreensaver/)** — jwz's 2020 recreation, ships with XScreenSaver
- **[Hackers (1995)](https://www.imdb.com/title/tt0113243/)** — the film the Gibson comes from
- **Original freeware .scr** — preserved in `original/`; previously distributed via a now-offline project site
- **Related lineage**: ~2005 Codon4 `.scr` → ~2011 Serafino Irrlicht remake → 2015 paulkiernan port → 2020 jwz XScreenSaver hack → this project's Android/TV/Linux/web ports

## Provenance

**I did not make the original screensaver and its author is unknown.** It circulated on download sites under the publisher name "Codon4" around 2005. The project site it used to live on is offline/unpublished, so this repo is now its home.

- **If you know who made it, please [open an issue](../../issues)** — proper credit is the goal.
- Other recreations of the same scene: [paulkiernan's Rust/wgpu rewrite](https://github.com/paulkiernan/gibson-screensaver) and jwz's [XScreenSaver "Gibson" hack](https://www.jwz.org/xscreensaver/).

## Roadmap

- [x] Settings screen (speed, density, palettes, FPS limit — the original had Reflections / Show FPS / Number of Pulses sliders)
- [x] Show FPS option (the original had it; ours overlays the live rate)
- [ ] Reflections (the last remaining original setting)
- [ ] Intersection turns / multi-lane camera paths
- [ ] Da Vinci virus mode (towers going dark, one by one)
- [ ] Optional CRT scanline pass

## Disclaimer & Takedown

This is a screensaver, nothing more — it is **not affiliated with, endorsed by, or connected to the makers of *Hackers* (1995)** in any way. The only relationship to the film is that the visuals are modeled after the Gibson scene in it. The new ports are MIT-licensed fan work; the original `.scr` belongs to its unknown author.

**Notice / takedown:** this project is a non-commercial preservation effort. If you are the original screensaver's author or a rights holder and object to any content here — including the preserved `.scr`, its extracted textures, or the recreations — open an issue or email the maintainer and it will be removed promptly. See [NOTICE.md](NOTICE.md).

Also: [Terms of Use](TERMS.md) · [Privacy Policy](PRIVACY.md) (short version: we collect nothing).