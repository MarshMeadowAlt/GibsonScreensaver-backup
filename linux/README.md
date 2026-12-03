# Gibson Screensaver Reborn — Linux port

OpenGL (GLX/X11) port of the Gibson flythrough. Self-contained: one C file, no
dependencies beyond X11 and OpenGL 2.1. An inspired modern recreation of the
original ~2005 Windows `.scr` (author unknown) — same settings as the Android
and web ports.

## Build

    make            # or: gcc -O2 -o gibson_screensaver gibson_screensaver.c -lGL -lX11 -lm

Debian/Ubuntu deps: `sudo apt install libgl1-mesa-dev libx11-dev`

## Run

    ./gibson_screensaver              # fullscreen window; any key/button to exit
    ./gibson_screensaver -window-id <XID>   # render into an existing window

## Options (same settings as the other ports)

    --speed <2-25>        fly speed (default 9)
    --density <20-90>     tower density % (default 55)
    --scroll <5-100>      code scroll speed % (default 35)
    --pulses <0-40>       data pulses (default 18)
    --brightness <50-200> brightness % (default 100)
    --fps <0|30|60|90|120>  frame-rate cap, 0=uncapped
    --theme <name>        cyan | green | amber | magenta | white
    --no-survey           disable the periodic skyline flyover
    --no-fog              disable distance fog
    --straight            fly a fixed lane (no drifting)
    --help                usage

Example: `./gibson_screensaver --theme magenta --density 70 --fps 60`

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
