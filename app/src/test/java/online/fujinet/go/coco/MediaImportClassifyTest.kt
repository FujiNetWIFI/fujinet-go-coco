package online.fujinet.go.coco

import online.fujinet.go.coco.settings.RomStore
import org.junit.Assert.assertEquals
import org.junit.Test

class MediaImportClassifyTest {

    @Test
    fun referenceDumpsClassifyCleanly() {
        for (slot in RomStore.RomSlot.entries) {
            assertEquals(
                MediaImport.RomImportResult.Success(slot.fileName, crcMatches = true),
                MediaImport.classify(slot, slot.expectedSize.toLong(), slot.expectedCrc),
            )
        }
    }

    @Test
    fun rightSizeWrongCrcIsAcceptedWithWarning() {
        // Alternate BASIC revisions are legitimate: accept, but flag them.
        val slot = RomStore.RomSlot.BAS13
        assertEquals(
            MediaImport.RomImportResult.Success("bas13.rom", crcMatches = false),
            MediaImport.classify(slot, 8192L, 0xDEADBEEFL),
        )
    }

    @Test
    fun wrongSizeIsRejected() {
        val slot = RomStore.RomSlot.COCO3
        assertEquals(
            MediaImport.RomImportResult.WrongSize(8192L, 32768),
            MediaImport.classify(slot, 8192L, slot.expectedCrc),
        )
    }
}
