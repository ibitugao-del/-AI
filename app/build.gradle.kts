plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
    namespace = "jp.local.personality"
    compileSdk = 36
    defaultConfig {
        applicationId = "jp.local.personality.preview"
        minSdk = 29
        targetSdk = 35
        versionCode = 6
        versionName = "0.3.0"
        ndk { abiFilters += "arm64-v8a" }
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
}
kotlin { jvmToolchain(17) }
dependencies { implementation("com.google.ai.edge.litertlm:litertlm-android:0.18.0") }
