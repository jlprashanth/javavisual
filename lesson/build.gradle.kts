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

// ---- The on-device check (milestone M14b) ----
// `devicecheck.json` holds every catalog program and every lesson program with what the real JDK
// prints for it. The instrumented test in :app packages it and compares it with what the
// interpreter prints on the Pixel 6. The generator reads the catalog and the lesson files, so
// nothing is retyped. The catalog parser and the JSON model are compiled here from their one
// source file each, as the differential runner is.
val catalogParserSource = tasks.register<Sync>("catalogParserSource") {
    from(rootProject.layout.projectDirectory.dir("interp-java/src/test/kotlin")) {
        include("**/CatalogParser.kt")
    }
    into(layout.buildDirectory.dir("generated/catalogParser"))
}

val deviceCheckModel = tasks.register<Sync>("deviceCheckModel") {
    from(rootProject.layout.projectDirectory.dir("app/src/androidTest/kotlin")) {
        include("**/DeviceCheckData.kt")
    }
    into(layout.buildDirectory.dir("generated/deviceCheckModel"))
}

kotlin.sourceSets["test"].kotlin.srcDir(catalogParserSource)
kotlin.sourceSets["test"].kotlin.srcDir(deviceCheckModel)

val catalogDirectory = rootProject.layout.projectDirectory.dir("docs/catalog")
val deviceCheckOutput = layout.buildDirectory.dir("devicecheck")

tasks.register<JavaExec>("generateDeviceCheckData") {
    group = "verification"
    description = "Writes devicecheck.json: every catalog and lesson program with the real JDK's output, for the on-device test."
    dependsOn(tasks.named("testClasses"))
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("com.javavisual.lesson.devicecheck.DeviceCheckGenerator")
    systemProperty("javavisual.assetsDir", assetsDir.asFile.absolutePath)
    systemProperty("javavisual.catalogDir", catalogDirectory.asFile.absolutePath)
    val outputFile = deviceCheckOutput.map { it.file("devicecheck.json").asFile.absolutePath }
    argumentProviders.add(CommandLineArgumentProvider { listOf(outputFile.get()) })
    inputs.dir(catalogDirectory).withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.dir(assetsDir).withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.files(sourceSets["test"].runtimeClasspath)
    // The JDK is the judge: a different JDK is a different answer.
    inputs.property("jdk", providers.provider { "${System.getProperty("java.vendor")} ${System.getProperty("java.version")}" })
    outputs.dir(deviceCheckOutput)
}
