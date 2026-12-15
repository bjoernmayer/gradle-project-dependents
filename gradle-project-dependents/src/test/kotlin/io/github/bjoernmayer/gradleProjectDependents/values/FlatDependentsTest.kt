package io.github.bjoernmayer.gradleProjectDependents.values

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class FlatDependentsTest {
    private val implementation = Configuration("implementation")
    private val testImplementation = Configuration("testImplementation")

    private fun node(
        name: String,
        vararg dependents: Pair<Configuration, List<ProjectDependents>>,
    ) = ProjectDependents(name, mapOf(*dependents))

    @Test
    fun `should list a project once however many paths lead to it`() {
        val app = node("app")
        val left = node("left", implementation to listOf(app))
        val right = node("right", implementation to listOf(app))
        val core = node("core", implementation to listOf(left, right))

        val flat = FlatDependents.fromProjectDependents(core, emptySet())

        assertThat(flat.name).isEqualTo("core")
        assertThat(flat.dependents)
            .containsExactly(FlatDependent("left", 1), FlatDependent("right", 1), FlatDependent("app", 2))
    }

    @Test
    fun `should report the shortest chain`() {
        val app = node("app")
        val service = node("service", implementation to listOf(app))
        val core = node("core", implementation to listOf(service, app))

        val flat = FlatDependents.fromProjectDependents(core, emptySet())

        assertThat(flat.dependents).containsExactly(FlatDependent("app", 1), FlatDependent("service", 1))
    }

    @Test
    fun `should not follow excluded configurations`() {
        val testUtils = node("test-utils")
        val app = node("app", testImplementation to listOf(testUtils))
        val core = node("core", implementation to listOf(app), testImplementation to listOf(node("only-tests")))

        val flat = FlatDependents.fromProjectDependents(core, setOf(testImplementation))

        assertThat(flat.dependents).containsExactly(FlatDependent("app", 1))
    }

    @Test
    fun `should stop at the maximum depth`() {
        val app = node("app")
        val service = node("service", implementation to listOf(app))
        val core = node("core", implementation to listOf(service))

        val flat = FlatDependents.fromProjectDependents(core, emptySet(), maxDepth = 1)

        assertThat(flat.dependents).containsExactly(FlatDependent("service", 1))
    }

    @Test
    fun `should survive a cycle`() {
        val a = ProjectDependents("a", mutableMapOf())
        val b = ProjectDependents("b", mutableMapOf(implementation to mutableListOf(a)))

        @Suppress("UNCHECKED_CAST")
        (a.dependents as MutableMap<Configuration, List<ProjectDependents>>)[implementation] = listOf(b)

        val flat = FlatDependents.fromProjectDependents(a, emptySet())

        assertThat(flat.dependents).containsExactly(FlatDependent("b", 1))
    }

    @Test
    fun `should be empty without dependents`() {
        assertThat(FlatDependents.fromProjectDependents(node("core"), emptySet()).dependents).isEmpty()
    }
}
