package online.fujinet.go.coco.ui

import kotlin.math.hypot
import kotlin.math.max

/** One cap of the machine's keyboard; [index] is the native side's number for it. */
data class Cap(val index: Int, val label: String, val shifted: String, val box: Box, val kind: Int) {
    val name get() = label.lowercase()
    val modifier get() = kind == MODIFIER

    companion object {
        const val NORMAL = 0
        const val SPECIAL = 1
        const val MODIFIER = 2
        const val ARROW = 3
        const val SPACE = 4
        const val FUNCTION = 5
    }
}

/**
 * A machine's keyboard, in its own units: a key and the gap beside it are 1.1
 * wide. A narrow screen gets the same keys in ten columns, where the real one
 * has sixteen.
 */
data class KeyCaps(val caps: List<Cap>, val width: Float, val height: Float) {

    /** The cap nearest to a point, in units, and so none between two; -1 beside them all. */
    fun hit(x: Float, y: Float): Int {
        var best = -1
        var bestD = 0.6f
        for (cap in caps) {
            val b = cap.box
            val d = hypot(max(0f, max(b.x - x, x - b.right)), max(0f, max(b.y - y, y - b.bottom)))
            if (d < bestD) { bestD = d; best = cap.index }
        }
        return best
    }

    fun at(index: Int) = caps.first { it.index == index }

    /** The cap that an arrow goes to from [from]: the nearest that way, and straight before aslant. */
    fun beside(from: Int, dx: Int, dy: Int): Int {
        val f = at(from).box
        return caps.filter { cap ->
            val b = cap.box
            cap.index != from &&
                if (dx != 0) dx * (b.cx - f.cx) > 0 && b.y < f.bottom - 0.2f && f.y < b.bottom - 0.2f else dy * (b.cy - f.cy) > 0.5f
        }.minByOrNull { cap ->
            val b = cap.box
            if (dx != 0) dx * (b.cx - f.cx) else dy * (b.cy - f.cy) * 100 + max(0f, max(b.x - f.cx, f.cx - b.right)) * 10 + kotlin.math.abs(b.cx - f.cx)
        }?.index ?: from
    }

    /** The caps that type [c]: SHIFT first where it wants that. Empty when there is none. */
    fun typing(c: Char): List<Int> {
        val want = c.uppercase()
        caps.firstOrNull { it.label == want || (c == ' ' && it.kind == Cap.SPACE) }?.let { return listOf(it.index) }
        val cap = caps.firstOrNull { it.shifted == want } ?: return emptyList()
        return listOf(caps.first { it.name == "shift" }.index, cap.index)
    }

    /** The same keys for a phone held upright. */
    fun compact(): KeyCaps {
        val out = ArrayList<Cap>()
        fun row(y: Int, vararg keys: Pair<String, Float>) {
            var x = 0f
            for ((name, w) in keys) {
                val cap = caps.firstOrNull { it.name == name }
                if (cap != null) out += cap.copy(box = Box(x, y * PITCH, w * PITCH - GAP, 1f))
                x += w * PITCH
            }
        }
        fun plain(text: String) = text.map { it.toString() to 1f }.toTypedArray()
        row(0, *plain("1234567890"))
        row(1, *plain("qwertyuiop"))
        row(2, *plain("asdfghjkl@"))
        row(3, "shift" to 1.5f, *plain("zxcvbnm"), "enter" to 1.5f)
        row(4, *plain(":-;,./"), "clear" to 2f, "break" to 2f)
        if (caps.any { it.name == "ctrl" }) row(5, "ctrl" to 1.5f, "alt" to 1.5f, "space" to 4f, "f1" to 1.5f, "f2" to 1.5f)
        else row(5, "" to 1.5f, "space" to 7f)
        row(6, "←" to 2.5f, "→" to 2.5f, "↓" to 2.5f, "↑" to 2.5f)
        return KeyCaps(out, 10 * PITCH - GAP, 7 * PITCH - GAP)
    }

    companion object {
        const val GAP = 0.1f
        const val PITCH = 1.1f

        /** What [Native.keyboard] says. */
        fun parse(text: String): KeyCaps {
            val lines = text.lines()
            val (w, h) = lines[0].split('\t').map { it.toFloat() }
            return KeyCaps(lines.drop(1).mapIndexed { i, line ->
                val f = line.split('\t')
                Cap(i, f[0], f[1], Box(f[2].toFloat(), f[3].toFloat(), f[4].toFloat(), f[5].toFloat()), f[6].toInt())
            }, w, h)
        }
    }
}
