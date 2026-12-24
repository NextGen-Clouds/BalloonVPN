plugins { `kotlin-dsl` }

dependencies {
    implementation(libs.plugin.android)
    implementation(libs.plugin.kotlin)
    implementation(libs.plugin.kotlin.serialization)
    implementation(libs.plugin.compose)
    implementation(libs.plugin.ksp)
    implementation(libs.plugin.hilt)
}
