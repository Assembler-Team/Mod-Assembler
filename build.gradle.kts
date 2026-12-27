plugins {
    `java-gradle-plugin`
    `maven-publish`
    id("co.uzzu.dotenv.gradle") version "4.0.0"
}

val modAssemblerId = "com.macuguita.mod-assembler"

repositories {
    mavenCentral()
    maven("https://maven.fabricmc.net/") {
        content { includeGroup("net.fabricmc") }
    }
}

dependencies {
    testImplementation(platform("org.junit:junit-bom:5.13.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    // The parsers the real loaders use, to prove they can read our output.
    testImplementation("com.google.code.gson:gson:2.11.0")
    testImplementation("com.electronwill.night-config:toml:3.8.1")
    testImplementation("net.fabricmc:fabric-loader:0.20.1")
    testImplementation("org.apache.maven:maven-artifact:3.8.5")
}

java {
    withSourcesJar()
    withJavadocJar()
}

tasks.withType<JavaCompile>().configureEach {
    options.release = 17
    options.encoding = "UTF-8"
    // Shows real parameter names in IDEs and build script errors.
    options.compilerArgs.add("-parameters")
}

tasks.javadoc {
    (options as StandardJavadocDocletOptions).addStringOption("Xdoclint:all,-missing", "-quiet")
}

tasks.validatePlugins {
    enableStricterValidation = true
    failOnWarning = true
}

// Fletching Table needs Java 21, everything else is tested on the Java version running Gradle.
val java21Home = javaToolchains.launcherFor { languageVersion = JavaLanguageVersion.of(21) }
    .map { it.metadata.installationPath.asFile.path }

tasks.test {
    useJUnitPlatform()
    inputs.property("java21Home", java21Home)
    systemProperty("java21Home", java21Home.get())
    systemProperty("pluginId", modAssemblerId)
}

tasks.withType<Jar>().configureEach {
    from("LICENSE") { into("META-INF") }
}

gradlePlugin {
    plugins.create("modAssembler") {
        id = modAssemblerId
        implementationClass = "com.macuguita.modassembler.ModAssemblerPlugin"
        displayName = "Mod Assembler"
        description = "Define fabric.mod.json, neoforge.mods.toml and mods.toml once, in your Gradle build script."
    }
}

publishing {
    publications.withType<MavenPublication>().configureEach {
        pom {
            licenses {
                license {
                    name = "EUPL-1.2"
                    url = "https://joinup.ec.europa.eu/software/page/eupl"
                }
            }
            developers {
                developer {
                    name = "macuguita"
                    url = "https://macuguita.com/"
                }
                developer {
                    name = "To0pa"
                    url = "https://to0pa.net/"
                }
            }
        }
    }
    repositories {
        maven {
            name = "macuguita"
            url = uri("https://maven.macuguita.com/releases")

            credentials {
                username = env.fetchOrNull("MAVEN_USERNAME")
                password = env.fetchOrNull("MAVEN_PASSWORD")
            }
        }
    }
}
