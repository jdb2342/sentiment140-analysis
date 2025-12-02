plugins {
    kotlin("jvm") version "1.9.22"
    application
}

repositories {
    mavenCentral()
}

dependencies {
    testImplementation(kotlin("test"))
}

application {
    // main 함수가 들어 있는 파일 이름 + Kt
    // 파일 이름이 SentimentApp.kt 라서 이렇게 적음
    mainClass.set("SentimentAppKt")
}

tasks.test {
    useJUnitPlatform()
}
