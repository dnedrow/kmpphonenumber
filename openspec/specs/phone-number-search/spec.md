# phone-number-search Specification

## Purpose

Finds phone numbers embedded in free text and reports where each one occurs, so applications can detect and link numbers in messages and documents.

## Requirements

### Requirement: Find numbers in text
The library SHALL find the phone numbers in a piece of text, given the region national-format numbers are assumed to be from, and SHALL report for each match the parsed number, the matched text, and its start and end positions.

#### Scenario: Number within a sentence
- **WHEN** the text "Call me at 650-253-0000 tomorrow" is searched with default region "US"
- **THEN** one match is reported whose matched text is "650-253-0000" at the position it occupies in the text

#### Scenario: Several numbers
- **WHEN** text containing two valid numbers is searched
- **THEN** both are reported in the order they appear

#### Scenario: No numbers
- **WHEN** text containing no phone numbers is searched
- **THEN** no matches are reported

### Requirement: Apply a caller-chosen leniency
The library SHALL filter candidates by a caller-chosen leniency: possible, valid, strict grouping, or exact grouping. The default SHALL be valid.

#### Scenario: Possible leniency accepts unassigned numbers
- **WHEN** text containing a number of possible length in an unassigned range is searched at possible leniency
- **THEN** the number is reported

#### Scenario: Valid leniency rejects unassigned numbers
- **WHEN** the same text is searched at valid leniency
- **THEN** the number is not reported

#### Scenario: Exact grouping rejects unconventional grouping
- **WHEN** text containing a valid number grouped in a way the region never uses is searched at exact grouping leniency
- **THEN** the number is not reported

### Requirement: Reject look-alike text
The library SHALL NOT report digit sequences that are evidently not phone numbers, such as dates, timestamps, and numbers embedded in longer alphanumeric tokens.

#### Scenario: Timestamp
- **WHEN** the text "The meeting is on 2012-01-02 08:00" is searched with default region "US"
- **THEN** no matches are reported

#### Scenario: Number glued to letters
- **WHEN** a valid number immediately preceded by a Latin letter is searched at valid leniency
- **THEN** the number is not reported

### Requirement: Bound the search effort
The library SHALL let the caller limit how many invalid candidates are examined before the search stops, and SHALL produce matches lazily so callers can stop early.

#### Scenario: Limit reached
- **WHEN** text with more invalid candidates than the caller's limit is searched
- **THEN** the search stops after the limit and reports only matches found before it

#### Scenario: Early termination
- **WHEN** a caller takes only the first match from text containing many numbers
- **THEN** the remaining text is not required to be scanned
