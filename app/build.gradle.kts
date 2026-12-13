plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Compile the shared wrapper directly from android/PhononTTS.kt without duplicating sources.
abstract class ShareWrapper : DefaultTask() {
    @get:InputFile abstract val source: RegularFileProperty
    @get:OutputDirectory abstract val output: DirectoryProperty

    @TaskAction
    fun copy() {
        source.get().asFile.copyTo(output.file("PhononTTS.kt").get().asFile, overwrite = true)
    }
}
val shareWrapper = tasks.register<ShareWrapper>("shareWrapper") { source.set(file("../android/PhononTTS.kt")) }
androidComponents.onVariants { it.sources.java?.addGeneratedSourceDirectory(shareWrapper, ShareWrapper::output) }

android {
    namespace = "ai.gradium.phonon.tts"
    compileSdk = 37
    defaultConfig {
        applicationId = "io.github.zwiebelrostbraten.phonontts"
        minSdk = 24
        targetSdk = 36
        ndk { abiFilters += listOf("arm64-v8a", "x86_64") }
        resourceConfigurations += listOf("en", "de", "fr", "es", "pt")
        versionCode = 14
        versionName = "1.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    sourceSets {
        getByName("main") {
            manifest.srcFile("../android/tts-engine/src/main/AndroidManifest.xml")
            java.setSrcDirs(listOf("../android/tts-engine/src/main/java"))
            res.setSrcDirs(listOf("../android/tts-engine/src/main/res"))
            assets.setSrcDirs(listOf("../android/tts-engine/src/main/assets"))
            jniLibs.setSrcDirs(listOf("../android/jniLibs"))
        }
        getByName("test") {
            java.setSrcDirs(listOf("../android/tts-engine/src/test/java"))
            resources.setSrcDirs(listOf("../android/tts-engine/src/test/resources"))
        }
    }
    signingConfigs {
        create("debugConfig") {
            storeFile = file("${rootDir}/debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }
    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debugConfig")
        }
        release {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "../android/tts-engine/proguard-rules.pro")
        }
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.09.00"))
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.ui:ui")
    testImplementation("junit:junit:4.13.2")
    implementation("net.java.dev.jna:jna:5.17.0@aar")
}

tasks.withType<Test>().configureEach {
    workingDir = file("../android/tts-engine")
    System.getenv("TMPDIR")?.let { systemProperty("java.io.tmpdir", it) }
}
