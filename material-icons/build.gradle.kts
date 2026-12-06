plugins {
    id("com.android.library")
}

android {
    namespace = "com.android.bilix.app.materialicons"
    compileSdk { version = release(37) { minorApiLevel = 0 } }
    defaultConfig { minSdk = 26 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    kotlin { jvmToolchain(21) }
}

dependencies {
    api(platform(libs.androidx.compose.bom))
    // 生成的图标只用到 ImageVector 与路径构建器，不再需要 material-icons-core。
    api(libs.androidx.compose.ui)
    api(libs.androidx.compose.ui.graphics)
}
