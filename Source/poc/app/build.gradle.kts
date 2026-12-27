plugins {
    id("com.android.application")
}

android {
    namespace = "com.palnote.poc"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.palnote.poc"
        minSdk = 28
        targetSdk = 36
        versionCode = 1
        versionName = "1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
}

dependencies {
    implementation("com.google.android.gms:play-services-auth:22.0.0")
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
}
