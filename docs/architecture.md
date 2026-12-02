# 调度与生命周期

[返回 README](../README.md) · [迁移指南](migration.md)

![定时任务从注册到执行的过程](images/scheduling.svg)

`TimeTaskManage` 为每个任务创建 `JobKey`、`JobDetail` 和 `Trigger`。倒计时与固定间隔使用 `SimpleTrigger`，Cron 使用 `CronTrigger`；Quartz 决定下次触发时间并将执行交给线程池。

回调保存在 `JobDataMap`，`RunnableRun` 在任务触发时执行它。计划触发和 `triggerNow` 通过同一份任务动作执行；立即触发不会取消未来的计划。暂停、恢复、删除和重调度均由管理器交给 Quartz，不另建计时循环。

默认使用 `RAMJobStore`，任务定义与 Kotlin Lambda 只在当前进程内有效。退出时调用管理器的关闭方法；重新启动后由应用重新注册任务。需要跨进程恢复时，应直接设计可重建的 Quartz Job 与持久化参数。

`CronExpressions` 保存常用表达式，`CronBuilder` 构建表达式，顶层验证函数仍位于 `CronExtensions.kt`。`CronBuilder.DayOfWeek` 保留为公开嵌套枚举，Java 调用方继续使用原有类名与 `CronExtensionsKt` 门面。
