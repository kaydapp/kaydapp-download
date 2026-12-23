plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
android {
    namespace = "com.kaydapp.app"
    compileSdk = 34
    defaultConfig {
        applicationId = "com.kaydapp.app"
        minSdk = 24
        targetSdk = 34
        versionCode = 10 + (System.getenv("GITHUB_RUN_NUMBER")?.toInt() ?: 1)
        versionName = "1.4.0"
    }
    signingConfigs { getByName("debug") {
        storeFile = file("kayd.p12"); storeType = "pkcs12"
        storePassword = "kaydapp-sign"; keyAlias = "kayd"; keyPassword = "kaydapp-sign"
    } }
    buildFeatures { compose = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}
dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.09.00"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.core:core-ktx:1.13.1")
}
