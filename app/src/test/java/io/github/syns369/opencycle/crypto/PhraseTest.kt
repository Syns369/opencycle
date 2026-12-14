// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.crypto

import java.io.File
import java.security.SecureRandom
import org.junit.Test
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue

class PhraseTest {
    private fun list(lang: String) =
        File("src/main/assets/words_$lang.txt").readLines().filter { it.isNotEmpty() }

    @Test
    fun generateGivesSixWordsFromList() {
        val words = list("en")
        repeat(20) {
            val p = Phrase.generate(words)
            assertEquals(6, p.size)
            assertTrue(words.containsAll(p))
        }
    }

    @Test
    fun generateUsesUniformIndexFromRandom() {
        val words = listOf("a", "b", "c")
        val rnd = object : SecureRandom() {
            var n = 0
            override fun nextInt(bound: Int): Int { assertEquals(3, bound); return n++ % bound }
        }
        assertEquals(listOf("a", "b", "c", "a", "b", "c"), Phrase.generate(words, rnd))
    }

    @Test
    fun wordListsHave7776UniqueNormalizedWords() {
        for (lang in listOf("en", "fr")) {
            val w = list(lang)
            assertEquals(lang, 7776, w.size)
            assertEquals(lang, 7776, w.toSet().size)
            for (x in w) {
                assertEquals("$lang: $x", x, Phrase.normalize(x))
                assertTrue("$lang: $x", Regex("^[a-z]+$").matches(x))
                assertFalse("$lang: $x", x.contains(' ') || x.contains('-'))
            }
        }
    }

    @Test
    fun normalizeIgnoresCaseAccentsSpaces() {
        assertEquals(
            "girafe lanterne moulin cerise brume tilleul",
            Phrase.normalize("  Girafe  LANTERNE,moulin cerise brûme tilleul "),
        )
    }

    @Test
    fun normalizeFoldsLigatures() {
        assertEquals("coeur soeur ae strasse", Phrase.normalize("Cœur SŒUR æ Straße"))
    }

    @Test
    fun normalizeSplitsOnUnicodeDashes() {
        assertEquals("a b c d", Phrase.normalize("a\u2010b\u2011c\u2013d"))
        assertEquals("a b", Phrase.normalize("a\u2212b"))
    }

    @Test
    fun normalizeSplitsOnHyphensAndCommas() {
        assertEquals("a b c", Phrase.normalize("A-B,\tC\n"))
    }

    @Test
    fun deriveKeyIsDeterministic() {
        val salt = ByteArray(16) { 7 }
        val a = Phrase.deriveKey("one two", salt, 1000)
        assertEquals(32, a.size)
        assertArrayEquals(a, Phrase.deriveKey("one two", salt, 1000))
        assertFalse(a.contentEquals(Phrase.deriveKey("one twp", salt, 1000)))
        assertFalse(a.contentEquals(Phrase.deriveKey("one two", ByteArray(16), 1000)))
    }

    @Test
    fun messyPhraseGivesSameKeyAsClean() {
        val salt = ByteArray(16) { 3 }
        val clean = Phrase.deriveKey(Phrase.normalize("girafe lanterne moulin"), salt, 1000)
        val messy = Phrase.deriveKey(Phrase.normalize(" GIRAFE,  Lanterne-moulin "), salt, 1000)
        assertArrayEquals(clean, messy)
    }
}
