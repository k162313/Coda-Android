# Coda Android

独立 Android 原生移植工程，基于 Kotlin、Jetpack Compose 与 AndroidX Media3。

## 当前状态
这是可持续扩展的 Android 工程骨架，包含基础 Compose 界面和 GitHub Actions APK 构建流程。它**不是**完整的 Coda 功能移植版；多平台登录、搜索、播放地址、歌词和歌单接口仍需逐项实现与测试。

## 构建
需要 JDK 17、Android SDK 35 与 Gradle 8.9+：
```bash
gradle assembleDebug
```
APK 输出：`app/build/outputs/apk/debug/app-debug.apk`

## 上游与许可
本项目以 Wow-CaiCai/Coda 的公开功能与交互为移植目标，不复制其 SwiftUI 实现。上游仓库声明 AGPL-3.0-or-later，并注明部分依赖/文件可能适用其他许可。若后续移植或复用上游代码、资源或依赖，必须逐项核对许可证、保留版权与许可声明，并履行 AGPL 对修改版本源代码提供等要求。第三方音乐平台接口、登录凭证与内容使用还须遵守各平台条款及适用法律。
