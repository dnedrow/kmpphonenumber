# Spec Delta

## Purpose

Defines the stable package and publication identity consumers use to access the library and its optional modules.

## ADDED Requirements

### Requirement: Expose the library API under the new base package
The library SHALL expose its public API under `net.nedron.kmpphonenumber`, retaining the existing module-specific package suffixes.

#### Scenario: Import core and optional module APIs
- **WHEN** a consumer imports the core API and the geocoder, carrier, and time zone APIs
- **THEN** the core API is available under `net.nedron.kmpphonenumber` and the optional APIs under its `geocoder`, `carrier`, and `timezones` subpackages respectively

### Requirement: Publish modules under the new Maven group
The core, geocoder, carrier, and time zone modules SHALL use the Maven group `net.nedron.kmpphonenumber` while retaining their artifact IDs.

#### Scenario: Resolve an optional module
- **WHEN** a consumer resolves `net.nedron.kmpphonenumber:kmpphonenumber-geocoder`, `net.nedron.kmpphonenumber:kmpphonenumber-carrier`, or `net.nedron.kmpphonenumber:kmpphonenumber-timezones`
- **THEN** its publication metadata identifies the core dependency under `net.nedron.kmpphonenumber`

#### Scenario: Resolve the core module
- **WHEN** a consumer resolves the core module
- **THEN** its coordinates use `net.nedron.kmpphonenumber:kmpphonenumber`

### Requirement: Use the new Android namespaces
The Android variants SHALL use `net.nedron.kmpphonenumber` as their namespace base, retaining the existing optional-module suffixes.

#### Scenario: Inspect Android namespaces
- **WHEN** the Android variants are built
- **THEN** the core namespace is `net.nedron.kmpphonenumber` and the geocoder, carrier, and time zone namespaces use its `geocoder`, `carrier`, and `timezones` suffixes

### Requirement: Do not provide legacy compatibility
The renamed release SHALL NOT provide compatibility packages or publications under the former `io.github.kmpphonenumber` identity.

#### Scenario: Migrate an existing consumer
- **WHEN** a consumer upgrades from the former identity
- **THEN** it must update its dependency coordinates and imports and recompile against the renamed API
