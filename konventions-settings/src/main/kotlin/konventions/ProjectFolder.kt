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

import org.gradle.api.initialization.Settings

/**
 * A folder of the build, in which a settings script includes projects by the folders below it.
 *
 * The `folder` function of the settings script opens one, and [folder] opens a subfolder.
 */
public class ProjectFolder internal constructor(
    private val settings: Settings,
    private val folders: List<String> = emptyList(),
) {

    /**
     * Includes the project in the [folder] of this folder, or in its [subfolders]. Like the
     * `includeProject` function of the settings script, it names the project after all its
     * folders from the root directory.
     */
    public fun includeProject(folder: String, vararg subfolders: String) {
        val projectFolders = folders + folder + subfolders
        val projectPath = projectFolders.joinToString(":", prefix = ":")
        settings.include(projectPath)
        settings.project(projectPath).name = projectFolders.joinToString("-")
    }

    /**
     * Includes the [projects] of the [name] subfolder of this folder.
     */
    public fun folder(name: String, projects: ProjectFolder.() -> Unit) {
        ProjectFolder(settings, folders + name).projects()
    }
}
