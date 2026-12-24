// Android libraries.
plugins { id("com.android.library") }

android {
    namespace = "com.balloonvpn." + project.name.replace('-', '.')
    compileSdk { version = release(COMPILE_SDK) { minorApiLevel = COMPILE_SDK_MINOR } }
    defaultConfig { minSdk = MIN_SDK }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    androidResources { enable = true }
    lint { targetSdk = TARGET_SDK }
}
