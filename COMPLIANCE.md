# Licensing and compliance

| Component | License | How it enters the build |
|---|---|---|
| This app | GPL-3.0-or-later | this repository |
| FujiNet Go CoCo Desktop's core (session, input, keyboard) | GPL-3.0-or-later | fetched at a fixed version by `tools/core/stage-core.sh` |
| XRoar 1.11, Ciaran Anscomb | GPL-3.0-or-later | the same, at the desktop's version of it |
| FujiDOS 1.0, Rich Stephens, from HDB-DOS 1.5 | freely redistributable | the same |
| FujiNet firmware | GPL-3.0-or-later | `libfujinet.so`, built by `tools/fujinet/build-fujinet.sh` |
| Mbed TLS | Apache-2.0 or GPL-2.0-or-later | built with the firmware |
| Oboe, AndroidX, Jetpack Compose, Kotlin | Apache-2.0 | Gradle |

The combined work is distributed under **GPL-3.0**. This repository, with the
sources its scripts fetch, is the corresponding source.

## Changes to other people's code

- The desktop core and XRoar: the desktop's own edits, then `tools/core/patches/`, one
  file for each purpose.
- FujiNet firmware: `tools/fujinet/build-fujinet.sh` holds every change (a shared
  library, an entry point the app calls, Android's paths, and Mbed TLS).

## ROMs

No ROM of Tandy's is in the app or in this repository: not Color BASIC, Extended Color
BASIC or Super Extended Color BASIC. The core reads the user's own from the app's
private storage.

FujiDOS, the disk ROM, is in the app. It is HDB-DOS 1.5 (Copyright 2004 Boisy G. Pitre,
with contributions from Robert Gault, David Ladd and Darren Atkinson; source in the
NitrOS-9 ToolShed) with FujiNet commands added. Its repository has no license file yet.

`tools/release-play.sh` looks for the ROMs in every file of a release before it passes.
