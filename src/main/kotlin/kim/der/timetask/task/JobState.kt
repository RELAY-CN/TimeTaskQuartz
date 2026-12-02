/*
 * Copyright 2020-2025 Dr (dr@der.kim) and contributors.
 */

package kim.der.timetask.task

/**
 * 任务状态枚举。
 *
 * @author Dr (dr@der.kim)
 * @date 2025-11-21
 * @since 1.1.0
 */
enum class JobState {
    /** 正常运行中 */
    NORMAL,
    /** 已暂停 */
    PAUSED,
    /** 被阻塞（正在执行中） */
    BLOCKED,
    /** 已完成 */
    COMPLETE,
    /** 错误状态 */
    ERROR
}
