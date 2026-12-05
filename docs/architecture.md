# 调度与生命周期

[返回 README](../README.md) · [迁移指南](migration.md)

![定时任务从注册到执行的过程](images/scheduling.svg)

`TimeTaskManage` 为每个任务创建 `JobKey`、`JobDetail` 和 `Trigger`。倒计时与固定间隔使用 `SimpleTrigger`，Cron 使用 `CronTrigger`；Quartz 决定下次触发时间并将执行交给线程池。

同一回调同时保存在 JobDetail 和 Trigger 的 `JobDataMap` 中，`RunnableRun` 从 `mergedJobDataMap` 读取并执行它。计划触发和 `triggerNow` 使用同一任务动作；立即触发不会取消未来的计划。暂停、恢复、删除和重调度均由管理器交给 Quartz，不另建计时循环。

默认使用 `RAMJobStore`，任务定义与 Kotlin Lambda 只在当前进程内有效。退出时调用 `shutdown()`，默认只等待正在执行的回调；`shutdownNow()` 不等待，默认也不主动中断回调。两者均停止未来调度。重新启动后由应用重新注册任务。需要跨进程恢复时，应直接设计可重建的 Quartz Job 与持久化参数。

`CronExpressions` 保存常用表达式，`CronBuilder` 构建表达式，顶层验证函数仍位于 `CronExtensions.kt`。`CronBuilder.DayOfWeek` 保留为公开嵌套枚举，Java 调用方继续使用原有类名与 `CronExtensionsKt` 门面。

## 源码导航

| 从哪里读 | 负责什么 |
| --- | --- |
| [`TaskBuilder.kt`](../src/main/kotlin/kim/der/timetask/dsl/TaskBuilder.kt)、[`TimeTaskManageExtensions.kt`](../src/main/kotlin/kim/der/timetask/extensions/TimeTaskManageExtensions.kt) | DSL 和便捷函数，将请求交给管理器 |
| [`TimeTaskManage.kt`](../src/main/kotlin/kim/der/timetask/task/TimeTaskManage.kt) | 统一注册、任务状态和调度器生命周期 |
| [`RunnableRun.kt`](../src/main/kotlin/kim/der/timetask/run/RunnableRun.kt) | Quartz 工作线程上的动作执行 |
| [`PublishedApiContractTest.kt`](../src/test/kotlin/kim/der/timetask/contract/PublishedApiContractTest.kt) | 隔离发布与外部消费者编译，复现命令见 [README](../README.md#添加依赖) |
