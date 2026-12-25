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
- **The compiler does not flag a C number that changes size between the Native platforms**, like
  `mode_t`, with 16 bits on Apple and 32 on Linux. Kotlin marks these numbers with `UnsafeNumber`,
  which the conventions opt into. In a source set that several targets share, pass them through
  `convert()` rather than a fixed size like `toUShort()`.
- **A library that runs inside Gradle needs the API version of the Kotlin of Gradle.** Gradle loads
  its own standard library first, 2.4.21 with Gradle 9.9. With API version 2.5, the library may call
  a member that the standard library 2.5 adds to an existing class, and fail with
  `NoSuchMethodError`. Such a module applies `gradle-runtime` in place of `jvm`, and names the
  Kotlin of the oldest Gradle it supports as `gradle-kotlin` in the catalog.
- **A module with `jvmToolchainDesktop()` publishes the bytecode of `jvm-toolchain-desktop` for the
  JVM.** Its users run it on that Java, and compile for the same JVM target to call its inline
  functions, since Kotlin does not inline bytecode of a newer JVM target. Its Android target keeps
  the version of `jvm-toolchain-default`.

## Browser tests

- **A workflow that tests the browsers on Linux only leaves Safari out.** WebKit runs on a Mac only,
  since it needs system packages on Linux that the Kotlin plugin does not install. Run
  `jsBrowserTest` and `wasmJsBrowserTest` in the macOS job too.
- **A test that hangs hides the tests after it.** The time of an engine covers all of its tests.
  When it runs out, Gradle names the test that was running, skips the rest and goes on with the next
  engine.
- **A test can be in the report twice, passed and then failed.** An error came once it was over,
  like the one of a timer or of a worker that a test starts. The conventions report it on the last
  test that ran, in Node.js too. Kotlin would drop it, together with the tests that follow. Wait in
  the test for what it starts, or handle the error there.
- **A test can fail for an error that an earlier one left behind**, when the error comes while it
  runs. The test after it may fail too, with "done() called multiple times". Look at what the tests
  before them start. On Wasm JS in Node.js, the failure reads "Test running process exited
  unexpectedly".
- **A failed test named `the tests load` stands for all the tests of an engine.** This engine could
  not load them, while the others may pass. The error tells why, like a WebAssembly feature that the
  engine lacks.
- **A module that calls `useKarma` needs a `karma.config.d`.** Without this folder, the Kotlin
  plugin fails with "Duplicate JS browser test framework configuration", since the conventions set
  up the other runner. With it, the call replaces the Karma setup of the conventions and brings
  Mocha back to 2 seconds, so a file of the folder sets the time.
- **A `karma.config.d` that a task writes belongs in the repository.** The conventions look for the
  folder before any task runs. On a fresh clone without it, the first build tests the module in the
  engines, and the next ones with Karma.
- **A module that gives Mocha more than a minute in Karma raises the limit of Karma too.** Karma
  drops a browser that stays silent for 60 seconds, which stops the whole run without telling which
  test hangs. A file in the `karma.config.d` of the module sets both:

  ```js
  config.set({
      browserNoActivityTimeout: 360000,
      client: { mocha: { timeout: 300000 } },
  });
  ```

## API reference

- **A README heading that starts with `Module` or `Package` fails the API reference.** Dokka reads
  `## Modules` as one of its own sections, like `# Package <name>`, and stops, with an error like
  "Unexpected classifier". A comment like `# Package the app` in a code sample does the same. Start
  with another word, as in `## The modules`.
- **Dokka warns "Unsupported annotation value" for an enum entry without its type**, like
  `level = ERROR` in `@Deprecated`. `-Xcontext-sensitive-resolution` allows it, and Dokka does not
  read that option, so the reference shows the annotation without that argument. The build passes,
  since the conventions do not fail on the warnings of Dokka.
- **Dokka warns that a type is unresolved in a public declaration of `javaMain` or `webMain`**, like
  `Duration` or `JsAny`. Dokka analyzes a source set that two platforms share with the wrong
  libraries. The reference shows the type without a link, and the build passes.

## Publication

- **The artifact of a single target, like `example-js` or `example-iosarm64`, does not exist.** Only
  the JVM and Android targets have their own. The others share one Kotlin archive,
  `example-1.0.0.kar.xz`. Maven Central limits the files and the size that a namespace publishes in
  a month, and one artifact per target uses them up. Depend on `example`, and Gradle takes the right
  target from it.
- **The documentation jar of `example-jvm` and `example-android` is empty.** Only the one of
  `example` holds the API reference. Three copies of it would make most of the size of a release,
  which Maven Central limits per month. An IDE still shows the documentation, since it reads the
  sources, which every artifact has.
- **A publication fails with "Kotlin Archive publication is incomplete"** on a machine that can't
  build every target, even to Maven Local. The C interop of an Apple target needs a Mac, for
  example. Publish from macOS. A check that does without the missing targets passes
  `-Pkotlin.allowIncompleteKotlinArchivePublication=true`.
- **A publication fails with "multiple artifacts with the identical extension and classifier"** when
  a module attaches a different file to each target under one classifier, like a `resources` zip for
  JS and another for Wasm. The archive brings both to the same artifact. Put the target in the
  classifier, as in `resources-js`. Targets that share one file need nothing.
- **A build that verifies the signatures of its dependencies refuses the archive before Gradle
  9.10**, which looks for its signature under a wrong name. Record the checksum of the archive in
  the verification file.
- **A tool may not read the archive**, like Kotlin Toolchain before 0.15.0. A module can publish one
  artifact per target again in its build script. The `kotlin.publicationFormat` property has no
  effect, since the convention takes its place.

  ```kotlin
  kotlin {
      @OptIn(ExperimentalKotlinGradlePluginApi::class)
      publishing.publicationFormat.set(KotlinPublicationFormat.LEGACY_MULTIPLE_PUBLICATIONS)
  }
  ```
