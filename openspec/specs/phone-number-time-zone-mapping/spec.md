# phone-number-time-zone-mapping Specification

## Purpose

Reports the time zones a phone number may belong to, using only data bundled with the library, so applications can estimate the local time at a number.

## Requirements

### Requirement: Report time zones for geographical numbers
The library SHALL return the IANA time zone identifiers a valid geographical number may belong to, using the most specific prefix known for the number.

#### Scenario: Number in a single time zone
- **WHEN** the time zones of a valid geographical number whose area lies in one time zone are requested
- **THEN** exactly that time zone identifier is returned

#### Scenario: Area spanning several time zones
- **WHEN** the time zones of a valid geographical number whose area spans several time zones are requested
- **THEN** all of those time zone identifiers are returned

### Requirement: Report country-level time zones for other numbers
The library SHALL return the time zones of the number's country calling code for valid numbers that are not geographical.

#### Scenario: Toll-free number
- **WHEN** the time zones of a valid toll-free number are requested
- **THEN** every time zone associated with its country calling code is returned

### Requirement: Indicate an unknown time zone
The library SHALL return a distinct unknown result, and SHALL NOT fail, when a number is invalid or no time zone data exists for it.

#### Scenario: Invalid number
- **WHEN** the time zones of an invalid number are requested
- **THEN** the result indicates the time zone is unknown

#### Scenario: No data for the calling code
- **WHEN** the time zones are requested for a number whose country calling code has no time zone data
- **THEN** the result indicates the time zone is unknown
