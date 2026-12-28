# Mapping from libphonenumber's Java API

Every public operation of libphonenumber's Java library has one counterpart here. Names are kept
wherever possible; the differences follow a few rules:

- **No singletons to fetch.** Each entry point has a shared `default` instance.
- **Immutable numbers.** `PhoneNumber` is a data class. Operations that modify a number in Java
  return a new one here.
- **`null` instead of sentinel values.** Where Java returns `"ZZ"`, `0`, or `""` for "unknown",
  Kotlin returns `null`. Descriptions and carrier names are the exception: they stay empty strings,
  because "no description" is an ordinary answer rather than a failure.
- **Properties for plain getters.**
- **American spelling** (`Dialed`, `Dialable`).
- **`LanguageTag` instead of `java.util.Locale`**, which does not exist outside the JVM.

## `PhoneNumberUtil`

| Java | Kotlin | Notes |
| --- | --- | --- |
| `PhoneNumberUtil.getInstance()` | `PhoneNumberUtil.default` | |
| `createInstance(...)` | none | Metadata is bundled at build time; there is no pluggable loader |
| `parse(text, region)` | `parse(text, defaultRegion = null)` | Throws `NumberParseException` |
| `parseAndKeepRawInput(text, region)` | `parse(text, defaultRegion, keepRawInput = true)` | |
| `parse(text, region, numberProto)`, `parseAndKeepRawInput(text, region, numberProto)` | `parse(...)` | Returns the number instead of filling one in |
| none | `tryParse(text, defaultRegion = null, keepRawInput = false)` | Returns a `ParseResult` instead of throwing |
| `format(number, format)` | `format(number, format)` | |
| `format(number, format, StringBuilder)` | `format(number, format, formattedNumber)` | |
| `formatByPattern` | `formatByPattern` | Takes a list of the `NumberFormat` data class |
| `formatNationalNumberWithCarrierCode` | `formatNationalNumberWithCarrierCode` | |
| `formatNationalNumberWithPreferredCarrierCode` | `formatNationalNumberWithPreferredCarrierCode` | |
| `formatNumberForMobileDialing` | `formatNumberForMobileDialing` | |
| `formatOutOfCountryCallingNumber` | `formatOutOfCountryCallingNumber` | |
| `formatInOriginalFormat` | `formatInOriginalFormat` | |
| `formatOutOfCountryKeepingAlphaChars` | `formatOutOfCountryKeepingAlphaChars` | |
| `isPossibleNumber(number)`, `isPossibleNumber(text, region)` | `isPossibleNumber` | |
| `isPossibleNumberForType` | `isPossibleNumberForType` | |
| `isPossibleNumberWithReason` | `isPossibleNumberWithReason` | Returns `ValidationResult` |
| `isPossibleNumberForTypeWithReason` | `isPossibleNumberForTypeWithReason` | |
| `isValidNumber` | `isValidNumber` | |
| `isValidNumberForRegion` | `isValidNumberForRegion` | |
| `getNumberType` | `getNumberType` | |
| `getRegionCodeForNumber` | `getRegionCodeForNumber` | `String?` |
| `getRegionCodeForCountryCode` | `getRegionCodeForCountryCode` | `String?`; `null` instead of `"ZZ"` |
| `getRegionCodesForCountryCode` | `getRegionCodesForCountryCode` | |
| `getCountryCodeForRegion` | `getCountryCodeForRegion` | `Int?`; `null` instead of `0` |
| `getSupportedRegions()` | `supportedRegions` | Property |
| `getSupportedGlobalNetworkCallingCodes()` | `supportedGlobalNetworkCallingCodes` | Property |
| `getSupportedCallingCodes()` | `supportedCallingCodes` | Property |
| `getSupportedTypesForRegion` | `getSupportedTypesForRegion` | |
| `getSupportedTypesForNonGeoEntity` | `getSupportedTypesForNonGeoEntity` | |
| `getExampleNumber` | `getExampleNumber` | `PhoneNumber?` |
| `getExampleNumberForType(region, type)`, `getExampleNumberForType(type)` | `getExampleNumberForType` | `PhoneNumber?` |
| `getExampleNumberForNonGeoEntity` | `getExampleNumberForNonGeoEntity` | `PhoneNumber?` |
| `getInvalidExampleNumber` | `getInvalidExampleNumber` | `PhoneNumber?` |
| `getNationalSignificantNumber` | `getNationalSignificantNumber` | |
| `getLengthOfGeographicalAreaCode` | `getLengthOfGeographicalAreaCode` | |
| `getLengthOfNationalDestinationCode` | `getLengthOfNationalDestinationCode` | |
| `isNumberGeographical(number)`, `isNumberGeographical(type, code)` | `isNumberGeographical` | |
| `getNddPrefixForRegion` | `getNddPrefixForRegion` | `String?` |
| `getCountryMobileToken` (static) | `PhoneNumberUtil.getCountryMobileToken` | `String?`; `null` instead of `""` |
| `isNANPACountry` | `isNANPACountry` | |
| `isMobileNumberPortableRegion` | `isMobileNumberPortableRegion` | |
| `canBeInternationallyDialled` | `canBeInternationallyDialed` | |
| `isAlphaNumber` | `isAlphaNumber` | |
| `convertAlphaCharactersInNumber` (static) | `PhoneNumberUtil.convertAlphaCharactersInNumber` | |
| `normalizeDigitsOnly` (static) | `PhoneNumberUtil.normalizeDigitsOnly` | |
| `normalizeDiallableCharsOnly` (static) | `PhoneNumberUtil.normalizeDialableCharsOnly` | |
| `truncateTooLongNumber(number)` | `truncateTooLongNumber(number)` | Returns the truncated number, or `null` where Java returns `false` |
| `isNumberMatch` (three overloads) | `isNumberMatch` | |
| `getAsYouTypeFormatter` | `getAsYouTypeFormatter` | |
| `findNumbers(text, region)`, `findNumbers(text, region, leniency, maxTries)` | `findNumbers(text, defaultRegion, leniency = VALID, maxTries = Long.MAX_VALUE)` | Returns a lazy `Sequence` |
| none | `PhoneNumberUtil.metadataVersion` | The libphonenumber release the bundled metadata came from |

## Supporting types

| Java | Kotlin | Notes |
| --- | --- | --- |
| `Phonenumber.PhoneNumber` | `PhoneNumber` | Immutable data class. Unset optional fields are `null` |
| `PhoneNumber.CountryCodeSource` | `CountryCodeSource` | No `UNSPECIFIED`; an unset source is `null` |
| `PhoneNumberUtil.PhoneNumberFormat` | `PhoneNumberFormat` | |
| `PhoneNumberUtil.PhoneNumberType` | `PhoneNumberType` | |
| `PhoneNumberUtil.MatchType` | `MatchType` | |
| `PhoneNumberUtil.ValidationResult` | `ValidationResult` | |
| `PhoneNumberUtil.Leniency` | `Leniency` | |
| `Phonemetadata.NumberFormat` | `NumberFormat` | Data class, for `formatByPattern` |
| `NumberParseException` | `NumberParseException` | `errorType` property |
| `PhoneNumberMatch` | `PhoneNumberMatch` | Data class; `start`, `end`, `rawString`, `number` are properties |

## `AsYouTypeFormatter`

| Java | Kotlin |
| --- | --- |
| `inputDigit` | `inputDigit` |
| `inputDigitAndRememberPosition` | `inputDigitAndRememberPosition` |
| `getRememberedPosition()` | `rememberedPosition` |
| `clear` | `clear` |

## `ShortNumberInfo`

| Java | Kotlin | Notes |
| --- | --- | --- |
| `ShortNumberInfo.getInstance()` | `ShortNumberInfo.default` | |
| `ShortNumberInfo.ShortNumberCost` | `ShortNumberCost` | Top-level enum |
| `isPossibleShortNumber`, `isPossibleShortNumberForRegion` | same | |
| `isValidShortNumber`, `isValidShortNumberForRegion` | same | |
| `getExpectedCost`, `getExpectedCostForRegion` | same | |
| `connectsToEmergencyNumber`, `isEmergencyNumber` | same | |
| `isCarrierSpecific`, `isCarrierSpecificForRegion` | same | |
| `isSmsServiceForRegion` | same | |
| none (package-private in Java) | `getExampleShortNumber`, `getExampleShortNumberForCost`, `supportedRegions` | `String?` for the examples |

## `PhoneNumberOfflineGeocoder` (module `kmpphonenumber-geocoder`)

| Java | Kotlin | Notes |
| --- | --- | --- |
| `PhoneNumberOfflineGeocoder.getInstance()` | `PhoneNumberOfflineGeocoder.default` | |
| `getDescriptionForNumber(number, locale)` | `getDescriptionForNumber(number, language)` | `LanguageTag` |
| `getDescriptionForNumber(number, locale, userRegion)` | `getDescriptionForNumber(number, language, userRegion)` | |
| `getDescriptionForValidNumber(number, locale)` | `getDescriptionForValidNumber(number, language)` | |
| `getDescriptionForValidNumber(number, locale, userRegion)` | `getDescriptionForValidNumber(number, language, userRegion)` | |
| none | `PhoneNumberOfflineGeocoder.cldrVersion` | The CLDR release the country names came from |

Place names are the same as upstream's. Country names differ in origin: Java asks the running
JVM's locale data, so they vary with the JVM; this library bundles them from a pinned CLDR release,
so they are the same on every platform. They are available in the languages upstream has place
data for, and in English otherwise.

## `PhoneNumberToCarrierMapper` (module `kmpphonenumber-carrier`)

| Java | Kotlin |
| --- | --- |
| `PhoneNumberToCarrierMapper.getInstance()` | `PhoneNumberToCarrierMapper.default` |
| `getNameForNumber(number, locale)` | `getNameForNumber(number, language)` |
| `getNameForValidNumber(number, locale)` | `getNameForValidNumber(number, language)` |
| `getSafeDisplayName(number, locale)` | `getSafeDisplayName(number, language)` |

## `PhoneNumberToTimeZonesMapper` (module `kmpphonenumber-timezones`)

| Java | Kotlin | Notes |
| --- | --- | --- |
| `PhoneNumberToTimeZonesMapper.getInstance()` | `PhoneNumberToTimeZonesMapper.default` | |
| `getTimeZonesForNumber` | `getTimeZonesForNumber` | Returns `TimeZones` |
| `getTimeZonesForGeographicalNumber` | `getTimeZonesForGeographicalNumber` | Returns `TimeZones` |
| `getUnknownTimeZone()` and the `"Etc/Unknown"` list | `TimeZones.Unknown` | A distinct result instead of a placeholder identifier |

## Known differences in behavior

- **Characters outside the Basic Multilingual Plane.** Digits there are not recognized as digits,
  and a few such characters at the very end of a number string may be kept or dropped differently
  from Java.
- **`getExampleNumberForType(type)`** tries regions in a fixed order, where Java's order depends on
  hash iteration, so it may return a different, equally valid, example.
- **Hebrew and Indonesian.** Both the current language codes (`he`, `id`) and the older ones (`iw`,
  `in`) select the data, where Java's result depends on the JVM version.
