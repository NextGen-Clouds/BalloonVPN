// What every feature shares about VPNs: words, numbers, dates, routes and the cards that show up on several screens.
plugins {
    id("balloon.compose")
    id("balloon.serialization")
}

dependencies {
    api(project(":core-domain"))
    api(project(":core-designsystem"))
    implementation(libs.androidx.core)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    api(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.zxing.core)
    testImplementation(libs.junit)
}
