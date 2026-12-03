# Gibson Screensaver

> The supercomputer city from *Hackers* (1995) — flying through the Gibson on Android, Android TV, Linux, and the web.

![Platform](https://img.shields.io/badge/platform-Android%20%7C%20Android%20TV%20%7C%20Linux%20%7C%20Web-00c8c8)
![API](https://img.shields.io/badge/minSdk-26-blue)
![License](https://img.shields.io/badge/license-MIT-green)
![Status](https://img.shields.io/badge/status-actively%20maintained-brightgreen)

A faithful reimplementation of the classic ~2005 Gibson screensaver: translucent blue towers with code scrolling up their faces, a dark circuit-board floor, data pulses racing down the lanes, and a camera that glides through the city — using the **actual textures extracted from the original Windows binary**.

## Ports

| Port | Location | Stack | Status |
|---|---|---|---|
| Android + Android TV | `app/` | Kotlin, OpenGL ES 2.0 | Screensaver, live wallpaper, preview app |
| Linux | `linux/` | C, GLX/X11, OpenGL 2.1 | xscreensaver-compatible |
| Web | `web/` | JavaScript, WebGL 1.0 | Single-page, runs anywhere |

All three renderers share the same constants and nearly identical GLSL — each is a readable spec of the others.

## Android features

- **Daydream screensaver** — works anywhere Android's *Screen saver* setting does, **including Android TV**
- **Live wallpaper** — bring the Gibson to your home screen
- **Standalone preview app** — launches full-screen from the app drawer or TV app row
- **Android TV ready** — leanback launcher entry, TV banner, no touchscreen required
- **Zero dependencies** — pure framework + OpenGL ES, tiny APK

## Install

Download the APK from [Releases](../../releases), or build it yourself:

```bash
git clone https://github.com/MarshMeadow/GibsonScreensaver-Android
cd GibsonScreensaver-Android
./gradlew assembleDebug
adb install app/build/outputs/apk/debug/app-debug.apk
```

| Platform | How |
|---|---|
| Phone / tablet (screensaver) | Settings → Display → **Screen saver** → pick *Gibson Screensaver* |
| Phone / tablet (wallpaper) | Long-press home screen → Wallpapers → Live wallpapers → *Gibson Screensaver* |
| Android TV | Settings → **Screen saver**, or launch the app from your app row |
| Linux | `cd linux && make && ./gibson_screensaver` ([details](linux/README.md)) |
| Web | `cd web && python -m http.server` → open `localhost:8000` |

## The original Windows version

`original/Gibson.Screen.Saver.scr` is the classic freeware Windows `.scr` this project is based on — kept in the repo so it doesn't disappear again.

- **I did not make it** and the original author is **unknown** (possibly released as *Codon4* around 2005 — if you know, please open an issue).
- It's a Windows binary from the XP era — it is **not** part of any of the ports.
- `original/extracted/` contains the art assets recovered from it; see [`docs/REVERSE-ENGINEERING.md`](docs/REVERSE-ENGINEERING.md) for the full analysis.
- Other places to get a Gibson screensaver: the [archival repo](https://github.com/MarshMeadow/GibsonScreensaver), [paulkiernan's Rust rewrite](https://github.com/paulkiernan/gibson-screensaver), and jwz's [XScreenSaver](https://www.jwz.org/xscreensaver/) collection.

## Roadmap

- [ ] Settings screen (speed, density, palette — the original had Reflections / Show FPS / Number of Pulses sliders)
- [ ] Intersection turns / multi-lane camera paths
- [ ] Da Vinci virus mode (towers going dark, one by one)
- [ ] Optional CRT scanline pass

## Disclaimer

This is a screensaver, nothing more — it is **not affiliated with, endorsed by, or connected to the makers of *Hackers* (1995)** in any way. The only relationship to the film is that the screensaver's visuals are modeled after the Gibson scene in it. Fan-made preservation project. The new ports are released under MIT; the original `.scr` belongs to its unknown author.
