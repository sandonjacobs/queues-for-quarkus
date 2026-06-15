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

val quarkusGeneratedAvro = layout.buildDirectory.dir("classes/java/quarkus-generated-sources/avdl")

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

