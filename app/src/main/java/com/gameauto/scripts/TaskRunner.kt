package com.gameauto.scripts

import com.gameauto.ConfigManager
import com.gameauto.Constants
import com.gameauto.pages.BasePage
import com.gameauto.service.GameAccessibilityService
import com.gameauto.utils.AccountReport
import com.gameauto.utils.EmailReport
import com.gameauto.utils.EmailSender
import com.gameauto.utils.TaskResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.CoroutineContext
import com.gameauto.pages.HomePage
import com.gameauto.pages.LoginPage
import com.gameauto.service.AccountInfo
import com.gameauto.utils.ImageUtils
import kotlinx.coroutines.channels.Channel
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.Job
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.delay

class TaskRunner(private val service: GameAccessibilityService) {

    companion object {
        private val globalLoopRunning = AtomicBoolean(false)
        private var currentRunner: TaskRunner? = null
        fun isLoopRunning(): Boolean = globalLoopRunning.get()
        
        fun getCurrentRunner(): TaskRunner? = currentRunner

        fun stopCurrentRunner() {
            val runner = currentRunner
            if (runner != null) {
                runner.stop()
            }
            // 强制清空所有静态状态
            currentRunner = null
            globalLoopRunning.set(false)
        }
    }

    private suspend fun safeDelay(ms: Long) {
        val start = System.currentTimeMillis()
        while (System.currentTimeMillis() - start < ms) {
            // 检查停止标志：只有 isRunning 为 false 才需要停止
            // isLoopRunning 和 globalLoopRunning 只控制循环模式，不影响单次运行
            if (!isRunning.get()) {
                throw CancellationException("用户停止")
            }
            // 检查暂停状态
            while (isPaused.get()) {
                if (!isRunning.get()) {
                    throw CancellationException("用户停止")
                }
                delay(100)
            }
            try {
                // 使用 withTimeoutOrNull 让 delay 能更快响应取消
                withTimeoutOrNull(100) {
                    delay(100)
                }
            } catch (e: CancellationException) {
                // 只要收到取消异常，直接抛出
                throw e
            }
        }
    }

    private val loginPage = LoginPage(service)
    private val dailyTasksScript = DailyTasksScript(service)
    private val activityScript = ActivityScript(service)
    private val dungeonScript = DungeonScript(service)
    private val homePage = HomePage(service)

    private val isRunning = AtomicBoolean(false)
    private val isPaused = AtomicBoolean(false)
    private val isLoopRunning = AtomicBoolean(false)
    private val loopCount = AtomicInteger(0)
    private val currentJob = AtomicReference<Job?>(null)
    private val pauseChannel = Channel<Boolean>()

    // ====== 邮件报告收集 ======
    private val accountReports = mutableListOf<AccountReport>()
    private var runStartTime = 0L
    private var runConfig: TaskConfig? = null
    private var currentAccountName = ""
    private var currentAccountStart = 0L
    // ✅ 按 日常/活动/副本 分类收集
    private val currentDailyTasks = mutableMapOf<String, TaskResult>()
    private val currentActivityTasks = mutableMapOf<String, TaskResult>()
    private val currentDungeonTasks = mutableMapOf<String, TaskResult>()
    // 是否正常完成（不包括用户手动停止）
    private var completedNormally = false
    // ★ 邮件通知开关 — 关闭时跳过所有报告收集以节省时间
    private var collectReports = false

    // 已移除互斥：日常/活动/副本都可同时配置，按 日常→活动→副本 顺序执行
    enum class RunMode { ALL }

    data class TaskConfig(
        val mode: RunMode,
        val runMode: String = Constants.MODE_FREE,
        val dailyTaskIds: List<String> = emptyList(),
        val activityIds: List<String> = emptyList(),
        val activityOptions: Map<String, List<String>> = emptyMap(),
        val dungeonConfigs: Map<String, Int> = emptyMap(),
        val accounts: List<AccountInfo> = emptyList(),
        val isLoop: Boolean = false,
        val loopIntervalSeconds: Int = 10
    )

    fun run(config: TaskConfig) {
        if (isRunning.get()) {
            service.log("脚本已在运行中")
            return
        }

        // 强制重置所有状态，确保干净启动
        isRunning.set(true)
        isPaused.set(false)
        isLoopRunning.set(config.isLoop)
        globalLoopRunning.set(config.isLoop)
        loopCount.set(0)
        currentRunner = this

        // ====== 初始化邮件报告 ======
        collectReports = ConfigManager.getInstance().isEmailNotifyEnabled()
        accountReports.clear()
        currentDailyTasks.clear()
        currentActivityTasks.clear()
        currentDungeonTasks.clear()
        runStartTime = System.currentTimeMillis()
        runConfig = config
        completedNormally = false
        if (!collectReports) {
            android.util.Log.d("TaskRunner", "邮件通知未开启，跳过报告收集")
        }

        currentJob.set(service.serviceScope.launch(Dispatchers.IO) {
            try {
                // 确保协程活跃性检查
                coroutineContext.ensureActive()

                if (config.isLoop) {
                    runLoop(config)
                } else {
                    runOnce(config)
                }
                service.log("✅ 任务执行完成")
                service.updateStatus("已完成")
                completedNormally = true
            } catch (e: CancellationException) {
                service.log("任务被用户取消")
                service.updateStatus("已停止")
                throw e
            } catch (e: Exception) {
                service.log("任务执行异常: ${e.message}")
                service.updateStatus("异常停止")
                completedNormally = true  // 异常停止也发送部分报告
            } finally {
                isRunning.set(false)
                isLoopRunning.set(false)
                globalLoopRunning.set(false)
                currentJob.set(null)
                if (currentRunner === this@TaskRunner) {
                    currentRunner = null
                }

                // ====== 发送邮件报告 ======
                if (completedNormally && collectReports) {
                    try {
                        flushCurrentAccount()
                        sendEmailReport()
                    } catch (e: Exception) {
                        android.util.Log.e("TaskRunner", "发送邮件报告异常: ${e.message}", e)
                    }
                }
            }
        })
    }

    private suspend fun runOnce(config: TaskConfig) {
        service.updateStatus("准备游戏...")
        service.log("开始执行任务, 模式: ${config.mode}, 运行模式: ${config.runMode}")

        // ★ 多号模式保底：无论游戏是否在运行，都强制 kill + 重启，确保干净冷启动
        if (config.runMode == Constants.MODE_MULTI_ACCOUNT) {
            service.log("🔄 多号模式：强制关闭游戏进程并重启（保底机制）")
            service.forceStopGame()
            delay(500)
            service.launchGame()
            delay(2000)
            service.log("✅ 游戏已重启，等待登录页就绪...")

            // 游戏刚重启过，prepareGame 里跳过 isGameRunning 检测
            val prepareSuccess = prepareGame(config = config, alreadyRestarted = true)
            if (!prepareSuccess) {
                service.log("游戏准备失败，任务终止")
                service.updateStatus("游戏未就绪")
                return
            }
        } else {
            // 根据运行模式决定准备方式
            val prepareSuccess = if (config.runMode == Constants.MODE_FREE) {
                prepareGameForFreeMode()
            } else {
                prepareGame(config = config)
            }

            if (!prepareSuccess) {
                service.log("游戏准备失败，任务终止")
                service.updateStatus("游戏未就绪")
                return
            }
        }

        if (!isRunning.get()) {
            service.log("⚠️ 任务已被停止")
            service.updateStatus("已停止")
            return
        }

        val isMultiAccount = config.runMode == Constants.MODE_MULTI_ACCOUNT

        // ====== 第一个账号报告收集开始 ======
        val firstAccountName = config.accounts.firstOrNull()?.username ?: "默认账号"
        startAccountReport(firstAccountName)

        service.log("执行第一个账号的任务: $firstAccountName")
        service.updateStatus("运行中")
        executeTasksByMode(config)
        service.log("📋 日常任务ID列表: ${config.dailyTaskIds}")

        // ====== 第一个账号报告收集结束 ======
        flushCurrentAccount()

        service.log("退出登录...")
        service.updateStatus("退出登录...")
        val settingsPage = homePage.enterSetting()
        settingsPage?.logout()

        if (isMultiAccount) {
            if (!isRunning.get()) {
                service.log("⚠️ 任务已被停止")
                return
            }
            runMultiAccount(config)
        }

        // ★ 自由模式：runOnce 完强制 kill 游戏进程，不管循环开关
        if (config.runMode == Constants.MODE_FREE) {
            service.log("自由模式执行完毕，关闭游戏进程...")
            service.forceStopGame()
            service.log("✅ 游戏进程已关闭")
        }

        service.log("✅ 单次任务执行完成")
    }

    private suspend fun runLoop(config: TaskConfig) {
        service.updateStatus("准备循环运行...")
        val needLogin = config.runMode == Constants.MODE_MULTI_ACCOUNT

        if (needLogin) {
            if (config.accounts.isEmpty()) {
                service.log("❌ 多号模式没有配置账号")
                service.updateStatus("没有配置账号")
                return
            }

            service.log("========== 开始多账号循环挂机 ==========")
            service.log("共 ${config.accounts.size} 个账号，轮次间隔 ${config.loopIntervalSeconds} 秒")

            while (isRunning.get() && isLoopRunning.get() && globalLoopRunning.get()) {
                coroutineContext.ensureActive()
                val currentLoop = loopCount.incrementAndGet()
                service.log("========== 第 ${currentLoop} 轮 ==========")

                // ★ 第一轮：强制 kill + 重启游戏，确保脚本从干净状态开始
                if (currentLoop == 1) {
                    service.log("🔄 多号模式循环：首轮强制关闭游戏进程并重启（保底机制）")
                    service.forceStopGame()
                    delay(500)
                    service.launchGame()
                    delay(2000)
                    service.log("✅ 游戏已重启")
                }

                if (!isRunning.get() || !isLoopRunning.get() || !globalLoopRunning.get()) {
                    service.log("循环已停止，退出")
                    break
                }

                if (!prepareGame(config = config, alreadyRestarted = currentLoop == 1)) {
                    service.log("❌ 游戏准备失败")
                    break
                }

                if (!isRunning.get() || !isLoopRunning.get() || !globalLoopRunning.get()) {
                    service.log("循环已停止，退出")
                    break
                }

                service.log("执行第一个账号的任务: ${config.accounts.firstOrNull()?.username}")
                val firstAcctLoop = config.accounts.firstOrNull()?.username ?: "默认账号"
                startAccountReport(firstAcctLoop)
                executeTasksByMode(config)
                flushCurrentAccount()

                if (!isRunning.get() || !isLoopRunning.get() || !globalLoopRunning.get()) {
                    service.log("循环已停止，退出")
                    break
                }

                service.log("退出登录...")
                val settingsPage = homePage.enterSetting()
                settingsPage?.logout()

                if (!isRunning.get() || !isLoopRunning.get() || !globalLoopRunning.get()) {
                    service.log("循环已停止，退出")
                    break
                }

                runMultiAccount(config)

                if (!isLoopRunning.get() || !globalLoopRunning.get() || !isRunning.get()) {
                    service.log("循环已停止")
                    break
                }

                service.log("第 ${currentLoop} 轮完成，等待 ${config.loopIntervalSeconds} 秒后开始下一轮...")
                service.updateStatus("等待下一轮 (${config.loopIntervalSeconds}秒)")
                safeDelay(config.loopIntervalSeconds * 1000L)
            }

            service.log("多账号循环运行结束，共执行 ${loopCount.get()} 轮")

        } else {
            service.log("========== 开始循环挂机 ==========")
            service.log("运行模式: ${config.runMode}, 循环间隔 ${config.loopIntervalSeconds} 秒")

            while (isRunning.get() && isLoopRunning.get() && globalLoopRunning.get()) {
                coroutineContext.ensureActive()
                val currentLoop = loopCount.incrementAndGet()
                service.log("开始第 ${currentLoop} 次循环执行")

                if (!isRunning.get() || !isLoopRunning.get() || !globalLoopRunning.get()) {
                    service.log("循环已停止，退出")
                    break
                }

                // 根据运行模式决定准备方式
                val prepareSuccess = if (config.runMode == Constants.MODE_FREE) {
                    prepareGameForFreeMode()
                } else {
                    prepareGame(config = config)
                }

                if (!prepareSuccess) {
                    service.log("❌ 游戏准备失败")
                    break
                }

                if (!isRunning.get() || !isLoopRunning.get() || !globalLoopRunning.get()) {
                    service.log("循环已停止，退出")
                    break
                }

                // ====== 循环模式账号报告收集 ======
                val loopAccountName = config.accounts.firstOrNull()?.username
                    ?: "循环账号#$currentLoop"
                startAccountReport(loopAccountName)
                executeTasksByMode(config)
                flushCurrentAccount()

                if (!isRunning.get() || !isLoopRunning.get() || !globalLoopRunning.get()) {
                    service.log("循环已停止，退出")
                    break
                }

                service.log("退出登录...")
                val settingsPage = homePage.enterSetting()
                settingsPage?.logout()

                if (!isLoopRunning.get() || !globalLoopRunning.get() || !isRunning.get()) {
                    service.log("循环已停止")
                    break
                }

                service.updateStatus("等待下次循环 (${config.loopIntervalSeconds}秒)")
                service.log("等待 ${config.loopIntervalSeconds} 秒后开始下一次循环...")
                safeDelay(config.loopIntervalSeconds * 1000L)
            }

            service.log("循环运行结束，共执行 ${loopCount.get()} 次")
        }
    }

    /**
     * 自由模式：仅检查游戏是否在前台，不执行任何登录/重启操作
     * 用户需手动登录并进入游戏主界面
     */
    private suspend fun prepareGameForFreeMode(): Boolean {
        service.log("自由模式：检查游戏状态...")

        // 检查游戏是否安装
        if (!service.isGameInstalled()) {
            service.log("❌ 游戏未安装: ${Constants.GAME_PACKAGE_NAME}")
            service.showToast("游戏未安装，请先安装游戏")
            return false
        }

        // 如果游戏未运行，尝试启动
        if (!service.isGameRunning()) {
            service.log("游戏未运行，尝试启动...")
            service.updateStatus("启动游戏...")
            if (!service.launchGame()) {
                service.log("❌ 启动游戏失败")
                service.showToast("启动游戏失败")
                return false
            }
            // 给游戏启动留时间，但不等登录
            service.log("等待游戏加载...")
            delay(5000)
        } else {
            service.log("游戏已在运行")
            // 确保游戏在前台
            service.launchGame()
            delay(1000)
        }

        service.log("自由模式：请确保已手动登录并进入游戏主界面")
        service.showToast("请手动登录并进入游戏主界面")

        // 等待用户手动进入首页，超时时间120秒
        service.updateStatus("等待手动进入游戏...")
        var waited = 0
        val maxWait = 120000 // 2分钟
        val checkInterval = 2000
        var homeReady = false
        while (waited < maxWait && isRunning.get()) {
            if (homePage.isCurrentPage()) {
                homeReady = true
                service.log("✅ 已检测到游戏主界面")
                break
            }
            delay(checkInterval.toLong())
            waited += checkInterval
            service.updateStatus("等待手动进入游戏... (${waited / 1000}s)")
        }

        if (!homeReady) {
            service.log("⚠️ 等待进入游戏超时，请确认已手动进入主界面")
            service.showToast("等待超时，请确认已进入游戏主界面")
            // 返回true继续执行，让用户自行决定
            service.log("⚠️ 将尝试继续执行任务，如不在主界面可能导致异常")
            return true
        }

        service.log("✅ 自由模式准备就绪")
        return true
    }

    /**
     * 准备游戏环境 - 自动登录模式
     * @param alreadyRestarted 调用方已经 forceStop+launchGame 过了，跳过重启检测
     */
    private suspend fun prepareGame(
        needLogin: Boolean = true,
        config: TaskConfig? = null,
        autoLogin: Boolean = true,
        alreadyRestarted: Boolean = false
    ): Boolean {
        service.log("检查游戏状态...")

        if (!service.isGameInstalled()) {
            service.log("❌ 游戏未安装: ${Constants.GAME_PACKAGE_NAME}")
            service.showToast("游戏未安装，请先安装游戏")
            return false
        }

        val loginRegion = ImageUtils.Region.fromPixels(350, 150, 370, 330)

        if (service.isGameRunning()) {
            if (alreadyRestarted) {
                service.log("游戏刚由调用方重启过，跳过重启检测")
            } else if (needLogin) {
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

        service.log("检查是否需要登录: needLogin=$needLogin, autoLogin=$autoLogin")

        if (needLogin && autoLogin) {
            service.log("进入登录分支（自动登录）")
            // ❌ 删掉 waitForNodeTreeReady(15000) —— Unity SurfaceView 的 rootInActiveWindow 经常为 null，白等
            // ✅ LoginPage.login() 内部有 ensureOnLoginPage() + refreshNodeTreeByBackgroundSwitch() 自己处理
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

        } else if (needLogin) {
            service.log("进入登录分支（不自动登录，等待脚本控制）")
            service.log("等待登录页出现...")
            if (!service.waitForGameReady(searchRegion = loginRegion, maxWaitMs = 30000)) {
                service.log("⚠️ 等待登录页超时，尝试继续...")
            } else {
                service.log("✅ 已检测到登录页")
            }
            // ❌ 删掉 waitForNodeTreeReady(15000) —— 非自动登录模式由玩家操作，我们不依赖节点树
            service.log("✅ 游戏已在登录页，等待登录")

        } else {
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

        // 登录后确认在首页（含弹窗关闭 + goHomeFast 兜底）
        service.updateStatus("等待进入游戏...")
        service.log("等待进入游戏主界面...")
        val homeReady = homePage.confirmAtHome()
        if (!homeReady) {
            service.log("⚠️ confirmAtHome 失败，尝试继续")
        } else {
            service.log("✅ 已进入游戏主界面")
        }

        service.log("✅ 游戏准备就绪")
        return true
    }

    private suspend fun executeTasksByMode(config: TaskConfig): Map<String, TaskResult> {
        if (!isRunning.get()) {
            throw CancellationException("用户停止")
        }

        val mergedResults = mutableMapOf<String, TaskResult>()

        // ✅ 执行顺序：日常 → 活动 → 副本
        if (config.dailyTaskIds.isNotEmpty()) {
            if (!isRunning.get()) throw CancellationException("用户停止")
            service.log("执行日常任务: ${config.dailyTaskIds}")
            val dailyResults = dailyTasksScript.runTasks(config.dailyTaskIds)
            mergedResults.putAll(dailyResults)
            if (collectReports) currentDailyTasks.putAll(dailyResults)
            service.log("日常任务结果: ${dailyResults.map { "${it.key}=${if (it.value.success) "✅" else "❌"}" }}")
        }

        if (config.activityIds.isNotEmpty()) {
            if (!isRunning.get()) throw CancellationException("用户停止")
            service.log("执行活动奖励: ${config.activityIds}")
            val activityResults = activityScript.runActivities(config.activityIds, config.activityOptions)
            mergedResults.putAll(activityResults)
            if (collectReports) currentActivityTasks.putAll(activityResults)
            service.log("活动奖励结果: ${activityResults.map { "${it.key}=${if (it.value.success) "✅" else "❌"}" }}")
        }

        if (config.dungeonConfigs.isNotEmpty()) {
            if (!isRunning.get()) throw CancellationException("用户停止")
            service.log("执行副本挑战: ${config.dungeonConfigs}")
            val dungeonResults = dungeonScript.runDungeons(config.dungeonConfigs)
            mergedResults.putAll(dungeonResults)
            if (collectReports) currentDungeonTasks.putAll(dungeonResults)
            service.log("副本挑战结果: ${dungeonResults.map { "${it.key}=${if (it.value.success) "✅" else "❌"}" }}")
        }

        return mergedResults
    }

    fun pause() {
        if (!isRunning.get()) return
        isPaused.set(true)
        service.log("暂停执行")
        service.updateStatus("已暂停")
    }

    fun resume() {
        if (!isRunning.get()) return
        isPaused.set(false)
        service.log("继续执行")
        service.updateStatus("运行中...")
    }

    fun stop() {
        service.log("🛑 用户手动停止脚本")
        // 第一步：立即设置所有停止标志，确保循环能检测到
        isRunning.set(false)
        isPaused.set(false)
        isLoopRunning.set(false)
        globalLoopRunning.set(false)
    
        // 第二步：取消协程
        val job = currentJob.get()
        if (job != null && job.isActive) {
            service.log("正在取消协程...")
            job.cancel(CancellationException("用户手动停止"))
        }
        if (currentRunner === this) {
            currentRunner = null
        }
        service.updateStatus("已停止")
    
        // 清除协程引用
        currentJob.set(null)
    }

    private suspend fun runMultiAccount(config: TaskConfig) {
        val enabledAccounts = config.accounts.filter { it.username.isNotEmpty() }
        if (enabledAccounts.isEmpty()) {
            service.log("❌ 没有可用的账号")
            return
        }

        service.log("开始执行 ${enabledAccounts.size} 个账号")
        service.log("第一个账号 ${enabledAccounts[0].username} 已由 prepareGame 登录")

        for (index in 1 until enabledAccounts.size) {
            val account = enabledAccounts[index]
            if (!isRunning.get()) {
                service.log("⚠️ 用户停止任务")
                break
            }

            service.log("========== 执行账号 ${index + 1}/${enabledAccounts.size}: ${account.username} ==========")
            service.updateStatus("账号 ${index + 1}/${enabledAccounts.size}: ${account.username}")

            val success = executeSingleAccount(account, config)
            service.log("账号 ${account.username} 执行${if (success) "成功 ✅" else "失败 ❌"}")

            if (index < enabledAccounts.size - 1) {
                service.log("等待 3 秒后切换到下一个账号...")
                service.updateStatus("等待切换到下一个账号 (3秒)")
                delay(3000)
            }
        }

        service.log("多账号任务执行完成")
    }

    private suspend fun executeSingleAccount(
        account: AccountInfo,
        config: TaskConfig
    ): Boolean {
        // ====== 开始收集此账号报告 ======
        startAccountReport(account.username)

        return try {
            service.log("登录账号: ${account.username}")
            service.updateStatus("登录 ${account.username}...")
            if (!loginPage.login(account.username, account.password)) {
                service.log("❌ 登录失败")
                flushCurrentAccount(success = false)
                return false
            }

            service.log("确认在首页 + 关闭弹窗（登录后）...")
            if (!homePage.confirmAtHome()) {
                service.log("⚠️ 进入首页超时，尝试继续")
            }

            service.log("执行任务...")
            executeTasksByMode(config)

            service.log("退出登录 ${account.username}...")
            service.updateStatus("退出登录 ${account.username}...")

            val settingsPage = homePage.enterSetting()
            if (settingsPage != null) {
                settingsPage.logout()
                service.log("✅ 退出登录成功")
            } else {
                service.log("⚠️ 进入设置页面失败，尝试重启游戏")
                service.restartGame()
                service.waitForGameReady()
            }

            service.log("✅ 账号 ${account.username} 执行完成")
            flushCurrentAccount(success = true)
            true

        } catch (ce: CancellationException) {
            flushCurrentAccount(success = false)
            throw ce  // ← 协程取消必须 rethrow
        } catch (e: Exception) {
            service.log("❌ 账号执行异常: ${e.message}")
            flushCurrentAccount(success = false)
            false
        }
    }

    fun isRunning(): Boolean = isRunning.get()
    fun isPaused(): Boolean = isPaused.get()

    suspend fun waitIfPaused() {
        while (isPaused.get()) {
            safeDelay(500)
        }
    }

    // ==================== 邮件报告辅助方法 ====================

    /** 开始收集一个账号的执行数据 */
    private fun startAccountReport(accountName: String) {
        if (!collectReports) return
        if (currentAccountName.isNotEmpty() &&
            (currentDailyTasks.isNotEmpty() || currentActivityTasks.isNotEmpty() || currentDungeonTasks.isNotEmpty())) {
            flushCurrentAccount()
        }
        currentAccountName = accountName
        currentAccountStart = System.currentTimeMillis()
        currentDailyTasks.clear()
        currentActivityTasks.clear()
        currentDungeonTasks.clear()
    }

    /**
     * 结束当前账号的报告收集，累积到 accountReports 列表
     */
    private fun flushCurrentAccount(success: Boolean = true) {
        if (!collectReports || currentAccountName.isEmpty()) return

        val durationMs = System.currentTimeMillis() - currentAccountStart

        accountReports.add(
            AccountReport(
                account = currentAccountName,
                dailyTasks = currentDailyTasks.toMap(),
                activityTasks = currentActivityTasks.toMap(),
                dungeonTasks = currentDungeonTasks.toMap(),
                totalDurationMs = durationMs
            )
        )

        val total = currentDailyTasks.size + currentActivityTasks.size + currentDungeonTasks.size
        service.log("📊 账号报告已收集: ${currentAccountName}, 耗时 ${EmailSender.formatDurationHMS(durationMs)}, " +
                "$total 个任务 (日${currentDailyTasks.size} 活${currentActivityTasks.size} 副${currentDungeonTasks.size})")

        currentAccountName = ""
        currentDailyTasks.clear()
        currentActivityTasks.clear()
        currentDungeonTasks.clear()
    }

    /** 构建 EmailReport 并发送邮件（collectReports=true 时才会被调用） */
    private suspend fun sendEmailReport() {
        if (!collectReports) return

        val config = runConfig ?: run {
            android.util.Log.w("TaskRunner", "runConfig 为空，跳过邮件发送")
            return
        }
        if (accountReports.isEmpty()) {
            android.util.Log.w("TaskRunner", "没有账号报告数据，跳过邮件发送")
            return
        }

        val endTime = System.currentTimeMillis()

        val report = EmailReport(
            startTime = runStartTime,
            endTime = endTime,
            runMode = config.runMode,
            accounts = accountReports.toList()
        )

        val receiverEmail = ConfigManager.getInstance().getReceiverEmail()
        service.log("📧 准备发送邮件报告: ${accountReports.size} 个账号 → $receiverEmail")
        EmailSender.sendReport(report, receiverEmail)
    }
}