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
import konventions.DEVELOPER_NAME
import konventions.LocalExtension
import konventions.ModuleDocumentation
import konventions.pathInRepository
import konventions.repositoryUrl
import konventions.requiredLocal
import konventions.shared
import org.gradle.api.tasks.SourceSet.MAIN_SOURCE_SET_NAME
import org.jetbrains.kotlin.gradle.plugin.KotlinSourceSet.Companion.COMMON_MAIN_SOURCE_SET_NAME

plugins {
    id("io.github.manriif.konventions.local")
    org.jetbrains.dokka
}

private val localName = requiredLocal(LocalExtension::name)
private val directory = pathInRepository(projectDir)
private val sourceDirectory = projectDir.resolve("src")
private val readmeFile = layout.projectDirectory.file("README.md")
private val repository = repositoryUrl

private val sourceUrl = repository.zip(pathInRepository(sourceDirectory)) { url, path ->
    "$url/tree/main/$path"
}

private val moduleDocumentation = tasks.register<ModuleDocumentation>("dokkaModuleDocumentation") {
    readme = readmeFile
    moduleName = localName
    repositoryUrl = repository
    moduleDirectory = directory
    documentation = layout.buildDirectory.file("dokka/module.md")
}

dokka {
    dokkaPublications.html {
        moduleName = localName

        if (projectDir == rootDir && gradle.parent == null) {
            outputDirectory = layout.projectDirectory.dir("docs/api").dir(moduleVersion)
        }
    }

    dokkaSourceSets.configureEach {
        val main = name == COMMON_MAIN_SOURCE_SET_NAME || name == MAIN_SOURCE_SET_NAME

        if (main && readmeFile.asFile.exists()) {
            includes.from(moduleDocumentation)
        }

        suppressGeneratedFiles = false

        sourceLink {
            localDirectory.set(sourceDirectory)
            remoteUrl(sourceUrl)
            remoteLineSuffix.set("#L")
        }
    }

    pluginsConfiguration.html {
        footerMessage = shared.inceptionYear.map { "© $it $DEVELOPER_NAME" }
    }
}
