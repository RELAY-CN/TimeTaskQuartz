/*
 * Copyright 2020-2025 Dr (dr@der.kim) and contributors.
 */

package kim.der.timetask.run

import org.quartz.Job
import org.quartz.JobExecutionContext
import org.quartz.JobExecutionException

/**
 * 基于 Lambda 函数的 Quartz Job 实现。
 *
 * 此类作为 Quartz 调度器和用户定义的任务逻辑之间的桥梁。
 * 它从 [JobExecutionContext] 的 JobDataMap 中获取存储的 Lambda 函数并执行。
 *
 * ## 内部实现
 *
 * 任务函数存储在 Trigger 的 JobDataMap 中，键名为 "run"。
 * 执行时从 mergedJobDataMap 中获取并调用。
 *
 * ## 异常处理
 *
 * 如果任务执行过程中抛出异常，会被包装为 [JobExecutionException] 重新抛出，
 * 以便 Quartz 调度器能够正确处理。
 *
 * @see org.quartz.Job
 * @author Dr (dr@der.kim)
 * @date 2025-11-21
 * @since 1.0.0
 */
class RunnableRun : Job {

    /**
     * 保存 [RunnableRun] 与触发器构建逻辑共享的内部常量，不提供公开成员。
     */
    companion object {
        /**
         * JobDataMap 中存储执行函数的键名。
         */
        internal const val RUN_DATA_KEY = "run"
    }

    /**
     * 执行任务。
     *
     * 在 Quartz 工作线程读取 mergedJobDataMap 中的进程内函数并同步执行。
     * 回调之间可能并发，捕获的共享业务状态由调用方同步。Exception 包装后交给 Quartz；
     * Error 不在当前捕获范围内。
     *
     * @param context Quartz 提供的任务执行上下文
     * @throws JobExecutionException 如果任务执行失败或找不到执行函数
     * @author Dr (dr@der.kim)
     * @date 2025-11-21
     */
    @Throws(JobExecutionException::class)
    override fun execute(context: JobExecutionContext) {
        // mergedJobDataMap 会合并 JobDetail 与 Trigger 注入的数据，这里读取 buildTrigger 写入的 run 回调。
        val action = context.mergedJobDataMap[RUN_DATA_KEY]

        if (action == null) {
            throw JobExecutionException("No action found in JobDataMap with key '$RUN_DATA_KEY'")
        }

        try {
            @Suppress("UNCHECKED_CAST")
            (action as (() -> Unit))()
        } catch (e: ClassCastException) {
            throw JobExecutionException("Action in JobDataMap is not a valid function", e)
        } catch (e: Exception) {
            throw JobExecutionException("Task execution failed: ${e.message}", e, false)
        }
    }
}
