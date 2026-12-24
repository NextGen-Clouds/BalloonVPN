// A feature sees the contracts and the design system. It cannot see where its data comes from.
plugins {
    id("balloon.hilt")
    id("balloon.compose")
}

dependencies {
    "implementation"(project(":core-model"))
    "implementation"(project(":core-domain"))
    "implementation"(project(":core-designsystem"))
    "implementation"(project(":core-ui"))
    "implementation"(lib("androidx-core"))
    "implementation"(lib("androidx-activity-compose"))
    "implementation"(lib("androidx-lifecycle-runtime-compose"))
    "implementation"(lib("androidx-lifecycle-viewmodel-compose"))
    "implementation"(lib("androidx-hilt-viewmodel"))
}
