/*
 * Copyright 2020-2025 Dr (dr@der.kim) and contributors.
 */

package kim.der.timetask.extensions

/**
 * 验证 Cron 表达式是否有效。
 *
 * @param cron 要验证的 Cron 表达式
 * @return 如果表达式有效返回 `true`
 * @author Dr (dr@der.kim)
 * @date 2025-11-21
 */
fun isValidCron(cron: String): Boolean {
    return try {
        org.quartz.CronExpression.validateExpression(cron)
        true
    } catch (_: Exception) {
        false
    }
}

/**
 * 获取 Cron 表达式的下次触发时间。
 *
 * @param cron Cron 表达式
 * @return 下次触发时间的 Unix 时间戳（毫秒），如果表达式无效返回 `null`
 * @author Dr (dr@der.kim)
 * @date 2025-11-21
 */
fun getNextFireTime(cron: String): Long? {
    return try {
        val expression = org.quartz.CronExpression(cron)
        expression.getNextValidTimeAfter(java.util.Date())?.time
    } catch (_: Exception) {
        null
    }
}

/**
 * 获取 Cron 表达式的描述（人类可读格式）。
 *
 * @param cron Cron 表达式
 * @return 表达式描述，如果无法解析返回原表达式
 * @author Dr (dr@der.kim)
 * @date 2025-11-21
 */
fun describeCron(cron: String): String {
    return try {
        val expression = org.quartz.CronExpression(cron)
        expression.expressionSummary
    } catch (_: Exception) {
        cron
    }
}
