plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.javavisual.app"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.javavisual.app"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "0.1"
        // Never true in a release build.
        buildConfigField("boolean", "UNLOCK_ALL", "false")
        manifestPlaceholders["appLabel"] = "JavaVisual"
    }

    buildTypes {
        debug {
            // -PunlockAll=true makes a verification build: every lesson and every phase is open.
            val unlockAll = providers.gradleProperty("unlockAll").orNull == "true"
            buildConfigField("boolean", "UNLOCK_ALL", unlockAll.toString())
            // A device-check build (-PdeviceCheck=true, or any -PunlockAll=true build) is a separate app:
            // its own application ID, so its own data, and its own name on the launcher. The learner's
            // progress lives only in the normal build (no property), which is never used for checks.
            val deviceCheck = unlockAll || providers.gradleProperty("deviceCheck").orNull == "true"
            if (deviceCheck) {
                applicationIdSuffix = ".check"
                manifestPlaceholders["appLabel"] = "JavaVisual Check"
            }
        }
        release {
            isMinifyEnabled = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(project(":trace"))
    implementation(project(":interp-java"))
    implementation(project(":lesson"))

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.collections.immutable)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
