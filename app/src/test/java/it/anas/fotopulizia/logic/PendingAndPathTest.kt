package it.anas.fotopulizia.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PendingAndPathTest {
    @Test fun pendingRoundTripWithNastyNames() {
        val p = PendingOp(
            Operation.MOVE_BACK, 99L, listOf(
                PendingItem("content://media/external/images/media/1", "a\tb\nc \u00e9\uD83D\uDCF7.jpg", 5, "DCIM/Da eliminare/", "DCIM/Camera/"),
                PendingItem("content://media/external/video/media/2", "v.mp4", 7, "DCIM/Camera/", "")
            )
        )
        assertEquals(p, PendingCodec.decode(PendingCodec.encode(p)))
    }

    @Test fun pendingDecodeRejectsGarbage() {
        assertNull(PendingCodec.decode(""))
        assertNull(PendingCodec.decode("X1\tTRASH\t1\n"))
        assertNull(PendingCodec.decode("P1\tTRASH\t1\n"))
        assertNull(PendingCodec.decode("P1\tTRASH\t1\nbroken\n"))
        assertNull(PendingCodec.decode("P1\tNOPE\t1\nu\tn\t1\tp\tt\n"))
    }

    @Test fun pathNormalizeAndSame() {
        assertEquals("DCIM/Da eliminare/", PathLogic.normalize("/DCIM/Da eliminare"))
        assertEquals("", PathLogic.normalize("  / "))
        assertTrue(PathLogic.same("DCIM/Da eliminare", PathLogic.ALBUM_PATH))
        assertTrue(PathLogic.same("dcim/da eliminare/", PathLogic.ALBUM_PATH))
        assertFalse(PathLogic.same("DCIM/Camera/", PathLogic.ALBUM_PATH))
        assertFalse(PathLogic.same("", ""))
    }
}
