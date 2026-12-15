# Gradle Project Dependents Plugin

[![Gradle Plugin Portal](https://img.shields.io/maven-metadata/v?label=Plugin%20Portal&metadataUrl=https%3A%2F%2Fplugins.gradle.org%2Fm2%2Fio%2Fgithub%2Fbjoernmayer%2Fgradle-project-dependents%2Fio.github.bjoernmayer.gradle-project-dependents.gradle.plugin%2Fmaven-metadata.xml)](https://plugins.gradle.org/plugin/io.github.bjoernmayer.gradle-project-dependents)

Gradle Plugin to list project dependents of a project in multi-projects.

## Requirements

Gradle 8.11 or newer. Project dependencies are recognised by their type (`ProjectDependency`), whatever `group` the
projects have.

## Usage

Using the https://docs.gradle.org/current/userguide/plugins.html#sec:plugins_block:

```kts
plugins {
    id("io.github.bjoernmayer.gradle-project-dependents") version "<version>"
}
```

Using legacy plugin application:

```kts
buildscript {
    repositories {
        maven {
            url = uri("https://plugins.gradle.org/m2/")
        }
    }
    dependencies {
        classpath("io.github.bjoernmayer:plugin:<version>")
    }
}

apply(plugin = "io.github.bjoernmayer.gradle-project-dependents")
```

## Tasks

### `dependents`

Displays a tree of dependent projects on the project, where the task was executed in.

#### Example:

Imagine a multi-project with Project A, Project B, Project C

Project A `build.gradle.kts`:

```
dependencies {
    implementation(project(":projectB"))
    implementation(project(":projectC"))
}
```

Project B `build.gradle.kts`:

```
dependencies {    
    implementation(project(":projectC"))
}
```

Executing the task:

```bash
./gradlew :projectA:dependents
```

Expected output:

```bash
+--- project root-project-name:projectA
|    +--- project root-project-name:projectB (implementation)
|    |    \--- project root-project-name:projectC (implementation)
|    \--- project root-project-name:projectC (implementation)
```

### `allDependents`

Writes the **direct** dependents of **every** project to a single file, `build/projectDependents/graph-all.json` of the
root project. In a large build this replaces running `dependents` on every project, and it is the cheapest way to read
the whole graph:

```bash
./gradlew allDependents
```

```json
{
  "projects": {
    "root-project-name:projectA": {},
    "root-project-name:projectB": {
      "implementation": ["root-project-name:projectA"]
    },
    "root-project-name:projectC": {
      "implementation": ["root-project-name:projectA", "root-project-name:projectB"]
    }
  }
}
```

Every project is listed, also those without dependents. The configurations are not resolved further, so a consumer
can follow the edges transitively itself. The task is registered on the root project by every project that applies the
plugin. It leaves out the `excludedConfigurations` of the root project, when the root project applies the plugin.

## Configuration

### `excludedConfigurations`

Configurations can be excluded from the printed graph by adding them to `excludedConfigurations`:

```kts
// build.gradle.kts

projectDependents {
    excludedConfigurations.add("testImplementation")
}
```

### `depth`

Limit the depth of the dependency tree to display. When not set, the full tree is displayed.

```kts
// build.gradle.kts

projectDependents {
    // Show only direct dependents
    depth.set(1)

    // Or show dependents and their dependents
    depth.set(2)
}
```

### `outputFormats`

Configure which output formats to generate. Available formats:

| Format      | Description                      | Output                                    |
| ----------- | -------------------------------- | ----------------------------------------- |
| `STDOUT`    | Tree format printed to console   | Console output                            |
| `YAML`      | YAML representation of the graph | `build/projectDependents/graph.yaml`      |
| `JSON`      | JSON representation of the graph | `build/projectDependents/graph.json`      |
| `FLAT_JSON` | Every transitive dependent once  | `build/projectDependents/graph-flat.json` |
| `MERMAID`   | Mermaid flowchart in Markdown    | `build/projectDependents/graph.md`        |

Default is `STDOUT` only.

```kts
// build.gradle.kts
import io.github.bjoernmayer.gradleProjectDependents.OutputFormat

projectDependents {
    // Use only YAML output (replaces default STDOUT)
    outputFormats.set(setOf(OutputFormat.YAML))

    // Or use multiple formats
    outputFormats.set(setOf(OutputFormat.STDOUT, OutputFormat.JSON, OutputFormat.MERMAID))
}
```

#### STDOUT Output Example

```
+--- project root-project-name:projectA
|    +--- project root-project-name:projectB (implementation)
|    |    \--- project root-project-name:projectC (implementation)
|    \--- project root-project-name:projectC (implementation)
```

#### JSON Output Example

```json
{
  "name": "root-project-name:projectA",
  "dependents": {
    "implementation": [
      {
        "name": "root-project-name:projectB",
        "dependents": {
          "implementation": [
            {
              "name": "root-project-name:projectC",
              "dependents": {}
            }
          ]
        }
      }
    ]
  }
}
```

#### Flat JSON Output Example

The tree formats print a project once for every path that leads to it. In a build with many shared dependencies that
grows very large (hundreds of megabytes for a core library of a 300 module build). `FLAT_JSON` lists every project
that depends on this one, directly or transitively, exactly once, with the length of its shortest chain:

```json
{
  "name": "root-project-name:projectC",
  "dependents": [
    { "name": "root-project-name:projectA", "depth": 1 },
    { "name": "root-project-name:projectB", "depth": 1 }
  ]
}
```

`excludedConfigurations` and `depth` apply as for the other formats.

#### Mermaid Output Example

The Mermaid output generates a flowchart that can be rendered in GitHub, GitLab, or any Mermaid-compatible viewer:

```mermaid
flowchart BT
    root_project_name_projectB["root-project-name:projectB"] -->|implementation| root_project_name_projectA["root-project-name:projectA"]
    root_project_name_projectC["root-project-name:projectC"] -->|implementation| root_project_name_projectB["root-project-name:projectB"]
```

## Developing

Checkout this repository next to some project, where you want to use it.
Then in the `settings.gradle.kts` of said project, add this:

```kts
// settings.gradle.kts

pluginManagement {
    includeBuild("../gradle-project-dependents")
}
```

Then, you can just apply the plugin like usual:

```kts
// build.gradle.kts

id("io.github.bjoernmayer.gradle-project-dependents")
```
