plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "com.hzunlockpro"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.hzunlockpro"
        minSdk = 26
        targetSdk = 35
        versionCode = 2
        versionName = "0.2-beta"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
