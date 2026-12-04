/*
 * Copyright 2020-2025 Dr (dr@der.kim) and contributors.
 */

package kim.der.timetask.task

/**
 * 同名计划 Trigger 的状态，不表示回调是否正在执行。
 *
 * @author Dr (dr@der.kim)
 * @date 2025-11-21
 * @since 1.1.0
 */
enum class JobState {
    /** 正常等待触发，不表示回调正在执行。 */
    NORMAL,
    /** 已暂停 */
    PAUSED,
    /** Trigger 被 Quartz 阻塞，不能据此判断本回调正在执行。 */
    BLOCKED,
    /** 已完成 */
    COMPLETE,
    /** 错误状态 */
    ERROR
}
