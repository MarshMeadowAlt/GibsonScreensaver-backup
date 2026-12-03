# Gibson Screensaver

> The supercomputer city from *Hackers* (1995) — preserved as a Windows screensaver.

![Platform](https://img.shields.io/badge/platform-Windows-blue)
![Era](https://img.shields.io/badge/era-1995-00c8c8)
![Status](https://img.shields.io/badge/status-preserved-orange)
![Type](https://img.shields.io/badge/type-.scr%20screensaver-lightgrey)

If you've seen *Hackers*, you know the scene: the Gibson, a supercomputer whose file system is rendered as a city of translucent blue towers — scrolling columns of text rising out of a black circuit-board floor. It's one of the most iconic depictions of cyberspace ever put on film.

This repository preserves a rare freeware screensaver that recreates that fly-through on your desktop.

## Download

The original project site is offline, so **[Releases](../../releases)** is now the home of this screensaver — grab `Gibson.scr` from the latest release there.

## Installation

1. Download `Gibson.scr` from [Releases](../../releases).
2. **Easiest:** right-click the file → **Install**. Windows opens Screen Saver Settings with it selected.
3. **Manual:** copy the file to `C:\Windows\System32`, then open **Settings → Personalization → Lock screen → Screen saver** and pick it from the list.

## Compatibility

This screensaver dates to the Windows 98/XP era. On modern Windows (10/11):

- It generally still runs, since `.scr` files are just executables — but expect an old-school fixed resolution and no multi-monitor awareness.
- If it misbehaves, try right-click → **Properties → Compatibility → Windows XP (Service Pack 3)**.
- As with any vintage binary found on the internet, scan it before running.

## Provenance

**I did not make this.** This is a rare find that has all but vanished from the web — most original mirrors and forum attachments from the mid-2000s are long dead. It appears to be the *Gibson Screen Saver* released around 2005 under the name **Codon4**, but I can't confirm that.

**If you know who originally made this, or where it came from, please [open an issue](https://github.com/MarshMeadow/GibsonScreensaver/issues)** — I'd love to credit the author properly and document its history.

## Related Projects

If you're looking for a modern, actively maintained take on the same idea:

- **[XScreenSaver — "Gibson" hack](https://www.jwz.org/xscreensaver/)** — jwz's recreation, ships with XScreenSaver (Linux, macOS, Windows via ports)
- **[paulkiernan/gibson-screensaver](https://github.com/paulkiernan/gibson-screensaver)** — a from-scratch Rust/wgpu rewrite with native hosts for macOS, Windows, Linux, and the web

## Disclaimer

This repo exists for **preservation and archival** of a piece of internet ephemera. It is not affiliated with or endorsed by the creators of *Hackers* (1995). All credit for the screensaver itself belongs to its unknown original author.
