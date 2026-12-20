import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension
import org.springframework.boot.gradle.plugin.SpringBootPlugin

plugins {
    kotlin("jvm") version "2.2.21" apply false
    kotlin("plugin.spring") version "2.2.21" apply false
    id("org.springframework.boot") version "3.5.16" apply false
}

subprojects {
    apply(plugin = "org.jetbrains.kotlin.jvm")

    repositories {
        mavenCentral()
    }

    extensions.configure<KotlinJvmProjectExtension> {
        jvmToolchain(21)
    }

    dependencies {
        "implementation"(platform(SpringBootPlugin.BOM_COORDINATES))
    }
}

project(":api-contract") {
    dependencies {
        "implementation"("jakarta.validation:jakarta.validation-api")
        "implementation"("org.springframework:spring-context")
        "implementation"("org.springframework:spring-web")
    }
}

configure(subprojects.filter { it.name != "api-contract" }) {
    apply(plugin = "org.jetbrains.kotlin.plugin.spring")
    apply(plugin = "org.springframework.boot")

    dependencies {
        "implementation"(project(":api-contract"))
        "implementation"("org.springframework.boot:spring-boot-starter-validation")
        "implementation"("org.springframework.boot:spring-boot-starter-webflux")
        "implementation"("com.fasterxml.jackson.module:jackson-module-kotlin")
        "implementation"(kotlin("reflect"))
    }
}
