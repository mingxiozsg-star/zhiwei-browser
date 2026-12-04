import java.text.SimpleDateFormat
import java.util.Date
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.java.myapplication"
    // Miuix 0.9.5 全部模块的 AAR 元数据要求 minCompileSdk=37 + minCompileMinorSdk=2，
    // 只写 compileSdk = 37 会被 checkReleaseAarMetadata 拒绝。
    // AGP 9.4 把主次版本拆成两个独立属性，没有 compileSdk { minorApiLevel } 这种块写法。
    compileSdk = 37
    compileSdkMinor = 2
    // targetSdk 暂留 35：抬高会引入强制边到边等行为变更，与这次「换界面」不是一回事，分开做。

    // 发布签名凭据（keystore.properties 已被 gitignore）
    val keystoreProps = Properties().apply {
        val f = rootProject.file("keystore.properties")
        if (f.exists()) f.inputStream().use { load(it) }
    }

    signingConfigs {
        create("release") {
            storeType = "PKCS12"
            storeFile = rootProject.file(keystoreProps.getProperty("storeFile", "zhiwei-release.jks"))
            storePassword = keystoreProps.getProperty("storePassword")
            keyAlias = keystoreProps.getProperty("keyAlias")
            keyPassword = keystoreProps.getProperty("keyPassword")
        }
    }

    defaultConfig {
        applicationId = "com.java.myapplication"
        minSdk = 24
        targetSdk = 35
        versionCode = 25
        versionName = "2.4.1"
        buildConfigField("String", "BUILD_TIME", "\"${SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(Date())}\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
        // 真机只用 arm64-v8a，砍掉其余 ABI，减小包体、加快打包
        ndk { abiFilters += listOf("arm64-v8a") }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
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

// Force use of ARM64 binaries for AAPT2 in Proot environment
configurations.all {
    resolutionStrategy.eachDependency {
        if (requested.group == "com.android.tools.build" && requested.name == "aapt2") {
            useTarget("com.android.tools.build:aapt2:${'$'}{requested.version}:linux-aarch64")
        }
    }
}

dependencies {

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.webkit)
implementation(libs.androidx.material.icons)
    implementation(libs.zxing.embedded)
    // Miuix：MIUI / HyperOS 风格组件库（Compose Multiplatform）
    implementation(libs.miuix.ui)
    implementation(libs.miuix.icons)
    implementation(libs.miuix.preference)
    // 官方液态玻璃材质：GlassCard / Modifier.glassPanel / Modifier.glassPress。
    // 这是替掉自造仿玻璃的关键 —— 它走 miuix-blur 的 Backdrop 抓背景快照后做
    // 真实模糊与折射，并自带按压回弹动效（glassPress），不是叠几层半透明渐变。
    implementation(libs.miuix.glass)
    implementation(libs.navigationevent.compose)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}
