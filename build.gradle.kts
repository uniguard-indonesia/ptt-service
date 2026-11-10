/*
 * Copyright (C) 2014 Andrew Comminos
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

plugins {
    id("com.android.library")
}

repositories {
    mavenCentral()
    google()
}

dependencies {
    api("com.google.protobuf:protobuf-java:3.11.4")
    api("com.madgag.spongycastle:core:1.51.0.0")

    // Custom PKCS12 keybag parse modifications to support Mumble unencrypted certificates
    // Source: https://github.com/Morlunk/spongycastle/tree/pkcs12-keybag-fixes
    api(
        files(
            "libs/humla-spongycastle/prov/build/libs/prov-1.51.0.0.jar",
            "libs/humla-spongycastle/pkix/build/libs/pkix-1.51.0.0.jar",
        )
    )

    implementation("com.googlecode.javacpp:javacpp:0.7")
    implementation("org.jetbrains:annotations:18.0.0")
    implementation("org.minidns:minidns-hla:0.3.4")
    implementation("org.minidns:minidns-android21:0.3.4")
    implementation("com.google.guava:guava:28.2-android")
    testImplementation("junit:junit:4.13.2")
}

tasks.withType<JavaCompile>().configureEach {
    // TODO include deprecations at some point, but currently they are *many*
    options.compilerArgs.addAll(listOf("-Xlint:all", "-Xlint:-deprecation", "-Xlint:-dep-ann"))
}

android {
    namespace = "com.uniguard.humla"

    compileSdk = 37
    ndkVersion = "25.1.8937393"

    sourceSets {
        getByName("main") {
            jniLibs.directories.add("src/main/libs/")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    // Need to enable this when defaultConfig below contains some custom BuildConfig
    buildFeatures {
        buildConfig = true
    }

    defaultConfig {
        minSdk = 24
    }

    lint {
        abortOnError = true
        // InvalidPackage is spongycastle-related
        disable += listOf("InvalidPackage", "MissingTranslation")
        explainIssues = true
        ignoreWarnings = false
        quiet = false
    }
}

// Trigger the NDK build on the java compilation tasks.
val ndkBuild = tasks.register<Exec>("ndkBuild") {
    val ndkDirectory = androidComponents.sdkComponents.ndkDirectory
    val isWindows = System.getProperty("os.name").startsWith("Windows", ignoreCase = true)
    val jniDir = file("src/main/jni/").absolutePath

    doFirst {
        val ndkExe = "${ndkDirectory.get().asFile}/ndk-build" + if (isWindows) ".cmd" else ""
        commandLine(ndkExe, "-C", jniDir)
    }
}

tasks.withType<JavaCompile>().configureEach {
    dependsOn(ndkBuild)
}
