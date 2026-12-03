# Guides

## Guide: original screensaver on Windows

1. Download `Gibson.Screen.Saver.scr` — from the `vnotavalable` release or
   `original/` in this repo.
2. Right-click the file → **Install**. Windows opens Screen Saver Settings
   with it already selected.
3. Manual method: copy the file to `C:\Windows\System32`, then open
   Settings → Personalization → Lock screen → Screen saver and pick it.
4. To configure: the original had a settings dialog with **Reflections**,
   **Show FPS**, and **Number of Pulses** sliders, persisted under
   `HKCU\SOFTWARE\Gibson Screen Saver`.

## Guide: Android screensaver (Daydream)

1. Install the APK from Releases (or build it — see README).
2. Settings → Display → **Screen saver** → choose *Gibson Screensaver*.
3. To trigger it manually: Settings → Screen saver → *Start now*.

Samsung: Settings → Display → Screen saver (under Advanced features on
some models). Stock Android: Settings → Display → Screen saver.

## Guide: Android TV

1. Sideload the APK (`adb install app-debug.apk` works from a PC).
2. Settings → Device Preferences → Screen saver → *Gibson Screensaver*.
3. Or launch it directly — the app has a leanback launcher entry and
   appears in the TV app row.

## Guide: live wallpaper

1. Long-press your home screen → Wallpapers → Live wallpapers.
2. Pick *Gibson Screensaver* → Set wallpaper.

## Guide: Linux / xscreensaver

```bash
cd linux
sudo apt install libgl1-mesa-dev libx11-dev   # Debian/Ubuntu
make
./gibson_screensaver                          # run fullscreen
sudo make install                             # register with xscreensaver
```

After `make install`, it appears in xscreensaver-demo's hack list.
To test a window embedding: `xwininfo` → pick a window, pass its ID:
`./gibson_screensaver --window-id 0x...`

## Guide: web version / self-hosting

```bash
cd web && python -m http.server 8000
# open http://localhost:8000
```

To host permanently: drop the three files (`index.html` + textures) on
GitHub Pages, Netlify, any static host, or an existing site. No build
step, no dependencies.

## Guide: extracting resources from the original .scr yourself

The `.scr` is a normal PE executable. Resources live in `.rsrc`:

```python
import pefile
pe = pefile.PE("Gibson.Screen.Saver.scr")
for rsrc in pe.DIRECTORY_ENTRY_RESOURCE.entries:
    ...  # walk to RCDATA entries 112, 114, 128, 130 — raw 24-bit BMP pixel data
```

Full walkthrough and what each resource contains: `docs/REVERSE-ENGINEERING.md`.

## Recommended settings (tested on a Galaxy S22 Ultra)

The Android port's settings (preview app → **Settings**, or the gear in
Daydream/wallpaper settings):

| Setting | Recommended | Notes |
|---|---|---|
| Fly speed | **9x** (default) | 15–20x feels closer to the film's rapid cuts; below 5x gets sleepy |
| Tower density | **60–70%** | ~40% for older/slower devices |
| Code scroll speed | **35%** (default) | Matches the original's drift |
| Number of pulses | **18** (default); **up to 30** on TVs | Pulses sell the "data flowing" look on big screens |
| Skyline survey | **On** | The signature rise-above-the-city moment from the original |
| Theme | Classic Cyan for authenticity | The other four are variants — Da Vinci Magenta is the film's virus color |

**Power/battery:** as a Daydream or wallpaper it renders at display
refresh (up to 120fps on capable panels) — on battery, lowering pulse
count and density is the cheapest way to cut GPU load. On TV boxes,
leave defaults; they're the lightest draw the scene can do while still
looking right.
