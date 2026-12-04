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

import org.gradle.api.file.Directory
import org.gradle.api.provider.Provider

/**
 * What the settings say about the project, as the projects of the build read it.
 *
 * The settings plugin gives it to every project, as the `konventionsOfBuild` extension. A project
 * reads it and cannot change it. See [KonventionsExtension] for the values of the `konventions`
 * block.
 */
public interface KonventionsOfBuild {

    /**
     * The name of the GitHub repository of the project.
     */
    public val repository: Provider<String>

    /**
     * The year the project started.
     */
    public val inceptionYear: Provider<Int>

    /**
     * The license of the project.
     */
    public val license: Provider<License>

    /**
     * The root folder of the repository, which is the one of the outermost build. The paths of the
     * repository on GitHub start from it.
     */
    public val repositoryDirectory: Provider<Directory>
}
