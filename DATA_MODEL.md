# DATA_MODEL.md

# RandomReminder 数据模型设计

## 1. 数据库概述

使用 Room 保存本地数据。

主要实体：

```text
ReminderRule      提醒规则
ReminderPlan      具体提醒计划
NotificationLog   通知历史
ThemeSettings     主题设置，建议用 DataStore
```

## 2. ReminderRule

表示用户创建的一条提醒规则。

```kotlin
@Entity(tableName = "reminder_rules")
data class ReminderRuleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val content: String?,
    val type: ReminderType,
    val enabled: Boolean,
    val repeatType: RepeatType,
    val repeatDays: String?,
    val fixedTimeMinutes: Int?,
    val randomStartMinutes: Int?,
    val randomEndMinutes: Int?,
    val randomCount: Int?,
    val minIntervalMinutes: Int?,
    val createdAt: Long,
    val updatedAt: Long
)
```

### 2.1 字段说明

| 字段 | 说明 |
|---|---|
| id | 规则 ID |
| title | 提醒标题 |
| content | 提醒内容 |
| type | 定时或随机 |
| enabled | 是否启用 |
| repeatType | 重复类型 |
| repeatDays | 自定义星期，例如 1,3,5 |
| fixedTimeMinutes | 定时提醒触发时间，按当天分钟数保存 |
| randomStartMinutes | 随机范围开始，按当天分钟数保存 |
| randomEndMinutes | 随机范围结束，按当天分钟数保存 |
| randomCount | 随机次数 |
| minIntervalMinutes | 最小间隔 |
| createdAt | 创建时间 |
| updatedAt | 更新时间 |

## 3. ReminderType

```kotlin
enum class ReminderType {
    FIXED,
    RANDOM
}
```

## 4. RepeatType

```kotlin
enum class RepeatType {
    ONCE,
    DAILY,
    WEEKLY,
    CUSTOM_DAYS
}
```

## 5. ReminderPlan

表示某一次具体要触发的提醒。

随机提醒的具体触发时间保存在这里，但 UI 不展示。

```kotlin
@Entity(tableName = "reminder_plans")
data class ReminderPlanEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val ruleId: Long,
    val triggerAt: Long,
    val status: PlanStatus,
    val isRandomGenerated: Boolean,
    val generatedForDate: String?,
    val createdAt: Long,
    val firedAt: Long?
)
```

### 5.1 字段说明

| 字段 | 说明 |
|---|---|
| id | 计划 ID |
| ruleId | 所属规则 ID |
| triggerAt | 实际触发时间戳 |
| status | 计划状态 |
| isRandomGenerated | 是否随机生成 |
| generatedForDate | 生成对应日期，例如 2026-06-22 |
| createdAt | 创建时间 |
| firedAt | 实际触发时间 |

## 6. PlanStatus

```kotlin
enum class PlanStatus {
    PENDING,
    FIRED,
    CANCELLED,
    MISSED
}
```

## 7. NotificationLog

表示通知历史记录。

```kotlin
@Entity(tableName = "notification_logs")
data class NotificationLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val ruleId: Long,
    val planId: Long?,
    val title: String,
    val content: String?,
    val reminderType: ReminderType,
    val status: NotificationStatus,
    val displayTime: Long,
    val userAction: UserAction?,
    val createdAt: Long
)
```

### 7.1 字段说明

| 字段 | 说明 |
|---|---|
| id | 历史 ID |
| ruleId | 所属规则 ID |
| planId | 对应计划 ID |
| title | 当时的提醒标题快照 |
| content | 当时的提醒内容快照 |
| reminderType | 定时/随机 |
| status | 通知状态 |
| displayTime | 外部列表显示时间 |
| userAction | 用户操作 |
| createdAt | 创建时间 |

## 8. NotificationStatus

```kotlin
enum class NotificationStatus {
    PENDING,
    FIRED,
    COMPLETED,
    SNOOZED,
    FAILED
}
```

v1.0 至少支持：

- PENDING。
- FIRED。

## 9. UserAction

```kotlin
enum class UserAction {
    OPENED,
    COMPLETED,
    SNOOZED_10_MINUTES,
    DISMISSED
}
```

v1.0 可先只记录 OPENED。

v1.1 增加 COMPLETED 和 SNOOZED_10_MINUTES。

## 10. ThemeSettings

建议使用 DataStore，不一定放 Room。

```kotlin
data class ThemeSettings(
    val themeMode: ThemeMode,
    val colorPreset: ColorPreset,
    val customPrimaryColor: Long?,
    val customBackgroundColor: Long?,
    val customCardColor: Long?,
    val customTextColor: Long?,
    val customSuccessColor: Long?,
    val customFailureColor: Long?
)
```

## 11. ThemeMode

```kotlin
enum class ThemeMode {
    FOLLOW_SYSTEM,
    LIGHT,
    DARK
}
```

## 12. ColorPreset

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

## 13. DAO 建议

### 13.1 ReminderRuleDao

```kotlin
@Dao
interface ReminderRuleDao {
    @Query("SELECT * FROM reminder_rules ORDER BY updatedAt DESC")
    fun observeAllRules(): Flow<List<ReminderRuleEntity>>

    @Query("SELECT * FROM reminder_rules WHERE enabled = 1")
    suspend fun getEnabledRules(): List<ReminderRuleEntity>

    @Insert
    suspend fun insert(rule: ReminderRuleEntity): Long

    @Update
    suspend fun update(rule: ReminderRuleEntity)

    @Delete
    suspend fun delete(rule: ReminderRuleEntity)
}
```

### 13.2 ReminderPlanDao

```kotlin
@Dao
interface ReminderPlanDao {
    @Query("SELECT * FROM reminder_plans WHERE status = 'PENDING' AND triggerAt >= :now")
    suspend fun getFuturePendingPlans(now: Long): List<ReminderPlanEntity>

    @Query("SELECT * FROM reminder_plans WHERE ruleId = :ruleId AND status = 'PENDING'")
    suspend fun getPendingPlansByRule(ruleId: Long): List<ReminderPlanEntity>

    @Insert
    suspend fun insert(plan: ReminderPlanEntity): Long

    @Update
    suspend fun update(plan: ReminderPlanEntity)
}
```

### 13.3 NotificationLogDao

```kotlin
@Dao
interface NotificationLogDao {
    @Query("SELECT * FROM notification_logs ORDER BY displayTime DESC")
    fun observeLogs(): Flow<List<NotificationLogEntity>>

    @Query("SELECT * FROM notification_logs WHERE id = :id")
    suspend fun getLogById(id: Long): NotificationLogEntity?

    @Insert
    suspend fun insert(log: NotificationLogEntity): Long

    @Update
    suspend fun update(log: NotificationLogEntity)
}
```

## 14. 数据隐私

v1.0 所有数据只保存在本地。

不上传：

- 提醒标题。
- 提醒内容。
- 通知历史。
- 用户主题设置。

## 15. 重要约束

- 随机触发时间只能用于内部调度。
- UI 不展示随机提醒的具体触发时间。
- 删除规则时必须取消对应未来计划。
- 停用规则时必须取消对应未来计划。
- 重启手机后必须恢复未来计划。
