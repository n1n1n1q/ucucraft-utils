plugins {
    java
    id("xyz.jpenilla.run-paper") version "2.3.1"
}

group = "com.ucucraft"
version = "1.0.0"

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://maven.maxhenkel.de/repository/public")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:26.2.build.87-stable")
    // Optional soft dependency: only used if Simple Voice Chat is installed.
    compileOnly("de.maxhenkel.voicechat:voicechat-api:2.6.20")
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
}

tasks {
    compileJava {
        options.encoding = "UTF-8"
        options.release.set(25)
    }
    processResources {
        val props = mapOf("version" to project.version)
        inputs.properties(props)
        filesMatching("plugin.yml") {
            expand(props)
        }
    }
    runServer {
        minecraftVersion("26.2")
    }
}
