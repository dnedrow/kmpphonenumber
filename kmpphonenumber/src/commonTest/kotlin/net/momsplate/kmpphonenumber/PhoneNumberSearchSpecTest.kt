package net.momsplate.kmpphonenumber

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * One test per scenario of the phone number search specification, run against the bundled
 * metadata through [PhoneNumberUtil.default].
 */
class PhoneNumberSearchSpecTest {
    private val util = PhoneNumberUtil.default

    // Find numbers in text

    @Test
    fun numberWithinASentence() {
        val text = "Call me at 650-253-0000 tomorrow"
        val matches = util.findNumbers(text, "US").toList()
        assertEquals(1, matches.size)
        val match = matches[0]
        assertEquals("650-253-0000", match.rawString)
        assertEquals(11, match.start)
        assertEquals(23, match.end)
        assertEquals("650-253-0000", text.substring(match.start, match.end))
        assertEquals(PhoneNumber(1, 6502530000L), match.number)
    }

    @Test
    fun severalNumbers() {
        val text = "Call 650-253-0000 during the day, or +41 44 668 18 00 after six."
        val matches = util.findNumbers(text, "US").toList()
        assertEquals(listOf("650-253-0000", "+41 44 668 18 00"), matches.map { it.rawString })
        assertEquals(listOf(PhoneNumber(1, 6502530000L), PhoneNumber(41, 446681800L)), matches.map { it.number })
        assertEquals(listOf(5, 37), matches.map { it.start })
        assertTrue(matches[0].end <= matches[1].start)
    }

    @Test
    fun noNumbers() {
        assertEquals(emptyList(), util.findNumbers("There is nothing to call here, see you at five.", "US").toList())
        assertEquals(emptyList(), util.findNumbers("", "US").toList())
    }

    // Apply a caller-chosen leniency

    // 650-153-0000 has the length of a US number, but no US exchange starts with 1.
    private val unassignedNumberText = "Call 650-153-0000 tomorrow"

    @Test
    fun possibleLeniencyAcceptsUnassignedNumbers() {
        val matches = util.findNumbers(unassignedNumberText, "US", Leniency.POSSIBLE).toList()
        assertEquals(listOf("650-153-0000"), matches.map { it.rawString })
        assertEquals(PhoneNumber(1, 6501530000L), matches[0].number)
    }

    @Test
    fun validLeniencyRejectsUnassignedNumbers() {
        assertEquals(emptyList(), util.findNumbers(unassignedNumberText, "US", Leniency.VALID).toList())
        // Valid is the default.
        assertEquals(emptyList(), util.findNumbers(unassignedNumberText, "US").toList())
    }

    @Test
    fun exactGroupingRejectsUnconventionalGrouping() {
        val text = "Call 65 02 53 00 00 tomorrow"
        assertEquals(listOf("65 02 53 00 00"), util.findNumbers(text, "US", Leniency.VALID).map { it.rawString }.toList())
        assertEquals(emptyList(), util.findNumbers(text, "US", Leniency.EXACT_GROUPING).toList())
        assertEquals(
            listOf("650 253 0000"),
            util.findNumbers("Call 650 253 0000 tomorrow", "US", Leniency.EXACT_GROUPING).map { it.rawString }.toList(),
        )
    }

    // Reject look-alike text

    @Test
    fun timestamp() {
        assertEquals(emptyList(), util.findNumbers("The meeting is on 2012-01-02 08:00", "US").toList())
    }

    @Test
    fun numberGluedToLetters() {
        assertEquals(emptyList(), util.findNumbers("Ref abc6502530000", "US", Leniency.VALID).toList())
        assertEquals(emptyList(), util.findNumbers("Ref 6502530000def", "US", Leniency.VALID).toList())
        assertEquals(listOf("6502530000"), util.findNumbers("Ref 6502530000", "US", Leniency.VALID).map { it.rawString }.toList())
    }

    // Bound the search effort

    @Test
    fun limitReached() {
        val invalid = "My address 949-8945-0. "
        val valid = "My info: 650-253-0000. "

        // The limit is used up by the invalid candidates before any number is reached.
        val invalidFirst = invalid.repeat(10) + valid.repeat(5)
        assertEquals(emptyList(), util.findNumbers(invalidFirst, "US", Leniency.VALID, 10).toList())
        assertEquals(5, util.findNumbers(invalidFirst, "US", Leniency.VALID, 11).count())

        // Matches found before the limit is reached are reported; valid numbers do not count.
        val validFirst = valid.repeat(3) + invalid.repeat(10) + valid.repeat(5)
        assertEquals(3, util.findNumbers(validFirst, "US", Leniency.VALID, 10).count())
        assertEquals(8, util.findNumbers(validFirst, "US").count())
    }

    @Test
    fun earlyTermination() {
        val first = "Call 650-253-0000"
        val text = StringBuilder(first)
        repeat(50) { text.append(" or 650-253-00").append(10 + it) }

        // Nothing is scanned until the sequence is iterated.
        val matches = util.findNumbers(text, "US")
        val iterator = matches.iterator()
        assertEquals("650-253-0000", iterator.next().rawString)

        // The rest of the text has not been scanned yet, so changing it now changes what is found.
        text.setLength(first.length)
        text.append(", not 2012-01-02 08:00")
        assertFalse(iterator.hasNext())

        // Each iteration starts a new scan.
        text.append(", but +41 44 668 18 00")
        assertEquals(listOf("650-253-0000", "+41 44 668 18 00"), matches.map { it.rawString }.toList())
        assertEquals(listOf("650-253-0000"), matches.take(1).map { it.rawString }.toList())
    }
}
