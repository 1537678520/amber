// 根构建脚本：只声明插件版本。
// 这套版本组合（AGP 8.13.2 / Gradle 8.13 / Kotlin 2.0.21）已在本机 aarch64 上验证可构建。
plugins {
    id("com.android.application") version "8.13.2" apply false
    id("org.jetbrains.kotlin.android") version "2.0.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21" apply false
}
