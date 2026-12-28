# phone-number-parsing Specification

## Purpose

Turns phone numbers written as text into a structured, region-independent representation that the rest of the library operates on, and reports clearly why text could not be parsed.

## Requirements

### Requirement: Parse national numbers with a default region
The library SHALL parse a number written in national format when the caller supplies the region the number is expected to be from, producing a structured number with a country calling code and national number.

#### Scenario: Swiss national number
- **WHEN** the text "044 668 18 00" is parsed with default region "CH"
- **THEN** the result has country calling code 41 and national number 446681800

#### Scenario: Punctuation and spacing are ignored
- **WHEN** the text "(650) 253-0000" is parsed with default region "US"
- **THEN** the result has country calling code 1 and national number 6502530000

### Requirement: Parse international numbers without a default region
The library SHALL parse a number that begins with a plus sign and a country calling code without requiring a default region, and SHALL prefer the calling code in the text over any default region supplied.

#### Scenario: Plus-prefixed number with no region
- **WHEN** the text "+41 44 668 18 00" is parsed with no default region
- **THEN** the result has country calling code 41 and national number 446681800

#### Scenario: Plus-prefixed number overrides the default region
- **WHEN** the text "+41 44 668 18 00" is parsed with default region "US"
- **THEN** the result has country calling code 41

#### Scenario: International dialing prefix of the default region
- **WHEN** the text "011 41 44 668 18 00" is parsed with default region "US"
- **THEN** the result has country calling code 41 and national number 446681800

### Requirement: Preserve significant number details
The library SHALL preserve an extension, significant leading zeros of the national number, and, on request, the raw input and how the country calling code was determined.

#### Scenario: Extension is captured
- **WHEN** the text "+1 650 253 0000 ext. 123" is parsed
- **THEN** the result has extension "123"

#### Scenario: Italian leading zero is retained
- **WHEN** the text "+39 02 3661 8300" is parsed
- **THEN** the result records that the national number has a leading zero

#### Scenario: Raw input is retained on request
- **WHEN** the text "044 668 18 00" is parsed with default region "CH" and the caller asks to keep the raw input
- **THEN** the result exposes the original text and indicates the calling code came from the default region

### Requirement: Accept RFC 3966 and alphabetic input
The library SHALL parse numbers in RFC 3966 `tel:` form, including a phone-context parameter, and SHALL convert letters in vanity numbers to their keypad digits.

#### Scenario: RFC 3966 number with phone context
- **WHEN** the text "tel:253-0000;phone-context=+1-650" is parsed
- **THEN** the result has country calling code 1 and national number 6502530000

#### Scenario: Vanity number
- **WHEN** the text "1-800-FLOWERS" is parsed with default region "US"
- **THEN** the result has national number 8003569377

### Requirement: Report typed parse failures
The library SHALL report a parse failure with a specific reason, distinguishing an invalid or missing country calling code, text that is not a number, text too short after an international dialing prefix, a national number that is too short, and text that is too long.

#### Scenario: Missing region for a national number
- **WHEN** the text "044 668 18 00" is parsed with no default region
- **THEN** parsing fails with the reason "invalid country code"

#### Scenario: Text that is not a number
- **WHEN** the text "hello" is parsed with default region "US"
- **THEN** parsing fails with the reason "not a number"

#### Scenario: Excessively long input
- **WHEN** text longer than 250 characters is parsed
- **THEN** parsing fails with the reason "too long"

### Requirement: Offer a non-throwing parse
The library SHALL provide a way to parse that returns the failure reason as a value instead of throwing, so callers can handle untrusted input without exception handling.

#### Scenario: Failure returned as a value
- **WHEN** the text "hello" is parsed with default region "US" through the non-throwing entry point
- **THEN** no exception is thrown and the result carries the reason "not a number"
