plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// ECG needs Samsung's Health Sensor SDK (.aar). Drop it into wear/libs/ to turn ECG on.
val hasSamsungSdk = (file("libs").listFiles { f -> f.extension == "aar" } ?: emptyArray<File>()).isNotEmpty()

android {
    namespace = "com.rad.healthmonitor"
    compileSdk = 34
    defaultConfig {
        applicationId = "com.rad.healthmonitor"   // must match the phone app for the Data Layer link
        minSdk = 30
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
    sourceSets {
        getByName("main") {
            java.srcDir(if (hasSamsungSdk) "src/sdk/java" else "src/nosdk/java")
        }
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.09.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.wear.compose:compose-material:1.4.0")
    implementation("androidx.wear.compose:compose-foundation:1.4.0")
    implementation("androidx.wear.compose:compose-navigation:1.4.0")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation("com.google.android.gms:play-services-wearable:18.2.0")
    if (hasSamsungSdk) {
        implementation(fileTree(mapOf("dir" to "libs", "include" to listOf("*.aar"))))
    }
}
