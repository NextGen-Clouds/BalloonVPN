import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.getByType

internal const val COMPILE_SDK = 37
internal const val COMPILE_SDK_MINOR = 2
internal const val TARGET_SDK = 36
internal const val MIN_SDK = 26

internal fun Project.lib(alias: String) =
    extensions.getByType<VersionCatalogsExtension>().named("libs").findLibrary(alias).get()
