plugins {
    java
    id("org.springframework.boot") version "4.2.0"
    id("io.spring.dependency-management") version "1.1.7"
}

group = "com.webcal"
version = "0.0.1-SNAPSHOT"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

repositories {
    mavenCentral()
}

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
    testImplementation("com.microsoft.playwright:playwright:1.52.0")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

// 기본 test: 빠른 테스트만 (E2E 제외)
tasks.test {
    useJUnitPlatform {
        excludeTags("e2e")
    }
}

// E2E: Playwright + 설치된 Microsoft Edge 사용 (브라우저 바이너리 다운로드 생략)
tasks.register<Test>("e2eTest") {
    description = "Runs Playwright browser E2E tests (@Tag(\"e2e\"))."
    group = "verification"
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    useJUnitPlatform {
        includeTags("e2e")
    }
    environment("PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD", "1")
    shouldRunAfter(tasks.test)
}
