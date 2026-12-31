package online.fujinet.go.coco

import online.fujinet.go.coco.core.Machine
import online.fujinet.go.coco.core.Native

/** Settings of this app's own, kept in the session's store beside the desktop's. */
class Flag(private val key: String, private val def: Boolean) {
    var on: Boolean
        get() = Native.getInt(key, if (def) 1 else 0) != 0
        set(v) { Native.setInt(key, if (v) 1 else 0); Session.changed() }
    fun toggle() { on = !on }
}

object Prefs {
    /** The stick, and the keyboard, for each way the screen is held. */
    val controls = listOf(Flag("touch_controls", true), Flag("touch_controls_wide", true))
    val keyboard = listOf(Flag("touch_keyboard", true), Flag("touch_keyboard_wide", false))
    /** The touch stick is the machine's left joystick. */
    val leftPort = Flag("touch_left_port", false)
    val port get() = if (leftPort.on) Machine.LEFT_PORT else Machine.RIGHT_PORT
    /** The stick goes to the stop, in eight directions. */
    val digital = Flag("touch_digital", false)
    /** A row over the keyboard with whole commands. */
    val macros = Flag("touch_macros", true)
    /** A held key of the on-screen keyboard types again. */
    val keyRepeat = Flag("touch_key_repeat", true)
    val haptics = Flag("touch_haptics", true)
    val keyHaptics = Flag("keyboard_haptics", true)
    val swapSides = Flag("touch_swap_sides", false)
    val fullscreen = Flag("fullscreen", false)
    val showBindings = Flag("controllers_show_bindings", false)
    val soundBehind = Flag("sound_behind", false)
}
