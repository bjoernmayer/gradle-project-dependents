package io.github.bjoernmayer.gradleProjectDependents.tasks.dependents.printer

import io.github.bjoernmayer.gradleProjectDependents.values.Configuration
import io.github.bjoernmayer.gradleProjectDependents.values.FlatDependents
import io.github.bjoernmayer.gradleProjectDependents.values.ProjectDependents
import kotlinx.serialization.json.Json
import org.gradle.api.logging.Logger
import java.io.File

internal class FlatJsonPrinter(
    override val excludedConfigurations: Set<Configuration>,
    override val maxDepth: Int?,
    private val outputFile: File,
) : Printer {
    private val json =
        Json {
            prettyPrint = true
            encodeDefaults = true
        }

    override fun print(
        projectDependents: ProjectDependents,
        logger: Logger,
    ) {
        outputFile.parentFile?.mkdirs()

        val flat = FlatDependents.fromProjectDependents(projectDependents, excludedConfigurations, maxDepth)

        outputFile.writeText(json.encodeToString(FlatDependents.serializer(), flat))
        outputFile.setLastModified(0)

        logger.lifecycle("Flat JSON Graph written to ${outputFile.absolutePath}")
    }
}
