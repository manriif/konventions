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
@file:Suppress("UnstableApiUsage")

package konventions

import com.vanniktech.maven.publish.MavenPublishBaseExtension
import org.gradle.api.Action
import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.artifacts.repositories.MavenArtifactRepository
import org.gradle.api.flow.BuildWorkResult
import org.gradle.api.flow.FlowAction
import org.gradle.api.flow.FlowParameters
import org.gradle.api.flow.FlowProviders
import org.gradle.api.flow.FlowScope
import org.gradle.api.provider.Property
import org.gradle.api.provider.Provider
import org.gradle.api.publish.PublishingExtension
import org.gradle.api.tasks.Input
import org.gradle.kotlin.dsl.always
import org.gradle.kotlin.dsl.assign
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.getByType
import org.gradle.kotlin.dsl.named
import org.gradle.kotlin.dsl.newInstance
import java.io.File
import java.io.IOException
import javax.inject.Inject

/**
 * The property of the JVM with the folders that the included builds publish to, one per line.
 */
private const val INCLUDED_FOLDERS = "io.github.manriif.konventions.includedFolders"

/**
 * The property of the JVM with the folders that the main build uploads, one per line.
 */
private const val UPLOADED_FOLDERS = "io.github.manriif.konventions.uploadedFolders"

/**
 * Publishes the project to Maven Central, in one upload for all the builds of the repository.
 *
 * The publication plugin 0.37.0 makes one upload per build, and Maven Central counts each as a
 * release. So an included build leaves its publications to the upload of the main build. The root
 * project of the main build calls this too, since the modules of that build may publish nothing.
 */
internal fun Project.publishInOneUpload() {
    extensions.configure<MavenPublishBaseExtension> {
        publishToMavenCentral(automaticRelease = true)
    }

    // A snapshot has none, since it goes straight to a remote repository
    val folder = extensions.getByType<PublishingExtension>().repositories
        .named<MavenArtifactRepository>("mavenCentral")
        .map { it.url }
        .filter { it.scheme == "file" }
        .map { File(it) }

    // An included build is its own main build when the one above does not use Konventions
    if (shared.repositoryDirectory.get().asFile == rootDir) {
        upload(folder)
    } else {
        leaveToMainBuild(folder)
    }
}

// The action of the plugin empties the folder, then asks for its upload
private fun Project.leaveToMainBuild(folder: Provider<File>) {
    tasks.named("prepareMavenCentralPublishing") {
        actions = listOf(
            Action {
                folder.orNull?.run {
                    deleteRecursively()
                    addTo(INCLUDED_FOLDERS)
                }
            },
        )
    }
}

private fun Project.upload(folder: Provider<File>) {
    tasks.named("prepareMavenCentralPublishing") {
        doLast { folder.orNull?.addTo(UPLOADED_FOLDERS) }
    }

    // Only the tasks of a publication ask for these two, and the root project may have none
    tasks.named("publishToMavenCentral") {
        dependsOn("prepareMavenCentralPublishing", "enableAutomaticMavenCentralPublishing")
    }

    val flow = objects.newInstance<FlowServices>()

    flow.scope.always(GatherPublications::class) {
        parameters.result = flow.providers.buildWorkResult
    }
}

///////////////////////////////////////////////////////////////////////////
// End of the build
///////////////////////////////////////////////////////////////////////////

/**
 * The services of Gradle that run an action at the end of the build.
 */
internal interface FlowServices {

    @get:Inject
    val scope: FlowScope

    @get:Inject
    val providers: FlowProviders
}

/**
 * Adds the publications of the included builds to the upload of the main build.
 *
 * Gradle runs it once the tasks of all the builds are done, then closes the build services. The
 * one of the publication plugin makes its upload when it closes. Every project that uploads
 * registers this action, and the first one does the work.
 */
internal abstract class GatherPublications : FlowAction<GatherPublications.Parameters> {

    interface Parameters : FlowParameters {

        @get:Input
        val result: Property<BuildWorkResult>
    }

    override fun execute(parameters: Parameters) {
        val included = takeFolders(INCLUDED_FOLDERS)
        val uploaded = takeFolders(UPLOADED_FOLDERS)

        when {
            included.isEmpty() -> return
            uploaded.isNotEmpty() -> gather(included, uploaded)

            parameters.result.get().failure.isEmpty -> throw GradleException(
                "Nothing uploads the publications of the included builds. " +
                    "Add `:publishToMavenCentral`, of the main build, to the command",
            )
        }
    }

    private fun gather(included: List<File>, uploaded: List<File>) {
        try {
            included.forEach { it.copyRecursively(uploaded.first()) }
        } catch (exception: IOException) {
            // The plugin still makes its upload, since no task has failed. With nothing left in
            // it, no part of the version goes out without the rest.
            uploaded.forEach(File::deleteRecursively)
            throw exception
        }
    }
}

///////////////////////////////////////////////////////////////////////////
// Properties of the JVM
///////////////////////////////////////////////////////////////////////////

// Each build loads the conventions on its own, so they share no object. They run in one JVM, whose
// properties Gradle restores after the build.
private fun File.addTo(property: String) {
    System.getProperties().merge(property, path) { folders, folder -> "$folders\n$folder" }
}

private fun takeFolders(property: String): List<File> =
    System.clearProperty(property)?.lines().orEmpty().map(::File)
