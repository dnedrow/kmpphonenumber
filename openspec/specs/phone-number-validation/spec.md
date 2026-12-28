# phone-number-validation Specification

## Purpose

Answers whether a parsed phone number could exist or does exist under a region's numbering plan, what kind of number it is, and which regions and calling codes the library knows about.

## Requirements

### Requirement: Check whether a number is possible
The library SHALL report, using length information only, whether a number is possible, and SHALL give a specific reason when it is not: invalid country calling code, too short, too long, or invalid length. It SHALL distinguish numbers that are only dialable locally.

#### Scenario: Possible number
- **WHEN** possibility is checked for "+1 650 253 0000"
- **THEN** the number is reported as possible

#### Scenario: Too short
- **WHEN** possibility is checked for "+1 650 253 000"
- **THEN** the number is reported as not possible with the reason "too short"

#### Scenario: Locally dialable only
- **WHEN** possibility is checked for "253 0000" parsed with default region "US"
- **THEN** the number is reported as possible for local dialing only

### Requirement: Check whether a number is valid
The library SHALL report whether a number is valid by matching it against the numbering plan patterns of its region, and SHALL support checking validity against a specific region.

#### Scenario: Valid number
- **WHEN** validity is checked for "+41 44 668 18 00"
- **THEN** the number is reported as valid

#### Scenario: Possible length but unassigned range
- **WHEN** validity is checked for a number that has a possible length for its region but matches no assigned range
- **THEN** the number is reported as invalid

#### Scenario: Valid in one region but not another
- **WHEN** validity of "+1 650 253 0000" is checked against region "CA"
- **THEN** the number is reported as invalid for that region

### Requirement: Determine the number type
The library SHALL classify a valid number as fixed line, mobile, fixed line or mobile, toll free, premium rate, shared cost, VoIP, personal number, pager, UAN, or voicemail, and SHALL report an unknown type for numbers that match none.

#### Scenario: Mobile number
- **WHEN** the type of "+41 79 876 54 32" is requested
- **THEN** the type is mobile

#### Scenario: Indistinguishable fixed line and mobile
- **WHEN** the type of "+1 650 253 0000" is requested
- **THEN** the type is fixed line or mobile

#### Scenario: Invalid number
- **WHEN** the type of an invalid number is requested
- **THEN** the type is unknown

### Requirement: Resolve regions and calling codes
The library SHALL report the region a number belongs to, the country calling code for a region, every region sharing a calling code with the main region first, and the full sets of supported regions and calling codes, including non-geographic calling codes.

#### Scenario: Region for a number in a shared calling code
- **WHEN** the region of "+1 650 253 0000" is requested
- **THEN** the region is "US"

#### Scenario: Regions sharing a calling code
- **WHEN** the regions for calling code 1 are requested
- **THEN** the result includes "US" and "CA" with "US" first

#### Scenario: Unsupported region
- **WHEN** the calling code for an unsupported region code is requested
- **THEN** the result indicates no calling code rather than failing

### Requirement: Provide example numbers
The library SHALL provide an example number for each supported region and, where one exists, for a requested number type, and each example SHALL itself be valid.

#### Scenario: Example for a region
- **WHEN** an example number is requested for region "CH"
- **THEN** a number is returned that is valid for "CH"

#### Scenario: Example for a type
- **WHEN** an example mobile number is requested for region "CH"
- **THEN** a number is returned whose type is mobile

#### Scenario: No example available
- **WHEN** an example is requested for an unsupported region
- **THEN** the result indicates no example rather than failing

### Requirement: Describe number structure
The library SHALL report the national significant number, the lengths of the geographical area code and national destination code, and whether a number is geographical.

#### Scenario: Area code length
- **WHEN** the geographical area code length of "+1 650 253 0000" is requested
- **THEN** the length is 3

#### Scenario: Number without an area code
- **WHEN** the geographical area code length of a toll-free number is requested
- **THEN** the length is 0
