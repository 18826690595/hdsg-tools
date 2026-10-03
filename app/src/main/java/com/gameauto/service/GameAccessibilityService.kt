package com.gameauto.service

import android.app.Activity
import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Path
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import androidx.core.content.ContextCompat
import com.gameauto.Constants
import com.gameauto.model.*
import com.gameauto.pages.*
import com.gameauto.scripts.TaskRunner
import com.gameauto.utils.ImageUtils
import java.io.File
import java.io.Serializable
import kotlinx.coroutines.*
import kotlin.coroutines.coroutineContext

/**
 * 账号信息数据类
 */
data class AccountInfo(val username: String, val password: String)

/**
 * 无障碍服务核心类
 * 功能：
 * - 模拟点击、滑动、长按
 * - 截图（通过 MediaProjection API）
 * - 获取屏幕内容（AccessibilityNodeInfo）
 * - 任务执行引擎
 */
class GameAccessibilityService : AccessibilityService() {

    companion object {
        private const val TAG = "GameAccessibilityService"
        
        @Volatile
        private var instance: GameAccessibilityService? = null
        
        fun getInstance(): GameAccessibilityService? = instance
        
        fun isConnected(): Boolean = instance != null
    }

    private val handler = Handler(Looper.getMainLooper())
    // ↓ 改为 internal，让 TaskRunner 可以访问，用 serviceScope.launch 取代 GlobalScope.launch
    internal var serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    
    // 任务执行状态
    private var isRunning = false
    private var currentTask: String? = null
    private var completedTasks = 0
    private var totalTasks = 0
    
    // 待执行任务列表
    private var pendingDailyTasks: List<TaskItem> = emptyList()
    private var pendingActivityTasks: List<TaskItem> = emptyList()


    private var taskRunner: TaskRunner? = null
    
    /**
     * 获取脚本运行状态
     * 
     * @return true 表示脚本正在运行
     */
    fun isScriptRunning(): Boolean = isRunning

    /**
     * 获取脚本暂停状态（供 BasePage 等页面查询暂停）
     * 
     * @return true 表示脚本已暂停
     */
    fun isScriptPaused(): Boolean = TaskRunner.getCurrentRunner()?.isPaused() ?: false

    /**
     * 挂起协程直到暂停被解除（供 BasePage.delay 等调用）
     * 如果没暂停，立即返回不阻塞。
     * 暂停解除后自动恢复当前任务节点继续执行。
     */
    suspend fun waitIfScriptPaused() {
        val runner = TaskRunner.getCurrentRunner() ?: return
        while (runner.isPaused()) {
            // 暂停期间也要检查是否被停止了
            if (!runner.isRunning()) throw CancellationException("用户停止")
            kotlinx.coroutines.delay(150)
        }
    }
    
    /**
     * 日志方法（供脚本调用）
     */
    fun log(message: String) {
        Log.d(TAG, message)
        com.gameauto.utils.LogManager.info(message)
    }
    
    /**
     * 更新运行状态
     * 
     * @param status 状态文本（如 "运行中", "已停止", "循环运行"）
     */
    fun updateStatus(status: String) {
        Log.d(TAG, "状态更新: $status")
        val intent = Intent(Constants.ACTION_UPDATE_STATUS)
        intent.putExtra("status", status)
        sendBroadcast(intent)
    }
    
    /**
     * 显示 Toast 提示
     * 
     * @param message 提示消息
     */
    fun showToast(message: String) {
        android.os.Handler(mainLooper).post {
            android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_LONG).show()
        }
    }

    // 广播接收器
    private val commandReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Constants.ACTION_START_SCRIPT -> {
                    val dailyTasks = intent.getStringArrayExtra("daily_tasks") ?: emptyArray()
                    val activities = intent.getStringArrayExtra("activities") ?: emptyArray()
                    val accountsJson = intent.getStringArrayExtra("accounts_json") ?: emptyArray()
                    
                    // 解析账号信息
                    val accounts = accountsJson.mapNotNull { json ->
                        try {
                            val username = json.substringAfter("\"username\":\"").substringBefore("\"")
                            val password = json.substringAfter("\"password\":\"").substringBefore("\"")
                            AccountInfo(username, password)
                        } catch (e: Exception) {
                            null
                        }
                    }
                    
                    // 接收副本挑战配置
                    val dungeonConfigs = intent.getSerializableExtra("dungeon_configs") as? Map<String, Int> ?: emptyMap()
                    
                    // ✅ 接收活动子选项配置（JSON）
                    val activityOptionsJson = intent.getStringExtra("activity_options_json")
                    val activityOptions: Map<String, List<String>> = try {
                        if (!activityOptionsJson.isNullOrEmpty()) {
                            val gson = com.google.gson.Gson()
                            val type = object : com.google.gson.reflect.TypeToken<Map<String, List<String>>>() {}.type
                            gson.fromJson(activityOptionsJson, type)
                        } else emptyMap()
                    } catch (e: Exception) {
                        android.util.Log.e("GameAccessibility", "解析 activityOptions 失败: ${e.message}")
                        emptyMap()
                    }
                    
                    // 接收循环运行设置
                    val isLoopRun = intent.getBooleanExtra("is_loop_run", false)
                    val loopInterval = intent.getIntExtra("loop_interval", 60)
                    
                    // 接收运行模式
                    val runMode = intent.getStringExtra("run_mode") ?: Constants.MODE_FREE
                    
                    startExecution(dailyTasks, activities, accounts, dungeonConfigs, activityOptions, isLoopRun, loopInterval, runMode)
                }
                Constants.ACTION_STOP_SCRIPT -> {
                    stopExecution()
                }
                Constants.ACTION_STOP_LOOP -> {
                    Log.d(TAG, "收到停止循环指令，统一停止脚本")
                    stopExecution()
                }
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        
        // 注册广播接收器
        val filter = IntentFilter(Constants.ACTION_START_SCRIPT)
        filter.addAction(Constants.ACTION_STOP_SCRIPT)
        filter.addAction(Constants.ACTION_STOP_LOOP)
        
        // 使用 ContextCompat.registerReceiver 自动处理 API 兼容性
        ContextCompat.registerReceiver(this, commandReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // 处理无障碍事件
        if (isRunning && event != null) {
            // 可以在这里处理特定事件，如弹窗出现、页面变化等
        }
    }

    override fun onInterrupt() {
        // 服务中断时的处理
    }

    override fun onDestroy() {
        super.onDestroy()
        instance = null
        
        // 取消注册广播接收器
        try {
            unregisterReceiver(commandReceiver)
        } catch (e: Exception) {
            // 接收器可能已取消注册
        }
        
        // 取消所有协程
        serviceScope.cancel()
    }

    /**
     * 开始执行任务
     */
    private fun startExecution(
        dailyTaskIds: Array<String>,
        activityIds: Array<String>,
        accounts: List<AccountInfo>,
        dungeonConfigs: Map<String, Int>,
        activityOptions: Map<String, List<String>> = emptyMap(),
        isLoopRun: Boolean = false,
        loopInterval: Int = 60,
        runMode: String = Constants.MODE_FREE
    ) {
        if (isRunning) {
            return
        }

        isRunning = true
        completedTasks = 0

        pendingDailyTasks = dailyTaskIds.mapNotNull { id ->
            com.gameauto.model.DailyTasks.getTaskById(id)
        }
        pendingActivityTasks = activityIds.mapNotNull { id ->
            com.gameauto.model.ActivityTasks.getTaskById(id)
        }

        totalTasks = pendingDailyTasks.size + pendingActivityTasks.size

        val hasDungeon = dungeonConfigs.isNotEmpty()
        val hasDailyActivity = dailyTaskIds.isNotEmpty() || activityIds.isNotEmpty()

        val modeText = if (hasDungeon) {
            "副本挑战模式"
        } else if (isLoopRun) {
            "循环运行（间隔${loopInterval}秒）"
        } else {
            "单次运行"
        }
        sendStatusUpdate("准备执行任务 [$modeText]")

        // ✅ 关键修复：赋值给类成员变量
        taskRunner = TaskRunner(this)
        val taskConfig = TaskRunner.TaskConfig(
            mode = TaskRunner.RunMode.ALL,  // 已移除互斥，统一 ALL 模式，按 日常→活动→副本 顺序执行
            dailyTaskIds = dailyTaskIds.toList(),
            activityIds = activityIds.toList(),
            activityOptions = activityOptions,
            accounts = accounts,
            dungeonConfigs = dungeonConfigs,
            isLoop = isLoopRun,
            loopIntervalSeconds = loopInterval,
            runMode = runMode
        )

        serviceScope.launch {
            taskRunner?.run(taskConfig)
        }
    }

    /**
     * 彻底停止所有脚本执行
     */
    fun stopExecution() {
        log("🛑 用户手动停止脚本")
        isRunning = false

        // 1. 停止 TaskRunner（取消协程 + 重置静态状态）
        TaskRunner.stopCurrentRunner()

        // 2. 取消所有剩余协程，重建 scope
        serviceScope.cancel()
        serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

        // 3. 停止截图前台服务
        try {
            stopService(Intent(this, ScreenCaptureForegroundService::class.java))
            log("✅ 截图服务已停止")
        } catch (e: Exception) {
            Log.w(TAG, "停止截图服务异常: ${e.message}")
        }

        // 4. 清空引用
        taskRunner = null

        // 5. 状态广播给 UI
        updateStatus("已停止")
        sendStatusUpdate("已停止")
        sendServiceStoppedBroadcast()

        log("✅ 所有执行已彻底停止")
    }

    /**
     * 发送服务已停止广播，通知 MainActivity 同步 UI
     */
    private fun sendServiceStoppedBroadcast() {
        val intent = Intent(Constants.ACTION_SCRIPT_STOPPED)
        sendBroadcast(intent)
    }
    
    /**
     * 停止循环运行
     */
//    private fun stopLoop() {
//        TaskRunner.stopLoop()
//        sendStatusUpdate("循环已停止，当前任务继续执行")
//    }

    /**
     * 执行任务序列
     */
    private suspend fun executeTasks() {
        try {
            // 1. 执行日常任务
            for (task in pendingDailyTasks) {
                if (!isRunning) break
                
                currentTask = task.name
                sendStatusUpdate("正在执行: ${task.name}")
                
                val result = executeSingleTask(task)
                
                if (result.success) {
                    completedTasks++
                    sendStatusUpdate("完成: ${task.name}")
                } else {
                    sendStatusUpdate("失败: ${task.name} - ${result.message}")
                    // 失败后重试
                    if (result.retryCount < Constants.MAX_RETRY_COUNT) {
                        delay(Constants.RETRY_DELAY_MS)
                        executeSingleTask(task)
                    }
                }
                
                delay(Constants.TASK_DELAY_MS)
            }
            
            // 2. 执行活动任务
            for (task in pendingActivityTasks) {
                if (!isRunning) break
                
                currentTask = task.name
                sendStatusUpdate("正在执行: ${task.name}")
                
                val result = executeSingleTask(task)
                
                if (result.success) {
                    completedTasks++
                    sendStatusUpdate("完成: ${task.name}")
                } else {
                    sendStatusUpdate("失败: ${task.name} - ${result.message}")
                }
                
                delay(Constants.TASK_DELAY_MS)
            }
            
            // 3. 完成
            isRunning = false
            sendStatusUpdate("全部完成 (${completedTasks}/${totalTasks})")
            
            // 发送完成通知
            sendCompletionNotification()
            
        } catch (ce: CancellationException) {
            throw ce  // ← 协程取消必须 rethrow
        } catch (e: Exception) {
            sendStatusUpdate("异常: ${e.message}")
            isRunning = false
        }
    }

    /**
     * 执行单个任务
     */
    private suspend fun executeSingleTask(task: TaskItem): TaskResult {
        val startTime = System.currentTimeMillis()
        var retryCount = 0
        
        while (retryCount <= Constants.MAX_RETRY_COUNT) {
            coroutineContext.ensureActive()  // ← 协程取消时立即响应
            try {
                // 根据任务 ID 执行对应操作
                val success = when (task.id) {
                    "email" -> executeEmailTask()
                    "daily" -> executeDailyTask()
                    "arena" -> executeArenaTask()
                    "store" -> executeStoreTask()
                    "recruit" -> executeRecruitTask()
                    "vip" -> executeVipTask()
                    "chat" -> executeChatTask()
                    "trials" -> executeTrialsTask()
                    "outdoors" -> executeOutdoorsTask()
                    "campaign" -> executeCampaignTask()
                    
                    // 活动
                    "horses" -> executeHorsesActivity()
                    "notice" -> executeNoticeActivity()
                    "shenmo" -> executeShenmoActivity()
                    "zhulu" -> executeZhuluActivity()
                    "hongyun" -> executeHongyunActivity()
                    "shuishou" -> executeShuishouActivity()
                    "emperor" -> executeEmperorActivity()
                    "bazhen" -> executeBazhenActivity()
                    "jinshi" -> executeJinshiActivity()
                    "tianming" -> executeTianmingActivity()
                    "zhenying" -> executeZhenyingActivity()
                    
                    else -> false
                }
                
                return TaskResult(
                    taskId = task.id,
                    success = success,
                    message = if (success) "完成" else "失败",
                    retryCount = retryCount,
                    executeTime = System.currentTimeMillis() - startTime
                )
                
            } catch (ce: CancellationException) {
                throw ce  // ← 协程取消必须 rethrow
            } catch (e: Exception) {
                retryCount++
                if (retryCount <= Constants.MAX_RETRY_COUNT) {
                    delay(Constants.RETRY_DELAY_MS)
                    // 恢复到安全状态
                    goBackToHome()
                }
            }
        }
        
        return TaskResult(
            taskId = task.id,
            success = false,
            message = "重试${retryCount}次后失败",
            retryCount = retryCount,
            executeTime = System.currentTimeMillis() - startTime
        )
    }

    // ==================== 日常任务执行方法 ====================
    
    private suspend fun executeEmailTask(): Boolean {
        // 1. 找到邮件图标并点击
        val emailIcon = findNodeByText("邮件") ?: findNodeByDesc("邮件")
        if (emailIcon != null) {
            clickNode(emailIcon)
            delay(Constants.PAGE_LOAD_DELAY_MS)
            
            // 2. 点击领取按钮
            val claimBtn = findNodeByText("领取") ?: findNodeByText("全部领取")
            if (claimBtn != null) {
                clickNode(claimBtn)
                delay(Constants.CLICK_DELAY_MS)
                
                // 3. 关闭邮件页面
                goBackToHome()
                return true
            }
        }
        return false
    }
    
    private suspend fun executeDailyTask(): Boolean {
        // TODO: 实现日常任务逻辑
        return performGenericTask("日常任务")
    }
    
    private suspend fun executeArenaTask(): Boolean {
        // TODO: 实现竞技场逻辑
        return performGenericTask("竞技场")
    }
    
    private suspend fun executeStoreTask(): Boolean {
        // TODO: 实现商店购买逻辑
        return performGenericTask("商店")
    }
    
    private suspend fun executeRecruitTask(): Boolean {
        // TODO: 实现招募逻辑
        return performGenericTask("招募")
    }
    
    private suspend fun executeVipTask(): Boolean {
        // TODO: 实现VIP领取逻辑
        return performGenericTask("VIP")
    }
    
    private suspend fun executeChatTask(): Boolean {
        // TODO: 实现聊天领取逻辑
        return performGenericTask("聊天")
    }
    
    private suspend fun executeTrialsTask(): Boolean {
        // TODO: 实现试练塔逻辑
        return performGenericTask("试练塔")
    }
    
    private suspend fun executeOutdoorsTask(): Boolean {
        // TODO: 实现野外逻辑
        return performGenericTask("野外")
    }
    
    private suspend fun executeCampaignTask(): Boolean {
        // TODO: 实现征战逻辑
        return performGenericTask("征战")
    }
    
    // ==================== 活动执行方法 ====================
    
    private suspend fun executeHorsesActivity(): Boolean {
        return performGenericTask("厉兵秣马")
    }
    
    private suspend fun executeNoticeActivity(): Boolean {
        return performGenericTask("皇榜")
    }
    
    private suspend fun executeShenmoActivity(): Boolean {
        return performGenericTask("神魔")
    }
    
    private suspend fun executeZhuluActivity(): Boolean {
        return performGenericTask("逐鹿中原")
    }
    
    private suspend fun executeHongyunActivity(): Boolean {
        return performGenericTask("鸿运")
    }
    
    private suspend fun executeShuishouActivity(): Boolean {
        return performGenericTask("税收")
    }
    
    private suspend fun executeEmperorActivity(): Boolean {
        return performGenericTask("帝魂帝尊")
    }
    
    private suspend fun executeBazhenActivity(): Boolean {
        return performGenericTask("八阵奇图")
    }
    
    private suspend fun executeJinshiActivity(): Boolean {
        return performGenericTask("净世真灵")
    }
    
    private suspend fun executeTianmingActivity(): Boolean {
        return performGenericTask("帝谕天命")
    }
    
    private suspend fun executeZhenyingActivity(): Boolean {
        return performGenericTask("阵营夺魁")
    }
    
    // ==================== 通用任务执行 ====================
    
    /**
     * 通用任务执行模板
     */
    private suspend fun performGenericTask(taskName: String): Boolean {
        // 1. 找到任务入口
        val taskEntry = findNodeByText(taskName) ?: findNodeByDesc(taskName)
        if (taskEntry != null) {
            clickNode(taskEntry)
            delay(Constants.PAGE_LOAD_DELAY_MS)
            
            // 2. 执行任务操作（根据具体任务定制）
            // 这里是通用模板，实际需要根据任务定制
            
            // 3. 返回首页
            goBackToHome()
            return true
        }
        return false
    }

    // ==================== 无障碍操作方法 ====================
    
    /**
     * 点击节点
     */
    fun clickNode(node: AccessibilityNodeInfo): Boolean {
        return node.performAction(AccessibilityNodeInfo.ACTION_CLICK)
    }
    
    /**
     * 通过坐标点击（公开方法供调试使用）
     */
    fun clickAt(x: Int, y: Int): Boolean {
        val path = Path()
        path.moveTo(x.toFloat(), y.toFloat())
        
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 100))
            .build()
        
        return dispatchGesture(gesture, null, null)
    }
    
    /**
     * 按百分比点击（公开方法供调试使用）
     */
    fun clickAtPercent(widthPercent: Float, heightPercent: Float): Boolean {
        val screenWidth = resources.displayMetrics.widthPixels
        val screenHeight = resources.displayMetrics.heightPixels
        
        val x = (screenWidth * widthPercent).toInt()
        val y = (screenHeight * heightPercent).toInt()
        
        return clickAt(x, y)
    }
    
    /**
     * 滑动
     */
    fun swipe(startX: Int, startY: Int, endX: Int, endY: Int, duration: Long = 500): Boolean {
        val path = Path()
        path.moveTo(startX.toFloat(), startY.toFloat())
        path.lineTo(endX.toFloat(), endY.toFloat())
        
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, duration))
            .build()
        
        return dispatchGesture(gesture, null, null)
    }
    
    /**
     * 按比例滑动
     */
    fun swipePercent(
        startXPercent: Float, 
        startYPercent: Float, 
        endXPercent: Float, 
        endYPercent: Float,
        duration: Long = 500
    ): Boolean {
        val screenWidth = resources.displayMetrics.widthPixels
        val screenHeight = resources.displayMetrics.heightPixels
        val startX = (startXPercent * screenWidth).toInt()
        val startY = (startYPercent * screenHeight).toInt()
        val endX = (endXPercent * screenWidth).toInt()
        val endY = (endYPercent * screenHeight).toInt()
        return swipe(startX, startY, endX, endY, duration)
    }
    
    /**
     * 返回上一页（模拟返回键）
     */
    fun goBack(): Boolean {
        return performGlobalAction(GLOBAL_ACTION_BACK)
    }
    
    /**
     * 返回首页
     */
    fun goBackToHome(): Boolean {
        // 多次点击返回按钮（左上角）
        for (i in 0..5) {
            clickAtPercent(0.07f, 0.96f)
            Thread.sleep(500)
            
            // 检查是否到达首页
            val homeIndicator = findNodeByText("主城") ?: findNodeByText("首页")
            if (homeIndicator != null) {
                return true
            }
        }
        return false
    }
    
    /**
     * 查找包含指定文本的节点
     */
    fun findNodeByText(text: String): AccessibilityNodeInfo? {
        val root = rootInActiveWindow
        if (root != null) {
            val nodes = root.findAccessibilityNodeInfosByText(text)
            return nodes.firstOrNull()
        }
        return null
    }
    
    /**
     * 查找包含指定描述的节点
     */
    fun findNodeByDesc(desc: String): AccessibilityNodeInfo? {
        val root = rootInActiveWindow
        if (root != null) {
            val nodes = root.findAccessibilityNodeInfosByText(desc)
            return nodes.firstOrNull()
        }
        return null
    }
    
    // ==================== 登录页面元素定位方法 ====================
    
    /**
     * 通过资源 ID 查找节点
     * 
     * @param id 资源 ID（如 "com.game.app:id/username"）
     * @return 找到的节点，未找到返回 null
     */
    fun findNodeById(id: String): AccessibilityNodeInfo? {
        val root = rootInActiveWindow
        if (root != null) {
            val nodes = root.findAccessibilityNodeInfosByViewId(id)
            return nodes.firstOrNull()
        }
        return null
    }

    // 切换后台刷新节点树
    suspend fun refreshNodeTreeByBackgroundSwitch(): Boolean {
        Log.d(TAG, "切换后台刷新节点树...")
        performGlobalAction(GLOBAL_ACTION_HOME)
        delay(500)
        launchGame(Constants.GAME_PACKAGE_NAME)
        delay(1500)
        return waitForNodeTreeReady(5000)
    }


    /**
     * 通过类名查找节点（如 EditText、Button）
     * 
     * @param className 类名（如 "android.widget.EditText"）
     * @return 找到的第一个节点，未找到返回 null
     */
    fun findNodeByClassName(className: String): AccessibilityNodeInfo? {
        val root = rootInActiveWindow
        if (root != null) {
            return findNodeByClassNameRecursive(root, className)
        }
        return null
    }
    
    /**
     * 递归查找指定类名的节点
     */
    private fun findNodeByClassNameRecursive(node: AccessibilityNodeInfo, className: String): AccessibilityNodeInfo? {
        if (node.className?.toString() == className) {
            return node
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i)
            if (child != null) {
                val found = findNodeByClassNameRecursive(child, className)
                if (found != null) {
                    return found
                }
            }
        }
        return null
    }
    
    /**
     * 查找所有指定类名的节点
     * 
     * @param className 类名（如 "android.widget.EditText"）
     * @return 找到的节点列表
     */
    fun findNodesByClassName(className: String): List<AccessibilityNodeInfo> {
        val root = rootInActiveWindow
        val result = mutableListOf<AccessibilityNodeInfo>()
        if (root != null) {
            findNodesByClassNameRecursive(root, className, result)
        }
        return result
    }
    
    /**
     * 递归查找所有指定类名的节点
     */
    private fun findNodesByClassNameRecursive(node: AccessibilityNodeInfo, className: String, result: MutableList<AccessibilityNodeInfo>) {
        if (node.className?.toString() == className) {
            result.add(node)
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i)
            if (child != null) {
                findNodesByClassNameRecursive(child, className, result)
            }
        }
    }
    
    /**
     * 查找所有输入框（EditText）
     * 
     * @return 输入框列表
     */
    private fun findEditTexts(): List<AccessibilityNodeInfo> {
        return findNodesByClassName("android.widget.EditText")
    }
    
    /**
     * 查找包含指定文本的节点（模糊匹配）
     * 
     * @param text 要包含的文本
     * @return 找到的节点
     */
    fun findNodeByTextContains(text: String): AccessibilityNodeInfo? {
        val root = rootInActiveWindow
        if (root != null) {
            return findNodeByTextContainsRecursive(root, text)
        }
        return null
    }
    
    /**
     * 递归查找包含指定文本的节点
     */
    private fun findNodeByTextContainsRecursive(node: AccessibilityNodeInfo, text: String): AccessibilityNodeInfo? {
        val nodeText = node.text?.toString() ?: ""
        if (nodeText.contains(text, ignoreCase = true)) {
            return node
        }
        val nodeDesc = node.contentDescription?.toString() ?: ""
        if (nodeDesc.contains(text, ignoreCase = true)) {
            return node
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i)
            if (child != null) {
                val found = findNodeByTextContainsRecursive(child, text)
                if (found != null) {
                    return found
                }
            }
        }
        return null
    }
    
    /**
     * 在输入框中输入文字
     * 
     * @param node 输入框节点
     * @param text 要输入的文字
     * @return 是否成功
     */
    fun performInputText(node: AccessibilityNodeInfo, text: String): Boolean {
        // 直接设置文字（会覆盖原有内容）
        val bundle = Bundle()
        bundle.putString(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        val result = node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, bundle)
        
        Log.d(TAG, "输入文字: '$text', 结果: $result")
        return result
    }
    
    /**
     * 登录页面操作 - 输入账号密码并登录
     * 
     * @param username 账号
     * @param password 密码
     * @return 是否登录成功
     */
    suspend fun login(username: String, password: String): Boolean {
        Log.d(TAG, "开始登录: $username")
        sendStatusUpdate("正在登录...")
        
        // 使用 LoginPage 执行完整登录流程
        val loginPage = com.gameauto.pages.LoginPage(this)
        val loginSuccess = loginPage.login(username, password)
        
        Log.d(TAG, "登录结果: $loginSuccess")
        return loginSuccess
    }

    // ==================== 状态更新 ====================
    
    /**
     * 发送状态更新广播
     */
    fun sendStatusUpdate(status: String) {
        val intent = Intent(Constants.ACTION_UPDATE_STATUS)
        intent.putExtra("status", status)
        intent.putExtra("completed", completedTasks)
        intent.putExtra("total", totalTasks)
        intent.putExtra("current_task", currentTask)
        sendBroadcast(intent)
    }
    
    /**
     * 发送完成通知
     */
    private fun sendCompletionNotification() {
        // TODO: 实现通知功能
    }

    // ==================== 截图方法 ====================
    
    /**
     * 初始化截图服务
     * 优先 Root（免弹窗），没 Root 才走 MediaProjection 弹窗
     *
     * @param resultCode MediaProjection 权限回调 resultCode（-1 表示已授权）
     * @param data MediaProjection 权限回调 data（null 表示跳过弹窗流程）
     * @return 是否初始化成功
     */
    fun initScreenCapture(resultCode: Int = -1, data: Intent? = null): Boolean {
        try {
            // ========== 第一步：优先 Root 模式 ==========
            ScreenCaptureForegroundService.setMode(ScreenCaptureForegroundService.Mode.ROOT)
            if (RootScreenshot.hasRoot()) {
                // Root 截图直接就绪，不需要前台服务
                Log.d(TAG, "✅ Root 模式截图就绪，无需弹窗")
                return true
            }
            Log.d(TAG, "无 root，降级到 MediaProjection 模式")

            // ========== 第二步：MediaProjection 模式 ==========
            if (data == null || resultCode != Activity.RESULT_OK) {
                Log.w(TAG, "MediaProjection 未授权（data=${data != null}, resultCode=$resultCode），截图不可用")
                return false
            }

            ScreenCaptureForegroundService.setMode(ScreenCaptureForegroundService.Mode.MEDIA_PROJECTION)
            Log.d(TAG, "启动 MediaProjection 前台服务...")
            ScreenCaptureForegroundService.setPermission(resultCode, data)

            val intent = Intent(this, ScreenCaptureForegroundService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(intent)
            } else {
                startService(intent)
            }

            // 等待服务启动
            var waitedMs = 0L
            kotlinx.coroutines.runBlocking {
                while (!ScreenCaptureForegroundService.isReady() && waitedMs < 8000) {
                    kotlinx.coroutines.delay(200)
                    waitedMs += 200
                }
            }

            val success = ScreenCaptureForegroundService.isReady()
            if (success) {
                Log.d(TAG, "✅ MediaProjection 截图服务初始化成功，等待了 ${waitedMs}ms")
            } else {
                Log.e(TAG, "❌ MediaProjection 初始化失败")
            }
            return success
        } catch (e: Exception) {
            Log.e(TAG, "截图服务初始化异常: ${e.message}")
            return false
        }
    }

    /**
     * 快速预初始化：Root 就绪则立即返回 true，不阻塞
     * （供 MainActivity.startScript 调用）
     */
    fun quickInitScreenCapture(): Boolean {
        RootScreenshot.prewarm()
        if (RootScreenshot.hasRoot()) {
            ScreenCaptureForegroundService.setMode(ScreenCaptureForegroundService.Mode.ROOT)
            return true
        }
        return false
    }
    
    /**
     * 检查截图服务是否就绪
     */
    fun isScreenCaptureReady(): Boolean {
        return ScreenCaptureForegroundService.isReady()
    }
    
    /**
     * 截图
     */
    fun captureScreen(): Bitmap? {
        if (!ScreenCaptureForegroundService.isReady()) {
            Log.w(TAG, "截图服务未就绪")
            return null
        }
        return ScreenCaptureForegroundService.captureScreen()
    }
    
    /**
     * 调试：截图并保存到文件
     * 保存到 /sdcard/Download/screenshot.png
     */
    fun debugSaveScreenshot(): Boolean {
        val bitmap = captureScreen()
        if (bitmap == null) {
            Log.e(TAG, "截图失败：bitmap 为 null")
            showToast("截图失败")
            return false
        }
        
        try {
            val dir = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS)
            val file = java.io.File(dir, "screenshot.png")
            file.outputStream().use { 
                bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) 
            }
            Log.d(TAG, "截图已保存: ${file.absolutePath}")
            showToast("截图已保存到: ${file.absolutePath}")
            return true
        } catch (e: Exception) {
            Log.e(TAG, "保存截图失败: ${e.message}")
            showToast("保存截图失败: ${e.message}")
            return false
        }
    }
    
    /**
     * 保存截图到本地（用于调试）
     * 保存到 /sdcard/Download/gameauto/ 目录
     * 
     * @param bitmap 截图 Bitmap
     * @param name 文件名前缀
     * @param saveToLocal 是否保存到本地，false 则跳过（用于生产环境关闭调试截图）
     * @param caller 调用来源标识，如 "waitForGameReady"、"clickEnterGame"
     */
    fun saveScreenshotToLocal(
        bitmap: Bitmap,
        name: String,
        saveToLocal: Boolean = true,
        caller: String = ""
    ): Boolean {
        if (!saveToLocal) return false
        
        try {
            val dir = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS)
            val gameAutoDir = java.io.File(dir, "gameauto")
            if (!gameAutoDir.exists()) {
                gameAutoDir.mkdirs()
            }
            val callerPrefix = if (caller.isNotEmpty()) "${caller}_" else ""
            val file = java.io.File(gameAutoDir, "${callerPrefix}${name}_${System.currentTimeMillis()}.png")
            file.outputStream().use { 
                bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) 
            }
            Log.d(TAG, "截图已保存: ${file.absolutePath}")
            return true
        } catch (e: Exception) {
            Log.e(TAG, "保存截图失败: ${e.message}")
            return false
        }
    }

    // ==================== 延时方法 ====================
    
    private suspend fun delay(ms: Long) {
        kotlinx.coroutines.delay(ms)
    }

    // ==================== 图像识别方法 ====================
    
    /**
     * 通过图像识别点击按钮
     * 
     * @param templateBitmap 模板图片（按钮图片）
     * @param threshold 匹配阈值（0.0-1.0，默认 0.8）
     * @return 是否成功点击
     */
    private suspend fun clickByImage(
        templateBitmap: Bitmap,
        threshold: Float = 0.8f
    ): Boolean {
        // 1. 截图
        val screenshot = captureScreen()
        if (screenshot == null) {
            Log.w(TAG, "截图失败")
            return false
        }
        
        // 2. 图像识别
        val matchResult = ImageUtils.findTemplate(screenshot, templateBitmap, threshold)
        if (matchResult == null) {
            Log.w(TAG, "未找到匹配的图像")
            return false
        }
        
        // 3. 点击匹配位置
        Log.d(TAG, "图像匹配成功: x=${matchResult.x}, y=${matchResult.y}, score=${matchResult.score}")
        return clickAt(matchResult.x, matchResult.y)
    }
    
    /**
     * 通过图像模板文件点击按钮
     * 
     * @param templateFileName 模板文件名（存放在 assets/templates/ 目录）
     * @param threshold 匹配阈值
     * @return 是否成功点击
     */
    private suspend fun clickByTemplateFile(
        templateFileName: String,
        threshold: Float = 0.8f
    ): Boolean {
        // 从 assets 加载模板图片
        val templateBitmap = loadTemplateFromAssets(templateFileName)
        if (templateBitmap == null) {
            Log.e(TAG, "加载模板图片失败: $templateFileName")
            return false
        }
        
        return clickByImage(templateBitmap, threshold)
    }
    
    /**
     * 从 assets 目录加载模板图片
     */
    private fun loadTemplateFromAssets(fileName: String): Bitmap? {
        try {
            val inputStream = assets.open(fileName)
            val bitmap = BitmapFactory.decodeStream(inputStream)
            inputStream.close()
            return bitmap
        } catch (e: Exception) {
            Log.e(TAG, "加载模板失败: $fileName, ${e.message}")
            return null
        }
    }
    
    /**
     * 检测区域颜色是否匹配
     */
    private fun checkRegionColor(
        x: Int, y: Int, width: Int, height: Int,
        targetColor: Int, tolerance: Int = 30
    ): Boolean {
        val screenshot = captureScreen()
        if (screenshot == null) return false
        return ImageUtils.checkRegionColor(screenshot, x, y, width, height, targetColor, tolerance)
    }
    
    // ==================== 多尺度匹配方法（解决分辨率差异） ====================
    
    /**
     * 多尺度图像匹配点击
     * 
     * 解决问题：截图分辨率与模板分辨率不同时也能匹配成功
     * 
     * @param template 模板图片
     * @param threshold 匹配阈值
     * @return 是否成功点击
     */
    private suspend fun clickByImageMultiScale(
        template: Bitmap,
        threshold: Float = 0.8f
    ): Boolean {
        // 1. 截屏
        val screenshot = captureScreen()
        if (screenshot == null) {
            Log.e(TAG, "截图失败")
            return false
        }
        
        // 2. 多尺度匹配
        val matchResult = ImageUtils.findTemplateMultiScale(screenshot, template, threshold)
        if (matchResult == null) {
            Log.w(TAG, "多尺度匹配未找到")
            return false
        }
        
        // 3. 点击匹配位置
        Log.d(TAG, "多尺度匹配成功: x=${matchResult.x}, y=${matchResult.y}, scale=${matchResult.scale}")
        return clickAt(matchResult.x, matchResult.y)
    }
    
    /**
     * 在指定区域进行多尺度匹配点击
     * 
     * 只搜索指定区域，提高效率
     * 
     * @param template 模板图片
     * @param regionX 区域起始X（像素）
     * @param regionY 区域起始Y（像素）
     * @param regionWidth 区域宽度
     * @param regionHeight 区域高度
     * @param threshold 匹配阈值
     * @return 是否成功点击
     */
    private suspend fun clickByImageInRegion(
        template: Bitmap,
        regionX: Int, regionY: Int, regionWidth: Int, regionHeight: Int,
        threshold: Float = 0.8f
    ): Boolean {
        val screenshot = captureScreen()
        if (screenshot == null) return false
        
        val matchResult = ImageUtils.findTemplateInRegionMultiScale(
            screenshot, template,
            regionX, regionY, regionWidth, regionHeight,
            threshold
        )
        
        if (matchResult == null) {
            Log.w(TAG, "区域内匹配未找到")
            return false
        }
        
        Log.d(TAG, "区域内匹配成功: x=${matchResult.x}, y=${matchResult.y}")
        return clickAt(matchResult.x, matchResult.y)
    }
    
    /**
     * 在指定区域（按比例）进行多尺度匹配点击
     * 
     * 使用百分比指定区域，适配不同分辨率
     * 
     * @param template 模板图片
     * @param regionXPercent 区域起始X百分比（0.0-1.0）
     * @param regionYPercent 区域起始Y百分比（0.0-1.0）
     * @param regionWidthPercent 区域宽度百分比（0.0-1.0）
     * @param regionHeightPercent 区域高度百分比（0.0-1.0）
     * @param threshold 匹配阈值
     * @return 是否成功点击
     */
    private suspend fun clickByImageInRegionPercent(
        template: Bitmap,
        regionXPercent: Float,
        regionYPercent: Float,
        regionWidthPercent: Float,
        regionHeightPercent: Float,
        threshold: Float = 0.8f
    ): Boolean {
        val screenshot = captureScreen()
        if (screenshot == null) return false
        
        val matchResult = ImageUtils.findTemplateInRegionByPercent(
            screenshot, template,
            regionXPercent, regionYPercent,
            regionWidthPercent, regionHeightPercent,
            threshold
        )
        
        if (matchResult == null) {
            Log.w(TAG, "按比例区域内匹配未找到")
            return false
        }
        
        Log.d(TAG, "按比例区域匹配成功: x=${matchResult.x}, y=${matchResult.y}")
        return clickAt(matchResult.x, matchResult.y)
    }
    
    /**
     * 通过模板文件名在指定区域匹配点击（推荐使用）
     * 
     * @param templateFileName 模板文件名
     * @param regionXPercent 区域起始X百分比
     * @param regionYPercent 区域起始Y百分比
     * @param regionWidthPercent 区域宽度百分比
     * @param regionHeightPercent 区域高度百分比
     * @param threshold 匹配阈值
     * @return 是否成功点击
     */
    private suspend fun clickByTemplateInRegion(
        templateFileName: String,
        regionXPercent: Float,
        regionYPercent: Float,
        regionWidthPercent: Float,
        regionHeightPercent: Float,
        threshold: Float = 0.8f
    ): Boolean {
        val template = loadTemplateFromAssets(templateFileName)
        if (template == null) return false
        
        return clickByImageInRegionPercent(
            template,
            regionXPercent, regionYPercent,
            regionWidthPercent, regionHeightPercent,
            threshold
        )
    }
    
    // ==================== 游戏启动 ====================
    
    /**
     * 启动游戏
     * 
     * 通过包名启动游戏应用
     * 
     * @return 是否成功启动
     */
    fun launchGame(): Boolean {
        return launchGame(Constants.GAME_PACKAGE_NAME)
    }
    
    /**
     * 启动指定包名的应用
     * 
     * @param packageName 应用包名
     * @return 是否成功启动
     */
    fun launchGame(packageName: String): Boolean {
        Log.d(TAG, "启动游戏: $packageName")
        
        try {
            // 获取应用的启动 Intent
            val intent = packageManager.getLaunchIntentForPackage(packageName)
            
            if (intent == null) {
                Log.e(TAG, "未找到应用: $packageName")
                return false
            }
            
            // 添加标志：在新任务栈中启动
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            
            // 启动应用
            startActivity(intent)
            Log.d(TAG, "✅ 游戏启动成功")
            
            // 等待游戏加载（使用 Thread.sleep，因为不是 suspend 函数）
            Thread.sleep(3000)
            
            return true
        } catch (e: Exception) {
            Log.e(TAG, "启动游戏失败: ${e.message}")
            return false
        }
    }
    
    /**
     * 强制关闭游戏
     * 
     * 通过执行 am force-stop 命令强制关闭游戏进程
     * 
     * @return 是否成功关闭
     */
    fun forceStopGame(): Boolean {
        return forceStopGame(Constants.GAME_PACKAGE_NAME)
    }
    
    /**
     * 强制关闭指定包名的应用
     * 
     * @param packageName 应用包名
     * @return 是否成功关闭
     */
    /**
     * 强制关闭游戏
     * 
     * 优先级：Root am force-stop > 普通 am force-stop > ActivityManager.finishAndRemoveTask
     */
    fun forceStopGame(packageName: String): Boolean {
        Log.d(TAG, "强制关闭游戏: $packageName")
        
        // 方式 1: Root 方式（最可靠）
        if (com.gameauto.utils.RootUtils.isDeviceRooted()) {
            try {
                val result = kotlinx.coroutines.runBlocking {
                    com.gameauto.utils.RootUtils.execRootCommand("am force-stop $packageName")
                }
                Log.d(TAG, "Root force-stop 结果: $result")
                Thread.sleep(800)
                val stillRunning = isGameRunning(packageName)
                if (!stillRunning) {
                    Log.d(TAG, "✅ Root force-stop 成功关闭游戏")
                    return true
                }
                Log.w(TAG, "Root force-stop 后进程仍存在，尝试 kill -9")
                // Root 设备再尝试 kill -9
                kotlinx.coroutines.runBlocking {
                    com.gameauto.utils.RootUtils.execRootCommand("pkill -f $packageName")
                }
                Thread.sleep(500)
            } catch (e: Exception) {
                Log.w(TAG, "Root force-stop 异常: ${e.message}")
            }
        }

        // 方式 2: 普通 am force-stop（非 root 可能失败，但必须用正确写法）
        try {
            Log.d(TAG, "尝试普通 am force-stop...")
            // ← 关键修复：不要用 "sh", "-c", 这种写法！
            Runtime.getRuntime().exec("am force-stop $packageName")
            Thread.sleep(800)
        } catch (e: Exception) {
            Log.w(TAG, "普通 am force-stop 异常: ${e.message}")
        }

        // 方式 3: ActivityManager 兜底
        return tryKillGame(packageName)
    }
    
    /**
     * 尝试通过系统 API 关闭游戏（备用方案）
     */
    private fun tryKillGame(packageName: String): Boolean {
        try {
            // 尝试通过 finishAndRemoveTask 关闭（仅对当前任务栈有效）
            val activityManager = getSystemService(android.content.Context.ACTIVITY_SERVICE) as android.app.ActivityManager
            val appTasks = activityManager.appTasks
            
            for (task in appTasks) {
                val info = task.taskInfo
                if (info.baseActivity?.packageName == packageName || 
                    info.topActivity?.packageName == packageName) {
                    task.finishAndRemoveTask()
                    Log.d(TAG, "通过 ActivityManager 关闭任务栈")
                }
            }
            
            Thread.sleep(500)  // 使用 Thread.sleep 替代 delay
            return !isGameRunning(packageName)
        } catch (e: Exception) {
            Log.e(TAG, "tryKillGame 失败: ${e.message}")
            return false
        }
    }
    
    /**
     * 检查游戏进程是否在运行（包括后台）
     * 
     * @return 游戏是否在运行
     */
    fun isGameRunning(): Boolean {
        return isGameRunning(Constants.GAME_PACKAGE_NAME)
    }
    
    /**
     * 检查指定包名的应用是否在运行
     */
    private fun isGameRunning(packageName: String): Boolean {
        try {
            val activityManager = getSystemService(android.content.Context.ACTIVITY_SERVICE) as android.app.ActivityManager
            @Suppress("DEPRECATION")
            val runningApps = activityManager.runningAppProcesses ?: return false
            
            for (process in runningApps) {
                if (process.processName == packageName) {
                    return true
                }
            }
            return false
        } catch (e: Exception) {
            Log.e(TAG, "检查游戏运行状态失败: ${e.message}")
            return false
        }
    }
    
    /**
     * 检查游戏是否已安装
     * 
     * @return 游戏是否已安装
     */
    fun isGameInstalled(): Boolean {
        return isGameInstalled(Constants.GAME_PACKAGE_NAME)
    }
    
    /**
     * 检查指定包名的应用是否已安装
     * 
     * @param packageName 应用包名
     * @return 应用是否已安装
     */
    fun isGameInstalled(packageName: String): Boolean {
        return try {
            packageManager.getPackageInfo(packageName, 0)
            true
        } catch (e: Exception) {
            false
        }
    }
    
    /**
     * 检查游戏是否在前台运行
     * 
     * @return 游戏是否在前台
     */
    fun isGameInForeground(): Boolean {
        return isGameInForeground(Constants.GAME_PACKAGE_NAME)
    }
    
    /**
     * 检查指定包名的应用是否在前台运行
     * 
     * @param packageName 应用包名
     * @return 应用是否在前台
     */
    fun isGameInForeground(packageName: String): Boolean {
        // 方式1：通过无障碍服务获取（Unity 游戏可能返回 null）
        val currentNode = rootInActiveWindow
        if (currentNode != null && currentNode.packageName == packageName) {
            return true
        }
        
        // 方式2：通过 ActivityManager 获取（需要权限）
        try {
            val activityManager = getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            if (activityManager != null) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    val appTasks = activityManager.appTasks
                    for (task in appTasks) {
                        val taskInfo = task.taskInfo
                        if (taskInfo.baseActivity?.packageName == packageName || 
                            taskInfo.topActivity?.packageName == packageName) {
                            return true
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "ActivityManager 检测失败: ${e.message}")
        }
        
        // 方式3：检查进程是否存在（兜底方案）
        return isGameRunning(packageName)
    }
    
    /**
     * 重启游戏（强制关闭后重新启动）
     * 
     * 流程：
     * 1. 强制关闭游戏
     * 2. 等待进程完全退出
     * 3. 重新启动游戏
     * 4. 等待进入游戏
     * 
     * @param searchRegion 搜索区域（可选），用于图像识别检测登录页面
     * @return 是否成功重启
     */
    suspend fun restartGame(searchRegion: ImageUtils.Region? = null): Boolean {
        Log.d(TAG, "开始重启游戏...")
        
        // 1. 强制关闭游戏
        if (isGameRunning()) {
            Log.d(TAG, "游戏正在运行，先关闭...")
            forceStopGame()
            delay(2000)
        }
        
        // 2. 重新启动游戏
        Log.d(TAG, "启动游戏...")
        if (!launchGame()) {
            Log.e(TAG, "启动游戏失败")
            return false
        }
        
        // 3. 等待进入登录页面（区域搜索）
        if (!waitForGameReady(searchRegion = searchRegion)) {
            return false
        }
        
        // 4. Home+Back 强制无障碍服务重新扫描游戏窗口
        Log.d(TAG, "切换前台以触发无障碍树初始化...")
        performGlobalAction(GLOBAL_ACTION_HOME)
        delay(800)
        launchGame()
        delay(1500)
        
        return true
    }
    
    /**
     * 等待游戏准备就绪（进入登录页面）
     * 
     * 全图搜索 login_page.png 模板判断是否进入登录页面
     * 
     * @param maxWaitMs 最大等待时间（毫秒）
     * @return 是否成功进入登录页面
     */
    suspend fun waitForGameReady(
        searchRegion: ImageUtils.Region? = null,
        maxWaitMs: Long = 60000
    ): Boolean {
        val searchDesc = if (searchRegion != null) "区域搜索 $searchRegion" else "全图搜索"
        Log.d(TAG, "等待游戏准备就绪...（$searchDesc）")
        sendStatusUpdate("等待游戏启动...")

        val startTime = System.currentTimeMillis()
        var loopCount = 0
        val templatePath = "templates/login_page/login_page.png"

        val templateBitmap = loadTemplateFromAssets(templatePath)
        if (templateBitmap == null) {
            Log.e(TAG, "模板图片加载失败: $templatePath")
            return false
        }
        Log.d(TAG, "模板预加载成功: ${templateBitmap.width}x${templateBitmap.height}")

        while (System.currentTimeMillis() - startTime < maxWaitMs) {
            loopCount++

            val screenshot = captureScreen()
            if (screenshot != null) {
                // 区域搜索或全图搜索
                val (match, score) = if (searchRegion != null) {
                    ImageUtils.findTemplateInRegionWithScore(screenshot, templateBitmap, searchRegion, 0.6f)
                } else {
                    findTemplateWithScore(screenshot, templateBitmap, 0.6f)
                }

                Log.d(TAG, "图像对比结果: 模板=$templatePath, 置信度=$score, 阈值=0.6, ${if (match != null) "匹配成功 ✅" else "未匹配 ❌"}")

                if (match != null) {
                    Log.d(TAG, "✅ 图像识别检测到登录页面")
                    screenshot.recycle()
                    sendStatusUpdate("检测到登录页面")
                    return true
                }

                // OCR fallback：模板匹配不到 → 搜 "登录" "账号" "密码" 关键词
                if (loopCount % 4 == 0) {
                    val textBlocks = com.gameauto.utils.OcrHelperGoogle.findTextBlocks(screenshot)
                    val loginKeywords = listOf("登录", "账号", "密码", "登陆")
                    val hasLoginText = textBlocks.any { block ->
                        loginKeywords.any { kw -> block.text.contains(kw) }
                    }
                    if (hasLoginText) {
                        Log.d(TAG, "✅ OCR 检测到登录页关键词（${textBlocks.filter { loginKeywords.any { kw -> it.text.contains(kw) } }.map { it.text }}）")
                        screenshot.recycle()
                        sendStatusUpdate("检测到登录页面")
                        return true
                    }
                }
                screenshot.recycle()
            } else {
                Log.w(TAG, "截图失败")
            }

            if (loopCount % 5 == 1) {
                Log.d(TAG, "等待登录页面... ($loopCount)")
            }

            delay(500)
        }

        templateBitmap.recycle()
        Log.w(TAG, "⚠️ 等待游戏就绪超时")
        sendStatusUpdate("等待游戏就绪超时")
        return false
    }
    
    /**
     * 等待无障碍节点树就绪
     * 游戏刚启动时，图像识别可能已经看到页面，但无障碍节点树还没刷新
     * 此方法等待 rootInActiveWindow 返回有效的节点树
     * 
     * @param timeout 超时时间（毫秒）
     * @param minChildCount 最少子节点数量（确保不是空壳节点）
     * @return 是否就绪
     */
    suspend fun waitForNodeTreeReady(timeout: Long = 10000, minChildCount: Int = 1): Boolean {
        Log.d(TAG, "等待无障碍节点树就绪... 超时=${timeout}ms, 最少子节点=$minChildCount")
        val startTime = System.currentTimeMillis()
        var attempt = 0
        
        while (System.currentTimeMillis() - startTime < timeout) {
            attempt++
            val root = rootInActiveWindow
            if (root != null) {
                val childCount = root.childCount
                val packageName = root.packageName?.toString() ?: ""
                Log.d(TAG, "节点树检测 #$attempt: childCount=$childCount, package=$packageName")
                
                // 检查节点树是否属于游戏包名，且有足够的子节点
                val isGamePackage = packageName == Constants.GAME_PACKAGE_NAME || 
                    packageName.contains("wxbz_sgshjz") || 
                    packageName.contains("ks10")
                if (childCount >= minChildCount && isGamePackage) {
                    Log.d(TAG, "✅ 节点树就绪，共 $childCount 个子节点 (第${attempt}次检测)")
                    return true
                }
            } else {
                Log.d(TAG, "节点树检测 #$attempt: rootInActiveWindow 返回 null")
            }
            
            delay(500)
        }
        
        Log.w(TAG, "⚠️ 等待节点树就绪超时 (${timeout}ms)")
        return false
    }
    
    /**
     * 等待指定文本的节点出现
     * 用于游戏刚启动后等待特定 UI 元素加载完成
     * 
     * @param text 要等待的文本
     * @param timeout 超时时间（毫秒）
     * @return 是否找到
     */
    suspend fun waitForNodeByText(text: String, timeout: Long = 10000): AccessibilityNodeInfo? {
        Log.d(TAG, "等待节点出现: text='$text', 超时=${timeout}ms")
        val startTime = System.currentTimeMillis()
        var attempt = 0
        
        while (System.currentTimeMillis() - startTime < timeout) {
            attempt++
            val root = rootInActiveWindow
            if (root != null) {
                val nodes = root.findAccessibilityNodeInfosByText(text)
                if (nodes != null && nodes.isNotEmpty()) {
                    Log.d(TAG, "✅ 找到节点: text='$text' (第${attempt}次检测)")
                    return nodes[0]
                }
            }
            
            delay(500)
        }
        
        Log.w(TAG, "⚠️ 等待节点超时: text='$text'")
        return null
    }
    
    /**
     * 图像模板匹配，返回匹配结果和置信度
     */
    private fun findTemplateWithScore(
        source: android.graphics.Bitmap,
        template: android.graphics.Bitmap,
        threshold: Float
    ): Pair<ImageUtils.MatchResult?, Float> {
        if (template.width > source.width || template.height > source.height) {
            return Pair(null, 0f)
        }

        var bestX = 0
        var bestY = 0
        var bestScore = 0f

        val stepX = template.width / 4
        val stepY = template.height / 4

        for (y in 0..(source.height - template.height) step stepY) {
            for (x in 0..(source.width - template.width) step stepX) {
                val score = ImageUtils.calculateSimilarity(source, template, x, y)
                if (score > bestScore) {
                    bestScore = score
                    bestX = x
                    bestY = y
                }
            }
        }

        val match = if (bestScore >= threshold) {
            ImageUtils.MatchResult(
                x = bestX + template.width / 2,
                y = bestY + template.height / 2,
                score = bestScore,
                width = template.width,
                height = template.height
            )
        } else {
            null
        }

        return Pair(match, bestScore)
    }

    /**
     * 多尺度模板匹配（处理不同分辨率）
     * 在不同缩放比例下尝试匹配模板
     * 
     * @param source 大图（屏幕截图）
     * @param template 小图（要查找的按钮图片）
     * @param scales 缩放比例列表（默认 [0.8f, 0.9f, 1.0f, 1.1f, 1.2f]）
     * @param threshold 匹配阈值
     * @return 匹配结果和置信度
     */
    private fun findTemplateMultiScaleWithScore(
        source: android.graphics.Bitmap,
        template: android.graphics.Bitmap,
        scales: FloatArray = floatArrayOf(0.8f, 0.9f, 1.0f, 1.1f, 1.2f),
        threshold: Float
    ): Pair<ImageUtils.MatchResult?, Float> {
        var bestResult: ImageUtils.MatchResult? = null
        var bestScore = 0f

        for (scale in scales) {
            // 缩放模板
            val scaledWidth = (template.width * scale).toInt()
            val scaledHeight = (template.height * scale).toInt()
            
            if (scaledWidth <= 0 || scaledHeight <= 0) continue
            if (scaledWidth > source.width || scaledHeight > source.height) continue

            val scaledTemplate = android.graphics.Bitmap.createScaledBitmap(template, scaledWidth, scaledHeight, true)
            
            // 在缩放后的模板上执行匹配
            val (match, score) = findTemplateWithScore(source, scaledTemplate, threshold)
            
            if (score > bestScore) {
                bestScore = score
                bestResult = match
            }
            
            scaledTemplate.recycle()
        }

        Log.d(TAG, "多尺度匹配结果: 最佳置信度=$bestScore, 阈值=$threshold")
        return Pair(bestResult, bestScore)
    }
    
    /**
     * 图像模板匹配（指定区域），返回匹配结果和置信度
     * 
     * @param source 大图（屏幕截图）
     * @param template 小图（要查找的按钮图片）
     * @param region 搜索区域（null 表示全图搜索）
     * @param threshold 匹配阈值
     */
    private fun findTemplateWithScoreInRegion(
        source: android.graphics.Bitmap,
        template: android.graphics.Bitmap,
        region: ImageUtils.Region?,
        threshold: Float
    ): Pair<ImageUtils.MatchResult?, Float> {
        if (template.width > source.width || template.height > source.height) {
            return Pair(null, 0f)
        }

        // 确定搜索范围
        val searchX = region?.x ?: 0
        val searchY = region?.y ?: 0
        val searchW = region?.width ?: source.width
        val searchH = region?.height ?: source.height

        val endX = minOf(searchX + searchW, source.width) - template.width
        val endY = minOf(searchY + searchH, source.height) - template.height

        if (endX < searchX || endY < searchY) {
            return Pair(null, 0f)
        }

        var bestX = searchX
        var bestY = searchY
        var bestScore = 0f

        // 粗搜索
        val coarseStep = 4
        for (y in searchY..endY step coarseStep) {
            for (x in searchX..endX step coarseStep) {
                val score = ImageUtils.calculateSimilarity(source, template, x, y)
                if (score > bestScore) {
                    bestScore = score
                    bestX = x
                    bestY = y
                }
            }
        }

        // 精细搜索
        val fineRange = coarseStep
        val fineStartX = maxOf(searchX, bestX - fineRange)
        val fineEndX = minOf(endX, bestX + fineRange)
        val fineStartY = maxOf(searchY, bestY - fineRange)
        val fineEndY = minOf(endY, bestY + fineRange)

        for (y in fineStartY..fineEndY) {
            for (x in fineStartX..fineEndX) {
                val score = ImageUtils.calculateSimilarity(source, template, x, y)
                if (score > bestScore) {
                    bestScore = score
                    bestX = x
                    bestY = y
                }
            }
        }

        val match = if (bestScore >= threshold) {
            ImageUtils.MatchResult(
                x = bestX + template.width / 2,
                y = bestY + template.height / 2,
                score = bestScore,
                width = template.width,
                height = template.height
            )
        } else {
            null
        }
        
        return Pair(match, bestScore)
    }
    
    /**
     * 递归收集页面中的所有文本
     */
    private fun collectAllText(node: android.view.accessibility.AccessibilityNodeInfo, texts: MutableList<String>, maxCount: Int) {
        if (texts.size >= maxCount) return
        
        val text = node.text?.toString()
        if (!text.isNullOrBlank() && text.length < 20) {
            texts.add(text)
        }
        
        val contentDesc = node.contentDescription?.toString()
        if (!contentDesc.isNullOrBlank() && contentDesc.length < 20 && !texts.contains(contentDesc)) {
            texts.add(contentDesc)
        }
        
        for (i in 0 until node.childCount) {
            val child = node.getChild(i)
            if (child != null) {
                collectAllText(child, texts, maxCount)
                child.recycle()
            }
        }
    }
    
    /**
     * 确保游戏在登录页面（用于脚本执行前准备）
     * 
     * 流程：
     * 1. 如果游戏未运行 → 启动游戏
     * 2. 如果游戏在后台 → 切到前台
     * 3. 如果游戏在运行但不在登录页 → 重启游戏
     * 
     * @return 是否成功准备就绪
     */
    suspend fun ensureGameAtLoginPage(): Boolean {
        Log.d(TAG, "确保游戏在登录页面...")

        // 检查游戏是否已安装
        if (!isGameInstalled()) {
            Log.e(TAG, "游戏未安装: ${Constants.GAME_PACKAGE_NAME}")
            return false
        }
        
        // 情况1：游戏未运行，直接启动
        if (!isGameRunning()) {
            Log.d(TAG, "游戏未运行，启动游戏...")
            if (!launchGame()) return false
            return waitForGameReady()
        }
        
        // 情况2：游戏在后台，切到前台
        if (!isGameInForeground()) {
            Log.d(TAG, "游戏在后台，切到前台...")
            launchGame()  // 重新启动会切到前台
            delay(2000)
            
            // 检查是否已经在登录页或主界面
            if (isAtLoginPage() || isAtHomePage()) {
                return true
            }
        }
        
        // 情况3：游戏在前台但不知道在哪个页面
        // 为了安全起见，重启游戏
        Log.d(TAG, "游戏页面状态未知，重启游戏...")
        return restartGame()
    }
    
    /**
     * 检测当前是否在登录页面
     */
    fun isAtLoginPage(): Boolean {
        val loginIndicators = listOf("登录", "开始游戏", "进入游戏", "账号登录", "快速登录")
        for (text in loginIndicators) {
            if (findNodeByText(text) != null) {
                Log.d(TAG, "检测到登录页面特征: $text")
                return true
            }
        }
        return false
    }
    
    /**
     * 检测当前是否在主界面
     */
    fun isAtHomePage(): Boolean {
        val homeIndicators = listOf("主城", "首页", "邮件", "活动", "竞技场")
        for (text in homeIndicators) {
            if (findNodeByText(text) != null) {
                Log.d(TAG, "检测到主界面特征: $text")
                return true
            }
        }
        return false
    }
    
    /**
     * 确保游戏在运行，如果未运行则启动
     * 
     * 注意：此方法不会重启游戏，只是确保游戏在运行
     * 如果需要确保在登录页面，请使用 ensureGameAtLoginPage()
     * 
     * @return 是否成功确保游戏运行
     */
    fun ensureGameRunning(): Boolean {
        // 检查游戏是否已安装
        if (!isGameInstalled()) {
            Log.e(TAG, "游戏未安装: ${Constants.GAME_PACKAGE_NAME}")
            return false
        }
        
        // 检查游戏是否在前台
        if (isGameInForeground()) {
            Log.d(TAG, "游戏已在前台运行")
            return true
        }
        
        // 启动游戏
        return launchGame()
    }
    
    // ==================== 增强图像识别方法 ====================
    
    /**
     * 灰度匹配点击（更鲁棒，不受颜色变化影响）
     * 
     * @param templateFileName 模板文件名
     * @param threshold 匹配阈值
     * @return 是否成功点击
     */
    suspend fun clickByTemplateGrayscale(templateFileName: String, threshold: Float = 0.8f): Boolean {
        val template = loadTemplateFromAssets(templateFileName)
        if (template == null) return false
        
        val screenshot = captureScreen()
        if (screenshot == null) return false
        
        val result = ImageUtils.findTemplateGrayscale(screenshot, template, threshold)
        if (result != null) {
            clickAt(result.x + result.width / 2, result.y + result.height / 2)
            delay(300)
            return true
        }
        return false
    }
    
    /**
     * 边缘检测匹配点击（更精确，适合轮廓清晰的按钮）
     * 
     * @param templateFileName 模板文件名
     * @param threshold 匹配阈值
     * @return 是否成功点击
     */
    suspend fun clickByTemplateEdge(templateFileName: String, threshold: Float = 0.7f): Boolean {
        val template = loadTemplateFromAssets(templateFileName)
        if (template == null) return false
        
        val screenshot = captureScreen()
        if (screenshot == null) return false
        
        val result = ImageUtils.findTemplateByEdge(screenshot, template, threshold)
        if (result != null) {
            clickAt(result.x + result.width / 2, result.y + result.height / 2)
            delay(300)
            return true
        }
        return false
    }
    
    /**
     * 等待图像出现（用于等待页面加载）
     * 
     * @param templateFileName 模板文件名
     * @param maxWaitMs 最大等待时间（毫秒）
     * @param threshold 匹配阈值
     * @return 是否找到图像
     */
    suspend fun waitForImage(templateFileName: String, maxWaitMs: Long = 5000, threshold: Float = 0.8f): Boolean {
        val template = loadTemplateFromAssets(templateFileName)
        if (template == null) return false
        
        val startTime = System.currentTimeMillis()
        while (System.currentTimeMillis() - startTime < maxWaitMs) {
            val screenshot = captureScreen()
            if (screenshot != null) {
                val result = ImageUtils.findTemplate(screenshot, template, threshold)
                if (result != null) {
                    return true
                }
            }
            delay(500)
        }
        return false
    }
    
    /**
     * 等待图像消失（用于等待动画结束）
     * 
     * @param templateFileName 模板文件名
     * @param maxWaitMs 最大等待时间（毫秒）
     * @param threshold 匹配阈值
     * @return 是否图像已消失
     */
    suspend fun waitForImageDisappear(templateFileName: String, maxWaitMs: Long = 5000, threshold: Float = 0.8f): Boolean {
        val template = loadTemplateFromAssets(templateFileName)
        if (template == null) return true
        
        val startTime = System.currentTimeMillis()
        while (System.currentTimeMillis() - startTime < maxWaitMs) {
            val screenshot = captureScreen()
            if (screenshot != null) {
                val result = ImageUtils.findTemplate(screenshot, template, threshold)
                if (result == null) {
                    return true
                }
            }
            delay(500)
        }
        return false
    }
    
    /**
     * 检测屏幕上是否存在指定颜色（用于检测弹窗、提示等）
     * 
     * @param color 目标颜色
     * @param tolerance 颜色容差
     * @return 是否存在该颜色
     */
    fun hasColorOnScreen(color: Int, tolerance: Int = 30): Boolean {
        val screenshot = captureScreen()
        if (screenshot == null) return false
        
        return ImageUtils.hasColor(screenshot, color, tolerance)
    }
    
    /**
     * 检测指定区域是否存在指定颜色
     * 
     * @param xPercent 区域起始X百分比
     * @param yPercent 区域起始Y百分比
     * @param widthPercent 区域宽度百分比
     * @param heightPercent 区域高度百分比
     * @param color 目标颜色
     * @param tolerance 颜色容差
     * @return 是否存在该颜色
     */
    fun hasColorInRegion(
        xPercent: Float, yPercent: Float,
        widthPercent: Float, heightPercent: Float,
        color: Int, tolerance: Int = 30
    ): Boolean {
        val screenshot = captureScreen()
        if (screenshot == null) return false
        
        val x = (screenshot.width * xPercent).toInt()
        val y = (screenshot.height * yPercent).toInt()
        val width = (screenshot.width * widthPercent).toInt()
        val height = (screenshot.height * heightPercent).toInt()
        
        return ImageUtils.hasColorInRegion(screenshot, x, y, width, height, color, tolerance)
    }
    
    /**
     * 查找屏幕上所有匹配的模板位置（用于多目标识别）
     * 
     * @param templateFileName 模板文件名
     * @param threshold 匹配阈值
     * @return 匹配位置列表
     */
    suspend fun findAllTemplates(templateFileName: String, threshold: Float = 0.8f): List<ImageUtils.MatchResult> {
        val template = loadTemplateFromAssets(templateFileName)
        if (template == null) return emptyList()
        
        val screenshot = captureScreen()
        if (screenshot == null) return emptyList()
        
        return ImageUtils.findAllTemplates(screenshot, template, threshold)
    }
    
    /**
     * 点击所有匹配的模板（用于批量操作）
     * 
     * @param templateFileName 模板文件名
     * @param threshold 匹配阈值
     * @return 点击次数
     */
    suspend fun clickAllTemplates(templateFileName: String, threshold: Float = 0.8f): Int {
        val matches = findAllTemplates(templateFileName, threshold)
        var clickCount = 0
        
        for (match in matches) {
            clickAt(match.x + match.width / 2, match.y + match.height / 2)
            delay(300)
            clickCount++
        }
        
        return clickCount
    }
}