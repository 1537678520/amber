import java.io.FileInputStream
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val keystoreProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) FileInputStream(f).use { load(it) }
}

/** 读取 secret.properties（本地文件，不入库）。没有就返回空表，授权功能自动关闭。 */
fun loadSecret(): Map<String, String> {
    val f = rootProject.file("secret.properties")
    if (!f.exists()) return emptyMap()
    val p = Properties()
    FileInputStream(f).use { p.load(it) }
    return p.stringPropertyNames().associateWith { p.getProperty(it) }
}

android {
    namespace = "dev.amber.control"
    compileSdk = 36

    defaultConfig {
        applicationId = "dev.amber.control"
        minSdk = 26
        targetSdk = 36
        versionCode = 4
        versionName = "1.3.0"

        // ThomeAuth 应用参数（开发者后台 → 查看安全参数）
        // 发卡平台地址，填了之后激活页会出现「购买卡密」
        buildConfigField("String", "BUY_URL", "\"${secret["buyUrl"] ?: ""}\"")
        buildConfigField("int", "APP_ID", secret["appId"]?.toIntOrNull()?.toString() ?: "0")
        buildConfigField("String", "API_KEY", "\"${secret["apiKey"] ?: ""}\"")
        buildConfigField("String", "SERVER_X25519_PUB", "\"${secret["serverX25519"] ?: ""}\"")
        buildConfigField("String", "SERVER_ED25519_PUB", "\"${secret["serverEd25519"] ?: ""}\"")
    }

    // 两个发行版：发布版无卡密（全功能），测试版带卡密（功能相同，用来验证授权）
    flavorDimensions += "edition"
    productFlavors {
        create("open") {
            dimension = "edition"
            resValue("string", "app_name", "琥珀")
            buildConfigField("boolean", "LICENSE_ENABLED", "false")
        }
        create("beta") {
            dimension = "edition"
            applicationIdSuffix = ".test"
            versionNameSuffix = "-test"
            resValue("string", "app_name", "琥珀·测试")
            buildConfigField("boolean", "LICENSE_ENABLED", "true")
        }
    }

    signingConfigs {
        create("release") {
            if (keystoreProps.isNotEmpty()) {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
            enableV1Signing = true
            enableV2Signing = true
            enableV3Signing = true
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("release")
        }
        debug {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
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
        resources.excludes += setOf(
            "/META-INF/{AL2.0,LGPL2.1}",
            "/META-INF/DEPENDENCIES",
            "kotlin/**"
        )
    }

    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    androidResources {
        noCompress += "so"
    }

    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.09.03"))
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.6")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.6")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.6")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")
}
