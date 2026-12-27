import java.io.File
import java.security.KeyStore
import java.security.MessageDigest
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.gms.google-services")
}

val releaseSigningFile = File(
    System.getProperty("user.home"),
    ".android/maktabi-release.properties"
)
val releaseSigningProperties = Properties().apply {
    if (releaseSigningFile.isFile) {
        releaseSigningFile.inputStream().use { load(it) }
    }
}
val releaseStoreFile = releaseSigningProperties.getProperty("storeFile").orEmpty()
val releaseStorePassword = releaseSigningProperties.getProperty("storePassword").orEmpty()
val releaseKeyAlias = releaseSigningProperties.getProperty("keyAlias").orEmpty()
val releaseKeyPassword = releaseSigningProperties.getProperty("keyPassword").orEmpty()
val hasReleaseSigning = listOf(
    releaseStoreFile,
    releaseStorePassword,
    releaseKeyAlias,
    releaseKeyPassword
).all(String::isNotBlank)
val expectedReleaseCertificateSha256 =
    "3bbab4cca82116e8f050d37f26b7e89b8321a6a7defc86773d85a04b20a6e046"

fun releaseCertificateSha256(): String {
    val certificate = listOf(KeyStore.getDefaultType(), "PKCS12", "JKS")
        .distinct()
        .firstNotNullOfOrNull { type ->
            runCatching {
                val keyStore = KeyStore.getInstance(type)
                file(releaseStoreFile).inputStream().use {
                    keyStore.load(it, releaseStorePassword.toCharArray())
                }
                keyStore.getCertificate(releaseKeyAlias)
            }.getOrNull()
        } ?: throw GradleException("Could not read the configured Maktabi release signing certificate.")

    return MessageDigest.getInstance("SHA-256")
        .digest(certificate.encoded)
        .joinToString("") { "%02x".format(it.toInt() and 0xff) }
}

dependencies {
    implementation("com.tom-roush:pdfbox-android:2.0.27.0")
    implementation("com.google.android.gms:play-services-mlkit-document-scanner:16.0.0")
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
        versionCode = 76
        versionName = "3.7.34"
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(releaseStoreFile)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }
}

tasks.configureEach {
    if (name == "packageRelease" || name == "bundleRelease") {
        doFirst {
            if (!hasReleaseSigning) {
                throw GradleException("Release signing is required; refusing to create a debug-signed release.")
            }
            if (releaseCertificateSha256() != expectedReleaseCertificateSha256) {
                throw GradleException("The configured release signing key does not match the published Maktabi app.")
            }
        }
    }
}

kotlin {
    jvmToolchain(17)
}
