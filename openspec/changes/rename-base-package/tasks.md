# Tasks

## 1. Rename source and generated packages

- [x] 1.1 Rename package declarations, imports, and matching source directories across the four modules and their tests, preserving suffixes; verify no active library source refers to the former package.
- [x] 1.2 Rename build-logic packages, Gradle plugin implementation-class registrations, and module build-script imports; update generated package constants and emitted imports, and verify `./gradlew -p build-logic test` passes.
- [x] 1.3 Update generated package configuration in the module build scripts and regenerate main and test sources from clean outputs; verify generated sources use the new prefix and compile with their consumers.
- [x] 1.4 Update or add focused consumer-facing tests importing representative core, geocoder, carrier, and time zone APIs under the new packages; verify the relevant JVM tests pass and old compatibility packages are absent.

## 2. Rename publication and Android identity

- [x] 2.1 Update each module's Maven group and Android namespace, retaining artifact IDs and module suffixes; verify the generated publication coordinates and Android configuration for all four modules.
- [x] 2.2 Verify freshly generated Gradle module metadata and POMs for all four modules use the new group and that each optional module's core dependency resolves to the new group; run `./gradlew verifyRuntimeDependencies`.
- [x] 2.3 Update README dependency coordinates and affected examples, and document the breaking import and coordinate migration and recompilation requirement; verify examples and coordinates agree with the resulting publications.

## 3. Integration verification

- [x] 3.1 Run the available existing target tests and clean generation, including `jvmTest`, `testAndroidHostTest`, `jsTest`, `wasmJsTest`, `linuxX64Test`, `iosSimulatorArm64Test`, and `compileKotlinIosArm64` on appropriate hosts; record any checks requiring CI or unavailable tooling.
  - JVM, Android host, JS Node, and iOS simulator tests passed, as did iOS device compilation. JS and Wasm browser tests require Chrome, which is not installed; Linux x64 tests require a Linux host. Run those checks in CI.
- [x] 3.2 Inspect fresh artifacts or compile a consumer against locally published modules to verify the new imports and coordinates, optional-module core dependencies, and absence of old compatibility packages or publications.
- [x] 3.3 Search active source, generator, configuration, and current documentation for unintended old-prefix references, distinguishing explicit migration guidance and historical records; verify no unintended references remain.
