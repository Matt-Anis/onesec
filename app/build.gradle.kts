import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

fun loadVersionDefaults(): Pair<String, Int> {
    val propsFile = rootProject.file("version.properties")
    val props = Properties()
    if (propsFile.exists()) {
        propsFile.inputStream().use { props.load(it) }
    }
    val fallbackName = props.getProperty("VERSION_NAME", "0.1.0").trim()
    val fallbackCode = props.getProperty("VERSION_CODE", "100").trim().toIntOrNull() ?: 100

    val tagVersion = runCatching {
        val process = ProcessBuilder("git", "tag", "--list", "v*.*.*", "--sort=-v:refname")
            .directory(rootDir)
            .redirectErrorStream(true)
            .start()
        val firstTag = process.inputStream.bufferedReader().readLines().firstOrNull()?.trim()
        process.waitFor()
        firstTag?.removePrefix("v")?.takeIf { Regex("""^\d+\.\d+\.\d+$""").matches(it) }
    }.getOrNull()

    val resolvedName = (project.findProperty("versionName") as? String)?.trim()?.takeIf { it.isNotEmpty() }
        ?: tagVersion
        ?: fallbackName

    val computedCodeFromName = run {
        val parts = resolvedName.split(".")
        if (parts.size == 3) {
            val maj = parts[0].toIntOrNull()
            val min = parts[1].toIntOrNull()
            val pat = parts[2].toIntOrNull()
            if (maj != null && min != null && pat != null) maj * 10_000 + min * 100 + pat else null
        } else {
            null
        }
    }

    val resolvedCode = (project.findProperty("versionCode") as? String)?.trim()?.toIntOrNull()
        ?: computedCodeFromName
        ?: fallbackCode

    return resolvedName to resolvedCode.coerceAtLeast(1)
}

val (resolvedVersionName, resolvedVersionCode) = loadVersionDefaults()

val releaseStoreFilePath = System.getenv("RELEASE_STORE_FILE")?.takeIf { it.isNotBlank() }
val releaseStoreFile = releaseStoreFilePath?.let { file(it) }?.takeIf { it.exists() }
val hasReleaseSigning = releaseStoreFile != null &&
    !System.getenv("RELEASE_STORE_PASSWORD").isNullOrBlank() &&
    !System.getenv("RELEASE_KEY_ALIAS").isNullOrBlank() &&
    !System.getenv("RELEASE_KEY_PASSWORD").isNullOrBlank()

android {
    namespace = "com.mattanis.onesec"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.mattanis.onesec"
        minSdk = 26
        targetSdk = 35
        versionCode = resolvedVersionCode
        versionName = resolvedVersionName

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = releaseStoreFile
                storePassword = System.getenv("RELEASE_STORE_PASSWORD")
                keyAlias = System.getenv("RELEASE_KEY_ALIAS")
                keyPassword = System.getenv("RELEASE_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = if (hasReleaseSigning) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    kotlinOptions {
        jvmTarget = "21"
    }

    buildFeatures {
        compose = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
