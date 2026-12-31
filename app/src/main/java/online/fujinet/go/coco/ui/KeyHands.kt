package online.fujinet.go.coco.ui

import online.fujinet.go.coco.core.Native

/**
 * Fingers on the keyboard's caps. SHIFT, CTRL and ALT wait for the next key, as
 * the native side has it, or are held with it. A held key types again, though
 * the machine itself never does that; the arrows and the space bar do not, for
 * games read them held. Main thread.
 */
class KeyHands(private val after: (Long, () -> Unit) -> Unit, private val keys: () -> KeyCaps) {
    private val since = HashMap<Int, Long>()
    var repeats = true

    fun down(index: Int, time: Long) {
        since[index] = time
        Native.keyboardPress(index, true)
        if (repeats && keys().at(index).let { it.kind == Cap.NORMAL || it.name == "enter" }) after(FIRST_MS) { again(index, time) }
    }

    private fun again(index: Int, time: Long) {
        if (since[index] != time) return                    // let go since
        Native.keyboardRepeat(index)
        after(NEXT_MS) { again(index, time) }
    }

    fun up(index: Int) { if (since.remove(index) != null) Native.keyboardPress(index, false) }

    // ---- a whole command ----

    private var typing = 0

    /** Types [text] a key at a time, each held long enough for BASIC to see it. */
    fun type(text: String) {
        letGo()
        val run = typing
        val board = keys()
        var at = 0L
        for (c in text) for (cap in board.typing(c)) {
            after(at) { if (run == typing) Native.keyboardPress(cap, true) }
            after(at + HOLD_MS) { if (run == typing) Native.keyboardPress(cap, false) }
            at += HOLD_MS + REST_MS
        }
    }

    fun letGo() {
        typing++
        since.clear()
        Native.keyboardRelease()
    }

    private companion object { const val FIRST_MS = 500L; const val NEXT_MS = 100L; const val HOLD_MS = 50L; const val REST_MS = 35L }
}
