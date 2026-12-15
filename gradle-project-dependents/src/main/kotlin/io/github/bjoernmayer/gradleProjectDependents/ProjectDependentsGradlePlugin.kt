package io.github.bjoernmayer.gradleProjectDependents

import io.github.bjoernmayer.gradleProjectDependents.graph.ConfigurationInfo
import io.github.bjoernmayer.gradleProjectDependents.graph.ProjectGraphService
import io.github.bjoernmayer.gradleProjectDependents.graph.ProjectInfo
import io.github.bjoernmayer.gradleProjectDependents.graph.displayName
import io.github.bjoernmayer.gradleProjectDependents.tasks.alldependents.AllDependentsTask
import io.github.bjoernmayer.gradleProjectDependents.tasks.dependents.DependentsTask
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.Configuration
import org.gradle.api.artifacts.ProjectDependency
import org.gradle.api.provider.Provider
import org.gradle.api.services.BuildServiceRegistry

public class ProjectDependentsGradlePlugin : Plugin<Project> {
    override fun apply(target: Project) {
        val extension = target.project.extensions.create("projectDependents", ProjectDependentsExtension::class.java)
        val rootProject = target.rootProject
        val graphService = target.gradle.sharedServices.registerGraphService(rootProject)

        target.tasks.register("dependents", DependentsTask::class.java) { task ->
            task.group = "help"
            task.description = "Displays the projects that depend on this project"

            task.excludedConfs.set(extension.excludedConfigurations)
            task.outputFormats.set(extension.outputFormats)
            task.depth.set(extension.depth)

            task.thisProjectName.set(displayName(rootProject.name, target.path))
            task.graphService.set(graphService)
            task.usesService(graphService)

            val outputDirectory = target.layout.buildDirectory.dir("projectDependents")
            task.yamlOutputFile.set(outputDirectory.map { it.file("graph.yaml").asFile })
            task.jsonOutputFile.set(outputDirectory.map { it.file("graph.json").asFile })
            task.flatJsonOutputFile.set(outputDirectory.map { it.file("graph-flat.json").asFile })
            task.mermaidOutputFile.set(outputDirectory.map { it.file("graph.md").asFile })
        }

        if (!rootProject.tasks.names.contains(ALL_DEPENDENTS_TASK_NAME)) {
            rootProject.tasks.register(ALL_DEPENDENTS_TASK_NAME, AllDependentsTask::class.java) { task ->
                task.group = "help"
                task.description = "Writes the direct dependents of every project to a single JSON file"

                // The configurations the root project excludes, when it applies this plugin.
                task.excludedConfs.set(
                    rootProject.provider {
                        rootProject.extensions
                            .findByType(ProjectDependentsExtension::class.java)
                            ?.excludedConfigurations
                            ?.get()
                            .orEmpty()
                    },
                )
                task.graphService.set(graphService)
                task.usesService(graphService)
                task.outputFile.set(rootProject.layout.buildDirectory.file("projectDependents/graph-all.json"))
            }
        }
    }

    /**
     * The service is registered by every project that applies the plugin; the first registration wins.
     */
    private fun BuildServiceRegistry.registerGraphService(rootProject: Project): Provider<ProjectGraphService> =
        registerIfAbsent(GRAPH_SERVICE_NAME, ProjectGraphService::class.java) { spec ->
            // Read when the service is first needed, once every project is configured.
            spec.parameters.projects.set(
                rootProject.provider { rootProject.allprojects.map { it.toProjectInfo(rootProject.name) } },
            )
        }

    private fun Project.toProjectInfo(rootProjectName: String): ProjectInfo =
        ProjectInfo(
            name = displayName(rootProjectName, path),
            // A configuration without project dependencies can never connect two projects.
            configurations = configurations.mapNotNull { it.toConfigurationInfo(rootProjectName) },
        )

    private fun Configuration.toConfigurationInfo(rootProjectName: String): ConfigurationInfo? {
        val projectDependencies =
            dependencies
                .withType(ProjectDependency::class.java)
                .map { displayName(rootProjectName, it.path) }

        return if (projectDependencies.isEmpty()) null else ConfigurationInfo(name, projectDependencies)
    }

    private companion object {
        const val GRAPH_SERVICE_NAME = "projectDependentsGraph"
        const val ALL_DEPENDENTS_TASK_NAME = "allDependents"
    }
}
