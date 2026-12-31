package online.fujinet.go.coco.ui

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import online.fujinet.go.coco.BuildConfig
import online.fujinet.go.coco.MainActivity
import online.fujinet.go.coco.Prefs
import online.fujinet.go.coco.Roms
import online.fujinet.go.coco.Session
import online.fujinet.go.coco.core.Machine
import online.fujinet.go.coco.core.Native
import online.fujinet.go.coco.core.Options

@Composable
fun Screens(ui: Ui) {
    val activity = LocalContext.current as MainActivity
    BackHandler { if (ui.gaming) ui.open(Screen.MENU) else ui.close() }
    LaunchedEffect(ui.gaming) { if (ui.gaming) activity.focusGame() }
    when (ui.screen) {
        Screen.MENU -> MenuPage(ui)
        Screen.DISKS -> DisksPage(ui)
        Screen.SETTINGS -> SettingsPage(ui)
        Screen.MAPPING -> MappingPage(ui)
        Screen.ROMS -> RomsPage(ui)
        Screen.KEYBOARD -> RemoteKeyboard(ui)
        Screen.WEB -> WebPage(ui)
        Screen.LOG -> LogPage(ui)
        Screen.HELP -> HelpPage(ui)
        Screen.ABOUT -> AboutPage(ui)
        null -> Unit
    }
}

@Composable
private fun MenuPage(ui: Ui) = Page(ui, "FujiNet Go CoCo", help = "the-screen") {
    val changes by Session.changes.collectAsState()
    val state by Session.state.collectAsState()
    val running = state == Session.State.RUNNING
    val external = Native.fujinetExternal()

    Item("Disks", "FujiNet's SD folder", Icons.Default.Save, first = true) { ui.open(Screen.DISKS) }
    Item("Machine and settings", Options.MACHINES.names[Session.machine], Icons.Default.Settings) { ui.open(Screen.SETTINGS) }
    if (!ui.touch) Item("Keyboard", "The machine's own, for the arrows and OK", Icons.Default.Keyboard, enabled = running) { ui.closeAll(); ui.open(Screen.KEYBOARD) }

    Heading("Reset and power")
    Item("Power cycle", "Off and on: back to CONFIG, and FujiNet starts again too", Icons.Default.PowerSettingsNew, enabled = running) { Session.powerCycle(); ui.closeAll() }
    Item("Reset", "The machine starts again, and FujiNet carries on", Icons.Default.RestartAlt, enabled = running) { Native.reset(); ui.closeAll() }

    Heading("Controls")
    Item("Controllers and keys", "Joysticks, gamepads, key mapping", Icons.Default.Gamepad) { ui.open(Screen.MAPPING) }
    if (ui.touch) {
        Item("Keyboard on the screen", checked = remember(changes) { ui.shown(Prefs.keyboard) }) { ui.flip(Prefs.keyboard) }
        Item("Joystick on the screen", checked = remember(changes) { ui.shown(Prefs.controls) }) { ui.flip(Prefs.controls) }
    }

    Heading("FujiNet")
    Item("Configuration", if (external) "It is external: use its own web page" else "FujiNet's web page: hosts and disks", Icons.Default.Public,
        enabled = !external && Native.fujinetRunning()) { ui.open(Screen.WEB) }
    Item("Restart FujiNet", "The machine starts again with it", Icons.Default.RestartAlt, enabled = !external && running) {
        Session.run { Native.fujinetRestart() }
        ui.closeAll()
    }
    Item("Console log", icon = Icons.AutoMirrored.Filled.Article, enabled = !external) { ui.open(Screen.LOG) }

    Heading("App")
    Item("ROMs", "Import the machines' system ROMs", Icons.Default.Memory) { ui.open(Screen.ROMS) }
    Item("Help", icon = Icons.AutoMirrored.Filled.HelpOutline) { ui.open(Screen.HELP) }
    Item("About", icon = Icons.Default.Info) { ui.open(Screen.ABOUT) }
    Item("Shut down", "Stops the machine and FujiNet", Icons.Default.PowerSettingsNew) { ui.shutdown() }
}

@Composable
private fun SettingsPage(ui: Ui) = Page(ui, "Settings", help = "settings") {
    val changes by Session.changes.collectAsState()
    val activity = LocalContext.current as MainActivity
    fun number(key: String, def: Int) = Native.getInt(key, def)
    fun apply(key: String, value: Int) { Native.setInt(key, value); Session.restart() }
    Heading("Machine")
    val machine = remember(changes) { Session.machine }
    val available = remember(changes) { Roms.available(Session.romsFolder) }
    Choice("Model", Options.MACHINES.names.mapIndexed { i, name -> if (i in available) name else "$name (no ROMs)" }, machine,
        "Starts it at once, connected to the same FujiNet", first = true) {
        if (it in available) Session.choose(it) else { Session.say("The ${Machine.short(it)} needs its ROMs"); ui.open(Screen.ROMS) }
    }
    Choice("Processor", Options.CPUS.names, remember(changes) { Options.CPUS.value }, "Restarts the machine") { Options.CPUS.value = it; Session.changed() }

    Heading("Picture")
    // a CoCo 2 has no RGB connector
    val inputs = Options.TV.names.indices.filter { Native.tvInputSupported(machine, it) }
    Choice("TV input", inputs.map { Options.TV.names[it] }, inputs.indexOf(remember(changes) { Options.TV.value }),
        "Composite gives the colors that games make from patterns; swap red and blue if they are the wrong way round") {
        Options.TV.value = inputs[it]
        Session.changed()
    }
    Choice("Artifact colors", Options.ARTIFACTS.names, remember(changes) { Options.ARTIFACTS.value }, "How the composite colors are made") {
        Options.ARTIFACTS.value = it
        Session.changed()
    }
    val smooth = remember(changes) { number("smooth", 0) != 0 }
    Item("Smooth scaling", "Blends the pixels when the picture is stretched", checked = smooth) { Native.setDisplayOptions(!smooth); Session.changed() }
    if (!ui.tv) Item("Full screen", "Hides the status and navigation bars", checked = Prefs.fullscreen.on) {
        Prefs.fullscreen.toggle()
        activity.systemBars()
    }

    Heading("Sound")
    var volume by remember { mutableFloatStateOf(number("volume", 100).toFloat()) }
    if (ui.tv) Choice("Volume", (0..10).map { "${it * 10}%" }, (volume / 10).toInt()) { volume = it * 10f; Native.setVolume(it * 10) }
    else Item("Volume", "${volume.toInt()}%", end = {
        Slider(volume, { volume = it; Native.setVolume(it.toInt()) }, Modifier.weightless(), valueRange = 0f..100f)
    })
    Item("Sound behind other apps", "The machine runs on there either way", checked = Prefs.soundBehind.on) { Prefs.soundBehind.toggle() }

    if (ui.touch) {
        Heading("Touch")
        Item("Vibrate on the controls", checked = Prefs.haptics.on) { Prefs.haptics.toggle() }
        Item("Vibrate on the keyboard", checked = Prefs.keyHaptics.on) { Prefs.keyHaptics.toggle() }
        Item("Swap sides", "The stick under the right thumb", checked = Prefs.swapSides.on) { Prefs.swapSides.toggle() }
        Item("Commands over the keyboard", Layout.MACROS.joinToString(" "), checked = Prefs.macros.on) { Prefs.macros.toggle() }
        Item("Keys repeat", "A held key types again. The CoCo's own keyboard does not", checked = Prefs.keyRepeat.on) { Prefs.keyRepeat.toggle() }
    }

    Heading("FujiNet")
    val external = remember(changes) { number("fujinet_external", 0) != 0 }
    var ask by remember { mutableStateOf(false) }
    Item("External FujiNet", if (external) "Connects to " + Native.getStr("fujinet_external_addr", "").ifEmpty { "127.0.0.1:65504" }
        else "Connects to another FujiNet's Becker port, instead of the one in the app", checked = external) {
        if (external) apply("fujinet_external", 0) else ask = true
    }
    if (ask) {
        var text by remember { mutableStateOf(Native.getStr("fujinet_external_addr", "").ifEmpty { "192.168.1.100:65504" }) }
        val valid = Native.validHostPort(text.trim())
        AlertDialog(
            onDismissRequest = { ask = false },
            title = { Text("External FujiNet") },
            text = {
                OutlinedTextField(text, { text = it }, singleLine = true, isError = !valid, label = { Text("Its address:port") },
                    supportingText = { Text(if (valid) "FujiNet listens on port 65504" else "Not an address:port") })
            },
            confirmButton = {
                TextButton({
                    ask = false
                    Native.setStr("fujinet_external_addr", text.trim())
                    apply("fujinet_external", 1)
                }, enabled = valid) { Text("Use it") }
            },
            dismissButton = { TextButton({ ask = false }) { Text("Cancel") } },
        )
    }
}

private fun Modifier.weightless() = this.padding(start = 12.dp).fillMaxWidth(0.6f)

@Composable
private fun MappingPage(ui: Ui) = Page(ui, "Controllers and keys", help = "controllers-and-keys") {
    val changes by Session.changes.collectAsState()
    var version by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { while (true) { delay(if (ui.capturing) 40 else 500); ui.pollCapture(); version++ } }

    if (ui.touch) {
        Heading("Joystick on the screen")
        Choice("Plays as", listOf("Right joystick", "Left joystick"), remember(changes) { Prefs.port },
            "Most games for one player want the right one", first = true) { Prefs.leftPort.on = it == Machine.LEFT_PORT }
        Item("Digital stick", "Goes to the stop, in eight directions", checked = remember(changes) { Prefs.digital.on }) { Prefs.digital.toggle() }
    }

    Heading("Gamepads")
    val enabled = remember(changes) { Native.getInt("enable_gamepad", 1) != 0 }
    Item("Use gamepads", "Restarts the machine", checked = enabled, first = !ui.touch) {
        Native.setInt("enable_gamepad", if (enabled) 0 else 1)
        Session.restart()
    }
    val analog = remember(changes) { Native.getInt("analog_joystick", 1) != 0 }
    Item("Analog sticks", "Off, a gamepad's stick goes to the stop, in eight directions", checked = analog) { Native.setAnalog(!analog); Session.changed() }
    val pads = remember(version) { Native.padCount() }
    if (pads == 0) Text("None connected. A USB or Bluetooth gamepad is picked up as it appears.", Modifier.padding(horizontal = 14.dp), color = Dim)
    for (i in 0 until pads) Choice(remember(version) { Native.padName(i) }, listOf("Automatic", "Right joystick", "Left joystick"),
        remember(version) { Native.padAssignment(i) } + 1,
        remember(version) { Native.padPort(i) }.let { if (it < 0) "Plays nothing" else if (it == Machine.LEFT_PORT) "Plays the left joystick" else "Plays the right joystick" }) {
        Native.padAssign(i, it - 1); version++
    }
    Heading("Map")
    Text(ui.mapNote.ifEmpty { "Pick a control, then press the key or gamepad button it should have." },
        Modifier.padding(horizontal = 14.dp, vertical = 4.dp), color = if (ui.capturing) Accent else Dim)
    if (ui.touch) Item("Show bindings on the controls", checked = Prefs.showBindings.on) { Prefs.showBindings.toggle() }
    var sure by remember { mutableStateOf(false) }
    Item("Defaults", "Every key and button as it was, and gamepads pick their ports") { sure = true }
    if (sure) AlertDialog(
        onDismissRequest = { sure = false },
        title = { Text("Reset the controls?") },
        text = { Text("Every key and gamepad button goes back to its default, and every gamepad picks its port by itself.") },
        confirmButton = {
            TextButton({
                sure = false
                Native.bindingsReset()
                for (i in 0 until Native.padCount()) Native.padAssign(i, -1)
                ui.mapNote = "Every control is back to its default."
                version++
            }) { Text("Reset") }
        },
        dismissButton = { TextButton({ sure = false }) { Text("Cancel") } },
    )
    for (target in 0..Machine.RESET) {
        val what = remember(version, target) { bindingNames(target) }
        Item(Native.targetName(target).orEmpty(), if (ui.target == target) "Press a key or a button…" else what.joinToString(" · ").ifEmpty { "Nothing" },
            end = {
                if (what.isNotEmpty() && ui.target != target) IconButton({ Native.bindingClear(target); version++ }) {
                    Icon(Icons.Default.Delete, "Clear ${Native.targetName(target)}", tint = Dim)
                }
            }) { ui.stopMapping(); ui.capture(target) }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun WebPage(ui: Ui) = Page(ui, "FujiNet", help = "fujinet", wide = true, scroll = false) {
    AndroidView({ context ->
        WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            // The page edits a host in a prompt(), which a WebView without this cancels.
            webChromeClient = WebChromeClient()
            // FujiNet's own pages stay here; a link out goes to the browser.
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    if (request.url.host == "127.0.0.1") return false
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, request.url)) }
                    return true
                }
            }
            loadUrl(Native.webUiUrl())
            requestFocus()
        }
    }, Modifier.fillMaxSize(), onRelease = { it.destroy() })
}

@Composable
private fun LogPage(ui: Ui) = Page(ui, "FujiNet console log", help = "the-console-log", wide = true, scroll = false) {
    val context = LocalContext.current
    val lines by produceState(emptyList<String>()) {
        while (true) { value = withContext(Dispatchers.IO) { Native.fujinetLog().lines() }; delay(1000) }
    }
    val list = rememberLazyListState()
    val atEnd = !list.canScrollForward
    LaunchedEffect(lines.size) { if (atEnd && lines.isNotEmpty()) list.scrollToItem(lines.lastIndex) }
    val copy = {
        (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
            .setPrimaryClip(ClipData.newPlainText("FujiNet log", lines.takeLast(2000).joinToString("\n")))
    }
    Column(Modifier.fillMaxSize().remoteScroll(list)) {
        if (ui.tv) Item("Copy", first = true, onClick = copy)
        else Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) { TextButton(copy) { Text("Copy") } }
        LazyColumn(Modifier.fillMaxSize().background(Color.Black).padding(6.dp), list) {
            items(lines) { Text(it, fontFamily = FontFamily.Monospace, fontSize = 11.sp, lineHeight = 14.sp, color = Color(0xFFC8C4BC)) }
        }
    }
}

@Composable
private fun AboutPage(ui: Ui) = Page(ui, "About") {
    val context = LocalContext.current
    fun browse(url: String) { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } }
    Text("FujiNet Go CoCo ${BuildConfig.VERSION_NAME}\n\nA Tandy Color Computer 2 or 3 with a built-in FujiNet. The machine is XRoar (GPL-3.0-or-later), by Ciaran Anscomb, " +
        "and its disk ROM is FujiDOS.\n\n" +
        "Core ${BuildConfig.CORE_VERSION} · FujiNet ${BuildConfig.FUJINET_COMMIT}\n\n" +
        "Copyright © 2026 Thomas Cherryhomes — GPL-3.0-or-later", Modifier.padding(14.dp))
    Item("fujinet.online", first = true) { browse("https://fujinet.online/") }
    Item("Source code") { browse("https://github.com/FujiNetWIFI/fujinet-go-coco") }
    Item("Licenses and credits") { ui.open(Screen.HELP, "about-and-licenses") }
}
