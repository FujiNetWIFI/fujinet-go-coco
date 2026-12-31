package online.fujinet.go.coco.core

/** cocosession.h's numbers. */
object Machine {
    const val COCO3 = 0
    const val COCO2 = 1
    val COUNT = 2
    /** Short names, for a sentence. */
    fun short(machine: Int) = if (machine == COCO2) "CoCo 2" else "CoCo 3"

    const val RGB = 3
    const val COMPOSITE = 1
    const val FIVE_BIT = 2

    const val RIGHT_PORT = 0
    const val LEFT_PORT = 1

    // the targets that keys and gamepad inputs are given to, for each port
    const val RIGHT = 0
    const val LEFT = 1
    const val UP = 2
    const val DOWN = 3
    const val BUTTON1 = 4
    const val BUTTON2 = 5
    const val PER_PORT = 6
    const val RESET = 12
    fun target(port: Int, act: Int) = port * PER_PORT + act
}

/** [Native.optionName]'s lists; each is a setting that the running machine takes at once. */
enum class Options(val which: Int) {
    MACHINES(0), TV(1), ARTIFACTS(2), CPUS(3);

    val names: List<String> by lazy { generateSequence(0) { it + 1 }.map { Native.optionName(which, it) }.takeWhile { it != null }.map { it!! }.toList() }
    var value: Int
        get() = Native.option(which)
        set(v) { Native.setOption(which, v) }
}

/** What [Native.controls] fills in. */
class Controls {
    val v = IntArray(6)
    val axes = FloatArray(4)
    fun look() = apply { Native.controls(v, axes) }
    fun same(o: Controls) = v.contentEquals(o.v) && axes.contentEquals(o.axes)

    fun x(port: Int) = axes[port * 2]
    fun y(port: Int) = axes[port * 2 + 1]
    fun button(port: Int, n: Int) = v[port] shr n and 1 != 0
    val padGeneration get() = v[2]
    val running get() = v[3] != 0
    val machine get() = v[4]
    /** FujiNet's Becker port is connected. */
    val linked get() = v[5] != 0
}
