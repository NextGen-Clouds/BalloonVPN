plugins { id("balloon.kotlin") }

dependencies {
    api(project(":core-model"))
    api(libs.kotlinx.coroutines.core)
    testImplementation(libs.junit)
}
