// What belongs to the phone and stays the same in production: the app lock, the installed apps and the network.
plugins { id("balloon.hilt") }

dependencies {
    implementation(project(":core-domain"))
    implementation(libs.androidx.core)
    implementation(libs.kotlinx.coroutines.android)
}
