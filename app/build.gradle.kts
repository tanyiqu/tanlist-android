import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

val injectedApiBaseUrl: String? = providers.gradleProperty("API_BASE_URL").orNull?.trim()?.takeIf { it.isNotEmpty() }
val injectedReleaseApiBaseUrl: String? = providers.gradleProperty("API_BASE_URL_RELEASE").orNull?.trim()?.takeIf { it.isNotEmpty() }

fun requireHttpScheme(url: String, propName: String, requireHttps: Boolean): String {
    val valid = if (requireHttps) url.startsWith("https://") else url.startsWith("http://") || url.startsWith("https://")
    if (!valid) {
        val expected = if (requireHttps) "https://" else "http:// 或 https://"
        throw GradleException("$propName 必须以 $expected 开头，当前值：$url")
    }
    return url
}

// debug 允许 http（模拟器 / 局域网联调），也允许 https
val debugApiBaseUrl = injectedApiBaseUrl?.let { requireHttpScheme(it, "API_BASE_URL", requireHttps = false) }
    ?: "http://10.0.2.2:8000/api/v1"
// release 只接受 https：可用 API_BASE_URL_RELEASE 单独指定；API_BASE_URL 为 https 时沿用；否则回退到占位域名
val releaseApiBaseUrl = injectedReleaseApiBaseUrl?.let { requireHttpScheme(it, "API_BASE_URL_RELEASE", requireHttps = true) }
    ?: injectedApiBaseUrl?.takeIf { it.startsWith("https://") }
    ?: "https://your-domain.example/api/v1"

android {
    namespace = "com.tanyiqu.tanlist"
    compileSdk {
        version = release(37) {
            minorApiLevel = 0
        }
    }

    defaultConfig {
        applicationId = "com.tanyiqu.tanlist"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables.useSupportLibrary = true
    }

    buildTypes {
        debug {
            buildConfigField("String", "API_BASE_URL", "\"$debugApiBaseUrl\"")
        }
        release {
            isMinifyEnabled = false
            buildConfigField("String", "API_BASE_URL", "\"$releaseApiBaseUrl\"")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    val composeBom = platform(libs.androidx.compose.bom)
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.hilt.navigation.compose)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.work.runtime.ktx)

    implementation(libs.retrofit)
    implementation(libs.retrofit.serialization)
    implementation(libs.okhttp)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)

    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.espresso.core)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
}
