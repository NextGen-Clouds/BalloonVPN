// The only module that knows the app is a demo.
plugins {
    id("balloon.hilt")
    id("balloon.serialization")
}

dependencies {
    implementation(project(":core-domain"))
    implementation(project(":core-device"))
    implementation(libs.androidx.datastore)
    implementation(libs.kotlinx.coroutines.android)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
