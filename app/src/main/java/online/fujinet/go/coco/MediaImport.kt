package online.fujinet.go.coco

import android.content.Context
import android.net.Uri
import java.io.File
import online.fujinet.go.coco.settings.RomStore

/**
 * Storage Access Framework import for CoCo system ROMs, modelled on
 * fujinet-go-intv's MediaImport. Imports are per-slot -- the user picks
 * which ROM they are importing (bas13 and extbas11 are both 8 KB, so size
 * cannot classify) -- and land in <filesDir>/xroar/roms under the basename
 * XRoar's romlists expect.
 *
 * Size must match the slot exactly. CRC is checked against the canonical
 * Tandy dump but a mismatch is accepted with a warning ([Success.crcMatches]
 * false): alternate BASIC revisions are real and mostly work.
 */
object MediaImport {

    sealed class RomImportResult {
        data class Success(val fileName: String, val crcMatches: Boolean) : RomImportResult()
        data class WrongSize(val actualSize: Long, val expectedSize: Int) : RomImportResult()
        object ReadFailed : RomImportResult()
    }

    /** Pure size/CRC verdict, split out so it is unit-testable. */
    internal fun classify(slot: RomStore.RomSlot, size: Long, crc: Long): RomImportResult =
        when {
            size != slot.expectedSize.toLong() -> RomImportResult.WrongSize(size, slot.expectedSize)
            else -> RomImportResult.Success(slot.fileName, crc == slot.expectedCrc)
        }

    fun importSystemRom(context: Context, uri: Uri, slot: RomStore.RomSlot): RomImportResult {
        val romsDir = RomStore.romsDir(context)
        val temp = File(romsDir, ".import-tmp")
        val copied = copyTo(context, uri, temp) ?: return RomImportResult.ReadFailed

        val verdict = classify(slot, copied.length(), crc32Of(copied))
        if (verdict !is RomImportResult.Success) {
            copied.delete()
            return verdict
        }
        val dest = File(romsDir, slot.fileName)
        dest.delete()
        if (!copied.renameTo(dest)) {
            copied.copyTo(dest, overwrite = true)
            copied.delete()
        }
        return verdict
    }

    private fun crc32Of(file: File): Long {
        val crc = java.util.zip.CRC32()
        file.inputStream().use { input ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                crc.update(buf, 0, n)
            }
        }
        return crc.value
    }

    private fun copyTo(context: Context, uri: Uri, dest: File): File? {
        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            } ?: return null
            dest
        } catch (_: Exception) {
            null
        }
    }
}
