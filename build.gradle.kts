import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile
import org.slf4j.helpers.Slf4jEnvUtil.slf4jVersion

val logstashlogbackVersion="9.0"
val tokensupportVersion = "6.0.12"
val tokensupporttestVersion = "2.0.5"
val oracle11Version="23.26.4.0.0"
val jakartaAnnotationApiVersion = "3.0.0"
val jakartaInjectApiVersion = "2.0.1"
val mockOAuth2ServerVersion = "8.1.0"
val springwebmvcpac4jVersion = "8.0.4"
val mockkVersion = "1.14.13"
val springmockkVersion = "5.0.1"
val commonsLang3Version = "3.18.0"

plugins {
    kotlin("jvm") version "2.5.0"
    kotlin("plugin.spring") version "2.5.0"
    kotlin("plugin.jpa") version "2.5.0"
    id("org.springframework.boot") version "4.2.1"
    id("io.spring.dependency-management") version "1.1.7"
    id("org.owasp.dependencycheck") version "13.1.0"
}

group = "no.nav.pensjon"
java.sourceCompatibility = JavaVersion.VERSION_25

repositories {
    mavenCentral()
    maven {
        url = uri("https://github-package-registry-mirror.gc.nav.no/cached/maven-release")
    }
}

dependencies {
    implementation("org.jetbrains.kotlin:kotlin-reflect")
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("org.springframework.boot:spring-boot-starter-webclient")
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.kafka:spring-kafka")
    implementation("com.oracle.database.jdbc:ojdbc11:${oracle11Version}")
    implementation("org.hibernate.validator:hibernate-validator:9.2.0.Final")
    implementation("org.apache.commons:commons-lang3:3.22.0")

    implementation("jakarta.annotation:jakarta.annotation-api:$jakartaAnnotationApiVersion")
    implementation("jakarta.persistence:jakarta.persistence-api:3.2.0")
    implementation("tools.jackson.module:jackson-module-kotlin")
    implementation("net.logstash.logback:logstash-logback-encoder:${logstashlogbackVersion}")
    implementation("io.micrometer:micrometer-registry-prometheus")
    implementation("no.nav.security:token-validation-core")
    implementation("no.nav.security:token-validation-spring:$tokensupportVersion")
    implementation("no.nav.security:token-validation-jaxrs:$tokensupportVersion")
    implementation("no.nav.security:token-client-spring:$tokensupportVersion")

    // mock - test
    testImplementation("no.nav.security:token-validation-test-support:${tokensupporttestVersion}")
    testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
    testImplementation("org.springframework.boot:spring-boot-starter-restclient-test")
    testImplementation("no.nav.security:mock-oauth2-server:${mockOAuth2ServerVersion}")
    testImplementation("no.nav.security:token-validation-spring-test:${tokensupportVersion}")
    testImplementation("com.ninja-squad:springmockk:${springmockkVersion}")
    testImplementation("org.pac4j:spring-webmvc-pac4j:${springwebmvcpac4jVersion}")
    testImplementation("org.springframework.kafka:spring-kafka-test")
    testImplementation("com.h2database:h2")
    testImplementation("io.mockk:mockk:$mockkVersion")
    testImplementation("org.junit.platform:junit-platform-suite-api")

}

tasks {
    withType<Test> {
        useJUnitPlatform()
        failFast = true
        testLogging {
            events("passed", "skipped", "failed")
            exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
        }
    }

    withType<KotlinJvmCompile>().configureEach {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_25)
            freeCompilerArgs.add("-Xjsr305=strict")
        }
    }

    withType<Jar> {
        archiveBaseName.set("sporingslogg")
    }

    withType<Wrapper> {
        gradleVersion = "9.9.4"
    }

    configurations.all {
        resolutionStrategy.eachDependency {
            if (requested.group == "org.apache.commons" && requested.module.toString() == "commons-lang") {
                useVersion(commonsLang3Version)
            }
        }
    }

}