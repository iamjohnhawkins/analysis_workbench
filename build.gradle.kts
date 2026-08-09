plugins {
    kotlin("jvm") version "2.1.20"
    application
}

group = "uk.co.intelligenceworkbench"
version = "0.1.0"

repositories {
    mavenCentral()
}

dependencies {
    implementation(kotlin("stdlib"))

    // PDF text extraction
    implementation("org.apache.pdfbox:pdfbox:3.0.5")

    // JSON serialisation
    implementation("com.fasterxml.jackson.module:jackson-module-kotlin:2.19.0")
    implementation("com.fasterxml.jackson.datatype:jackson-datatype-jsr310:2.19.0")

    // Neo4j
    implementation("org.neo4j.driver:neo4j-java-driver:6.0.1")

    // Logging
    implementation("org.slf4j:slf4j-simple:2.0.17")

    testImplementation(kotlin("test"))
}

kotlin {
    jvmToolchain(21)
}

application {
    mainClass.set("workbench.MainKt")
}

tasks.test {
    useJUnitPlatform()
}