package online.fujinet.go.coco

import java.io.File
import java.util.zip.CRC32
import online.fujinet.go.coco.core.Machine

/**
 * The ROM files that the machines read, under the names XRoar looks for. The app
 * has none of them: the user imports their own. (FujiDOS, the disk ROM, comes
 * with the app.)
 */
enum class Rom(val file: String, val size: Int, val crc: Long, val title: String, val machine: Int) {
    COCO3("coco3.rom", 32768, 0xB4C88D6C, "Super Extended Color BASIC", Machine.COCO3),
    BAS13("bas13.rom", 8192, 0xD8F4D15E, "Color BASIC 1.3", Machine.COCO2),
    BAS12("bas12.rom", 8192, 0x54368805, "Color BASIC 1.2", Machine.COCO2),
    BAS11("bas11.rom", 8192, 0x6270955A, "Color BASIC 1.1", Machine.COCO2),
    BAS10("bas10.rom", 8192, 0x00B50AAA, "Color BASIC 1.0", Machine.COCO2),
    EXTBAS11("extbas11.rom", 8192, 0xA82A6254, "Extended Color BASIC 1.1", Machine.COCO2),
    EXTBAS10("extbas10.rom", 8192, 0x6111A086, "Extended Color BASIC 1.0", Machine.COCO2),
}

object Roms {
    /** A part of a machine, and the ROMs that will do for it. */
    class Need(val title: String, val any: List<Rom>)

    /** What each machine needs to start. */
    val SETS: Map<Int, List<Need>> = linkedMapOf(
        Machine.COCO3 to listOf(Need("Super Extended Color BASIC", listOf(Rom.COCO3))),
        Machine.COCO2 to listOf(
            Need("Color BASIC", listOf(Rom.BAS13, Rom.BAS12, Rom.BAS11, Rom.BAS10)),
            Need("Extended Color BASIC", listOf(Rom.EXTBAS11, Rom.EXTBAS10)),
        ),
    )

    fun has(folder: File, rom: Rom) = File(folder, rom.file).length() == rom.size.toLong()

    /** What [machine] still lacks. */
    fun missing(folder: File, machine: Int): List<String> =
        SETS.getValue(machine).filter { need -> need.any.none { has(folder, it) } }.map { it.title }

    fun available(folder: File): List<Int> = SETS.keys.filter { missing(folder, it).isEmpty() }

    /** [exact] when these are the bytes that everybody's copy has. */
    class Found(val rom: Rom, val image: ByteArray, val exact: Boolean)

    /** By its bytes, or another revision by its name and size, or by what is in it. */
    fun identify(name: String, image: ByteArray): Found? {
        val crc = crc(image)
        Rom.entries.firstOrNull { it.crc == crc }?.let { return Found(it, image, true) }
        if (Rom.entries.none { it.size == image.size }) return null
        val base = name.substringAfterLast('/')
        Rom.entries.firstOrNull { it.file.equals(base, ignoreCase = true) && it.size == image.size }?.let { return Found(it, image, false) }
        return looksLike(image)?.let { Found(it, image, false) }
    }

    /** Another revision: Extended BASIC starts with "EX", and the other two end
     *  with a reset vector into themselves. */
    private fun looksLike(image: ByteArray): Rom? {
        fun starts(text: String) = text.indices.all { image[it] == text[it].code.toByte() }
        val reset = (image[image.size - 2].toInt() and 0xFF) shl 8 or (image[image.size - 1].toInt() and 0xFF)
        return when (image.size) {
            Rom.COCO3.size -> if (starts("EX") && reset in 0x8000..0xFEFF) Rom.COCO3 else null
            else -> if (starts("EX")) Rom.EXTBAS11 else if (reset in 0xA000..0xBFFF) Rom.BAS13 else null
        }
    }

    /** Every ROM in [files], names and bytes. */
    fun find(files: List<Pair<String, ByteArray>>): List<Found> =
        files.mapNotNull { (name, image) -> identify(name, image) }.sortedByDescending { it.exact }.distinctBy { it.rom }

    fun crc(image: ByteArray): Long = CRC32().apply { update(image) }.value
}
