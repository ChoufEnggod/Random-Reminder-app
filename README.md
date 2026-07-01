# 提醒

提醒是一个本地优先的 Android 提醒应用，支持定时提醒、随机提醒、通知历史、主题外观设置和基础提醒可靠性引导。

项目曾用英文名 `RandomReminder`。当前 App 显示名称为「提醒」，仓库和 Gradle 项目名仍保留 `RandomReminder`。

## 功能

- 创建定时提醒。
- 创建随机提醒，并按时间范围和次数生成当天计划。
- 随机提醒不在界面暴露具体触发时间，只展示范围、次数和状态。
- 支持提醒通知、完成、稍后提醒和通知历史。
- 支持开机、应用更新、解锁后的提醒恢复检查。
- 支持跟随系统、浅色、深色主题。
- 数据仅保存在设备本地，不需要登录或联网。

## 技术栈

- Kotlin
- Android Gradle Plugin 8.5.2
- Jetpack Compose
- Material 3
- Room
- DataStore
- AlarmManager / NotificationManager
- JUnit

## 环境要求

- Android Studio Koala 或更新版本
- JDK 17
- Android SDK 35
- 最低 Android 版本：Android 8.0，API 26

## 本地开发

克隆仓库后，使用 Android Studio 打开项目，等待 Gradle 同步完成。

常用命令：

```powershell
.\gradlew.bat testDebugUnitTest
.\gradlew.bat :app:compileDebugKotlin
.\gradlew.bat assembleDebug
```

调试 APK 生成位置：

```text
app/build/outputs/apk/debug/app-debug.apk
```

## 权限说明

应用会根据系统版本和提醒功能需要请求以下权限：

- 通知权限：用于显示提醒。
- 精确闹钟权限：用于尽量准时触发提醒。
- 开机完成广播：用于设备重启后恢复未来提醒。

应用不包含账号系统、云同步或网络请求。

## 文档

- [产品需求](PRODUCT_REQUIREMENTS.md)
- [功能列表](FEATURE_LIST.md)
- [技术方案](TECH_PLAN.md)
- [数据模型](DATA_MODEL.md)
- [UI 设计](UI_DESIGN.md)
- [验收清单](ACCEPTANCE.md)
- [开发日志](DEVELOPMENT_LOG.md)
- [待办事项](TODO.md)

## 隐私

隐私说明见 [PRIVACY.md](PRIVACY.md)。

## 参与贡献

贡献方式见 [CONTRIBUTING.md](CONTRIBUTING.md)。

## 开源协议

本项目使用 [MIT License](LICENSE)。
