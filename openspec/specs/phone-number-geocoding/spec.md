# phone-number-geocoding Specification

## Purpose

Describes where a phone number is from, in the caller's language, using only data bundled with the library so that no network access is needed.

## Requirements

### Requirement: Describe the location of a number
The library SHALL return a text description of the geographic area a valid number is from, in a requested language, using the most specific area known for the number.

#### Scenario: English description
- **WHEN** a description of the Swiss number with national number 446681800 is requested in English
- **THEN** the result is "Zurich"

#### Scenario: German description
- **WHEN** a description of the same number is requested in German
- **THEN** the result is "Zürich"

#### Scenario: Italian description
- **WHEN** a description of the same number is requested in Italian
- **THEN** the result is "Zurigo"

### Requirement: Fall back when no specific description exists
The library SHALL fall back to English area data when none exists in the requested language and the region's data permits it, and SHALL fall back to the name of the number's country when no area description exists at all.

#### Scenario: Country name fallback
- **WHEN** a description is requested for a valid geographical number with no area data in any language
- **THEN** the result is the name of the number's country in the requested language

#### Scenario: Non-geographical number
- **WHEN** a description is requested for a valid toll-free number
- **THEN** the result is the name of the number's country in the requested language

### Requirement: Return nothing for undescribable numbers
The library SHALL return an empty description for an invalid number and for a number that could belong to more than one country, and SHALL NOT fail.

#### Scenario: Invalid number
- **WHEN** a description is requested for an invalid number
- **THEN** the result is empty

#### Scenario: Ambiguous country
- **WHEN** a description is requested for a number with no area data that is valid in several regions sharing a calling code
- **THEN** the result is empty

### Requirement: Tailor the description to the user's region
The library SHALL accept the user's region and SHALL return only the area description when the number is from that region, and the country name when it is from another region.

#### Scenario: Number from the user's region
- **WHEN** a description of a US number with a known area is requested for a user in "US"
- **THEN** the result is the area description without the country name

#### Scenario: Number from another region
- **WHEN** a description of the same US number is requested for a user in "GB"
- **THEN** the result is the name of the United States in the requested language

### Requirement: Identify languages without platform locale types
The library SHALL accept the requested language as a language tag with optional script and region, and SHALL produce the same description for the same tag on every supported target.

#### Scenario: Language with region
- **WHEN** a description is requested with the tag "zh-TW" for a number with Traditional Chinese area data
- **THEN** the Traditional Chinese description is returned

#### Scenario: Unknown language
- **WHEN** a description is requested with a language for which no data exists
- **THEN** the fallback rules apply and no failure occurs
