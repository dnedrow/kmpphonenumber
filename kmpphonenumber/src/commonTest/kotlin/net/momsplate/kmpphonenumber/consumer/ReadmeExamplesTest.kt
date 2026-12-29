package net.momsplate.kmpphonenumber.consumer

import net.momsplate.kmpphonenumber.MatchType
import net.momsplate.kmpphonenumber.ParseResult
import net.momsplate.kmpphonenumber.PhoneNumber
import net.momsplate.kmpphonenumber.PhoneNumberFormat
import net.momsplate.kmpphonenumber.PhoneNumberType
import net.momsplate.kmpphonenumber.PhoneNumberUtil
import net.momsplate.kmpphonenumber.ShortNumberCost
import net.momsplate.kmpphonenumber.ShortNumberInfo
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The examples in README.md, kept compiling and true. Update both together. */
class ReadmeExamplesTest {
    private val phoneUtil = PhoneNumberUtil.default
    private val number = phoneUtil.parse("044 668 18 00", "CH")

    @Test
    fun parsingAndValidating() {
        assertEquals(PhoneNumber(countryCode = 41, nationalNumber = 446681800), number)
        assertTrue(phoneUtil.isValidNumber(number))
        assertEquals(PhoneNumberType.FIXED_LINE, phoneUtil.getNumberType(number))
        assertEquals("CH", phoneUtil.getRegionCodeForNumber(number))
    }

    @Test
    fun tryParse() {
        val outcomes = listOf("(650) 253-0000", "hello").map { userInput ->
            when (val result = phoneUtil.tryParse(userInput, "US")) {
                is ParseResult.Success -> result.number.nationalNumber.toString()
                is ParseResult.Failure -> result.errorType.name
            }
        }
        assertEquals(listOf("6502530000", "NOT_A_NUMBER"), outcomes)
    }

    @Test
    fun formatting() {
        assertEquals("+41446681800", phoneUtil.format(number, PhoneNumberFormat.E164))
        assertEquals("+41 44 668 18 00", phoneUtil.format(number, PhoneNumberFormat.INTERNATIONAL))
        assertEquals("044 668 18 00", phoneUtil.format(number, PhoneNumberFormat.NATIONAL))
        assertEquals("tel:+41-44-668-18-00", phoneUtil.format(number, PhoneNumberFormat.RFC3966))
        assertEquals("011 41 44 668 18 00", phoneUtil.formatOutOfCountryCallingNumber(number, "US"))
    }

    @Test
    fun formattingAsTheUserTypes() {
        val formatter = phoneUtil.getAsYouTypeFormatter("US")
        assertEquals("6", formatter.inputDigit('6'))
        assertEquals("65", formatter.inputDigit('5'))
        assertEquals("650", formatter.inputDigit('0'))
        assertEquals("650-2", formatter.inputDigit('2'))
        assertEquals("650-25", formatter.inputDigit('5'))
        assertEquals("650-253", formatter.inputDigit('3'))
        formatter.clear()
        assertEquals("6", formatter.inputDigit('6'))
    }

    @Test
    fun comparingNumbers() {
        assertEquals(MatchType.EXACT_MATCH, phoneUtil.isNumberMatch("+64 3 331 6005", "+64 03 331 6005"))
        assertEquals(MatchType.NSN_MATCH, phoneUtil.isNumberMatch("+64 3 331-6005", "03 331 6005"))
        assertEquals(MatchType.SHORT_NSN_MATCH, phoneUtil.isNumberMatch("+64 3 331-6005", "331 6005"))
    }

    @Test
    fun findingNumbersInText() {
        val lines = phoneUtil.findNumbers("Call me at 650-253-0000 tomorrow", "US")
            .map { match -> "${match.rawString} at ${match.start}..${match.end}" }.toList()
        assertEquals(listOf("650-253-0000 at 11..23"), lines)
    }

    @Test
    fun shortNumbers() {
        val shortInfo = ShortNumberInfo.default
        assertTrue(shortInfo.isEmergencyNumber("911", "US"))
        assertTrue(shortInfo.connectsToEmergencyNumber("9111", "US"))
        assertEquals(ShortNumberCost.TOLL_FREE, shortInfo.getExpectedCostForRegion(phoneUtil.parse("110", "FR"), "FR"))
    }
}
