package it.anas.fotopulizia.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LogCodecTest {
    private fun entry(name: String, note: String = "", path: String = "DCIM/Camera/") = LogEntry(
        1_700_000_000_123L, Operation.TRASH, name,
        "content://media/external/images/media/42", 1234567L, path, OpResult.CONFIRMED, note
    )

    @Test fun roundTripSimple() {
        val e = entry("IMG_0001.jpg")
        assertEquals(e, LogCodec.parse(LogCodec.serialize(e)))
    }

    @Test fun roundTripTabsNewlinesBackslashUnicode() {
        val name = "a\tb\nc\r\nd\\e\\\\t f \u00e8\u00f1 \u65e5\u672c \uD83D\uDCF7.jpg"
        val e = entry(name, note = "riga1\nriga2\tx\\n", path = "Pictures/Cartella\ttab/")
        val line = LogCodec.serialize(e)
        assertTrue("una sola riga", !line.contains('\n') && !line.contains('\r'))
        assertEquals(7, line.count { it == '\t' })
        assertEquals(e, LogCodec.parse(line))
    }

    @Test fun emptyFieldsRoundTrip() {
        val e = entry("", note = "", path = "")
        assertEquals(e, LogCodec.parse(LogCodec.serialize(e)))
    }

    @Test fun malformedLinesAreRejected() {
        assertNull(LogCodec.parse(""))
        assertNull(LogCodec.parse("abc"))
        assertNull(LogCodec.parse("x\tTRASH\tn\tu\t1\tp\tCONFIRMED\tn"))
        val good = LogCodec.serialize(entry("n"))
        assertNull(LogCodec.parse(good.replace("TRASH", "BOH")))
        assertNull(LogCodec.parse(good.replace("CONFIRMED", "BOH")))
        assertNull(LogCodec.parse(good + "\textra"))
        assertNull(LogCodec.parse(good.replace("n\tcontent", "bad\\q\tcontent")))
        assertNull(LogCodec.parse(good.replace("1234567", "grande")))
    }

    @Test fun parseAllSkipsBadLines() {
        val a = entry("a")
        val b = entry("b")
        val lines = listOf(LogCodec.serialize(a), "rotto", "", LogCodec.serialize(b))
        assertEquals(listOf(a, b), LogCodec.parseAll(lines))
    }

    @Test fun escapeUnescape() {
        assertEquals("a\\tb\\nc\\\\", Escaper.escape("a\tb\nc\\"))
        assertEquals("a\tb\nc\\", Escaper.unescape("a\\tb\\nc\\\\"))
        assertNull(Escaper.unescape("fine\\"))
    }

    @Test fun humanLineIsSingleLine() {
        val l = LogFormat.humanLine(entry("x\ny"))
        assertTrue(!l.contains('\n'))
        assertTrue(l.contains("2023-11-14T22:13:20.123Z"))
    }
}
