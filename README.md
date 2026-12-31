# FujiNet Go CoCo

A Tandy Color Computer 2 and 3 with a [FujiNet](https://fujinet.online/) in them,
for Android phones, tablets and TVs. Boot into FujiNet's CONFIG, browse a network
host, boot a disk over the network and play others online, all in one app. The
Android sibling of
[FujiNet Go CoCo Desktop](https://github.com/FujiNetWIFI/fujinet-go-coco-desktop).

- **The Color Computer** is XRoar's: a CoCo 3 with 512K or a CoCo 2 with 64K, with a
  6809 or a 6309.
- **FujiNet's own firmware** runs inside the app, and the machine talks to it over
  DriveWire. The disk ROM is FujiDOS, which adds `CONFIG`, `LOBBY` and `N:` to BASIC.
- **Tandy's ROMs are not included.** Import your own, under any names or in a `.zip`:
  the app knows them by what is in them.

## Updating from 1.x

Android updates an app only when both versions have the same signing key. 2.0.0 has the
release key, as 1.0.2 had. **1.0.0, 1.0.3 and 1.0.4 had another one**, and must be
uninstalled first. That deletes their ROMs, settings and the disks on FujiNet's SD card,
so save any disks you want to keep before you uninstall.

## The controls

An analog or digital joystick with its buttons, for the right or the left port, and the
machine's own keyboard are on the screen, with a row of common commands. Gamepads,
keyboards and TV remotes work as well, and the joysticks can be mapped to keys and
buttons.

## Made for playing

- The machine keeps its own clock and is paced by the display, whatever the
  screen's rate.
- The controls are read just before each frame.
- Sound goes out on Android's low-latency path (AAudio, through Oboe).
- Pictures are drawn on the GPU, on their own thread.

## Building

JDK 21, the Android SDK (compile SDK 36), the NDK version named in
`tools/fujinet/build-fujinet.sh`, `bash`, `git`, `python3`, `cmake`.
`local.properties` holds `sdk.dir`.

```bash
tools/build.sh :app:assembleDebug                      # every ABI
tools/build.sh -Pabi=arm64-v8a :app:assembleDebug      # one, faster
tools/build.sh :app:testRigUnitTest                    # unit tests
tools/build.sh :app:connectedRigAndroidTest            # on a device, beside the app; its ROMs are imported apart
COCO_ROMS=~/roms tools/release-play.sh                 # signed APK and AAB
```

The build fetches its own sources at fixed versions:

| What | Where it is pinned |
|---|---|
| The desktop app's session, input and keyboard | `tools/core/stage-core.sh` |
| XRoar, FujiDOS | the desktop app at that version |
| FujiNet firmware, Mbed TLS | `tools/fujinet/build-fujinet.sh` |

What Android needs differently is in `tools/core/patches/`; the generated trees are
not committed. To change one, edit a copy of the staged tree and run
`tools/core/export-patches.sh`.

## Inside

| Part | Where |
|---|---|
| Picture and pacing | `app/src/main/cpp/display.cpp`, `pacer.h` |
| Sound | `app/src/main/cpp/audio_android.cpp` |
| Bridge to Kotlin | `app/src/main/cpp/jni_bridge.cpp` |
| Touch controls | `ui/ControlsView.kt`, `ui/Layout.kt`, `ui/ControllerArt.kt`, `ui/KeyCaps.kt` |
| ROMs and disks | `Roms.kt`, `Media.kt` |
| Menus and pages | `ui/Screens.kt`, `ui/DisksPage.kt`, `ui/RomsPage.kt` |
| Help | `app/src/main/assets/help.md` |

The machine dials FujiNet's Becker port, 65504. FujiNet's web page is on 64002. Both are
on the device alone.

## License

GPL-3.0; see [LICENSE](LICENSE), [COMPLIANCE.md](COMPLIANCE.md) and
[THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md). "Tandy" and "Color Computer" name the
machines; this project is not affiliated with or endorsed by their owners.
