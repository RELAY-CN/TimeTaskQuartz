/*
 * Copyright 2020-2025 Dr (dr@der.kim) and contributors.
 */

package kim.der.timetask.task

import kim.der.timetask.run.RunnableRun
import org.quartz.*
import org.quartz.CronScheduleBuilder.cronSchedule
import org.quartz.impl.StdSchedulerFactory
import java.util.Date
import java.util.Properties
import java.util.TimeZone

/**
 * 定时任务管理器，基于 Quartz Scheduler 封装。
 *
 * 提供简洁的 API 来管理定时任务，支持以下调度方式：
 * - 倒计时任务（一次性执行）
 * - 固定间隔任务（周期性执行）
 * - Cron 表达式任务（基于 Cron 表达式调度）
 *
 * ## 使用示例
 *
 * ```kotlin
 * val manager = TimeTaskManage()
 *
 * // 添加倒计时任务
 * manager.addCountdown("task1", "group1", "描述", System.currentTimeMillis() + 5000) {
 *     println("执行了！")
 * }
 *
 * // 添加定时任务
 * manager.addTimedTask("task2", "group1", "描述", System.currentTimeMillis(), 10000) {
 *     println("每10秒执行")
 * }
 *
 * // 关闭时
 * manager.shutdownNow()
 * ```
 *
 * @property scheduler 内部使用的 Quartz [Scheduler] 实例
 * @author Dr (dr@der.kim)
 * @date 2025-11-21
 * @since 1.0.0
 */
@Suppress("UNUSED")
class TimeTaskManage {
    /**
     * 内部 Quartz 调度器实例。
     *
     * 注意：直接操作此调度器可能导致状态不一致，建议使用本类提供的方法。
     */
    internal val scheduler: Scheduler

    /** 与 [RunnableRun] 约定的回调键，以及内置调度器的线程池配置范围。 */
    private companion object {
        /** JobDataMap 中存储执行函数的键名 */
        private const val RUN_DATA_KEY = "run"

        /** 默认线程池大小 */
        private const val DEFAULT_THREAD_POOL_SIZE = 5

        /** 最小线程池大小 */
        private const val MIN_THREAD_POOL_SIZE = 1

        /** 最大线程池大小 */
        private const val MAX_THREAD_POOL_SIZE = 100
    }

    /**
     * 使用默认配置创建任务管理器。
     *
     * 默认配置：
     * - 线程池大小：5
     * - 使用 RAMJobStore（内存存储）
     * - 禁用更新检查
     *
     * @author Dr (dr@der.kim)
     * @date 2025-11-21
     */
    constructor() : this(DEFAULT_THREAD_POOL_SIZE)

    /**
     * 使用指定线程池大小创建并立即启动任务管理器。
     *
     * 调用方持有关闭责任，应在业务结束时调用 shutdown 或 shutdownNow 释放 Quartz 线程。
     *
     * @param threadPoolSize 线程池大小，范围 [1, 100]，默认为 5
     * @throws IllegalArgumentException 如果线程池大小超出范围
     * @throws SchedulerException Quartz 初始化或启动失败
     * @author Dr (dr@der.kim)
     * @date 2025-11-21
     */
    constructor(threadPoolSize: Int) {
        require(threadPoolSize in MIN_THREAD_POOL_SIZE..MAX_THREAD_POOL_SIZE) {
            "Thread pool size must be between $MIN_THREAD_POOL_SIZE and $MAX_THREAD_POOL_SIZE, got: $threadPoolSize"
        }

        val props = Properties().apply {
            setProperty("org.quartz.scheduler.instanceName", "TimeTaskQuartz-${System.nanoTime()}")
            setProperty("org.quartz.scheduler.skipUpdateCheck", "true")
            setProperty("org.quartz.threadPool.threadCount", threadPoolSize.toString())
            setProperty("org.quartz.threadPool.threadPriority", Thread.NORM_PRIORITY.toString())
            setProperty("org.quartz.jobStore.class", "org.quartz.simpl.RAMJobStore")
            setProperty("org.quartz.jobStore.misfireThreshold", "60000")
        }

        scheduler = StdSchedulerFactory(props).scheduler
        scheduler.start()
    }

    /**
     * 使用自定义 Quartz 配置创建并立即启动任务管理器。
     *
     * 调用方负责关闭；动作是进程内函数对象，自定义 JobStore 需自行满足其存储约束。
     *
     * @param properties Quartz 配置属性
     * @throws SchedulerException Quartz 初始化或启动失败
     * @see <a href="http://www.quartz-scheduler.org/documentation/quartz-2.3.0/configuration/">Quartz Configuration</a>
     * @author Dr (dr@der.kim)
     * @date 2025-11-21
     */
    constructor(properties: Properties) {
        scheduler = StdSchedulerFactory(properties).scheduler
        scheduler.start()
    }

    /**
     * 检查调度器是否已启动且尚未关闭。
     *
     * 待机不会清除已启动标记，因此本属性为 true 不代表正在触发任务；另见 isStandby。
     *
     * @return 如果调度器已启动且未关闭，返回 `true`
     * @author Dr (dr@der.kim)
     * @date 2025-11-21
     */
    val isRunning: Boolean
        get() = scheduler.isStarted && !scheduler.isShutdown

    /**
     * 检查调度器是否处于待机模式。
     *
     * @return 如果调度器处于待机模式，返回 `true`
     * @author Dr (dr@der.kim)
     * @date 2025-11-21
     */
    val isStandby: Boolean
        get() = scheduler.isInStandbyMode

    /**
     * 获取当前任务总数。
     *
     * 查询过程中若 Quartz 抛出异常，当前实现会返回 `0`，避免把状态探测失败扩散给调用方。
     *
     * @return 所有组中的任务总数；查询失败时返回 `0`
     * @author Dr (dr@der.kim)
     * @date 2025-11-21
     */
    val jobCount: Int
        get() = try {
            scheduler.jobGroupNames.sumOf { groupName ->
                scheduler.getJobKeys(
                    org.quartz.impl.matchers.GroupMatcher.jobGroupEquals(groupName)
                ).size
            }
        } catch (_: Exception) {
            0
        }

    /**
     * 立即关闭任务调度器。
     *
     * 此方法不会等待当前正在执行的任务完成后再返回。
     * 关闭后，此管理器实例不可再使用。
     *
     * @throws SchedulerException Quartz 查询或关闭失败
     * @see shutdown
     * @author Dr (dr@der.kim)
     * @date 2025-11-21
     */
    fun shutdownNow() {
        if (!scheduler.isShutdown) {
            scheduler.shutdown(false)
        }
    }

    /**
     * 关闭任务调度器。
     *
     * @param waitForJobsToComplete 是否等待正在执行的任务完成
     *        - `true`：等待所有任务完成后关闭
     *        - `false`：不等待当前任务完成，但不会主动中断正在执行的任务
     * @throws SchedulerException Quartz 查询或关闭失败
     * @author Dr (dr@der.kim)
     * @date 2025-11-21
     */
    fun shutdown(waitForJobsToComplete: Boolean = true) {
        if (!scheduler.isShutdown) {
            scheduler.shutdown(waitForJobsToComplete)
        }
    }

    /**
     * 将调度器置于待机模式。
     *
     * 待机模式下，调度器不会触发任何任务，但任务定义仍然保留。
     * 可以通过 [resume] 恢复调度。
     *
     * @throws SchedulerException Quartz 无法进入待机
     * @author Dr (dr@der.kim)
     * @date 2025-11-21
     */
    fun standby() {
        scheduler.standby()
    }

    /**
     * 从待机模式恢复调度器。
     *
     * @throws SchedulerException Quartz 查询或恢复失败
     * @see standby
     * @author Dr (dr@der.kim)
     * @date 2025-11-21
     */
    fun resume() {
        if (scheduler.isInStandbyMode) {
            scheduler.start()
        }
    }

    /**
     * 创建一个倒计时任务（一次性任务）。
     *
     * 任务在指定时间执行一次后自动删除。
     * 底层 Quartz Job 使用 non-durable 生命周期；原定 trigger 完成后由 Quartz 自然清理任务定义。
     * 在正式执行前调用 [triggerNow] 只会额外执行一次，不会消费原定 trigger。
     *
     * @param name 任务名称，在同一组内必须唯一
     * @param group 任务组名
     * @param description 任务描述
     * @param startTime 任务执行时间（Unix 时间戳，毫秒）
     * @param runnable 要执行的操作
     * @throws SchedulerException 如果任务添加失败
     *
     * ## 示例
     * ```kotlin
     * // 5秒后执行
     * manager.addCountdown("reminder", "alerts", "提醒任务",
     *     System.currentTimeMillis() + 5000) {
     *     println("时间到！")
     * }
     * ```
     * @author Dr (dr@der.kim)
     * @date 2025-11-21
     */
    fun addCountdown(
        name: String,
        group: String,
        description: String,
        startTime: Long,
        runnable: Runnable,
    ) {
        val key = JobKey(name, group)
        val trigger =
            buildTrigger(
                key = key,
                description = description,
                action = { runnable.run() },
            ) { startAt(Date(startTime)) }

        // non-durable Job 会在最后一个 trigger 完成后由 Quartz 清理；手动触发不会删除原定 trigger。
        scheduleJob(key, trigger, storeDurably = false)
    }

    /**
     * 创建一个固定间隔的定时任务。
     *
     * 任务从指定时间开始，按固定间隔重复执行，直到手动删除。
     *
     * @param name 任务名称，在同一组内必须唯一
     * @param group 任务组名
     * @param description 任务描述
     * @param startTime 首次执行时间（Unix 时间戳，毫秒）
     * @param intervalTime 执行间隔（毫秒），必须大于 0
     * @param runnable 要执行的操作
     * @throws IllegalArgumentException 如果 intervalTime <= 0
     * @throws SchedulerException 如果任务添加失败
     *
     * ## 示例
     * ```kotlin
     * // 每10秒执行一次
     * manager.addTimedTask("heartbeat", "system", "心跳检测",
     *     System.currentTimeMillis(), 10000) {
     *     println("心跳")
     * }
     * ```
     * @author Dr (dr@der.kim)
     * @date 2025-11-21
     */
    fun addTimedTask(
        name: String,
        group: String,
        description: String,
        startTime: Long,
        intervalTime: Long,
        runnable: Runnable,
    ) = addTimedTask(
        name = name,
        group = group,
        description = description,
        startTime = startTime,
        intervalTime = intervalTime,
        repeatCount = SimpleTrigger.REPEAT_INDEFINITELY,
        runnable = runnable,
    )

    /**
     * 创建一个固定间隔的定时任务。
     *
     * @param name 任务名称，在同一组内必须唯一
     * @param group 任务组名
     * @param description 任务描述
     * @param startTime 首次执行时间（Unix 时间戳，毫秒）
     * @param intervalTime 执行间隔（毫秒），必须大于 0
     * @param repeatCount 重复次数，`-1` 表示无限重复；Quartz 不把首次执行计入重复次数
     * @param runnable 要执行的操作
     * @throws IllegalArgumentException 如果 intervalTime <= 0 或 repeatCount < -1
     * @throws SchedulerException 如果任务添加失败
     *
     * @author Dr (dr@der.kim)
     * @date 2025-11-21
     */
    fun addTimedTask(
        name: String,
        group: String,
        description: String,
        startTime: Long,
        intervalTime: Long,
        repeatCount: Int,
        runnable: Runnable,
    ) {
        require(intervalTime > 0) { "Interval time must be positive, got: $intervalTime" }
        require(repeatCount >= SimpleTrigger.REPEAT_INDEFINITELY) {
            "Repeat count must be -1 or non-negative, got: $repeatCount"
        }

        val key = JobKey(name, group)
        val trigger =
            buildTrigger(
                key = key,
                description = description,
                action = { runnable.run() },
            ) {
                withSchedule(
                    SimpleScheduleBuilder
                        .simpleSchedule()
                        .withIntervalInMilliseconds(intervalTime)
                        .withRepeatCount(repeatCount)
                        .withMisfireHandlingInstructionNextWithExistingCount(),
                )
                startAt(Date(startTime))
            }

        scheduleJob(key, trigger, storeDurably = repeatCount == SimpleTrigger.REPEAT_INDEFINITELY)
    }

    /**
     * 创建一个基于 Cron 表达式的定时任务。
     *
     * 使用标准 Cron 表达式定义执行时间，支持秒级精度。
     *
     * @param name 任务名称，在同一组内必须唯一
     * @param group 任务组名
     * @param description 任务描述
     * @param cron Cron 表达式（6位或7位）
     * @param timeZone 时区，默认为系统默认时区
     * @param runnable 要执行的操作
     * @throws RuntimeException Quartz 无法解析表达式时包装原始的 [java.text.ParseException]
     * @throws SchedulerException 如果任务添加失败
     *
     * ## Cron 表达式格式
     * ```
     * 秒 分 时 日 月 周 [年]
     * ```
     *
     * ## 示例
     * ```kotlin
     * // 每天凌晨执行
     * manager.addTimedTask("cleanup", "maintenance", "清理任务",
     *     "0 0 0 * * ?") {
     *     println("执行清理")
     * }
     * ```
     *
     * @see <a href="http://www.quartz-scheduler.org/documentation/quartz-2.3.0/tutorials/crontrigger.html">Cron Trigger Tutorial</a>
     * @author Dr (dr@der.kim)
     * @date 2025-11-21
     */
    fun addTimedTask(
        name: String,
        group: String,
        description: String,
        cron: String,
        timeZone: TimeZone = TimeZone.getDefault(),
        runnable: Runnable,
    ) {
        val key = JobKey(name, group)
        val trigger =
            buildTrigger(
                key = key,
                description = description,
                action = { runnable.run() },
            ) {
                withSchedule(
                    cronSchedule(cron)
                        .withMisfireHandlingInstructionFireAndProceed()
                        .inTimeZone(timeZone),
                )
            }

        scheduleJob(key, trigger, storeDurably = true)
    }

    /**
     * 立即触发一次指定任务。
     *
     * 无论任务当前的调度状态如何，都会立即执行一次。
     * 这不会影响任务的正常调度。
     *
     * @param jobKey 任务的 [JobKey]
     * @return 如果触发成功返回 `true`；任务不存在或 Quartz 触发失败时返回 `false`
     * @author Dr (dr@der.kim)
     * @date 2025-11-21
     */
    fun triggerNow(jobKey: JobKey): Boolean {
        return try {
            if (contains(jobKey)) {
                scheduler.triggerJob(jobKey)
                true
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    /**
     * 立即触发一次指定任务。
     *
     * @param name 任务名称
     * @param group 任务组名
     * @return 如果触发成功返回 `true`；任务不存在或 Quartz 触发失败时返回 `false`
     * @see triggerNow(JobKey)
     * @author Dr (dr@der.kim)
     * @date 2025-11-21
     */
    fun triggerNow(name: String, group: String): Boolean = triggerNow(JobKey(name, group))

    /**
     * 检查指定任务是否存在。
     *
     * @param jobKey 任务的 [JobKey]
     * @return 如果任务存在返回 `true`
     * @throws SchedulerException 当 Quartz 查询任务状态失败时抛出
     * @author Dr (dr@der.kim)
     * @date 2025-11-21
     */
    fun contains(jobKey: JobKey): Boolean = scheduler.checkExists(jobKey)

    /**
     * 检查指定任务是否存在。
     *
     * @param name 任务名称
     * @param group 任务组名
     * @return 如果任务存在返回 `true`
     * @throws SchedulerException 当 Quartz 查询任务状态失败时抛出
     * @author Dr (dr@der.kim)
     * @date 2025-11-21
     */
    fun contains(name: String, group: String): Boolean = contains(JobKey(name, group))

    /**
     * 暂停指定任务。
     *
     * 暂停后任务不会被触发，但任务定义仍然保留。
     * 可以通过 [resume] 恢复任务。
     *
     * @param jobKey 任务的 [JobKey]
     * @return 如果暂停成功返回 `true`；任务不存在或 Quartz 暂停失败时返回 `false`
     * @author Dr (dr@der.kim)
     * @date 2025-11-21
     */
    fun pause(jobKey: JobKey): Boolean {
        return try {
            if (contains(jobKey)) {
                scheduler.pauseJob(jobKey)
                true
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    /**
     * 暂停指定任务。
     *
     * @param name 任务名称
     * @param group 任务组名
     * @return 如果暂停成功返回 `true`；任务不存在或 Quartz 暂停失败时返回 `false`
     * @author Dr (dr@der.kim)
     * @date 2025-11-21
     */
    fun pause(name: String, group: String): Boolean = pause(JobKey(name, group))

    /**
     * 恢复已暂停的任务。
     *
     * @param jobKey 任务的 [JobKey]
     * @return 如果恢复成功返回 `true`；任务不存在或 Quartz 恢复失败时返回 `false`
     * @author Dr (dr@der.kim)
     * @date 2025-11-21
     */
    fun resume(jobKey: JobKey): Boolean {
        return try {
            if (contains(jobKey)) {
                scheduler.resumeJob(jobKey)
                true
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    /**
     * 恢复已暂停的任务。
     *
     * @param name 任务名称
     * @param group 任务组名
     * @return 如果恢复成功返回 `true`；任务不存在或 Quartz 恢复失败时返回 `false`
     * @see resume(JobKey)
     * @author Dr (dr@der.kim)
     * @date 2025-11-21
     */
    fun resume(name: String, group: String): Boolean = resume(JobKey(name, group))

    /**
     * 删除指定任务。
     *
     * 删除后任务将不再执行，且无法恢复。
     *
     * @param jobKey 任务的 [JobKey]
     * @return 如果删除成功返回 `true`；任务不存在或 Quartz 删除失败时返回 `false`
     * @author Dr (dr@der.kim)
     * @date 2025-11-21
     */
    fun remove(jobKey: JobKey): Boolean {
        return try {
            if (!contains(jobKey)) {
                return false
            }

            // 先暂停再拆 trigger / job，避免删除窗口里再次被调度器拉起。
            pause(jobKey)
            scheduler.unscheduleJob(TriggerKey.triggerKey(jobKey.name, jobKey.group))
            // non-durable 一次性 Job 会在移除最后一个 trigger 时被 Quartz 自动删除。
            if (scheduler.checkExists(jobKey)) {
                scheduler.deleteJob(jobKey)
            }
            !scheduler.checkExists(jobKey)
        } catch (_: Exception) {
            false
        }
    }

    /**
     * 删除指定任务。
     *
     * @param name 任务名称
     * @param group 任务组名
     * @return 如果删除成功返回 `true`；任务不存在或 Quartz 删除失败时返回 `false`
     * @author Dr (dr@der.kim)
     * @date 2025-11-21
     */
    fun remove(name: String, group: String): Boolean = remove(JobKey(name, group))

    /**
     * 更新任务的执行间隔。
     *
     * 适用于仍有计划触发次数的同名 [SimpleTrigger]，包括尚未触发的倒计时。
     * 当前实现会重建一个同类型 trigger，并从“调用 reschedule 的当前时刻”重新开始计算下一次触发时间。
     * 有限重复任务会保留尚未执行的剩余次数，不会被转换为永久任务。
     *
     * @param name 任务名称
     * @param group 任务组名
     * @param newIntervalMillis 新的执行间隔（毫秒）
     * @return 更新成功返回 `true`。任务不存在、类型不匹配、次数已用尽或 Quartz 重建失败时返回 `false`。
     * @throws IllegalArgumentException 当 [newIntervalMillis] 不大于 0 时抛出
     * @author Dr (dr@der.kim)
     * @date 2025-11-21
     */
    fun reschedule(name: String, group: String, newIntervalMillis: Long): Boolean {
        require(newIntervalMillis > 0) { "Interval must be positive" }

        return try {
            val triggerKey = TriggerKey.triggerKey(name, group)
            val oldTrigger = scheduler.getTrigger(triggerKey) as? SimpleTrigger ?: return false
            val remainingRepeatCount =
                when {
                    oldTrigger.repeatCount == SimpleTrigger.REPEAT_INDEFINITELY -> SimpleTrigger.REPEAT_INDEFINITELY
                    // 最后一次回调尚未结束时仍能查到 Trigger。新 Trigger 即使重复零次也会首发一次。
                    oldTrigger.timesTriggered > oldTrigger.repeatCount -> return false
                    else -> oldTrigger.repeatCount - oldTrigger.timesTriggered
                }

            val newTrigger = TriggerBuilder.newTrigger()
                .withIdentity(triggerKey)
                .withDescription(oldTrigger.description)
                .usingJobData(oldTrigger.jobDataMap)
                .withSchedule(
                    SimpleScheduleBuilder.simpleSchedule()
                        .withIntervalInMilliseconds(newIntervalMillis)
                        .withRepeatCount(remainingRepeatCount)
                        .withMisfireHandlingInstructionNextWithExistingCount()
                )
                // 重建后从当前时刻重新起算，避免沿用旧 trigger 已经过期的首触发时间。
                .startNow()
                .build()

            scheduler.rescheduleJob(triggerKey, newTrigger) != null
        } catch (_: Exception) {
            false
        }
    }

    /**
     * 更新任务的 Cron 表达式。
     *
     * 仅适用于使用 CronSchedule 的任务。
     * 当前实现会保留旧 trigger 的时区，只更新 Cron 表达式。
     *
     * @param name 任务名称
     * @param group 任务组名
     * @param newCron 新的 Cron 表达式
     * @return 如果更新成功返回 `true`；任务不存在、表达式无效或 Quartz 重建失败时返回 `false`
     * @author Dr (dr@der.kim)
     * @date 2025-11-21
     */
    fun reschedule(name: String, group: String, newCron: String): Boolean {
        return try {
            val triggerKey = TriggerKey.triggerKey(name, group)
            val oldTrigger = scheduler.getTrigger(triggerKey) as? CronTrigger ?: return false

            val newTrigger = TriggerBuilder.newTrigger()
                .withIdentity(triggerKey)
                .withDescription(oldTrigger.description)
                .usingJobData(oldTrigger.jobDataMap)
                .withSchedule(
                    cronSchedule(newCron)
                        .withMisfireHandlingInstructionFireAndProceed()
                        // 重调度只更新表达式，继续沿用原任务的业务时区。
                        .inTimeZone(oldTrigger.timeZone)
                )
                .build()

            scheduler.rescheduleJob(triggerKey, newTrigger) != null
        } catch (_: Exception) {
            false
        }
    }

    /**
     * 获取任务的当前状态。
     *
     * @param name 任务名称
     * @param group 任务组名
     * @return 任务状态；任务不存在或 Quartz 查询失败时返回 `null`
     * @author Dr (dr@der.kim)
     * @date 2025-11-21
     */
    fun getJobState(name: String, group: String): JobState? {
        return try {
            val triggerKey = TriggerKey.triggerKey(name, group)
            val state = scheduler.getTriggerState(triggerKey)
            when (state) {
                Trigger.TriggerState.NORMAL -> JobState.NORMAL
                Trigger.TriggerState.PAUSED -> JobState.PAUSED
                Trigger.TriggerState.BLOCKED -> JobState.BLOCKED
                Trigger.TriggerState.COMPLETE -> JobState.COMPLETE
                Trigger.TriggerState.ERROR -> JobState.ERROR
                Trigger.TriggerState.NONE -> null
                else -> null
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * 为计划触发器写入回调和描述，沿用任务的名称与分组，供状态查询和重调度按同一标识定位。
     *
     * @param key 与计划触发器同名同组的任务标识
     * @param description 供查询接口读取的触发器描述
     * @param action 计划触发和手动触发共享的进程内回调
     * @param configure 设置首次触发时刻或调度规则的配置块
     * @return 已完成配置、尚未注册到 Quartz 的触发器
     */
    private fun buildTrigger(
        key: JobKey,
        description: String,
        action: () -> Unit,
        configure: TriggerBuilder<Trigger>.() -> Unit,
    ): Trigger =
        TriggerBuilder
            .newTrigger()
            .usingJobData(JobDataMap().apply { put(RUN_DATA_KEY, action) })
            .withDescription(description)
            .withIdentity(key.name, key.group)
            .apply(configure)
            .build()

    /**
     * 将计划触发器与任务一起注册，并让 [triggerNow] 能从任务本身取得同一个回调。
     *
     * @param key 新建任务的名称和分组
     * @param trigger 由 [buildTrigger] 创建并携带回调的计划触发器
     * @param storeDurably 最后一个触发器移除后是否仍保留任务定义。此选项不负责跨进程恢复回调。
     * @throws SchedulerException Quartz 拒绝注册，例如同组内已有同名任务。
     */
    private fun scheduleJob(
        key: JobKey,
        trigger: Trigger,
        storeDurably: Boolean = true,
    ) {
        val jobDetail =
            JobBuilder
                .newJob(RunnableRun::class.java)
                .withIdentity(key)
                .usingJobData(JobDataMap(trigger.jobDataMap))
                .requestRecovery(true)
                .apply { if (storeDurably) storeDurably(true) }
                .build()

        scheduler.scheduleJob(jobDetail, trigger)
    }
}
