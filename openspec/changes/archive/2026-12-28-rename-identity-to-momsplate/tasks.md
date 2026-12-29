# Tasks

## 1. Rename source and generated packages

- [x] 1.1 Rename package declarations, imports, and corresponding source directories across all four modules and their tests, preserving suffixes; search active sources to verify there are no unintended old-prefix references.
- [x] 1.2 Rename build-logic packages, plugin implementation-class registrations, build-script imports, generator constants, and emitted imports; verify `./gradlew -p build-logic test` passes.
- [x] 1.3 Update generated package configuration in module build scripts and regenerate main and test sources from clean outputs; verify their package names and imports use the new prefix and compile with their consumers.
- [x] 1.4 Update consumer-facing tests for representative core, geocoder, carrier, and time zone imports; run the affected JVM tests and verify no legacy compatibility packages are included.

## 2. Rename publication and Android identity

- [x] 2.1 Update each module's Maven group and Android namespace, retaining artifact IDs and suffixes; inspect generated publication coordinates and Android configuration for all four modules.
- [x] 2.2 Verify freshly generated POMs and Gradle module metadata use the new group and each optional module's core dependency points to it; run `./gradlew verifyRuntimeDependencies`.
- [x] 2.3 Update README coordinates, examples, and migration guidance for both former prefixes; verify the examples match the new API and publications.

## 3. Integration verification

- [x] 3.1 Run the existing available target checks: `jvmTest`, `testAndroidHostTest`, `jsTest`, `wasmJsTest`, `linuxX64Test`, `iosSimulatorArm64Test`, and `compileKotlinIosArm64`; record checks requiring another host or missing tooling for CI.
  - JVM, Android host, JS Node and browser, Wasm browser, and iOS simulator tests passed, as did iOS device compilation. Linux x64 tests require a Linux host and remain for CI.
- [x] 3.2 Inspect fresh artifacts or compile a consumer against locally published modules to verify imports, coordinates, optional-module core dependencies, and absence of legacy packages and publications.
- [x] 3.3 Search active source, generator, configuration, and current documentation for unintended old-prefix references; distinguish migration guidance and historical records.

## Workflow follow-up

- Reconcile the overlapping unsynced `rename-base-package` delta before syncing or archiving either change, preserving this change's new identity in the main specification.
- Verify ownership of the new Maven Central namespace and publishing credentials before a future release.
