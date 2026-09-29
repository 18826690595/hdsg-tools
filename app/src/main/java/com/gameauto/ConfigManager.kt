// ConfigManager.kt
package com.gameauto

import android.content.Context
import android.content.SharedPreferences
import com.gameauto.model.*
import com.gameauto.Constants  // ✅ 添加
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/**
 * 配置管理器
 */
class ConfigManager(private val context: Context) {

    companion object {
        private lateinit var _instance: ConfigManager

        private const val PREF_ENABLED_TASKS = "enabled_tasks"
        private const val PREF_CHAT_ENABLED = "chat_enabled"

        fun init(context: Context) {
            _instance = ConfigManager(context.applicationContext)
        }

        fun getInstance(): ConfigManager = _instance
    }

    private val prefs: SharedPreferences = context.getSharedPreferences(
        Constants.PREF_NAME, Context.MODE_PRIVATE  // ← 现在可以识别 Constants 了
    )

    private val gson = Gson()

    // ==================== ✅ 在这里添加新方法 ====================

    fun getEnabledTaskIds(): List<String> {
        val json = prefs.getString(PREF_ENABLED_TASKS, "[]")
        if (!json.isNullOrEmpty() && json != "[]") {
            val type = object : TypeToken<List<String>>() {}.type
            return gson.fromJson(json, type)
        }
        return emptyList()
    }

    fun saveEnabledTaskIds(taskIds: List<String>) {
        val json = gson.toJson(taskIds)
        prefs.edit().putString(PREF_ENABLED_TASKS, json).apply()
    }

    fun addEnabledTask(taskId: String) {
        val tasks = getEnabledTaskIds().toMutableList()
        if (!tasks.contains(taskId)) {
            tasks.add(taskId)
            saveEnabledTaskIds(tasks)
        }
    }

    fun removeEnabledTask(taskId: String) {
        val tasks = getEnabledTaskIds().toMutableList()
        tasks.remove(taskId)
        saveEnabledTaskIds(tasks)
    }

    fun isTaskEnabled(taskId: String): Boolean {
        return getEnabledTaskIds().contains(taskId)
    }

    fun isChatEnabled(): Boolean {
        return prefs.getBoolean(PREF_CHAT_ENABLED, false)
    }

    fun setChatEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(PREF_CHAT_ENABLED, enabled).apply()
        if (enabled) {
            addEnabledTask("chat")
        } else {
            removeEnabledTask("chat")
        }
    }
    
    /**
     * 获取已启用的日常任务列表
     */
    fun getEnabledDailyTasks(): List<TaskItem> {
        val json = prefs.getString(Constants.PREF_DAILY_TASKS, null)
        if (json != null) {
            val type = object : TypeToken<List<TaskItem>>() {}.type
            val savedTasks: List<TaskItem> = gson.fromJson(json, type)
            return savedTasks.filter { it.isEnabled }.sortedBy { it.priority }
        }
        return DailyTasks.ALL_TASKS.filter { it.isEnabled }
    }
    
    /**
     * 保存日常任务配置
     */
    fun saveDailyTasks(tasks: List<TaskItem>) {
        val json = gson.toJson(tasks)
        prefs.edit().putString(Constants.PREF_DAILY_TASKS, json).apply()
    }
    
    /**
     * 获取已启用的活动任务列表
     */
    fun getEnabledActivityTasks(): List<TaskItem> {
        val json = prefs.getString(Constants.PREF_ACTIVITIES, null)
        if (json != null) {
            val type = object : TypeToken<List<TaskItem>>() {}.type
            val savedTasks: List<TaskItem> = gson.fromJson(json, type)
            return savedTasks.filter { it.isEnabled }.sortedBy { it.priority }
        }
        return ActivityTasks.ALL_TASKS.filter { it.isEnabled }
    }
    
    /**
     * 保存活动任务配置
     */
    fun saveActivityTasks(tasks: List<TaskItem>) {
        val json = gson.toJson(tasks)
        prefs.edit().putString(Constants.PREF_ACTIVITIES, json).apply()
    }
    
    /**
     * 获取副本任务列表
     */
    fun getDungeonTasks(): List<DungeonConfig> {
        val json = prefs.getString(Constants.PREF_DUNGEON_TASKS, null)
        if (json != null) {
            val type = object : TypeToken<List<DungeonConfig>>() {}.type
            return gson.fromJson(json, type)
        }
        return DungeonTasks.ALL_DUNGEONS
    }
    
    /**
     * 保存副本任务配置
     */
    fun saveDungeonTasks(tasks: List<DungeonConfig>) {
        val json = gson.toJson(tasks)
        prefs.edit().putString(Constants.PREF_DUNGEON_TASKS, json).apply()
    }
    
    /**
     * 获取账号列表
     */
    fun getAccounts(): List<Account> {
        val json = prefs.getString(Constants.PREF_ACCOUNTS, null)
        if (json != null) {
            val type = object : TypeToken<List<Account>>() {}.type
            return gson.fromJson(json, type)
        }
        return emptyList()
    }
    
    /**
     * 保存账号列表
     */
    fun saveAccounts(accounts: List<Account>) {
        val json = gson.toJson(accounts)
        prefs.edit().putString(Constants.PREF_ACCOUNTS, json).apply()
    }
    
    /**
     * 添加账号
     */
    fun addAccount(account: Account) {
        val accounts = getAccounts().toMutableList()
        accounts.add(account)
        saveAccounts(accounts)
    }
    
    /**
     * 删除账号
     */
    fun removeAccount(accountId: Long) {
        val accounts = getAccounts().filter { it.id != accountId }
        saveAccounts(accounts)
    }
    
    /**
     * 更新账号
     */
    fun updateAccount(account: Account) {
        val accounts = getAccounts().toMutableList()
        val index = accounts.indexOfFirst { it.id == account.id }
        if (index >= 0) {
            accounts[index] = account
            saveAccounts(accounts)
        }
    }

    // ==================== 账号组 CRUD ====================

    fun getAccountGroups(): List<AccountGroup> {
        val json = prefs.getString(Constants.PREF_ACCOUNT_GROUPS, null)
        if (json != null) {
            val type = object : TypeToken<List<AccountGroup>>() {}.type
            return gson.fromJson(json, type)
        }
        // 向后兼容：如果没有账号组但有老的单账号数据，自动迁移
        val oldAccounts = getAccounts()
        if (oldAccounts.isNotEmpty()) {
            val group = AccountGroup(
                id = System.currentTimeMillis(),
                displayName = "迁移账号组 (${oldAccounts.size}个)",
                baseUsername = "",
                suffixPattern = "",
                password = oldAccounts.firstOrNull()?.password ?: "",
                remark = "从旧版本迁移",
                isEnabled = true
            )
            val migrated = listOf(group)
            saveAccountGroups(migrated)
            return migrated
        }
        return emptyList()
    }

    fun saveAccountGroups(groups: List<AccountGroup>) {
        val json = gson.toJson(groups)
        prefs.edit().putString(Constants.PREF_ACCOUNT_GROUPS, json).apply()
    }

    fun addAccountGroup(group: AccountGroup) {
        val groups = getAccountGroups().toMutableList()
        groups.add(group)
        saveAccountGroups(groups)
    }

    fun removeAccountGroup(groupId: Long) {
        val groups = getAccountGroups().filter { it.id != groupId }
        saveAccountGroups(groups)
    }

    fun updateAccountGroup(group: AccountGroup) {
        val groups = getAccountGroups().toMutableList()
        val index = groups.indexOfFirst { it.id == group.id }
        if (index >= 0) {
            groups[index] = group
            saveAccountGroups(groups)
        }
    }

    /** 所有启用的账号组展开为完整账号列表 */
    fun getEnabledAccounts(): List<Account> {
        return getAccountGroups()
            .filter { it.isEnabled }
            .flatMap { it.generateAccounts() }
    }
    
    /**
     * 获取执行顺序配置
     */
    fun getRunOrder(): String {
        return prefs.getString(Constants.PREF_RUN_ORDER, "daily_first") ?: "daily_first"
    }
    
    /**
     * 保存执行顺序配置
     * daily_first: 日常任务优先
     * activity_first: 活动任务优先
     * parallel: 并行执行（单账号下）
     */
    fun saveRunOrder(order: String) {
        prefs.edit().putString(Constants.PREF_RUN_ORDER, order).apply()
    }
    
    /**
     * 是否自动启动
     */
    fun isAutoStartEnabled(): Boolean {
        return prefs.getBoolean(Constants.PREF_AUTO_START, false)
    }
    
    /**
     * 设置自动启动
     */
    fun setAutoStart(enabled: Boolean) {
        prefs.edit().putBoolean(Constants.PREF_AUTO_START, enabled).apply()
    }
    
    /**
     * 是否启用通知
     */
    fun isNotificationEnabled(): Boolean {
        return prefs.getBoolean(Constants.PREF_NOTIFICATION, true)
    }
    
    /**
     * 设置通知开关
     */
    fun setNotification(enabled: Boolean) {
        prefs.edit().putBoolean(Constants.PREF_NOTIFICATION, enabled).apply()
    }
    
    /**
     * 是否启用邮箱通知（后续迭代）
     */
    fun isEmailNotifyEnabled(): Boolean {
        return prefs.getBoolean(Constants.PREF_EMAIL_NOTIFY, false)
    }
    
    /**
     * 设置邮箱通知开关（后续迭代）
     */
    fun setEmailNotify(enabled: Boolean) {
        prefs.edit().putBoolean(Constants.PREF_EMAIL_NOTIFY, enabled).apply()
    }
    
    /**
     * 是否循环运行
     */
    fun getLoopRun(): Boolean {
        return prefs.getBoolean(Constants.PREF_LOOP_RUN, true)
    }
    
    /**
     * 设置循环运行开关
     */
    fun saveLoopRun(enabled: Boolean) {
        prefs.edit().putBoolean(Constants.PREF_LOOP_RUN, enabled).apply()
    }
    
    /**
     * 获取循环间隔时间（秒）
     */
    fun getLoopInterval(): Int {
        return prefs.getInt(Constants.PREF_LOOP_INTERVAL, 60)
    }
    
    /**
     * 设置循环间隔时间（秒）
     */
    fun saveLoopInterval(seconds: Int) {
        prefs.edit().putInt(Constants.PREF_LOOP_INTERVAL, seconds).apply()
    }
    
    /**
     * 获取运行模式
     * @return MODE_FREE 或 MODE_MULTI_ACCOUNT
     */
    fun getRunMode(): String {
        val mode = prefs.getString(Constants.PREF_RUN_MODE, Constants.MODE_FREE) ?: Constants.MODE_FREE
        // 兼容旧版本的数字值
        return when (mode) {
            "0" -> Constants.MODE_FREE
            "1" -> Constants.MODE_MULTI_ACCOUNT
            else -> mode
        }
    }
    
    /**
     * 保存运行模式
     * @param mode MODE_FREE 或 MODE_MULTI_ACCOUNT
     */
    fun saveRunMode(mode: String) {
        prefs.edit().putString(Constants.PREF_RUN_MODE, mode).apply()
    }
    
    /**
     * 获取邮箱配置（后续迭代）
     */
    fun getEmailConfig(): EmailConfig? {
        val json = prefs.getString("email_config", null)
        if (json != null) {
            return gson.fromJson(json, EmailConfig::class.java)
        }
        return null
    }
    
    /**
     * 保存邮箱配置（后续迭代）
     */
    fun saveEmailConfig(config: EmailConfig) {
        val json = gson.toJson(config)
        prefs.edit().putString("email_config", json).apply()
    }

    // ==================== 收件邮箱（简化版） ====================

    private val PREF_EMAIL_RECEIVER = "email_receiver"

    fun getReceiverEmail(): String {
        return prefs.getString(PREF_EMAIL_RECEIVER, "363706943@qq.com") ?: "363706943@qq.com"
    }

    fun saveReceiverEmail(email: String) {
        prefs.edit().putString(PREF_EMAIL_RECEIVER, email.trim()).apply()
    }
    
    /**
     * 清除所有配置
     */
    fun clearAll() {
        prefs.edit().clear().apply()
    }
    
    /**
     * 导出配置为 JSON
     */
    fun exportConfig(): String {
        val configMap = mapOf(
            "daily_tasks" to getEnabledDailyTasks(),
            "activities" to getEnabledActivityTasks(),
            "accounts" to getAccounts(),
            "run_order" to getRunOrder(),
            "auto_start" to isAutoStartEnabled(),
            "notification" to isNotificationEnabled(),
            "email_notify" to isEmailNotifyEnabled()
        )
        return gson.toJson(configMap)
    }
    
    /**
     * 从 JSON 导入配置
     */
    fun importConfig(json: String): Boolean {
        try {
            val type = object : TypeToken<Map<String, Any>>() {}.type
            val configMap: Map<String, Any> = gson.fromJson(json, type)
            
            // 解析并保存各项配置
            // TODO: 实现详细解析逻辑
            
            return true
        } catch (e: Exception) {
            return false
        }
    }
}

/**
 * 邮箱配置（后续迭代）
 */
data class EmailConfig(
    val smtpHost: String,
    val smtpPort: Int,
    val senderEmail: String,
    val senderPassword: String,
    val receiverEmail: String,
    val enabled: Boolean = false
)