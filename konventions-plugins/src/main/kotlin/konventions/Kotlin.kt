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
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.gradle.kotlin.dsl.assign
import org.gradle.kotlin.dsl.the
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.HasConfigurableKotlinCompilerOptions
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.dsl.KotlinProjectExtension
import org.jetbrains.kotlin.gradle.dsl.KotlinVersion
import org.jetbrains.kotlin.gradle.plugin.KotlinCompilation
import org.jetbrains.kotlin.gradle.plugin.KotlinPlatformType
import org.jetbrains.kotlin.gradle.plugin.KotlinTarget
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget
import org.jetbrains.kotlin.gradle.targets.js.KotlinWasmTargetType
import org.jetbrains.kotlin.gradle.targets.js.dsl.KotlinJsTargetDsl
import org.jetbrains.kotlin.gradle.targets.js.ir.KotlinJsIrTarget
import org.jetbrains.kotlin.gradle.targets.js.nodejs.NodeJsEnvSpec
import org.jetbrains.kotlin.gradle.targets.js.nodejs.NodeJsPlugin
import org.jetbrains.kotlin.gradle.targets.js.yarn.YarnPlugin
import org.jetbrains.kotlin.gradle.targets.js.yarn.YarnRootEnvSpec
import org.jetbrains.kotlin.gradle.targets.wasm.binaryen.BinaryenEnvSpec
import org.jetbrains.kotlin.gradle.targets.wasm.binaryen.BinaryenPlugin
import org.jetbrains.kotlin.gradle.targets.wasm.d8.D8EnvSpec
import org.jetbrains.kotlin.gradle.targets.wasm.d8.D8Plugin
import org.jetbrains.kotlin.gradle.targets.wasm.nodejs.WasmNodeJsEnvSpec
import org.jetbrains.kotlin.gradle.targets.wasm.nodejs.WasmNodeJsPlugin
import org.jetbrains.kotlin.gradle.targets.wasm.wasmtime.WasmtimeEnvSpec
import org.jetbrains.kotlin.gradle.targets.wasm.wasmtime.WasmtimePlugin
import org.jetbrains.kotlin.gradle.targets.wasm.yarn.WasmYarnPlugin
import org.jetbrains.kotlin.gradle.targets.wasm.yarn.WasmYarnRootEnvSpec

///////////////////////////////////////////////////////////////////////////
// Compilation
///////////////////////////////////////////////////////////////////////////

/**
 * The id of the `kotlin-dsl` plugin. It applies the Kotlin plugin of Gradle, unless the build
 * declares another one.
 */
internal const val KOTLIN_DSL_PLUGIN = "org.gradle.kotlin.kotlin-dsl"

/**
 * Configures the Kotlin compilation that the multiplatform and the JVM modules share.
 */
internal fun <E> E.configureKotlin()
        where E : KotlinProjectExtension,
              E : HasConfigurableKotlinCompilerOptions<*> {

    explicitApi()

    compilerOptions {
        languageVersion = KotlinVersion.KOTLIN_2_5
        apiVersion = KotlinVersion.KOTLIN_2_5
        allWarningsAsErrors = true

        freeCompilerArgs.run {
            add("-Xreturn-value-checker=full")
            add("-Xcontext-sensitive-resolution")
            add("-Xexpect-actual-classes")
        }
    }

    jvmToolchain {
        languageVersion = JavaLanguageVersion.of(project.catalogVersion("jvm-toolchain-default"))
    }
}

///////////////////////////////////////////////////////////////////////////
// Opt-ins
///////////////////////////////////////////////////////////////////////////

/**
 * The opt-ins to the C interop and to the native API of the standard library.
 */
private val NativeOptIns = setOf(
    "kotlin.experimental.ExperimentalNativeApi",
    "kotlinx.cinterop.ExperimentalForeignApi",
)

/**
 * The opt-in to the JS interop of JS and Wasm JS.
 */
private val WebOptIns = setOf("kotlin.js.ExperimentalWasmJsInterop")

/**
 * Opts each compilation into the interop of its platforms. A shared source set only gets the
 * opt-ins that all of its platforms have, since an opt-in to a marker that a platform lacks warns.
 */
internal fun KotlinMultiplatformExtension.optInToInterop() {
    val kotlin = this
    val providers = project.providers

    targets.configureEach {
        compilations.configureEach {
            val optIns = providers.provider { kotlin.interopOptIns(this) }
            compileTaskProvider.configure { compilerOptions.optIn.addAll(optIns) }
        }
    }
}

private fun KotlinMultiplatformExtension.interopOptIns(
    compilation: KotlinCompilation<*>,
): Set<String> {
    val target = compilation.target

    if (target.platformType != KotlinPlatformType.common) {
        return target.interopOptIns
    }

    // A metadata compilation compiles a shared source set, which the platforms compile again
    val sourceSet = compilation.defaultSourceSet

    val platforms = targets.filter { platform ->
        platform.platformType != KotlinPlatformType.common &&
            platform.compilations.any { sourceSet in it.allKotlinSourceSets }
    }

    return platforms.map { it.interopOptIns }.reduceOrNull(Set<String>::intersect).orEmpty()
}

private val KotlinTarget.interopOptIns: Set<String>
    get() = when {
        this is KotlinNativeTarget -> NativeOptIns
        platformType == KotlinPlatformType.js -> WebOptIns
        this is KotlinJsIrTarget && wasmTargetType == KotlinWasmTargetType.JS -> WebOptIns
        else -> emptySet()
    }

///////////////////////////////////////////////////////////////////////////
// Targets
///////////////////////////////////////////////////////////////////////////

/**
 * Makes `this` web target run in a browser, in Node.js, or in both.
 */
internal fun KotlinJsTargetDsl.environments(browser: Boolean, node: Boolean) {
    if (browser) {
        browser()
    }

    if (node) {
        nodejs()
    }
}

///////////////////////////////////////////////////////////////////////////
// Tools
///////////////////////////////////////////////////////////////////////////

/**
 * Keeps the Kotlin plugin from adding the repositories of Node.js, Yarn, V8, Binaryen and wasmtime
 * to this project. The settings declare them, and Gradle ignores the repositories of a project with
 * a warning.
 */
@OptIn(ExperimentalWasmDsl::class)
internal fun Project.leaveToolRepositoriesToSettings() {
    plugins.withType<NodeJsPlugin> {
        the<NodeJsEnvSpec>().downloadBaseUrl = null
    }

    plugins.withType<WasmNodeJsPlugin> {
        the<WasmNodeJsEnvSpec>().downloadBaseUrl = null
    }

    plugins.withType<YarnPlugin> {
        the<YarnRootEnvSpec>().downloadBaseUrl = null
    }

    plugins.withType<WasmYarnPlugin> {
        the<WasmYarnRootEnvSpec>().downloadBaseUrl = null
    }

    plugins.withType<D8Plugin> {
        the<D8EnvSpec>().downloadBaseUrl = null
    }

    plugins.withType<BinaryenPlugin> {
        the<BinaryenEnvSpec>().downloadBaseUrl = null
    }

    plugins.withType<WasmtimePlugin> {
        the<WasmtimeEnvSpec>().downloadBaseUrl = null
    }
}
