import java.io.File

plugins {
    java
    id("io.quarkus")
    idea
}

repositories {
    mavenCentral()
    mavenLocal()
    maven("https://packages.confluent.io/maven/")
}

val quarkusPlatformGroupId: String by project
val quarkusPlatformArtifactId: String by project
val quarkusPlatformVersion: String by project

dependencies {
    implementation("io.quarkus:quarkus-confluent-registry-avro")
    implementation("io.quarkus:quarkus-avro")
    implementation("io.confluent:kafka-avro-serializer:8.2.0")
    implementation("org.apache.avro:avro:1.12.0")
    implementation(enforcedPlatform("${quarkusPlatformGroupId}:quarkus-camel-bom:${quarkusPlatformVersion}"))
    implementation(enforcedPlatform("${quarkusPlatformGroupId}:${quarkusPlatformArtifactId}:${quarkusPlatformVersion}"))
    implementation("io.quarkus:quarkus-rest")
    implementation("io.quarkus:quarkus-messaging-kafka")
    implementation("io.quarkus:quarkus-arc")
    implementation("io.quarkus:quarkus-config-yaml")
    implementation("net.datafaker:datafaker:2.4.2")
    testImplementation("io.quarkus:quarkus-junit")
    testImplementation("io.rest-assured:rest-assured")
}

group = "dev.sandonjacobs"
version = "1.0.0-SNAPSHOT"

java {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
    options.compilerArgs.add("-parameters")
}

val quarkusGeneratedAvro = layout.buildDirectory.dir("classes/java/quarkus-generated-sources/avsc")

sourceSets {
    main {
        java {
            srcDir(quarkusGeneratedAvro)
        }
    }
}

idea {
    module {
        generatedSourceDirs.add(quarkusGeneratedAvro.get().asFile)
    }
}


fun loadDotEnv(): Map<String, String> {
    val envVars = mutableMapOf<String, String>()
    val envFile = File("${projectDir}/.env")
    if (envFile.exists()) {
        envFile.forEachLine { line ->
            val trimmed = line.trim()
            if (trimmed.isNotEmpty() && !trimmed.startsWith("#") && trimmed.contains("=")) {
                val parts = trimmed.split("=", limit = 2)
                val key = parts[0].trim()
                val value = parts[1].trim().removeSurrounding("\"")
                envVars[key] = value
            }
        }
    }
    return envVars
}

tasks.withType<JavaCompile>().configureEach {
    loadDotEnv().forEach { (k, v) -> System.setProperty(k, v) }
}

tasks.quarkusDev {
    environmentVariables.set(loadDotEnv())
}

