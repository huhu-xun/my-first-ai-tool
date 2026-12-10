plugins {
    id("com.android.application")
}

android {
    namespace = "com.huhuxun.localledger"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.huhuxun.localledger"
        minSdk = 23
        targetSdk = 35
        versionCode = 3
        versionName = "0.3.0"
    }
}