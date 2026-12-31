package online.fujinet.go.coco.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.view.Choreographer
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import online.fujinet.go.coco.core.Controls
import online.fujinet.go.coco.core.Machine
import online.fujinet.go.coco.core.Native

/**
 * The touch controls. A plain View, not Compose: touches come here unbuffered,
 * straight from the event to the machine, and any number of fingers each hold
 * their own part.
 *
 * It also shows what every other source holds (a gamepad, a keyboard), as the
 * desktop's Controllers window does.
 */
@SuppressLint("ViewConstructor")
class ControlsView(context: Context) : View(context), Choreographer.FrameCallback {
    private val art = ControllerArt()
    private val dp = resources.displayMetrics.density

    var scene = Scene(Box(0f, 0f, 0f, 0f))
        set(value) { if (field != value) { releaseAll(); art.forget(); field = value; invalidate() } }
    /** The machine's keyboard, laid out as the scene has it. */
    var keys = KeyCaps(emptyList(), 1f, 1f)
        set(value) { if (field != value) { releaseAll(); field = value; invalidate() } }
    var haptics = true
    var keyHaptics = true
    var digital = false
    /** The joystick that this one is: a new one is let go of first. */
    var port = Machine.RIGHT_PORT
        set(value) { if (field != value) { releaseAll(); field = value; invalidate() } }
    var machine = Machine.COCO3
        set(value) { if (field != value) { field = value; art.machine(value); art.forget(); invalidate() } }
    var keyRepeat = true
        set(value) { field = value; hands.repeats = value }
    var showBindings = false
        set(value) { if (field != value) { field = value; invalidate() } }
    var onPort: () -> Unit = {}
    var onMode: () -> Unit = {}

    private class Hold(val part: Part?, val cap: Int, val fromX: Float, val fromY: Float) {
        var bits = 0
        var sector = -1
    }
    private val holds = HashMap<Int, Hold>()
    private val hands = KeyHands({ ms, then -> postDelayed(then, ms) }) { keys }
    private var stickX = 0f
    private var stickY = 0f

    private var now = Controls()
    private var next = Controls()
    private var caps = IntArray(96)
    private var nextCaps = IntArray(96)

    init { contentDescription = "Controls" }

    override fun onAttachedToWindow() { super.onAttachedToWindow(); Choreographer.getInstance().postFrameCallback(this) }
    override fun onDetachedFromWindow() {
        releaseAll()
        Choreographer.getInstance().removeFrameCallback(this)
        super.onDetachedFromWindow()
    }

    override fun doFrame(frameTimeNanos: Long) {
        Choreographer.getInstance().postFrameCallback(this)
        next.look()
        var change = !next.same(now)
        if (change) now = next.also { next = now }
        if (scene.keyboard != null) {
            Native.keyboardHeld(nextCaps)
            if (!nextCaps.contentEquals(caps)) { caps = nextCaps.also { nextCaps = caps }; change = true }
        }
        if (change && (scene.parts.isNotEmpty() || scene.keyboard != null)) invalidate()
    }

    // ---- touch ---------------------------------------------------------------

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                if (e.actionMasked == MotionEvent.ACTION_DOWN) { letGoOfFingers(); requestUnbufferedDispatch(e) }
                val i = e.actionIndex
                down(e.getPointerId(i), e.getX(i), e.getY(i), e.eventTime)
            }
            MotionEvent.ACTION_MOVE -> for (i in 0 until e.pointerCount) {
                holds[e.getPointerId(i)]?.let { move(it, e.getX(i), e.getY(i)) }
            }
            // where a finger lifts is not a movement: it rolls as it goes
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                holds.remove(e.getPointerId(e.actionIndex))?.let { up(it, true) }
            }
            MotionEvent.ACTION_CANCEL -> releaseAll()
        }
        return true
    }

    private fun down(id: Int, x: Float, y: Float, time: Long) {
        val board = scene.keyboard
        if (board != null && board.contains(x, y)) {
            val area = ControllerArt.keyArea(board, dp)
            val cap = keys.hit((x - area.x) / area.w * keys.width, (y - area.y) / area.h * keys.height)
            if (cap < 0) return
            holds[id] = Hold(null, cap, x, y)
            hands.down(cap, time)
            if (keyHaptics) performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            return
        }
        val p = scene.parts.getOrNull(scene.hit(x, y))
        if (p == null) return
        // a second finger on the same stick changes nothing
        if (p.kind == Kind.STICK && holds.values.any { it.part === p }) return
        val h = Hold(p, -1, x, y)
        holds[id] = h
        when (p.kind) {
            Kind.STICK -> { if (digital) move(h, x, y) else buzz() }
            Kind.BUTTONS -> move(h, x, y)
            Kind.BUTTON -> { h.bits = 1; send(); buzz() }
            Kind.PORT, Kind.MODE -> buzz()
            Kind.MACRO -> { hands.type(p.label); if (keyHaptics) performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP) }
        }
        invalidate()
    }

    private fun move(h: Hold, x: Float, y: Float) {
        val p = h.part ?: return
        val b = p.box
        when (p.kind) {
            Kind.STICK -> if (digital) {
                val s = sector(x - b.cx, y - b.cy, b.w / 2, h.sector)
                if (s == h.sector && h.bits != 0) return
                if (s >= 0 && s != h.sector) buzz()
                h.sector = s
                h.bits = 1
                push(if (s < 0) 0f else sectorX(s), if (s < 0) 0f else sectorY(s))
            } else analog(x - h.fromX, y - h.fromY, b.w * TRAVEL).let { push(it.first, it.second) }
            Kind.BUTTONS -> {
                val bits = buttonBits(x, b, h.bits)
                if (bits == h.bits) return
                if (bits and h.bits.inv() != 0) buzz()
                h.bits = bits
                send()
            }
            Kind.BUTTON, Kind.PORT, Kind.MODE, Kind.MACRO -> Unit
        }
    }

    private fun up(h: Hold, lifted: Boolean) {
        val p = h.part
        if (p == null) { hands.up(h.cap); return }
        when (p.kind) {
            Kind.STICK -> push(0f, 0f)
            Kind.BUTTONS, Kind.BUTTON -> send()
            Kind.PORT -> if (lifted) onPort()
            Kind.MODE -> if (lifted) onMode()
            Kind.MACRO -> Unit
        }
        invalidate()
    }

    private fun push(x: Float, y: Float) { stickX = x; stickY = y; send() }

    /** The stick, and every finger's part of the buttons at once. */
    private fun send() = Native.stick(port, stickX, stickY, holds.values.fold(0) { all, h -> if (h.part?.kind == Kind.STICK) all else all or h.bits })

    /** What fingers hold; a key that waits for the next goes on waiting. */
    private fun letGoOfFingers() {
        val all = holds.values.toList()
        holds.clear()
        all.forEach { up(it, false) }
    }

    fun releaseAll() {
        letGoOfFingers()
        hands.letGo()
    }

    private fun buzz() { if (haptics) performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY) }

    // ---- drawing ----------------------------------------------------------------

    override fun onDraw(canvas: Canvas) {
        for (b in scene.cases) art.case(canvas, b, dp)
        for (p in scene.parts) {
            val touched = holds.values.any { it.part === p }
            when (p.kind) {
                Kind.STICK -> art.stick(canvas, p.box, now.x(port), now.y(port), touched, digital, dp)
                Kind.BUTTONS -> art.buttons(canvas, p.box, now.button(port, 0), now.button(port, 1), dp)
                Kind.BUTTON -> art.button(canvas, p.box, "", now.button(port, 0), dp)
                Kind.PORT, Kind.MODE, Kind.MACRO -> art.chip(canvas, p, touched, dp)
            }
        }
        scene.keyboard?.let { art.keyboard(canvas, keys, it, caps, dp) }
        if (showBindings) scene.parts.forEach { tags(canvas, it) }
    }

    private fun tags(canvas: Canvas, p: Part) {
        fun tag(act: Int, x: Float, y: Float, widest: Float) {
            val names = bindingNames(Machine.target(port, act))
            if (names.isNotEmpty()) art.tag(canvas, x, y, names.joinToString(" / ").replace("Keypad ", "KP "), dp, widest)
        }
        val b = p.box
        when (p.kind) {
            Kind.STICK -> {
                tag(Machine.UP, b.cx, b.y + 14 * dp, b.w)
                tag(Machine.DOWN, b.cx, b.bottom - 14 * dp, b.w)
                tag(Machine.LEFT, b.x + b.w * 0.2f, b.cy, b.w * 0.4f)
                tag(Machine.RIGHT, b.right - b.w * 0.2f, b.cy, b.w * 0.4f)
            }
            Kind.BUTTONS -> buttonBoxes(b).let { (one, two) ->
                tag(Machine.BUTTON1, one.cx, one.bottom - 12 * dp, one.w)
                tag(Machine.BUTTON2, two.cx, two.bottom - 12 * dp, two.w)
            }
            Kind.BUTTON -> tag(Machine.BUTTON1, b.cx, b.bottom - 12 * dp, b.w)
            Kind.PORT, Kind.MODE, Kind.MACRO -> Unit
        }
    }

    private companion object {
        /** From the middle to the stop, of the gate's width. */
        const val TRAVEL = 0.3f
    }
}

/** The key and the gamepad input that a control has. */
fun bindingNames(target: Int): List<String> {
    val key = Native.bindingKey(target)
    val input = Native.bindingButton(target)
    return listOfNotNull(if (key != 0) Native.keysymName(key) else null, if (input >= 0) Native.padInputName(input) else null)
}
