package online.fujinet.go.coco.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import online.fujinet.go.coco.input.Coco
import online.fujinet.go.coco.settings.RomStore

private val MACHINE_LABELS = listOf("CoCo 2" to Coco.MACHINE_COCO2, "CoCo 3" to Coco.MACHINE_COCO3)

// TV input / artifact mode. RGB is CoCo 3 only (filtered out for the CoCo 2).
private val DISPLAY_LABELS = listOf(
    "S-Video (no artifacts)" to Coco.TV_SVIDEO,
    "Composite (blue-red)" to Coco.TV_COMPOSITE_BR,
    "Composite (red-blue)" to Coco.TV_COMPOSITE_RB,
    "RGB" to Coco.TV_RGB,
)

// Composite cross-colour (artifact) renderer.
private val CCR_LABELS = listOf(
    "None" to Coco.CCR_NONE,
    "Simple (2-bit)" to Coco.CCR_SIMPLE,
    "5-bit" to Coco.CCR_5BIT,
    "Partial NTSC" to Coco.CCR_PARTIAL,
    "Simulated" to Coco.CCR_SIMULATED,
)

/**
 * Machine + artifact settings. Switching the machine (CoCo 2 <-> CoCo 3) restarts
 * the emulated machine in place (FujiNet stays connected, HDB-DOS reboots into
 * CONFIG). The Display row picks the video signal / artifact phase (S-Video has
 * no artifact colours; the two composite phases produce them; RGB is the CoCo 3's
 * digital output). The Artifact row picks the composite cross-colour renderer.
 * A Reset button hard-resets the current machine.
 */
@Composable
fun SettingsDialog(
    machine: Int,
    tvInput: Int,
    ccr: Int,
    keyboardHaptics: Boolean,
    joystickHaptics: Boolean,
    interfaceHaptics: Boolean,
    onApply: (machine: Int, tvInput: Int, ccr: Int) -> Unit,
    onKeyboardHapticsChange: (Boolean) -> Unit,
    onJoystickHapticsChange: (Boolean) -> Unit,
    onInterfaceHapticsChange: (Boolean) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    var draftMachine by remember { mutableIntStateOf(machine) }
    var draftTv by remember { mutableIntStateOf(tvInput) }
    var draftCcr by remember { mutableIntStateOf(ccr) }

    // Only machines whose (user-imported) ROM set is present are offered;
    // the other's row reappears as soon as its ROMs are imported at the gate.
    val context = LocalContext.current
    val machineOptions = remember {
        MACHINE_LABELS.filter { (_, m) -> RomStore.hasSystemRoms(context, m) }
            .ifEmpty { MACHINE_LABELS }
    }

    // Re-provided from the live value so switching Interface haptics off goes
    // quiet on the very next tap in this dialog.
    ProvideUiHaptics(enabled = interfaceHaptics) {
    val blip = LocalUiHaptic.current
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                blip()
                if (draftMachine != machine || draftTv != tvInput || draftCcr != ccr) {
                    onApply(draftMachine, draftTv, draftCcr)
                }
                onDismiss()
            }) { Text("Apply") }
        },
        dismissButton = { TextButton(onClick = { blip(); onDismiss() }) { Text("Cancel") } },
        title = { Text("Settings") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                OptionRow("Machine", machineOptions, draftMachine) {
                    draftMachine = it
                    // RGB is CoCo 3 only; fall back when switching to the CoCo 2.
                    if (it != Coco.MACHINE_COCO3 && draftTv == Coco.TV_RGB) {
                        draftTv = Coco.TV_COMPOSITE_BR
                    }
                }
                if (machineOptions.size < MACHINE_LABELS.size) {
                    Text(
                        "Other machines need their system ROMs imported first.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Text("Artifact / video", style = MaterialTheme.typography.titleSmall)

                // RGB only applies to the CoCo 3.
                val displayOptions =
                    if (draftMachine == Coco.MACHINE_COCO3) DISPLAY_LABELS
                    else DISPLAY_LABELS.filter { it.second != Coco.TV_RGB }
                OptionRow("Display", displayOptions, draftTv) { draftTv = it }
                OptionRow("Artifact", CCR_LABELS, draftCcr) { draftCcr = it }

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Text("Haptics", style = MaterialTheme.typography.titleSmall)
                // Haptics apply live (no session restart), so they call back immediately
                // rather than going through the draft/Apply path the machine options use.
                ToggleRow("Keyboard haptics", keyboardHaptics, onKeyboardHapticsChange)
                ToggleRow("Joystick haptics", joystickHaptics, onJoystickHapticsChange)
                ToggleRow("Interface haptics", interfaceHaptics, onInterfaceHapticsChange)

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                OutlinedButton(
                    onClick = { blip(); onReset(); onDismiss() },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Reset") }
            }
        },
    )
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        val blip = LocalUiHaptic.current
        Switch(checked = checked, onCheckedChange = { blip(); onCheckedChange(it) })
    }
}

@Composable
private fun OptionRow(
    label: String,
    options: List<Pair<String, Int>>,
    selected: Int,
    onSelect: (Int) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = options.firstOrNull { it.second == selected }?.first ?: options.first().first
    val blip = LocalUiHaptic.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Box {
            OutlinedButton(onClick = { blip(); expanded = true }) {
                Text(selectedLabel, textAlign = TextAlign.End)
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { (optLabel, optValue) ->
                    DropdownMenuItem(
                        text = { Text(optLabel) },
                        onClick = { blip(); onSelect(optValue); expanded = false },
                    )
                }
            }
        }
    }
}
