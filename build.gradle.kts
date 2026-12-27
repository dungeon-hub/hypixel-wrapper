import net.thebugmc.gradle.sonatypepublisher.PublishingType

plugins {
    id("java-library")
    id("net.thebugmc.gradle.sonatype-central-portal-publisher").version("1.2.4")
    kotlin("jvm") version "2.3.10"
}

group = "net.dungeon-hub"
val artifactId = "hypixel-wrapper"
version = "0.8.0"
description = "A simple Kotlin wrapper for the Hypixel API, including a cache."

repositories {
    maven {
        url = uri("https://repo.hypixel.net/repository/Hypixel/")
        name = "Hypixel Repository"
    }

    mavenCentral()
}

dependencies {
    //Functionality
    api("net.hypixel:hypixel-api-core:4.4")
    api("me.nullicorn:Nedit:2.2.0")
    api("com.google.code.gson:gson:2.14.0")

    //HTTP Client
    implementation("io.ktor:ktor-client-content-negotiation:3.3.3")
    implementation("io.ktor:ktor-client-core:3.3.3")
    implementation("io.ktor:ktor-client-java:3.3.3")

    //Logging
    implementation("org.slf4j:slf4j-api:2.0.20")

    //Database
    implementation("org.mongodb:mongodb-driver-sync:5.14.0")
    testImplementation("de.flapdoodle.embed:de.flapdoodle.embed.mongo:4.33.0")

    //Testing
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testImplementation(kotlin("test"))
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")
    testImplementation("io.ktor:ktor-client-mock:3.3.3")
    testImplementation("org.mockito.kotlin:mockito-kotlin:6.4.0")
    testImplementation("io.mockk:mockk:1.14.11")
}

centralPortal {
    name = artifactId
    publishingType = PublishingType.USER_MANAGED

    pom {
        name = artifactId
        description = project.description
        url = "https://github.com/dungeon-hub/hypixel-wrapper"

        organization {
            name = "Dungeon Hub"
            url = "https://dungeon-hub.net/"
        }

        scm {
            url = "https://github.com/dungeon-hub/hypixel-wrapper"
            connection = "scm:git://github.com:dungeon-hub/hypixel-wrapper.git"
            developerConnection = "scm:git://github.com:dungeon-hub/hypixel-wrapper.git"
        }

        developers {
            developer {
                id = "taubsie"
                name = "Taubsie"
                email = "taubsie@dungeon-hub.net"
                url = "https://github.com/Taubsie/"
                organizationUrl = "https://dungeon-hub.net/"
            }
        }

        licenses {
            license {
                name = "GPL-3.0"
                url = "https://www.gnu.org/licenses/gpl-3.0"
                distribution = "https://www.gnu.org/licenses/gpl-3.0.txt"
            }
        }
    }
}

kotlin {
    jvmToolchain(25)
    compilerOptions {
        freeCompilerArgs.add("-Xjvm-default=all")
    }
}

java {
    withJavadocJar()
    withSourcesJar()
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
}

tasks.withType<Javadoc> {
    options.encoding = "UTF-8"
}

tasks.test {
    useJUnitPlatform()
    minHeapSize = "512m"
    maxHeapSize = "2048m"
}
