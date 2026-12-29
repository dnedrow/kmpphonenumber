# Design

## Context

Each of the four modules sets its own Maven group and Android namespace. Handwritten sources, tests, build-logic plugin classes, generated package constants, and emitted imports currently use the `net.nedron.kmpphonenumber` base. Optional modules depend on core as a project dependency. The completed `rename-base-package` change has an overlapping `library-identity` delta that has not been synced to the main specs.

## Goals / Non-Goals

**Goals:**
- Keep handwritten and regenerated sources, build logic, and publication metadata consistent across targets.
- Verify consumer-facing artifacts and their dependencies rather than relying solely on configuration.

**Non-Goals:**
- Change phone-number behavior, target support, artifact IDs, or runtime dependency policy.
- Add compatibility aliases or publish a release as part of implementation.
- Rename unrelated upstream references, repository URLs, project names, or Gradle plugin IDs.

## Decisions

1. Rename the package prefix throughout module sources, tests, and build logic, including source directories, plugin implementation-class registrations, generated package constants, and emitted imports. Retaining the old build-logic prefix would work but leave confusing mixed identities and obscure generated-source dependencies.
2. Set each module's group and Android namespace to the new base, retaining optional-module suffixes and artifact IDs. Verify freshly generated POMs and Gradle module metadata because project dependencies and publishing configuration derive their coordinates from module groups.
3. Use a breaking migration without compatibility shims or dual publication, consistent with the existing migration policy. Document replacement of both prior prefixes in imports and dependency groups, followed by recompilation.
4. Treat this change's `library-identity` delta as the replacement for the older unsynced delta. Before syncing either change, reconcile the overlap so that the main spec receives only the new identity; do not silently archive or rewrite the older change as part of implementation.

## Risks / Trade-offs

- [Missed generated imports or plugin registrations] → Cleanly regenerate main and test sources, run build-logic tests, and compile affected modules.
- [Stale publication metadata] → Inspect fresh POMs and Gradle module metadata, including optional-module dependencies, and run the runtime dependency verifier.
- [Consumers break on upgrade] → Document the new coordinates and imports and the need to recompile.
- [The new Maven Central namespace is not authorized] → Verify ownership and publishing credentials before a future release; local publication cannot establish remote authorization.
- [Overlapping identity deltas can restore the old identity] → Reconcile the older change before syncing or archiving either delta.
- [Some targets require particular hosts or browser tooling] → Run available checks and use the existing CI matrix for the remaining targets; report unrun checks.

## Migration Plan

Update source, generators, configuration, tests, and documentation together; clean generated output and validate the publications and supported targets before release. Consumers update coordinates and imports and recompile. Before release, revert the coordinated changes together if needed; after publication, any corrective release must communicate its own migration.
