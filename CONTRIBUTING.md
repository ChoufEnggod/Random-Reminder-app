# 贡献指南

感谢你愿意改进提醒。这个项目仍处在早期阶段，欢迎小而清晰的改动。

## 开发流程

1. Fork 仓库并创建功能分支。
2. 保持改动聚焦，避免把无关重构混在同一次提交里。
3. 提交前运行必要检查：

```powershell
.\gradlew.bat testDebugUnitTest
.\gradlew.bat :app:compileDebugKotlin
```

如果改动影响打包或资源，也请运行：

```powershell
.\gradlew.bat assembleDebug
```

## 代码风格

- 优先沿用现有 Kotlin、Compose 和 Room 写法。
- 用户可见文案尽量使用直接、易懂的中文。
- 提醒调度、通知、权限和历史记录相关改动需要补充或更新测试。

## Issue 与 Pull Request

- 报告问题时，请说明设备系统版本、应用版本、复现步骤和预期结果。
- Pull Request 请写清楚改动范围、验证方式和仍然存在的风险。
- 不要提交本机文件、构建产物、APK、AAB、密钥或 `local.properties`。
