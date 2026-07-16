package com.gameauto.scripts

import com.gameauto.pages.HomePage
import com.gameauto.pages.LoginPage
import com.gameauto.service.GameAccessibilityService
import com.gameauto.service.AccountInfo
import com.gameauto.Constants
import com.gameauto.utils.ImageUtils
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

/**
 * 脚本调度器
 * 
 * 职责：
 * 1. 接收 UI 的任务配置
 * 2. 根据运行模式（日常任务 / 副本挑战）选择对应的脚本
 * 3. 协调各脚本执行
 * 4. 管理执行状态（暂停、继续、停止）
 * 
 * 调用流程：
 * MainActivity → GameAccessibilityService → TaskRunner → DailyTasksScript/ActivityScript/DungeonScript
 */
class TaskRunner(private val service: GameAccessibilityService) {
    
    companion object {
        // 全局循环状态（用于从外部停止循环）
        private val globalLoopRunning = AtomicBoolean(false)
        private var currentRunner: TaskRunner? = null
        
        /**
         * 停止循环运行（静态方法，供外部调用）
         */
        fun stopLoop() {
            globalLoopRunning.set(false)
            currentRunner?.stopLoopInternal()
        }
        
        /**
         * 获取当前循环状态
         */
        fun isLoopRunning(): Boolean = globalLoopRunning.get()
    }
    
    // 脚本实例
    private val loginPage = LoginPage(service)
    private val dailyTasksScript = DailyTasksScript(service)
    private val activityScript = ActivityScript(service)
    private val dungeonScript = DungeonScript(service)
    private val homePage = HomePage(service)
    
    // 执行状态
    private val isRunning = AtomicBoolean(false)
    private val isPaused = AtomicBoolean(false)
    private val isLoopRunning = AtomicBoolean(false)     // 是否正在循环运行
    private val loopCount = AtomicInteger(0)             // 循环次数计数
    private val currentJob = AtomicReference<Job?>(null)
    
    // 暂停/继续通道
    private val pauseChannel = Channel<Boolean>()
    
    /**
     * 运行模式
     */
    enum class RunMode {
        DAILY_ACTIVITY,   // 日常任务 + 活动奖励（可同时运行）
        DUNGEON           // 副本挑战（独立运行）
    }
    
    /**
     * 任务配置
     */
    data class TaskConfig(
        val mode: RunMode,
        val runMode: String = Constants.MODE_FREE,        // 运行模式：自由模式/多号模式
        val dailyTaskIds: List<String> = emptyList(),       // 日常任务ID列表
        val activityIds: List<String> = emptyList(),        // 活动ID列表
        val activityOptions: Map<String, List<String>> = emptyMap(), // 活动子选项
        val dungeonConfigs: Map<String, Int> = emptyMap(),  // 副本配置（ID + 次数）
        val accounts: List<AccountInfo> = emptyList(), // 多账号列表
        // 循环运行配置
        val isLoop: Boolean = false,                        // 是否循环运行
        val loopIntervalSeconds: Int = 300                  // 循环间隔时间（秒），默认5分钟
    )
    
    /**
     * 执行任务配置
     */
    fun run(config: TaskConfig) {
        if (isRunning.get()) {
            service.log("脚本已在运行中")
            return
        }
        
        isRunning.set(true)
        isPaused.set(false)
        isLoopRunning.set(config.isLoop)
        globalLoopRunning.set(config.isLoop)  // 设置全局循环状态
        loopCount.set(0)
        currentRunner = this  // 设置当前 runner 引用
        
        currentJob.set(GlobalScope.launch(Dispatchers.IO) {
            try {
                if (config.isLoop) {
                    // 循环运行模式
                    runLoop(config)
                } else {
                    // 单次运行模式
                    runOnce(config)
                }
                
            } catch (e: CancellationException) {
                service.log("任务被取消")
            } catch (e: Exception) {
                service.log("任务执行异常: ${e.message}")
            } finally {
                isRunning.set(false)
                isLoopRunning.set(false)
                globalLoopRunning.set(false)
                currentJob.set(null)
                currentRunner = null
                service.updateStatus("已停止")
            }
        })
    }
    
    /**
     * 单次运行
     */
    private suspend fun runOnce(config: TaskConfig) {
        service.updateStatus("准备游戏...")
        service.log("开始执行任务, 模式: ${config.mode}, 运行模式: ${config.runMode}")

        // 根据运行模式决定是否自动登录
        val needLogin = config.runMode == Constants.MODE_MULTI_ACCOUNT
        service.log("运行模式: ${config.runMode}, 需要登录: $needLogin, MODE_MULTI_ACCOUNT: ${Constants.MODE_MULTI_ACCOUNT}")

        // 准备游戏（自动处理启动/重启）
        if (!prepareGame(needLogin, config)) {
            service.log("游戏准备失败，任务终止")
            service.updateStatus("游戏未就绪")
            return
        }

        service.updateStatus("运行中")

        // 确保在首页
        homePage.goHome()

        executeTasksByMode(config)

        service.log("任务执行完成")
    }
    
    /**
     * 循环运行
     */
    /**
     * 循环运行
     */
    private suspend fun runLoop(config: TaskConfig) {
        service.updateStatus("准备游戏...")

        val needLogin = config.runMode == Constants.MODE_MULTI_ACCOUNT

        // ✅ 多号模式：循环执行多账号挂机
        if (needLogin) {
            if (config.accounts.isEmpty()) {
                service.log("❌ 多号模式没有配置账号")
                service.updateStatus("没有配置账号")
                return
            }

            while (isRunning.get() && isLoopRunning.get() && globalLoopRunning.get()) {
                val currentLoop = loopCount.incrementAndGet()
                service.log("开始第 ${currentLoop} 次循环执行")
                runMultiAccount(config)

                if (!isLoopRunning.get() || !globalLoopRunning.get() || !isRunning.get()) {
                    break
                }
                service.log("等待 ${config.loopIntervalSeconds} 秒后开始下一次循环...")
                delay(config.loopIntervalSeconds * 1000L)
            }
            service.log("循环运行结束，共执行 ${loopCount.get()} 次")
            return
        }

        // ✅ 自由模式：循环执行单账号
        if (!prepareGame(false, config)) {
            service.log("游戏准备失败，任务终止")
            service.updateStatus("游戏未就绪")
            return
        }

        service.updateStatus("循环运行")
        while (isRunning.get() && isLoopRunning.get() && globalLoopRunning.get()) {
            val currentLoop = loopCount.incrementAndGet()
            service.log("开始第 ${currentLoop} 次循环执行")
            homePage.goHome()
            executeTasksByMode(config)
            service.log("第 ${currentLoop} 次循环执行完成")

            if (!isLoopRunning.get() || !globalLoopRunning.get() || !isRunning.get()) {
                service.log("循环已停止")
                break
            }

            service.updateStatus("等待下次循环 (${config.loopIntervalSeconds}秒)")
            service.log("等待 ${config.loopIntervalSeconds} 秒后开始下一次循环")
            try {
                delay(config.loopIntervalSeconds * 1000L)
            } catch (e: CancellationException) {
                service.log("等待被中断，停止循环")
                break
            }
        }
        service.log("循环运行结束，共执行 ${loopCount.get()} 次")
    }
    
    /**
     * 准备游戏环境
     * 
     * 自动处理逻辑：
     * 1. 检查游戏是否安装 → 未安装则提示并终止
     * 2. 检查游戏是否在运行 → 在运行则重启（确保从登录页开始）
     * 3. 未运行则直接启动
     * 
     * @param needLogin 是否需要自动登录（多号模式需要，自由模式不需要）
     * @return 是否准备成功
     */
    private suspend fun prepareGame(needLogin: Boolean = true, config: TaskConfig? = null): Boolean {
        service.log("检查游戏状态...")
        
        // 1. 检查游戏是否已安装
        if (!service.isGameInstalled()) {
            service.log("❌ 游戏未安装: ${Constants.GAME_PACKAGE_NAME}")
            service.showToast("游戏未安装，请先安装游戏")
            return false
        }
        
        // 2. 检查游戏是否在运行
        // 登录页检测区域：Region(350, 150, 370, 330)，区域搜索 login_page.png
        val loginRegion = ImageUtils.Region.fromPixels(350, 150, 370, 330)
        
        if (service.isGameRunning()) {
            if (needLogin) {
                // 多号模式：需要重启以确保从登录页开始
                service.log("游戏正在运行，重启游戏...")
                service.updateStatus("重启游戏...")
                
                if (!service.restartGame(searchRegion = loginRegion)) {
                    service.log("❌ 重启游戏失败")
                    service.showToast("重启游戏失败")
                    return false
                }
                
                service.log("✅ 游戏重启成功")
            } else {
                // 自由模式：游戏已在运行，直接使用
                service.log("游戏正在运行，继续使用...")
            }
        } else {
            // 游戏未运行，直接启动
            service.log("游戏未运行，启动游戏...")
            service.updateStatus("启动游戏...")
            
            if (!service.launchGame()) {
                service.log("❌ 启动游戏失败")
                service.showToast("启动游戏失败")
                return false
            }

            // 等待游戏就绪（区域搜索登录页面）
            if (!service.waitForGameReady(searchRegion = loginRegion)) {
                service.log("❌ 等待游戏就绪超时")
                service.showToast("游戏启动超时")
                return false
            }
            
            // 🔑 冷启动关键修复：Home+Back 强制无障碍服务重新扫描游戏窗口
            // 冷启动时无障碍树 childCount=0，通过切换前台触发重新扫描
            service.log("冷启动：切换前台以触发无障碍树初始化...")
            service.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_HOME)
            delay(800)
            service.launchGame()  // 将游戏带回前台
            delay(1500)  // 等待游戏回到前台
            
            service.log("✅ 游戏启动成功")
        }
        
        // 3. 根据模式决定是否登录
        service.log("检查是否需要登录: needLogin=$needLogin")
        if (needLogin) {
            service.log("进入登录分支")
            
            // 等待无障碍节点树就绪（Home+Back后节点树应该已刷新）
            service.log("等待节点树就绪...")
            if (!service.waitForNodeTreeReady(15000)) {
                service.log("⚠️ 节点树等待超时，尝试继续...")
            }
            
            // 执行登录
            service.updateStatus("执行登录...")
            service.log("开始登录流程...")
            val username = config?.accounts?.firstOrNull()?.username ?: ""
            val password = config?.accounts?.firstOrNull()?.password ?: ""
            service.log("账号: $username, 密码: ${if (password.isNotEmpty()) "***" else "空"}")
            if (!loginPage.login(username, password)) {
                service.log("❌ 登录失败")
                service.showToast("登录失败，请检查账号密码")
                return false
            }
            service.log("✅ 登录成功")
        } else {
            // 自由模式：等待用户手动登录后进入游戏
            service.updateStatus("等待进入游戏...")
            service.log("自由模式：请手动登录并进入游戏主界面")
            service.showToast("请手动登录并进入游戏")
            
            // 等待进入游戏主界面（最多等待60秒）
            var waited = 0
            val maxWait = 60000
            val checkInterval = 2000
            
            while (waited < maxWait && isRunning.get()) {
                if (homePage.isCurrentPage()) {
                    service.log("✅ 已检测到游戏主界面")
                    break
                }
                delay(checkInterval.toLong())
                waited += checkInterval
                service.updateStatus("等待进入游戏... (${waited/1000}s)")
            }
            
            if (waited >= maxWait) {
                service.log("❌ 等待进入游戏超时")
                service.showToast("等待超时，请确保已进入游戏")
                return false
            }
        }
        
        // 5. 等待进入游戏
        service.updateStatus("等待进入游戏...")
        service.log("等待进入游戏主界面...")
        
        // 等待首页出现
        var homeReady = false
        for (i in 1..30) {  // 最多等待30秒
            delay(1000)
            if (homePage.isCurrentPage()) {
                homeReady = true
                break
            }
        }
        
        if (!homeReady) {
            service.log("⚠️ 等待首页超时，尝试继续")
        } else {
            service.log("✅ 已进入游戏主界面")
        }
        
        service.log("✅ 游戏准备就绪")
        return true
    }
    
    /**
     * 根据模式执行任务
     */
    private suspend fun executeTasksByMode(config: TaskConfig) {
        when (config.mode) {
            RunMode.DAILY_ACTIVITY -> {
                // 执行日常任务
                if (config.dailyTaskIds.isNotEmpty()) {
                    service.log("执行日常任务: ${config.dailyTaskIds}")
                    val dailyResults = dailyTasksScript.runTasks(config.dailyTaskIds)
                    service.log("日常任务结果: $dailyResults")
                }
                
                // 执行活动奖励
                if (config.activityIds.isNotEmpty()) {
                    service.log("执行活动奖励: ${config.activityIds}")
                    val activityResults = activityScript.runActivities(
                        config.activityIds,
                        config.activityOptions
                    )
                    service.log("活动奖励结果: $activityResults")
                }
            }
            
            RunMode.DUNGEON -> {
                // 执行副本挑战
                if (config.dungeonConfigs.isNotEmpty()) {
                    service.log("执行副本挑战: ${config.dungeonConfigs}")
                    val dungeonResults = dungeonScript.runDungeons(config.dungeonConfigs)
                    service.log("副本挑战结果: $dungeonResults")
                }
            }
        }
    }
    
    /**
     * 暂停执行
     */
    fun pause() {
        if (!isRunning.get()) return
        isPaused.set(true)
        service.log("暂停执行")
    }
    
    /**
     * 继续执行
     */
    fun resume() {
        if (!isRunning.get()) return
        isPaused.set(false)
        service.log("继续执行")
    }
    
    /**
     * 停止执行
     */
    fun stop() {
        isRunning.set(false)
        isPaused.set(false)
        isLoopRunning.set(false)
        globalLoopRunning.set(false)
        
        currentJob.get()?.cancel()
        currentJob.set(null)
        
        service.log("停止执行")
    }
    
    /**
     * 停止循环运行（内部方法，不停止当前任务）
     */
    internal fun stopLoopInternal() {
        isLoopRunning.set(false)
        service.log("停止循环运行，当前任务继续执行")
    }


// ==================== ✅ 在这里添加多账号相关方法 ====================

    /**
     * 执行多账号循环挂机
     */
    private suspend fun runMultiAccount(config: TaskConfig) {
        service.log("========== 开始多账号挂机 ==========")
        service.updateStatus("多账号挂机中...")

        val enabledAccounts = config.accounts.filter { it.username.isNotEmpty() }

        if (enabledAccounts.isEmpty()) {
            service.log("❌ 没有可用的账号")
            return
        }

        service.log("共 ${enabledAccounts.size} 个账号待执行")

        val results = mutableMapOf<String, Boolean>()

        for ((index, account) in enabledAccounts.withIndex()) {
            // 检查是否被停止
            if (!isRunning.get()) {
                service.log("任务被停止")
                break
            }

            service.log("========== 执行第 ${index + 1}/${enabledAccounts.size} 个账号: ${account.username} ==========")
            service.updateStatus("账号 ${index + 1}/${enabledAccounts.size}: ${account.username}")

            // 执行单个账号的任务
            val success = executeSingleAccount(account, config)
            results[account.username] = success

            service.log("账号 ${account.username} 执行${if (success) "成功 ✅" else "失败 ❌"}")

            // 账号间间隔（避免被检测为脚本）
            if (index < enabledAccounts.size - 1) {
                service.log("等待 ${config.loopIntervalSeconds} 秒后切换下一个账号...")
                delay(config.loopIntervalSeconds * 1000L)
            }
        }

        service.log("========== 多账号挂机完成 ==========")
        service.log("结果: $results")
    }

    /**
     * 执行单个账号的任务
     */
    private suspend fun executeSingleAccount(account: AccountInfo, config: TaskConfig): Boolean {
        return try {
            // 1. 重启游戏（回到登录页）
            service.log("重启游戏...")
            service.updateStatus("重启游戏...")
            if (!restartGameForLogin()) {
                service.log("❌ 重启游戏失败")
                return false
            }

            // 2. 登录当前账号
            service.log("登录账号: ${account.username}")
            service.updateStatus("登录 ${account.username}...")
            if (!loginPage.login(account.username, account.password)) {
                service.log("❌ 登录失败")
                return false
            }

            // 3. 等待进入首页
            service.log("等待进入首页...")
            if (!homePage.goHome()) {
                service.log("⚠️ 进入首页超时，尝试继续")
            }

            // 4. 执行任务
            service.log("执行任务...")
            executeTasksByMode(config)

            // 5. 退出登录（切换到下一个账号准备）
            service.log("退出登录 ${account.username}...")
            service.updateStatus("退出登录 ${account.username}...")

            val settingsPage = homePage.enterSetting()
            if (settingsPage != null) {
                settingsPage.logout()
                service.log("✅ 退出登录成功")
            } else {
                service.log("⚠️ 进入设置页面失败，尝试返回登录页")
                restartGameForLogin()
            }

            service.log("✅ 账号 ${account.username} 执行完成")
            true

        } catch (e: Exception) {
            service.log("❌ 账号执行异常: ${e.message}")
            false
        }
    }

    /**
     * 重启游戏到登录页
     */
    private suspend fun restartGameForLogin(): Boolean {
        return service.restartGame()
    }

    
    /**
     * 是否正在运行
     */
    fun isRunning(): Boolean = isRunning.get()
    
    /**
     * 是否暂停
     */
    fun isPaused(): Boolean = isPaused.get()
    
    /**
     * 等待暂停恢复（供脚本内部调用）
     */
    suspend fun waitIfPaused() {
        while (isPaused.get()) {
            delay(500)
        }
    }
}