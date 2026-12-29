# Proposal

## Why

The library's Kotlin, Android, and publishing identity should use `net.momsplate.kmpphonenumber` instead of `net.nedron.kmpphonenumber`. Keeping these identities aligned gives consumers consistent imports and dependency coordinates.

## What Changes

- **BREAKING**: Move the Kotlin API and generated source packages to the new base, retaining module-specific suffixes.
- **BREAKING**: Change the Maven group and Android namespace base for all four modules; retain their artifact IDs.
- Update build logic, tests, and consumer documentation to use the new identity. Do not introduce compatibility packages or publications.
- Preserve functionality, supported targets, and runtime dependency constraints.

## Capabilities

### New Capabilities

- `library-identity`: Define the API package, Maven group, Android namespaces, and migration requirements using the new identity. This replaces the overlapping, unsynced delta in the completed `rename-base-package` change; reconcile that older delta before syncing either change.

### Modified Capabilities

None.

## Impact

All four library modules, generated sources and their generators, build-logic plugin references, tests, Android configuration, publication metadata, and consumer documentation are affected. Consumers must change imports and dependency coordinates and recompile. Publishing to Maven Central additionally requires ownership of the new namespace.
