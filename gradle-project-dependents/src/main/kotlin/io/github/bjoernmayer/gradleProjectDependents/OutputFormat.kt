package io.github.bjoernmayer.gradleProjectDependents

/**
 * Output formats available for the dependency graph.
 */
public enum class OutputFormat {
    /**
     * Prints the dependency graph to standard output in a tree format.
     */
    STDOUT,

    /**
     * Outputs the dependency graph as a YAML file.
     */
    YAML,

    /**
     * Outputs the dependency graph as a JSON file using Kotlin Serialization.
     */
    JSON,

    /**
     * Outputs every project that depends on this one, directly or transitively, as a flat JSON list with each
     * project once and the length of its shortest chain.
     *
     * Unlike [JSON] its size does not depend on how often a project is reachable through different paths.
     */
    FLAT_JSON,

    /**
     * Outputs the dependency graph as a Mermaid flowchart in Markdown.
     */
    MERMAID,
}
