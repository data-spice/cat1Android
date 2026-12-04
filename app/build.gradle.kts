import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

val privateConfig = Properties().apply {
    val configFile = rootProject.file("firebase.properties")
    if (configFile.exists()) configFile.inputStream().use { load(it) }
}

fun rawConfigValue(name: String): String =
    privateConfig.getProperty(name) ?: providers.gradleProperty(name).orNull ?: ""

fun configValue(name: String): String =
    rawConfigValue(name)
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")

fun configBoolean(name: String): Boolean =
    rawConfigValue(name).equals("true", ignoreCase = true)

android {
    namespace = "com.example.studentregistrationschool"
    buildToolsVersion = "37.0.0"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.studentregistrationschool"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "FIREBASE_API_KEY", "\"${configValue("FIREBASE_API_KEY")}\"")
        buildConfigField("String", "FIREBASE_APP_ID", "\"${configValue("FIREBASE_APP_ID")}\"")
        buildConfigField("String", "FIREBASE_PROJECT_ID", "\"${configValue("FIREBASE_PROJECT_ID")}\"")
        buildConfigField("String", "FIREBASE_DATABASE_URL", "\"${configValue("FIREBASE_DATABASE_URL")}\"")
        buildConfigField("String", "MPESA_ENDPOINT", "\"${configValue("MPESA_ENDPOINT")}\"")
        buildConfigField("boolean", "MPESA_DEMO_MODE", configBoolean("MPESA_DEMO_MODE").toString())
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        buildConfig = true
    }
}

dependencies {
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)
    implementation("androidx.work:work-runtime:2.11.1")
    implementation(platform("com.google.firebase:firebase-bom:35.2.0"))
    implementation("com.google.firebase:firebase-database")
    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}
