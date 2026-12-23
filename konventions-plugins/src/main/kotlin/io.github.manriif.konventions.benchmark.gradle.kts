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
import konventions.applyDeclaredPlugin
import kotlinx.benchmark.gradle.BenchmarksExtension
import org.jetbrains.kotlin.gradle.dsl.ExplicitApiMode
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget
import org.jetbrains.kotlin.konan.target.HostManager

plugins {
    id("io.github.manriif.konventions.kmp")
}

applyDeclaredPlugin("org.jetbrains.kotlinx.benchmark")

private val benchmark = the<BenchmarksExtension>()

extensions.configure<KotlinMultiplatformExtension> {
    // kotlinx-benchmark writes its native runner without visibility, and benchmarks have no API
    explicitApi = ExplicitApiMode.Disabled

    jvm()

    sourceSets.commonMain.dependencies {
        implementation("org.jetbrains.kotlinx:kotlinx-benchmark-runtime:${benchmark.version}")
    }

    // The native benchmarks run on the machine that builds them, so only its target has them
    val hostTargets = targets.withType<KotlinNativeTarget>().matching { target ->
        target.konanTarget == HostManager.host
    }

    hostTargets.configureEach {
        benchmark.targets.register(name)
    }
}

benchmark.targets.register("jvm")

// One class alone, as in ./gradlew jvmOnlyBenchmark -Pbenchmark=StreamBenchmark
benchmark.configurations.register("only") {
    providers.gradleProperty("benchmark").orNull?.let { include(it) }
}

// kotlinx-benchmark names the folder of a report while Gradle configures the build. A run that
// reuses the configuration would write over the last report.
tasks.named { it.endsWith("Benchmark") }.configureEach {
    notCompatibleWithConfigurationCache("kotlinx-benchmark names its reports at configuration time")
}
