plugins {
    kotlin("jvm") version "2.4.21"
    `java-library`
}

group = "winterliy.nationing"
version = "0.1.0-SNAPSHOT"

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:26.3.build.218-stable")
}

tasks.processResources {
    filesMatching("plugin.yml") { expand("version" to project.version) }
}

kotlin {
    jvmToolchain(25)
}

java {
    withSourcesJar()
}

tasks.test {
    useJUnitPlatform()
}
