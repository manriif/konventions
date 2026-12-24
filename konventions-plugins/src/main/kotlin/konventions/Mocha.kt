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

import org.jetbrains.kotlin.gradle.targets.js.testing.KotlinJsTest
import java.io.File

/**
 * The milliseconds that Mocha gives to a test, instead of 2,000.
 */
internal const val MOCHA_TIMEOUT = 30_000

/**
 * The script that makes every error of Mocha fail a test. It runs before the tests load.
 */
internal val MochaScript: String
    get() = checkNotNull(LocalExtension::class.java.getResource("mocha.js")).readText()

/**
 * Writes [MochaScript] in a file with the given [extension] before `this` task runs its tests, and
 * returns the file.
 */
internal fun KotlinJsTest.writeMochaScript(extension: String): File {
    val file = project.layout.buildDirectory.file("mocha/$name.$extension").get().asFile

    doFirst {
        file.parentFile.mkdirs()
        file.writeText(MochaScript)
    }

    return file
}
