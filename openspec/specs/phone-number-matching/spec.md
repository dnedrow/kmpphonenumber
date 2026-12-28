# phone-number-matching Specification

## Purpose

Compares two phone numbers and reports how confidently they represent the same number, so callers can deduplicate or look up contacts despite differences in how numbers were written.

## Requirements

### Requirement: Grade the match between two numbers
The library SHALL compare two numbers and report one of: exact match, national significant number match, short national significant number match, or no match.

#### Scenario: Exact match
- **WHEN** "+64 3 331 6005" is compared with "+64 03 331 6005"
- **THEN** the result is an exact match

#### Scenario: National significant number match
- **WHEN** "+64 3 331-6005" is compared with "03 331 6005"
- **THEN** the result is a national significant number match

#### Scenario: Short national significant number match
- **WHEN** "+64 3 331-6005" is compared with "331 6005"
- **THEN** the result is a short national significant number match

#### Scenario: Different numbers
- **WHEN** "+64 3 331 6005" is compared with "+64 3 331 6006"
- **THEN** the result is no match

### Requirement: Account for extensions
The library SHALL treat two numbers that both carry extensions as non-matching when the extensions differ, and SHALL not report an exact match when only one of them has an extension.

#### Scenario: Differing extensions
- **WHEN** "+64 3 331 6005 ext. 1234" is compared with "+64 3 331 6005 ext. 5678"
- **THEN** the result is no match

#### Scenario: Extension on one side only
- **WHEN** "+64 3 331 6005 ext. 1234" is compared with "+64 3 331 6005"
- **THEN** the result is a short national significant number match

### Requirement: Compare parsed numbers and text interchangeably
The library SHALL accept either operand as a parsed number or as text, and SHALL report that an operand is not a number when text cannot be interpreted as one.

#### Scenario: Parsed number against text
- **WHEN** a parsed number for "+64 3 331 6005" is compared with the text "+64 3 331 6005"
- **THEN** the result is an exact match

#### Scenario: Unparseable text
- **WHEN** a parsed number is compared with the text "hello"
- **THEN** the result indicates that an operand is not a number
