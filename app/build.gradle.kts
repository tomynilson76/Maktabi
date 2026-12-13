plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.gms.google-services")
}

dependencies {
    implementation("com.tom-roush:pdfbox-android:2.0.27.0")
    implementation(platform("com.google.firebase:firebase-bom:35.2.0"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")
    implementation("com.google.firebase:firebase-storage")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}

android {
    namespace = "com.maktabi.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.maktabi1"
        minSdk = 26
        targetSdk = 34
        versionCode = 38
        versionName = "3.1"
    }

}

kotlin {
    jvmToolchain(17)
}
