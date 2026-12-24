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

import org.gradle.api.Project
import org.gradle.api.services.BuildService
import org.gradle.api.services.BuildServiceParameters
import org.gradle.kotlin.dsl.assign
import org.gradle.kotlin.dsl.registerIfAbsent
import org.jetbrains.kotlin.gradle.ExperimentalJsTestDsl
import org.jetbrains.kotlin.gradle.plugin.KotlinCompilation
import org.jetbrains.kotlin.gradle.plugin.KotlinPlatformType
import org.jetbrains.kotlin.gradle.targets.js.dsl.KotlinJsTargetDsl
import org.jetbrains.kotlin.konan.target.HostManager
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration.Companion.minutes

/**
 * The folders of a module that only Karma reads.
 */
private val KarmaFolders = listOf("karma.config.d", "webpack.config.d")

/**
 * The time that an engine gets for one test, and for all the tests of a target.
 */
private val EngineTimeout = 5.minutes

/**
 * The folders of a home that macOS creates for Firefox, protected from deletion.
 */
private val HomeFolders = listOf("Documents", "Downloads", "Library/Application Support")

/**
 * The task that writes the page of the JS tests.
 */
private const val JS_PAGE_TASK = "prepareWebpackBundleForKotlinJsTests"

/**
 * The comment that Kotlin leaves in the page of the tests, where a build adds its own code.
 */
private const val PAGE_CONFIG = "// KOTLIN_TEST_BROWSER_CONFIG"

/**
 * Makes `this` web target run in a browser. Its tests run in several engines, or in Karma when the
 * module has a folder that only Karma reads.
 */
internal fun KotlinJsTargetDsl.setUpBrowser() {
    if (KarmaFolders.any { project.file(it).exists() }) {
        testInKarma()
    } else {
        testInEngines()
    }
}

///////////////////////////////////////////////////////////////////////////
// Engines
///////////////////////////////////////////////////////////////////////////

/**
 * Tests `this` target in the engines of Chrome and Firefox, and on a Mac in the one of Safari.
 *
 * WebKit is closest to Safari on a Mac. On Linux, it needs system packages that the Kotlin plugin
 * does not install.
 */
@OptIn(ExperimentalJsTestDsl::class)
private fun KotlinJsTargetDsl.testInEngines() {
    browser {
        test {
            timeout = EngineTimeout

            chromium("Chromium")
            firefox("Firefox")

            if (HostManager.hostIsMac) {
                webkit("WebKit")
            }

            // The engines that the module script names itself, like `chromium()`, replace these
            val engines = browserRunners.toSet()

            browserRunners.whenObjectAdded {
                browserRunners.removeAll(engines)
            }

            // Kotlin 2.5.0 reads this for its statistics once the build is over. In an included
            // build, that is too late to create the task behind it, and the build fails.
            defaultTestsLocationProvider.get()
        }
    }

    failOnEveryError()

    if (platformType == KotlinPlatformType.js) {
        serveTestResources()
    }

    if (HostManager.hostIsMac) {
        isolateEngines()
    }
}

/**
 * Adds [MochaScript] to the page that tests `this` target.
 */
private fun KotlinJsTargetDsl.failOnEveryError() {
    val pageTask = when (platformType) {
        KotlinPlatformType.js -> JS_PAGE_TASK
        else -> "${name}TestBundleAsEsm"
    }

    project.tasks.named { it == pageTask }.configureEach {
        doLast {
            val page = outputs.files.map { it.resolve("test.html") }.first { it.exists() }
            val html = page.readText()

            check(PAGE_CONFIG in html) { "Kotlin changed the page of the tests: $page" }
            page.writeText(html.replace(PAGE_CONFIG, MochaScript))
        }
    }
}

/**
 * Serves the test resources of `this` JS target next to its tests, in the `kotlin` folder. The
 * Kotlin plugin does it for Wasm JS only.
 */
private fun KotlinJsTargetDsl.serveTestResources() {
    val test = compilations.getByName(KotlinCompilation.TEST_COMPILATION_NAME)
    val resources = project.files(project.tasks.named(test.processResourcesTaskName))
    val served = project.layout.buildDirectory.dir("kotlinJsTest/dist/kotlin").get().asFile

    project.tasks.named { it == JS_PAGE_TASK }.configureEach {
        inputs.files(resources)

        doLast {
            resources.filter { it.exists() }.forEach { folder ->
                folder.copyRecursively(served, overwrite = true)
            }
        }
    }
}

/**
 * Gives the engines that test `this` target a home folder of their own, on a Mac. An application
 * takes its home from `CFFIXED_USER_HOME` there.
 *
 * Firefox hangs at start when it cannot write to its folders in the home of the user. WebKit keeps
 * the private files of a page in the home, whatever its profile, so modules tested at the same time
 * would share them.
 */
@OptIn(ExperimentalJsTestDsl::class)
private fun KotlinJsTargetDsl.isolateEngines() {
    val home = project.layout.buildDirectory.dir("browsers/$name").get().asFile

    browser {
        test {
            launchEnvironmentVariables.put("CFFIXED_USER_HOME", home.path)
        }

        testTask {
            // Created here, they stay plain folders, which `clean` can delete
            doFirst {
                HomeFolders.forEach { home.resolve(it).mkdirs() }
            }
        }
    }
}

/**
 * Installs each engine once in a build.
 *
 * The Kotlin plugin has a task for it in every module. They run one after the other in every build,
 * even when the engine is there.
 */
@Suppress("UnstableApiUsage")
internal fun Project.installEnginesOnce() {
    val engines = gradle.sharedServices.registerIfAbsent(
        "installedEngines",
        InstalledEngines::class,
    ) {
        maxParallelUsages = 1
    }

    tasks.named { it.startsWith("kotlinInstallPlaywright") }.configureEach {
        usesService(engines)
        onlyIf("no other module has done it in this build") { it.name !in engines.get().tasks }
        doLast { engines.get().tasks += name }
    }
}

/**
 * The names of the tasks that have installed an engine in the running build.
 */
internal abstract class InstalledEngines : BuildService<BuildServiceParameters.None> {

    val tasks: MutableSet<String> = ConcurrentHashMap.newKeySet()
}

///////////////////////////////////////////////////////////////////////////
// Karma
///////////////////////////////////////////////////////////////////////////

/**
 * Tests `this` target in Karma like the Kotlin plugin does, with [MOCHA_TIMEOUT] for each test and
 * [MochaScript].
 *
 * Only a file can set these, and the Kotlin plugin reads the files of a single folder. So the task
 * writes a file with them and the `karma.config.d` of the module, in that order, for the settings
 * of the module to win.
 */
private fun KotlinJsTargetDsl.testInKarma() {
    val moduleFolder = project.file("karma.config.d")

    browser {
        testTask {
            val folder = project.layout.buildDirectory.dir("karma/$name").get().asFile
            val script = writeMochaScript("js").invariantSeparatorsPath

            // Karma drops a browser after 30 silent seconds, before Mocha names the test that hangs
            val defaults = """
                config.files.unshift("$script");
                config.set({
                    browserNoActivityTimeout: ${2 * MOCHA_TIMEOUT},
                    client: { mocha: { timeout: $MOCHA_TIMEOUT } },
                });
            """.trimIndent()

            useKarma {
                useChromeHeadless()
                useConfigDirectory(folder)
            }

            doFirst {
                val moduleFiles = moduleFolder.listFiles().orEmpty().filter { it.extension == "js" }
                val settings = listOf(defaults) + moduleFiles.sorted().map { it.readText() }

                folder.mkdirs()
                folder.resolve("karma.js").writeText(settings.joinToString("\n"))
            }
        }
    }
}
