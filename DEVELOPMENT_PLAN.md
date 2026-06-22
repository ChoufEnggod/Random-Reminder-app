# DEVELOPMENT_PLAN.md

# RandomReminder 开发计划

## 1. 开发目标

先完成一个可以自己和朋友使用的 v1.0 本地单机版本。重点是稳定、可测试、逻辑清楚。

## 2. 阶段划分

## 阶段 0：项目初始化

### 任务

- 使用 Android Studio 创建 Kotlin + Jetpack Compose 项目。
- 设置包名，例如 `com.example.randomreminder`，后续可修改。
- 配置 Gradle。
- 添加依赖：Room、DataStore、WorkManager、Navigation Compose。
- 建立基础目录结构。
- 初始化 Git 仓库。

### 验收

- 项目可以编译。
- App 可以在模拟器和真机启动。
- Git 有初始提交。

## 阶段 1：基础 UI 框架

### 任务

- 实现 MainActivity。
- 实现底部导航：首页、历史、设置。
- 实现基础主题系统。
- 实现浅色/深色/跟随系统。
- 实现预设颜色结构。

### 验收

- 三个页面可以正常切换。
- 系统深色模式切换后 App 跟随变化。
- 设置页可以切换主题模式。

## 阶段 2：数据层

### 任务

- 创建 Room 数据库。
- 创建 ReminderRuleEntity。
- 创建 ReminderPlanEntity。
- 创建 NotificationLogEntity。
- 创建 DAO。
- 创建 Repository。
- 创建 DataStore 设置存储。

### 验收

- 可以新增提醒规则。
- 可以读取提醒规则列表。
- App 重启后数据仍存在。

## 阶段 3：首页和新建提醒

### 任务

- 首页显示提醒规则列表。
- 实现新建提醒页面。
- 支持定时提醒表单。
- 支持随机提醒表单。
- 支持启用/停用。
- 支持删除提醒。

### 验收

- 可以创建定时提醒。
- 可以创建随机提醒。
- 可以编辑提醒。
- 可以停用和删除提醒。
- 随机提醒卡片只显示时间范围和次数，不显示具体触发时间。

## 阶段 4：随机计划生成

### 任务

- 实现随机计划生成 UseCase。
- 实现最小间隔校验。
- 实现保存时错误提示。
- 创建或编辑随机提醒后生成今日计划。
- App 启动时检查今日随机计划是否缺失。

### 验收

- 合理设置可以生成计划。
- 不合理设置会提示用户修改。
- 数据库中有具体触发时间。
- UI 不显示具体随机时间。

## 阶段 5：通知调度

### 任务

- 创建通知渠道。
- 实现 NotificationHelper。
- 实现 ReminderReceiver。
- 实现 AlarmManager 调度。
- 创建、编辑、停用、删除规则时同步更新 AlarmManager。
- 处理通知点击打开详情。
- v1.0 只实现标准 Android 通知，不实现灵动岛 / 原子岛 / Live Updates 适配。

### 验收

- 真机上可以收到定时通知。
- 真机上可以收到随机通知。
- 点击通知能打开对应详情页。
- 停用或删除后不会继续提醒。

## 阶段 6：权限和恢复

### 任务

- 请求 Android 13+ 通知权限。
- 检查精确提醒权限。
- 设置页展示权限状态。
- 引导用户到系统设置开启精确提醒权限。
- 监听开机广播并恢复计划。
- 添加 WorkManager 每日维护任务。

### 验收

- 通知权限关闭时 App 有提示。
- 精确提醒权限关闭时 App 有提示。
- 手机重启后未来提醒可以恢复。
- App 启动时能补齐缺失计划。

## 阶段 7：通知历史

### 任务

- 通知触发时写入 NotificationLog。
- 实现历史列表。
- 历史列表采用会话卡片样式。
- 右侧显示状态小方框。
- 实现历史详情页。

### 验收

- 通知触发后历史页出现记录。
- 已执行记录显示绿色小方框和小勾。
- 未执行记录显示红色小方框和叉。
- 点击历史项进入详情。
- 随机提醒详情不显示具体随机时间。

## 阶段 8：外观设置

### 任务

- 设置页增加外观入口。
- 实现预设颜色样式。
- 支持主题模式选择。
- 添加自定义颜色入口。

### 验收

- 用户可以切换浅色、深色、跟随系统。
- 用户可以切换预设颜色。
- 自定义颜色入口存在，v1.0 可显示开发中或只支持主色。

## 阶段 9：测试和整理

### 任务

- 真机测试通知。
- 模拟器测试 UI。
- 测试锁屏、后台、重启。
- 整理 README。
- 整理 GitHub 上传文件。
- 生成 debug APK 给朋友测试。

### 验收

- v1.0 功能全部通过 ACCEPTANCE.md。
- 项目可以从干净环境编译。
- Git 状态干净。
- 能生成 APK。

## 3. v1.1 计划

- 通知增加「完成」按钮。
- 通知增加「10 分钟后提醒」按钮。
- 历史状态增加已完成、稍后提醒。
- 自定义主色。

## 4. v2.0 计划

- 完整自定义颜色编辑器。
- 自定义稍后提醒时间。
- 进行中通知，例如专注倒计时、稍后提醒倒计时。
- 历史筛选。
- 简单统计。
- 数据导出。

## 5. v2.x 品牌通知体验预留

- 预留 `NotificationExperienceLayer`。
- 研究 vivo/iQOO Origin Island 等品牌通知体验。
- 不依赖厂商展示作为核心功能。
- 所有灵动岛 / 原子岛 / Live Updates 相关增强都必须有普通通知兜底。

## 6. 推荐 Git 分支

```text
master / main        稳定分支
feature/ui           UI 开发
feature/data         数据层开发
feature/scheduler    通知和调度开发
feature/history      历史记录开发
feature/theme        主题开发
```

## 7. 推荐提交节奏

每完成一个小功能就提交一次，例如：

```text
init android compose project
add room entities and dao
add reminder editor screen
add random plan generator
add alarm scheduler
add notification history screen
add theme settings
```
