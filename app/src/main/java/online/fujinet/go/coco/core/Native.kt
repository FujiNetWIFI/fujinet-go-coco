package online.fujinet.go.coco.core

import android.view.Surface

/**
 * The native side: the desktop's session layer over XRoar, the display and the audio device (app/src/main/cpp/jni_bridge.cpp, and
 * cocosession.h for what each call means). [create] comes first.
 */
object Native {
    init { System.loadLibrary("coco") }

    // lifecycle (on the session's worker thread)
    external fun create(configDir: String, dataDir: String): Boolean
    external fun start(): Boolean
    /** What the settings say now: new ROMs, another FujiNet. */
    external fun restart(): Boolean
    /** The power switch: memory is lost, and FujiNet starts again too. */
    external fun powerCycle()
    external fun stop()
    external fun isRunning(): Boolean
    external fun lastError(): String

    /** The machine starts as from power-on, and FujiNet carries on. */
    external fun reset()

    // the machine: see [Options]
    external fun optionName(which: Int, i: Int): String?
    external fun option(which: Int): Int
    external fun setOption(which: Int, i: Int)
    external fun tvInputSupported(machine: Int, input: Int): Boolean
    external fun romsPath(): String
    external fun sdPath(): String

    // picture and sound
    external fun setSurface(surface: Surface?)
    external fun setSurfaceSize(w: Int, h: Int)
    external fun setDisplayOptions(smooth: Boolean)
    external fun setVisible(on: Boolean)
    external fun report(): String
    external fun frameCount(): Long
    /** Width, height, then the pixels. */
    external fun screenshot(): IntArray?
    external fun setVolume(percent: Int)
    /** Over the volume, and not saved: 0 while the app is out of sight. */
    external fun setGain(gain: Float)

    // settings
    external fun getInt(key: String, def: Int): Int
    external fun setInt(key: String, value: Int)
    external fun getStr(key: String, def: String): String
    external fun setStr(key: String, value: String)
    external fun flush()

    // the joysticks: port 0 is the right one
    external fun press(target: Int, down: Boolean)
    /** The touch stick: -1 to 1, right and down positive; the buttons are bits. */
    external fun stick(port: Int, x: Float, y: Float, buttons: Int)
    /** A pad's stick drives the joystick by degrees. */
    external fun setAnalog(on: Boolean)
    external fun releaseAll()
    /** See jni_bridge.cpp and [Controls]. */
    external fun controls(out: IntArray, axes: FloatArray)

    // keyboards
    external fun key(keysym: Int, unicode: Int, down: Boolean, ctrl: Boolean, shift: Boolean)
    external fun keysymName(keysym: Int): String
    /** A machine's keyboard; see KeyCaps. */
    external fun keyboard(machine: Int): String
    external fun keyboardPress(cap: Int, down: Boolean)
    /** A held cap types again: the machine has no key repeat of its own. */
    external fun keyboardRepeat(cap: Int)
    external fun keyboardRelease()
    /** A cap each: bit 0 down, bit 1 latched. */
    external fun keyboardHeld(out: IntArray)

    // bindings
    external fun targetName(target: Int): String?
    external fun bindingKey(target: Int): Int
    external fun bindingButton(target: Int): Int
    /** The key as the bindings know it, or 0 for one that cannot be bound. */
    external fun bindableKey(keysym: Int, unicode: Int): Int
    external fun bindKey(target: Int, keysym: Int): String
    external fun bindButton(target: Int, button: Int): String
    external fun bindingClear(target: Int)
    external fun bindingsReset()
    external fun padInputName(id: Int): String

    // gamepads
    external fun padAdded(device: Int, name: String, descriptor: String, mapped: Boolean)
    external fun padRemoved(device: Int)
    external fun padButton(device: Int, button: Int, down: Boolean)
    external fun padAxes(device: Int, axes: FloatArray)
    external fun padsRelease()
    external fun padCount(): Int
    external fun padName(i: Int): String
    external fun padAssign(i: Int, port: Int)
    external fun padAssignment(i: Int): Int
    external fun padPort(i: Int): Int
    external fun padEvent(): String
    external fun captureBegin()
    external fun captureCancel()
    external fun capturePoll(): Int

    // FujiNet
    external fun fujinetRunning(): Boolean
    external fun fujinetExternal(): Boolean
    external fun fujinetEndpoint(): String
    external fun webUiUrl(): String
    external fun fujinetLog(): String
    external fun fujinetRestart(): Boolean
    external fun fujinetEnded(): Boolean
    external fun validHostPort(text: String): Boolean
}
