# Getting started

FujiNet Go CoCo is a Tandy Color Computer 2 or 3 with a FujiNet. The FujiNet runs inside the app, so the machine starts straight into CONFIG and can boot disks from the network.

1. **Import the ROMs.** Tandy's ROMs are not part of the app. **Import ROMs…** takes your own, in any number of files, whatever their names. See [ROMs](#roms).
2. **Pick a disk in CONFIG.** Choose a host (the SD folder or a server on the network) and a disk image on it, and the machine boots it. See [FujiNet](#fujinet).
3. **Or bring a disk of your own.** **Disks** in the menu copies images into FujiNet's SD folder, for CONFIG to mount. See [Disks](#disks).
4. **Change the machine.** [Settings](#settings) has the model, the TV input and the colors.

## This Help

The box at the top finds every section that has all the words you type. The **?** on a page opens the topic for that page.

# The screen

The picture is at the top, with the joystick and the keyboard under it. Hold the device sideways and the joystick moves to both sides of the picture. A small screen has room for the joystick or the keyboard: showing one puts the other away. The two buttons at the top choose what is shown, for upright and for sideways each.

The menu is the button with three lines; with a TV remote or a gamepad, press **Back**. The dot in the bar is lit while the machine is connected to FujiNet.

Messages (a disk imported, a gamepad connected) show for a few seconds over the picture.

## Reset and power

- **Power cycle** is the power switch: the machine starts again from nothing, FujiNet with it, and boots into CONFIG. It is the way out of a program.
- **Reset** is the button at the back of the machine. FujiNet carries on.

## Behind other apps

The machine and FujiNet keep running while you use another app, so a network session stays connected. A notification shows they are running. They are silent there unless **Sound behind other apps** is on in [Settings](#settings). **Shut down**, in the menu and in the notification, stops everything.

## On a TV

Many TVs have no file picker. There are two other ways to bring in ROMs and disks:

- **From a file manager app**: choose the file and open it with, or share it to, FujiNet Go CoCo.
- **From a computer**: copy the files to the TV's folder `Android/data/online.fujinet.go.coco/files`, for example with `adb push`, then choose **Import ROMs…** or **Import disks to SD…** in the app. It takes them in and empties the folder.

A disk that you save from the app goes to the folder `exported` there. CONFIG boots disks from the network without any of this.

# Controllers and keys

The machine has a keyboard and two joystick ports, right and left. What is held lights up, whoever holds it, so the screen also shows what a gamepad or a keyboard does.

## The keyboard on the screen

It is the keyboard of the machine that runs: 53 keys on a CoCo 2, and F1, F2, CTRL and ALT as well on a CoCo 3. Where that would make keys too small for fingers, the same keys are in ten columns.

- **SHIFT**, **CTRL** and **ALT** wait for the next key, and let go after it. Held, they work as on a real keyboard.
- Two keys and more can be held at once, for games.
- A key that is held repeats. The CoCo's own keyboard does not: **Keys repeat** in Settings turns it off. The arrows, the space bar, CLEAR and BREAK never repeat, because games want them held.
- **SHIFT** and **0** changes between capitals and small letters, which a CoCo 2 shows as reversed capitals.

The row over the keys types a command: `RUNM"`, `DIR`, `DOS`, `CONFIG` or `LOBBY`. Finish it with a name or a number, and ENTER.

## The joystick on the screen

- **The stick** moves from where your thumb comes down, as far as it goes: the machine reads a position. **ANALOG** turns it into a **DIGITAL** stick, which goes to the stop in eight directions, for games that want that.
- **The buttons** are beside it: two on a CoCo 3, one on a CoCo 2. A thumb laid across holds both.
- **RIGHT** says which joystick it is. Most games for one player want the right one; tap it for the **LEFT** one.

**Swap sides** in Settings puts the stick under the right thumb.

## Gamepads

USB and Bluetooth gamepads are picked up as they are connected.

| Gamepad | Joystick |
|---|---|
| Left stick | the stick, as far as it goes |
| D-pad | the stick, to the stop |
| A | button 1 |
| B | button 2, on a CoCo 3 |
| Guide, Back | the menu |

The first pad is the right joystick, the second the left. Or choose a joystick for each in **Controllers and keys**, which is remembered. **Analog sticks** there, turned off, makes a pad's stick go to the stop too.

## TV remote

The arrows are the arrow keys and **OK** is ENTER, which is what CONFIG asks for. **Rewind** is BREAK. For the other keys press **Play/Pause**, or choose **Keyboard** in the menu: the keyboard comes up under the picture, the arrows go from key to key and **OK** presses one. **Back** puts it away.

## Hardware keyboard

Each key is the CoCo key in the same place, so some symbols are not where their caps say. These are the ones that differ on a US keyboard:

| CoCo key | Key |
|---|---|
| `:` and `*` | <kbd>-</kbd> |
| `-` and `=` | <kbd>=</kbd> |
| `@` | <kbd>[</kbd> |
| BREAK | <kbd>Esc</kbd> |
| CLEAR | <kbd>Home</kbd> |
| CTRL (CoCo 3) | <kbd>Ctrl</kbd>, <kbd>Caps Lock</kbd> |
| ALT, F1, F2 (CoCo 3) | the same |

With SHIFT the symbols are the CoCo's as well: <kbd>Shift+2</kbd> is `"`.

The joysticks have no keys until you give them some under **Map**. The app keeps <kbd>F9</kbd> (joystick on the screen), <kbd>F11</kbd> (full screen), <kbd>F12</kbd> (menu) and <kbd>Ctrl+Shift+H</kbd> (Help).

## Map

Under **Map**, pick a control and press the key or the gamepad button it should have. A key or a button does one thing: giving it a new job takes it from the old one, and a key that moves a joystick no longer types. The bin takes both off a control, and **Defaults** puts everything back. **Show bindings on the controls** writes them on the screen's controls.

# ROMs

**ROMs** in the menu lists both machines and what they still need. A file can have any name: the app knows it by what is in it. A zip of several is fine.

| Machine | Needs |
|---|---|
| Color Computer 3 | Super Extended Color BASIC (32K) |
| Color Computer 2 | Color BASIC 1.0 to 1.3 (8K) and Extended Color BASIC 1.0 or 1.1 (8K) |

The disk ROM, FujiDOS, is part of the app. ROMs that 1.x of this app had are taken over.

# Disks

**Import disks to SD…** copies images into FujiNet's SD folder. CONFIG lists them under the host **SD** and mounts them. An image is a `.dsk`, `.os9` or `.vdk` disk, a `.cas` or `.wav` tape, or a `.zip` of them.

A disk with the name of another one that is there gets a number, so nothing is written over.

## Saving a disk

The button beside an image saves a copy outside the app, with everything the machine has written to it. The bin deletes the app's copy.

# FujiNet

The FujiNet is FujiNet's own firmware, running inside the app. It is on the CoCo's cartridge port, and the machine boots from it into CONFIG.

## CONFIG

CONFIG is FujiNet's program for choosing what to boot: the SD folder and servers on the network. Its bottom lines say which keys do what.

## FujiDOS

The disk ROM is FujiDOS: HDB-DOS with FujiNet commands. At the BASIC prompt `CONFIG` and `LOBBY` go to CONFIG and to the game lobby. `TIME$`, `DATE$` and `IP$` ask the FujiNet, and `OPEN "I",#1,"N:https://..."` reads a file from the network.

## Configuration

**Configuration** opens FujiNet's own settings page: hosts, disks and the rest. Only this device can reach it.

**Restart FujiNet** starts FujiNet again, and the machine with it.

## The console log

**Console log** shows what FujiNet prints, following the end while you are at the bottom. **Copy** puts it on the clipboard.

## An external FujiNet

**External FujiNet** in Settings skips the built-in one: the app connects to the address you give, for example `192.168.1.100:65504`, where another FujiNet listens on its Becker port. Use that FujiNet's own page and log.

# Settings

## Machine

- **Model** is what the app is: a Color Computer 3 with 512K, or a Color Computer 2 with 64K. A model without its ROMs opens the [ROMs](#roms) page.
- **Processor** is the 6809 that Tandy built in, or the 6309 that some people put in its place.

Both start the machine again.

## Picture

- **TV input** is the cable. **Composite** gives the red and blue that many games make from patterns: if they are the wrong way round, choose the other composite. **RGB** is the CoCo 3's own monitor, and **S-Video** has no such colors. A CoCo 3 program may ask which one you have.
- **Artifact colors** is how those composite colors are made: **Simple** has clean ones, and **Simulated NTSC** is nearest to a television, and the most work.
- **Smooth scaling** blends the pixels when the picture is stretched.
- **Full screen** hides the system's bars.

They change at once.

## Sound

- **Volume** is the machine's own, under the device's.
- **Sound behind other apps** keeps it audible while you use something else.

# Troubleshooting

- **FujiNet is not connected**: it is still starting, or it is external and cannot be reached. If it stays so, choose **Power cycle**.
- **BASIC's OK comes up, and not CONFIG**: type `CONFIG` and ENTER, or choose **Power cycle**.
- **The colors are wrong**: red and blue change places in many games from one start to the next, as on the real machine: choose **Reset**, or the other composite input. With **RGB**, games made for a television have stripes.
- **A game ignores the joystick**: it may read the other one. Tap **RIGHT** on the screen.
- **The stick drifts, or a game steers by itself**: try the **DIGITAL** stick, or choose *Nothing* for the gamepad in [Controllers and keys](#controllers-and-keys).
- **A model is greyed out**: a ROM is missing. See [ROMs](#roms).
- **No sound**: check both volumes. Another app may have the sound: leave this one and come back.
- **It stops in the background**: some devices stop apps to save power. Allow this one to run in the background in the device's battery settings.

# About and licenses

FujiNet Go CoCo is free software under the GNU General Public License, version 3 or later. Copyright © 2026 Thomas Cherryhomes.

- **The Color Computer** is Ciaran Anscomb's XRoar (GPL-3.0-or-later).
- **The FujiNet firmware** (GPL-3.0-or-later) runs inside the app.
- **FujiDOS** is Rich Stephens's, from HDB-DOS and the ToolShed project.
- **Oboe** (Apache-2.0) plays the sound. **Mbed TLS** (Apache-2.0 or GPL-2.0-or-later) secures FujiNet's connections.
- **Tandy's ROMs** are not part of the app.

FujiNet Go CoCo is not made or endorsed by Tandy or RadioShack.

[fujinet.online](https://fujinet.online/) · [Report an issue](https://github.com/FujiNetWIFI/fujinet-go-coco/issues)
