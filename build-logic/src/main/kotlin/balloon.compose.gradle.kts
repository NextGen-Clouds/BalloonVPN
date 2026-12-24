// Android libraries that draw with Compose.
plugins {
    id("balloon.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android { buildFeatures { compose = true } }

dependencies {
    "implementation"(platform(lib("compose-bom")))
    "implementation"(lib("compose-ui"))
    "implementation"(lib("compose-foundation"))
    "implementation"(lib("compose-animation"))
    "implementation"(lib("compose-material3"))
}
