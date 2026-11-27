plugins {
    id("com.android.application") version "9.3.1" apply false
    id("org.jetbrains.kotlin.android") version "2.4.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.21" apply false
}
layout.buildDirectory.set(file("../build/native"))
subprojects { layout.buildDirectory.set(rootProject.layout.buildDirectory.dir(name)) }
