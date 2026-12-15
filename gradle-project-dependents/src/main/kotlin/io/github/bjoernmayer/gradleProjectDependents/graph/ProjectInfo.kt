package io.github.bjoernmayer.gradleProjectDependents.graph

import java.io.Serializable

/**
 * The project dependencies of one project, as captured from Gradle. [name] and the dependencies are display names,
 * see [displayName].
 */
internal data class ProjectInfo(
    val name: String,
    val configurations: List<ConfigurationInfo>,
) : Serializable {
    companion object {
        private const val serialVersionUID: Long = 2L
    }
}

/**
 * The projects that a configuration depends on. Configurations without project dependencies are not captured.
 */
internal data class ConfigurationInfo(
    val name: String,
    val projectDependencies: List<String>,
) : Serializable {
    companion object {
        private const val serialVersionUID: Long = 2L
    }
}

/**
 * The name a project is shown with: the name of the root project followed by the path of the project, e.g.
 * `my-build:libraries:core`. The root project is just its name.
 */
internal fun displayName(
    rootProjectName: String,
    projectPath: String,
): String = if (projectPath == ":") rootProjectName else rootProjectName + projectPath
