# platform-portability Specification

## Purpose

Defines where the library runs, what it requires from consumers at run time, how consistently it behaves across targets, and how its bundled data relates to upstream libphonenumber.

## Requirements

### Requirement: Support the declared targets
The library SHALL be consumable from JVM, Android, iOS (device and Apple silicon simulator), Linux x64, JavaScript, and browser-hosted WebAssembly, with every capability available on every target.

#### Scenario: Same call on every target
- **WHEN** the same parse, validate, and format calls are made from a consumer on each supported target
- **THEN** each compiles against the same API and returns a result

### Requirement: Require no third-party runtime libraries
The published artifacts SHALL declare no runtime dependencies other than the Kotlin standard library, and SHALL NOT require consumers to supply native libraries, platform-specific packages, or network access.

#### Scenario: Published dependency metadata
- **WHEN** the published metadata of any artifact is inspected for any target
- **THEN** its only runtime dependencies are the Kotlin standard library and other artifacts of this library

#### Scenario: Offline use
- **WHEN** the library is used on a device with no network access
- **THEN** every capability works using bundled data

### Requirement: Behave identically across targets
The library SHALL return the same result for the same input on every supported target, including for regular-expression-driven behavior and non-ASCII input.

#### Scenario: Shared behavioral tests
- **WHEN** the shared behavioral test suite is run on each supported target
- **THEN** every test passes on every target

#### Scenario: Non-ASCII digits
- **WHEN** a number written with full-width digits is parsed on each supported target
- **THEN** every target produces the same parsed number

### Requirement: Match the pinned upstream release
The library SHALL produce results equivalent to the pinned upstream libphonenumber release for parsing, validation, formatting, matching, searching, and short number information. Localized country names are excluded, because upstream derives them from the host runtime's locale data.

#### Scenario: Differential comparison
- **WHEN** the example numbers of every supported region are parsed, validated, typed, and formatted by both this library and the pinned upstream release
- **THEN** the results are equivalent

### Requirement: Expose metadata provenance
The library SHALL report the upstream libphonenumber release its bundled metadata was generated from.

#### Scenario: Query the metadata version
- **WHEN** a consumer asks the library for its metadata version
- **THEN** the version of the pinned upstream release is returned

### Requirement: Make mapping data optional
Geocoding, carrier, and time zone data SHALL be delivered separately from the core library so that a consumer who does not use them does not ship them.

#### Scenario: Core only
- **WHEN** a consumer depends only on the core artifact
- **THEN** parsing, validation, formatting, matching, searching, and short number information work, and no geocoding, carrier, or time zone data is included

### Requirement: Be safe for concurrent use
Stateless operations SHALL be safe to call concurrently from multiple threads on targets that have threads, without external synchronization. Stateful as-you-type formatters are excluded and are confined to one thread at a time.

#### Scenario: Concurrent parsing
- **WHEN** many threads parse and format numbers for different regions at the same time
- **THEN** every call returns the same result it would return when run alone
