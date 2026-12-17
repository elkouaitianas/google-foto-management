package it.anas.fotopulizia.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SelectionLogicTest {
    @Test fun startsEmptyAndAddsUpToSix() {
        var sel = emptyList<String>()
        for (i in 1..6) {
            val r = SelectionLogic.toggle(sel, "k$i")
            assertFalse(r.rejected)
            sel = r.selection
        }
        assertEquals(6, sel.size)
    }

    @Test fun seventhIsRejectedAndSelectionUnchanged() {
        val sel = (1..6).map { "k$it" }
        val r = SelectionLogic.toggle(sel, "k7")
        assertTrue(r.rejected)
        assertEquals(sel, r.selection)
    }

    @Test fun toggleOffWorksAtLimitAndFreesSlot() {
        val sel = (1..6).map { "k$it" }
        val off = SelectionLogic.toggle(sel, "k3")
        assertFalse(off.rejected)
        assertEquals(5, off.selection.size)
        assertFalse("k3" in off.selection)
        assertFalse(SelectionLogic.toggle(off.selection, "k7").rejected)
    }

    @Test fun canOperateBounds() {
        assertFalse(SelectionLogic.canOperate(0))
        assertTrue(SelectionLogic.canOperate(1))
        assertTrue(SelectionLogic.canOperate(6))
        assertFalse(SelectionLogic.canOperate(7))
        assertFalse(SelectionLogic.canOperate(-1))
    }

    @Test fun sanitizeDropsMissingDuplicatesAndExcess() {
        val avail = (1..10).map { "k$it" }.toSet()
        val saved = listOf("k1", "k1", "zz", "k2", "k3", "k4", "k5", "k6", "k7")
        assertEquals(listOf("k1", "k2", "k3", "k4", "k5", "k6"), SelectionLogic.sanitize(saved, avail))
        assertEquals(emptyList<String>(), SelectionLogic.sanitize(saved, emptySet()))
    }

    @Test fun limitBatch() {
        assertEquals(6, SelectionLogic.limitBatch((1..20).toList()).size)
        assertEquals(listOf(1, 2), SelectionLogic.limitBatch(listOf(1, 2)))
    }
}
