package com.gameauto.pages

import android.os.Bundle
import android.util.Log
import android.view.accessibility.AccessibilityNodeInfo
import com.gameauto.service.GameAccessibilityService
import com.gameauto.utils.ImageUtilsOpencv
import com.gameauto.utils.OcrHelperGoogle
import kotlinx.coroutines.ensureActive
import kotlin.coroutines.coroutineContext

/**
 * 登录页面对象
 *
 * 优化后的登录流程（条件等待替代硬编码 delay）：
 *   switchToAccountLogin    — 内部 findXxxWithRetry 会轮询，不需要外部硬等
 *   checkPrivacyPolicy      — 坐标点击，不需要 delay
 *   inputUsername/Password  — clearAndInput 自带轻量 delay(150) 让 EditText 响应
 *   clickLoginButton        — 等 BACK_TEMPLATE(绑定手机号页) 或 RUN_GAME_TEMPLATE(直接进入游戏) 出现
 *   clickfanhuiButton       — 等 RUN_GAME_TEMPLATE 出现（"进入游戏"按钮）
 *   clickEnterGame          — 等 HomePage.HOME_TEMPLATE 出现（已进首页）
 */
class LoginPage(service: GameAccessibilityService) : BasePage(service) {

    companion object {
        const val TAG = "LoginPage"

        // 登录页面模板
        const val LOGIN_PAGE_TEMPLATE = "templates/login_page/login_page.png"
        const val LOGIN_BUTTON_TEMPLATE = "templates/login_page/login_button.png"
        // 进入游戏按钮
        const val RUN_GAME_TEMPLATE = "templates/login_page/run_game.png"
        const val GO_GAME_TEMPLATE = "templates/login_page/goGame.png"
        // 返回按钮（跳过绑定手机号）
        const val BACK_TEMPLATE = "templates/login_page/back.png"

        // 点击进入游戏区域
        private val RUN_GAME_REGION = ImageUtilsOpencv.Region(
            x = 200, y = 880, width = 350, height = 300
        )

        // 跳过绑定手机号区域
        private val BACK_REGION = ImageUtilsOpencv.Region(
            x = 50, y = 230, width = 150, height = 135
        )
    }

    // ==================== 页面检测 ====================

    override suspend fun isCurrentPage(): Boolean {
        // 阈值 0.8 太高 —— forceStop 重启后登录页模板置信度只有 0.6 左右
        if (hasImageOpencv(LOGIN_PAGE_TEMPLATE, threshold = 0.6f)) return true

        // OCR fallback：搜关键词
        val screenshot = captureScreen() ?: return false
        try {
            val blocks = OcrHelperGoogle.findTextBlocks(screenshot)
            val keywords = listOf("登录", "账号", "密码", "登陆")
            val hasLoginText = blocks.any { block -> keywords.any { kw -> block.text.contains(kw) } }
            if (hasLoginText) Log.d(TAG, "isCurrentPage: OCR fallback 命中登录页关键词")
            return hasLoginText
        } finally {
            screenshot.recycle()
        }
    }

    /**
     * 确保在登录页（识别不到 → forceStop 重启游戏）
     *
     * 用图像识别判断（不是节点树！）。识别不到登录页就杀进程重启，
     * 因为游戏卡到了某个不该在的页面，继续走也是白搭。
     */
    suspend fun ensureOnLoginPage(maxRetries: Int = 5): Boolean {
        for (retry in 0..maxRetries) {
            coroutineContext.ensureActive()

            // 1. 先看当前是不是登录页
            if (isCurrentPage()) {
                Log.d(TAG, "✅ 已在登录页")
                return true
            }

            if (retry >= maxRetries) {
                Log.w(TAG, "❌ 重启 $maxRetries 次后仍无法进入登录页")
                return false
            }

            // 2. forceStop → 重启游戏
            Log.w(TAG, "⚠️ 未检测到登录页，第 ${retry + 1}/${maxRetries} 次 forceStop 重启...")
            service.forceStopGame()
            delay(1500)

            service.launchGame()
            delay(2000)

            // 3. 等待登录页出现（图像识别）
            Log.d(TAG, "等待登录页加载...")
            val pageReady = waitForImageOpencv(
                templateFileName = LOGIN_PAGE_TEMPLATE,
                timeoutMs = 8000,
                intervalMs = 400
            )
            if (pageReady) {
                Log.d(TAG, "✅ 重启后登录页已出现")
                return true
            }

            // 4. 还不行 → Home 再拉一次（有时候游戏进了后台不自动显示）
            Log.w(TAG, "重启后仍未检测到登录页，Home 再拉一次...")
            service.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_HOME)
            delay(800)
            service.launchGame()
            delay(2000)
        }
        return false
    }

    // ==================== 节点查找（优化：更快轮询间隔 300ms） ====================

    fun findAccountLoginSwitch(): AccessibilityNodeInfo? {
        val root = service.rootInActiveWindow ?: return null
        return findNodeByCondition(root) { node ->
            node.className?.toString()?.contains("TextView") == true &&
            node.text?.toString() == "账号登录"
        }
    }

    /**
     * 查找"账号登录"切换按钮（优化：interval 300ms，10 次最多 3 秒）
     */
    suspend fun findAccountLoginSwitchWithRetry(
        maxRetries: Int = 10,
        intervalMs: Long = 300
    ): AccessibilityNodeInfo? {
        for (i in 1..maxRetries) {
            val btn = findAccountLoginSwitch()
            if (btn != null) {
                Log.d(TAG, "找到账号登录切换按钮 (第${i}次)")
                return btn
            }
            val usernameField = findUsernameField()
            if (usernameField != null) {
                Log.d(TAG, "已是账号登录页面（找到账号输入框）")
                return null
            }
            delay(intervalMs)
        }
        return null
    }

    fun findUsernameField(): AccessibilityNodeInfo? {
        val root = service.rootInActiveWindow ?: return null
        return findEditTextByHint(root, "账号")
    }

    suspend fun findUsernameFieldWithRetry(
        maxRetries: Int = 10,
        intervalMs: Long = 300
    ): AccessibilityNodeInfo? {
        for (i in 1..maxRetries) {
            val field = findUsernameField()
            if (field != null) {
                Log.d(TAG, "找到账号输入框 (第${i}次)")
                return field
            }
            delay(intervalMs)
        }
        Log.e(TAG, "重试${maxRetries}次后仍未找到账号输入框")
        return null
    }

    fun findPasswordField(): AccessibilityNodeInfo? {
        val root = service.rootInActiveWindow ?: return null
        return findEditTextByHint(root, "密码")
    }

    suspend fun findPasswordFieldWithRetry(
        maxRetries: Int = 10,
        intervalMs: Long = 300
    ): AccessibilityNodeInfo? {
        for (i in 1..maxRetries) {
            val field = findPasswordField()
            if (field != null) {
                Log.d(TAG, "找到密码输入框 (第${i}次)")
                return field
            }
            delay(intervalMs)
        }
        Log.e(TAG, "重试${maxRetries}次后仍未找到密码输入框")
        return null
    }

    private fun findEditTextByHint(root: AccessibilityNodeInfo, keyword: String): AccessibilityNodeInfo? {
        return findNodeByCondition(root) { node ->
            node.className?.toString()?.contains("EditText") == true &&
            run {
                val hint = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O)
                    node.hintText?.toString() ?: "" else ""
                hint.contains(keyword)
            }
        }
    }

    fun findLoginButton(): AccessibilityNodeInfo? {
        val root = service.rootInActiveWindow ?: return null
        return findNodeByCondition(root) { node ->
            node.className?.toString()?.contains("Button") == true &&
            node.text?.toString() == "登录"
        }
    }

    fun findEnterGameButton(): AccessibilityNodeInfo? {
        val root = service.rootInActiveWindow ?: return null
        return findNodeByCondition(root) { node ->
            val text = node.text?.toString() ?: ""
            node.className?.toString()?.contains("Button") == true &&
                (text.contains("进入游戏") || text.contains("进入") || text.contains("开始游戏") || text.contains("开始"))
        }
    }

    fun findFanhuiButton(): AccessibilityNodeInfo? {
        val root = service.rootInActiveWindow ?: return null
        return root.findAccessibilityNodeInfosByText("fanhui")?.firstOrNull()
    }

    fun findPrivacyCheckBox(): AccessibilityNodeInfo? {
        val root = service.rootInActiveWindow ?: return null
        return findNodeByCondition(root) { node ->
            node.className?.toString()?.contains("Image") == true &&
            run {
                val rect = android.graphics.Rect()
                node.getBoundsInScreen(rect)
                rect.left in 100..130 && rect.top in 920..970
            }
        }
    }

    private fun findNodeByCondition(
        root: AccessibilityNodeInfo,
        condition: (AccessibilityNodeInfo) -> Boolean
    ): AccessibilityNodeInfo? {
        if (condition(root)) return root
        for (i in 0 until root.childCount) {
            val child = root.getChild(i) ?: continue
            val result = findNodeByCondition(child, condition)
            if (result != null) return result
        }
        return null
    }

    // ==================== 输入操作 ====================

    suspend fun inputUsername(username: String): Boolean {
        Log.d(TAG, "输入账号: $username")
        val field = findUsernameFieldWithRetry() ?: run {
            Log.e(TAG, "未找到账号输入框")
            return false
        }
        clearAndInput(field, username)
        return true
    }

    suspend fun inputPassword(password: String): Boolean {
        Log.d(TAG, "输入密码")
        val field = findPasswordFieldWithRetry() ?: run {
            Log.e(TAG, "未找到密码输入框")
            return false
        }
        clearAndInput(field, password)
        return true
    }

    /**
     * 清空并输入（优化：clear 和 input 之间 150ms 足够 EditText 响应）
     */
    private suspend fun clearAndInput(field: AccessibilityNodeInfo, text: String) {
        val clearArgs = Bundle()
        clearArgs.putString(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, "")
        field.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, clearArgs)
        delay(150)

        val inputArgs = Bundle()
        inputArgs.putString(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        field.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, inputArgs)
    }

    // ==================== OCR 点击辅助 ====================

    /**
     * 通过 OCR 判断是否已从登录页跳转到"进入游戏"中间页
     * 识别到 "进入游戏" / "进入" / "开始" 任意一个关键词就返回 true
     */
    private suspend fun isOcrLoginTransitionPage(): Boolean {
        val screenshot = captureScreen() ?: return false
        try {
            val blocks = OcrHelperGoogle.findTextBlocks(screenshot)
            val transitionKeywords = listOf("进入游戏", "进入", "开始游戏", "开始")
            val hit = blocks.firstOrNull { block ->
                transitionKeywords.any { kw -> block.text.contains(kw) }
            }
            if (hit != null) {
                Log.d(TAG, "OCR 检测到登录跳转页关键词: \"${hit.text}\"")
                return true
            }
        } finally {
            screenshot.recycle()
        }
        return false
    }

    /**
     * 通过 OCR 找到包含指定关键词的文字块，点击其中心
     *
     * 用法：clickByOcrKeyword(listOf("进入游戏")) → 找"进入"关键词点击
     */
    private suspend fun clickByOcrKeyword(
        keywords: List<String>,
        maxAttempts: Int = 3
    ): Boolean {
        repeat(maxAttempts) {
            val screenshot = captureScreen() ?: return false
            try {
                val blocks = OcrHelperGoogle.findTextBlocks(screenshot)
                val matched = blocks.firstOrNull { block ->
                    keywords.any { kw -> block.text.contains(kw) }
                }
                if (matched != null) {
                    Log.d(TAG, "OCR点击: \"${matched.text}\" @(${matched.centerX}, ${matched.centerY})")
                    val ok = tap(matched.centerX, matched.centerY)
                    if (ok) return true
                }
            } finally {
                screenshot.recycle()
            }
            delay(200)
        }
        Log.w(TAG, "OCR点击失败，未找到关键词: ${keywords.joinToString()}")
        return false
    }

    // ==================== 点击操作 ====================

    /**
     * 点击登录按钮（先 XML 节点，失败再图像识别，最后 OCR）
     */
    suspend fun clickLoginButton(): Boolean {
        Log.d(TAG, "点击登录按钮")

        val btn = findLoginButton()
        if (btn != null) {
            if (clickNodeSafe(btn)) {
                Log.d(TAG, "✅ XML 点击登录成功")
                return true
            }
        }

        val result = clickImageOpencv(
            templateFileName = LOGIN_BUTTON_TEMPLATE,
            threshold = 0.6f,
            timeoutMs = 1000
        )
        if (result) {
            Log.d(TAG, "✅ 图像识别点击登录成功")
            return true
        }

        // OCR fallback：找"登录"关键词
        Log.w(TAG, "图像识别点击登录失败，OCR 兜底...")
        return clickByOcrKeyword(listOf("登录", "登陆"))
    }

    /**
     * 点击跳过绑定手机号返回按钮（图像识别 + OCR 兜底）
     */
    suspend fun clickfanhuiButton(): Boolean {
        Log.d(TAG, "点击跳过绑定返回按钮")
        val clicked = clickImageOpencv(
            templateFileName = BACK_TEMPLATE,
            region = BACK_REGION,
            timeoutMs = 1000,
            threshold = 0.6f
        )
        if (clicked) {
            Log.d(TAG, "✅ 图像识别点击返回成功")
            return true
        }
        // OCR fallback：找"返回""跳过"
        Log.w(TAG, "图像识别点击返回失败，OCR 兜底...")
        return clickByOcrKeyword(listOf("返回", "跳过", "返回上"))
    }

    /**
     * 点击进入游戏按钮 — 整体轮询 8 秒
     * 每轮依次试：模板匹配(GO_GAME) → 模板匹配(RUN_GAME) → OCR → 节点查找
     * 每个方法 timeoutMs=1000，找到立即返回
     */
    suspend fun clickEnterGame(): Boolean {
        Log.d(TAG, "点击进入游戏（轮询 8 秒）")
        val totalStart = System.currentTimeMillis()
        val TOTAL_TIMEOUT = 8000L

        while (System.currentTimeMillis() - totalStart < TOTAL_TIMEOUT) {
            coroutineContext.ensureActive()

            // 方法 1：精确区域搜 GO_GAME_TEMPLATE（1 秒）
            val m1 = clickImageOpencv(
                templateFileName = GO_GAME_TEMPLATE,
                region = RUN_GAME_REGION,
                timeoutMs = 1000,
                threshold = 0.6f
            )
            if (m1) {
                Log.d(TAG, "✅ [轮询] 方法1 区域模板匹配成功")
                return true
            }

            // 方法 2：全图搜 RUN_GAME_TEMPLATE（1 秒）
            val m2 = clickImageOpencv(
                templateFileName = RUN_GAME_TEMPLATE,
                region = null,
                timeoutMs = 1000,
                threshold = 0.6f
            )
            if (m2) {
                Log.d(TAG, "✅ [轮询] 方法2 全图模板匹配成功")
                return true
            }

            // 方法 3：OCR 找"进入游戏"（单次）
            val m3 = clickByOcrKeyword(listOf("进入游戏", "进入", "开始游戏", "开始"), maxAttempts = 1)
            if (m3) {
                Log.d(TAG, "✅ [轮询] 方法3 OCR 匹配成功")
                return true
            }

            // 方法 4：节点查找 "进入游戏" 按钮
            val m4 = findEnterGameButton()?.let { clickNodeSafe(it) } ?: false
            if (m4) {
                Log.d(TAG, "✅ [轮询] 方法4 节点查找成功")
                return true
            }

            // 本轮没命中，短暂休息再来
            val elapsed = System.currentTimeMillis() - totalStart
            Log.d(TAG, "轮询 clickEnterGame: 本轮未命中，已耗时 ${elapsed}ms / ${TOTAL_TIMEOUT}ms")
            delay(300)
        }

        // 8 秒到都没命中，坐标兜底点屏幕下方中间
        Log.w(TAG, "⚠️ 轮询 8 秒所有方法都未命中，坐标兜底点击进入游戏")
        tapPercent(0.5f, 0.78f)
        return true
    }

    // ==================== 隐私协议 ====================

    fun findPrivacyPopupButton(): AccessibilityNodeInfo? {
        val root = service.rootInActiveWindow ?: return null
        return findNodeByCondition(root) { node ->
            node.className?.toString()?.contains("Button") == true &&
            node.text?.toString() == "我已知晓"
        }
    }

    suspend fun clickPrivacyPopupButton(): Boolean {
        val btn = findPrivacyPopupButton() ?: return false
        return clickNodeSafe(btn)
    }

    suspend fun dismissPrivacyPopup(): Boolean {
        return clickPrivacyPopupButton()
    }

    /**
     * 勾选隐私协议（坐标点击，Unity 游戏不响应无障碍节点点击）
     *
     * 修复：findPrivacyCheckBox 用 bounds 硬编码范围 [100..130, 920..970]
     * 在不同分辨率下找不到 → 加 tapPercent 兜底（勾选框通常在屏幕左下角 ~(0.1, 0.94)）
     */
    suspend fun checkPrivacyPolicy(): Boolean {
        val checkBox = findPrivacyCheckBox()
        if (checkBox != null) {
            Log.d(TAG, "找到隐私勾选框节点, isChecked=${checkBox.isChecked}")
            if (checkBox.isChecked) {
                Log.d(TAG, "✅ 隐私协议已勾选")
                return true
            }
            val rect = android.graphics.Rect()
            checkBox.getBoundsInScreen(rect)
            val cx = rect.centerX()
            val cy = rect.centerY()
            Log.d(TAG, "节点坐标点击勾选框: ($cx, $cy)")
            val result = service.clickAt(cx, cy)
            delay(200)
            return result
        }

        // ❌ 节点找不到 → 坐标兜底（隐私勾选框位置相对固定：左下 10%, 底部往上 6%）
        Log.w(TAG, "未找到隐私勾选框节点，用坐标兜底点击...")
        tapPercent(0.10f, 0.94f)
        delay(200)
        return true
    }

    // ==================== 账号登录切换 ====================

    suspend fun switchToAccountLogin(): Boolean {
        Log.d(TAG, "检查是否需要切换到账号登录...")
        val switchBtn = findAccountLoginSwitchWithRetry()
        if (switchBtn != null) {
            Log.d(TAG, "当前是手机号登录，切换到账号登录")
            return clickNodeSafe(switchBtn)
        }
        Log.d(TAG, "已经是账号登录页面")
        return true
    }

    // ==================== ⭐ 核心优化：条件等待版 login() ====================

    /**
     * 优化后的完整登录流程
     *
     * 核心改进：
     *   - 所有页面跳转后的硬编码 delay → waitForImageOpencv 条件等待
     *     （页面快则立即继续，页面慢则最多等 timeoutMs）
     *   - findXxxWithRetry intervalMs 从 1000 → 300，更灵敏
     *   - clearAndInput 中间 delay 从 300 → 150
     *   - 修复 clickEnterGame 第一次匹配结果没用的 bug
     *
     * 原来最坏耗时：~9500ms 硬 delay + 各种轮询
     * 优化后：条件等待，页面加载正常情况下 ~3-5s 完成
     */
    suspend fun login(username: String, password: String): Boolean {
        Log.d(TAG, "========== 开始登录流程 ==========")
        Log.d(TAG, "账号: $username")

        // 前置 1: 图像识别确保在登录页（识别不到 → forceStop + 重启游戏）
        if (!ensureOnLoginPage()) {
            service.log("❌ 无法进入登录页")
            return false
        }

        // 前置 2: HOME + launchGame 热刷新节点树
        // Unity SurfaceView 原生 UI 层节点树不稳定，HOME 拉回来强制无障碍框架重扫
        service.refreshNodeTreeByBackgroundSwitch()
        delay(500)
        val root = service.rootInActiveWindow
        Log.d(TAG, "HOME 刷新后节点树: childCount=${root?.childCount ?: "null"}")

        // 1. 切换账号登录（内部 findXxxWithRetry 会自行轮询，找到立即返回）
        service.sendStatusUpdate("步骤1/7: 切换到账号登录...")
        if (!switchToAccountLogin()) return false

        // 2. 勾选隐私协议（坐标点击后不需要额外 delay）
        service.sendStatusUpdate("步骤2/7: 勾选隐私政策...")
        checkPrivacyPolicy()

        // 3. 输入账号（clearAndInput 内部 150ms，足够 EditText 响应）
        service.sendStatusUpdate("步骤3/7: 输入账号...")
        if (!inputUsername(username)) return false

        // 4. 输入密码
        service.sendStatusUpdate("步骤4/7: 输入密码...")
        if (!inputPassword(password)) return false

        // 5. 点击登录
        service.sendStatusUpdate("步骤5/7: 点击登录...")
        if (!clickLoginButton()) return false

        // 5b. 兜底：如果点登录后立即弹隐私协议"我已知晓" → 先关掉再继续
        // （隐私弹窗就是在登录页弹的，此时还没跳转）
        delay(300)  // 等弹窗出现
        if (dismissPrivacyPopup()) {
            Log.w(TAG, "检测到隐私协议弹窗，点击「我已知晓」后继续")
            delay(300)
        }

        // ⭐ 关键修复：登录跳转后**只等 RUN_GAME_TEMPLATE 或 HOME_TEMPLATE**
        // ❌ 不能用 BACK_TEMPLATE 判断——它在登录页本身就存在！
        // ⚠️ 阈值从 0.8 降到 0.6 —— forceStop 重启后模板置信度只有 0.6 左右
        val runGameReady = waitForImageOpencv(
            templateFileName = RUN_GAME_TEMPLATE,
            threshold = 0.6f,
            timeoutMs = 5000,
            intervalMs = 300
        ) || isOcrLoginTransitionPage()  // OCR fallback
        if (runGameReady) {
            Log.d(TAG, "✅ 登录跳转成功，已出现「进入游戏」按钮")
        } else {
            // RUN_GAME_TEMPLATE 没出现 → 可能是：
            //   a) 绑定手机号页面 → 点返回跳过
            //   b) 另一个隐私弹窗 → 再 dismiss 一次
            //   c) 登录失败还在登录页 → BACK_TEMPLATE 还在但我们不关心
            Log.w(TAG, "⚠️ 未检测到「进入游戏」按钮，尝试处理可能的中间页面...")
            clickfanhuiButton()  // 可能是绑定手机号页（也可能什么都没有，返回 false 不影响）
            delay(300)
            dismissPrivacyPopup()  // 再兜底一次
            delay(300)

            // 再等一次 RUN_GAME_TEMPLATE（还是 0.6 阈值 + OCR fallback）
            val retry = waitForImageOpencv(
                templateFileName = RUN_GAME_TEMPLATE,
                threshold = 0.6f,
                timeoutMs = 5000,
                intervalMs = 300
            ) || isOcrLoginTransitionPage()
            if (!retry) {
                Log.w(TAG, "⚠️ 两次等待都没出现「进入游戏」按钮，继续尝试点击进入...")
            }
        }

        // 7. 点击进入游戏（如果 RUN_GAME_TEMPLATE 已出现，clickEnterGame 会立即匹配到）
        service.sendStatusUpdate("步骤7/7: 点击进入游戏...")
        if (!clickEnterGame()) {
            Log.w(TAG, "⚠️ 进入游戏点击失败，继续等待首页...")
        }

        // ⭐ 条件等待首页出现（替代 delay(3000)）
        val homeArrived = waitForImageOpencv(
            templateFileName = "templates/home_page/popups1.png",
            timeoutMs = 5000,
            intervalMs = 300
        ) || waitForImageOpencv(
            templateFileName = HomePage.HOME_TEMPLATE,
            timeoutMs = 8000,
            intervalMs = 300
        )
        if (!homeArrived) {
            Log.w(TAG, "⚠️ 进入游戏等待超时，首页未检测到")
        }

        Log.d(TAG, "========== 登录流程结束 ==========")
        delay(3000)
        return true
    }
}
