plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
    application
}

repositories {
    mavenCentral()
}

dependencies {
    implementation(libs.kotlinx.coroutines.core)

    implementation(libs.retrofit.core)
    implementation(libs.okhttp.core)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.retrofit.kotlinx.serialization.converter)
}

kotlin {
    jvmToolchain(17)
}

application {
    mainClass.set("MainKt")
    applicationName = "llm-playground"
}

tasks.named<JavaExec>("run") {
    standardInput = System.`in`
}