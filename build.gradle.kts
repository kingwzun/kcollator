import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.vanniktech.maven.publish)
}

group = "io.github.kingwzun"
version = "0.1.0"

kotlin {
    applyDefaultHierarchyTemplate()

    android {
        namespace = "dev.kcollator"
        compileSdk = 35
        minSdk = 21
    }

    jvm {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    iosArm64()
    iosSimulatorArm64()
    iosX64()
    macosArm64()

    js {
        browser()
        nodejs()
    }

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser()
        nodejs()
    }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.kotlin.stdlib)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}

mavenPublishing {
    publishToMavenCentral()

    val hasSigningConfig =
        providers.gradleProperty("signingInMemoryKey").isPresent ||
            providers.gradleProperty("signing.keyId").isPresent ||
            providers.gradleProperty("signing.gnupg.keyName").isPresent
    if (hasSigningConfig) {
        signAllPublications()
    }

    coordinates(group.toString(), rootProject.name, version.toString())

    pom {
        name.set("kcollator")
        description.set("Zero-dependency locale-aware & natural numeric string collation for Kotlin Multiplatform.")
        inceptionYear.set("2026")
        url.set("https://github.com/kingwzun/kcollator")
        licenses {
            license {
                name.set("The Apache License, Version 2.0")
                url.set("http://www.apache.org/licenses/LICENSE-2.0")
                distribution.set("repo")
            }
        }
        developers {
            developer {
                id.set("kingwzun")
                name.set("kingwzun")
                url.set("https://github.com/kingwzun")
            }
        }
        scm {
            url.set("https://github.com/kingwzun/kcollator")
            connection.set("scm:git:https://github.com/kingwzun/kcollator.git")
            developerConnection.set("scm:git:https://github.com/kingwzun/kcollator.git")
        }
    }
}
