# Changelog

## 2.0.0

The app is new inside: the desktop app's core and features, except its debugger, with
the controls and pages of the newer FujiNet Go apps.

**From 1.0.0, 1.0.3 or 1.0.4 you must uninstall first**, because they were signed with
another key. That deletes their ROMs, settings and SD files: save the disks you want to
keep. An update from 1.0.2 keeps your ROMs, machine, TV and artifact settings, vibration,
stick mode, and FujiNet's hosts and SD files.

### Added
- **FujiDOS** is the disk ROM, in place of HDB-DOS: `CONFIG`, `LOBBY`, `TIME$` and `N:`
  work from BASIC.
- **The machine's own keyboard** on the screen, with several keys at once and keys that
  repeat, and a row of commands over it.
- **Right or left joystick**, analog or digital, with two buttons on a CoCo 3.
- **Gamepads, keyboards and TV remotes**, with a page to map them, for two players.
- **ROMs by any name**, one, many or a `.zip`: the app knows each by what is in it.
  Color BASIC 1.0 to 1.2 and Extended Color BASIC 1.0 work as well.
- S-Video and both composite inputs, five kinds of artifact color, a 6309, smooth
  scaling, volume, swapped sides, an external FujiNet, FujiNet's log, and built-in Help.
- Disks can be imported to FujiNet's SD folder, and saved out of it.

### Changed
- The picture is drawn on the GPU and paced by the display, and sound goes out on
  Android's low-latency path.
- Machine and picture settings apply at once.
- FujiNet's firmware is at a fixed version. Its web page's Restart works,
  and so does editing a host there.
- FujiNet's web page is for the device alone, on port 64002. It was on port 8002.
- 32-bit x86 is no longer built.

## 1.0.4

### Changed
- **The bundled FujiNet runtime is rebuilt from upstream `master`
  (`13465cdd`).** The previous build came from `force-mbedtls-3`, a branch that
  was never merged, so the runtime had been standing still while upstream moved
  on. The Mbed TLS 3.x requirement it was branched for has landed, and this
  picks up the device-chain rework and the Drivewire cassette media format
  alongside it.

## 1.0.3

### Changed
- **The bundled FujiNet runtime no longer builds against Mbed TLS 4.x.** That
  release removed the low-level crypto headers the runtime's TLS backend needs
  and split the rest into a separate library, so a build machine whose system
  Mbed TLS had moved to 4.x could produce a runtime with broken TLS instead of
  failing outright. The build now requires a 3.x install, or stops and says so.

### Added
- Gmail message composition, and calendar events that can be created and
  edited rather than only read.

## 1.0.2

### Added
- **Every on-screen control now answers with a tactile blip.** Until now only
  the emulated machine's own controls -- the CoCo keyboard, the joystick and
  the fire buttons -- pulsed under a fingertip, while the app's own controls
  said nothing back. The toolbar buttons, everything in Settings (both haptics
  switches, the machine, display and artifact pickers, Reset, Apply and
  Cancel), the Analog/Digital joystick toggle and the first-run ROM-import gate
  now give the same short confirmation.
- **A third haptics switch, "Interface haptics", in Settings.** It governs the
  app's own controls only, so the toolbar and the dialogs can be silenced
  without giving up the pulse under the keyboard and the joystick, or the other
  way round. It is on by default, and its pulse is deliberately lighter than a
  keypress: tapping Settings is incidental, pressing a key is the point.

## 1.0.1

### Changed
- The in-process FujiNet runtime is now built from fujinet-firmware's
  `add-google-calendar` branch (`cd7c0eb`), which adds the **CALENDAR, GCAL
  and ICAL network protocols**: a program running on the emulated CoCo can
  open `CALENDAR:`, `GCAL:` and `ICAL:` URLs on the N: device and read a
  Google Calendar or iCalendar feed straight off the network device.

## 1.0.0

Google Play readiness release.

### Changed
- **Tandy BASIC ROMs are no longer bundled.** Release builds ship only the
  freely redistributable HDB-DOS ROMs; on first run a ROM gate imports the
  user's own `bas13`/`extbas11`/`coco3` dumps (per-slot, size-verified, CRC
  checked with a warning for non-reference revisions). Dev builds may still
  bundle them via `-PcocoRoms=true`, which release builds refuse; a
  `verifyNoEmbeddedRoms` byte-probe additionally guards
  `assembleRelease`/`bundleRelease`.
- The Settings machine list only offers machines whose ROM set is present,
  and session start auto-selects a bootable machine.
- Shipped HDB-DOS ROMs now stage per-file (fill-missing), so importing a ROM
  before first boot no longer prevents HDB-DOS/DriveWire from staging.
- Cleartext HTTP scoped to the loopback FujiNet web UI via a network
  security config; release builds carry full native debug symbols.

### Added
- Release signing via `keystore.properties`, `tools/release-play.sh`
  (signed AAB), privacy policy under `docs/`, and a Play submission
  checklist.

## 0.1.0 (initial)

First cut of **FujiNet Go CoCo** — Android Tandy Color Computer emulation with an
integrated, in-process FujiNet, following the FujiNet Go 800 / Adam / Apple2
pattern.

### Added
- **XRoar 1.11 core, headless on Android.** A subset of XRoar's C sources is
  compiled into `libcococore.so` with a generated Android `config.h` (no
  SDL/GTK/X11/WASM/OpenGL) and custom Android UI/audio/joystick modules
  (`xroar_android/`). The core is driven one frame per `xroar_run()` on a worker
  thread; frames (`VO_RENDER_FMT_RGBA32`) blit straight to an `ANativeWindow`.
- **In-process FujiNet (COCO target)** built as `libfujinet.so` and `dlopen`'d,
  joined to XRoar over the **Becker port (DriveWire-over-TCP)** on loopback TCP
  65504. XRoar's `becker.c` is replaced with a lazy-connect variant so ordering
  and machine-switch reconnects are robust.
- **CoCo 2 ↔ CoCo 3 switching** at runtime (restarts XRoar with the matching
  HDB-DOS Becker ROM; FujiNet stays up).
- **RGB ↔ Composite** display switching on the CoCo 3 (live `-tv-input`).
- **Analog joystick** (on-screen pad + physical gamepad) mapped to the CoCo's two
  6-bit DAC axes, plus fire button(s); on-screen **CoCo keyboard** emitting XRoar
  hkbd scancodes.
- **FujiNet WebUI** served on port 8002, opened from the in-app FujiNet button.
- Packaged as an Android **game** (`appCategory`/`isGame`, ADPF performance hints
  so vendor game governors like MediaTek GameTime engage); portrait & landscape
  layouts.
- Bundled CoCo system ROMs (`bas13`, `extbas11`, `coco3`) and HDB-DOS Becker ROMs
  (`hdbdw3bck`, `hdbdw3bc3`); launcher icon + UI accent in CoCo green (`#8BC34A`).
