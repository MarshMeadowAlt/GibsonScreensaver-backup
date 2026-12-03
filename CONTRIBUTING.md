# Contributing

All contributions welcome — this is a preservation project, and the more
eyes on it the better it stays alive.

## Especially wanted

- **Info about the original author** — the 2005 .scr circulated as
  "Codon4". Any leads, archived pages, or receipts: open an issue.
- **Screenshots/clips of the original** running, to compare against.
- **Ports** to other platforms (Windows native, macOS, iOS, consoles…).
- **Renderer improvements** — see the Roadmap in README.md.

## Guidelines

- The three ports (android/, linux/, web/) intentionally share constants
  and shader code — keep them in sync when changing the look.
- Keep dependencies minimal; the Android app currently uses zero
  third-party libraries.
- The original .scr and its assets are NOT yours or mine — don't relicense
  them. New code goes under MIT.
- Test on real hardware where possible (the Android port was developed
  against a physical Galaxy S22 Ultra, no emulators).

## Reporting issues

Include your platform, OS version, and what you expected vs. saw. For
rendering bugs, a screenshot helps a lot.
