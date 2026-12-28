# phone-number-carrier-mapping Specification

## Purpose

Reports the carrier a mobile number range was originally assigned to, using only data bundled with the library, while making clear when that information is unreliable.

## Requirements

### Requirement: Report the originally assigned carrier
The library SHALL return the name of the carrier a mobile, fixed line or mobile, or pager number was originally assigned to, in a requested language, and SHALL return an empty name when no mapping is known.

#### Scenario: Swiss mobile number
- **WHEN** the carrier name of the number with country calling code 41 and national number 798765432 is requested in English
- **THEN** the result is "Swisscom"

#### Scenario: No mapping known
- **WHEN** the carrier name is requested for a valid mobile number with no carrier data
- **THEN** the result is empty

### Requirement: Restrict lookups to carrier-relevant numbers
The library SHALL return an empty name for numbers whose type does not support carrier lookup and for invalid numbers.

#### Scenario: Fixed-line number
- **WHEN** the carrier name of a fixed-line-only number is requested
- **THEN** the result is empty

#### Scenario: Invalid number
- **WHEN** the carrier name of an invalid number is requested
- **THEN** the result is empty

### Requirement: Offer a display-safe lookup
The library SHALL offer a lookup that returns a carrier name only when the number's region does not support mobile number portability, so callers can avoid showing a carrier that may no longer be correct.

#### Scenario: Region with number portability
- **WHEN** the display-safe carrier name is requested for a mobile number in a region that supports mobile number portability
- **THEN** the result is empty

#### Scenario: Region without number portability
- **WHEN** the display-safe carrier name is requested for a mobile number with carrier data in a region without mobile number portability
- **THEN** the result is the carrier name
