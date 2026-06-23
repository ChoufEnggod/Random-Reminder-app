# Development Log

## Commit: 50666a4
- Message: fix: record missed reminder history
- 子项目/阶段: Missed History 子项目
- 根因: 过期且未触发的 pending 任务原先没有历史记录，重新进入 App 后既无法解释本次提醒结果，也可能继续残留在今日页。
- 主要内容: 新增 MissedReminderReconciler；为 NotificationLog 增加 missed action 写入能力；若过期 pending plan 没有 triggered / completed / skipped / snoozed / missed 记录，则幂等写入“已错过”并将计划移出今日待处理状态；历史页显示原定时间和“已错过”；在 Boot reconcile 与进入今日页时执行扫描。
- 主要文件: NotificationLogDao.kt、NotificationLogRepository.kt、MissedReminderReconciler.kt、AlarmReconcileCoordinator.kt、ReminderBootReceiver.kt、NavigationShell.kt、HistoryScreen.kt 及对应 Repository、History、TodayPlan 测试。
- 测试状态: `.\gradlew.bat testDebugUnitTest` BUILD SUCCESSFUL；`.\gradlew.bat :app:compileDebugKotlin` BUILD SUCCESSFUL；该组暂存内容另行编译通过。
- 真机测试结果: 制造错过提醒后重新打开 App，历史页显示“已错过”；同一任务不会重复写入；今日页不再显示已错过任务。
- 当前 git status: 功能提交后 clean。
- 备注: 没有修改 NotificationLog 表结构，没有新增 Room migration，不新建 ReminderPlan，不修改 ReminderPlan 生成逻辑或 randomCount。

## Commit: 51d1e25
- Message: feat: add first launch permission guidance
- 子项目/阶段: Permission UI / First Launch Guidance 子项目
- 根因: vivo / iQOO 等设备需要用户允许自启动，才能提高清后台和重启后的提醒可靠性；首次使用时缺少集中且不会反复打扰的设置引导。
- 主要内容: 新增 FirstLaunchPermissionGuidance；首次启动显示“让提醒更准时”弹窗；“去完善设置”进入权限说明页，“稍后再说”关闭并记录已展示；权限页新增“自启动 / 开机启动”说明、厂商路径和设置跳转；vivo / iQOO 路径为“系统设置 → 应用与权限 → 权限管理 → 自启动 → 提醒 → 允许”；跳转失败时回退到通用设置并显示手动提示。
- 主要文件: MainActivity.kt、BackgroundPermissionNavigator.kt、FirstLaunchPermissionGuidance.kt、NavigationShell.kt、SettingsScreen.kt、FirstLaunchPermissionGuidanceTest.kt。
- 测试状态: `.\gradlew.bat testDebugUnitTest` BUILD SUCCESSFUL；`.\gradlew.bat :app:compileDebugKotlin` BUILD SUCCESSFUL；该组暂存内容另行编译通过。
- 真机测试结果: 首次弹窗、进入权限页、稍后关闭且不重复展示、自启动说明和跳转均通过；开启自启动后清后台提醒正常。
- 当前 git status: 功能提交后 clean。
- 备注: 厂商自启动与后台耗电无法像通知权限一样稳定检测，只能引导用户手动确认；强行停止 App 后，普通 App 无法 100% 保证后台触发；没有改 App 名称、桌面图标或通知投递主链路。

## Commit: 867a7b0
- Message: fix: restore reminder alarms after boot
- 子项目/阶段: Boot / Alarm Reconcile 子项目
- 根因: 设备重启会清空 AlarmManager 注册项，已有 ReminderPlan 和 active snooze 数据不会自动恢复为系统闹钟。
- 主要内容: Manifest 增加 RECEIVE_BOOT_COMPLETED 与 ReminderBootReceiver；BOOT_COMPLETED、MY_PACKAGE_REPLACED、USER_UNLOCKED 统一进入 AlarmReconcileCoordinator；补注册今天未来 pending plan 和 active snooze；增加 PendingPlanAlarmReconciler、Boot / reconcile 诊断日志及 ReminderAlarmReceiver 顶层异常日志；保持计划状态和随机次数不变。
- 主要文件: AndroidManifest.xml、AlarmReconcileCoordinator.kt、PendingPlanAlarmReconciler.kt、ReminderAlarmReceiver.kt、ReminderBootReceiver.kt、ReminderScheduleDiagnostics.kt、AlarmReconcileCoordinatorTest.kt、PendingPlanAlarmReconcilerTest.kt。
- 测试状态: `.\gradlew.bat testDebugUnitTest` BUILD SUCCESSFUL；`.\gradlew.bat :app:compileDebugKotlin` BUILD SUCCESSFUL；该组暂存内容另行编译通过。
- 真机测试结果: 开启自启动后，清后台到点提醒正常；设备重启且不打开 App 时，到点提醒正常。
- 当前 git status: 功能提交后 clean。
- 备注: 没有新增 Room migration，没有修改 NotificationLog 表结构，没有修改 ReminderPlan 生成逻辑或 randomCount 去重逻辑。

## V1.0 Reliability 收尾说明
- 本阶段没有改 App 名称或桌面图标，没有做历史统计图、云同步，也没有恢复 mock 假数据。
- 提交前完整测试与编译均 BUILD SUCCESSFUL；存在 Android Gradle Plugin 8.5.2 对 compileSdk 35 的兼容性警告。
- 未执行 push。

## Commit: a224a95
- Message: fix: reconcile snoozed reminder alarms
- 子项目/阶段: Notification / Snooze Reconcile 子项目
- 根因: active snooze 已有 NotificationLog 与 ReminderPlan 数据库记录，但 AlarmManager 闹钟可能因系统清理或首次注册失败而丢失，此前缺少 App 启动或返回今日页后的补注册机制。
- 主要内容: 新增 SnoozeAlarmReconciler；App 启动或回到今日页时扫描 active snooze，并在今日页显示“已稍后”状态；对未来 active snooze 使用 setAlarmClock 重新注册；继续使用稳定 requestCode 与 FLAG_UPDATE_CURRENT，避免重复闹钟堆叠；对逾期不超过 30 分钟的 snooze 安排 1 秒后补触发，超过 30 分钟的旧 snooze 跳过；完成或跳过后不再展示和补注册；不新建 ReminderPlan，不把 snoozed plan 改回 pending，不影响 randomCount。
- 主要文件:
  - app/src/main/java/com/feng/randomreminder/notification/AndroidReminderSnoozeScheduler.kt
  - app/src/main/java/com/feng/randomreminder/notification/ReminderAlarmReceiver.kt
  - app/src/main/java/com/feng/randomreminder/notification/ReminderScheduleDiagnostics.kt
  - app/src/main/java/com/feng/randomreminder/notification/SnoozeAlarmReconciler.kt
  - app/src/main/java/com/feng/randomreminder/ui/navigation/NavigationShell.kt
  - app/src/main/java/com/feng/randomreminder/ui/screens/home/HomeScreen.kt
  - app/src/test/java/com/feng/randomreminder/notification/SnoozeAlarmReconcilerTest.kt
  - app/src/test/java/com/feng/randomreminder/ui/navigation/TodayPlanSummaryBuilderTest.kt
- 测试状态: `.\gradlew.bat testDebugUnitTest` BUILD SUCCESSFUL；`.\gradlew.bat :app:compileDebugKotlin` BUILD SUCCESSFUL；存在 Android Gradle Plugin 8.5.2 对 compileSdk 35 的兼容性警告。
- 真机测试结果: 点击“稍后 10 分钟”后今日页显示 active snooze；到点可再次提醒且仍有完成 / 跳过 / 稍后 10 分钟；完成后今日页不再显示；历史页记录正常；关闭 App 后重新进入今日页可补注册并到点提醒。
- 当前 git status: 功能提交后 clean；更新本文档后仅 DEVELOPMENT_LOG.md 变更待提交。
- 备注: 没有修改 NotificationLog 表结构，没有新增 Room migration，没有修改 ReminderPlan 生成逻辑或 randomCount 去重逻辑；没有做历史统计图、云同步，也没有改 App 名称、桌面图标或权限说明页，没有恢复 mock 假数据。

## Commit: bc5c6ce
- Message: feat: add reminder notification actions
- 子项目/阶段: Notification 子项目 + Notification UI / 通知动作、稍后提醒与通知展示修复
- 主要内容: 通知增加“完成 / 跳过 / 稍后 10 分钟”动作；新增 ReminderActionReceiver、ReminderNotificationActionHandler、AndroidReminderSnoozeScheduler；稍后提醒使用 snooze alarm 再次投递；Receiver 区分普通 plan trigger 与 snooze trigger；通知触发与动作处理写入 NotificationLog；已处理计划不再进入今日未来计划；新增专用通知小图标 ic_stat_reminder，并统一使用 setSmallIcon；保持 HIGH importance、priority、category、visibility 等提醒展示设置。
- 主要文件:
  - app/src/main/AndroidManifest.xml
  - app/src/main/java/com/feng/randomreminder/notification/AndroidReminderSnoozeScheduler.kt
  - app/src/main/java/com/feng/randomreminder/notification/ReminderActionReceiver.kt
  - app/src/main/java/com/feng/randomreminder/notification/ReminderAlarmReceiver.kt
  - app/src/main/java/com/feng/randomreminder/notification/ReminderNotificationActionHandler.kt
  - app/src/main/java/com/feng/randomreminder/notification/ReminderScheduleDiagnostics.kt
  - app/src/main/res/drawable/ic_stat_reminder.xml
  - app/src/test/java/com/feng/randomreminder/notification/ReminderNotificationActionHandlerTest.kt
- 测试状态: 提交前已执行 `.\gradlew.bat testDebugUnitTest` 和 `.\gradlew.bat :app:compileDebugKotlin`，均 BUILD SUCCESSFUL；存在 Android Gradle Plugin 对 compileSdk 35 的兼容性警告。
- 真机测试结果: 完成按钮可用；跳过按钮可用；稍后 10 分钟可再次提醒；普通提醒可用；历史页显示真实记录；今日页不显示已处理计划；通知小图标与横幅展示修复通过。
- 当前 git status: clean
- 备注: 通知展示修复与 action/snooze 共享 `ReminderAlarmReceiver.kt`，为避免脆弱拆分合并到本提交；本阶段没有做历史统计图、云同步，也没有改 App 名称 / 桌面图标 / 权限说明页，没有恢复 mock 假数据。

## Commit: 9e69cab
- Message: feat: add reminder alert modes
- 子项目/阶段: Notification Sound / Vibration 子项目 / 提醒强度三档
- 主要内容: 新增 AlertMode；ReminderRule、RandomReminderRule、ReminderEntity、Mapper、RepositoryRecord 适配 alertMode；EditorScreen 新增“提醒方式”选择，默认普通；支持普通、震动、响铃 + 震动三档；三种提醒强度使用不同 channelId；响铃 + 震动使用系统默认闹钟铃声，fallback 到系统默认通知音；不写死本地音乐路径。
- 主要文件:
  - app/src/main/java/com/feng/randomreminder/domain/model/AlertMode.kt
  - app/src/main/java/com/feng/randomreminder/domain/model/ReminderRule.kt
  - app/src/main/java/com/feng/randomreminder/domain/model/RandomReminderRule.kt
  - app/src/main/java/com/feng/randomreminder/data/local/entity/ReminderEntity.kt
  - app/src/main/java/com/feng/randomreminder/data/mapper/ReminderMapper.kt
  - app/src/main/java/com/feng/randomreminder/data/repository/ReminderRecord.kt
  - app/src/main/java/com/feng/randomreminder/notification/ReminderNotificationChannels.kt
  - app/src/main/java/com/feng/randomreminder/ui/screens/editor/EditorScreen.kt
- 测试状态: 提交前已执行 `.\gradlew.bat testDebugUnitTest` 和 `.\gradlew.bat :app:compileDebugKotlin`，均 BUILD SUCCESSFUL；存在 Android Gradle Plugin 对 compileSdk 35 的兼容性警告。
- 真机测试结果: 普通提醒可用；震动提醒可用；响铃 + 震动可用。
- 当前 git status: clean
- 备注: Room version 已随 NotificationLog 提交从 2 升到 4，包含 MIGRATION_2_3 与 MIGRATION_3_4；MIGRATION_3_4 为 reminders 增加 `alertMode TEXT NOT NULL DEFAULT 'NORMAL'`；本阶段没有改 NotificationLog 表结构。

## Commit: 0f018e1
- Message: feat: add notification history logs
- 子项目/阶段: Notification / History 子项目 / NotificationLog 数据层与历史页
- 主要内容: 新增 NotificationLogEntity、NotificationLogDao、NotificationLogRepository；AppDatabase 引入 notification_logs 表并升级 Room version；新增 MIGRATION_2_3 创建 notification_logs 表和索引；HistoryScreen 读取真实 NotificationLog 数据，按“今天 / 昨天 / 更早”分组，显示提醒标题、内容、触发时间和操作状态；移除历史页 mock / 占位假数据；补充 Repository 测试。
- 主要文件:
  - app/src/main/java/com/feng/randomreminder/data/local/entity/NotificationLogEntity.kt
  - app/src/main/java/com/feng/randomreminder/data/local/dao/NotificationLogDao.kt
  - app/src/main/java/com/feng/randomreminder/data/repository/NotificationLogRepository.kt
  - app/src/main/java/com/feng/randomreminder/data/local/database/AppDatabase.kt
  - app/src/main/java/com/feng/randomreminder/ui/navigation/NavigationShell.kt
  - app/src/main/java/com/feng/randomreminder/ui/screens/history/HistoryScreen.kt
  - app/src/test/java/com/feng/randomreminder/data/repository/NotificationLogRepositoryTest.kt
- 测试状态: 提交前已执行 `.\gradlew.bat testDebugUnitTest` 和 `.\gradlew.bat :app:compileDebugKotlin`，均 BUILD SUCCESSFUL；存在 Android Gradle Plugin 对 compileSdk 35 的兼容性警告。
- 真机测试结果: 历史页显示真实记录。
- 当前 git status: clean
- 备注: Room version 从 2 升到 4；MIGRATION_2_3 创建 notification_logs 表和 reminderId/planId、triggeredAtMillis 索引；MIGRATION_3_4 为后续 alertMode 提交增加 reminders.alertMode 字段。共享数据库文件不做脆弱拆分。

## Commit: 781df99
- Message: feat: update app branding
- 子项目/阶段: Branding / App 名称与图标
- 主要内容: App 对外显示名称改为“提醒”；更新 strings、颜色和主题资源；替换 launcher icon、round icon、adaptive icon foreground/background 和各密度 mipmap 资源；删除旧 drawable foreground vector，adaptive icon 已改为引用新的 mipmap foreground。
- 主要文件:
  - app/src/main/res/values/strings.xml
  - app/src/main/res/values/colors.xml
  - app/src/main/res/values/themes.xml
  - app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml
  - app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml
  - app/src/main/res/mipmap-*/ic_launcher*.png
  - app/src/main/res/drawable/ic_launcher_foreground.xml
- 测试状态: 提交前已执行 `.\gradlew.bat testDebugUnitTest` 和 `.\gradlew.bat :app:compileDebugKotlin`，均 BUILD SUCCESSFUL；存在 Android Gradle Plugin 对 compileSdk 35 的兼容性警告。
- 真机测试结果: App 名称显示为“提醒”；新图标替换成功。
- 当前 git status: clean
- 备注: 本阶段没有做 NotificationLog、完成 / 跳过 / 稍后提醒按钮、历史统计图，也没有恢复 mock 假数据。

## Commit: 947e441
- Message: feat: improve reminder permission guidance
- 子项目/阶段: Permission UI / 后台耗电与厂商权限引导
- 主要内容: 权限说明页加入通知权限、精确闹钟、后台运行 / 后台耗电说明；后台运行状态显示“需要手动确认”；加入 vivo/iQOO、小米、OPPO/一加/realme、华为/荣耀、三星、Pixel/原生 Android 的手动路径；普通权限页不直接显示测试 Alarm。
- 主要文件:
  - app/src/main/java/com/feng/randomreminder/ui/screens/settings/SettingsScreen.kt
- 测试状态: 提交前已执行 `.\gradlew.bat testDebugUnitTest` 和 `.\gradlew.bat :app:compileDebugKotlin`，均 BUILD SUCCESSFUL；存在 Android Gradle Plugin 对 compileSdk 35 的兼容性警告。
- 真机测试结果: 权限页不再普通显示测试 Alarm。
- 当前 git status: clean
- 备注: 厂商后台设置跳转基础能力在通知调度提交中作为依赖加入；本阶段没有做 NotificationLog、完成 / 跳过 / 稍后提醒按钮、历史统计图，也没有恢复 mock 假数据。

## Commit: e3b376a
- Message: fix: prevent duplicate reminder plans
- 子项目/阶段: ReminderPlan + Reminder UI / 计划去重、状态文案、顶部反馈
- 主要内容: 随机计划使用稳定 seed 和稳定 planId；修复 randomCount 5/6 重复生成翻倍；仅一次已过期时列表和详情状态统一；暂停、启用、已过期文案统一；保存 / 调度 / 暂停反馈改为顶部浮动提示；相关单元测试更新。
- 主要文件:
  - app/src/main/java/com/feng/randomreminder/data/repository/ReminderPlanRepository.kt
  - app/src/main/java/com/feng/randomreminder/ui/ReminderStatusText.kt
  - app/src/main/java/com/feng/randomreminder/ui/screens/editor/EditorScreen.kt
  - app/src/main/java/com/feng/randomreminder/ui/screens/home/HomeScreen.kt
  - app/src/test/java/com/feng/randomreminder/ui/screens/editor/ReminderEditorFormTest.kt
- 测试状态: 提交前已执行 `.\gradlew.bat testDebugUnitTest` 和 `.\gradlew.bat :app:compileDebugKotlin`，均 BUILD SUCCESSFUL；存在 Android Gradle Plugin 对 compileSdk 35 的兼容性警告。
- 真机测试结果: randomCount 5/6 不再翻倍；仅一次过期状态一致；顶部反馈显示正常。
- 当前 git status: clean
- 备注: 本阶段没有做 NotificationLog、完成 / 跳过 / 稍后提醒按钮、历史统计图，也没有恢复 mock 假数据。

## Commit: a943173
- Message: fix: stabilize reminder alarm delivery
- 子项目/阶段: Notification 子项目 / 后台 Alarm 投递稳定性
- 主要内容: 接入 AlarmManager 后台提醒调度；broadcast PendingIntent 指向 ReminderAlarmReceiver；Receiver 后台收到广播后创建通知渠道、校验 plan/reminder 状态并 notify；设置通知渠道、通知优先级和锁屏可见性；加入 ReminderScheduleDiagnostics / Logcat 诊断；保留内部测试 Alarm 调度器；Manifest 增加通知、Receiver、闹钟相关配置。
- 主要文件:
  - app/src/main/AndroidManifest.xml
  - app/src/main/java/com/example/randomreminder/MainActivity.kt
  - app/src/main/java/com/feng/randomreminder/notification/*.kt
  - app/src/main/java/com/feng/randomreminder/permission/BackgroundPermissionNavigator.kt
  - app/src/main/java/com/feng/randomreminder/data/local/dao/ReminderPlanDao.kt
  - app/src/main/java/com/feng/randomreminder/data/repository/ReminderRepository.kt
  - app/src/main/java/com/feng/randomreminder/ui/navigation/NavigationShell.kt
  - app/src/test/java/com/feng/randomreminder/notification/*.kt
  - app/src/test/java/com/feng/randomreminder/data/repository/ReminderPlanRepositoryTest.kt
  - app/src/test/java/com/feng/randomreminder/data/repository/ReminderRepositoryTest.kt
- 测试状态: 提交前已执行 `.\gradlew.bat testDebugUnitTest` 和 `.\gradlew.bat :app:compileDebugKotlin`，均 BUILD SUCCESSFUL；存在 Android Gradle Plugin 对 compileSdk 35 的兼容性警告。
- 真机测试结果: 允许后台耗电后，桌面 / 锁屏提醒可通知。
- 当前 git status: clean
- 备注: 部分权限入口和后台耗电跳转是通知投递稳定性的依赖，和调度入口文件存在交叉；本阶段没有做 NotificationLog、完成 / 跳过 / 稍后提醒按钮、历史统计图，也没有恢复 mock 假数据。

## Commit: 2ff23e8
- Message: feat: support weekly weekday selection
- 子项目/阶段: Reminder Editor 表单子项目 + Domain 展示子项目 / 每周重复规则
- 主要内容: 每周规则不再固定周一；新建每周提醒默认当前星期；用户可以选择周一到周日；编辑时能还原原来的星期；列表、详情和今日页可显示“每周几”；补充每周规则表单单元测试。
- 主要文件:
  - app/src/main/java/com/feng/randomreminder/domain/usecase/GetReminderDisplayTextUseCase.kt
  - app/src/main/java/com/feng/randomreminder/ui/screens/editor/EditorScreen.kt
  - app/src/test/java/com/feng/randomreminder/ui/screens/editor/ReminderEditorFormTest.kt
- 测试状态: 提交前已执行 `.\gradlew.bat testDebugUnitTest` 和 `.\gradlew.bat :app:compileDebugKotlin`，均 BUILD SUCCESSFUL；存在 Android Gradle Plugin 对 compileSdk 35 的兼容性警告。
- 当前 git status: clean
- 备注: 本阶段没有接入 AlarmManager、通知权限、通知发送、开机恢复、NotificationLog 或真实历史统计。

## Commit: c2b45e4
- Message: feat: add reminder daily plan generation
- 子项目/阶段: Data 子项目 + 今日页 UI 子项目 / ReminderPlan 今日页计划接入
- 主要内容: ReminderPlan DAO / Repository 增加未来 pending 计划查询；今日页读取真实 ReminderPlan 并显示今日计划；定时提醒显示今日时间，随机提醒只显示计划次数，不展示具体随机时间；补充今日计划与每周生成逻辑相关测试。
- 主要文件:
  - app/src/main/java/com/feng/randomreminder/data/local/dao/ReminderPlanDao.kt
  - app/src/main/java/com/feng/randomreminder/data/repository/ReminderPlanRepository.kt
  - app/src/main/java/com/feng/randomreminder/ui/navigation/NavigationShell.kt
  - app/src/main/java/com/feng/randomreminder/ui/screens/home/HomeScreen.kt
  - app/src/test/java/com/feng/randomreminder/data/repository/ReminderPlanRepositoryTest.kt
  - app/src/test/java/com/feng/randomreminder/data/repository/ReminderRepositoryTest.kt
- 测试状态: 提交前已执行 `.\gradlew.bat testDebugUnitTest` 和 `.\gradlew.bat :app:compileDebugKotlin`，均 BUILD SUCCESSFUL；存在 Android Gradle Plugin 对 compileSdk 35 的兼容性警告。
- 当前 git status: clean
- 备注: 本阶段没有接入 AlarmManager、通知权限、通知发送、开机恢复、NotificationLog 或真实历史统计。

## Commit: b182098
- Message: fix: improve reminder editor time selection
- 子项目/阶段: Reminder Editor 表单子项目 / 时间选择器体验优化
- 主要内容: 修复定时 / 随机表单切换时字段串台；使用 key(selectedType) 隔离定时 / 随机表单子树；定时模式只显示固定时间，随机模式只显示开始时间、结束时间、随机次数、最小间隔；新建提醒默认时间匹配当前时间，不再固定 09:00，也不再默认当前时间 + 10 分钟；时间滑轮分钟步进改为 1 分钟；小时和分钟支持循环滑动；编辑已有提醒时保留原时间；标题、内容、重复规则不因切换类型而清空；增加表单和时间选择器单元测试。
- 主要文件:
  - app/src/main/java/com/feng/randomreminder/ui/screens/editor/EditorScreen.kt
  - app/src/test/java/com/feng/randomreminder/ui/screens/editor/ReminderEditorFormTest.kt
- 测试状态: 提交前已执行 `.\gradlew.bat testDebugUnitTest` 和 `.\gradlew.bat :app:compileDebugKotlin`，均 BUILD SUCCESSFUL；存在 Android Gradle Plugin 对 compileSdk 35 的兼容性警告。
- 当前 git status: clean
- 备注: 本阶段没有接入 AlarmManager、通知权限、通知发送、开机恢复和 NotificationLog。debug 包第一次打开时间滑轮可能存在轻微冷启动卡顿，release 包可能会更流畅，后续仍可继续优化。

## Commit: 13355b4
- Message: feat: add reminder daily plan generation
- 子项目/阶段: Data 子项目 + Domain 规则子项目 / ReminderPlan 今日计划生成
- 主要内容: 新增 ReminderPlan 表、DAO、Repository；Room version 从 1 升到 2，并添加 MIGRATION_1_2；新建提醒后生成今日计划；编辑提醒后取消未来 pending 计划并重新生成今日计划；删除 / 暂停提醒后取消未来 pending 计划；随机提醒生成 randomCount 条计划，但 UI 不展示具体随机时间；计划生成具有幂等性，重复生成不会翻倍；增加 ReminderPlan 和 Repository 单元测试。
- 主要文件:
  - app/src/main/java/com/feng/randomreminder/data/local/dao/ReminderDao.kt
  - app/src/main/java/com/feng/randomreminder/data/local/dao/ReminderPlanDao.kt
  - app/src/main/java/com/feng/randomreminder/data/local/database/AppDatabase.kt
  - app/src/main/java/com/feng/randomreminder/data/local/entity/ReminderPlanEntity.kt
  - app/src/main/java/com/feng/randomreminder/data/repository/ReminderPlanRecord.kt
  - app/src/main/java/com/feng/randomreminder/data/repository/ReminderPlanRepository.kt
  - app/src/main/java/com/feng/randomreminder/data/repository/ReminderRepository.kt
  - app/src/main/java/com/feng/randomreminder/ui/navigation/NavigationShell.kt
  - app/src/test/java/com/feng/randomreminder/data/repository/ReminderPlanRepositoryTest.kt
  - app/src/test/java/com/feng/randomreminder/data/repository/ReminderRepositoryTest.kt
- 测试状态: 提交前已执行 `.\gradlew.bat testDebugUnitTest` 和 `.\gradlew.bat :app:compileDebugKotlin`，均 BUILD SUCCESSFUL；存在 Android Gradle Plugin 对 compileSdk 35 的兼容性警告。
- 当前 git status: clean
- 备注: 本阶段没有接入 AlarmManager、通知权限、通知发送、开机恢复、NotificationLog 或真实历史统计。

## Commit: c2591b6
- Message: feat: add reminder pause and resume
- 子项目/阶段: Data 子项目 + Reminder UI 子项目 / 暂停与启用提醒
- 主要内容: ReminderDao 新增 updateEnabled；ReminderRepository 新增 updateEnabled；提醒详情页支持“暂停提醒 / 启用提醒”；提醒列表显示“已暂停”状态；编辑已暂停提醒时保留暂停状态，不会自动恢复启用；删除逻辑不变，软删除和暂停状态不混用；文案统一使用“已暂停”；增加 Repository 测试覆盖。
- 主要文件:
  - app/src/main/java/com/feng/randomreminder/data/local/dao/ReminderDao.kt
  - app/src/main/java/com/feng/randomreminder/data/repository/ReminderRepository.kt
  - app/src/main/java/com/feng/randomreminder/domain/usecase/GetReminderDisplayTextUseCase.kt
  - app/src/main/java/com/feng/randomreminder/ui/navigation/NavigationShell.kt
  - app/src/main/java/com/feng/randomreminder/ui/screens/editor/EditorScreen.kt
  - app/src/main/java/com/feng/randomreminder/ui/screens/home/HomeScreen.kt
  - app/src/test/java/com/feng/randomreminder/data/repository/ReminderRepositoryTest.kt
- 测试状态: 提交前已执行 `.\gradlew.bat testDebugUnitTest` 和 `.\gradlew.bat :app:compileDebugKotlin`，均 BUILD SUCCESSFUL；存在 Android Gradle Plugin 对 compileSdk 35 的兼容性警告。
- 当前 git status: clean
- 备注: 本阶段只保存 enabled 状态，不接入 AlarmManager；后续 Notification 子项目会让暂停状态影响真实通知排程。未接入通知权限、通知发送、开机恢复或真实历史统计图。

## Commit: 23191f1
- Message: chore: clean reminder list states
- 子项目/阶段: UI 项目 / 空状态与分隔线收尾
- 主要内容: 清理历史页虚假预览数据；历史页记录 / 统计页显示真实空状态；历史详情替换为未接入通知历史时的空状态说明。
- 主要文件:
  - app/src/main/java/com/feng/randomreminder/ui/screens/history/HistoryScreen.kt
- 测试状态: 提交前已执行 `.\gradlew.bat testDebugUnitTest` 和 `.\gradlew.bat :app:compileDebugKotlin`，均 BUILD SUCCESSFUL；存在 Android Gradle Plugin 对 compileSdk 35 的兼容性警告。
- 当前 git status: clean
- 备注: 当前作用是移除历史页 mock 预览，保留 UI 空状态；未接入 AlarmManager、系统通知、通知权限、开机恢复或真实历史统计图。

## Commit: d205cf5
- Message: feat: add local reminder persistence
- 子项目/阶段: Data 子项目 / 本地保存与软删除
- 主要内容: 接入 Room 本地数据层；新增 ReminderEntity、Dao、Database、Mapper、Repository 和仓库单元测试；支持新建提醒保存、提醒列表读取真实数据、提醒详情读取真实数据、编辑提醒更新、软删除提醒、删除后列表刷新和重启后数据保留；提醒页与今日页改为使用真实提醒列表并显示空状态 / 分隔线。
- 主要文件:
  - build.gradle.kts
  - app/build.gradle.kts
  - app/src/main/java/com/feng/randomreminder/data/local/dao/ReminderDao.kt
  - app/src/main/java/com/feng/randomreminder/data/local/database/AppDatabase.kt
  - app/src/main/java/com/feng/randomreminder/data/local/entity/ReminderEntity.kt
  - app/src/main/java/com/feng/randomreminder/data/mapper/ReminderMapper.kt
  - app/src/main/java/com/feng/randomreminder/data/repository/ReminderRecord.kt
  - app/src/main/java/com/feng/randomreminder/data/repository/ReminderRepository.kt
  - app/src/main/java/com/feng/randomreminder/ui/navigation/NavigationShell.kt
  - app/src/main/java/com/feng/randomreminder/ui/screens/editor/EditorScreen.kt
  - app/src/main/java/com/feng/randomreminder/ui/screens/home/HomeScreen.kt
  - app/src/test/java/com/feng/randomreminder/data/repository/ReminderRepositoryTest.kt
- 测试状态: 提交前已执行 `.\gradlew.bat testDebugUnitTest` 和 `.\gradlew.bat :app:compileDebugKotlin`，均 BUILD SUCCESSFUL；存在 Android Gradle Plugin 对 compileSdk 35 的兼容性警告。
- 当前 git status: clean
- 备注: 当前作用是保存 Data 本地持久化与软删除稳定状态；未接入 AlarmManager、系统通知、通知权限、开机恢复或真实历史统计图。

## Commit: 10b6361
- Message: docs: update todo for history statistics
- 子项目/阶段: 文档 / TODO
- 主要内容: 记录历史统计视图后续规划，包括按时间横向滑动、按任务显示完成条形图、点击任务显示执行详情。
- 主要文件:
  - TODO.md
- 测试状态: 提交前已执行 `.\gradlew.bat testDebugUnitTest` 和 `.\gradlew.bat :app:compileDebugKotlin`，均 BUILD SUCCESSFUL；存在 Android Gradle Plugin 对 compileSdk 35 的兼容性警告。
- 当前 git status: clean
- 备注: 当前作用是记录后续版本规划，不作为当前保存功能前置任务；未接入真实历史统计图功能。

## Commit: 04bb5ec
- Message: feat: refine history screen prototype
- 子项目/阶段: UI 项目 / History 与 Navigation 原型增强
- 主要内容: 历史页增加记录 / 统计切换；历史记录按日期分组；历史详情根据 historyId 显示对应 mock 数据；替换原固定占位详情；底部导航增加简约图标。
- 主要文件:
  - app/src/main/java/com/feng/randomreminder/ui/navigation/NavigationShell.kt
  - app/src/main/java/com/feng/randomreminder/ui/screens/history/HistoryScreen.kt
- 测试状态: 提交前已执行 `.\gradlew.bat testDebugUnitTest` 和 `.\gradlew.bat :app:compileDebugKotlin`，均 BUILD SUCCESSFUL；存在 Android Gradle Plugin 对 compileSdk 35 的兼容性警告。
- 当前 git status: clean
- 备注: 当前作用是增强 History / Navigation UI 原型；仍然只使用 UI mock 数据，未接入真实数据库或历史统计图真实功能。

## Commit: e83d8ff
- Message: feat: connect editor validation to domain rules
- 子项目/阶段: Reminder Editor 表单 / Domain 校验接入
- 主要内容: 新建提醒和编辑提醒保存前接入 Domain 校验；定时 / 随机规则由表单构建为 Domain 模型；随机提醒非法范围、次数、最小间隔等错误由 Domain 返回；Domain 校验失败时不进入保存流程。
- 主要文件:
  - app/src/main/java/com/feng/randomreminder/ui/screens/editor/EditorScreen.kt
- 测试状态: 提交前已执行 `.\gradlew.bat testDebugUnitTest` 和 `.\gradlew.bat :app:compileDebugKotlin`，均 BUILD SUCCESSFUL；存在 Android Gradle Plugin 对 compileSdk 35 的兼容性警告。
- 当前 git status: clean
- 备注: 当前作用是把表单校验统一到 Domain 规则；仍然不接入 Room，不做真实保存。

## Commit: 77a811c
- Message: fix: refine random reminder time range rules
- 子项目/阶段: Domain 规则 / 随机提醒时间范围边界修正
- 主要内容: 随机提醒结束时间不再作为可触发时间；随机生成结果满足 start <= time < end；RangeTooShort 携带最大可生成次数；更新对应单元测试。
- 主要文件:
  - app/src/main/java/com/feng/randomreminder/domain/rule/RandomReminderValidator.kt
  - app/src/main/java/com/feng/randomreminder/domain/rule/RandomScheduleGenerator.kt
  - app/src/test/java/com/feng/randomreminder/domain/rule/RandomScheduleGeneratorTest.kt
- 测试状态: 提交前已执行 `.\gradlew.bat testDebugUnitTest` 和 `.\gradlew.bat :app:compileDebugKotlin`，均 BUILD SUCCESSFUL；存在 Android Gradle Plugin 对 compileSdk 35 的兼容性警告。
- 当前 git status: clean
- 备注: 当前作用是修正随机提醒生成和校验的边界语义；未接入 Data、Room、AlarmManager、通知权限或保存功能。

## Commit: 34daba8
- Message: feat: refine today overview visuals
- 子项目/阶段: UI 项目 / 今日页视觉优化
- 主要内容: 优化今日页摘要文案与“已完成 1 / 共 5”展示；将待处理、已完成、已错过等状态颜色调整为更柔和的徽标色；新增分段式随机提醒进度条，并在今日页随机任务卡片中展示“已提醒 x/y”；调整今日页分组、卡片间距和视觉层级。
- 主要文件:
  - app/src/main/java/com/feng/randomreminder/ui/screens/home/HomeScreen.kt
  - app/src/main/java/com/feng/randomreminder/ui/components/SegmentedProgressBar.kt
  - app/src/main/java/com/feng/randomreminder/ui/components/StatusBadge.kt
  - app/src/main/java/com/feng/randomreminder/ui/theme/AppColors.kt
- 测试状态: 已执行 `.\gradlew.bat :app:compileDebugKotlin`，BUILD SUCCESSFUL；存在 Android Gradle Plugin 对 compileSdk 35 的兼容性警告。
- 当前 git status:
  - M TODO.md
  - M app/src/main/java/com/feng/randomreminder/domain/rule/RandomReminderValidator.kt
  - M app/src/main/java/com/feng/randomreminder/domain/rule/RandomScheduleGenerator.kt
  - M app/src/main/java/com/feng/randomreminder/ui/navigation/NavigationShell.kt
  - M app/src/main/java/com/feng/randomreminder/ui/screens/editor/EditorScreen.kt
  - M app/src/main/java/com/feng/randomreminder/ui/screens/history/HistoryScreen.kt
  - M app/src/test/java/com/feng/randomreminder/domain/rule/RandomScheduleGeneratorTest.kt
  - ?? DEVELOPMENT_LOG.md
- 备注: 当前作用是保存已测试满意的今日页视觉稳定状态；未包含 Room、AlarmManager、通知权限、Domain 规则或 Reminder Editor 表单改动。

## Commit: 644f34e
- Message: feat: add reminder domain rules
- 子项目/阶段: Domain 规则 / 提醒规则核心逻辑
- 主要内容: 新增提醒规则相关领域模型、随机提醒校验器、随机时间生成器，以及提醒展示文案用例；补充随机时间生成器测试文件。
- 主要文件:
  - app/src/main/java/com/feng/randomreminder/domain/model/RandomReminderRule.kt
  - app/src/main/java/com/feng/randomreminder/domain/model/ReminderRule.kt
  - app/src/main/java/com/feng/randomreminder/domain/model/ReminderType.kt
  - app/src/main/java/com/feng/randomreminder/domain/model/RepeatRule.kt
  - app/src/main/java/com/feng/randomreminder/domain/model/ScheduledTriggerTime.kt
  - app/src/main/java/com/feng/randomreminder/domain/model/TimeOfDay.kt
  - app/src/main/java/com/feng/randomreminder/domain/rule/RandomReminderValidator.kt
  - app/src/main/java/com/feng/randomreminder/domain/rule/RandomScheduleGenerator.kt
  - app/src/main/java/com/feng/randomreminder/domain/usecase/GetReminderDisplayTextUseCase.kt
  - app/src/test/java/com/feng/randomreminder/domain/rule/RandomScheduleGeneratorTest.kt
- 测试状态: 新增测试文件；执行结果未记录。
- 备注: 当前作用是建立提醒规则的领域层基础，为后续 UI、数据持久化、通知调度接入提供可复用的规则与时间生成能力。

## Commit: 531306e
- Message: feat: refine reminder editor flow
- 子项目/阶段: UI 原型 / 提醒编辑流程优化
- 主要内容: 调整提醒编辑页流程与交互结构，扩展编辑页面内容；同步更新导航与首页入口相关代码。
- 主要文件:
  - app/src/main/java/com/feng/randomreminder/ui/navigation/NavigationShell.kt
  - app/src/main/java/com/feng/randomreminder/ui/screens/editor/EditorScreen.kt
  - app/src/main/java/com/feng/randomreminder/ui/screens/home/HomeScreen.kt
- 测试状态: 未记录。
- 备注: 当前作用是完善提醒创建/编辑的界面流程，使后续领域规则和数据保存能力有明确的 UI 承载位置。

## Commit: afcfb3e
- Message: feat: complete initial ui prototype
- 子项目/阶段: 项目初始化 / 初始 UI 原型
- 主要内容: 初始化 Android/Gradle 项目结构，补充产品、技术、数据模型、UI 设计、验收与开发计划文档；建立主要包结构占位文件；实现初始 Compose UI、主题、组件、导航和多个原型页面。
- 主要文件:
  - README.md
  - PRODUCT_REQUIREMENTS.md
  - FEATURE_LIST.md
  - UI_DESIGN.md
  - TECH_PLAN.md
  - DATA_MODEL.md
  - DEVELOPMENT_PLAN.md
  - ACCEPTANCE.md
  - TODO.md
  - app/build.gradle.kts
  - settings.gradle.kts
  - app/src/main/AndroidManifest.xml
  - app/src/main/java/com/feng/randomreminder/ui/navigation/NavigationShell.kt
  - app/src/main/java/com/feng/randomreminder/ui/screens/home/HomeScreen.kt
  - app/src/main/java/com/feng/randomreminder/ui/screens/editor/EditorScreen.kt
  - app/src/main/java/com/feng/randomreminder/ui/screens/history/HistoryScreen.kt
  - app/src/main/java/com/feng/randomreminder/ui/screens/settings/SettingsScreen.kt
  - app/src/main/java/com/feng/randomreminder/ui/screens/appearance/AppearanceScreen.kt
  - app/src/main/java/com/feng/randomreminder/ui/components/AppButton.kt
  - app/src/main/java/com/feng/randomreminder/ui/components/AppCard.kt
  - app/src/main/java/com/feng/randomreminder/ui/components/StatusBadge.kt
- 测试状态: 未记录。
- 备注: 当前作用是作为项目第一阶段基线，定义文档框架、工程骨架和可浏览的初始 UI 原型。
