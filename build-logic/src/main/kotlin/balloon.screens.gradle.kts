// Interface tests on the JVM: Robolectric draws the real Compose screens and Roborazzi saves the pictures.
pluginManager.withPlugin("com.android.library") { configure<com.android.build.api.dsl.LibraryExtension> { testOptions.unitTests.isIncludeAndroidResources = true } }
pluginManager.withPlugin("com.android.application") { configure<com.android.build.api.dsl.ApplicationExtension> { testOptions.unitTests.isIncludeAndroidResources = true } }

tasks.withType<Test>().configureEach {
    systemProperty("robolectric.graphicsMode", "NATIVE")
    systemProperty("robolectric.pixelCopyRenderMode", "hardware")
    systemProperty("roborazzi.test.record", "true")
    systemProperty("pictures", layout.buildDirectory.dir("pictures").get().asFile.path)
    maxHeapSize = "2g"
    // each needs more than one core and up to two gigabytes
    maxParallelForks = if (Runtime.getRuntime().availableProcessors() >= 4) 2 else 1
}

dependencies {
    "testImplementation"(platform(lib("compose-bom")))
    "testImplementation"(lib("junit"))
    "testImplementation"(lib("robolectric"))
    "testImplementation"(lib("roborazzi"))
    "testImplementation"(lib("roborazzi-compose"))
    "testImplementation"(lib("compose-ui-test-junit4"))
    "debugImplementation"(lib("compose-ui-test-manifest"))
}
