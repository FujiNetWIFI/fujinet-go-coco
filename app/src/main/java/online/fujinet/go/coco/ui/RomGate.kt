package online.fujinet.go.coco.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import online.fujinet.go.coco.MediaImport
import online.fujinet.go.coco.R
import online.fujinet.go.coco.settings.RomStore

private val GateGreen = Color(0xFF8BC34A)
private val GateBackground = Color(0xFF0C140A)
private val GateBody = Color(0xFFE7ECE3)

/**
 * Shown in place of the emulator surface until a bootable ROM set exists --
 * release builds ship no Tandy BASIC ROMs (see COMPLIANCE.md), so this is
 * every user's first-run screen unless they built with -PcocoRoms=true.
 * Imports are per-slot: bas13.rom and extbas11.rom are both 8 KB, so the
 * user tells us which one they picked. [onImported] is called after each
 * import attempt so the caller can re-check [RomStore.hasAnyBootableSet].
 */
@Composable
fun RomGate(onImported: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var refreshToken by remember { mutableIntStateOf(0) }
    val status = remember(refreshToken) { RomStore.status(context) }
    var pendingSlot by remember { mutableStateOf<RomStore.RomSlot?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val slot = pendingSlot
        pendingSlot = null
        if (uri == null || slot == null) return@rememberLauncherForActivityResult
        when (val result = MediaImport.importSystemRom(context, uri, slot)) {
            is MediaImport.RomImportResult.Success -> {
                val note = if (result.crcMatches) "" else
                    " (note: not the reference dump -- most revisions work)"
                Toast.makeText(context, "Imported ${result.fileName}$note", Toast.LENGTH_LONG).show()
            }
            is MediaImport.RomImportResult.WrongSize -> {
                Toast.makeText(
                    context,
                    "${slot.label} must be ${result.expectedSize} bytes (picked file is ${result.actualSize})",
                    Toast.LENGTH_LONG,
                ).show()
            }
            MediaImport.RomImportResult.ReadFailed -> {
                Toast.makeText(context, "Could not read the selected file", Toast.LENGTH_SHORT).show()
            }
        }
        refreshToken++
        onImported()
    }

    Column(
        modifier = modifier.fillMaxSize().background(GateBackground)
            .verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.fujinet_toolbar),
            contentDescription = null,
            modifier = Modifier.size(64.dp),
        )
        Text(
            "CoCo system ROMs required",
            style = MaterialTheme.typography.titleLarge,
            color = GateGreen,
            modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
        )
        Text(
            "Import BASIC ROMs from your own Color Computer. CoCo 2 needs " +
                "Color BASIC + Extended Color BASIC; CoCo 3 needs Super " +
                "Extended BASIC. HDB-DOS and FujiNet support are built in.",
            style = MaterialTheme.typography.bodyMedium,
            color = GateBody,
            modifier = Modifier.padding(bottom = 16.dp),
        )
        status.forEach { rom ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 4.dp),
            ) {
                Text(
                    (if (rom.present) "✓ " else "✗ ") +
                        "${rom.slot.label} (${rom.slot.fileName}, ${rom.slot.expectedSize} B)",
                    color = if (rom.present) GateGreen else GateBody,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.width(320.dp),
                )
                val blip = LocalUiHaptic.current
                Button(onClick = {
                    blip()
                    pendingSlot = rom.slot
                    picker.launch(arrayOf("*/*"))
                }) {
                    Text(if (rom.present) "Replace" else "Import")
                }
            }
        }
    }
}
