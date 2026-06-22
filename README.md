# RandomReminder 开发文档

RandomReminder 是一个本地单机 Android 提醒 App，核心功能是让用户创建「定时提醒」或「随机提醒」。随机提醒采用每天自动重新生成计划的方式，但不会向用户暴露具体触发时间，只展示时间范围、次数和状态。

## 项目定位

- 面向个人和朋友使用。
- 第一阶段不做登录、不做云同步、不做联网功能。
- 体验稳定后可上传 GitHub。
- 技术栈采用 Kotlin 原生 Android。

## 推荐技术栈

| 模块 | 技术 |
|---|---|
| 开发工具 | Android Studio |
| 开发语言 | Kotlin |
| UI | Jetpack Compose |
| 架构 | MVVM |
| 本地数据库 | Room |
| 准点提醒 | AlarmManager |
| 后台辅助任务 | WorkManager |
| 通知 | NotificationManager / NotificationCompat |
| 设置存储 | DataStore |
| 最低支持 | 建议 Android 8.0+，可根据实际项目调整 |

## 文档目录

```text
RandomReminder_DevDocs/
├─ README.md
├─ PRODUCT_REQUIREMENTS.md
├─ FEATURE_LIST.md
├─ UI_DESIGN.md
├─ TECH_PLAN.md
├─ DATA_MODEL.md
├─ DEVELOPMENT_PLAN.md
├─ ACCEPTANCE.md
├─ TODO.md
└─ REFERENCES.md
```

## 第一版目标

v1.0 只做核心可用版本：

1. 创建定时提醒。
2. 创建随机提醒。
3. 每天自动生成随机提醒计划。
4. 随机提醒不显示具体触发时间。
5. 支持最小间隔校验。
6. 支持通知历史。
7. 历史页采用类似微信会话列表的样式。
8. 已执行显示绿色小方框和小勾。
9. 未执行显示红色小方框和叉。
10. 支持跟随系统 / 浅色 / 深色主题。
11. 设置页提供外观入口和预设颜色样式。

## 暂定项目名

- 英文项目名：RandomReminder
- 中文名：随机提醒
- App 名称后续可再改。
