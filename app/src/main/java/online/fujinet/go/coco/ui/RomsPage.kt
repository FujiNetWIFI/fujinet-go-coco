package online.fujinet.go.coco.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import online.fujinet.go.coco.Media
import online.fujinet.go.coco.Rom
import online.fujinet.go.coco.Roms
import online.fujinet.go.coco.Session
import online.fujinet.go.coco.core.Machine
import online.fujinet.go.coco.core.Options

/** What there is of each machine's ROMs. The first page of a new install. */
@Composable
fun RomsPage(ui: Ui) = Page(ui, "ROMs", help = "roms") {
    val changes by Session.changes.collectAsState()
    val state by Session.state.collectAsState()
    val folder = Session.romsFolder
    val context = LocalContext.current
    if (state == Session.State.NO_ROMS) Text(
        "Tandy's ROMs are not part of this app. Import your own to start: for the CoCo 3 its one 32K ROM, " +
            "for the CoCo 2 Color BASIC and Extended Color BASIC (8K each). FujiDOS, the disk ROM, is here already.",
        Modifier.padding(horizontal = 14.dp, vertical = 6.dp))
    Item("Import ROMs…", "One file or many, any names, or a .zip. Each is known by what is in it", Icons.Default.FileOpen, first = true) { ui.closeAll(); ui.importRoms() }
    if (ui.tv) Text("With no file picker, copy the files to ${Media.dropFolder(context)?.path} first, then choose Import ROMs. See Help: On a TV.",
        Modifier.padding(horizontal = 14.dp, vertical = 4.dp), color = Dim)

    Heading("Machines")
    for (machine in Roms.SETS.keys) {
        val missing = remember(changes) { Roms.missing(folder, machine) }
        Item(Options.MACHINES.names[machine], when {
            missing.isEmpty() -> if (machine == Session.machine) "Ready, and chosen" else "Ready"
            else -> "Needs: " + missing.joinToString()
        }, enabled = missing.isEmpty(), end = {
            if (missing.isEmpty()) Icon(Icons.Default.CheckCircle, null, tint = Accent)
        }) { if (machine != Session.machine) Session.choose(machine); ui.closeAll() }
    }
    Heading("Imported")
    val there = remember(changes) { Rom.entries.filter { Roms.has(folder, it) } }
    if (there.isEmpty()) Text("None yet.", Modifier.padding(horizontal = 14.dp), color = Dim)
    for (rom in there) Item(rom.title, Machine.short(rom.machine), enabled = false)
}
