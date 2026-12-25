# Konventions

![Stability](https://img.shields.io/badge/stability-experimental-orange.svg)
[![License](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)
[![Maven Central](https://img.shields.io/maven-central/v/io.github.manriif.konventions/konventions-settings?label=Maven%20Central&logo=apache-maven&color=teal)](https://central.sonatype.com/artifact/io.github.manriif.konventions/konventions-settings)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.5%2B-purple.svg?logo=kotlin&logoColor=white)](https://kotlinlang.org)

The Gradle conventions of the Kotlin libraries of [manriif](https://github.com/manriif):
repositories, compilation, targets, source sets, API reference and publication.

```kotlin
plugins {
    alias(libs.plugins.android.multiplatformLibrary)
    alias(konventionsLibs.plugins.common)
    alias(konventionsLibs.plugins.kmp)
}

local {
    name = "Example"
    description = "An example library."
    namespace = "example"
}

kotlin {
    allTargets()
}
```

> [!NOTE]
> Konventions is personal. It names manriif as the developer of every POM, and uses his GitHub
> account in every group and URL. It is not meant for other developers.

## Table of contents

- [Why Konventions](#why-konventions)
- [Conventions](#conventions)
- [Requirements](#requirements)
- [Getting started](#getting-started)
- [Usage](#usage)
- [Project state](#project-state)
- [Modules](#modules)
- [Documentation](#documentation)
- [License](#license)

## Why Konventions

Each project of manriif used to copy the same `build-logic` folder, and the copies drifted apart.
They also read their project information from `gradle.properties`, which an included build does
not inherit. Konventions keeps the shared build logic in one place. Each project only describes
itself, in its settings and in its modules.

## Conventions

| Plugin                                   | What it does                                                                                                                                                                                                  |
|------------------------------------------|---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `io.github.manriif.konventions`          | The settings plugin. Declares the repositories, with the Node.js, Yarn, V8, Binaryen and wasmtime distributions that the Kotlin plugin downloads. Applies the Java toolchain resolver, and turns on the type-safe project accessors. Gives the `konventionsLibs` catalog of the conventions, and the `includeProject` and `folder` functions. |
| `io.github.manriif.konventions.local`    | Adds the `local` block, where a module gives its name, its description, the namespace of its Android target and the tags of its Gradle plugins. Sets the group and the version of the module.             |
| `io.github.manriif.konventions.kmp`      | Applies the Kotlin Multiplatform plugin and `local`. Turns on explicit API mode, all warnings as errors, `-Xreturn-value-checker=full`, `-Xcontext-sensitive-resolution` and `-Xexpect-actual-classes`. Sets Kotlin 2.5 as the language and API version, sets the Java toolchain, adds groups of source sets, and adds `kotlin-test` to `commonTest`. Opts every source set into the atomics of the standard library, the Native ones into the C interop, and the JS and Wasm JS ones into the JS interop. Links the JS tests without the cache of Kotlin, which can leave tests out. Keeps the Kotlin plugin from declaring the Node.js, Yarn, V8, Binaryen and wasmtime distributions in the module, since the settings declare them. Publishes the targets other than the JVM and Android in one Kotlin archive. |
| `io.github.manriif.konventions.jvm`      | Applies the Kotlin JVM plugin, with the compiler options and the Java toolchain of `kmp`. Adds `kotlin-test` to the tests, and runs them on the JUnit Platform. Turns off the version warnings of a module with `kotlin-dsl`.                                                                                    |
| `io.github.manriif.konventions.gradle-runtime` | Applies `jvm`, with the language and API version of the oldest Gradle that runs the module, for a library that runs inside Gradle. |
| `io.github.manriif.konventions.publish`  | Publishes to Maven Central with the vanniktech plugin, in one upload for all the builds of the repository. Signs the publications and fills the POM. Gives the API reference to the root artifact of a module only.                                                      |
| `io.github.manriif.konventions.dokka`    | Configures the API reference, with the `README.md` of the module as its first page, generated sources included. In the root project, writes it to `docs/api/<version>`, except in an included build. |
| `io.github.manriif.konventions.internal` | Applies `dokka` and `publish`, for a published module that only the other modules of the project use. Records no API. |
| `io.github.manriif.konventions.common`   | Applies `internal`. With `kmp` or `jvm`, checks the public API against the dump committed in the module. |
| `io.github.manriif.konventions.root`     | Applies `dokka`, for the root project of a build with several projects. Uploads the publications of the included builds to Maven Central. Keeps the Kotlin plugin from declaring the Node.js, Yarn, V8, Binaryen and wasmtime distributions in the root project, where it sets up Node.js and Yarn for the whole build. |
| `io.github.manriif.konventions.benchmark` | Applies `kmp` and the kotlinx-benchmark plugin, for a module of benchmarks. Adds the JVM target, its benchmarks, those of the native target of the machine and the runtime of kotlinx-benchmark. Turns off explicit API mode. |

A public module applies `common` next to `kmp` or `jvm`. A published module that only the other
modules of the project use applies `internal` instead, since its public declarations are not the
API of the library. A module with tests only applies `kmp` or `jvm` alone. It is not published
and records no API. A library that runs inside Gradle applies `gradle-runtime` in place of `jvm`.

## Requirements

- Kotlin 2.5 or later.
- Gradle 9.9 or later.
- The Android Gradle plugin 9 or later, for a module with the Android target.

Konventions does not bring the Kotlin, Android and kotlinx-benchmark plugins. Each build applies
its own, at the versions it chooses.

## Getting started

### Settings

Konventions is on Maven Central. The Gradle Plugin Portal stays for the toolchain resolver, which
the settings plugin depends on.

```kotlin
pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
    }
}

plugins {
    id("io.github.manriif.konventions") version "0.0.13"
}

rootProject.name = "example-project"

konventions {
    repository = "example"
    inceptionYear = 2026
    license = Mit
}

includeProject("example")
```

`repository` is the name of the GitHub repository. The group of the modules is
`io.github.manriif.<repository>`, and the POM and the source links point to the repository.

### Catalog

The conventions read these versions from the `libs` catalog of the build.

| Version                 | Use                                                                                               |
|-------------------------|---------------------------------------------------------------------------------------------------|
| `<repository>`          | The version of the modules, like `example = "0.0.1"`.                                             |
| `jvm-toolchain-default` | The Java toolchain of the Kotlin compilations.                                                    |
| `jvm-toolchain-desktop` | The Java toolchain of the JVM target with `jvmToolchainDesktop()`, like `"22"`.                   |
| `android-sdk-compile`   | The compile SDK of the Android target.                                                            |
| `android-sdk-min`       | The minimum SDK of the Android target.                                                            |
| `gradle-kotlin`         | The Kotlin of the oldest Gradle that runs a `gradle-runtime` module, like `"2.4"` for Gradle 9.7. |

### Root project

The root build script declares the Kotlin and Android plugins and the conventions that the modules
apply. It applies `root`, and gathers the API reference of the modules.

```kotlin
plugins {
    alias(libs.plugins.android.multiplatformLibrary) apply false
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(konventionsLibs.plugins.common) apply false
    alias(konventionsLibs.plugins.kmp) apply false
    alias(konventionsLibs.plugins.root)
}

local {
    name = "Example"
}

dependencies {
    dokka(projects.example)
}
```

A build with Kotlin JVM modules only declares the Kotlin JVM plugin instead. A build with a single
project applies the Kotlin plugin in its own `plugins` block, next to the conventions, without
`root`.

### Modules

A module applies its conventions and describes itself in `local`, as in the example at the top of
this page.

## Usage

**Read [Things to know](docs/things-to-know.md) first.** It lists the pitfalls of the settings,
the build scripts and Kotlin.

### Projects

The settings plugin gives `includeProject`, which includes a project from its folders, at any
depth. Unlike `include`, the path takes no leading colon.

```kotlin
includeProject("example")
includeProject("example-extensions", "datetime")
```

The second line includes the project of the `example-extensions/datetime` folder, named
`example-extensions-datetime`. Gradle builds a path from the names, so its path is
`:example-extensions:example-extensions-datetime`. A project named after all its folders keeps a
unique name, and so a unique artifact, when another project ends with the same folder.

`folder` includes the projects of a folder without repeating its name. Folders nest at any depth.

```kotlin
folder("example-extensions") {
    // Same as includeProject("example-extensions", "datetime")
    includeProject("datetime")

    folder("serialization") {
        // Same as includeProject("example-extensions", "serialization", "json")
        includeProject("json")
    }
}
```

### Targets

The target functions extend the `kotlin` block. Each one adds targets and returns them, so that a
module can configure them further.

| Function                 | Targets                                                                                  |
|--------------------------|------------------------------------------------------------------------------------------|
| `allTargets()`           | All of the targets below, Wasm WASI included.                                            |
| `nativeTargets()`        | Android Native, Apple, Linux and Windows.                                                |
| `webTargets()`           | JS and Wasm JS.                                                                          |
| `androidJvmTargets()`    | Android. The module applies `com.android.kotlin.multiplatform.library`.                  |
| `androidNativeTargets()` | `androidNativeArm32`, `androidNativeArm64`, `androidNativeX86` and `androidNativeX64`.   |
| `appleTargets()`         | macOS, iOS, tvOS and watchOS.                                                            |
| `jsTargets()`            | JS.                                                                                      |
| `jvmTargets()`           | JVM.                                                                                     |
| `linuxTargets()`         | `linuxX64` and `linuxArm64`.                                                             |
| `wasmJsTargets()`        | Wasm JS.                                                                                 |
| `wasmWasiTargets()`      | Wasm WASI.                                                                               |
| `windowsTargets()`       | `mingwX64`.                                                                              |

`webTargets()` leaves Wasm WASI out, since many libraries do not support it. Flags leave out the
targets that a dependency does not support.

```kotlin
kotlin {
    allTargets(wasmWasi = false, windows = false)
}
```

JS and Wasm JS run in a browser and in Node.js. The `browser` and `node` flags of `allTargets()`
and `webTargets()` choose one of them. Wasm WASI runs in wasmtime.

In Node.js, Mocha gives a test 30 seconds instead of 2, since a test that takes milliseconds alone
can take seconds while a parallel build keeps the machine busy. A module that needs more sets its
own time, with `useMocha { timeout = ... }`.

A module whose JVM code needs a newer Java than Android, like for the foreign function API of
Java 22, calls `jvmToolchainDesktop()`. It compiles and tests the JVM target, its Java sources
included, with the JDK of `jvm-toolchain-desktop`, and keeps the other targets on
`jvm-toolchain-default`.

### Browser tests

The browser tests of JS and Wasm JS run in Chromium and Firefox, and on a Mac in WebKit too, the
engine of Safari. They use the runner that Kotlin builds on Playwright and marks as experimental.
It downloads the engines the first time, and they take about 1.1 GB on a Mac. An engine has 5
minutes for all the tests of a target, and a single test may take as long.

A module changes this with the `test` block of the Kotlin plugin. The engines that it names replace
the default ones.

```kotlin
import org.jetbrains.kotlin.gradle.ExperimentalJsTestDsl
import kotlin.time.Duration.Companion.minutes

kotlin {
    webTargets()

    js {
        browser {
            @OptIn(ExperimentalJsTestDsl::class)
            test {
                timeout = 10.minutes // For one test, and for all the tests of an engine
                chromium()
                webkit()
            }
        }
    }
}
```

The tests find the test resources of the module in the `kotlin` folder, next to their page. The
file `src/webTest/resources/worker/worker.mjs` is at the URL `kotlin/worker/worker.mjs`, so that a
test can start a real worker.

A module with a `karma.config.d` or a `webpack.config.d` folder is tested with Karma instead, the
only runner that reads them. Karma runs in the Chrome of the machine, and gives a test 30 seconds.
[Things to know](docs/things-to-know.md#browser-tests) has the pitfalls of both.

### Source sets

The `kmp` convention adds groups to the default hierarchy of Kotlin, which already has `native`,
`apple`, `ios`, `linux`, `web` and the other families. Each group gives a source set like
`concurrentMain` and `concurrentTest`.

| Group           | Targets                              |
|-----------------|--------------------------------------|
| `java`          | JVM and Android.                     |
| `concurrent`    | `java` and Native.                   |
| `nonConcurrent` | JS, Wasm JS and Wasm WASI.           |
| `nonAndroid`    | Every target but Android.            |
| `nonJava`       | Native, JS, Wasm JS and Wasm WASI.   |
| `nonWasi`       | Every target but Wasm WASI.          |
| `nonWeb`        | Every target but JS and Wasm JS.     |
| `unix`          | The Native targets but Windows.      |

A module adds its own groups by extending this hierarchy, `KonventionsHierarchy`. A group like
`native` keeps its targets in the extension. A template of its own would see it empty.

```kotlin
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi

kotlin {
    @OptIn(ExperimentalKotlinGradlePluginApi::class)
    applyHierarchyTemplate(KonventionsHierarchy) {
        common {
            group("nonAndroid") {
                group("jvmNative") {
                    withJvm()
                    group("native")
                }
            }
        }
    }
}
```

A project that wants none of these groups sets `kotlin.mpp.applyDefaultHierarchyTemplate=false` in
its `gradle.properties`, then applies its own template. That property also turns off the default
hierarchy of Kotlin.

A source set that only Native targets compile opts into `ExperimentalForeignApi`, `BetaInteropApi`
and `UnsafeNumber` of `kotlinx.cinterop`, and into `kotlin.experimental.ExperimentalNativeApi`. One
that only JS and Wasm JS compile opts into `kotlin.js.ExperimentalWasmJsInterop`. A source set that
other targets compile too, like `nonJava`, gets none of them, since those targets lack the markers.
Every source set opts into the atomics of the standard library, with
`kotlin.concurrent.atomics.ExperimentalAtomicApi`.

### API reference

The `README.md` of a module, when it has one, becomes the first page of its reference. Its first
title gives way to the name of the module. Its relative links and anchors point to the repository
on GitHub, since Dokka reads other links as declarations. The root project gathers the modules it
depends on and writes them to `docs/api/<version>`, one folder per version.

```shell
./gradlew :dokkaGenerate
```

The reference documents the generated sources too, since their public declarations ship in the
artifacts like the others.

### Benchmarks

A module of benchmarks applies `benchmark`. The root declares the kotlinx-benchmark plugin with
`apply false`, like the Kotlin plugin, and the runtime of kotlinx-benchmark follows its version.

```kotlin
plugins {
    alias(konventionsLibs.plugins.benchmark)
}

benchmark {
    configurations.configureEach {
        warmups = 3
        iterations = 5
        iterationTime = 2
        iterationTimeUnit = "s"
    }
}
```

The module sets how its benchmarks measure, since that differs from one project to another.
`./gradlew jvmBenchmark` runs them all, and `./gradlew jvmOnlyBenchmark -Pbenchmark=MapBenchmark`
runs those whose name matches the pattern, like the ones of a class. Each run writes its report to
a folder of its own, under `build/reports/benchmarks`, which `clean` deletes.

kotlinx-benchmark runs on the Java toolchain of the module, which `jvmToolchainDesktop()` leaves
alone. A module that measures code of a newer Java sets the toolchain itself, with
`jvmToolchain(libs.versions.jvm.toolchain.desktop.get().toInt())`.

When the module declares native targets, the native target of the machine runs the benchmarks of
`commonMain` too, like `macosArm64Benchmark` on a Mac. The benchmarks of `jvmMain` stay on the JVM.
On Native, kotlinx-benchmark measures a single thread, so a benchmark with several threads needs a
program of its own. Explicit API mode is off, since kotlinx-benchmark writes its native runner
without visibility, and benchmarks have no API.

### Compatibility

Two settings keep a release from breaking the code of its users.

- The public API of a public module is recorded in its `api` folder. The build fails when the
  code no longer matches it. After an intended change, run `./gradlew updateKotlinAbi` and commit
  the new dump, so that the change shows in the review.
- The libraries are compiled with Kotlin 2.5 as the language and API version. A newer Kotlin in
  the build keeps their metadata at 2.5, and keeps them from calling a newer API of the standard
  library.

The Kotlin of the build still sets the oldest Kotlin that a project can use the libraries from. On
the JVM and Android, it is the version before, since Kotlin reads the metadata of the next version.
On Native, JS and Wasm, it is the same version. A klib holds the ABI version of the Kotlin that
built it, whatever the language version, and an older Kotlin refuses it.
[Things to know](docs/things-to-know.md#kotlin) tells what a library that runs inside Gradle needs.

## Project state

Konventions is experimental, and its conventions may change before version 1.0.

## Modules

| Module                                         | Description                                          |
|------------------------------------------------|------------------------------------------------------|
| [`konventions-settings`](konventions-settings) | The settings plugin.                                 |
| [`konventions-plugins`](konventions-plugins)   | The project conventions and the target functions.   |

## Documentation

- [Things to know](docs/things-to-know.md): the pitfalls of a build on Konventions.
- [Builds](docs/builds.md): the build logic of a project, and included builds.
- [Gradle plugins](docs/gradle-plugins.md): publishing Gradle plugins to the Gradle Plugin Portal.

## License

Konventions is released under the [MIT License](LICENSE).
