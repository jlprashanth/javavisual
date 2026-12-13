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

// The catalog is test data: tests read it from docs/, it is never retyped. The oracle (real Node.js and the real
// TypeScript compiler, installed with `npm install` in scripts/ts-tools) is test-time only; without it the
// differential tests report that they could not run and the recorded output stands alone (ARCHITECTURE section 15.2).
val catalogDir = rootProject.layout.projectDirectory.dir("docs/catalog-ts")
val toolsDir = rootProject.layout.projectDirectory.dir("scripts/ts-tools")

tasks.test {
    inputs.dir(catalogDir).withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.file(toolsDir.file("oracle.mjs")).withPathSensitivity(PathSensitivity.RELATIVE)
    systemProperty("javavisual.catalogTsDir", catalogDir.asFile.absolutePath)
    systemProperty("javavisual.tsTools", toolsDir.asFile.absolutePath)
}
