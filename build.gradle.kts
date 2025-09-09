plugins {
    `java-library`
    `maven-publish`
    id("com.gradleup.shadow") version "9.0.0-beta11"
}

repositories {
    mavenLocal()
    mavenCentral()
    gradlePluginPortal()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://repo.maven.apache.org/maven2/")
    maven("https://repo.blueberrymc.net/repository/maven-public/")

}

dependencies {
    compileOnly(libs.io.papermc.paper.paper.api)
    implementation("org.javassist:javassist:3.30.2-GA")
    implementation("net.blueberrymc:native-util:2.1.2")
}

group = "com.github.azuazu3939"
version = "1.0.0"
description = "MythicLogger"

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(21))
}

tasks {
    processResources {
        filteringCharset = "UTF-8"
        from(sourceSets.main.get().resources.srcDirs) {
            include("**")

            val tokenReplacementMap = mapOf(
                "version" to project.version,
                "name" to project.rootProject.name,
            )

            filter<org.apache.tools.ant.filters.ReplaceTokens>("tokens" to tokenReplacementMap)
        }

        duplicatesStrategy = DuplicatesStrategy.INCLUDE

        from(projectDir) { include("LICENSE") }
    }
    build {
        dependsOn(shadowJar)
    }

    shadowJar {
        relocate("javassist", "com.github.azuazu3939.lib.combatmath.libs.javassist")
        archiveClassifier.set("")
    }
}
