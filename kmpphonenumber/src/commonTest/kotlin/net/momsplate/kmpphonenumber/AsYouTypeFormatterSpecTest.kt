package net.momsplate.kmpphonenumber

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * One test per scenario of the as-you-type formatting specification, run against the bundled
 * metadata through [PhoneNumberUtil.default].
 */
class AsYouTypeFormatterSpecTest {
    private val util = PhoneNumberUtil.default

    private fun AsYouTypeFormatter.inputAll(text: String): List<String> = text.map { inputDigit(it) }

    @Test
    fun unitedStatesNumber() {
        val outputs = util.getAsYouTypeFormatter("US").inputAll("650253")
        assertEquals(listOf("6", "65", "650", "650-2", "650-25", "650-253"), outputs)
    }

    @Test
    fun internationalNumber() {
        for (region in listOf("US", "CH", "JP", "ZZ")) {
            assertEquals(
                listOf(
                    "+", "+4", "+41 ", "+41 4", "+41 44", "+41 44 6", "+41 44 66", "+41 44 668", "+41 44 668 1",
                    "+41 44 668 18", "+41 44 668 18 0", "+41 44 668 18 00",
                ),
                util.getAsYouTypeFormatter(region).inputAll("+41446681800"),
                region,
            )
            assertEquals("+1 650-253-0000", util.getAsYouTypeFormatter(region).inputAll("+16502530000").last(), region)
        }
    }

    @Test
    fun tooManyDigits() {
        val formatter = util.getAsYouTypeFormatter("US")
        assertEquals("(650) 253-0000", formatter.inputAll("6502530000").last())
        assertEquals(listOf("65025300001", "650253000012", "6502530000123"), formatter.inputAll("123"))

        val swissFormatter = util.getAsYouTypeFormatter("CH")
        assertEquals("044 668 18 00", swissFormatter.inputAll("0446681800").last())
        assertEquals(listOf("04466818001", "044668180012"), swissFormatter.inputAll("12"))
    }

    @Test
    fun unexpectedCharacter() {
        assertEquals(
            listOf("6", "65", "650", "650-2", "6502a", "6502a5", "6502a53", "6502a530", "6502a5300"),
            util.getAsYouTypeFormatter("US").inputAll("6502a5300"),
        )
        assertEquals(
            listOf("650-253", "650253-", "650253-0", "650253-00"),
            util.getAsYouTypeFormatter("US").inputAll("650253-00").drop(5),
        )
    }

    @Test
    fun caretAfterTheThirdDigit() {
        val formatter = util.getAsYouTypeFormatter("US")
        formatter.inputDigit('6')
        formatter.inputDigit('5')
        formatter.inputDigitAndRememberPosition('0')
        assertEquals(3, formatter.rememberedPosition)
        assertEquals("650-253", formatter.inputAll("253").last())
        assertEquals(3, formatter.rememberedPosition)
        // The position follows the digit when formatting is later inserted in front of it.
        assertEquals("(650) 253-00", formatter.inputAll("00").last())
        assertEquals(4, formatter.rememberedPosition)
    }

    @Test
    fun clearAndStartAgain() {
        val formatter = util.getAsYouTypeFormatter("US")
        assertEquals("+41 44 6", formatter.inputAll("+41446").last())
        formatter.clear()
        assertEquals("6", formatter.inputDigit('6'))
        assertEquals("650-253", formatter.inputAll("50253").last())
        assertEquals(0, formatter.rememberedPosition)
    }
}
