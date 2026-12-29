# kmpphonenumber

A Kotlin Multiplatform phone number library: a pure Kotlin port of Google's
[libphonenumber](https://github.com/google/libphonenumber) for parsing, validating, and formatting
international phone numbers.

It runs on JVM, Android, iOS, Linux, JavaScript, and browser WebAssembly, and needs nothing at run
time beyond the Kotlin standard library.

## Modules

| Artifact | Contents |
| --- | --- |
| `net.momsplate.kmpphonenumber:kmpphonenumber` | Parsing, validation, formatting, as-you-type formatting, number matching, finding numbers in text, short numbers |
| `net.momsplate.kmpphonenumber:kmpphonenumber-geocoder` | Where a number is from, in 34 languages |
| `net.momsplate.kmpphonenumber:kmpphonenumber-carrier` | The carrier a number was originally assigned to |
| `net.momsplate.kmpphonenumber:kmpphonenumber-timezones` | The time zones a number may belong to |

The three data modules are optional and each depends on the core module. Add only the ones you
use: the geocoder carries about 2 MB of place names.

```kotlin
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation("net.momsplate.kmpphonenumber:kmpphonenumber:<version>")
        }
    }
}
```

The change from `net.nedron.kmpphonenumber` or `io.github.kmpphonenumber` is breaking:
replace the former prefix with `net.momsplate.kmpphonenumber` in dependency groups and imports,
then recompile your application.
Artifact IDs and package suffixes remain the same; no compatibility aliases are provided.

## Usage

The API follows libphonenumber's, adapted to Kotlin. If you know the Java library, see the
[mapping from its API](docs/upstream-api-mapping.md).

Import the APIs you use, for example:

```kotlin
import net.momsplate.kmpphonenumber.PhoneNumberUtil
import net.momsplate.kmpphonenumber.geocoder.PhoneNumberOfflineGeocoder
import net.momsplate.kmpphonenumber.carrier.PhoneNumberToCarrierMapper
import net.momsplate.kmpphonenumber.timezones.PhoneNumberToTimeZonesMapper
```

### Parsing and validating

```kotlin
val phoneUtil = PhoneNumberUtil.default

// A number in national format needs the region it is expected to be from.
val number = phoneUtil.parse("044 668 18 00", "CH")
// PhoneNumber(countryCode = 41, nationalNumber = 446681800)

phoneUtil.isValidNumber(number)          // true
phoneUtil.getNumberType(number)          // PhoneNumberType.FIXED_LINE
phoneUtil.getRegionCodeForNumber(number) // "CH"
```

`parse` throws `NumberParseException` for text that is not a phone number. For untrusted input,
`tryParse` returns the outcome as a value instead:

```kotlin
when (val result = phoneUtil.tryParse(userInput, "US")) {
    is ParseResult.Success -> save(result.number)
    is ParseResult.Failure -> showError(result.errorType)
}
```

`isPossibleNumber` checks only the length, which is much faster than `isValidNumber`, and
`isPossibleNumberWithReason` says what is wrong (`TOO_SHORT`, `TOO_LONG`, and so on).

### Formatting

```kotlin
phoneUtil.format(number, PhoneNumberFormat.E164)          // "+41446681800"
phoneUtil.format(number, PhoneNumberFormat.INTERNATIONAL) // "+41 44 668 18 00"
phoneUtil.format(number, PhoneNumberFormat.NATIONAL)      // "044 668 18 00"
phoneUtil.format(number, PhoneNumberFormat.RFC3966)       // "tel:+41-44-668-18-00"

// As dialed from another country:
phoneUtil.formatOutOfCountryCallingNumber(number, "US")   // "011 41 44 668 18 00"
```

### Formatting as the user types

```kotlin
val formatter = phoneUtil.getAsYouTypeFormatter("US")
formatter.inputDigit('6') // "6"
formatter.inputDigit('5') // "65"
formatter.inputDigit('0') // "650"
formatter.inputDigit('2') // "650-2"
formatter.inputDigit('5') // "650-25"
formatter.inputDigit('3') // "650-253"
formatter.clear()
```

A formatter holds the digits entered so far, so use each instance from one thread at a time.
Everything else in the library is safe to call from several threads at once.

### Comparing numbers

```kotlin
phoneUtil.isNumberMatch("+64 3 331 6005", "+64 03 331 6005") // MatchType.EXACT_MATCH
phoneUtil.isNumberMatch("+64 3 331-6005", "03 331 6005")     // MatchType.NSN_MATCH
phoneUtil.isNumberMatch("+64 3 331-6005", "331 6005")        // MatchType.SHORT_NSN_MATCH
```

### Finding numbers in text

```kotlin
for (match in phoneUtil.findNumbers("Call me at 650-253-0000 tomorrow", "US")) {
    println("${match.rawString} at ${match.start}..${match.end}") // 650-253-0000 at 11..23
}
```

Matches are found lazily. Pass a `Leniency` to accept more (`POSSIBLE`) or fewer
(`STRICT_GROUPING`, `EXACT_GROUPING`) candidates than the default, `VALID`.

### Short numbers

```kotlin
val shortInfo = ShortNumberInfo.default
shortInfo.isEmergencyNumber("911", "US")          // true
shortInfo.connectsToEmergencyNumber("9111", "US") // true: extra digits are ignored in the US
shortInfo.getExpectedCostForRegion(phoneUtil.parse("110", "FR"), "FR")
```

### Where a number is from

Add `kmpphonenumber-geocoder`.

```kotlin
val geocoder = PhoneNumberOfflineGeocoder.default
geocoder.getDescriptionForNumber(number, LanguageTag.parse("en")) // "Zurich"
geocoder.getDescriptionForNumber(number, LanguageTag.parse("de")) // "Zürich"
geocoder.getDescriptionForNumber(number, LanguageTag.parse("it")) // "Zurigo"
```

The description is the most specific place known, falling back to the country name. Place names
come from libphonenumber. Country names come from the Unicode CLDR release reported by
`PhoneNumberOfflineGeocoder.cldrVersion`, in the languages that have place data and in English
otherwise, so they are the same on every platform.

### Carrier

Add `kmpphonenumber-carrier`.

```kotlin
val carrierMapper = PhoneNumberToCarrierMapper.default
val mobile = PhoneNumber(countryCode = 41, nationalNumber = 798765432)
carrierMapper.getNameForNumber(mobile, LanguageTag.ENGLISH)   // "Swisscom"
carrierMapper.getSafeDisplayName(mobile, LanguageTag.ENGLISH) // ""
```

The data records which carrier a number range was **originally** assigned to. Where numbers can be
moved between carriers, as in Switzerland, the number may now belong to another one.
`getSafeDisplayName` returns a name only for regions without number portability, so prefer it for
anything shown to users.

### Time zones

Add `kmpphonenumber-timezones`.

```kotlin
val timeZoneMapper = PhoneNumberToTimeZonesMapper.default
when (val zones = timeZoneMapper.getTimeZonesForNumber(number)) {
    is TimeZones.Known -> println(zones.ids) // [Europe/Zurich]
    TimeZones.Unknown -> println("unknown")
}
```

## Relationship to libphonenumber

The algorithms are a port of libphonenumber's Java implementation and the data is generated from
its resource files. `PhoneNumberUtil.metadataVersion` reports which release. The test suite
includes libphonenumber's own unit tests, and on the JVM it compares results with Google's library
across every region.

Known differences are listed at the end of the
[API mapping](docs/upstream-api-mapping.md#known-differences-in-behavior).

## Building

```shell
./gradlew allTests                    # every target that can run on this machine
./gradlew -p build-logic test         # the metadata generator
./gradlew verifyRuntimeDependencies   # published artifacts depend only on the Kotlin standard library
```

JavaScript and WebAssembly tests download their test runner from npm. If your npm registry needs
authentication that Yarn does not pick up, add `-Pkotlin.js.yarn=false` to use npm instead.

## Updating the upstream data

All bundled data is generated at build time from pinned upstream releases, so nothing generated is
checked in. Two files pin what is used:

| File | Pins |
| --- | --- |
| `gradle/libs.versions.toml` | The libphonenumber release (`libphonenumber`, and the matching `libphonenumber-geocoder` and `libphonenumber-carrier` artifact versions used by tests) and the CLDR release (`cldr`) |
| `gradle/upstream-checksums.properties` | The SHA-256 checksum of every file downloaded for those releases |

To move to a new upstream release:

1. Change the versions in `gradle/libs.versions.toml`. The geocoder and carrier versions for a
   libphonenumber release are listed in its `java/geocoder/pom.xml` and `java/carrier/pom.xml`.
2. Record the checksums of the new downloads:

   ```shell
   ./gradlew updateUpstreamChecksums
   ```

   Review the resulting diff of `gradle/upstream-checksums.properties` before committing it; from
   then on every build verifies its downloads against these values and fails on a mismatch.
3. Regenerate and test:

   ```shell
   ./gradlew allTests
   ```

   The generator tasks run as part of any build. To run only the generators, for example to
   inspect their output under each module's `build/generated`:

   ```shell
   ./gradlew generateMetadata generateTestFixtures generateGeocodingData generateCountryNames generateCarrierData generateTimeZoneData
   ```

The generator refuses metadata it cannot bundle faithfully. If upstream starts using a regular
expression construct outside the portable subset, or ships place names in a language with no
recorded CLDR checksum, the build fails and names the pattern or language, rather than producing a
library that behaves differently from upstream.

Downloads honor the `SSL_CERT_FILE` environment variable, so they work behind a TLS-inspecting
proxy whose certificate authority is listed in that file.
.