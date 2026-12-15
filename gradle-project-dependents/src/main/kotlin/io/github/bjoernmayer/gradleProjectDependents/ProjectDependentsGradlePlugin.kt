package io.github.bjoernmayer.gradleProjectDependents

import io.github.bjoernmayer.gradleProjectDependents.tasks.dependents.ConfigurationInfo
import io.github.bjoernmayer.gradleProjectDependents.tasks.dependents.DependentsTask
import io.github.bjoernmayer.gradleProjectDependents.tasks.dependents.ProjectInfo
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.Configuration

public class ProjectDependentsGradlePlugin : Plugin<Project> {
    override fun apply(target: Project) {
        val extension = target.project.extensions.create("projectDependents", ProjectDependentsExtension::class.java)

        target.tasks.register("dependents", DependentsTask::class.java) { task ->
            task.group = "help"
            task.description = "Displays the projects that depend on this project"

            task.excludedConfs.set(extension.excludedConfigurations)
            task.outputFormats.set(extension.outputFormats)
            task.depth.set(extension.depth)

            task.thisProjectPath.set(target.projectPath)
            task.rootProjectName.set(target.rootProject.name)

            // Every project has a `dependents` task, and every task needs the dependencies of every project.
            // Reading them once and sharing the result keeps the cost linear in the number of projects.
            val projectInfos = target.rootProject.sharedProjectInfos()
            task.allProjects.set(target.provider { projectInfos.value })

            task.yamlOutputFile.set(
                target.layout.buildDirectory
                    .file("projectDependents/graph.yaml")
                    .map { it.asFile },
            )
            task.jsonOutputFile.set(
                target.layout.buildDirectory
                    .file("projectDependents/graph.json")
                    .map { it.asFile },
            )
            task.mermaidOutputFile.set(
                target.layout.buildDirectory
                    .file("projectDependents/graph.md")
                    .map { it.asFile },
            )
        }
    }

    /**
     * The dependencies of all projects, read on first use and only once per build. The projects are all
     * configured by then, because the value is not needed before the task graph is built.
     */
    private fun Project.sharedProjectInfos(): Lazy<List<ProjectInfo>> {
        val extra = extensions.extraProperties
        if (!extra.has(SHARED_PROJECT_INFOS_KEY)) {
            val rootProjectName = name
            extra.set(SHARED_PROJECT_INFOS_KEY, lazy { allprojects.map { it.toProjectInfo(rootProjectName) } })
        }

        @Suppress("UNCHECKED_CAST")
        return extra.get(SHARED_PROJECT_INFOS_KEY) as Lazy<List<ProjectInfo>>
    }

    private fun Project.toProjectInfo(rootProjectName: String): ProjectInfo =
        ProjectInfo(
            path = projectPath,
            // A configuration without project dependencies can never connect two projects.
            configurations = configurations.mapNotNull { it.toConfigurationInfo(rootProjectName) },
        )

    private fun Configuration.toConfigurationInfo(rootProjectName: String): ConfigurationInfo? {
        val projectDependencies =
            dependencies
                .filter { it.group?.startsWith(rootProjectName) == true }
                .map { "${it.group?.replace(".", ":")}:${it.name}" }

        return if (projectDependencies.isEmpty()) null else ConfigurationInfo(name, projectDependencies)
    }

    private companion object {
        const val SHARED_PROJECT_INFOS_KEY = "io.github.bjoernmayer.gradleProjectDependents.projectInfos"
    }

    private val Project.projectPath: String
        get() = if (this == rootProject) name else "${group.toString().replace(".", ":")}:$name"
}
