# phone-number-formatting Specification

## Purpose

Renders a parsed phone number as text in the standard forms people and systems expect, following each region's grouping conventions and dialing rules.

## Requirements

### Requirement: Format in standard forms
The library SHALL format a number in E.164, international, national, and RFC 3966 forms using the grouping conventions of the number's region.

#### Scenario: E.164
- **WHEN** the Swiss number with national number 446681800 is formatted as E.164
- **THEN** the result is "+41446681800"

#### Scenario: International
- **WHEN** the same number is formatted as international
- **THEN** the result is "+41 44 668 18 00"

#### Scenario: National
- **WHEN** the same number is formatted as national
- **THEN** the result is "044 668 18 00"

#### Scenario: RFC 3966
- **WHEN** the same number is formatted as RFC 3966
- **THEN** the result is "tel:+41-44-668-18-00"

### Requirement: Include extensions when formatting
The library SHALL append a number's extension in the form appropriate to the requested format and region, and SHALL omit it from E.164 output.

#### Scenario: Extension in national format
- **WHEN** a US number with extension "123" is formatted as national
- **THEN** the result ends with the extension introduced by the region's preferred extension prefix

#### Scenario: Extension in RFC 3966
- **WHEN** a number with extension "123" is formatted as RFC 3966
- **THEN** the result ends with ";ext=123"

### Requirement: Format for dialing from another region
The library SHALL format a number as it would be dialed from a given calling region, using that region's international dialing prefix, and SHALL use national format when the calling region shares the number's calling code.

#### Scenario: Swiss number dialed from the United States
- **WHEN** the Swiss number with national number 446681800 is formatted for dialing from "US"
- **THEN** the result is "011 41 44 668 18 00"

#### Scenario: Same calling code
- **WHEN** a US number is formatted for dialing from "CA"
- **THEN** the result is in national format prefixed with the shared calling code

### Requirement: Format for dialing from a mobile device
The library SHALL format a number so that it can be dialed from a mobile device in a given region, optionally without formatting characters, and SHALL return an empty result when the number cannot be dialed from that region.

#### Scenario: Dialable without formatting
- **WHEN** a US number is formatted for mobile dialing from "US" without formatting
- **THEN** the result contains only dialable characters

#### Scenario: Not dialable from abroad
- **WHEN** a number that cannot be dialed internationally is formatted for mobile dialing from a different region
- **THEN** the result is empty

### Requirement: Format preserving the original style
The library SHALL format a number parsed with its raw input retained in the style the user entered, and SHALL return the raw input unchanged when no formatting rule applies to the number or formatting would alter its digits.

#### Scenario: National input stays national
- **WHEN** "044 668 18 00" is parsed for "CH" keeping raw input and formatted in original style from "CH"
- **THEN** the result is "044 668 18 00"

#### Scenario: Number with no applicable formatting rule
- **WHEN** "0734567 8901" is parsed for "US" keeping raw input and formatted in original style from "US"
- **THEN** the result is "0734567 8901"

### Requirement: Format with caller-supplied patterns and carrier codes
The library SHALL format a number using caller-supplied formatting patterns in place of the region's defaults, and SHALL format national numbers with a carrier selection code where the region supports one.

#### Scenario: Custom pattern
- **WHEN** a US number is formatted with a caller-supplied pattern grouping it as "(650) 253-0000"
- **THEN** the result follows the supplied pattern

#### Scenario: Region without carrier codes
- **WHEN** a number in a region with no carrier code formatting is formatted with a carrier code
- **THEN** the result is the ordinary national format

### Requirement: Normalize number text
The library SHALL offer normalization of number text to digits only, to dialable characters only, and from keypad letters to digits, accepting digits from any script.

#### Scenario: Digits only
- **WHEN** the text "034-56&+#2" is normalized to digits only
- **THEN** the result is "034562"

#### Scenario: Non-ASCII digits
- **WHEN** text containing full-width or Arabic-Indic digits is normalized to digits only
- **THEN** the result contains the equivalent ASCII digits
