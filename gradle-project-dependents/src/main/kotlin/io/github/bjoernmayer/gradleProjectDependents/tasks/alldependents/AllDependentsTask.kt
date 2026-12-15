package io.github.bjoernmayer.gradleProjectDependents.tasks.alldependents

import io.github.bjoernmayer.gradleProjectDependents.graph.ProjectGraphService
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.gradle.api.DefaultTask
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.provider.SetProperty
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.UntrackedTask

/**
 * The direct dependents of every project, in one file: one task for the whole build instead of one `dependents`
 * task per project.
 */
@UntrackedTask(because = "Dependency graph can change without file modifications")
public abstract class AllDependentsTask : DefaultTask() {
    @get:Input
    internal abstract val excludedConfs: SetProperty<String>

    @get:Internal
    internal abstract val graphService: Property<ProjectGraphService>

    @get:Internal
    internal abstract val outputFile: RegularFileProperty

    @TaskAction
    public fun write() {
        val excluded = excludedConfs.get()
        val projects =
            graphService
                .get()
                .directDependents()
                .mapValues { (_, byConfiguration) ->
                    byConfiguration.filterKeys { it !in excluded }.toSortedMap()
                }

        val file = outputFile.get().asFile
        file.parentFile?.mkdirs()
        file.writeText(JSON.encodeToString(AllDependentsGraph.serializer(), AllDependentsGraph(projects)))
        file.setLastModified(0)

        logger.lifecycle("Graph of all projects written to ${file.absolutePath}")
    }

    /**
     * `projects`: for every project, the projects that depend on it directly, by configuration.
     */
    @Serializable
    internal data class AllDependentsGraph(
        val projects: Map<String, Map<String, List<String>>>,
    )

    private companion object {
        val JSON =
            Json {
                prettyPrint = true
                encodeDefaults = true
            }
    }
}
