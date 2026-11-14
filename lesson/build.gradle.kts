plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
}

java {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11)
    }
}

dependencies {
    implementation(project(":trace"))
    implementation(libs.kotlinx.serialization.json)
    testImplementation(project(":interp-java"))
    testImplementation(libs.junit)
}

// LessonAssetsTest compares every lesson program with the real JDK. The runner for that is a
// test source of :interp-java (INTERPRETER_SPEC section 10.2); it is compiled here a second
// time instead of being copied by hand.
val differentialRunner = tasks.register<Sync>("differentialRunner") {
    from(rootProject.layout.projectDirectory.dir("interp-java/src/test/kotlin")) {
        include("**/DifferentialRunner.kt")
    }
    into(layout.buildDirectory.dir("generated/differentialRunner"))
}

kotlin.sourceSets["test"].kotlin.srcDir(differentialRunner)

// The lesson files are test data: a lesson that breaks a validator rule fails the build.
val assetsDir = rootProject.layout.projectDirectory.dir("app/src/main/assets")

tasks.test {
    inputs.dir(assetsDir).withPathSensitivity(PathSensitivity.RELATIVE)
    systemProperty("javavisual.assetsDir", assetsDir.asFile.absolutePath)
}
