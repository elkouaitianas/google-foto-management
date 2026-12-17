package it.anas.fotopulizia.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SizeFormatTest {
    @Test fun small() {
        assertEquals("0 B", SizeFormat.format(0))
        assertEquals("0 B", SizeFormat.format(-5))
        assertEquals("1 B", SizeFormat.format(1))
        assertEquals("1023 B", SizeFormat.format(1023))
    }

    @Test fun units() {
        assertEquals("1,0 KB", SizeFormat.format(1024))
        assertEquals("1,5 KB", SizeFormat.format(1536))
        assertEquals("1,0 MB", SizeFormat.format(1024L * 1024))
        assertEquals("12,3 MB", SizeFormat.format((12.3 * 1024 * 1024).toLong()))
        assertEquals("1,0 GB", SizeFormat.format(1024L * 1024 * 1024))
        assertEquals("2,5 GB", SizeFormat.format((2.5 * 1024 * 1024 * 1024).toLong()))
    }

    @Test fun roundingNeverShows1024() {
        assertEquals("1,0 MB", SizeFormat.format(1024L * 1024 - 1))
        assertEquals("1,0 KB", SizeFormat.format(1024L + 10))
    }

    @Test fun hugeValuesDoNotOverflow() {
        assertTrue(SizeFormat.format(Long.MAX_VALUE).endsWith(" GB"))
    }
}
