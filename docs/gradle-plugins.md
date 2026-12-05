# Gradle plugins

A module that publishes Gradle plugins to the Gradle Plugin Portal applies the Plugin Publish
plugin, 2.2.1 or later, next to the conventions.

```kotlin
plugins {
    `kotlin-dsl`
    alias(libs.plugins.gradle.pluginPublish)
    alias(konventionsLibs.plugins.common)
    alias(konventionsLibs.plugins.jvm)
}

local {
    name = "Example"
    description = "An example Gradle plugin."
    tags = setOf("example")
}
```

The `publish` convention then fills the details that the Portal asks for:

- The website and the VCS URL are the GitHub repository.
- Each plugin takes its display name, its description and its tags from `local`, unless it sets
  its own.
- Each plugin declares that it supports the configuration cache and Isolated Projects.

In a build with several projects, the root declares the Plugin Publish plugin with `apply false`,
like the Kotlin plugin. The conventions use its classes without bringing it.

`./gradlew publishPlugins` publishes the plugins to the Portal, next to `publishToMavenCentral`.

`kotlin-dsl` alone applies the Kotlin plugin of Gradle, 2.4.21 with Gradle 9.9, older than the 2.5
that `jvm` requires. So the build declares the Kotlin JVM plugin, like any build on Konventions: in
the root build script with `apply false`, or next to `kotlin-dsl` in a build with a single project.

A module built with `kotlin-dsl` keeps the language and API version that `kotlin-dsl` sets, 2.2 with
Gradle 9.9. Kotlin 2.5 deprecates that version, and warnings are errors, so `jvm` turns off the
version warnings of such a module. Gradle and the Kotlin plugin still print a warning each in a
build that compiles such a module, since `kotlin-dsl` expects the Kotlin that Gradle runs.
