plugins {
    application
    checkstyle
}

group = "org.example"
version = "1.0.0"

repositories {
    mavenCentral()
}

val javafxVersion = "21.0.13"
val currentOs = System.getProperty("os.name").lowercase()
val currentArch = System.getProperty("os.arch").lowercase()
val javafxPlatform: String = when {
    currentOs.contains("win") -> "win"
    currentOs.contains("mac") -> if (currentArch.contains("aarch64")) "mac-aarch64" else "mac"
    else -> if (currentArch.contains("aarch64")) "linux-aarch64" else "linux"
}

val junitVersion = "5.11.4"
val jacksonVersion = "2.18.2"
val slf4jVersion = "2.0.16"
val logbackVersion = "1.5.12"
val h2Version = "2.3.232"

dependencies {
    // JavaFX. The platform-classified artifacts contain both the classes and the
    // native libraries for the current OS, which lets the app run from the classpath.
    listOf("base", "graphics", "controls", "fxml", "swing").forEach { module ->
        implementation("org.openjfx:javafx-$module:$javafxVersion:$javafxPlatform")
    }

    implementation("com.fasterxml.jackson.core:jackson-databind:$jacksonVersion")
    implementation("com.fasterxml.jackson.datatype:jackson-datatype-jsr310:$jacksonVersion")
    implementation("com.fasterxml.jackson.module:jackson-module-parameter-names:$jacksonVersion")

    implementation("org.slf4j:slf4j-api:$slf4jVersion")
    runtimeOnly("ch.qos.logback:logback-classic:$logbackVersion")

    // Embedded SQL engine used by the SQL Playground. It is *not* PostgreSQL; the UI
    // says so explicitly wherever engine-specific behaviour is shown.
    implementation("com.h2database:h2:$h2Version")

    // Optional real-PostgreSQL mode in the SQL Playground (external server, not bundled).
    implementation("org.postgresql:postgresql:42.7.4")

    testImplementation(platform("org.junit:junit-bom:$junitVersion"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testImplementation("org.junit.jupiter:junit-jupiter-params")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")

    val testcontainersVersion = "1.20.4"
    testImplementation("org.testcontainers:junit-jupiter:$testcontainersVersion")
    testImplementation("org.testcontainers:postgresql:$testcontainersVersion")
    testImplementation("org.testcontainers:kafka:$testcontainersVersion")
    testImplementation("org.testcontainers:rabbitmq:$testcontainersVersion")
    testImplementation("org.apache.kafka:kafka-clients:3.8.1")
    testImplementation("com.rabbitmq:amqp-client:5.22.0")

    testImplementation("org.testfx:testfx-core:4.0.18")
    testImplementation("org.testfx:testfx-junit5:4.0.18")
    testImplementation("org.testfx:openjfx-monocle:21.0.2")
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

application {
    mainClass = "org.example.interviewlab.Launcher"
    applicationDefaultJvmArgs = listOf("-Dfile.encoding=UTF-8", "-Xmx1g")
}

// `./gradlew run -Pselftest` opens the UI, verifies that the shell and dashboard build, and
// closes automatically. Useful for CI and for checking a fresh checkout.
tasks.named<JavaExec>("run") {
    if (project.hasProperty("selftest")) {
        systemProperty("interviewlab.selftest", "true")
        systemProperty("interviewlab.home",
            layout.buildDirectory.dir("selftest-home").get().asFile.absolutePath)
        standardInput = System.`in`
    }
    if (project.hasProperty("devhome")) {
        systemProperty("interviewlab.home",
            layout.buildDirectory.dir("run-home").get().asFile.absolutePath)
        systemProperty("javafx.cachedir",
            layout.buildDirectory.dir("openjfx-cache").get().asFile.absolutePath)
    }
    if (project.hasProperty("route")) {
        systemProperty("interviewlab.route", project.property("route").toString())
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.compilerArgs.add("-Xlint:deprecation")
}

checkstyle {
    toolVersion = "10.21.0"
    configFile = file("config/checkstyle/checkstyle.xml")
}

tasks.named<Checkstyle>("checkstyleMain") {
    source = fileTree("src/main/java/org/example/interviewlab/jdoc")
}
tasks.named<Checkstyle>("checkstyleTest") {
    source = fileTree("src/test/java/org/example/interviewlab/jdoc")
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
    maxHeapSize = "1g"
    systemProperty("java.awt.headless", "false")
    // JavaFX can only be initialized once per JVM. Isolate test classes so TestFX, the smoke
    // tests and Testcontainers do not fight over the toolkit.
    forkEvery = 1
    testLogging {
        events("failed", "skipped")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
        showStandardStreams = false
    }
}

tasks.test {
    // TestFX clicks rely on exact screen coordinates and are unreliable on HiDPI screens.
    // The same scenario runs headlessly on Monocle in headlessUiTest, which `check` depends on.
    filter {
        excludeTestsMatching("org.example.interviewlab.ui.TestFxWorkflowTest")
    }
}
val headlessUiTest = tasks.register<Test>("headlessUiTest") {
    group = "verification"
    description = "Runs TestFX UI scenarios headlessly with Monocle"
    testClassesDirs = sourceSets["test"].output.classesDirs
    classpath = sourceSets["test"].runtimeClasspath
    useJUnitPlatform()
    filter {
        includeTestsMatching("org.example.interviewlab.ui.TestFxWorkflowTest")
    }
    maxHeapSize = "1g"
    systemProperty("java.awt.headless", "true")
    systemProperty("testfx.headless", "true")
    systemProperty("testfx.robot", "glass")
    systemProperty("glass.platform", "Monocle")
    systemProperty("monocle.platform", "Headless")
    systemProperty("prism.order", "sw")
    systemProperty("javafx.cachedir",
        layout.buildDirectory.dir("javafx-cache").get().asFile.absolutePath)
    doFirst {
        layout.buildDirectory.dir("javafx-cache").get().asFile.mkdirs()
    }
    testLogging {
        events("failed", "skipped", "passed")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
        showStandardStreams = true
    }
}

tasks.check {
    dependsOn(headlessUiTest)
}

tasks.jar {
    manifest {
        attributes(
            "Implementation-Title" to "Java Interview Lab",
            "Implementation-Version" to project.version,
            "Main-Class" to "org.example.interviewlab.InterviewLabApplication",
        )
    }
}

// `./gradlew distZip` / `distTar` produce a runnable distribution with a launch
// script for the current platform, including all JavaFX native libraries.
distributions {
    main {
        contents {
            from("README.md") { into("") }
            from("docs") { into("docs") }
        }
    }
}
