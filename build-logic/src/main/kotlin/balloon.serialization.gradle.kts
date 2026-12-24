// Android modules with @Serializable types of their own.
plugins { id("org.jetbrains.kotlin.plugin.serialization") }

dependencies { "implementation"(lib("kotlinx-serialization-json")) }
