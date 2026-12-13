import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

// -PunlockAll=true makes a verification build: every lesson and every phase is open.
val unlockAll = providers.gradleProperty("unlockAll").orNull == "true"
// A device-check build (-PdeviceCheck=true, or any -PunlockAll=true build) is a separate app:
// its own application ID, so its own data, and its own name on the launcher. The learner's
// progress lives only in the normal build (no property), which is never used for checks.
val deviceCheck = unlockAll || providers.gradleProperty("deviceCheck").orNull == "true"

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
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // Never true in a release build.
        buildConfigField("boolean", "UNLOCK_ALL", "false")
        manifestPlaceholders["appLabel"] = "JavaVisual"
    }

    buildTypes {
        debug {
            buildConfigField("boolean", "UNLOCK_ALL", unlockAll.toString())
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
    implementation(project(":interp-ts"))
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
    // The on-device check (M14b): the test APK only, never part of the app.
    androidTestImplementation(libs.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.ext.junit)
    debugImplementation(libs.androidx.compose.ui.tooling)
}

// ---- The on-device check (M14b) ----
// `:lesson:generateDeviceCheckData` writes devicecheck.json on the desktop (every catalog and lesson
// program with the real JDK's output). It is packaged in the test APK's assets, never in the app's.
abstract class PackageDeviceCheckData : DefaultTask() {
    @get:InputFile
    abstract val data: RegularFileProperty

    @get:OutputDirectory
    abstract val assets: DirectoryProperty

    @TaskAction
    fun copy() {
        val target = assets.get().asFile
        target.deleteRecursively()
        target.mkdirs()
        data.get().asFile.copyTo(target.resolve("devicecheck.json"), overwrite = true)
    }
}

val packageDeviceCheckData = tasks.register<PackageDeviceCheckData>("packageDeviceCheckData") {
    dependsOn(":lesson:generateDeviceCheckData")
    data.set(rootProject.layout.projectDirectory.file("lesson/build/devicecheck/devicecheck.json"))
    assets.set(layout.buildDirectory.dir("generated/devicecheck/assets"))
}

androidComponents {
    onVariants { variant ->
        variant.androidTest?.sources?.assets?.addGeneratedSourceDirectory(packageDeviceCheckData, PackageDeviceCheckData::assets)
    }
}

// Connected tests install the app under test, run, and remove it again. They must never do that to
// the learner's own app (com.javavisual.app): they run only in the check build, whose application ID
// is com.javavisual.app.check and whose data may be cleared or removed freely. A build without
// -PdeviceCheck=true (or -PunlockAll=true) refuses to touch a device, before any task has run.
fun touchesDevice(taskName: String) =
    taskName.startsWith("connected") || (taskName.startsWith("install") && taskName.endsWith("AndroidTest"))

val deviceCheckRefusal = "A connected test installs and removes an app on the phone. It is allowed only for the check app " +
    "(com.javavisual.app.check), never for the learner's app: add -PdeviceCheck=true."

gradle.taskGraph.whenReady {
    if (!deviceCheck && allTasks.any { it.path.startsWith(":app:") && touchesDevice(it.name) }) {
        throw GradleException(deviceCheckRefusal)
    }
}

tasks.configureEach {
    if (touchesDevice(name)) {
        val allowed = deviceCheck
        val refusal = deviceCheckRefusal
        doFirst { if (!allowed) throw GradleException(refusal) }
    }
}

// The gate compiles the on-device test too, so that it cannot rot between device runs.
tasks.named("check") {
    dependsOn("compileDebugAndroidTestKotlin")
}
