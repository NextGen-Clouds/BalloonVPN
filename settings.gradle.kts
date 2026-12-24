pluginManagement {
    includeBuild("build-logic")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "BalloonVPN"

include(
    ":app",
    // contracts: no Android UI, no demo code
    ":core-model",
    ":core-domain",
    // what belongs to the phone, in the demo and in production
    ":core-device",
    // look and feel
    ":core-designsystem",
    ":core-ui",
    // the only module that knows the app is a demo
    ":data-demo",
    ":feature-onboarding",
    ":feature-auth",
    ":feature-home",
    ":feature-servers",
    ":feature-store",
    ":feature-subscriptions",
    ":feature-wallet",
    ":feature-club",
    ":feature-support",
    ":feature-profile",
    ":feature-settings",
    ":feature-widgets",
)
