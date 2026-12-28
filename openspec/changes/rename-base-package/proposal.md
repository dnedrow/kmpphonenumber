# Proposal

## Why

The library's package and publishing identity should use `net.nedron.kmpphonenumber` instead of `io.github.kmpphonenumber`. Aligning the source API, Android namespaces, and artifact coordinates gives consumers a consistent identity.

## What Changes

- **BREAKING** Rename library packages and imports to `net.nedron.kmpphonenumber`, retaining existing suffixes.
- **BREAKING** Publish all four modules under the Maven group `net.nedron.kmpphonenumber` and change their Android namespaces accordingly.
- Update generated sources, build logic, tests, and consumer documentation to use the new identity.
- Do not provide aliases, compatibility packages, or publications under the old identity. Preserve functional behavior and supported targets.

## Capabilities

### New Capabilities

- `library-identity`: Defines the package and publication identity consumers use across the library's modules.

### Modified Capabilities

None.

## Impact

All four library modules, their generated metadata, build-logic plugin classes, Android configuration, publication metadata, and documentation are affected. Consumers must update imports and dependency coordinates; existing compiled consumers are not binary compatible.
