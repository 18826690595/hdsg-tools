package com.gameauto.model

import com.google.gson.annotations.SerializedName

/**
 * 账号模型（单个账号）
 */
data class Account(
    val id: Long = System.currentTimeMillis(),  // 账号ID（时间戳）
    val username: String,                       // 用户名/账号名
    val password: String = "",                  // 密码（可选）
    val suffix: String = "",                    // 后缀（用于批量账号）
    val remark: String = "",                    // 备注
    var isEnabled: Boolean = true,              // 是否启用 - 改为 var 以支持动态修改
    val order: Int = 0,                         // 执行顺序
    val lastRunTime: Long = 0L                  // 上次执行时间
)

/**
 * 账号组模型 — 一组批量账号的集合（如 test01~test100）
 * 界面上以一行展示，运行时展开为 List<Account>
 */
data class AccountGroup(
    val id: Long = System.currentTimeMillis(),
    val displayName: String,                    // 显示名，如 "test01~test100"
    val baseUsername: String,                  // 基础账号名，如 "test"
    val suffixPattern: String,                 // 后缀模式，如 "01-100" 或 "a,b,c"
    val password: String = "",                 // 统一密码
    val remark: String = "",                   // 备注
    var isEnabled: Boolean = true              // 整组是否启用
) {
    /** 运行时展开为账号列表 */
    fun generateAccounts(): List<Account> {
        val config = BatchAccountConfig(
            baseUsername = baseUsername,
            suffixPattern = suffixPattern,
            password = password
        )
        return config.generateAccounts().map { it.copy(isEnabled = isEnabled) }
    }

    /** 统计组内账号数量 */
    fun accountCount(): Int = generateAccounts().size
}

/**
 * 批量账号配置
 */
data class BatchAccountConfig(
    val baseUsername: String,       // 基础账号名
    val suffixPattern: String,      // 后缀模式，如 "01-10" 或 "a,b,c"
    val password: String,           // 统一密码
    val startOrder: Int = 1,        // 起始序号
    val endOrder: Int = 10,         // 结束序号
    val increment: Int = 1          // 递增步长
) {
    /**
     * 解析后缀模式生成账号列表
     */
    fun generateAccounts(): List<Account> {
        val accounts = mutableListOf<Account>()
        
        // 判断模式类型
        if (suffixPattern.contains("-")) {
            // 范围模式：01-10
            val parts = suffixPattern.split("-")
            if (parts.size == 2) {
                val start = parts[0].toIntOrNull() ?: startOrder
                val end = parts[1].toIntOrNull() ?: endOrder
                
                for (i in start..end step increment) {
                    val suffix = i.toString().padStart(parts[0].length, '0')
                    accounts.add(Account(
                        username = "$baseUsername$suffix",
                        password = password,
                        suffix = suffix,
                        order = i
                    ))
                }
            }
        } else if (suffixPattern.contains(",")) {
            // 列表模式：a,b,c
            val suffixes = suffixPattern.split(",")
            suffixes.forEachIndexed { index, suffix ->
                accounts.add(Account(
                    username = "$baseUsername$suffix.trim()",
                    password = password,
                    suffix = suffix.trim(),
                    order = startOrder + index
                ))
            }
        } else {
            // 单个后缀
            accounts.add(Account(
                username = "$baseUsername$suffixPattern",
                password = password,
                suffix = suffixPattern,
                order = startOrder
            ))
        }
        
        return accounts
    }
}

/**
 * 账号执行状态
 */
data class AccountRunState(
    val accountId: Long,
    val username: String,
    val status: RunStatus,
    val currentTask: String = "",
    val completedTasks: Int = 0,
    val totalTasks: Int = 0,
    val startTime: Long = 0L,
    val endTime: Long = 0L,
    val errorMessage: String = ""
)

/**
 * 运行状态枚举
 */
enum class RunStatus {
    WAITING,    // 等待中
    RUNNING,    // 运行中
    PAUSED,     // 已暂停
    COMPLETED,  // 已完成
    FAILED,     // 失败
    STOPPED     // 已停止
}