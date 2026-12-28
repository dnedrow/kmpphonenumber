# Design

## Context

The four modules each declare their own group and Android namespace. Their source and test packages use the old base, as do build-logic plugin implementation classes, generated metadata package constants and emitted imports. Optional modules expose a project dependency on the core module. See `proposal.md` for the motivation and the `library-identity` delta for the consumer contract.

## Goals / Non-Goals

**Goals:**
- Keep all generated and handwritten sources, Android variants, and publication metadata consistent across targets.
- Verify the actual publication metadata and consumer-facing API, not merely the Gradle configuration.

**Non-Goals:**
- Add compatibility shims, change phone-number behavior, change artifact IDs or supported targets, or publish a release as part of this change.
- Rename unrelated upstream package references, Gradle plugin IDs, repository URLs, or project names.

## Decisions

1. Rename the package prefix consistently, including build-logic packages, class registrations, source directories, tests, and generated-source templates. This avoids mixed identities and ensures clean regeneration works. Leaving internal build logic under the former prefix would be possible but would retain misleading references.
2. Set the group and Android namespace in each module to the new base while retaining existing suffixes and artifact IDs. The publishing configuration derives coordinates from `group`, and the runtime dependency verifier derives its allowed sibling group from the project. Verify generated Gradle module metadata and POMs instead of assuming those relationships survive the rename.
3. Use a breaking migration rather than aliases or dual publication. Aliases would be incomplete across Kotlin targets and binary consumers, and the requested migration explicitly excludes old-identity compatibility.
4. Update examples and provide explicit migration guidance for both imports and dependency coordinates. Preserve existing behavior tests and exercise representative consumer imports, all optional modules, generated sources, and the CI target matrix.

## Risks / Trade-offs

- [Missed hard-coded generated imports or plugin implementation classes] → Regenerate from a clean build and run the build-logic tests and affected module compilations.
- [Stale metadata refers to the former Maven group] → Generate fresh module metadata and POMs, inspect the optional modules' core dependencies, and run `verifyRuntimeDependencies`.
- [Package changes break downstream consumers] → Document the required coordinate and import changes and recompilation; no implicit compatibility is promised.
- [Maven Central may not permit publishing to the new namespace] → Confirm namespace ownership and publishing credentials before a future release; local publication verification does not establish remote permission.
- [Some targets require specific hosts or tooling] → Run available local checks and use the existing CI matrix for Android, JVM, JS, Wasm, Linux, and both iOS targets; report any unrun checks.

## Migration Plan

Update source, generators, build configuration, tests, and documentation together; clean generated outputs and verify the resulting publications and supported targets before release. Consumers change their dependency group and imports and recompile. If the change must be reverted before release, revert the coordinated changes together; once published, existing artifacts cannot be assumed removable, so a future corrective release must communicate its own migration.
