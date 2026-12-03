# Reverse Engineering: Gibson.Screen.Saver.scr

Analysis of the original ~2005 freeware Windows binary (708,992 bytes).
The `.scr` is a standard 32-bit Windows PE executable — Windows screensavers
are just EXEs that respond to `/s`, `/c`, and `/p` arguments.

## Toolchain

```
file, strings, objdump/PE resource walk (python + pefile), ImageMagick
```

## PE structure

| Section | Size | Notes |
|---|---|---|
| `.text` | ~90 KB | Compiled code; MSVC, references `opengl32.dll`, `glu32.dll`, `gdi32`, `advapi32` (registry), `comctl32` (sliders) |
| `.rsrc` | ~605 KB | Nearly all of the binary: textures + settings dialog |
| `.reloc`, `.data` | small | — |

The bulk of the file being `.rsrc` means the "game engine" is tiny — the
visual identity lives entirely in the resource textures below.

## Version info / authorship

`VS_VERSION_INFO` exists but contains **no author, company, or product name**
— consistent with the original author's identity being unknown (the file
circulated under the publisher name "Codon4" on download.com-era sites).

## Settings dialog

A dialog template (with preview bitmap `texture_130`) exposes:

- **Reflections** (slider)
- **Show FPS** (checkbox)
- **Number of Pulses** (slider)

Persisted under `HKCU\SOFTWARE\Gibson Screen Saver`.

## Extracted resources (`original/extracted/`)

| Resource | Size | Contents |
|---|---|---|
| `texture_112.png` | 256×256 | **Scrolling code columns** — cyan code text on black; the tower face texture |
| `texture_114.png` | 256×256 | **Circuit-board traces** — the floor plane |
| `texture_128.png` | 256×256 | **Dense code/UI panels** — secondary tower text |
| `texture_130.png` | 64×64 | Dialog preview thumbnail |

These are the actual 2005 art assets. The new ports combine 112 + 128 into a
512×256 atlas so different towers show different text, and tile 114 as the
floor — a faithful recreation rather than a look-alike.

## Reconstructed renderer design

From the strings and resources, the original was an OpenGL app with:

- a grid of textured boxes (the "towers") whose code texture scrolls upward
- a reflective/texture floor (the circuit board)
- "pulses" — bright streaks travelling down the lanes between towers
- a forward-moving camera at street level between towers

All three ports in this repo implement that same design:

- `android/` — Kotlin, OpenGL ES 2.0, single baked draw call
- `linux/` — C, GLX/X11, OpenGL 2.1
- `web/` — JavaScript, WebGL 1.0

The three renderers share identical constants (grid 24×60, cell 3.0,
speed 9, density 0.55) and nearly identical GLSL, so each is a readable
specification of the others.
