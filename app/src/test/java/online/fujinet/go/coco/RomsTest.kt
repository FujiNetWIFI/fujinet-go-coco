package online.fujinet.go.coco

import java.io.File
import online.fujinet.go.coco.core.Machine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** Made-up images only: no ROM is in the repository. */
class RomsTest {
    @get:Rule val tmp = TemporaryFolder()
    private fun put(rom: Rom) = File(tmp.root, rom.file).writeBytes(ByteArray(rom.size))

    private fun image(size: Int, start: String, reset: Int) = ByteArray(size).also {
        start.forEachIndexed { i, c -> it[i] = c.code.toByte() }
        it[size - 2] = (reset shr 8).toByte()
        it[size - 1] = reset.toByte()
    }

    @Test fun anotherRevisionIsKnownByWhatIsInIt() {
        assertEquals(Rom.COCO3, Roms.identify("x.bin", image(32768, "EX", 0x8C1B))!!.rom)
        assertEquals(Rom.BAS13, Roms.identify("x.bin", image(8192, "", 0xA027))!!.rom)
        assertEquals(Rom.EXTBAS11, Roms.identify("x.bin", image(8192, "EX", 0x4439))!!.rom)
        assertTrue(!Roms.identify("x.bin", image(8192, "", 0xA027))!!.exact)
        assertNull("a disk ROM", Roms.identify("disk11.rom", image(8192, "DK", 0x4439)))
    }

    @Test fun byNameAndSizeTogether() {
        assertEquals(Rom.BAS10, Roms.identify("a/BAS10.rom", ByteArray(8192))!!.rom)
        assertNull(Roms.identify("bas13.rom", ByteArray(8191)))
        assertNull(Roms.identify("readme.txt", ByteArray(8192)))
        assertNull(Roms.identify("a disk", ByteArray(161280)))
        assertNull(Roms.identify("nothing", ByteArray(0)))
    }

    @Test fun aMachineOpensWhenItsSetIsWhole() {
        assertTrue(Roms.available(tmp.root).isEmpty())
        put(Rom.BAS11)
        assertEquals(listOf("Extended Color BASIC"), Roms.missing(tmp.root, Machine.COCO2))
        put(Rom.EXTBAS10)
        assertEquals("any revision will do", listOf(Machine.COCO2), Roms.available(tmp.root))
        put(Rom.COCO3)
        assertEquals(listOf(Machine.COCO3, Machine.COCO2), Roms.available(tmp.root))
        File(tmp.root, Rom.BAS11.file).writeBytes(ByteArray(9))
        assertEquals("a cut file is none", listOf(Machine.COCO3), Roms.available(tmp.root))
    }

    @Test fun everyRomIsItsOwn() {
        assertEquals(Rom.entries.size, Rom.entries.map { it.file.lowercase() }.toSet().size)
        assertEquals(Rom.entries.size, Rom.entries.map { it.crc }.toSet().size)
    }
}
