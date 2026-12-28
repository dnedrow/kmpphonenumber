# as-you-type-formatting Specification

## Purpose

Formats a phone number progressively while a user types it, so input fields can show correctly grouped numbers after every keystroke.

## Requirements

### Requirement: Format incrementally as characters are entered
The library SHALL provide a formatter for a given region that accepts one character at a time and returns the best formatting of everything entered so far.

#### Scenario: United States number
- **WHEN** the characters "6", "5", "0", "2", "5", "3" are entered in turn into a formatter for "US"
- **THEN** the output after the first character is "6" and after the sixth is "650-253"

#### Scenario: International number
- **WHEN** a number beginning with "+" and a country calling code is entered into a formatter for any region
- **THEN** the output is formatted according to the conventions of the entered calling code

### Requirement: Fall back to unformatted input
The formatter SHALL return the characters exactly as entered once the input can no longer be formatted, and SHALL continue to do so for subsequent characters.

#### Scenario: Too many digits
- **WHEN** more digits are entered than any number in the region can have
- **THEN** the output is the entered characters without added formatting

#### Scenario: Unexpected character
- **WHEN** a character that cannot appear in a phone number is entered
- **THEN** the output from then on is the entered characters without added formatting

### Requirement: Track the caret position
The formatter SHALL let the caller mark an entered character as the caret position and SHALL report where that position falls in the formatted output.

#### Scenario: Caret after the third digit
- **WHEN** six digits are entered into a formatter for "US" with the third digit marked as the caret position
- **THEN** the reported position is the index in the formatted output immediately after that third digit

### Requirement: Reset for reuse
The formatter SHALL be clearable so the same instance can format a new number with no state carried over.

#### Scenario: Clear and start again
- **WHEN** a formatter that has received input is cleared and then receives "6" for region "US"
- **THEN** the output is "6"
