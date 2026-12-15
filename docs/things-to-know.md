# Things to know

What can surprise a build on Konventions, grouped by where it shows. The README tells how to set
the build up.

## Settings

- **An included build that runs alone needs its own `konventions` block.** Without a build that
  includes it, it has no block to take, as [Builds](builds.md#included-builds) tells.
- **A project can't be named like a member of a Gradle dependency**, such as `group`, `name`,
  `path` or `version`. The settings plugin turns the type-safe project accessors on, and Gradle
  fails to generate them for such a name.
- **A folder that holds projects can't be a project itself.** The project of the folder takes a
  name like `a-b`, while its children keep the folder in their paths, like `:a:b:a-b-c`. Gradle
  does not fail. Depending on the order, it gives two projects the folder `a/b`, or leaves a child
  under the old path of its parent. Put the code of such a folder in a project of its own, like
  `a/b/core`.

## Build scripts

- **The build fails when the root does not declare the Kotlin and Android plugins.** The
  conventions use their classes without bringing them. The root build script declares them with
  `apply false`, as in [Getting started](../README.md#root-project).
- **Gradle fails with "the plugin is already on the classpath with an unknown version"** when a
  module applies a convention that the root does not declare. The root build script declares each
  convention that a module applies, like `internal`, with `apply false`.

## Kotlin

- **Progressive mode is off.** It fails the build when the language version is older than the
  compiler.
- **`checkKotlinAbi` fails in a published module whose dump comes from Kotlin 2.4.** Kotlin 2.5
  does not support `macosX64`, `tvosX64`, `watchosX64` and `watchosArm32`, so `appleTargets()`
  does not add them, and the klib dump lists the targets of the module. `updateKotlinAbi` records
  the change. The next release of the module ships without these targets.
- **A workflow that names `wasmWasiNodeTest` fails on an unknown task.** `wasmWasiTargets()` runs
  the tests in wasmtime, so the Kotlin plugin names the task `wasmWasiWasmtimeTest`. Name
  `wasmWasiTest` instead, which runs them whatever the runtime.
- **A library that runs inside Gradle needs the API version of the Kotlin of Gradle.** Gradle loads
  its own standard library first, 2.4.21 with Gradle 9.9. With API version 2.5, the library may call
  a member that the standard library 2.5 adds to an existing class, and fail with
  `NoSuchMethodError`. Such a module applies `gradle-runtime` in place of `jvm`, and names the
  Kotlin of the oldest Gradle it supports as `gradle-kotlin` in the catalog.
- **A module with `jvmToolchainDesktop()` publishes the bytecode of `jvm-toolchain-desktop` for the
  JVM.** Its users run it on that Java, and compile for the same JVM target to call its inline
  functions, since Kotlin does not inline bytecode of a newer JVM target. Its Android target keeps
  the version of `jvm-toolchain-default`.

## API reference

- **Dokka warns "Unsupported annotation value" for an enum entry without its type**, like
  `level = ERROR` in `@Deprecated`. `-Xcontext-sensitive-resolution` allows it, and Dokka does not
  read that option, so the reference shows the annotation without that argument. The build passes,
  since the conventions do not fail on the warnings of Dokka.
- **Dokka warns that a type is unresolved in a public declaration of `javaMain` or `webMain`**, like
  `Duration` or `JsAny`. Dokka analyzes a source set that two platforms share with the wrong
  libraries. The reference shows the type without a link, and the build passes.
