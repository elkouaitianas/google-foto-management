package it.anas.fotopulizia.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LogStateTest {
    private fun e(t: Long, op: Operation, uri: String, res: OpResult = OpResult.CONFIRMED, path: String = "DCIM/Camera/") =
        LogEntry(t, op, "n-$uri", uri, 10, path, res)

    @Test fun trashedThenRestoredIsNotRestorable() {
        val l = listOf(e(1, Operation.TRASH, "a"), e(2, Operation.RESTORE, "a"))
        assertTrue(LogState.restorableTrashed(l).isEmpty())
    }

    @Test fun trashedOnlyIsRestorable() {
        val l = listOf(e(1, Operation.TRASH, "a"), e(2, Operation.TRASH, "b"))
        assertEquals(listOf("a", "b"), LogState.restorableTrashed(l).map { it.uri })
    }

    @Test fun cancelledAndErrorEntriesAreIgnored() {
        val l = listOf(
            e(1, Operation.TRASH, "a", OpResult.CANCELLED),
            e(2, Operation.TRASH, "b", OpResult.ERROR),
            e(3, Operation.TRASH, "c")
        )
        assertEquals(listOf("c"), LogState.restorableTrashed(l).map { it.uri })
    }

    @Test fun failedRestoreKeepsItemRestorable() {
        val l = listOf(e(1, Operation.TRASH, "a"), e(2, Operation.RESTORE, "a", OpResult.ERROR))
        assertEquals(listOf("a"), LogState.restorableTrashed(l).map { it.uri })
    }

    @Test fun trashAgainAfterRestoreIsRestorable() {
        val l = listOf(e(1, Operation.TRASH, "a"), e(2, Operation.RESTORE, "a"), e(3, Operation.TRASH, "a"))
        assertEquals(1, LogState.restorableTrashed(l).size)
    }

    @Test fun unsortedInputIsHandled() {
        val l = listOf(e(2, Operation.RESTORE, "a"), e(1, Operation.TRASH, "a"))
        assertTrue(LogState.restorableTrashed(l).isEmpty())
    }

    @Test fun movedKeepsOriginalPath() {
        val l = listOf(
            e(1, Operation.MOVE_ALBUM, "a", path = "DCIM/Camera/"),
            e(2, Operation.MOVE_ALBUM, "b", path = "Pictures/Foo/"),
            e(3, Operation.MOVE_BACK, "a", path = PathLogic.ALBUM_PATH)
        )
        val r = LogState.restorableMoved(l)
        assertEquals(listOf("b"), r.map { it.uri })
        assertEquals("Pictures/Foo/", r[0].relativePath)
    }

    @Test fun trashAndMoveAreIndependent() {
        val l = listOf(e(1, Operation.TRASH, "a"), e(2, Operation.MOVE_ALBUM, "a"))
        assertEquals(1, LogState.restorableTrashed(l).size)
        assertEquals(1, LogState.restorableMoved(l).size)
    }
}
