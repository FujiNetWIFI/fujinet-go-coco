package online.fujinet.go.coco.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.SdCard
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.io.File
import online.fujinet.go.coco.Media
import online.fujinet.go.coco.Session

@Composable
fun DisksPage(ui: Ui) = Page(ui, "Disks", help = "disks") {
    val changes by Session.changes.collectAsState()
    val context = LocalContext.current
    val images = remember(changes) { Media.images(Media.sdFolder(context)) }
    var gone by remember { mutableStateOf<File?>(null) }

    Heading("FujiNet's SD folder")
    Item("Import disks to SD…", Media.DISKS.joinToString(" ") { ".$it" } + ", or a .zip of them. Then mount them in CONFIG, host SD", Icons.Default.SdCard, first = true) {
        ui.closeAll(); ui.importToSd()
    }
    if (images.isEmpty()) Text("Nothing in it yet. CONFIG has the disks on the network too.", Modifier.padding(horizontal = 14.dp, vertical = 6.dp), color = Dim)
    for (image in images) Item(image.name, size(image), end = {
        Row {
            IconButton({ ui.export(image) }) { Icon(Icons.Default.SaveAlt, "Save a copy of ${image.name}", tint = Dim) }
            IconButton({ gone = image }) { Icon(Icons.Default.Delete, "Delete ${image.name}", tint = Dim) }
        }
    }) { ui.export(image) }

    gone?.let { image ->
        AlertDialog(
            onDismissRequest = { gone = null },
            title = { Text("Delete ${image.name}?") },
            text = { Text("The app's copy is deleted, with what was written to it.") },
            confirmButton = { TextButton({ gone = null; Media.remove(image) }) { Text("Delete") } },
            dismissButton = { TextButton({ gone = null }) { Text("Cancel") } },
        )
    }
}

private fun size(image: File) = (image.length() / 1024).let { if (it >= 10 * 1024) "${it / 1024} MB" else "$it KB" }
