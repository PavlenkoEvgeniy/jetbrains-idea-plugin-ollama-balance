plugins {
    id("java")
    id("org.jetbrains.intellij.platform") version "2.2.1"
}

group = providers.gradleProperty("pluginGroup").get()
version = providers.gradleProperty("pluginVersion").get()

repositories {
    mavenCentral()
    intellijPlatform {
        defaultRepositories()
    }
}

dependencies {
    intellijPlatform {
        intellijIdeaCommunity(providers.gradleProperty("platformVersion").get())
    }
    testImplementation("junit:junit:4.13.2")
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(providers.gradleProperty("javaVersion").get().toInt())
    }
}

tasks {
    compileJava {
        options.release = providers.gradleProperty("javaVersion").get().toInt()
    }
    compileTestJava {
        options.release = providers.gradleProperty("javaVersion").get().toInt()
    }
    test {
        useJUnit()
        testLogging {
            events("passed", "skipped", "failed")
        }
    }
    named("buildSearchableOptions") {
        enabled = false
    }
}

intellijPlatform {
    pluginConfiguration {
        name = providers.gradleProperty("pluginName").get()
        version = providers.gradleProperty("pluginVersion").get()
        ideaVersion {
            sinceBuild = "233"
            untilBuild = provider { null }
        }
    }
}
