import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension
import org.springframework.boot.gradle.plugin.SpringBootPlugin

plugins {
    kotlin("jvm") version "2.4.21" apply false
    kotlin("plugin.spring") version "2.4.21" apply false
    id("org.springframework.boot") version "4.2.1" apply false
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
        "implementation"("tools.jackson.module:jackson-module-kotlin")
        "implementation"(kotlin("reflect"))
    }
}

configure(listOf(project(":product-api"), project(":price-api"), project(":inventory-api"), project(":review-api"))) {
    dependencies {
        "implementation"("org.springframework.boot:spring-boot-starter-webmvc")
    }
}

project(":aggregator") {
    dependencies {
        "implementation"("org.springframework.boot:spring-boot-starter-webflux")
        "implementation"("org.springframework.boot:spring-boot-starter-webclient")
        "implementation"("org.springframework.boot:spring-boot-starter-actuator")
        "testImplementation"("org.springframework.boot:spring-boot-starter-webflux-test")
        "testImplementation"("io.projectreactor:reactor-test")
        "testRuntimeOnly"("org.junit.platform:junit-platform-launcher")
    }

    tasks.named<Test>("test") {
        useJUnitPlatform()
    }
}
