# TECH_PLAN.md

# RandomReminder 技术方案

## 1. 技术选型

| 模块 | 技术 |
|---|---|
| 开发语言 | Kotlin |
| UI | Jetpack Compose |
| 架构 | MVVM |
| 数据库 | Room |
| 设置存储 | DataStore |
| 定时调度 | AlarmManager |
| 后台辅助 | WorkManager |
| 通知 | NotificationManager / NotificationCompat |
| 导航 | Navigation Compose |
| 异步 | Kotlin Coroutines / Flow |

## 2. 架构设计

建议采用分层结构：

```text
app/
├─ data/
│  ├─ database/
│  ├─ dao/
│  ├─ entity/
│  ├─ repository/
│  └─ datastore/
│
├─ domain/
│  ├─ model/
│  ├─ usecase/
│  └─ scheduler/
│
├─ ui/
│  ├─ home/
│  ├─ edit/
│  ├─ history/
│  ├─ settings/
│  ├─ theme/
│  └─ components/
│
├─ notification/
│  ├─ ReminderReceiver.kt
│  ├─ NotificationHelper.kt
│  └─ NotificationActionReceiver.kt
│
├─ worker/
│  ├─ DailyPlanWorker.kt
│  └─ RestoreScheduleWorker.kt
│
└─ MainActivity.kt
```

## 3. 主要模块职责

### 3.1 UI 层

- 使用 Jetpack Compose 实现页面。
- 页面状态从 ViewModel 获取。
- 不直接操作数据库和 AlarmManager。

### 3.2 ViewModel 层

- 负责页面状态。
- 调用 UseCase。
- 暴露 StateFlow 给 UI。

### 3.3 Domain 层

- 保存业务逻辑。
- 包括提醒创建、随机计划生成、时间合法性校验、调度提醒。

### 3.4 Data 层

- Room 数据库。
- DataStore 保存主题、颜色、用户设置。
- Repository 统一数据访问。

### 3.5 Scheduler 层

- 封装 AlarmManager。
- 负责注册、取消、恢复提醒。

### 3.6 Notification 层

- 负责通知渠道。
- 负责显示通知。
- 负责通知点击行为。
- v1.1 后处理通知按钮：完成、10 分钟后提醒。
- v2.x 后可通过 `NotificationExperienceLayer` 预留品牌通知体验适配。

### 3.7 灵动岛 / 原子岛 / Live Updates 边界

Android 没有统一的灵动岛 API。类似灵动岛、原子岛、Live Updates 的展示能力通常由厂商系统或系统通知体验决定，不能作为 Android 通用能力依赖。

vivo/iQOO Origin Island 可能由系统根据通知内容、通知样式、应用类型和当前场景决定是否展示。App 可以把通知内容做得清晰、标准、可操作，但不应把 Origin Island 展示作为核心功能或验收前提。

规划：

- v1.0：只实现标准 Android 通知。
- v1.1：在标准通知中增加「完成」和「10 分钟后提醒」按钮。
- v2.0：实现进行中通知，例如专注倒计时、稍后提醒倒计时。
- v2.x：预留 `NotificationExperienceLayer`，用于封装普通通知、进行中通知、品牌增强展示等差异。

约束：

- 所有灵动岛 / 原子岛 / Live Updates 相关能力都必须有普通通知兜底。
- 品牌增强能力不可影响提醒触发、通知点击、历史记录等核心流程。
- 不为单一厂商能力破坏通用通知架构。

## 4. 通知权限

Android 13/API 33 及以上，普通通知需要运行时权限：

```xml
<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
```

App 首次使用提醒功能前，应解释为什么需要通知权限，然后请求权限。

权限未开启时：

- 首页或设置页显示警告。
- 用户仍可创建提醒规则。
- 但应提示「通知权限未开启，提醒可能无法显示」。

## 5. 精确提醒权限

Reminder 类 App 的核心是准时提醒。建议使用 AlarmManager 进行调度。

对于 Android 12+ / Android 14+ 的精确闹钟限制，需要处理：

- 检查 `AlarmManager.canScheduleExactAlarms()`。
- 未授权时，引导用户到系统设置开启「闹钟和提醒」权限。
- 用户拒绝时，降级使用非精确提醒，并在 UI 明确提示。

权限未开启时的建议文案：

```text
精确提醒权限未开启，提醒可能不会准时触发。
你仍然可以使用 App，但建议在系统设置中允许本应用设置闹钟和提醒。
```

## 6. AlarmManager 使用策略

### 6.1 准点提醒

定时提醒和已经生成的随机提醒计划，使用 AlarmManager 注册。

建议封装接口：

```kotlin
interface ReminderScheduler {
    fun schedule(plan: ReminderPlan)
    fun cancel(planId: Long)
    fun rescheduleAll()
}
```

### 6.2 取消提醒

当用户关闭或删除规则时：

1. 查询该规则未来未执行的计划。
2. 逐个取消 AlarmManager 中的 PendingIntent。
3. 更新数据库状态。

### 6.3 手机重启恢复

需要监听开机广播：

```xml
<uses-permission android:name="android.permission.RECEIVE_BOOT_COMPLETED" />
```

开机后：

1. 查询启用中的提醒规则。
2. 生成缺失的今日随机计划。
3. 重新注册未来未触发的提醒。

## 7. WorkManager 使用策略

WorkManager 不替代准时提醒。

WorkManager 用于：

- 每天检查并生成随机计划。
- App 更新后恢复计划。
- 低优先级维护任务。

不建议只用 WorkManager 发送准时提醒，因为它不保证精确触发。

## 8. 随机计划生成算法

### 8.1 输入

- startTime。
- endTime。
- randomCount。
- minIntervalMinutes。
- repeatRule。

### 8.2 输出

- 多个 ReminderPlan。
- 每个 plan 有具体 triggerAt。
- triggerAt 保存数据库，但不暴露给 UI。

### 8.3 基本校验

```text
范围总分钟数 = endTime - startTime
最小所需跨度 = (randomCount - 1) * minIntervalMinutes

如果 最小所需跨度 > 范围总分钟数：
    无法生成，提示用户修改设置
```

注意：实际算法还要考虑随机点位边界和排序。

### 8.4 算法建议

第一版可用简单稳定算法：

1. 把时间范围转换成分钟。
2. 尝试随机生成 N 个分钟点。
3. 排序。
4. 检查相邻点是否满足最小间隔。
5. 不满足则重试。
6. 重试一定次数仍失败则返回失败。

为了避免极端情况卡住，重试次数建议限制为 100 或 300 次。

后续可以改成更稳定的分段算法。

## 9. 随机时间隐藏策略

数据库允许保存具体触发时间。

UI 层禁止展示随机提醒的具体 triggerAt。

页面可显示：

- 时间范围。
- 随机次数。
- 最小间隔。
- 今日计划状态：未生成 / 已生成 / 已完成 / 等待触发。

页面不可显示：

- 具体触发时刻列表。

## 10. 通知历史写入策略

每个 ReminderPlan 触发时写入 NotificationHistory。

v1.0 状态：

- PENDING：未执行。
- FIRED：已执行。

v1.1 增加：

- COMPLETED：用户点击完成。
- SNOOZED：用户点击稍后提醒。
- IGNORED：用户未操作，后续可选。

## 11. 主题系统

### 11.1 主题模式

使用 DataStore 保存：

```kotlin
enum class ThemeMode {
    FOLLOW_SYSTEM,
    LIGHT,
    DARK
}
```

### 11.2 颜色样式

预设主题：

```kotlin
enum class ColorPreset {
    DEFAULT_BLUE,
    WARM_ORANGE,
    MATCHA_GREEN,
    PURPLE,
    DARK_GRAY,
    RETRO_YELLOW,
    CUSTOM
}
```

### 11.3 自定义颜色

v1.0 可先仅支持预设。

v1.1 支持自定义 primaryColor。

v2.0 支持完整颜色编辑器。

## 12. 测试策略

### 12.1 模拟器测试

适合测试：

- UI。
- 页面跳转。
- 主题切换。
- 表单校验。
- 历史列表。

### 12.2 真机测试

必须测试：

- 通知权限。
- 精确提醒权限。
- 锁屏后提醒。
- 后台清理后提醒。
- 手机重启后恢复。
- 省电模式影响。

## 13. 打包策略

开发时：

- 使用 Android Studio 直接运行到手机。
- 不需要每次打包 APK。

给朋友测试时：

- 打包 debug APK 或 internal release APK。

发布 GitHub 时：

- 建议提供 release APK。
- 附带 CHANGELOG。
- 附带版本说明。
