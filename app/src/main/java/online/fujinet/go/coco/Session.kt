package online.fujinet.go.coco

import android.content.Context
import android.util.Log
import androidx.annotation.WorkerThread
import java.io.File
import java.util.concurrent.Executors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import online.fujinet.go.coco.core.Machine
import online.fujinet.go.coco.core.Native
import online.fujinet.go.coco.core.Options

/**
 * The one machine this process runs. It outlives every activity: the service
 * keeps the process, and the machine and FujiNet go on behind another screen.
 *
 * What can take time (starting, stopping, importing) runs in order on a worker
 * thread of its own, and reports through [state] and [messages].
 */
object Session {
    /** NO_ROMS: nothing is wrong, but no machine can start yet. */
    enum class State { STOPPED, STARTING, RUNNING, NO_ROMS, FAILED }

    private const val TAG = "coco"
    private lateinit var app: Context
    private val worker = Executors.newSingleThreadExecutor { Thread(it, "coco-session") }
    private val scope = CoroutineScope(SupervisorJob() + worker.asCoroutineDispatcher())

    private val _state = MutableStateFlow(State.STOPPED)
    val state = _state.asStateFlow()

    /** Lines for the user: a pad connected, a disk would not go in. */
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val messages = _messages.asSharedFlow()
    fun say(text: String) { if (text.isNotEmpty()) _messages.tryEmit(text) }

    /** Bumped when a setting that the UI shows has changed underneath it. */
    private val _changes = MutableStateFlow(0)
    val changes = _changes.asStateFlow()
    fun changed() { _changes.value++ }

    @Volatile var ready = false
        private set

    fun init(context: Context) {
        app = context.applicationContext
        // adb shell setprop log.tag.cocoperf VERBOSE, then start the app: a
        // line of frame, latency and sound figures every five seconds.
        if (Log.isLoggable("cocoperf", Log.VERBOSE)) kotlin.concurrent.thread(name = "coco-perf", isDaemon = true) {
            while (true) {
                Thread.sleep(5000)
                if (Native.isRunning()) Log.v("cocoperf", Native.report())
            }
        }
    }

    fun start() = run { startNow() }

    @WorkerThread
    private fun startNow() {
        if (Native.isRunning()) { _state.value = State.RUNNING; return }
        _state.value = State.STARTING
        val installer = RuntimeInstaller(app)
        val root = installer.install()
        check(Native.create(root.path, root.path)) { "the session could not be made" }
        installer.migrateSettings()
        ready = true
        Pads.start(app)
        go(Native::start)
    }

    val romsFolder get() = File(Native.romsPath())
    val machine: Int get() = if (ready) Options.MACHINES.value else Machine.COCO3

    /** Starts the machine that was chosen, or one that has its ROMs. */
    @WorkerThread
    private fun go(start: () -> Boolean) {
        val available = Roms.available(romsFolder)
        if (available.isEmpty()) {
            Native.stop()
            _state.value = State.NO_ROMS
            changed()
            return
        }
        if (machine !in available) {
            say("The ${Machine.short(machine)} has no ROMs yet: this is the ${Machine.short(available[0])}")
            Options.MACHINES.value = available[0]
        }
        check(start()) { Native.lastError() }
        _state.value = State.RUNNING
        changed()
    }

    /** Another machine, in place: FujiNet stays connected. */
    fun choose(machine: Int) = run {
        val missing = Roms.missing(romsFolder, machine)
        if (missing.isNotEmpty()) error("The ${Machine.short(machine)} needs ${missing.joinToString(" and ")}: import it under ROMs")
        Options.MACHINES.value = machine
        changed()
    }

    fun stop() = run {
        Native.stop()
        _state.value = State.STOPPED
    }

    /** Settings changed that only a new start applies. */
    fun restart() = run { restartNow() }

    @WorkerThread
    fun restartNow() {
        _state.value = State.STARTING
        go(Native::restart)
    }

    /** The power switch: FujiNet starts again too, and the machine boots CONFIG. */
    fun powerCycle() = run {
        if (!Native.isRunning()) return@run restartNow()
        Native.powerCycle()
    }

    /** Anything that may block, in order with the rest. */
    fun run(block: suspend () -> Unit) {
        scope.launch {
            try {
                block()
            } catch (e: Exception) {
                Log.e(TAG, "session", e)
                if (_state.value == State.STARTING) _state.value = State.FAILED
                say(e.message ?: e.toString())
            }
        }
    }
}
