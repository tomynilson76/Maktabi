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

val generatedThemeAssets = layout.buildDirectory.dir("generated/deduplicatedThemeAssets/main")
val deduplicateThemeAssets = tasks.register("deduplicateThemeAssets") {
    val sourceAssetRoot = file("src/main/assets")
    val sourceAliasFile = File(sourceAssetRoot, "theme_asset_aliases.tsv")
    inputs.dir(sourceAssetRoot)
    outputs.dir(generatedThemeAssets)

    doLast {
        val outputRoot = generatedThemeAssets.get().asFile
        outputRoot.deleteRecursively()
        outputRoot.mkdirs()

        val themeRoots = listOf(
            File(sourceAssetRoot, "theme3"),
            File(sourceAssetRoot, "Dark Mode/theme3")
        )
        val themeRootPaths = setOf("theme3/", "Dark Mode/theme3/")
        sourceAssetRoot.walkTopDown()
            .filter(File::isFile)
            .filter { source ->
                val relativePath = source.relativeTo(sourceAssetRoot).path.replace(File.separatorChar, '/')
                source != sourceAliasFile && themeRootPaths.none(relativePath::startsWith)
            }
            .forEach { source ->
                val relativePath = source.relativeTo(sourceAssetRoot).path.replace(File.separatorChar, '/')
                val target = File(outputRoot, relativePath)
                target.parentFile.mkdirs()
                source.copyTo(target, overwrite = true)
            }
        val sourceFiles = themeRoots
            .filter(File::isDirectory)
            .flatMap { root -> root.walkTopDown().filter(File::isFile).toList() }
            .sortedBy { it.relativeTo(sourceAssetRoot).path.replace(File.separatorChar, '/') }
        val sharedAssetByHash = mutableMapOf<String, String>()
        val sharedPathBySource = mutableMapOf<String, String>()
        val aliases = sortedMapOf<String, String>()

        sourceFiles.forEach { source ->
            val digest = MessageDigest.getInstance("SHA-256")
            source.inputStream().use { input ->
                val buffer = ByteArray(16 * 1024)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    digest.update(buffer, 0, count)
                }
            }
            val hash = digest.digest().joinToString("") { "%02x".format(it.toInt() and 0xff) }
            val sharedPath = sharedAssetByHash.getOrPut(hash) {
                val path = "theme_shared/$hash"
                val target = File(outputRoot, path)
                target.parentFile.mkdirs()
                source.copyTo(target, overwrite = true)
                path
            }
            val sourcePath = source.relativeTo(sourceAssetRoot).path.replace(File.separatorChar, '/')
            aliases[sourcePath] = sharedPath
            sharedPathBySource[sourcePath] = sharedPath
        }

        if (sourceAliasFile.isFile) {
            sourceAliasFile.forEachLine(Charsets.UTF_8) { line ->
                if (line.isBlank()) return@forEachLine
                val separator = line.indexOf('\t')
                check(separator > 0 && separator < line.lastIndex) {
                    "Malformed source theme asset alias entry"
                }
                val aliasPath = line.substring(0, separator)
                val targetPath = line.substring(separator + 1)
                val isThemePath = { path: String ->
                    (path.startsWith("theme3/") || path.startsWith("Dark Mode/theme3/")) &&
                        '\\' !in path &&
                        path.split('/').none { it == "." || it == ".." }
                }
                check(isThemePath(aliasPath) && isThemePath(targetPath)) {
                    "Theme asset aliases must stay inside a theme folder"
                }
                check(aliasPath !in sharedPathBySource && aliasPath !in aliases) {
                    "Theme asset alias conflicts with a source asset"
                }
                val sharedPath = sharedPathBySource[targetPath]
                    ?: throw GradleException("Theme asset alias target does not exist: $targetPath")
                aliases[aliasPath] = sharedPath
            }
        }

        File(outputRoot, "theme_asset_aliases.tsv").writeText(
            aliases.entries.joinToString(separator = "\n") { "${it.key}\t${it.value}" } + "\n",
            Charsets.UTF_8
        )
        logger.lifecycle(
            "Mapped ${aliases.size} logical theme assets to ${sharedAssetByHash.size} shared files " +
                "from ${sourceFiles.size} source files."
        )
    }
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
        versionCode = 82
        versionName = "3.7.40"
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

    sourceSets.getByName("main").assets.setSrcDirs(listOf(generatedThemeAssets))
}

tasks.configureEach {
    if ((name.startsWith("merge") && name.endsWith("Assets")) || name.contains("Lint", ignoreCase = true)) {
        dependsOn(deduplicateThemeAssets)
    }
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
