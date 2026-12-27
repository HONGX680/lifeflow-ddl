# LifeFlow DDL

LifeFlow DDL 是一个面向课程小组的 Java 截止日期与协作任务管理系统。

当前仓库已完成项目基础工程、成员 1 的数据层、成员 2 的 Swing 桌面界面、成员 3 的解析与消息导入，以及成员 4 的提醒、统计与导出模块；成员 2 第二轮补充了通知导入、负责人进度和 CSV 覆盖确认。

## 技术栈

- Java 17
- Maven Wrapper
- SQLite JDBC
- JUnit 5
- JDBC 事务
- PBKDF2-SHA256 密码哈希

## 当前已完成

- Maven 项目结构和依赖。
- 五张核心数据库表：
  - `users`
  - `courses`
  - `tasks`
  - `incoming_messages`
  - `reminders`
- `AbstractEntity` 和用户、课程、任务、消息、提醒模型。
- Repository 接口及五个 JDBC 实现。
- SQLite 数据库初始化和事务回滚。
- 用户名登录与 PBKDF2-SHA256 密码哈希。
- 课程创建、查询和状态维护。
- 任务新增、修改、查询、完成、恢复和删除。
- 相同未完成任务的重复校验。
- 通知内容哈希查询。
- 提醒到期查询和发送状态更新。
- 演示用户、课程、任务和提醒初始化。
- 成员 2 的 Swing 桌面界面：
  - 登录与退出登录。
  - 任务列表、状态/课程/负责人筛选和关键词搜索。
  - 新建、编辑、完成、恢复和删除任务。
  - 截止时间解析与校验，支持“明天 17:00”快捷填充。
  - 课程新增、启用和停用。
  - 全部任务、待完成、已完成、已逾期统计卡片。
  - 双击编辑、Enter 编辑、Delete 删除、Ctrl+N 新建、F5 刷新等快捷键。
  - 界面逻辑单元测试。
- 中文日期/时刻解析：支持 ISO 日期、中文年月日、今天/明天/后天、周/星期/礼拜、HH:mm、X 点半、上午/下午/晚上等表达。
- 通知拆分与任务草稿：支持多条任务、共享截止时间、列表和分段，并给歧义内容附上核对提示。
- 通知内容 SHA-256 去重与消息导入：在一个事务中写入来源消息和任务，跳过重复任务，支持课程、负责人和优先级默认值。
- 成员 4 的提醒、统计与导出：
  - 提醒创建、查询、取消和到期认领；已完成任务的到期提醒自动取消。
  - 主界面“提醒”入口，以及 30 秒轮询并在到期时弹出通知。
  - 统计概览：全部/待完成/已完成/已逾期/今日到期/7天内到期/完成率/未设置截止，并可按状态、优先级、课程和负责人查看明细。
  - 主界面“统计”和“导出”入口；任务列表和统计快照可导出为带 BOM 的 UTF-8 CSV。
- 成员 2 第二轮界面完善：
  - 任务界面新增“导入通知”入口，支持粘贴通知、解析任务草稿、编辑标题与截止时间、标记已核对和批量导入。
  - 导入结果展示成功数量、已创建任务、被跳过的任务和错误信息；重复通知和带提示的草稿有明确说明。
  - 统计窗口新增“负责人进度”页签，显示每位负责人的总任务、待完成、已完成、逾期和完成率。
  - 任务 CSV 与统计 CSV 在最终文件已存在时一定会先询问是否覆盖。
- 数据层、界面逻辑、解析器、消息导入、提醒、统计和导出的自动化测试。

## 开发环境

需要 JDK 17 或更高版本。项目不需要预先安装 Maven，可直接使用 Maven Wrapper。

Windows：

```bat
mvnw.cmd test
```

Linux 或 macOS：

```bash
./mvnw test
```

预期结果：

```text
Tests run: 111, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

启动 Swing 桌面界面：

```bat
mvnw.cmd compile exec:java
```

Linux 或 macOS：

```bash
./mvnw compile exec:java
```

程序启动后会自动初始化演示数据。使用 `demo-admin / Admin123` 或
`demo-member / Member123` 登录。界面固定使用 100% Swing 缩放，避免 Windows
高 DPI 环境下窗口内容被二次放大。

## 数据库

默认数据库位置：

```text
%USERPROFILE%\.lifeflow\ddl-management.db
```

数据库结构位于：

```text
db/schema.sql
```

程序调用 `Database.initialize()` 时自动创建目录、数据库和表。

## 数据层入口

其他成员应通过 `com.lifeflow.DataLayer` 获取数据库和服务：

```java
DataLayer layer = DataLayer.openDefault();
layer.createDemoDataIfEmpty();

ServiceResult<User> login =
        layer.authService().login("demo-admin", "Admin123");

List<Task> tasks = layer.taskService().listTasks();
```

界面和业务模块不应直接编写 SQL。所有持久化操作通过 Repository 和 Service 完成。

## 成员 3 模块：解析与消息导入

`DataLayer` 已经装配了成员 3 的模块：

```java
MessageParser parser = layer.messageParser();
List<TaskDraft> drafts = parser.parseMessage(noticeText);
```

`MessageParser` 也提供 `parseDeadline(expression)`，可以只解析一个截止时间表达（例如“明天下午5点”“2026-12-30 17:00”），返回草稿的日期和时刻字段。

`TaskDraft` 保存解析出的标题、截止日期和可选时刻。只输入日期时，`getDueAt()` 默认使用当天 23:59。若一条通知存在多个可能的截止时间等歧义，草稿会带有 `getWarning()`，并设置 `needsReview() == true`。

消息导入服务：

```java
NotificationImportService importService = layer.notificationImportService();
ImportOptions options = ImportOptions.defaults()
        .withCourseId(courseId)
        .withAssigneeId(userId)
        .withPriority(TaskPriority.HIGH);

ServiceResult<ImportResult> imported =
        importService.importMessage(noticeText, options);
```

需要先预览并人工修正时：

```java
List<TaskDraft> drafts = importService.preview(noticeText);
// 修改需要核对的草稿：设置标题、截止日期/时刻，并清除 warning
ServiceResult<ImportResult> imported =
        importService.importDrafts(noticeText, drafts, options);
```

导入规则：

- 通知内容先统一换行、去掉首尾空白，再计算 SHA-256；已经导入过的内容会被拒绝。
- 带核对提示的草稿不会被自动导入，需要先预览修改；`importDrafts` 也会拒绝仍带提示的草稿。
- 批次内已存在的未完成任务会被跳过，并在 `ImportResult.getWarnings()` 中说明；至少成功写入一条新任务时才会保存来源消息。
- 导入任务的 `source_type` 取自 `ImportOptions` 的 `MessageSource`，默认是 `text_import`。
- 课程、负责人可以留空；留空时不关联，指定时会在事务中校验存在性。

## 成员 4 模块：提醒、统计与导出

`DataLayer` 已经装配了提醒、统计和导出服务：

```java
ReminderService reminders = layer.reminderService();
ServiceResult<Reminder> created = reminders.createReminder(
        taskId, LocalDateTime.of(2026, 12, 30, 16, 0));
List<Reminder> remindersForTask = reminders.listReminders(taskId);
reminders.cancelReminder(created.getValue().getId());
List<DueReminder> due = reminders.claimDue(LocalDateTime.now());

TaskStatistics statistics = layer.statisticsService().snapshot();
layer.exportService().exportTasks(
        Path.of("lifeflow-tasks.csv"), layer.taskService().listTasks());
layer.exportService().exportStatistics(
        Path.of("lifeflow-statistics.csv"), statistics);
```

主界面上的三个入口：

- 选中任务后点击“提醒”，可以查看、新增或取消该任务的提醒。主窗口打开 3 秒后以及之后每 30 秒检查一次到期提醒；只对未完成任务的到期提醒弹窗，已完成任务的到期提醒会被自动取消。
- 点击“统计”打开统计概览，展示全部、待完成、已完成、已逾期、今日到期、7 天内到期、完成率和未设置截止时间，并列出按状态、优先级、课程、负责人的明细。
- 点击“导出”把主界面当前筛选结果导出为任务 CSV；“统计”窗口中的“导出统计 CSV”导出当前统计快照。

提醒与导出约束：

- 提醒只能设置在待完成任务上，同一任务同一时间不能重复设置。
- 导出任务 CSV 包含任务 ID、标题、描述、课程、负责人、截止时间、优先级、状态、来源、创建时间和完成时间。
- CSV 使用 UTF-8 编码并带 BOM，字段内的逗号、引号和换行会按 CSV 规则转义。
- 导出仅写入用户选择的文件，不会修改数据库。

## 成员 2 模块：通知导入与负责人进度

主界面工具栏的“导入通知”（Ctrl+I）打开导入窗口：

1. 粘贴或输入通知原文，可一次解析多条任务。
2. 点击“解析预览”生成任务草稿；带提示的草稿会在“核对提示”列标为“待核对”。
3. 双击单元格修改标题、截止日期和时刻，选中后点击“标记已核对”清除提示。
4. 选择默认课程、负责人和优先级，点击“确认导入”。

导入完成后，结果区域会显示成功数量、已创建任务、被跳过的任务及原因；同一通知内容不能重复导入。导入成功后主界面会自动刷新任务列表、统计卡片和筛选结果。

统计窗口的“负责人进度”页签展示每位负责人的总任务、待完成、已完成、逾期和完成率；导出任务 CSV 或统计 CSV 时，只要最终文件已经存在，就会先询问是否覆盖。

## 演示数据

管理员：

```text
用户名：demo-admin
密码：Admin123
```

普通成员：

```text
用户名：demo-member
密码：Member123
```

演示数据包括两门课程、两项任务和一条提醒。

## 目录结构

```text
db/
  schema.sql
docs/screenshots/  界面预览截图
src/main/java/com/lifeflow/
  common/       业务异常和泛型结果
  model/        实体与枚举
  database/     SQLite 连接、初始化和事务
  dao/          Repository 接口与 JDBC 实现
  export/       任务与统计 CSV 导出
  parser/       任务草稿模型与中文日期/通知解析
  notification/ 消息哈希与通知导入服务
  reminder/     提醒服务与到期认领
  statistics/   任务统计快照
  service/      登录、课程和任务业务服务
  ui/           Swing 界面、登录、任务表单、课程管理、通知导入、提醒与统计
  DataLayer.java 模块装配入口
src/test/java/com/lifeflow/
  MemberOneIntegrationTest.java
  MemberFourIntegrationTest.java
  ui/DraftEntryTest.java
  ui/UiSupportTest.java
  MemberThreeIntegrationTest.java
  notification/MessageHashTest.java
  parser/MessageParserTest.java
  parser/TaskDraftTest.java
```

## 界面预览

| 登录 | 主界面 |
| --- | --- |
| ![登录](docs/screenshots/login.png) | ![主界面](docs/screenshots/main.png) |
| **新建任务** | **课程管理** |
| ![新建任务](docs/screenshots/task-dialog.png) | ![课程管理](docs/screenshots/course-dialog.png) |
| **导入通知** | **导入结果** |
| ![导入通知](docs/screenshots/import-notification.png) | ![导入结果](docs/screenshots/import-result.png) |
| **统计概览（负责人进度）** | **任务提醒** |
| ![统计概览](docs/screenshots/statistics.png) | ![任务提醒](docs/screenshots/reminder.png) |

重复通知会在解析时直接提示，不会重复导入：

![重复通知提示](docs/screenshots/import-duplicate.png)

## 模块边界

成员 1 负责数据库、模型、DAO、登录和任务持久化。

其他成员：

- 成员 2 已完成基于 Service 接口的 Swing 页面，并在第二轮补充通知导入、负责人进度和 CSV 覆盖确认。
- 成员 3 已完成 `parser/` 和 `notification/` 的解析与消息导入。
- 成员 4 已完成 `reminder/`、`statistics/`、`export/` 的提醒、统计和导出。

修改数据库字段时，应先更新 `db/schema.sql`、模型、Repository 和测试。

## Git 建议

```text
main                         稳定可运行版本
feature/ui                   Swing 界面
feature/deadline-parser      日期与通知解析
feature/reminder-statistics  提醒、统计和导出
```

每个功能分支合并前至少运行：

```bat
mvnw.cmd test
```
