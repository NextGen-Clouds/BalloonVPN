// Colours, type, icons, motion, components and Balloon Buddy. It knows nothing about VPNs.
plugins {
    id("balloon.compose")
    id("balloon.screens")
}

dependencies {
    implementation(libs.androidx.core)
    implementation(libs.androidx.activity.compose)
}
