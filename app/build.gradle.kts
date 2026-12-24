import java.util.Properties

// The app itself: it puts the features together and decides which backend they talk to.
plugins {
    id("balloon.app")
    id("balloon.screens")
}

// The signing key never enters this repository. Without it a release build is left unsigned.
val signing = Properties().apply {
    val file = file(System.getenv("BALLOON_SIGNING") ?: rootProject.file("keystore.properties").path)
    if (file.exists()) file.inputStream().use(::load)
}

android {
    namespace = "com.balloonvpn.app"

    defaultConfig {
        applicationId = "com.balloonvpn.app"
        versionCode = 1
        versionName = "0.1.0"
    }

    // "demo" talks to data-demo. A real product flavour brings its own implementations of the
    // contracts in core-domain and nothing else in the app has to change. See docs/ARCHITECTURE.md.
    flavorDimensions += "backend"
    productFlavors {
        create("demo") {
            dimension = "backend"
            applicationIdSuffix = ".demo"
            versionNameSuffix = "-demo"
        }
    }

    signingConfigs {
        if (signing.isNotEmpty()) create("release") {
            storeFile = file(signing.getProperty("storeFile"))
            storePassword = signing.getProperty("storePassword")
            keyAlias = signing.getProperty("keyAlias")
            keyPassword = signing.getProperty("keyPassword")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release")
        }
    }

    packaging { resources.excludes += setOf("META-INF/*.version", "META-INF/{AL2.0,LGPL2.1}", "kotlin/**", "DebugProbesKt.bin") }
    dependenciesInfo { includeInApk = false }
    lint {
        abortOnError = true
        checkDependencies = true
    }
}

dependencies {
    implementation(project(":core-model"))
    implementation(project(":core-domain"))
    implementation(project(":core-device"))
    implementation(project(":core-designsystem"))
    implementation(project(":core-ui"))
    implementation(project(":feature-onboarding"))
    implementation(project(":feature-auth"))
    implementation(project(":feature-home"))
    implementation(project(":feature-servers"))
    implementation(project(":feature-store"))
    implementation(project(":feature-subscriptions"))
    implementation(project(":feature-wallet"))
    implementation(project(":feature-club"))
    implementation(project(":feature-support"))
    implementation(project(":feature-profile"))
    implementation(project(":feature-settings"))
    implementation(project(":feature-widgets"))
    "demoImplementation"(project(":data-demo"))

    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.animation)
    implementation(libs.compose.material3)
    implementation(libs.androidx.core)
    implementation(libs.androidx.splashscreen)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.hilt.viewmodel)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.hilt.testing)
    testImplementation(libs.androidx.glance.appwidget)
    testImplementation(libs.kotlinx.coroutines.test)
    kspTest(libs.hilt.compiler)
}
