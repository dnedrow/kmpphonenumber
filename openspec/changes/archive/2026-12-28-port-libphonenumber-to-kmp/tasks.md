# Tasks

## 1. Project setup

- [x] 1.1 Remove the template `generateFibi` sources, per-platform declarations, and their tests; verify no references to `Fibi` remain and the project still compiles
- [x] 1.2 Add `js` (browser and Node.js) and `wasmJs` (browser) targets to the core module; verify `./gradlew :kmpphonenumber:assemble` builds every target
- [x] 1.3 Add the `kmpphonenumber-geocoder`, `kmpphonenumber-carrier`, and `kmpphonenumber-timezones` modules with the same targets and a dependency on core; verify `./gradlew projects` lists them and each assembles
- [x] 1.4 Pin the upstream libphonenumber and CLDR versions in `gradle/libs.versions.toml`; verify both are read from the catalog by the build
- [ ] 1.5 Update `.github/workflows/gradle.yml` to build and test every target, using the public `actions/setup-java` for Java setup because the repository is hosted outside the organization that owns the internal action; verify the workflow passes on a branch
- [x] 1.6 Add a `NOTICE` file attributing libphonenumber and CLDR and include it in published artifacts; verify it is present in a locally published jar and klib

## 2. Regular expression portability

- [x] 2.1 Implement the internal regex facade (full match, prefix match, find from index, groups, manual group-reference replacement) over `kotlin.text.Regex`; verify its unit tests pass on every target
- [x] 2.2 Implement the metadata pattern parser, construct allow-list, and canonical rewriter in the generator; verify unit tests cover each allowed construct and that a disallowed construct fails with the offending pattern in the message
- [x] 2.3 Build the conformance suite that runs every upstream metadata pattern against shared inputs and compares with `java.util.regex` results recorded at generation time; verify it passes on JVM, Android host, iOS simulator, Linux, JS, and Wasm
- [x] 2.4 Write the hand-written patterns (viable number, extensions, plus characters, digit classes) in the portable subset with generated Unicode digit ranges; verify conformance tests for them pass on every target
- [x] 2.5 Record the conformance outcome in `design.md`: confirm the `kotlin.text.Regex` strategy or switch metadata patterns to a purpose-built matcher behind the facade; verify the decision and evidence are written down before group 4 starts

## 3. Metadata generation

- [x] 3.1 Create the JVM-only generator project that downloads upstream resources by pinned tag with checksum verification; verify a changed checksum fails the build
- [x] 3.2 Generate core phone metadata, alternate formats, and the calling-code-to-region map as lazily decoded Kotlin sources split per region; verify the generated sources compile on every target and a round-trip test reproduces the XML values for sampled regions
- [x] 3.3 Generate short number metadata the same way; verify a round-trip test for sampled regions
- [x] 3.4 Generate a test-metadata variant from upstream's test XML for use by ported unit tests; verify it loads in `commonTest`
- [x] 3.5 Emit the pinned upstream version as a queryable constant; verify a test asserts it equals the catalog value
- [x] 3.6 Document how to bump the upstream version and regenerate in `README.md`; verify the documented command regenerates sources from a clean checkout

## 4. Core model, parsing, and validation

- [x] 4.1 Implement the immutable `PhoneNumber` model, enums, and metadata model types; verify equality and copy behavior tests pass
- [x] 4.2 Implement parsing, including default regions, international prefixes, extensions, leading zeros, raw input retention, RFC 3966, and vanity numbers; verify the ported upstream parsing tests and the `phone-number-parsing` scenarios pass on every target
- [x] 4.3 Implement the throwing and sealed-result parse entry points with typed failure reasons; verify tests cover each failure reason through both entry points
- [x] 4.4 Implement possibility and validity checks, number type detection, region and calling code lookups, example numbers, and number structure queries; verify the ported upstream tests and the `phone-number-validation` scenarios pass on every target
- [x] 4.5 Add JVM differential tests comparing parsing, validity, type, and region against Google's library for every region's example numbers; verify they pass with the pinned version
- [x] 4.6 Add KDoc for the public parsing and validation API and a usage section in `README.md`; verify the README snippets compile as a test source

## 5. Formatting and as-you-type formatting

- [x] 5.1 Implement E.164, international, national, and RFC 3966 formatting with extensions; verify the ported upstream formatting tests pass on every target
- [x] 5.2 Implement out-of-country, mobile dialing, original-style, caller-supplied pattern, and carrier code formatting, and the normalization functions; verify the `phone-number-formatting` scenarios pass on every target
- [x] 5.3 Implement the as-you-type formatter with caret tracking and reset; verify the ported upstream as-you-type tests and the `as-you-type-formatting` scenarios pass on every target
- [x] 5.4 Extend the JVM differential tests to every format for every region's example numbers and to as-you-type output digit by digit; verify they pass
- [x] 5.5 Add KDoc and README usage for formatting and as-you-type formatting, including the single-thread confinement of formatters; verify the snippets compile as a test source

## 6. Matching, search, and short numbers

- [x] 6.1 Implement number matching for parsed and text operands; verify the ported upstream tests and the `phone-number-matching` scenarios pass on every target
- [x] 6.2 Implement text search as a lazy sequence with the four leniency levels, look-alike rejection, and the invalid-candidate limit; verify the ported upstream matcher tests and the `phone-number-search` scenarios pass on every target
- [x] 6.3 Implement short number possibility, validity, cost, emergency, carrier-specific, SMS, and example queries; verify the ported upstream tests and the `short-number-info` scenarios pass on every target
- [x] 6.4 Extend the JVM differential tests to matching, search over a text corpus, and short numbers; verify they pass
- [x] 6.5 Add KDoc and README usage for matching, search, and short numbers; verify the snippets compile as a test source

## 7. Offline mapping modules

- [x] 7.1 Implement the shared prefix-lookup structure and language fallback in core as internal API visible to the mapping modules; verify unit tests cover longest-prefix selection and fallback order
- [x] 7.2 Implement the language tag value type with BCP 47 parsing; verify tests cover language, script, and region combinations and malformed tags
- [x] 7.3 Generate geocoding data per calling code and language and the CLDR-derived country name table; verify generated sources compile on every target and record build time and artifact size per target
- [x] 7.4 Implement the geocoding API including user-region tailoring and country name fallback; verify the ported upstream tests and the `phone-number-geocoding` scenarios pass on every target
- [x] 7.5 Generate carrier data and implement the carrier API including the display-safe lookup; verify the ported upstream tests and the `phone-number-carrier-mapping` scenarios pass on every target
- [x] 7.6 Generate time zone data and implement the time zone API with a typed unknown result; verify the ported upstream tests and the `phone-number-time-zone-mapping` scenarios pass on every target
- [x] 7.7 Add JVM differential tests for area descriptions, carrier names, and time zones, excluding localized country names; verify they pass
- [x] 7.8 Add KDoc and README usage for each mapping module, documenting the pinned CLDR version and the original-carrier caveat; verify the snippets compile as a test source

## 8. Portability and release readiness

- [x] 8.1 Add a build check that fails if any published artifact declares a runtime dependency other than the Kotlin standard library or a sibling artifact; verify it fails when a dependency is temporarily added
- [x] 8.2 Add a concurrency test that parses and formats from many threads on JVM and Native; verify results match single-threaded results
- [x] 8.3 Add the upstream-to-Kotlin API mapping table to the documentation; verify every upstream public operation has an entry
- [x] 8.4 Replace the placeholder license, developer, and SCM values in the publishing configuration for every module; verify `./gradlew publishToMavenLocal` produces complete POMs
- [ ] 8.5 Run the full test suite on every target and `openspec validate port-libphonenumber-to-kmp --strict`; verify both pass

## Workflow follow-up

- Archive the change after review requirements are satisfied.
