package it.anas.fotopulizia.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VerdictTest {
    private fun v(op: Operation, ok: Boolean, visible: Boolean, trashed: Boolean, target: Boolean = false) =
        Verdict.of(op, ok, visible, trashed, target)

    @Test fun trash() {
        assertEquals(OpResult.CONFIRMED, v(Operation.TRASH, true, true, true))
        assertEquals(OpResult.CONFIRMED, v(Operation.TRASH, false, true, true))
        assertEquals(OpResult.UNVERIFIED, v(Operation.TRASH, true, false, false))
        assertEquals(OpResult.UNVERIFIED, v(Operation.TRASH, false, false, false))
        assertEquals(OpResult.ERROR, v(Operation.TRASH, true, true, false))
    }

    @Test fun restore() {
        assertEquals(OpResult.CONFIRMED, v(Operation.RESTORE, true, true, false))
        assertEquals(OpResult.UNVERIFIED, v(Operation.RESTORE, true, false, false))
        assertEquals(OpResult.ERROR, v(Operation.RESTORE, true, true, true))
        assertEquals(OpResult.ERROR, v(Operation.RESTORE, false, false, false))
    }

    @Test fun move() {
        assertEquals(OpResult.CONFIRMED, v(Operation.MOVE_ALBUM, true, true, false, true))
        assertEquals(OpResult.ERROR, v(Operation.MOVE_ALBUM, true, true, false, false))
        assertEquals(OpResult.UNVERIFIED, v(Operation.MOVE_BACK, true, false, false))
        assertEquals(OpResult.ERROR, v(Operation.MOVE_BACK, false, false, false))
    }

    @Test fun unverifiedTrashStaysRestorableUntilConfirmedRestore() {
        fun e(t: Long, op: Operation, r: OpResult) = LogEntry(t, op, "n", "a", 1, "DCIM/Camera/", r)
        val l = listOf(e(1, Operation.TRASH, OpResult.UNVERIFIED), e(2, Operation.RESTORE, OpResult.UNVERIFIED))
        assertEquals(1, LogState.restorableTrashed(l).size)
        assertTrue(LogState.restorableTrashed(l + e(3, Operation.RESTORE, OpResult.CONFIRMED)).isEmpty())
    }

    @Test fun onlyPublicFoldersCanMove() {
        assertTrue(PathLogic.canMoveToAlbum("DCIM/Camera/"))
        assertTrue(PathLogic.canMoveToAlbum("Pictures/Foo"))
        assertFalse(PathLogic.canMoveToAlbum("Android/media/com.whatsapp/WhatsApp/Media/"))
        assertFalse(PathLogic.canMoveToAlbum("DCIM/Da eliminare/"))
        assertFalse(PathLogic.canMoveToAlbum(""))
    }
}
