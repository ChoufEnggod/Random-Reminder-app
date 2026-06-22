# REFERENCES.md

# RandomReminder 参考资料

以下资料用于确认 Android 通知、精确闹钟和后台任务设计。

## Android 官方资料

1. Notification runtime permission
   - 说明 Android 13/API 33 及以上通知运行时权限 `POST_NOTIFICATIONS`。
   - https://developer.android.com/develop/ui/compose/notifications/notification-permission

2. Create a notification
   - 说明通知创建、通知点击、通知 action button 等。
   - https://developer.android.com/develop/ui/compose/notifications/create-notification

3. Schedule exact alarms are denied by default
   - 说明 Android 14 精确闹钟权限默认策略变化。
   - https://developer.android.com/about/versions/14/changes/schedule-exact-alarms

4. Schedule alarms
   - 说明 AlarmManager、精确/非精确提醒、权限和恢复策略。
   - https://developer.android.com/develop/background-work/services/alarms

5. Request special permissions
   - 说明特殊权限请求流程，例如精确闹钟权限。
   - https://developer.android.com/training/permissions/requesting-special

6. WorkManager Getting started
   - 说明 WorkManager 用于可调度后台工作。
   - https://developer.android.com/develop/background-work/background-tasks/persistent/getting-started

## 项目内设计结论

- 准点提醒使用 AlarmManager。
- 每日计划生成和维护任务可以使用 WorkManager。
- Android 13+ 需要处理通知权限。
- Android 12+/14+ 需要处理精确提醒特殊权限。
- 随机提醒的具体触发时间只保存在数据库中，不显示给用户。
- Android 没有统一的灵动岛 API。
- vivo/iQOO Origin Island 可能由系统根据通知内容决定展示，App 不应依赖它作为核心功能。
- v1.0 只做标准通知，v1.1 做通知按钮，v2.0 做进行中通知，v2.x 预留 `NotificationExperienceLayer`。
- 所有灵动岛 / 原子岛 / Live Updates 相关功能都必须有普通通知兜底。
