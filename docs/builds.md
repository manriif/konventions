# Builds

How Konventions works with the build logic of a project and with included builds.

## Project-specific build logic

A project keeps what only it needs in its own `build-logic` build. Its modules apply those
conventions next to the ones of Konventions.

```kotlin
pluginManagement {
    includeBuild("build-logic")
}
```

The settings plugin can be applied to `build-logic` too. It then gets the repositories, and the
catalog of the folder above. As an included build, it also gets the Gradle Plugin Portal, last, for
the plugins that its build logic depends on.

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

rootProject.name = "build-logic"
```

A convention of the project reads the `konventions` block of the settings through the
`KonventionsOfBuild` extension of its project.

## Included builds

An included build takes the `konventions` block of the build that includes it, unless it declares
its own. A build with no catalog takes the one of the folder above. This is how the builds of one
repository share their settings and their catalog.

`./gradlew build` leaves the tests and the API check of an included build out, without a word, since
Gradle only runs the tasks of the main build. The root build script adds them to its own `check`,
with one line for each project of the included build.

```kotlin
tasks.named("check") {
    dependsOn(gradle.includedBuild("example-gradle-plugin").task(":check"))
}
```

Any other task needs its path, as in `./gradlew :example-gradle-plugin:updateKotlinAbi`.

Maven Central counts each upload as a release, so the builds of a repository share one. Name them
all in the command that publishes. The included builds then add their publications to the upload of
the main build.

```shell
# Everything, in one upload
./gradlew publishToMavenCentral :example-gradle-plugin:publishToMavenCentral

# The included build alone, in an upload of the root project
./gradlew :publishToMavenCentral :example-gradle-plugin:publishToMavenCentral
```

An included build uploads nothing by itself, so a command without the main build fails. The root
project has the task of the second command when it applies `root`, or when it is a module that
publishes.

The API reference of the root can gather the modules of a build that the settings include outside
`pluginManagement`. The root build script names them by their coordinates in the catalog, like
`dokka(libs.example.annotations)`, and Gradle substitutes the projects of the included build. An
included build writes no `docs/api` of its own. Its links to GitHub start from the root of the
repository, which is the folder of the outermost build. An included build that runs alone starts
them from its own folder, so they miss that folder.
