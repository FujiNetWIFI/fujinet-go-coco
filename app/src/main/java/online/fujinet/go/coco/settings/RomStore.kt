package online.fujinet.go.coco.settings

import android.content.Context
import java.io.File
import online.fujinet.go.coco.RuntimeInstaller
import online.fujinet.go.coco.input.Coco

/**
 * System-ROM directory layout and presence checks for the "System ROMs
 * required" gate (ui/RomGate.kt). Mirrors the layout RuntimeInstaller
 * produces (<filesDir>/xroar/roms -- XRoar's -rompath), computed
 * independently here so the gate can check status before a session exists.
 *
 * Release builds ship only the freely redistributable HDB-DOS ROMs (see
 * COMPLIANCE.md); the Tandy/Microsoft BASIC ROMs are user-imported into the
 * same directory. XRoar resolves ROMs by basename, so the file names below
 * are load-bearing. Dev builds (-PcocoRoms=true) also bundle the BASIC ROMs
 * as assets, which ensureShippedRoms() stages copy-if-missing -- a user
 * import always wins over a bundled copy.
 */
object RomStore {

    /**
     * The user-imported ROM slots. bas13 and extbas11 are both 8192 bytes,
     * so imports are per-slot (the user says which one they picked) rather
     * than classified by size. CRCs are the canonical Tandy dumps; other
     * revisions exist and mostly work, so a CRC mismatch at the right size
     * is accepted with a warning rather than rejected.
     */
    enum class RomSlot(
        val fileName: String,
        val label: String,
        val expectedSize: Int,
        val expectedCrc: Long,
    ) {
        BAS13("bas13.rom", "Color BASIC 1.3", 8192, 0xD8F4D15EL),
        EXTBAS11("extbas11.rom", "Extended Color BASIC 1.1", 8192, 0xA82A6254L),
        COCO3("coco3.rom", "CoCo 3 Super Extended BASIC", 32768, 0xB4C88D6CL),
    }

    fun romsDir(context: Context): File =
        File(File(context.filesDir, "xroar"), "roms").apply { mkdirs() }
            .also { RuntimeInstaller.ensureShippedRoms(context, it) }

    data class RomStatus(val slot: RomSlot, val present: Boolean)

    fun status(context: Context): List<RomStatus> {
        val dir = romsDir(context)
        return RomSlot.entries.map { slot ->
            val f = File(dir, slot.fileName)
            RomStatus(slot, f.isFile && f.length() == slot.expectedSize.toLong())
        }
    }

    /** CoCo 2 boots from bas13+extbas11; CoCo 3 from coco3. */
    fun hasSystemRoms(context: Context, machine: Int): Boolean {
        val dir = romsDir(context)
        fun present(slot: RomSlot): Boolean {
            val f = File(dir, slot.fileName)
            return f.isFile && f.length() == slot.expectedSize.toLong()
        }
        return when (machine) {
            Coco.MACHINE_COCO2 -> present(RomSlot.BAS13) && present(RomSlot.EXTBAS11)
            else -> present(RomSlot.COCO3)
        }
    }

    /** Whether any machine can boot -- the gate lifts as soon as one can. */
    fun hasAnyBootableSet(context: Context): Boolean =
        hasSystemRoms(context, Coco.MACHINE_COCO2) || hasSystemRoms(context, Coco.MACHINE_COCO3)
}
