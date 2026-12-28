# short-number-info Specification

## Purpose

Provides information about short numbers such as emergency numbers and short codes, which follow rules that differ from ordinary phone numbers and depend on the region they are dialed from.

## Requirements

### Requirement: Check short number possibility and validity
The library SHALL report whether a short number is possible and whether it is valid, either for a specific region it is dialed from or for any region sharing its country calling code.

#### Scenario: Valid short number for a region
- **WHEN** validity of the short number "112" is checked for dialing from "FR"
- **THEN** the number is reported as valid

#### Scenario: Region does not match the number
- **WHEN** a short number with country calling code 33 is checked for dialing from "US"
- **THEN** the number is reported as neither possible nor valid

### Requirement: Report expected cost
The library SHALL report the expected cost of a short number as toll free, standard rate, premium rate, or unknown, and SHALL report the most expensive applicable category when the region is not specified and regions disagree.

#### Scenario: Toll-free short number
- **WHEN** the expected cost of an emergency number valid in its region is requested for that region
- **THEN** the cost is toll free

#### Scenario: Invalid short number
- **WHEN** the expected cost of a number that is not a valid short number for the region is requested
- **THEN** the cost is unknown

### Requirement: Identify emergency numbers
The library SHALL report whether a number is exactly an emergency number in a region and whether dialing given text would connect to an emergency service there, honoring regions where extra digits prevent connection.

#### Scenario: Exact emergency number
- **WHEN** "911" is checked as an emergency number for "US"
- **THEN** it is reported as an emergency number

#### Scenario: Extra digits still connect
- **WHEN** "9111" is checked for connecting to an emergency service in "US"
- **THEN** it is reported as connecting, and it is not reported as exactly an emergency number

#### Scenario: Extra digits do not connect
- **WHEN** "1901" is checked for connecting to an emergency service in "BR"
- **THEN** it is reported as not connecting

### Requirement: Identify carrier-specific and SMS services
The library SHALL report whether a short number is carrier-specific and whether it is an SMS service in a given region.

#### Scenario: Not carrier-specific
- **WHEN** an emergency number is checked for being carrier-specific in its region
- **THEN** it is reported as not carrier-specific

### Requirement: Provide example short numbers
The library SHALL provide an example short number for a region and, where one exists, for a requested cost category, and SHALL indicate absence rather than fail when none exists.

#### Scenario: Example for a region
- **WHEN** an example short number is requested for "FR"
- **THEN** a number is returned that is a valid short number for "FR"

#### Scenario: Unsupported region
- **WHEN** an example short number is requested for an unsupported region
- **THEN** the result indicates no example
