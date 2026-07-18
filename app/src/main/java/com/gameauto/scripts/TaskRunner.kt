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
    // runOnce 中
    // runOnce 中
    private suspend fun runOnce(config: TaskConfig) {
        service.updateStatus("准备游戏...")
        service.log("开始执行任务, 模式: ${config.mode}, 运行模式: ${config.runMode}")

        // ✅ 统一冷启动并登录第一个账号
        if (!prepareGame(config)) {
            service.log("游戏准备失败，任务终止")
            service.updateStatus("游戏未就绪")
            return
        }

        if (!isRunning.get()) {
            service.log("⚠️ 任务已被停止")
            service.updateStatus("已停止")
            return
        }

        val isMultiAccount = config.runMode == Constants.MODE_MULTI_ACCOUNT

        // ✅ 先执行第一个账号的任务（因为 prepareGame 已经登录了第一个账号）
        service.log("执行第一个账号的任务: ${config.accounts.firstOrNull()?.username}")
        service.updateStatus("运行中")
        homePage.goHome()
        executeTasksByMode(config)
        service.log("📋 日常任务ID列表: ${config.dailyTaskIds}")

        // ✅ 退出登录（切换到下一个账号准备）
        service.log("退出登录...")
        service.updateStatus("退出登录...")
        val settingsPage = homePage.enterSetting()
        settingsPage?.logout()

        if (isMultiAccount) {
            // ✅ 多账号模式：执行后续账号（从第二个开始）
            runMultiAccount(config)
        }

        service.log("任务执行完成")
    }

    /**
     * 循环运行
     */
    /**
     * 循环运行
     */
    /**
     * 循环运行
     */
    /**
     * 循环运行
     */
    private suspend fun runLoop(config: TaskConfig) {
        service.updateStatus("准备循环运行...")

        val needLogin = config.runMode == Constants.MODE_MULTI_ACCOUNT

        if (needLogin) {
            // ============================================================
            // 多账号循环挂机
            // ============================================================
            if (config.accounts.isEmpty()) {
                service.log("❌ 多号模式没有配置账号")
                service.updateStatus("没有配置账号")
                return
            }

            service.log("========== 开始多账号循环挂机 ==========")
            service.log("共 ${config.accounts.size} 个账号，轮次间隔 ${config.loopIntervalSeconds} 秒")

            while (isRunning.get() && isLoopRunning.get() && globalLoopRunning.get()) {
                val currentLoop = loopCount.incrementAndGet()
                service.log("========== 第 ${currentLoop} 轮 ==========")

                // ✅ 冷启动游戏并登录第一个账号
                if (!prepareGame(config)) {
                    service.log("❌ 游戏准备失败")
                    break
                }

                // ✅ 执行第一个账号的任务
                service.log("执行第一个账号的任务: ${config.accounts.firstOrNull()?.username}")
                homePage.goHome()
                executeTasksByMode(config)

                // ✅ 退出登录
                service.log("退出登录...")
                val settingsPage = homePage.enterSetting()
                settingsPage?.logout()

                // ✅ 执行后续账号
                runMultiAccount(config)

                if (!isLoopRunning.get() || !globalLoopRunning.get() || !isRunning.get()) {
                    service.log("循环已停止")
                    break
                }

                service.log("第 ${currentLoop} 轮完成，等待 ${config.loopIntervalSeconds} 秒后开始下一轮...")
                service.updateStatus("等待下一轮 (${config.loopIntervalSeconds}秒)")
                delay(config.loopIntervalSeconds * 1000L)
            }

            service.log("多账号循环运行结束，共执行 ${loopCount.get()} 轮")

        } else {
            // ============================================================
            // 单账号循环挂机
            // ============================================================
            service.log("========== 开始单账号循环挂机 ==========")
            service.log("循环间隔 ${config.loopIntervalSeconds} 秒")

            while (isRunning.get() && isLoopRunning.get() && globalLoopRunning.get()) {
                val currentLoop = loopCount.incrementAndGet()
                service.log("开始第 ${currentLoop} 次循环执行")

                // ✅ 冷启动并登录
                if (!prepareGame(config)) {
                    service.log("❌ 游戏准备失败")
                    break
                }

                // 执行任务
                homePage.goHome()
                executeTasksByMode(config)

                // 退出登录
                service.log("退出登录...")
                val settingsPage = homePage.enterSetting()
                settingsPage?.logout()

                if (!isLoopRunning.get() || !globalLoopRunning.get() || !isRunning.get()) {
                    service.log("循环已停止")
                    break
                }

                service.updateStatus("等待下次循环 (${config.loopIntervalSeconds}秒)")
                service.log("等待 ${config.loopIntervalSeconds} 秒后开始下一次循环...")
                delay(config.loopIntervalSeconds * 1000L)
            }

            service.log("单账号循环运行结束，共执行 ${loopCount.get()} 次")
        }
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
     * @param config 任务配置
     * @param autoLogin 是否自动执行登录（默认 true）
     * @return 是否准备成功
     */
    private suspend fun prepareGame(
        needLogin: Boolean = true,
        config: TaskConfig? = null,
        autoLogin: Boolean = true
    ): Boolean {
        service.log("检查游戏状态...")

        // 1. 检查游戏是否已安装
        if (!service.isGameInstalled()) {
            service.log("❌ 游戏未安装: ${Constants.GAME_PACKAGE_NAME}")
            service.showToast("游戏未安装，请先安装游戏")
            return false
        }

        // 2. 检查游戏是否在运行
        val loginRegion = ImageUtils.Region.fromPixels(350, 150, 370, 330)

        if (service.isGameRunning()) {
            if (needLogin) {
                service.log("游戏正在运行，重启游戏...")
                service.updateStatus("重启游戏...")
                if (!service.restartGame(searchRegion = loginRegion)) {
                    service.log("❌ 重启游戏失败")
                    service.showToast("重启游戏失败")
                    return false
                }
                service.log("✅ 游戏重启成功")
            } else {
                service.log("游戏正在运行，继续使用...")
            }
        } else {
            service.log("游戏未运行，启动游戏...")
            service.updateStatus("启动游戏...")
            if (!service.launchGame()) {
                service.log("❌ 启动游戏失败")
                service.showToast("启动游戏失败")
                return false
            }
            // ✅ 等待游戏就绪（图像识别登录页）
            if (!service.waitForGameReady(searchRegion = loginRegion)) {
                service.log("❌ 等待游戏就绪超时")
                service.showToast("游戏启动超时")
                return false
            }
            service.log("冷启动：切换前台以触发无障碍树初始化...")
            service.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_HOME)
            delay(800)
            service.launchGame()
            delay(1500)
            service.log("✅ 游戏启动成功")
        }

        // 3. 根据模式决定是否登录
        service.log("检查是否需要登录: needLogin=$needLogin, autoLogin=$autoLogin")

        if (needLogin && autoLogin) {
            // ============================================================
            // 多号模式 + 自动登录
            // ============================================================
            service.log("进入登录分支（自动登录）")
            service.log("等待节点树就绪...")
            if (!service.waitForNodeTreeReady(15000)) {
                service.log("⚠️ 节点树等待超时，尝试继续...")
            }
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

        } else if (needLogin && !autoLogin) {
            // ============================================================
            // ✅ 多号模式 + 不自动登录：等待登录页就绪
            // ============================================================
            service.log("进入登录分支（不自动登录，等待脚本控制）")

            // ✅ 关键修复：等待登录页出现（图像识别）
            service.log("等待登录页出现...")
            if (!service.waitForGameReady(searchRegion = loginRegion, maxWaitMs = 30000)) {
                service.log("⚠️ 等待登录页超时，尝试继续...")
                // 不返回 false，给 executeSingleAccount 一个机会
            } else {
                service.log("✅ 已检测到登录页")
            }

            // 等待节点树就绪
            service.log("等待节点树就绪...")
            if (!service.waitForNodeTreeReady(15000)) {
                service.log("⚠️ 节点树等待超时，尝试继续...")
            }
            service.log("✅ 游戏已在登录页，等待登录")

        } else {
            // ============================================================
            // 自由模式
            // ============================================================
            service.updateStatus("等待进入游戏...")
            service.log("自由模式：请手动登录并进入游戏主界面")
            service.showToast("请手动登录并进入游戏")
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

        // 5. 等待进入游戏主界面
        service.updateStatus("等待进入游戏...")
        service.log("等待进入游戏主界面...")
        var homeReady = false
        for (i in 1..30) {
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


    /**
     * 执行所有账号（逐个登录、执行、退出）
     */
    /**
     * 执行所有账号（逐个登录、执行、退出，不重启游戏）
     */
    /**
     * 执行所有账号（第一个已由 prepareGame 登录，从第二个开始切换）
     */
    private suspend fun runMultiAccount(config: TaskConfig) {
        val enabledAccounts = config.accounts.filter { it.username.isNotEmpty() }

        if (enabledAccounts.isEmpty()) {
            service.log("❌ 没有可用的账号")
            return
        }

        service.log("开始执行 ${enabledAccounts.size} 个账号")
        service.log("第一个账号 ${enabledAccounts[0].username} 已由 prepareGame 登录")

        // ✅ 从索引 1 开始（跳过第一个账号）
        for (index in 1 until enabledAccounts.size) {
            val account = enabledAccounts[index]

            if (!isRunning.get()) {
                service.log("⚠️ 用户停止任务")
                break
            }

            service.log("========== 执行账号 ${index + 1}/${enabledAccounts.size}: ${account.username} ==========")
            service.updateStatus("账号 ${index + 1}/${enabledAccounts.size}: ${account.username}")

            // ✅ 每个账号完整流程：登录 → 执行 → 退出
            val success = executeSingleAccount(account, config)

            service.log("账号 ${account.username} 执行${if (success) "成功 ✅" else "失败 ❌"}")

            // ✅ 每个账号执行完后等待（账号间间隔）
            if (index < enabledAccounts.size - 1) {
                val waitTime = config.loopIntervalSeconds
                service.log("等待 ${waitTime} 秒后切换到下一个账号...")
                service.updateStatus("等待切换到下一个账号 (${waitTime}秒)")
                delay(waitTime * 1000L)
            }
        }

        service.log("多账号任务执行完成")
    }


    /**
     * 执行单个账号（登录 → 执行任务 → 退出登录）
     * 适用于多账号模式下的每个账号
     */
    private suspend fun executeSingleAccount(
        account: AccountInfo,
        config: TaskConfig
    ): Boolean {
        return try {
            // 1. 登录当前账号
            service.log("登录账号: ${account.username}")
            service.updateStatus("登录 ${account.username}...")
            if (!loginPage.login(account.username, account.password)) {
                service.log("❌ 登录失败")
                return false
            }

            // 2. 等待进入首页
            service.log("等待进入首页...")
            if (!homePage.goHome()) {
                service.log("⚠️ 进入首页超时，尝试继续")
            }

            // 3. 执行任务
            service.log("执行任务...")
            executeTasksByMode(config)

            // 4. 退出登录
            service.log("退出登录 ${account.username}...")
            service.updateStatus("退出登录 ${account.username}...")

            val settingsPage = homePage.enterSetting()
            if (settingsPage != null) {
                settingsPage.logout()
                service.log("✅ 退出登录成功")
            } else {
                service.log("⚠️ 进入设置页面失败，尝试重启游戏")
                // 兜底：重启游戏
                service.restartGame()
                // 等待登录页
                service.waitForGameReady()
            }

            service.log("✅ 账号 ${account.username} 执行完成")
            true

        } catch (e: Exception) {
            service.log("❌ 账号执行异常: ${e.message}")
            false
        }
    }


    /**
     * 准备游戏环境
     *
     * 自动处理逻辑：
     * 1. 检查游戏是否安装 → 未安装则提示并终止
     * 2. 检查游戏是否在运行 → 在运行则重启（确保从登录页开始）
     * 3. 未运行则直接启动
     * 4. 自动登录第一个账号（所有模式统一）
     *
     * @param config 任务配置
     * @return 是否准备成功
     */
    private suspend fun prepareGame(config: TaskConfig? = null): Boolean {
        service.log("检查游戏状态...")

        // 1. 检查游戏是否已安装
        if (!service.isGameInstalled()) {
            service.log("❌ 游戏未安装: ${Constants.GAME_PACKAGE_NAME}")
            service.showToast("游戏未安装，请先安装游戏")
            return false
        }

        // 2. 检查游戏是否在运行，强制冷启动
        val loginRegion = ImageUtils.Region.fromPixels(350, 150, 370, 330)

        if (service.isGameRunning()) {
            service.log("游戏正在运行，重启游戏（冷启动）...")
            service.updateStatus("重启游戏...")
            if (!service.restartGame(searchRegion = loginRegion)) {
                service.log("❌ 重启游戏失败")
                service.showToast("重启游戏失败")
                return false
            }
            service.log("✅ 游戏重启成功")
        } else {
            service.log("游戏未运行，启动游戏...")
            service.updateStatus("启动游戏...")
            if (!service.launchGame()) {
                service.log("❌ 启动游戏失败")
                service.showToast("启动游戏失败")
                return false
            }
            // 等待游戏就绪（图像识别登录页）
            if (!service.waitForGameReady(searchRegion = loginRegion)) {
                service.log("❌ 等待游戏就绪超时")
                service.showToast("游戏启动超时")
                return false
            }
            service.log("冷启动：切换前台以触发无障碍树初始化...")
            service.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_HOME)
            delay(800)
            service.launchGame()
            delay(1500)
            service.log("✅ 游戏启动成功")
        }

        // 3. 等待节点树就绪
        service.log("等待节点树就绪...")
        if (!service.waitForNodeTreeReady(15000)) {
            service.log("⚠️ 节点树等待超时，尝试继续...")
        }

        // 4. 自动登录第一个账号
        val account = config?.accounts?.firstOrNull()
        if (account == null) {
            service.log("❌ 没有配置账号")
            service.showToast("请先在账号管理中配置账号")
            return false
        }

        service.log("自动登录账号: ${account.username}")
        service.updateStatus("登录 ${account.username}...")
        if (!loginPage.login(account.username, account.password)) {
            service.log("❌ 登录失败")
            service.showToast("登录失败，请检查账号密码")
            return false
        }
        service.log("✅ 登录成功")

        // 5. 等待进入首页
        service.updateStatus("等待进入游戏...")
        service.log("等待进入游戏主界面...")

        var homeReady = false
        for (i in 1..30) {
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