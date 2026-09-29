package com.gameauto.pages

import android.os.Bundle
import android.util.Log
import android.view.accessibility.AccessibilityNodeInfo
import com.gameauto.service.GameAccessibilityService
import com.gameauto.utils.ImageUtilsOpencv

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
        return hasImageOpencv(LOGIN_PAGE_TEMPLATE, threshold = 0.8f)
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

    // ==================== 点击操作 ====================

    /**
     * 点击登录按钮（先 XML 节点，失败再图像识别）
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
            threshold = 0.8f,
            timeoutMs = 1000
        )
        Log.d(TAG, if (result) "✅ 图像识别点击登录成功" else "❌ 图像识别点击登录失败")
        return result
    }

    /**
     * 点击跳过绑定手机号返回按钮
     */
    suspend fun clickfanhuiButton(): Boolean {
        Log.d(TAG, "点击跳过绑定返回按钮")
        return clickImageOpencv(
            templateFileName = BACK_TEMPLATE,
            region = BACK_REGION,
            timeoutMs = 1000,
            threshold = 0.8f
        )
    }

    /**
     * 点击进入游戏按钮（修复 bug：之前第一次 RUN_GAME_TEMPLATE 匹配结果没用）
     * 策略：先搜 GO_GAME_TEMPLATE（精确区域），失败兜底坐标点击
     */
    suspend fun clickEnterGame(): Boolean {
        Log.d(TAG, "点击进入游戏")

        // 主路径：精确区域搜 GO_GAME_TEMPLATE
        val clicked = clickImageOpencv(
            templateFileName = GO_GAME_TEMPLATE,
            region = RUN_GAME_REGION,
            timeoutMs = 2000,
            threshold = 0.9f
        )
        if (clicked) {
            Log.d(TAG, "✅ OpenCV 点击进入游戏成功")
            return true
        }

        // 兜底 1：全图搜 RUN_GAME_TEMPLATE
        val fallback1 = clickImageOpencv(
            templateFileName = RUN_GAME_TEMPLATE,
            region = null,
            timeoutMs = 1000,
            threshold = 0.9f
        )
        if (fallback1) {
            Log.d(TAG, "✅ OpenCV 兜底点击进入游戏成功")
            return true
        }

        // 兜底 2：原生识别
        val fallback2 = clickImageOld(
            templateFileName = GO_GAME_TEMPLATE,
            region = null,
            timeoutMs = 1000,
            threshold = 0.8f
        )
        if (fallback2) {
            Log.d(TAG, "✅ 原生识别点击进入游戏成功")
            return true
        }

        // 最终兜底：坐标点击屏幕下方中间
        Log.w(TAG, "所有模板匹配失败，坐标兜底点击进入游戏")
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

        // 前置：节点树检查
        val root = service.rootInActiveWindow
        if (root == null || root.childCount == 0) {
            Log.w(TAG, "⚠️ 节点树为空，切换后台刷新...")
            service.refreshNodeTreeByBackgroundSwitch()
            delay(1000)
        }
        service.log("等待节点树刷新...")
        if (!service.waitForNodeTreeReady(15000)) {
            service.log("⚠️ 节点树等待超时，尝试继续...")
        }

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
        val runGameReady = waitForImageOpencv(
            templateFileName = RUN_GAME_TEMPLATE,
            timeoutMs = 5000,
            intervalMs = 300
        )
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

            // 再等一次 RUN_GAME_TEMPLATE
            val retry = waitForImageOpencv(
                templateFileName = RUN_GAME_TEMPLATE,
                timeoutMs = 5000,
                intervalMs = 300
            )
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
        return true
    }
}
