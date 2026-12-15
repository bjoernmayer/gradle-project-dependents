package io.github.bjoernmayer.gradleProjectDependents.tasks.dependents

import io.github.bjoernmayer.gradleProjectDependents.OutputFormat
import io.github.bjoernmayer.gradleProjectDependents.graph.ProjectGraphService
import io.github.bjoernmayer.gradleProjectDependents.tasks.dependents.printer.FlatJsonPrinter
import io.github.bjoernmayer.gradleProjectDependents.tasks.dependents.printer.JsonPrinter
import io.github.bjoernmayer.gradleProjectDependents.tasks.dependents.printer.MermaidPrinter
import io.github.bjoernmayer.gradleProjectDependents.tasks.dependents.printer.Printer
import io.github.bjoernmayer.gradleProjectDependents.tasks.dependents.printer.StdOutPrinter
import io.github.bjoernmayer.gradleProjectDependents.tasks.dependents.printer.YamlPrinter
import io.github.bjoernmayer.gradleProjectDependents.values.Configuration
import org.gradle.api.DefaultTask
import org.gradle.api.provider.Property
import org.gradle.api.provider.SetProperty
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.UntrackedTask

@UntrackedTask(because = "Dependency graph can change without file modifications")
public abstract class DependentsTask : DefaultTask() {
    @get:Input
    internal abstract val excludedConfs: SetProperty<String>

    @get:Input
    internal abstract val outputFormats: SetProperty<OutputFormat>

    @get:Input
    @get:org.gradle.api.tasks.Optional
    internal abstract val depth: Property<Int>

    @get:Input
    internal abstract val thisProjectName: Property<String>

    @get:Internal
    internal abstract val graphService: Property<ProjectGraphService>

    // Not annotated as @OutputFile since this task is @UntrackedTask
    @get:Internal
    internal abstract val yamlOutputFile: Property<java.io.File>

    @get:Internal
    internal abstract val jsonOutputFile: Property<java.io.File>

    @get:Internal
    internal abstract val flatJsonOutputFile: Property<java.io.File>

    @get:Internal
    internal abstract val mermaidOutputFile: Property<java.io.File>

    @TaskAction
    public fun list() {
        val excludedConfigurations = excludedConfs.get().map { Configuration(it) }.toSet()
        val maxDepth = depth.orNull
        val printers = buildPrinters(excludedConfigurations, maxDepth)

        val projectDependents = graphService.get().dependentsOf(thisProjectName.get()) ?: return

        printers.forEach { printer -> printer.print(projectDependents, logger) }
    }

    private fun buildPrinters(
        excludedConfigurations: Set<Configuration>,
        maxDepth: Int?,
    ): List<Printer> =
        outputFormats
            .get()
            .map { format ->
                when (format) {
                    OutputFormat.STDOUT -> StdOutPrinter(excludedConfigurations, maxDepth)
                    OutputFormat.YAML -> YamlPrinter(excludedConfigurations, maxDepth, yamlOutputFile.get())
                    OutputFormat.JSON -> JsonPrinter(excludedConfigurations, maxDepth, jsonOutputFile.get())
                    OutputFormat.FLAT_JSON -> FlatJsonPrinter(excludedConfigurations, maxDepth, flatJsonOutputFile.get())
                    OutputFormat.MERMAID -> MermaidPrinter(excludedConfigurations, maxDepth, mermaidOutputFile.get())
                }
            }.sortedBy { it !is StdOutPrinter } // STDOUT first
}
