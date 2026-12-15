package io.github.bjoernmayer.gradleProjectDependents.values

import kotlinx.serialization.Serializable

/**
 * Every project that depends on [name], directly or transitively, each of them once.
 */
@Serializable
internal data class FlatDependents(
    val name: String,
    val dependents: List<FlatDependent>,
) {
    companion object {
        fun fromProjectDependents(
            projectDependents: ProjectDependents,
            excludedConfigurations: Set<Configuration>,
            maxDepth: Int? = null,
        ): FlatDependents {
            val seen = mutableSetOf(projectDependents.name)
            val found = mutableListOf<FlatDependent>()
            var frontier = listOf(projectDependents)
            var depth = 0

            while (frontier.isNotEmpty() && (maxDepth == null || depth < maxDepth)) {
                depth++
                frontier =
                    frontier
                        .flatMap { node ->
                            node.dependents
                                .filterKeys { it !in excludedConfigurations }
                                .values
                                .flatten()
                        }.filter { seen.add(it.name) }
                        .sortedBy { it.name }
                        .onEach { found += FlatDependent(it.name, depth) }
            }

            return FlatDependents(projectDependents.name, found)
        }
    }
}

/**
 * [depth] is the length of the shortest chain from the project: 1 for a direct dependent.
 */
@Serializable
internal data class FlatDependent(
    val name: String,
    val depth: Int,
)
