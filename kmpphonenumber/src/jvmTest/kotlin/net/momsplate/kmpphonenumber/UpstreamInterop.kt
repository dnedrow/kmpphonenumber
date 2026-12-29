package net.momsplate.kmpphonenumber

import com.google.i18n.phonenumbers.Phonenumber

/** Google's Java implementation, pinned to the release the bundled metadata was generated from. */
internal typealias GoogleUtil = com.google.i18n.phonenumbers.PhoneNumberUtil

internal typealias GoogleNumber = Phonenumber.PhoneNumber

internal fun PhoneNumber.toGoogle(): GoogleNumber {
    val number = GoogleNumber().setCountryCode(countryCode).setNationalNumber(nationalNumber)
    extension?.let(number::setExtension)
    if (italianLeadingZero) number.setItalianLeadingZero(true)
    if (numberOfLeadingZeros != 1) number.setNumberOfLeadingZeros(numberOfLeadingZeros)
    rawInput?.let(number::setRawInput)
    countryCodeSource?.let { number.setCountryCodeSource(Phonenumber.PhoneNumber.CountryCodeSource.valueOf(it.name)) }
    preferredDomesticCarrierCode?.let(number::setPreferredDomesticCarrierCode)
    return number
}

internal fun GoogleNumber.toKotlin(): PhoneNumber = PhoneNumber(
    countryCode = countryCode,
    nationalNumber = nationalNumber,
    extension = if (hasExtension() && extension.isNotEmpty()) extension else null,
    italianLeadingZero = isItalianLeadingZero,
    numberOfLeadingZeros = numberOfLeadingZeros,
    rawInput = if (hasRawInput()) rawInput else null,
    countryCodeSource = if (hasCountryCodeSource()) CountryCodeSource.valueOf(countryCodeSource.name) else null,
    preferredDomesticCarrierCode =
        if (hasPreferredDomesticCarrierCode() && preferredDomesticCarrierCode.isNotEmpty()) preferredDomesticCarrierCode else null,
)

/** Collects mismatches so that one run reports every difference, not just the first. */
internal class Differences {
    private val messages = mutableListOf<String>()
    private var failures = 0
    var comparisons = 0
        private set

    fun check(what: () -> String, expected: Any?, actual: Any?) {
        comparisons++
        if (expected == actual) return
        failures++
        if (messages.size < 40) messages += "${what()}: upstream <$expected> but was <$actual>"
    }

    fun assertNone() {
        if (failures > 0) {
            throw AssertionError("$failures of $comparisons comparisons differ from upstream:\n" + messages.joinToString("\n"))
        }
        check(comparisons > 0) { "No comparisons were made" }
    }
}
