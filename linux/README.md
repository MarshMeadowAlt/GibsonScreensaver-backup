# Gibson Screensaver — Linux port

OpenGL (GLX/X11) port of the Gibson flythrough. Self-contained: one C file, no
dependencies beyond X11 and OpenGL 2.1.

## Build

    make            # or: gcc -O2 -o gibson_screensaver gibson_screensaver.c -lGL -lX11 -lm

Debian/Ubuntu deps: `sudo apt install libgl1-mesa-dev libx11-dev`

## Run

    ./gibson_screensaver              # fullscreen window; any key/button to exit
    ./gibson_screensaver -window-id <XID>   # render into an existing window

## xscreensaver integration

`make install` copies the binary and `gibson_screensaver.xml` so it appears in
xscreensaver's hack list (requires xscreensaver installed).

## Notes

Textures are generated procedurally at startup (code-strip atlas + circuit
floor) so no data files are needed. To use the actual textures extracted from
the 2005 Windows binary instead, drop `original/extracted/texture_*.png` next
to the binary and wire up `stb_image.h` (already vendored here) — the loader
hook is left as an exercise, or see the Android `TextureFactory` for the atlas
layout.
