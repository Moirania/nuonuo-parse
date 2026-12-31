plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.chaquo.python")
}

// 发布签名从环境变量读取，未配置时 release 构建为未签名包（便于开源仓库不带私钥）。
val releaseKeystore: String? = System.getenv("NUONUO_KEYSTORE")?.takeIf { it.isNotBlank() }

// Chaquopy 构建 Python 3.13 扩展时需要本机的 Python 3.13；可用 CHAQUOPY_BUILD_PYTHON 指定路径，
// 未指定时由 Chaquopy 自行在 PATH 中查找 python3.13。
val buildPythonPath: String? = System.getenv("CHAQUOPY_BUILD_PYTHON")?.takeIf { it.isNotBlank() }

android {
    namespace = "io.github.moirania.nuonuoparse"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    ndkVersion = "28.2.13676358"

    defaultConfig {
        applicationId = "io.github.moirania.nuonuoparse"
        minSdk = 24
        targetSdk = 37
        versionCode = 5
        versionName = "1.261231.22"
        ndk {
            // yt-dlp 引擎（Chaquopy）只打包 arm64-v8a，绝大多数 Android 手机都是这个架构
            abiFilters += listOf("arm64-v8a")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    signingConfigs {
        if (releaseKeystore != null) {
            create("release") {
                storeFile = file(releaseKeystore)
                storePassword = System.getenv("NUONUO_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("NUONUO_KEY_ALIAS") ?: "nuonuo"
                keyPassword = System.getenv("NUONUO_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            if (releaseKeystore != null) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

chaquopy {
    defaultConfig {
        version = "3.13"
        buildPythonPath?.let { buildPython(it) }
        pip {
            install("yt-dlp==2026.12.12")
            install("yt-dlp-ejs==0.9.0")
        }
    }
}

dependencies {
    implementation(project(":engine"))
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.core:core-ktx:1.19.1")
    implementation("androidx.room:room-runtime:2.8.5")
    implementation("androidx.room:room-ktx:2.8.5")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.0")
    implementation(platform("androidx.compose:compose-bom:2026.12.00"))
    implementation("androidx.compose.animation:animation")
    implementation("top.yukonga.miuix.kmp:miuix-ui-android:0.9.5-rc06")
    implementation("top.yukonga.miuix.kmp:miuix-preference-android:0.9.5-rc06")
    implementation("top.yukonga.miuix.kmp:miuix-icons-symbol-android:0.9.5-rc06")
    implementation("io.coil-kt.coil3:coil-compose:3.0.4")
    implementation("io.coil-kt.coil3:coil-network-okhttp:3.0.4")
    implementation("com.mikepenz:multiplatform-markdown-renderer-m3:0.35.0")
    implementation("com.google.zxing:core:3.5.3")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.18.1")
    testImplementation("androidx.test:core:1.7.0")
    testImplementation(platform("androidx.compose:compose-bom:2026.12.00"))
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
