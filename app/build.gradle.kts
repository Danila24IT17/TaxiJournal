plugins {
    jacoco
    id("com.android.application") version "9.5.1"
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.10"
    id("com.google.devtools.ksp") version "2.3.9"
}

android {
    namespace = "ru.soliev.taxi"
    compileSdk = 37
    defaultConfig {
        applicationId = "ru.soliev.taxi"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    if (System.getenv("TAXI_KEY") != null) {
        val signing = signingConfigs.create("taxi") {
            storeFile = file(System.getenv("TAXI_KEY"))
            storePassword = System.getenv("TAXI_PASSWORD")
            keyAlias = "taxi"
            keyPassword = System.getenv("TAXI_PASSWORD")
        }
        buildTypes.getByName("release") { signingConfig = signing }
    }
    buildTypes.getByName("debug") {
        applicationIdSuffix = ".testing"
        enableUnitTestCoverage = true
        enableAndroidTestCoverage = true
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.05.01"))
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.4")
    implementation("androidx.navigation:navigation-compose:2.9.5")
    implementation("androidx.room:room-runtime:2.8.4")
    ksp("androidx.room:room-compiler:2.8.4")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")
    androidTestImplementation(platform("androidx.compose:compose-bom:2025.05.01"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.8.0-alpha04")
}



jacoco { toolVersion = "0.8.14" }

// Run after testDebugUnitTest and connectedDebugAndroidTest.
tasks.register<JacocoReport>("taxiCoverage") {
    dependsOn("compileDebugKotlin")
    mustRunAfter("testDebugUnitTest", "connectedDebugAndroidTest")
    val outputsDir = layout.buildDirectory.dir("outputs")
    executionData(fileTree(outputsDir) {
        include("unit_test_code_coverage/debugUnitTest/*.exec",
            "code_coverage/debugAndroidTest/**/*.ec")
    })
    classDirectories.setFrom(fileTree(layout.buildDirectory.dir(
        "intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes"
    )) {
        include("ru/soliev/taxi/**")
        exclude("**/*_Impl*")
    })
    sourceDirectories.setFrom(files("src/main/java"))
    reports {
        xml.required.set(true)
        html.required.set(true)
    }
}



