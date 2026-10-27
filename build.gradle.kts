// Copyright (C) 2026 FairPhone B.V.
//
// SPDX-FileCopyrightText: 2026. FairPhone B.V.
//
// SPDX-License-Identifier: EUPL-1.2

import java.security.KeyStore
import java.security.MessageDigest
import java.util.Properties
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val localProperties = Properties().apply {
    rootProject.file("local.properties").takeIf { it.isFile }?.inputStream()?.use(::load)
}

fun configuredPath(propertyName: String, environmentName: String, defaultPath: String): File =
    rootProject.file(
        localProperties.getProperty(propertyName)
            ?: System.getenv(environmentName)
            ?: defaultPath,
    )

val platformFrameworkJars = listOf(
    configuredPath(
        "platform.framework.jar",
        "PLATFORM_FRAMEWORK_JAR",
        "libs/platform-api/framework-minus-apex.jar",
    ),
    configuredPath(
        "platform.framework.connectivity.jar",
        "PLATFORM_FRAMEWORK_CONNECTIVITY_JAR",
        "libs/platform-api/framework-connectivity.jar",
    ),
    configuredPath(
        "platform.framework.permission.jar",
        "PLATFORM_FRAMEWORK_PERMISSION_JAR",
        "libs/platform-api/framework-permission-s.jar",
    ),
)
// Gradle builds are signed only with the public AOSP test key, which test-keys system images use for
// the system UID. Any other key, in particular the Fairphone release keys, is rejected below.
val aospTestKeySha256 = "c8a2e9bccf597c2fb6dc66bee293fc13f2fc47ec77bc6b2b0d52c11f51192ab8"
val testKeyAlias = "testkey"
val testKeystore = configuredPath(
    "testkey.keystore",
    "TESTKEY_KEYSTORE",
    "keystore/testkey.keystore",
)
val testKeystorePassword = localProperties.getProperty("testkey.keystore.password")
    ?: System.getenv("TESTKEY_KEYSTORE_PASSWORD")
    ?: "android"
val hasTestKeySigning = testKeystore.isFile

if (hasTestKeySigning) {
    val keyStore = KeyStore.getInstance("JKS").apply {
        testKeystore.inputStream().use { load(it, testKeystorePassword.toCharArray()) }
    }
    val certificate = keyStore.getCertificate(testKeyAlias)
        ?: throw GradleException("${testKeystore.path} has no '$testKeyAlias' entry.")
    val sha256 = MessageDigest.getInstance("SHA-256").digest(certificate.encoded)
        .joinToString("") { "%02x".format(it) }
    if (sha256 != aospTestKeySha256) {
        throw GradleException(
            "${testKeystore.path} does not hold the AOSP test key (SHA-256 $sha256). " +
                "Gradle builds must only be signed with the AOSP test key.",
        )
    }
}

val missingFrameworkJars = platformFrameworkJars.filterNot(File::isFile)
if (missingFrameworkJars.isNotEmpty()) {
    logger.warn(
        "AOSP framework stubs are not available at ${missingFrameworkJars.joinToString { it.path }}. " +
            "Run tools/gradle/prepare-gradle-artifacts.sh before compiling.",
    )
}
if (!hasTestKeySigning) {
    logger.warn(
        "AOSP test key keystore is not available at ${testKeystore.path}; " +
            "builds will use the debug key and cannot be installed on the device.",
    )
}

val generatedManifest = layout.buildDirectory.file("gradle-manifest/AndroidManifest.xml")
val generateGradleManifest = tasks.register("generateGradleManifest") {
    val sourceManifest = rootProject.file("AndroidManifest.xml")
    inputs.file(sourceManifest)
    outputs.file(generatedManifest)

    doLast {
        val contents = sourceManifest.readText()
        val packageAttribute = Regex("\\s+package=\"[^\"]+\"")
        check(packageAttribute.containsMatchIn(contents)) {
            "AndroidManifest.xml must declare its package for the Soong build."
        }
        generatedManifest.get().asFile.apply {
            parentFile.mkdirs()
            writeText(contents.replaceFirst(packageAttribute, ""))
        }
    }
}

android {
    namespace = "com.fairphone.settings.switchbutton"
    compileSdk = libs.versions.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "com.fairphone.settings.switchbutton"
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = libs.versions.targetSdk.get().toInt()
        versionCode = libs.versions.versionCode.get().toInt()
    }

    sourceSets {
        getByName("main") {
            java.directories.add("src")
            kotlin.directories += "src"
            aidl.directories.add("src")
            res.directories.add("res")
            manifest.srcFile(generatedManifest)
        }
    }

    buildFeatures {
        aidl = true
        compose = true
        resValues = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }


    signingConfigs {
        if (hasTestKeySigning) {
            create("aospTestKey") {
                storeFile = testKeystore
                storeType = "JKS"
                storePassword = testKeystorePassword
                keyAlias = testKeyAlias
                keyPassword = testKeystorePassword
            }
        }
    }

    buildTypes {
        getByName("debug") {
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-dev"
            resValue("string", "app_name", "Switch Button Settings (dev)")
            if (hasTestKeySigning) {
                signingConfig = signingConfigs.getByName("aospTestKey")
            }
        }
        getByName("release") {
            signingConfig = if (hasTestKeySigning) {
                signingConfigs.getByName("aospTestKey")
            } else {
                signingConfigs.getByName("debug")
            }
        }
    }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.activity.compose)
    implementation(libs.compose.foundation)
    implementation(libs.compose.runtime)
    implementation(libs.compose.material3)
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling)
    implementation(libs.datastore.preferences)
    implementation(libs.lifecycle.viewmodel.compose)

    compileOnly(files(platformFrameworkJars))
}

tasks.named("preBuild").configure {
    dependsOn(generateGradleManifest)
}

tasks.withType<KotlinCompile>().configureEach {
    val compileLibraries = libraries.files.filterNot { it.name == "android.jar" }
    libraries.setFrom(platformFrameworkJars + compileLibraries)
}