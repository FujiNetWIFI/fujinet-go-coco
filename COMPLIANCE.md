# Licensing & Compliance

FujiNet Go CoCo is a **combined work** of several components under different
licenses. This note summarises the obligations; it is not legal advice.

## Components

| Component | License | Role |
|---|---|---|
| FujiNet Go CoCo (this repo: app, host, build glue) | GPLv3 | Android app + native integration |
| XRoar 1.11 | GPLv3-or-later | Emulator core (`libcococore.so`) |
| fujinet-pc (COCO target) | GPLv3 | In-process FujiNet runtime (`libfujinet.so`) |
| Mbed TLS | Apache-2.0 / GPL-2.0 | TLS for the FujiNet runtime |
| HDB-DOS (Becker/DriveWire) | Freely redistributable | CoCo disk DOS over the Becker port |
| Tandy/Microware Color BASIC, Extended/Super Extended BASIC ROMs | **Copyright Tandy/Microware** | CoCo system ROMs |

## Effective license of the combined work

XRoar and fujinet-pc are both **GPLv3**, so the combined application is governed
by the **GNU General Public License v3**. Source for all GPL components is the
local checkouts named in [README.md](./README.md); this repository's own sources
are GPLv3.

## ROM copyright policy — Tandy BASIC ROMs are NOT bundled in release builds

The Tandy/Microware Color Computer **system ROMs** (Color BASIC `bas13`,
Extended Color BASIC `extbas11`, and the CoCo 3 Super Extended Color BASIC
`coco3`) are **copyrighted by Tandy/Microware** and are *not* covered by the
GPL. Distributable builds of this app therefore ship **none of them**: on
first run the app shows a ROM gate (`ui/RomGate.kt`) where the user imports
their own dumps into app-private storage via the Storage Access Framework.

For local development convenience only, `-PcocoRoms=true` stages the BASIC
ROMs from a local `COCO_ROMS_SRC` checkout into the debug build. This flag is
mechanically refused for release builds (the build throws), and
`verifyNoEmbeddedRoms` (`tools/xroar/verify-no-roms.py`) additionally probes
the merged release assets and native libraries for the ROMs' bytes before
`assembleRelease`/`bundleRelease` can package anything — the check fails
closed if it cannot run.

The **HDB-DOS** Becker ROMs (`hdbdw3bck`, `hdbdw3bc3`) are freely redistributable
and remain bundled.

## Notes

- XRoar's `becker.c` is replaced with a lazy-connect variant
  (`tools/xroar/support/becker.c`); it remains GPLv3 and the change is documented
  in that file's header.
- See [THIRD_PARTY_NOTICES.md](./THIRD_PARTY_NOTICES.md) for upstream attributions.
