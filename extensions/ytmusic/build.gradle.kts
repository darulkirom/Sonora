plugins {
    alias(libs.plugins.android.application)
}

val appVersionCode = providers.gradleProperty("appVersionCode").orNull?.toIntOrNull() ?: 1

android {
    namespace = "com.sonora.ext.ytmusic"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.sonora.ext.ytmusic"
        minSdk = 31
        targetSdk = 36
        versionCode = appVersionCode
        versionName = "0.1.$appVersionCode"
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
            // Not minified: the host loads YoutubeMusicExtension by its class name.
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

dependencies {
    // Provided by the Sonora host app at runtime (parent class loader).
    compileOnly(project(":extension-api"))
}
