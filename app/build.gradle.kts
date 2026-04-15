plugins {
    alias(libs.plugins.android.application)
}
android {
    namespace = "com.example.myapplicationjavafinalproject"
    compileSdk = 35

    defaultConfig {     // App 的唯一識別名稱
        applicationId = "com.example.myapplicationjavafinalproject"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {       // 打包正式版 APK 的設定
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {    // 指定你使用 Java 11 作為開發語言版本
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)
    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)

    // 支援 Google Maps SDK（顯示地圖）
    implementation("com.google.android.gms:play-services-maps:18.2.0")
    // 支援 GPS 與動態位置權限、藍點功能
    implementation("com.google.android.gms:play-services-location:21.0.1")
    //Google Material Design 元件（用在表單 UI）
    implementation("com.google.android.material:material:1.10.0")

    implementation ("com.opencsv:opencsv:5.7.1")
}