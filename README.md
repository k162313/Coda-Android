# Coda Android

独立 Android 原生移植工程，基于 Kotlin、Jetpack Compose 与 AndroidX Media3。

## 当前版本：0.1.1

已实现：
- Android 原生界面，支持跟随系统深色 / 浅色主题
- 通过 Android 系统文件选择器导入多个本地音频文件
- 本地曲库列表与歌曲名称搜索
- 基于 AndroidX Media3 ExoPlayer 的本地音频播放
- 迷你播放器、播放 / 暂停、上一首 / 下一首、进度拖动与单曲循环
- GitHub Actions 自动构建 Debug APK

仍在开发：
- 后台播放服务、通知栏 / 锁屏控制与播放队列持久化
- 歌词解析与同步显示
- 自定义在线音源配置导入和适配
- 网易云音乐、QQ 音乐、酷狗音乐、汽水音乐的平台登录、搜索、歌单与播放接口

注意：当前版本可播放用户通过系统文件选择器有权访问的本地音频。在线平台入口目前仅作界面展示，尚未连接平台服务；不要将本版本理解为完整的多平台在线音乐客户端。

## 构建

需要 JDK 17、Android SDK 35 与 Gradle：
```bash
gradle assembleDebug
```
APK 输出：`app/build/outputs/apk/debug/app-debug.apk`。

## 上游与许可

本项目以 Wow-CaiCai/Coda 的公开功能与交互为移植目标，不复制其 SwiftUI 实现。上游仓库声明 AGPL-3.0-or-later，并注明部分依赖/文件可能适用其他许可。若后续移植或复用上游代码、资源或依赖，必须逐项核对许可证、保留版权与许可声明，并履行 AGPL 对修改版本源代码提供等要求。第三方音乐平台接口、登录凭证与内容使用还须遵守各平台条款及适用法律。
