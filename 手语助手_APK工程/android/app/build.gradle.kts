plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.example.signhelper"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.example.signhelper"
        minSdk = 24            // Android 7.0 起支持 WebView 摄像头
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    // WebViewAssetLoader：把 assets 以 https://appassets.androidplatform.net 暴露给 WebView，
    // 让页面处于「安全上下文」，getUserMedia 才能拿到摄像头
    implementation("androidx.webkit:webkit:1.11.0")
    implementation("androidx.core:core-ktx:1.13.1")
}
