package io.github.bjoernmayer.gradleProjectDependents.graph

import io.github.bjoernmayer.gradleProjectDependents.values.Configuration
import io.github.bjoernmayer.gradleProjectDependents.values.ProjectDependents
import org.gradle.api.provider.ListProperty
import org.gradle.api.services.BuildService
import org.gradle.api.services.BuildServiceParameters

/**
 * Holds the dependency graph of the whole build. There is one `dependents` task per project, and all of them need
 * the same graph: it is captured once, stored once in the configuration cache and built once per build, instead of
 * once per task.
 */
internal abstract class ProjectGraphService : BuildService<ProjectGraphService.Parameters> {
    interface Parameters : BuildServiceParameters {
        val projects: ListProperty<ProjectInfo>
    }

    private val graph: Map<String, ProjectDependents> by lazy { buildGraph(parameters.projects.get()) }

    /**
     * The tree of what depends on the project with this display name, or null if there is no such project.
     */
    fun dependentsOf(projectName: String): ProjectDependents? = graph[projectName]

    /**
     * For every project: the projects that depend on it directly, by configuration.
     */
    fun directDependents(): Map<String, Map<String, List<String>>> =
        graph
            .mapValues { (_, projectDependents) ->
                projectDependents.dependents
                    .mapKeys { it.key.name }
                    .mapValues { (_, dependents) -> dependents.map { it.name } }
                    .toSortedMap()
            }.toSortedMap()

    private fun buildGraph(projects: List<ProjectInfo>): Map<String, ProjectDependents> {
        val nodes: Map<String, ProjectDependents> =
            projects.sortedBy { it.name }.associate { project ->
                project.name to ProjectDependents(project.name, sortedMapOf(Comparator { a, b -> a.name.compareTo(b.name) }))
            }

        projects.forEach { project ->
            val dependent = nodes.getValue(project.name)

            project.configurations.forEach { configuration ->
                configuration.projectDependencies.forEach { dependencyName ->
                    val dependency = nodes[dependencyName] ?: return@forEach

                    @Suppress("UNCHECKED_CAST")
                    val dependents = dependency.dependents as MutableMap<Configuration, MutableList<ProjectDependents>>
                    val list = dependents.getOrPut(Configuration(configuration.name)) { mutableListOf() }
                    if (list.none { it.name == dependent.name }) {
                        list.add(dependent)
                        list.sortBy { it.name }
                    }
                }
            }
        }

        return nodes
    }
}
