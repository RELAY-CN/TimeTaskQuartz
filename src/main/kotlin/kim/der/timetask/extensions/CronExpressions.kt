/*
 * Copyright 2020-2025 Dr (dr@der.kim) and contributors.
 */

package kim.der.timetask.extensions

/**
 * 常用的 Cron 表达式常量。
 *
 * 提供预定义的 Cron 表达式，避免手动编写容易出错的表达式。
 *
 * ## Cron 表达式格式
 * ```
 * 秒 分 时 日 月 周 [年]
 * ```
 *
 * ## 使用示例
 * ```kotlin
 * manager.cron("daily-task", CronExpressions.DAILY_MIDNIGHT) {
 *     println("每天凌晨执行")
 * }
 * ```
 *
 * @see CronBuilder
 * @author Dr (dr@der.kim)
 * @date 2025-11-21
 * @since 1.0.0
 */
object CronExpressions {
    // ==================== 秒级 ====================

    /** 每秒执行一次 */
    const val EVERY_SECOND = "0/1 * * * * ?"

    /** 每 5 秒执行一次 */
    const val EVERY_5_SECONDS = "0/5 * * * * ?"

    /** 每 10 秒执行一次 */
    const val EVERY_10_SECONDS = "0/10 * * * * ?"

    /** 每 15 秒执行一次 */
    const val EVERY_15_SECONDS = "0/15 * * * * ?"

    /** 每 30 秒执行一次 */
    const val EVERY_30_SECONDS = "0/30 * * * * ?"

    // ==================== 分钟级 ====================

    /** 每分钟执行一次（在第 0 秒） */
    const val EVERY_MINUTE = "0 * * * * ?"

    /** 每 5 分钟执行一次 */
    const val EVERY_5_MINUTES = "0 */5 * * * ?"

    /** 每 10 分钟执行一次 */
    const val EVERY_10_MINUTES = "0 */10 * * * ?"

    /** 每 15 分钟执行一次 */
    const val EVERY_15_MINUTES = "0 */15 * * * ?"

    /** 每 30 分钟执行一次 */
    const val EVERY_30_MINUTES = "0 */30 * * * ?"

    // ==================== 小时级 ====================

    /** 每小时执行一次（在第 0 分 0 秒） */
    const val EVERY_HOUR = "0 0 * * * ?"

    /** 每 2 小时执行一次 */
    const val EVERY_2_HOURS = "0 0 */2 * * ?"

    /** 每 4 小时执行一次 */
    const val EVERY_4_HOURS = "0 0 */4 * * ?"

    /** 每 6 小时执行一次 */
    const val EVERY_6_HOURS = "0 0 */6 * * ?"

    /** 每 12 小时执行一次 */
    const val EVERY_12_HOURS = "0 0 */12 * * ?"

    // ==================== 每日 ====================

    /** 每天凌晨 0:00 执行 */
    const val DAILY_MIDNIGHT = "0 0 0 * * ?"

    /** 每天早上 6:00 执行 */
    const val DAILY_6AM = "0 0 6 * * ?"

    /** 每天早上 8:00 执行 */
    const val DAILY_8AM = "0 0 8 * * ?"

    /** 每天早上 9:00 执行 */
    const val DAILY_9AM = "0 0 9 * * ?"

    /** 每天中午 12:00 执行 */
    const val DAILY_NOON = "0 0 12 * * ?"

    /** 每天下午 6:00 执行 */
    const val DAILY_6PM = "0 0 18 * * ?"

    /** 每天晚上 9:00 执行 */
    const val DAILY_9PM = "0 0 21 * * ?"

    /** 每天晚上 11:00 执行 */
    const val DAILY_11PM = "0 0 23 * * ?"

    // ==================== 每周 ====================

    /** 每周一凌晨 0:00 执行 */
    const val WEEKLY_MONDAY = "0 0 0 ? * MON"

    /** 每周二凌晨 0:00 执行 */
    const val WEEKLY_TUESDAY = "0 0 0 ? * TUE"

    /** 每周三凌晨 0:00 执行 */
    const val WEEKLY_WEDNESDAY = "0 0 0 ? * WED"

    /** 每周四凌晨 0:00 执行 */
    const val WEEKLY_THURSDAY = "0 0 0 ? * THU"

    /** 每周五凌晨 0:00 执行 */
    const val WEEKLY_FRIDAY = "0 0 0 ? * FRI"

    /** 每周六凌晨 0:00 执行 */
    const val WEEKLY_SATURDAY = "0 0 0 ? * SAT"

    /** 每周日凌晨 0:00 执行 */
    const val WEEKLY_SUNDAY = "0 0 0 ? * SUN"

    /** 工作日（周一至周五）早上 9:00 执行 */
    const val WEEKDAYS_9AM = "0 0 9 ? * MON-FRI"

    /** 周末（周六和周日）早上 10:00 执行 */
    const val WEEKENDS_10AM = "0 0 10 ? * SAT,SUN"

    // ==================== 每月 ====================

    /** 每月 1 号凌晨 0:00 执行 */
    const val MONTHLY_FIRST_DAY = "0 0 0 1 * ?"

    /** 每月 15 号凌晨 0:00 执行 */
    const val MONTHLY_15TH = "0 0 0 15 * ?"

    /** 每月最后一天凌晨 0:00 执行 */
    const val MONTHLY_LAST_DAY = "0 0 0 L * ?"

    // ==================== 每年 ====================

    /** 每年 1 月 1 日凌晨 0:00 执行 */
    const val YEARLY_JANUARY_FIRST = "0 0 0 1 1 ?"

    /** 每年 7 月 1 日凌晨 0:00 执行（年中） */
    const val YEARLY_JULY_FIRST = "0 0 0 1 7 ?"

    /** 每年 12 月 31 日凌晨 0:00 执行（年末） */
    const val YEARLY_DECEMBER_31ST = "0 0 0 31 12 ?"
}
