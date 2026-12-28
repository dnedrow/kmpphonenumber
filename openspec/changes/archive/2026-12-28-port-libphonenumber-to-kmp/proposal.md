# Proposal

## Why

Kotlin Multiplatform projects have no dependency-free way to parse, validate, and format international phone numbers: Google's libphonenumber ships only Java, C++, and JavaScript implementations, and its Java version relies on JVM-only facilities (Java serialization, `java.util.regex`, `java.util.Locale`, classpath resources). This repository currently contains only template starter code, so now is the point to define the library it is meant to become.

## What Changes

- Replace the template starter code with a pure Kotlin Multiplatform implementation of libphonenumber's functionality, written in common Kotlin.
- Provide full upstream feature coverage: parsing, validation, number type detection, formatting, as-you-type formatting, number matching, finding numbers in text, short number information, offline geocoding, carrier mapping, and time zone mapping.
- Expose an idiomatic Kotlin API with equivalent functionality rather than a mirror of the Java API (no singletons required by callers, no Java `Locale`, typed results instead of sentinel values).
- Add JavaScript and browser-hosted WebAssembly targets alongside the existing JVM, Android, iOS, and Linux targets.
- Require no third-party runtime libraries on any target; only the Kotlin standard library and the target's own runtime.
- Generate all phone number metadata at build time from a pinned upstream libphonenumber release, and bundle it in a portable form.
- Ship geocoding, carrier, and time zone data as separate optional artifacts so consumers only pay for the data they use.
- Verify behavior against the pinned upstream release, using Google's Java library as a test-only reference.
- **BREAKING**: Remove the template `generateFibi` API and its per-platform declarations. Nothing has been released, so no consumer migration is needed.

## Capabilities

### New Capabilities

- `phone-number-parsing`: Turning text into a structured phone number, including region defaults, extensions, RFC 3966 input, and typed parse failures.
- `phone-number-validation`: Possibility and validity checks, number type detection, region and calling code lookups, and example numbers.
- `phone-number-formatting`: Rendering numbers in E.164, international, national, and RFC 3966 forms, plus out-of-country, mobile dialing, and original-format rendering.
- `as-you-type-formatting`: Incremental formatting of a number as each character is entered.
- `phone-number-matching`: Comparing two numbers and reporting how confidently they represent the same number.
- `phone-number-search`: Finding phone numbers embedded in free text at a chosen leniency.
- `short-number-info`: Possibility, validity, cost, emergency, and carrier-specific information for short numbers.
- `phone-number-geocoding`: Offline, localized geographic descriptions for phone numbers.
- `phone-number-carrier-mapping`: Offline lookup of the carrier a number was originally assigned to.
- `phone-number-time-zone-mapping`: Offline lookup of the time zones a number may belong to.
- `platform-portability`: Supported targets, the no-third-party-runtime-dependency guarantee, cross-target behavioral consistency, and upstream metadata provenance.

### Modified Capabilities

None. The project has no existing specs.

## Impact

- **Code**: All template sources and tests under `kmpphonenumber/src` are replaced. New optional modules are added for geocoding, carrier mapping, and time zone mapping, plus a build-time metadata generator.
- **Public API**: A new public API under `io.github.kmpphonenumber`; the template API is removed.
- **Build**: `kmpphonenumber/build.gradle.kts`, `settings.gradle.kts`, and `gradle/libs.versions.toml` gain JavaScript and WebAssembly targets, the new modules, and the generator. The placeholder publishing metadata must be completed before any release.
- **Dependencies**: No new runtime dependencies. Google's Java libphonenumber is added as a JVM test-only dependency for differential testing.
- **CI**: `.github/workflows/gradle.yml` must build and test every supported target.
- **Licensing**: Ported algorithms and bundled data derive from Apache 2.0 licensed upstream sources, so attribution notices must ship with the artifacts.
- **Maintenance**: Upstream releases metadata roughly fortnightly; staying current requires a repeatable regeneration and release process.
- **Artifact size**: Geocoding data in particular is large, which affects binary and bundle size on native and web targets.
