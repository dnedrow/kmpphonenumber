# Design

## Context

See `proposal.md` for motivation. The repository is a Kotlin Multiplatform library template: one module (`kmpphonenumber`) with JVM, Android, `iosArm64`, `iosSimulatorArm64`, and `linuxX64` targets, no runtime dependencies, and only starter code.

Upstream's Java implementation cannot be compiled as common Kotlin because it depends on four JVM-only facilities:

| Upstream dependency | Used for | Common Kotlin equivalent |
|---|---|---|
| Java serialization (`ObjectInputStream`) | Loading metadata | None |
| Classpath resources | Locating metadata and prefix data | None without a resources library |
| `java.util.regex` | Nearly all matching and formatting | `kotlin.text.Regex`, with per-target engines and syntax |
| `java.util.Locale` | Language selection and country display names | None |

Kotlin's `Regex` is backed by `java.util.regex` on JVM and Android, by the JavaScript engine with the `u` flag on JS, and by Kotlin's own engine on Native and Wasm. Syntax and behavior differ between them, and the JavaScript engine rejects constructs the others accept.

## Goals / Non-Goals

**Goals:**

- All algorithms and data live in common Kotlin; platform source sets stay empty unless a measured need appears.
- Results are identical across targets and equivalent to a pinned upstream release.
- Updating to a new upstream release is a version bump plus regeneration, not a manual port.
- Consumers pay only for the data they use.

**Non-Goals:**

- Source or binary compatibility with the Java API.
- Reproducing JVM locale data for country display names.
- Runtime metadata updates or loading metadata from the network.
- WASI, `iosX64`, and other targets not listed in the `platform-portability` spec.
- Reusing upstream's C++ or JavaScript implementations through interop.

## Decisions

### 1. Port the Java implementation, not the C++ or JavaScript one

The Java version is upstream's reference, has the complete feature set (the JavaScript version lacks geocoding, carrier, and time zone mapping), and translates to Kotlin most directly. Its unit tests port alongside it.

*Alternatives considered:* wrapping the C++ library through cinterop or the JavaScript library through JS interop. Both violate the no-third-party-runtime-library requirement and produce per-target behavior.

### 2. Module layout

```
kmpphonenumber/                 core: parsing, validation, formatting, as-you-type,
                                matching, search, short numbers, bundled core metadata
kmpphonenumber-geocoder/        geocoding data + API        --> depends on core
kmpphonenumber-carrier/         carrier data + API          --> depends on core
kmpphonenumber-timezones/       time zone data + API        --> depends on core
build-logic/metadata-generator/ JVM-only, build time; never published as a runtime dependency
```

Prefix-lookup code shared by the three mapping modules lives in core as internal API exposed to sibling modules, avoiding a fourth published artifact. Short number metadata stays in core because upstream ships it there and it is small.

*Alternatives considered:* a single artifact (forces every consumer to ship tens of megabytes of geocoding data); a separately published prefix-mapper artifact (more coordinates to publish for no consumer benefit).

### 3. Metadata is generated Kotlin source, produced at build time from a pinned upstream release

A JVM generator reads upstream's XML metadata and prefix text files at a pinned release tag and emits Kotlin source into the common source set of each module. The pinned version lives in the version catalog and is also emitted as the queryable metadata version.

Data is emitted as compact encoded string constants, split per region (core) or per calling code and language (mapping modules), each behind a lazily initialized accessor so that only data actually used is decoded. Splitting keeps every generated declaration under JVM constant-pool and method-size limits.

Generated sources are produced by a Gradle task and are not committed; the upstream inputs are downloaded by tag and verified by checksum so builds are reproducible.

*Alternatives considered:*
- Binary resource files: common Kotlin has no resource-loading API without adding a library, and JS and Wasm would need asynchronous loading, changing the API shape.
- Reading upstream's Java-serialized files: requires reimplementing Java serialization and still needs a resource loader.
- Committing generated sources: makes every fortnightly metadata bump a very large diff.

### 4. Regular expressions: `kotlin.text.Regex` behind an internal facade, restricted to a verified portable subset

All matching goes through one internal facade offering the operations upstream uses (full match, prefix match, find from an index, group access, replace with group references). The facade uses `kotlin.text.Regex`.

Portability is enforced rather than assumed:

- The generator parses every metadata pattern and fails the build if a pattern uses a construct outside an explicit allow-list (literals, digit classes, character sets, groups, alternation, bounded and unbounded quantifiers). It rewrites patterns into a canonical form valid on every engine, including the escaping the JavaScript `u` flag requires.
- Format replacement templates (`$1 $2`) are parsed by the facade and applied manually, not passed to engine-specific replacement syntax.
- Hand-written patterns (viable-number, extensions, the text matcher) are written once in the portable subset. Where upstream relies on Java-only classes such as `\p{Nd}` or possessive quantifiers, the port uses explicit, generated character ranges or equivalent portable constructs.
- A conformance suite runs every metadata pattern and every hand-written pattern against shared inputs on every target. This is the first implementation milestone, because its outcome is the main feasibility risk.

**Outcome of the conformance milestone (confirmed):** `kotlin.text.Regex` behind the facade is kept; no purpose-built matcher is needed. Evidence, all from the test suite rather than one-off runs:

- Every distinct pattern in upstream's phone, short number, alternate format, and test metadata (about 4,000 patterns, over 19,000 recorded cases) gives the same full-match result, prefix-match end, and capture groups as `java.util.regex` on JVM, Android (host), iOS simulator, JavaScript (Node.js and Chrome), and WebAssembly (Chrome). Every format template expands identically.
- Upstream's metadata uses an even smaller subset than the allow-list: digits, `\d`, digit classes, groups, `|`, `?`, `{n}`, `{n,m}`, `$`, and `~` in one international prefix. The generator enforces this.
- The hand-written patterns (viable number, extensions including non-ASCII forms, the as-you-type helpers, and the text matcher) pass their own portability tests on the same targets, and upstream's complete unit tests pass there too.
- Three places needed portable rewrites, each covered by tests: whole-input matching uses an explicit end-of-input assertion because platform `matchEntire` implementations and `$` differ; `\d` is rewritten to `[0-9]`; and `\p{...}` classes are replaced by a generated digit table and by character-category checks in code.
- Linux x64 uses the same Kotlin/Native regex engine as iOS. It compiles and links here but can only be executed in CI.

*Alternative considered:* a small purpose-built matcher in common Kotlin. It guarantees identical behavior everywhere but is substantially more code to write and verify. It remains the fallback, scoped to metadata patterns only, if the conformance suite finds divergences that canonicalization cannot remove; the facade exists so that swap does not touch callers.

### 5. Idiomatic API shape

- `PhoneNumber` is an immutable data class; upstream's mutable builder-style proto class is not reproduced.
- Entry points are ordinary classes with a shared default instance, not mandatory singletons, so tests can supply alternate metadata.
- Parsing offers a throwing form and a form returning a sealed result with a typed failure reason.
- Absent values are `null` or empty collections, not sentinel strings; the unknown time zone is a typed result.
- Text search returns a `Sequence` of matches.
- Regions are accepted as CLDR region code strings, as upstream does, to keep data-driven region sets open-ended. Formats, number types, leniency, match grades, and costs are enums.
- British spellings in upstream identifiers ("dialling", "diallable") become American spellings.

Every upstream public operation maps to exactly one operation here; a mapping table is maintained in the documentation as the parity checklist.

### 6. Languages are tags; country names are bundled

Mapping APIs take a small library-defined language tag value (language, optional script, optional region) parseable from a BCP 47 string. No platform locale type appears in the common API.

Country display names, which upstream obtains from `Locale.getDisplayCountry`, come from a generated table derived from a pinned CLDR release, restricted to the languages for which upstream ships geocoding data, with English as the fallback. The table ships in the geocoder module.

*Alternative considered:* `expect`/`actual` access to each platform's locale services. It yields different names per platform and OS version, breaking cross-target consistency, and has no good answer on Linux or Wasm.

### 7. Verification strategy

```
upstream unit tests  --ported-->  commonTest       runs on every target
upstream test metadata ---------> test fixtures    same generator, test variant
Google Java library  --jvmTest only-->  differential tests against real metadata
```

- Upstream's Java unit tests are ported to `commonTest` using upstream's test metadata, so they run on every target.
- JVM-only differential tests depend on Google's library at the same pinned version and compare outputs over every region's example numbers and a generated corpus. This dependency is test-scoped and never published.
- A build check asserts that no published artifact declares a runtime dependency beyond the Kotlin standard library and sibling artifacts.

### 8. Concurrency

All metadata is immutable after decoding. Lazy decoding uses `lazy` with its default synchronized mode, and the compiled-pattern cache is the only shared mutable state; it is guarded with standard-library primitives only. As-you-type formatters are documented as single-thread-confined.

## Risks / Trade-offs

- [Regex engines diverge in ways canonicalization cannot hide] → Conformance suite runs first; the facade allows swapping in a purpose-built matcher for metadata patterns without touching callers.
- [Generated geocoding sources are large, slowing Native compilation and inflating JS and Wasm bundles] → Separate optional modules, per-language splitting with lazy decoding, and a size and build-time measurement before the mapping modules are finalized. Finer-grained artifacts are possible later without API changes.
- [Core metadata adds to every consumer's binary] → Compact encoding and lazy per-region decoding; measure against upstream's roughly comparable footprint.
- [Country names differ from what a JVM returns] → Explicitly excluded from the parity requirement; the CLDR version is pinned and documented.
- [Upstream changes algorithms, not just metadata, in a release] → Differential tests fail on the version bump and identify the affected behavior; upstream announces such changes to porters.
- [Upstream adds a metadata pattern outside the allow-list] → The generator fails the build with the offending pattern rather than shipping divergent behavior.
- [Fortnightly upstream releases create ongoing maintenance load] → Regeneration is one version change; automating the bump is a follow-up.
- [Kotlin's Native and Wasm regex engine is slower than `java.util.regex`] → Pattern caching, plus length checks before pattern matching as upstream already does; benchmark as part of the conformance milestone.

## Measurements

Taken on an Apple silicon Mac with the pinned releases (libphonenumber 9.0.46, CLDR 49.1.0).

| Module | Generated source | JVM jar | JS klib | Wasm klib | Android AAR | iOS klib (unpacked) |
|---|---|---|---|---|---|---|
| core | 0.45 MB, 543 files | 586 KB | 498 KB | 498 KB | 388 KB | 3.2 MB |
| geocoder | 9.2 MB, 287 files | 2,046 KB | 1,999 KB | 2,000 KB | 1,951 KB | 9.7 MB |
| carrier | 1.2 MB, 231 files | 261 KB | 229 KB | 229 KB | 204 KB | 1.5 MB |
| timezones | 48 KB, 1 file | 28 KB | 28 KB | 28 KB | 27 KB | 0.1 MB |

Compiling the geocoder's generated data takes a few seconds per target, including Kotlin/Native, and its test binaries link and run on every target. The size concern that motivated the option of per-language geocoder artifacts did not materialize, so that split is not needed now.

## Migration Plan

Nothing has been published, so there is no consumer migration. The template API is deleted in the same change that introduces the first real API. The placeholder publishing metadata must be completed before the first release; until then, artifacts are consumed from the local Maven repository only.

## Open Questions

- Whether geocoding data should later be split into per-language artifacts. The module boundary and lazy loading make this possible without API changes, so it can wait for size measurements.
- Whether to automate upstream version bumps with a scheduled workflow. This does not affect the library's design.
- Which additional targets (for example `iosX64`, `macosArm64`, `mingwX64`) to add after the first release. Common-only code makes these additive.
