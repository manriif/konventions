/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package konventions

import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.plugins.UnknownPluginException
import org.gradle.api.provider.Property
import org.gradle.api.provider.Provider
import org.gradle.kotlin.dsl.getByType
import org.jetbrains.kotlin.gradle.plugin.getKotlinPluginVersion
import java.io.File
import kotlin.reflect.KProperty1

///////////////////////////////////////////////////////////////////////////
// Developer
///////////////////////////////////////////////////////////////////////////

/**
 * The GitHub account of the developer. It names the group and the URLs of every project.
 */
internal const val DEVELOPER_ID = "manriif"

/**
 * The name of the developer, in the POMs and in the footer of the API reference.
 */
internal const val DEVELOPER_NAME = "Maanrifa Bacar Ali"

private const val GITHUB_PATH = "github.com/$DEVELOPER_ID"

/**
 * The GitHub page of the developer.
 */
internal const val DEVELOPER_URL = "https://$GITHUB_PATH"

///////////////////////////////////////////////////////////////////////////
// Project
///////////////////////////////////////////////////////////////////////////

/**
 * What the settings say about the project.
 */
internal val Project.shared: KonventionsOfBuild
    get() = extensions.getByType()

/**
 * The `local` block of the module. Gradle generates no accessor for it inside the conventions.
 */
internal val Project.local: LocalExtension
    get() = extensions.getByType()

/**
 * The repository of the project on GitHub, like `github.com/manriif/konventions`.
 */
internal val Project.repositoryPath: Provider<String>
    get() = shared.repository.map { "$GITHUB_PATH/$it" }

/**
 * The URL of the repository of the project on GitHub.
 */
internal val Project.repositoryUrl: Provider<String>
    get() = shared.repository.map { "$DEVELOPER_URL/$it" }

/**
 * The path of [file] from the root of the repository, like `example/src`, as the URLs of GitHub
 * take it.
 */
internal fun Project.pathInRepository(file: File): Provider<String> =
    shared.repositoryDirectory.map { file.relativeTo(it.asFile).invariantSeparatorsPath }

/**
 * The version of the Kotlin plugin of the build, without its patch.
 */
internal val Project.kotlinPluginVersion: KotlinVersion
    get() {
        val (major, minor) = getKotlinPluginVersion().split('.', '-').take(2).map(String::toInt)
        return KotlinVersion(major, minor)
    }

/**
 * Reads the version named [alias] in the `libs` catalog of the build.
 *
 * The conventions are compiled without that catalog, so its typed accessors are out of reach.
 *
 * @param purpose What the version is for, added to the message when the catalog lacks it.
 * @throws GradleException When the catalog has no version named [alias].
 */
internal fun Project.catalogVersion(alias: String, purpose: String? = null): String {
    val version = extensions.getByType<VersionCatalogsExtension>().named("libs").findVersion(alias)
    val message = listOfNotNull("The catalog has no version named `$alias`", purpose)

    return version
        .orElseThrow { GradleException(message.joinToString(", ")) }
        .requiredVersion
}

/**
 * Reads a property of the `local` block that the module script must set.
 *
 * @throws GradleException When the value is queried and the module script didn't set it.
 */
internal fun Project.requiredLocal(
    property: KProperty1<LocalExtension, Property<String>>,
): Provider<String> {
    val message = "The build script of `$path` sets no `local.${property.name}`"
    return property.get(local).orElse(provider { throw GradleException(message) })
}

/**
 * Applies the plugin [id], which the build declares without the conventions bringing it.
 *
 * @throws GradleException When the build has no such plugin.
 */
internal fun Project.applyDeclaredPlugin(id: String) {
    try {
        pluginManager.apply(id)
    } catch (exception: UnknownPluginException) {
        throw GradleException("The build has no `$id` plugin. ${declaration(id)}", exception)
    }
}

/**
 * Applies the Kotlin plugin [id], which the build declares without the conventions bringing it.
 *
 * @throws GradleException When the build has no such plugin, or one older than Kotlin 2.5.
 */
internal fun Project.applyKotlinPlugin(id: String) {
    applyDeclaredPlugin(id)

    if (kotlinPluginVersion < KotlinVersion(2, 5)) {
        val version = getKotlinPluginVersion()
        val origin = if (pluginManager.hasPlugin(KOTLIN_DSL_PLUGIN)) ", from `kotlin-dsl`" else ""
        val message = "The Kotlin plugin of the build is $version$origin, older than 2.5"
        throw GradleException("$message. ${declaration(id)}")
    }
}

private fun declaration(id: String): String =
    "Declare `$id` in the root build script, with `apply false` in a build with several projects"
