# Konstellation Meta DSL

[![CI](https://github.com/khorum-tech/konstellation-meta-dsl/actions/workflows/pr-main.yml/badge.svg)](https://github.com/khorum-tech/konstellation-meta-dsl/actions/workflows/pr-main.yml)
[![codecov](https://codecov.io/github/khorum-oss/konstellation-meta-dsl/graph/badge.svg?token=77u8b5h0WV)](https://codecov.io/github/khorum-oss/konstellation-meta-dsl)

The annotations and runtime helpers for [Konstellation](https://github.com/khorum-tech/konstellation-dsl),
a Kotlin Symbol Processing (KSP) library that generates type-safe Kotlin DSLs from annotated data
classes. You use this library together with the `konstellation-dsl` KSP processor.

> This library is in active development and its APIs may change.

## Quick Start

Both artifacts are on Maven Central under `org.khorum.oss.konstellation` and need **Java 21** or
newer. The snippets below match [examples/quickstart](examples/quickstart), which CI builds and
runs against the published artifacts. CI also checks the versions shown here against the version
catalog, the latest release and Maven Central, so they stay in step with each release.

### 1. Add the plugins and dependencies

In your `build.gradle.kts`, add this library as a dependency and the `konstellation-dsl`
processor through KSP:

```kotlin
plugins {
    kotlin("jvm") version "2.1.20"
    id("com.google.devtools.ksp") version "2.1.20-1.0.32"
    application
}

dependencies {
    implementation("org.khorum.oss.konstellation:konstellation-meta-dsl:1.0.16")
    ksp("org.khorum.oss.konstellation:konstellation-dsl:2.0.15")
}

kotlin {
    jvmToolchain(21)
}
```

KSP adds the generated sources to the build for you.

### 2. Configure KSP

<!-- quickstart: examples/quickstart/build.gradle.kts -->
```kotlin
ksp {
    arg("projectRootClasspath", "com.example.app")
    arg("dslBuilderClasspath", "com.example.app")
    arg("dslMarkerClass", "com.example.app.AppDsl")
}
```

### 3. Add your DSL marker and builder interface

Generated builders implement a `DslBuilder` interface that lives in the `dslBuilderClasspath`
package, and are scoped by your `@DslMarker` annotation:

<!-- quickstart: examples/quickstart/src/main/kotlin/com/example/app/DslBuilder.kt -->
```kotlin
@DslMarker
annotation class AppDsl

@AppDsl
interface DslBuilder<T> : CoreDslBuilder<T> {
    override fun build(): T
}
```

### 4. Annotate your classes

`@GeneratedDsl` generates the builder. `@RootDsl` also generates the top-level
`databaseConfig { }` function:

<!-- quickstart: examples/quickstart/src/main/kotlin/com/example/app/DatabaseConfig.kt -->
```kotlin
@RootDsl
@GeneratedDsl
data class DatabaseConfig(
    val host: String,
    val port: Int,
    val database: String,
    val ssl: Boolean = false
)
```

### 5. Use your generated DSL

Boolean properties get an accessor function, so `ssl()` turns SSL on:

<!-- quickstart: examples/quickstart/src/main/kotlin/com/example/app/Main.kt -->
```kotlin
    val config = databaseConfig {
        host = "localhost"
        port = 5432
        database = "myapp"
        ssl()
    }
```

## Annotations

### Class-Level Annotations

#### `@GeneratedDsl`

Marks a data class for DSL generation.

| Parameter       | Type      | Default      | Description                                                             |
|-----------------|-----------|--------------|-------------------------------------------------------------------------|
| `withListGroup` | `Boolean` | `false`      | Enable list group generation - DEPRECATED use ListDsl                   |
| `withMapGroup`  | `String`  | `"NONE"`     | Map group type: `NONE`, `SINGLE`, `LIST`, `ALL` - DEPRECATED use MapDsl |
| `isRoot`        | `Boolean` | `false`      | Mark as root DSL entry point - DEPRECATED use RootDsl                   |
| `name`          | `String`  | `class name` | A way to override the class name                                        |
| `debug`         | `Boolean` | `false`      | Enable debug logging during KSP processing                              |

#### `@DslDescription`

Adds KDoc documentation to generated builder classes and accessor functions. Applied to classes or properties.

| Parameter | Type     | Default    | Description                          |
|-----------|----------|------------|--------------------------------------|
| `value`   | `String` | *required* | KDoc text attached to generated code |

### Property-Level Annotations

#### `@RootDsl`

Marks a class as the root DSL entry point. Replaces `@GeneratedDsl(isRoot = true)`.

| Parameter | Type     | Default | Description                                                         |
|-----------|----------|---------|---------------------------------------------------------------------|
| `name`    | `String` | `""`    | Name of the root DSL object (defaults to class name)                |
| `alias`   | `String` | `""`    | Optional alias for the root DSL object (creates a separate builder) |

#### `@PublicDslProperty`

Controls generated accessor behavior for public properties.

| Parameter        | Type      | Default | Description                                                  |
|------------------|-----------|---------|--------------------------------------------------------------|
| `restrictSetter` | `Boolean` | `false` | When `true`, disables the direct setter                      |
| `wrapInFunction` | `Boolean` | `false` | When `true`, generates an additional function-based accessor |

```kotlin
@GeneratedDsl
data class Person(
    val name: String,                                  // default: setter only

    @PublicDslProperty
    val age: Int,                                      // normal interaction

    @PublicDslProperty(restrictSetter = true)
    val position: Int = 0,                             // disables setter

    @PublicDslProperty(wrapInFunction = true)
    val amount: Int,                                   // setter + function

    @PublicDslProperty(wrapInFunction = true, restrictSetter = true)
    val address: String                                // function only
)
```

#### `@PrivateDslProperty`

Controls generated accessor behavior for private properties. Defaults differ from `@PublicDslProperty`:
`restrictSetter` and `wrapInFunction` both default to `true`.

| Parameter        | Type      | Default | Description                                      |
|------------------|-----------|---------|--------------------------------------------------|
| `restrictSetter` | `Boolean` | `true`  | When `true`, disables the direct setter          |
| `wrapInFunction` | `Boolean` | `true`  | When `true`, generates a function-based accessor |

```kotlin
@GeneratedDsl
data class Person(
    @PrivateDslProperty
    private val age: Int,                              // function only

    @PrivateDslProperty(restrictSetter = false)
    private val position: Int = 0,                     // setter + function

    @PrivateDslProperty(restrictSetter = false, wrapInFunction = false)
    private val amount: Int                            // setter only
)
```

#### `@DefaultValue`

Specifies a default value for a property in the generated builder.

| Parameter     | Type      | Default    | Description                                                            |
|---------------|-----------|------------|------------------------------------------------------------------------|
| `value`       | `String`  | *required* | Default value as a Kotlin expression (e.g., `"42"`, `"CAPTAIN"`)       |
| `packageName` | `String`  | `""`       | Package of the default value's type (ignored when `inferType=true`)    |
| `className`   | `String`  | `""`       | Class name of the default value's type (ignored when `inferType=true`) |
| `inferType`   | `Boolean` | `true`     | Auto-resolve type from property declaration                            |

#### `@DslAlias`

Generates additional accessor functions under alternative names for a property.

| Parameter | Type            | Default    | Description                            |
|-----------|-----------------|------------|----------------------------------------|
| `names`   | `vararg String` | *required* | One or more alternative accessor names |

```kotlin
@GeneratedDsl
data class Config(
    @DslAlias("desc")
    val description: String? = null,

    @DslAlias("cmds", "instructions")
    val commands: List<String>? = null
)
```

#### `@DeprecatedDsl`

Marks a generated accessor as deprecated, adding `@Deprecated` to generated functions.

| Parameter     | Type     | Default    | Description                              |
|---------------|----------|------------|------------------------------------------|
| `message`     | `String` | *required* | Deprecation message shown in IDE         |
| `replaceWith` | `String` | `""`       | Replacement expression for IDE quick-fix |

```kotlin
@GeneratedDsl
data class Config(
    val endpoint: String? = null,

    @DeprecatedDsl(message = "Use 'endpoint' instead.", replaceWith = "endpoint")
    val url: String? = null
)
```

#### `@ValidateDsl`

Adds a custom validation expression checked at build time in the generated `build()` method.

| Parameter    | Type     | Default    | Description                                                         |
|--------------|----------|------------|---------------------------------------------------------------------|
| `expression` | `String` | *required* | Kotlin boolean expression; use `it` to reference the property value |
| `message`    | `String` | `""`       | Custom error message for the `require` call                         |

```kotlin
@GeneratedDsl
data class Config(
    @ValidateDsl(expression = "it > 0", message = "capacity must be positive")
    val capacity: Int,

    @ValidateDsl(expression = "it.length <= 255", message = "name too long")
    val name: String
)
```

#### `@ListDsl`

Configures constraints, transformations, and accessor generation for `List` properties. Combines the functionality of
the deprecated `@ListConfig` and `@DslProperty`.

| Parameter        | Type      | Default | Description                                               |
|------------------|-----------|---------|-----------------------------------------------------------|
| `minSize`        | `Int`     | `-1`    | Minimum elements required (`-1` = no minimum)             |
| `maxSize`        | `Int`     | `-1`    | Maximum elements allowed (`-1` = no maximum)              |
| `uniqueElements` | `Boolean` | `false` | Remove duplicates via `.distinct()` before building       |
| `sorted`         | `Boolean` | `false` | Sort elements via `.sorted()` before building             |
| `withVararg`     | `Boolean` | `true`  | Generate vararg accessor (e.g., `tags("a", "b")`)         |
| `withProvider`   | `Boolean` | `true`  | Generate provider accessor (e.g., `tags { listOf("a") }`) |

```kotlin
@GeneratedDsl
data class Config(
    @ListDsl(minSize = 1, maxSize = 10, uniqueElements = true)
    val tags: List<String>,

    @ListDsl(sorted = true, withVararg = false)
    val priorities: List<Int>
)
```

#### `@MapDsl`

Configures constraints and accessor generation for `Map` properties. Combines the functionality of the deprecated
`@MapConfig` and `@DslProperty`.

| Parameter      | Type      | Default | Description                                  |
|----------------|-----------|---------|----------------------------------------------|
| `minSize`      | `Int`     | `-1`    | Minimum entries required (`-1` = no minimum) |
| `maxSize`      | `Int`     | `-1`    | Maximum entries allowed (`-1` = no maximum)  |
| `withVararg`   | `Boolean` | `true`  | Generate vararg accessor                     |
| `withProvider` | `Boolean` | `true`  | Generate provider accessor                   |

#### `@TransientDsl`

Excludes a property from the generated DSL builder entirely.

| Parameter | Type     | Default | Description                                |
|-----------|----------|---------|--------------------------------------------|
| `reason`  | `String` | `""`    | Optional reason for excluding the property |

#### `@InjectDslMethod`

Marks a property for method injection into the generated DSL builder. No parameters.

#### `@SingleEntryTransformDsl`

Enables single-input transform functions for properties with single-constructor types.

| Parameter           | Type        | Default    | Description                               |
|---------------------|-------------|------------|-------------------------------------------|
| `inputType`         | `KClass<T>` | *required* | The input type for the transform          |
| `transformTemplate` | `String`    | `""`       | Transform template (e.g., `Duration(%N)`) |

#### `@DefaultTrue`

Enables single-input transform functions for properties with single-constructor types.

| Parameter             | Type                       | Default | Description                                              |
|-----------------------|----------------------------|---------|----------------------------------------------------------|
| `negationFunctioName` | `String`                   | ""      | Name of the negation function - can use template instead |
| `negationTemplate`    | `NegationFunctionTemplate` | `NONE`  | Transform template                                       |

Options for `NegationFunctionTemplate`:

| Enum Value      | Description                                       |
|-----------------|---------------------------------------------------|
| `SELF`          | No negation function; property is the method name |
| `NONE`          | No negation function                              |
| `DO_NOT`        | Negation function name is `doNot{x}`              |
| `DOES_NOT`      | Negation function name is `doesNot{x}`            |
| `DOES_NOT_HAVE` | Negation function name is `doesNotHave{x}`        |
| `DISABLE`       | Negation function name is `disable{x}`            |
| `DISABLED`      | Negation function name is `{x}disabled`           |
| `IS_DISABLED`   | Negation function name is `{x}isDisabled`         |
| `NOT`           | Negation function name is `not{x}` (default)      |
| `IS_NOT`        | Negation function name is `isNot{x}`              |
| `HAS_NOT`       | Negation function name is `hasNot{x}`             |
| `LACKS`         | Negation function name is `lacks{x}`              |
| `DENY`          | Negation function name is `deny{x}`               |
| `IS_DENIED`     | Negation function name is `{x}IsDenied`           |
| `NO`            | Negation function name is `no{x}`                 |
| `WITHOUT`       | Negation function name is `without{x}`            |
| `MISSING`       | Negation function name is `{x}Missing`            |
| `IS_MISSING`    | Negation function name is `{x}isMissing`          |
| `ABSENT`        | Negation function name is `{x}Absent`             |
| `IS_ABSENT`     | Negation function name is `{x}isAbsent`           |
| `NEVER`         | Negation function name is `never{x}`              |

#### `@DefaultFalse`

Enables single-input transform functions for properties with single-constructor types.

| Parameter          | Type                    | Default | Description                                           |
|--------------------|-------------------------|---------|-------------------------------------------------------|
| `validFunctionName` | `String`                | ""      | Name of the valid function - can use template instead |
| `validTemplate`    | `ValidFunctionTemplate` | `SELF`  | Transform template                                    |

Options for `ValidFunctionTemplate`:

| Enum Value   | Description                                              |
|--------------|----------------------------------------------------------|
| `SELF`       | No valid function; property is the method name (default) |
| `NONE`       | No valid function                                        |
| `IS`         | Valid function name is `is{x}`                           |
| `DOES`       | Valid function name is `does{x}`                         |
| `HAS`        | Valid function name is `has{x}`                          |
| `ENABLED`    | Valid function name is `{x}Enabled`                      |
| `IS_ENABLED` | Valid function name is `{x}isEnabled`                    |
| `WITH`       | Valid function name is `with{x}`                         |
| `EXISTS`     | Valid function name is `{x}exists`                       |
| `PRESENT`    | Valid function name is `{x}present`                      |
| `IS_PRESENT` | Valid function name is `{x}isPresent`                    |
| `ALWAYS`     | Valid function name is `always{x}`                       |

## Nested Configuration

```kotlin
@GeneratedDsl
data class BloomBuildPlannerQueue(
    val maxQueuedTasksPerTenant: Int,
    val storeTasksOnDisk: Boolean,
    val tasksDiskDirectory: String,
    val cleanTasksDirectory: Boolean
)

@GeneratedDsl
data class ServiceConfig(
    val name: String,
    val queue: BloomBuildPlannerQueue,
    val timeout: Duration = Duration.ofSeconds(30)
)
```

Generated usage:

```kotlin
val service = serviceConfig {
    name = "data-processor"
    queue {
        maxQueuedTasksPerTenant = 100
        storeTasksOnDisk = true
        tasksDiskDirectory = "/tmp/tasks"
        cleanTasksDirectory = true
    }
    timeout = Duration.ofMinutes(5)
}
```

## Runtime Utilities

### `CoreDslBuilder<T>`

Interface implemented by all generated builders. Defines the `build(): T` contract.

### `DslValidation`

Singleton object with validation functions called by generated `build()` methods:

| Function                                         | Purpose                                              |
|--------------------------------------------------|------------------------------------------------------|
| `requireNotNull(accessor)`                       | Ensures a property is not null                       |
| `requireCollectionNotEmpty(value, name)`         | Validates collection is not null/empty               |
| `requireCollectionNotEmpty(accessor: KProperty)` | Validates collection property is not null/empty      |
| `requireCollectionNotEmpty(accessor: KFunction)` | Validates collection from function is not null/empty |
| `requireMapNotEmpty(map, name)`                  | Validates map is not null/empty                      |
| `requireMapNotEmpty(accessor: KProperty)`        | Validates map property is not null/empty             |
| `requireMapNotEmpty(accessor: KFunction)`        | Validates map from function is not null/empty        |
| `requireMinSize(collection, minSize, name)`      | Validates collection has at least N elements         |
| `requireMaxSize(collection, maxSize, name)`      | Validates collection has at most N elements          |
| `requireMinSize(map, minSize, name)`             | Validates map has at least N entries                 |
| `requireMaxSize(map, maxSize, name)`             | Validates map has at most N entries                  |

### `MapGroupType`

Enum for map grouping strategies: `NONE`, `SINGLE`, `LIST`, `ALL`. Includes `ACTIVE_TYPES` companion property for
non-NONE types.

## Deprecated Annotations

The following annotations have been replaced and will be removed in a future version:

| Deprecated     | Replacement                                                           |
|----------------|-----------------------------------------------------------------------|
| `@Alias`       | `@DslAlias`                                                           |
| `@Description` | `@DslDescription`                                                     |
| `@Validate`    | `@ValidateDsl`                                                        |
| `@ListConfig`  | `@ListDsl`                                                            |
| `@MapConfig`   | `@MapDsl`                                                             |
| `@DslProperty` | `@ListDsl` / `@MapDsl` / `@PublicDslProperty` / `@PrivateDslProperty` |

## Configuration Options

| KSP Argument           | Description                          | Example                         |
|------------------------|--------------------------------------|---------------------------------|
| `projectRootClasspath` | Root package for your project        | `com.yourcompany.project`       |
| `dslBuilderClasspath`  | Package where builders are generated | `com.yourcompany.project.dsl`   |
| `dslMarkerClass`       | Custom DSL marker annotation class   | `com.yourcompany.project.MyDSL` |

## Development & Debugging

Run with debug logging: `./gradlew clean build -Ddebug=true`

To enable debug logging in your KSP processor:

```kotlin
ksp {
    arg("enableDebugLogging", "true")
}
```

## License

Apache License 2.0