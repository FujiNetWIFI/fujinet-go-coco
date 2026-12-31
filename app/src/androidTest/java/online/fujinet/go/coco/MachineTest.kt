package online.fujinet.go.coco

import android.content.pm.PackageManager
import android.os.SystemClock
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.MotionEvent.PointerCoords
import android.view.MotionEvent.PointerProperties
import android.view.View
import android.view.ViewGroup
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.net.HttpURLConnection
import java.net.URL
import online.fujinet.go.coco.core.Controls
import online.fujinet.go.coco.core.Machine
import online.fujinet.go.coco.core.Native
import online.fujinet.go.coco.core.Options
import online.fujinet.go.coco.ui.ControlsView
import online.fujinet.go.coco.ui.Kind
import online.fujinet.go.coco.ui.buttonBoxes
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Fingers and keys, all the way to the machine. The device must have ROMs imported. */
@RunWith(AndroidJUnit4::class)
class MachineTest {
    private val inst = InstrumentationRegistry.getInstrumentation()
    private lateinit var scenario: ActivityScenario<MainActivity>
    private lateinit var view: ControlsView
    // a TV has no touch controls, whatever it says about its screen
    private val touch = !inst.targetContext.packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)

    @Before fun start() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        waitFor("an answer") { Session.state.value.let { it == Session.State.RUNNING || it == Session.State.NO_ROMS || it == Session.State.FAILED } }
        assumeTrue("ROMs are on the device", Session.state.value != Session.State.NO_ROMS)
        assertEquals(Session.State.RUNNING, Session.state.value)
        inst.runOnMainSync { (Prefs.controls + Prefs.keyboard).forEach { it.on = true }; Prefs.digital.on = false; Prefs.leftPort.on = false; Prefs.macros.on = true; Session.changed() }
        machine(Machine.COCO3)
        if (touch) waitFor("a controls view") {
            var found: ControlsView? = null
            scenario.onActivity { found = find(it.window.decorView) }
            found?.let { view = it }
            found != null && found!!.scene.parts.any { it.kind == Kind.STICK } && found!!.scene.keyboard != null
        }
    }

    @After fun end() {
        scenario.close()
    }

    private fun find(v: View): ControlsView? = when (v) {
        is ControlsView -> v
        is ViewGroup -> (0 until v.childCount).firstNotNullOfOrNull { find(v.getChildAt(it)) }
        else -> null
    }

    private fun waitFor(what: String, seconds: Int = 40, ok: () -> Boolean) {
        val end = SystemClock.uptimeMillis() + seconds * 1000
        while (!ok()) { assertTrue("no $what", SystemClock.uptimeMillis() < end); SystemClock.sleep(20) }
    }

    private fun state() = Controls().look()
    private fun held(n: Int, port: Int = Machine.RIGHT_PORT) = state().button(port, n)
    /** The picture has something on it, and has had for a while. */
    private fun picture(least: Int = 2000): Int = Native.screenshot()?.let { p -> val back = p[p.size - 1]; if (p.count { it != back } < least) 0 else p.contentHashCode() } ?: 0

    private fun machine(machine: Int) {
        inst.runOnMainSync { Session.choose(machine) }
        waitFor("the machine") { Session.state.value == Session.State.RUNNING && state().machine == machine }
        config(Machine.short(machine))
    }

    /** CONFIG has its list of hosts: the arrow keys change the picture. On a CoCo 3
     *  it may ask for the display first, and R or C answers. */
    private fun config(name: String) {
        waitFor("$name running") { Session.state.value == Session.State.RUNNING }
        waitFor("$name's FujiNet") { state().linked }
        var stuck = 0
        waitFor("$name's CONFIG", 60) {
            val before = picture()
            if (before == 0) return@waitFor false
            tap(KeyEvent.KEYCODE_DPAD_DOWN)
            SystemClock.sleep(500)
            val moved = picture()
            tap(KeyEvent.KEYCODE_DPAD_UP)
            SystemClock.sleep(500)
            (moved != 0 && moved != before && picture() == before).also {
                // the question: nothing moves for a while. Elsewhere C is a command
                stuck = if (moved == before) stuck + 1 else 0
                if (!it && stuck % 4 == 3) tap(KeyEvent.KEYCODE_C)
            }
        }
    }

    private fun tap(code: Int) { inst.sendKeySync(KeyEvent(KeyEvent.ACTION_DOWN, code)); SystemClock.sleep(60); inst.sendKeySync(KeyEvent(KeyEvent.ACTION_UP, code)) }

    // ---- fingers ----
    private val fingers = sortedMapOf<Int, Pair<Float, Float>>()
    private var downAt = 0L

    private fun send(action: Int) {
        val ids = fingers.keys.toList()
        val at = IntArray(2)
        inst.runOnMainSync { view.getLocationOnScreen(at) }
        val props = ids.map { PointerProperties().apply { id = it; toolType = MotionEvent.TOOL_TYPE_FINGER } }.toTypedArray()
        val coords = ids.map { i -> PointerCoords().apply { x = fingers[i]!!.first + at[0]; y = fingers[i]!!.second + at[1]; pressure = 1f; size = 1f } }.toTypedArray()
        val e = MotionEvent.obtain(downAt, SystemClock.uptimeMillis(), action, ids.size, props, coords, 0, 0, 1f, 1f, 0, 0,
            android.view.InputDevice.SOURCE_TOUCHSCREEN, 0)
        inst.sendPointerSync(e)
        e.recycle()
    }
    private fun index(id: Int) = fingers.keys.indexOf(id) shl MotionEvent.ACTION_POINTER_INDEX_SHIFT
    private fun down(id: Int, x: Float, y: Float) {
        if (fingers.isEmpty()) downAt = SystemClock.uptimeMillis()
        fingers[id] = x to y
        send(if (fingers.size == 1) MotionEvent.ACTION_DOWN else MotionEvent.ACTION_POINTER_DOWN or index(id))
    }
    private fun move(id: Int, x: Float, y: Float) { fingers[id] = x to y; send(MotionEvent.ACTION_MOVE) }
    private fun up(id: Int) {
        send(if (fingers.size == 1) MotionEvent.ACTION_UP else MotionEvent.ACTION_POINTER_UP or index(id))
        fingers.remove(id)
    }
    private fun part(kind: Kind) = view.scene.parts.first { it.kind == kind }

    private fun cap(name: String): Pair<Float, Float> {
        val board = view.scene.keyboard!!
        val area = online.fujinet.go.coco.ui.ControllerArt.keyArea(board, view.resources.displayMetrics.density)
        val b = view.keys.caps.first { it.name == name }.box
        return area.x + b.cx * area.w / view.keys.width to area.y + b.cy * area.h / view.keys.height
    }
    private fun press(name: String, ms: Long = 60) { cap(name).let { (x, y) -> down(5, x, y) }; SystemClock.sleep(ms); up(5) }
    private fun lit(name: String): Int { val held = IntArray(96); Native.keyboardHeld(held); return held[view.keys.caps.first { it.name == name }.index] }

    @Test fun theStickIsAnalogAndTheButtonsAreTwo() {
        assumeTrue(touch)
        val b = part(Kind.STICK).box
        down(0, b.cx + 20, b.cy - 10)
        assertEquals("a touch alone moves nothing", 0f, state().x(0), 0.01f)
        move(0, b.cx + 20 + b.w * 0.15f, b.cy - 10)
        assertEquals("half way", 0.5f, state().x(0), 0.05f)
        move(0, b.cx + 20 + b.w * 0.15f, b.cy - 10 - b.w)
        assertEquals("to the stop and no further", -1f, state().y(0), 0.01f)
        assertEquals("the left one stays", 0f, state().x(1), 0.01f)
        val (one, two) = buttonBoxes(part(Kind.BUTTONS).box)
        down(1, one.cx, one.cy)
        assertTrue(held(0) && !held(1))
        move(1, (one.cx + two.cx) / 2, one.cy)
        assertTrue(held(0) && held(1))
        move(1, two.cx, two.cy)
        assertTrue(!held(0) && held(1))
        up(1); up(0)
        waitFor("the middle") { state().run { x(0) == 0f && y(0) == 0f } && !held(1) }
    }

    @Test fun theOtherJoystick() {
        assumeTrue(touch)
        part(Kind.PORT).box.let { down(0, it.cx, it.cy); up(0) }
        waitFor("LEFT") { view.port == Machine.LEFT_PORT }
        val b = part(Kind.STICK).box
        down(0, b.cx, b.cy)
        move(0, b.cx + b.w, b.cy)
        assertEquals(1f, state().x(Machine.LEFT_PORT), 0.01f)
        assertEquals(0f, state().x(Machine.RIGHT_PORT), 0.01f)
        up(0)
        inst.runOnMainSync { Prefs.leftPort.on = false }
    }

    @Test fun theKeyboardOnTheScreen() {
        assumeTrue(touch)
        val before = picture()
        press("↓")
        waitFor("the bar one down") { picture() != before }
        press("↑")
        waitFor("the bar back") { picture() == before }
        press("shift")
        assertTrue("shift waits", lit("shift") and 2 != 0)
        press("shift")
        assertEquals("and lets go", 0, lit("shift"))
        // two keys at once
        cap("a").let { (x, y) -> down(3, x, y) }
        cap("l").let { (x, y) -> down(4, x, y) }
        assertTrue(lit("a") and 1 != 0 && lit("l") and 1 != 0)
        up(4); up(3)
        assertTrue(lit("a") == 0 && lit("l") == 0)
    }

    @Test fun thePictureAndItsPace() {
        for (machine in Roms.available(Session.romsFolder)) {
            machine(machine)
            val from = Native.frameCount()
            val t = SystemClock.elapsedRealtimeNanos()
            SystemClock.sleep(5000)
            val hz = (Native.frameCount() - from) * 1e9 / (SystemClock.elapsedRealtimeNanos() - t)
            assertTrue("${Machine.short(machine)}: $hz frames a second", hz in 58.5..61.0)
        }
    }

    @Test fun thereAndBackManyTimes() {
        assumeTrue(Roms.available(Session.romsFolder).size == 2)
        repeat(4) { machine(Machine.COCO2); machine(Machine.COCO3) }
    }

    /** The disk ROM is in the middle of a request, and the new one must not wait on it. */
    @Test fun aResetWhileItLoads() = repeat(8) {
        if (it % 2 == 0) Native.reset() else Session.powerCycle()
        SystemClock.sleep(700L + it * 230)
        Native.reset()
        SystemClock.sleep(1500)
        config("reset while loading $it")
    }

    @Test fun everySettingIsLive() {
        for (machine in Roms.available(Session.romsFolder)) {
            machine(machine)
            for (which in listOf(Options.TV, Options.ARTIFACTS, Options.CPUS)) {
                val old = which.value
                for (i in which.names.indices) if (which != Options.TV || Native.tvInputSupported(machine, i)) {
                    inst.runOnMainSync { which.value = i; Session.changed() }
                    SystemClock.sleep(400)
                    assertTrue("$which $i", Native.isRunning())
                }
                inst.runOnMainSync { which.value = old; Session.changed() }
            }
            config("after its settings")
        }
    }

    @Test fun powerCycles() = repeat(3) {
        Session.powerCycle()
        SystemClock.sleep(1500)
        config("cycle $it")
    }

    @Test fun resets() = repeat(3) {
        Native.reset()
        SystemClock.sleep(1000)
        config("reset $it")
    }

    /** FujiNet's web page restarts it by ending it. */
    @Test fun theWebPageRestarts() = repeat(3) {
        runCatching { (URL(Native.webUiUrl().trimEnd('/') + "/restart").openConnection() as HttpURLConnection).run { connectTimeout = 3000; readTimeout = 3000; responseCode } }
        SystemClock.sleep(3000)
        waitFor("FujiNet again") { Native.fujinetRunning() && state().linked }
        config("restart $it")
    }

    @Test fun leavingLetsGo() {
        assumeTrue(touch)
        val one = buttonBoxes(part(Kind.BUTTONS).box).first
        down(0, one.cx, one.cy)
        assertTrue(held(0))
        scenario.moveToState(androidx.lifecycle.Lifecycle.State.CREATED)
        waitFor("button 1 let go") { !held(0) }
        assertTrue("the machine goes on", Native.isRunning())
        scenario.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED)
        fingers.clear()
    }
}
