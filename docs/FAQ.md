# Frequently Asked Questions

## About the project

**Who made the original screensaver?**
Unknown. The binary circulated on freeware download sites around 2005 under
the publisher name "Codon4". If you have any information about the original
author, please open an issue — proper credit is the goal.

**Is this affiliated with the movie Hackers?**
No. This is a fan-made preservation project. It is not affiliated with,
endorsed by, or connected to the makers of *Hackers* (1995). The only
relationship to the film is that the visuals are modeled after the Gibson
scene in it.

**Is the original .scr safe to run?**
It is a 2005-era Windows binary distributed as freeware. As far as we can
tell it's clean, but treat any vintage binary with reasonable caution —
scan it, and run it only if you're comfortable. The new ports in this repo
are clean-room reimplementations and contain no code from the original.

**Why does my antivirus flag the APK?**
The release APK is signed with a debug key and sideloaded, so it has no
reputation with AV vendors. That's expected for any unsigned-reputation
sideload. The app requests zero permissions; its only network use is the
optional built-in updater, which queries the GitHub API for the latest
release.

## Using the ports

**How do I set it as my screensaver on Android?**
Settings → Display → Screen saver (or "Daydream") → pick *Gibson
Screensaver*. Some skins hide it under Settings → Display → Advanced.

**How do I set it on Android TV?**
Settings → Screen saver → pick it, or just launch the app from your app
row — it also works as a standalone preview.

**Can I use it as a live wallpaper?**
Yes — long-press your home screen → Wallpapers → Live wallpapers →
*Gibson Reborn*.

**How do I use it on Linux?**
`cd linux && make && ./gibson_screensaver`, or `sudo make install` to
register it with xscreensaver. Details in `linux/README.md`.

**How do I run the web version?**
Serve the `web/` folder with any static file server, e.g.
`cd web && python -m http.server` then open `http://localhost:8000`.
Opening index.html directly may work in some browsers, but a server is
recommended because it loads texture files.

**Why doesn't the original .scr show up in my screensaver list?**
On 64-bit Windows it must go in `C:\Windows\System32` (yes, System32 even
on 64-bit — screensavers are 32/64-bit matched to the system). Right-click
→ Install usually handles this for you.

## Development

**How do I build the Android port?**
See `README.md` — `cd android && ./gradlew assembleDebug`. You need a
JDK 17+ and the Android SDK with platform 34.

**Can I change the speed / density / colors?**
Yes — every port has settings: the Android app has a full neon settings
panel (fly speed, density, themes, graphics quality, FPS limit, and more),
the web version has a settings panel behind the ⚙ icon, and the Linux
port takes equivalent CLI flags (`gibson_screensaver --help`).

**Can I contribute?**
Yes — see CONTRIBUTING.md. Especially welcome: screenshots of the original
screensaver running, information about the original author, and ports to
other platforms (macOS, Windows native, iOS, etc.).
