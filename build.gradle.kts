import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("jvm") version "2.3.20"
    id("com.gradleup.shadow") version "8.3.10"
}

repositories {
    mavenCentral()
}

val jVersion = 17

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
    }
    jvmToolchain(jVersion)
}

tasks.withType<Test>().configureEach {
     javaLauncher = javaToolchains.launcherFor {
         languageVersion = JavaLanguageVersion.of(jVersion)
     }
    jvmArgs(
        // "-Dcom.sun.management.jmxremote",
        // "-Dcom.sun.management.jmxremote.port=9010",
        // "-Dcom.sun.management.jmxremote.rmi.port=9010",
        // "-Dcom.sun.management.jmxremote.authenticate=false",
        // "-Dcom.sun.management.jmxremote.ssl=false",
        // "-Djava.rmi.server.hostname=172.27.236.32"
        // "-XX:-Inline"
    )
    testLogging {
        events("passed", "skipped", "failed")
        // The whole stack trace of a failure in the console, not only its first line
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
    useJUnitPlatform()
    maxHeapSize = "64g"
    // The graphs and time series of STGraph of the tests apart from those of the evaluation (see STGRAPH_RUNS in TestConfig.kt)
    systemProperty("stgraph.runs", "true")
}

dependencies {
    implementation("org.apache.commons:commons-lang3:3.20.0")
    implementation("org.rocksdb:rocksdbjni:10.5.1")
    implementation("org.json:json:20250107")
    implementation("org.locationtech.jts:jts-core:1.20.0")
    implementation("org.locationtech.jts.io:jts-io-common:1.20.0")
    implementation("com.fasterxml.jackson.module:jackson-module-kotlin:2.21.1")
    implementation("com.fasterxml.jackson.core:jackson-databind:2.21.1")
    implementation("com.fasterxml.jackson.core:jackson-core:2.21.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")
    implementation("org.slf4j:slf4j-simple:2.0.17")
    implementation("org.yaml:snakeyaml:2.6")
    implementation("org.postgresql:postgresql:42.7.3")
    implementation("org.neo4j.driver:neo4j-java-driver-slim:4.4.21")

    testImplementation("org.jetbrains.kotlin:kotlin-test")
    // Extraction of the downloaded datasets in the evaluation
    testImplementation("org.apache.commons:commons-compress:1.27.1")
    testImplementation(platform("org.junit:junit-bom:6.0.3"))
    testImplementation("org.junit.jupiter:junit-jupiter-api")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testRuntimeOnly("org.junit.jupiter:junit-jupiter-engine")
}

tasks.jar {
    exclude("datasets/**")
}

// The downloader of the datasets, of the evaluation and of downloadDataset.sh (src/test/kotlin/.../evaluation/Download.kt)
tasks.register<JavaExec>("downloadDataset") {
    description = "Downloads a dataset into datasets/original: --args=\"<dataset> <size or file>\" (e.g., smartbench small)"
    group = "evaluation"
    classpath = sourceSets.test.get().runtimeClasspath
    mainClass = "it.unibo.tests.evaluation.DownloadKt"
    javaLauncher = javaToolchains.launcherFor {
        languageVersion = JavaLanguageVersion.of(jVersion)
    }
    workingDir = projectDir
}

// Only the reads of MIMIC-IV from PostgreSQL, into the local copies the ingestions read (src/test/kotlin/.../mimic/MimicCache.kt)
tasks.register<JavaExec>("mimicCache") {
    description = "Reads MIMIC-IV from PostgreSQL into datasets/original/mimic/cache, without loading any system: --args=\"<size> ...\" (default: datasets.mimic.sizes)"
    group = "evaluation"
    classpath = sourceSets.test.get().runtimeClasspath
    mainClass = "it.unibo.tests.mimic.MimicCacheKt"
    javaLauncher = javaToolchains.launcherFor {
        languageVersion = JavaLanguageVersion.of(jVersion)
    }
    workingDir = projectDir
}

// Only the reads of PeMS from PostgreSQL, into the local copies the ingestions read (src/test/kotlin/.../pems/PemsCache.kt)
tasks.register<JavaExec>("pemsCache") {
    description = "Reads PeMS from PostgreSQL into datasets/original/pems/cache, without loading any system: --args=\"<size> ...\" (default: datasets.pems.sizes)"
    group = "evaluation"
    classpath = sourceSets.test.get().runtimeClasspath
    mainClass = "it.unibo.tests.pems.PemsCacheKt"
    javaLauncher = javaToolchains.launcherFor {
        languageVersion = JavaLanguageVersion.of(jVersion)
    }
    workingDir = projectDir
}

// Before the tests: the clusters of STGraph of the setups of stgraphRuns up and running (started if not), left so
tasks.register<JavaExec>("clusters") {
    description = "Starts the clusters of STGraph of the setups of stgraphRuns (src/main/resources/test_config.yml), if not running"
    classpath = sourceSets.test.get().runtimeClasspath
    mainClass = "it.unibo.tests.evaluation.SwarmKt"
    javaLauncher = javaToolchains.launcherFor { languageVersion = JavaLanguageVersion.of(jVersion) }
    workingDir = projectDir
}
tasks.named<Test>("test") { dependsOn("clusters") }

// The evaluation of STGraph and of its competitors, configured by the evaluation section of
// test_config.yml (evaluation/README.md), with both phases or only one of them. Not tests: the CI does not run them.
mapOf(
    "evaluate" to ("Runs every combination of the parameters of the evaluation section of src/main/resources/test_config.yml" to listOf()),
    "evaluateIngestion" to ("As evaluate, only the ingestion" to listOf("ingestion")),
    "evaluateQueries" to ("As evaluate, only the queries, on the data already loaded" to listOf("queries"))
).forEach { (name, task) ->
    tasks.register<JavaExec>(name) {
        description = task.first
        group = "evaluation"
        classpath = sourceSets.test.get().runtimeClasspath
        mainClass = "it.unibo.tests.evaluation.EvaluationKt"
        args(task.second)
        javaLauncher = javaToolchains.launcherFor {
            languageVersion = JavaLanguageVersion.of(jVersion)
        }
        workingDir = projectDir
        // The heap of the evaluation, i.e., of STGraph: 64g, or -PevaluationHeap (e.g., 3g, in a memory budget)
        maxHeapSize = providers.gradleProperty("evaluationHeap").getOrElse("64g")
    }
}

defaultTasks("clean", "build", "check")
