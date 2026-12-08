import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
}

// CI passes -PbuildNumber=<run number>; the app compares it with the GitHub release tag.
val buildNumber = providers.gradleProperty("buildNumber").orNull?.toIntOrNull() ?: 1

android {
    namespace = "com.sonora.ext.ytmusic"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.sonora.ext.ytmusic"
        minSdk = 31
        targetSdk = 36
        versionCode = buildNumber
        versionName = "0.2.$buildNumber"
    }

    signingConfigs {
        create("aosp") {
            storeFile = rootProject.file("keystore/testkey.p12")
            storeType = "pkcs12"
            storePassword = "android"
            keyAlias = "testkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("aosp")
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("aosp")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    // Provided by the Sonora host app at runtime (parent class loader).
    compileOnly(project(":extension-api"))
}
