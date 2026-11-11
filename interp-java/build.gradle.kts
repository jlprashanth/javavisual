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
    implementation(libs.kotlinx.collections.immutable)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.serialization.json)
}

// The catalog and the spec are test data: tests read them from docs/, they are never retyped.
val catalogDir = rootProject.layout.projectDirectory.dir("docs/catalog")
val interpreterSpec = rootProject.layout.projectDirectory.file("docs/INTERPRETER_SPEC.md")

tasks.test {
    inputs.dir(catalogDir).withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.file(interpreterSpec).withPathSensitivity(PathSensitivity.RELATIVE)
    systemProperty("javavisual.catalogDir", catalogDir.asFile.absolutePath)
    systemProperty("javavisual.interpreterSpec", interpreterSpec.asFile.absolutePath)
}

// Run once, by hand, to refresh src/main/resources/jdk-classes.txt and jdk-members.txt.
tasks.register<JavaExec>("generateJdkNames") {
    group = "build setup"
    description = "Regenerates jdk-classes.txt and jdk-members.txt from the JDK that runs Gradle."
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("com.javavisual.interp.java.JdkNamesGenerator")
    args(layout.projectDirectory.dir("src/main/resources").asFile.absolutePath)
}
