/*
 * Copyright 2020-2025 Dr (dr@der.kim) and contributors.
 */

package kim.der.timetask.extensions

/**
 * Cron 表达式构建器，提供类型安全的方式构建 Cron 表达式。
 *
 * ## 使用示例
 *
 * ```kotlin
 * // 每 30 秒执行
 * val cron1 = CronBuilder.everySeconds(30)
 *
 * // 每天早上 8:30 执行
 * val cron2 = CronBuilder.dailyAt(8, 30)
 *
 * // 每周一早上 9:00 执行
 * val cron3 = CronBuilder.weeklyAt(DayOfWeek.MONDAY, 9, 0)
 * ```
 *
 * @see CronExpressions
 * @author Dr (dr@der.kim)
 * @date 2025-11-21
 * @since 1.0.0
 */
object CronBuilder {
    /**
     * 星期几枚举，用于 [weeklyAt] 方法。
     *
     * @property cronValue Quartz 使用的星期缩写
     * @author Dr (dr@der.kim)
     * @date 2025-11-21
     */
    enum class DayOfWeek(internal val cronValue: String) {
        /** 星期日，对应 Quartz 星期字段 `SUN`。 */
        SUNDAY("SUN"),
        /** 星期一，对应 Quartz 星期字段 `MON`。 */
        MONDAY("MON"),
        /** 星期二，对应 Quartz 星期字段 `TUE`。 */
        TUESDAY("TUE"),
        /** 星期三，对应 Quartz 星期字段 `WED`。 */
        WEDNESDAY("WED"),
        /** 星期四，对应 Quartz 星期字段 `THU`。 */
        THURSDAY("THU"),
        /** 星期五，对应 Quartz 星期字段 `FRI`。 */
        FRIDAY("FRI"),
        /** 星期六，对应 Quartz 星期字段 `SAT`。 */
        SATURDAY("SAT")
    }

    /**
     * 从每分钟的第 0 秒开始按 [seconds] 步进，下一分钟重新从 0 开始。
     *
     * @param seconds 间隔秒数，范围 [1, 59]
     * @return Cron 表达式
     * @throws IllegalArgumentException 如果 seconds 超出范围
     * @author Dr (dr@der.kim)
     * @date 2025-11-21
     */
    fun everySeconds(seconds: Int): String {
        require(seconds in 1..59) { "Seconds must be between 1 and 59, got: $seconds" }
        return "0/$seconds * * * * ?"
    }

    /**
     * 从每小时的第 0 分开始按 [minutes] 步进，下一小时重新从 0 开始。
     *
     * @param minutes 间隔分钟数，范围 [1, 59]
     * @return Cron 表达式
     * @throws IllegalArgumentException 如果 minutes 超出范围
     * @author Dr (dr@der.kim)
     * @date 2025-11-21
     */
    fun everyMinutes(minutes: Int): String {
        require(minutes in 1..59) { "Minutes must be between 1 and 59, got: $minutes" }
        return "0 */$minutes * * * ?"
    }

    /**
     * 从每天的 0 点开始按 [hours] 步进。例如步长为 5 时，20 点之后的触发点是次日 0 点。
     *
     * @param hours 间隔小时数，范围 [1, 23]
     * @return Cron 表达式
     * @throws IllegalArgumentException 如果 hours 超出范围
     * @author Dr (dr@der.kim)
     * @date 2025-11-21
     */
    fun everyHours(hours: Int): String {
        require(hours in 1..23) { "Hours must be between 1 and 23, got: $hours" }
        return "0 0 */$hours * * ?"
    }

    /**
     * 创建每天指定时间执行的 Cron 表达式。
     *
     * @param hour 小时，范围 [0, 23]
     * @param minute 分钟，范围 [0, 59]，默认为 0
     * @param second 秒，范围 [0, 59]，默认为 0
     * @return Cron 表达式
     * @throws IllegalArgumentException 如果参数超出范围
     * @author Dr (dr@der.kim)
     * @date 2025-11-21
     */
    fun dailyAt(hour: Int, minute: Int = 0, second: Int = 0): String {
        validateTime(hour, minute, second)
        return "$second $minute $hour * * ?"
    }

    /**
     * 创建每周指定时间执行的 Cron 表达式。
     *
     * @param dayOfWeek 星期几
     * @param hour 小时，范围 [0, 23]
     * @param minute 分钟，范围 [0, 59]，默认为 0
     * @param second 秒，范围 [0, 59]，默认为 0
     * @return Cron 表达式
     * @throws IllegalArgumentException 如果参数超出范围
     * @author Dr (dr@der.kim)
     * @date 2025-11-21
     */
    fun weeklyAt(dayOfWeek: DayOfWeek, hour: Int, minute: Int = 0, second: Int = 0): String {
        validateTime(hour, minute, second)
        return "$second $minute $hour ? * ${dayOfWeek.cronValue}"
    }

    /**
     * 创建每周指定时间执行的 Cron 表达式（使用数字表示星期）。
     *
     * @param dayOfWeek 星期几，1=周日, 2=周一, ..., 7=周六
     * @param hour 小时，范围 [0, 23]
     * @param minute 分钟，范围 [0, 59]，默认为 0
     * @param second 秒，范围 [0, 59]，默认为 0
     * @return Cron 表达式
     * @throws IllegalArgumentException 如果参数超出范围
     * @author Dr (dr@der.kim)
     * @date 2025-11-21
     */
    fun weeklyAt(dayOfWeek: Int, hour: Int, minute: Int = 0, second: Int = 0): String {
        require(dayOfWeek in 1..7) { "Day of week must be between 1 (Sunday) and 7 (Saturday), got: $dayOfWeek" }
        validateTime(hour, minute, second)
        // 下标 1..7 直接对齐 Quartz 的 SUN..SAT 语义，0 位仅用于占位。
        val dayNames = arrayOf("", "SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT")
        return "$second $minute $hour ? * ${dayNames[dayOfWeek]}"
    }

    /**
     * 创建每月指定日期和时间执行的 Cron 表达式。
     *
     * @param dayOfMonth 日期，范围 [1, 31]
     * @param hour 小时，范围 [0, 23]
     * @param minute 分钟，范围 [0, 59]，默认为 0
     * @param second 秒，范围 [0, 59]，默认为 0
     * @return Cron 表达式
     * @throws IllegalArgumentException 如果参数超出范围
     * @author Dr (dr@der.kim)
     * @date 2025-11-21
     */
    fun monthlyAt(dayOfMonth: Int, hour: Int, minute: Int = 0, second: Int = 0): String {
        require(dayOfMonth in 1..31) { "Day of month must be between 1 and 31, got: $dayOfMonth" }
        validateTime(hour, minute, second)
        return "$second $minute $hour $dayOfMonth * ?"
    }

    /**
     * 创建每月最后一天指定时间执行的 Cron 表达式。
     *
     * @param hour 小时，范围 [0, 23]
     * @param minute 分钟，范围 [0, 59]，默认为 0
     * @param second 秒，范围 [0, 59]，默认为 0
     * @return Cron 表达式
     * @throws IllegalArgumentException 如果参数超出范围
     * @author Dr (dr@der.kim)
     * @date 2025-11-21
     */
    fun monthlyLastDay(hour: Int, minute: Int = 0, second: Int = 0): String {
        validateTime(hour, minute, second)
        return "$second $minute $hour L * ?"
    }

    /**
     * 创建每年指定日期和时间执行的 Cron 表达式。
     *
     * @param month 月份，范围 [1, 12]
     * @param dayOfMonth 日期，范围 [1, 31]
     * @param hour 小时，范围 [0, 23]
     * @param minute 分钟，范围 [0, 59]，默认为 0
     * @param second 秒，范围 [0, 59]，默认为 0
     * @return Cron 表达式
     * @throws IllegalArgumentException 如果参数超出范围
     * @author Dr (dr@der.kim)
     * @date 2025-11-21
     */
    fun yearlyAt(month: Int, dayOfMonth: Int, hour: Int, minute: Int = 0, second: Int = 0): String {
        require(month in 1..12) { "Month must be between 1 and 12, got: $month" }
        require(dayOfMonth in 1..31) { "Day of month must be between 1 and 31, got: $dayOfMonth" }
        validateTime(hour, minute, second)
        return "$second $minute $hour $dayOfMonth $month ?"
    }

    /**
     * 创建工作日（周一至周五）指定时间执行的 Cron 表达式。
     *
     * @param hour 小时，范围 [0, 23]
     * @param minute 分钟，范围 [0, 59]，默认为 0
     * @param second 秒，范围 [0, 59]，默认为 0
     * @return Cron 表达式
     * @throws IllegalArgumentException 如果参数超出范围
     * @author Dr (dr@der.kim)
     * @date 2025-11-21
     */
    fun weekdaysAt(hour: Int, minute: Int = 0, second: Int = 0): String {
        validateTime(hour, minute, second)
        return "$second $minute $hour ? * MON-FRI"
    }

    /**
     * 创建周末（周六和周日）指定时间执行的 Cron 表达式。
     *
     * @param hour 小时，范围 [0, 23]
     * @param minute 分钟，范围 [0, 59]，默认为 0
     * @param second 秒，范围 [0, 59]，默认为 0
     * @return Cron 表达式
     * @throws IllegalArgumentException 如果参数超出范围
     * @author Dr (dr@der.kim)
     * @date 2025-11-21
     */
    fun weekendsAt(hour: Int, minute: Int = 0, second: Int = 0): String {
        validateTime(hour, minute, second)
        return "$second $minute $hour ? * SAT,SUN"
    }

    /**
     * 仅校验 Cron 中的 24 小时制时刻，日期和星期由各构建方法单独处理。
     *
     * @param hour 从午夜起算的小时数
     * @param minute 当前小时内的分钟数
     * @param second 当前分钟内的秒数
     * @throws IllegalArgumentException 小时超出 0..23，或分、秒超出 0..59。
     */
    private fun validateTime(hour: Int, minute: Int, second: Int) {
        require(hour in 0..23) { "Hour must be between 0 and 23, got: $hour" }
        require(minute in 0..59) { "Minute must be between 0 and 59, got: $minute" }
        require(second in 0..59) { "Second must be between 0 and 59, got: $second" }
    }
}
