package online.fujinet.go.coco

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** From version 1. */
class UpgradeTest {
    @get:Rule val tmp = TemporaryFolder()

    @Test fun theConfigKeepsItsHosts() {
        assertNull(RuntimeInstaller.repaired("[General]\nx=1\n\n[BOIP]\nenabled=1\n"))
        assertEquals("", RuntimeInstaller.repaired(""))
        assertEquals("", RuntimeInstaller.repaired("\u0000\u0000"))
        val fixed = RuntimeInstaller.repaired("[Host1]\ntype=TNFS\nname=my.host\n")!!
        assertTrue(fixed.startsWith("[Host1]\ntype=TNFS\nname=my.host\n"))
        assertTrue("[BOIP]\nenabled=1\n" in fixed && "port=65504" in fixed)
        assertNull(RuntimeInstaller.repaired(fixed))
    }

    @Test fun theRomsMove() {
        val old = tmp.newFolder("xroar", "roms")
        val new = File(tmp.root, "roms")
        for (name in listOf("coco3.rom", "bas13.rom", "hdbdw3bc3.rom")) File(old, name).writeText("old")
        RuntimeInstaller.moveRoms(old, new)
        assertEquals("old", File(new, "bas13.rom").readText())
        assertTrue("HDB-DOS stays behind", !File(new, "hdbdw3bc3.rom").exists())
        File(new, "bas13.rom").writeText("new")
        File(old, "bas13.rom").writeText("old")
        RuntimeInstaller.moveRoms(old, new)
        assertEquals("one that is there stays", "new", File(new, "bas13.rom").readText())
        RuntimeInstaller.moveRoms(File(tmp.root, "none"), new)
    }

    @Test fun theSettingsCarryOver() {
        val got = RuntimeInstaller.migrated(mapOf("machine" to 1, "tv_mode" to 2, "ccr" to 3, "joystickDigital" to true,
            "keyboardHaptics" to false, "unknown" to 3, "interfaceHaptics" to true))
        assertEquals(mapOf("machine" to 1, "tv_input" to 2, "ccr" to 3, "touch_digital" to 1, "keyboard_haptics" to 0), got)
        assertTrue(RuntimeInstaller.migrated(emptyMap<String, Any>()).isEmpty())
    }
}
