package com.gameauto.pages

import android.os.Bundle
import android.util.Log
import android.view.accessibility.AccessibilityNodeInfo
import com.gameauto.service.GameAccessibilityService
import com.gameauto.utils.ImageUtils
import com.gameauto.utils.ImageUtilsOpencv
import kotlin.coroutines.cancellation.CancellationException

/**
 * 登录页面对象
 * 
 * 登录流程：
 * 1. 检测是否在登录页面（图像识别）
 * 2. 如果是手机号登录，切换到账号登录（点击"账号登录"按钮）
 * 3. 勾选隐私协议
 * 4. 输入账号
 * 5. 输入密码
 * 6. 点击登录
 * 7. 点击进入游戏
 */
class LoginPage(service: GameAccessibilityService) : BasePage(service) {
    
    companion object {
        const val TAG = "LoginPage"
        
        // 登录页面模板图片
        const val LOGIN_PAGE_TEMPLATE = "templates/login_page/login_page.png"
        const val LOGIN_BUTTON_TEMPLATE = "templates/login_page/login_button.png"
        // 进入游戏
        const val RUN_GAME_TEMPLATE = "templates/login_page/run_game.png"
        const val GO_GAME_TEMPLATE = "templates/login_page/goGame.png"

        // 返回按钮模板-跳过绑定手机号
        const val BACK_TEMPLATE = "templates/login_page/back.png"




        // 点击进入游戏区域
        private val RUN_GAME_REGION = ImageUtilsOpencv.Region(
            x = 200,
            y = 880,
            width = 350,
            height = 300
        )


        // 跳过绑定手机号区域
        private val BACK_REGION = ImageUtilsOpencv.Region(
            x = 50,
            y = 230,
            width = 150,
            height = 135
        )


    }

    /**
     * 检测是否在登录页面（图像识别）
     * 使用全图匹配
     */
    override suspend fun isCurrentPage(): Boolean {
        Log.d(TAG, "isCurrentPage: 开始检测登录页面...")
        val result = hasImageOpencv(LOGIN_PAGE_TEMPLATE, threshold = 0.8f)
        Log.d(TAG, "isCurrentPage: 检测结果=$result")
        return result
    }

    /**
     * 查找"账号登录"切换按钮（从手机号登录切换到账号登录）
     * text="账号登录"
     */
    fun findAccountLoginSwitch(): AccessibilityNodeInfo? {
        val root = service.rootInActiveWindow ?: return null
        return findNodeByCondition(root) { node ->
            node.className?.toString()?.contains("TextView") == true &&
            node.text?.toString() == "账号登录"
        }
    }

    /**
     * 查找"账号登录"切换按钮（带重试）
     */
    suspend fun findAccountLoginSwitchWithRetry(maxRetries: Int = 5, intervalMs: Long = 1000): AccessibilityNodeInfo? {
        for (i in 1..maxRetries) {
            val btn = findAccountLoginSwitch()
            if (btn != null) {
                Log.d(TAG, "找到账号登录切换按钮 (第${i}次尝试)")
                return btn
            }
            // 也检查是否已经是账号登录页面（有账号输入框说明已经是了）
            val usernameField = findUsernameField()
            if (usernameField != null) {
                Log.d(TAG, "已经是账号登录页面（找到账号输入框）")
                return null  // 返回 null 表示不需要切换
            }
            Log.d(TAG, "未找到账号登录切换按钮，第${i}/${maxRetries}次重试...")
            delay(intervalMs)
        }
        return null
    }

    /**
     * 切换到账号登录（如果是手机号登录页面）
     * 如果已经是账号登录页面，则跳过
     */
    suspend fun switchToAccountLogin(): Boolean {
        Log.d(TAG, "检查是否需要切换到账号登录...")
        
        val switchBtn = findAccountLoginSwitchWithRetry()
        if (switchBtn != null) {
            Log.d(TAG, "当前是手机号登录，点击切换到账号登录")
            return clickNodeSafe(switchBtn)
        }
        
        Log.d(TAG, "已经是账号登录页面，无需切换")
        return true
    }

    /**
     * 查找账号输入框
     * hint="账号（6-36位数字或字母）"
     */
    fun findUsernameField(): AccessibilityNodeInfo? {
        val root = service.rootInActiveWindow ?: return null
        return findEditTextByHint(root, "账号")
    }

    /**
     * 查找账号输入框（带重试，用于游戏刚启动时节点树可能未就绪的情况）
     */
    suspend fun findUsernameFieldWithRetry(maxRetries: Int = 5, intervalMs: Long = 1000): AccessibilityNodeInfo? {
        for (i in 1..maxRetries) {
            val field = findUsernameField()
            if (field != null) {
                Log.d(TAG, "找到账号输入框 (第${i}次尝试)")
                return field
            }
            Log.d(TAG, "未找到账号输入框，第${i}/${maxRetries}次重试...")
            delay(intervalMs)
        }
        Log.e(TAG, "重试${maxRetries}次后仍未找到账号输入框")
        return null
    }

    /**
     * 查找密码输入框
     * hint="密码（6-18位数字或字母）"
     */
    fun findPasswordField(): AccessibilityNodeInfo? {
        val root = service.rootInActiveWindow ?: return null
        return findEditTextByHint(root, "密码")
    }

    /**
     * 查找密码输入框（带重试）
     */
    suspend fun findPasswordFieldWithRetry(maxRetries: Int = 5, intervalMs: Long = 1000): AccessibilityNodeInfo? {
        for (i in 1..maxRetries) {
            val field = findPasswordField()
            if (field != null) {
                Log.d(TAG, "找到密码输入框 (第${i}次尝试)")
                return field
            }
            Log.d(TAG, "未找到密码输入框，第${i}/${maxRetries}次重试...")
            delay(intervalMs)
        }
        Log.e(TAG, "重试${maxRetries}次后仍未找到密码输入框")
        return null
    }

    /**
     * 通过 hint 关键词查找 EditText
     */
    private fun findEditTextByHint(root: AccessibilityNodeInfo, keyword: String): AccessibilityNodeInfo? {
        return findNodeByCondition(root) { node ->
            node.className?.toString()?.contains("EditText") == true &&
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                node.hintText?.toString()?.contains(keyword) == true
            } else {
                false
            }
        }
    }

    /**
     * 查找登录按钮
     * text="登录"
     */
    fun findLoginButton(): AccessibilityNodeInfo? {
        val root = service.rootInActiveWindow ?: return null
        return findNodeByCondition(root) { node ->
            node.className?.toString()?.contains("Button") == true &&
            node.text?.toString() == "登录"
        }
    }

    fun findFanhuiButton(): AccessibilityNodeInfo? {
        val root = service.rootInActiveWindow ?: return null
        // ✅ 直接用 text 查找
        return root.findAccessibilityNodeInfosByText("fanhui")?.firstOrNull()
    }

    /**
     * 查找隐私协议勾选框
     * bounds 在 [106,946][124,962] 附近的 Image
     */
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

    /**
     * 递归查找满足条件的节点
     */
    private fun findNodeByCondition(root: AccessibilityNodeInfo, condition: (AccessibilityNodeInfo) -> Boolean): AccessibilityNodeInfo? {
        if (condition(root)) return root
        
        for (i in 0 until root.childCount) {
            val child = root.getChild(i) ?: continue
            val result = findNodeByCondition(child, condition)
            if (result != null) return result
        }
        return null
    }

    /**
     * 输入账号
     */
    suspend fun inputUsername(username: String): Boolean {
        Log.d(TAG, "输入账号: $username")
        
        val field = findUsernameFieldWithRetry()
        if (field == null) {
            Log.e(TAG, "未找到账号输入框")
            return false
        }
        
        Log.d(TAG, "找到账号输入框")
        clearAndInput(field, username)
        return true
    }

    /**
     * 输入密码
     */
    suspend fun inputPassword(password: String): Boolean {
        Log.d(TAG, "输入密码")
        
        val field = findPasswordFieldWithRetry()
        if (field == null) {
            Log.e(TAG, "未找到密码输入框")
            return false
        }
        
        Log.d(TAG, "找到密码输入框")
        clearAndInput(field, password)
        return true
    }

    /**
     * 清空并输入文本
     */
    private suspend fun clearAndInput(field: AccessibilityNodeInfo, text: String) {
        // 清空
        val args = Bundle()
        args.putString(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, "")
        field.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
        delay(300)
        
        // 输入
        args.putString(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        field.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
    }

    /**
     * 点击登录按钮（XML 定位）
     */
    suspend fun clickLoginButton(): Boolean {
        Log.d(TAG, "点击登录按钮")

        val btn = findLoginButton()
        if (btn != null) {
            Log.d(TAG, "找到登录按钮，尝试点击")
            val clicked = clickNodeSafe(btn)
            if (clicked) {
                Log.d(TAG, "✅ XML 点击登录成功")
                return true
            } else {
                Log.w(TAG, "XML 点击失败，尝试图像识别")
            }
        } else {
            Log.w(TAG, "XML 未找到登录按钮，尝试图像识别")
        }

        // 备用：图像识别
        val result = clickImageOpencv(
            templateFileName = LOGIN_BUTTON_TEMPLATE,
            threshold = 0.8f,
            timeoutMs = 1000
        )
        if (result) {
            Log.d(TAG, "✅ 图像识别点击登录成功")
        } else {
            Log.w(TAG, "❌ 图像识别点击登录失败")
        }
        return result
    }



    suspend fun clickfanhuiButton(): Boolean {

        Log.d(TAG, "识别找返回按钮")
        val backClick = clickImageOpencv(
            templateFileName = BACK_TEMPLATE,
            region = BACK_REGION,
            timeoutMs = 1000,
            threshold = 0.8f
        )
        if (backClick){
            Log.d(TAG, "通过图像识别点击返回按钮")
            return true
        }

        return false
    }

    /**
     * 查找隐私协议弹窗按钮
     * class="android.widget.Button" text="我已知晓" bounds=[140,866][580,944]
     */
    fun findPrivacyPopupButton(): AccessibilityNodeInfo? {
        val root = service.rootInActiveWindow ?: return null
        return findNodeByCondition(root) { node ->
            node.className?.toString()?.contains("Button") == true &&
            node.text?.toString() == "我已知晓"
        }
    }

    /**
     * 点击隐私协议弹窗的「我已知晓」按钮
     */
    suspend fun clickPrivacyPopupButton(): Boolean {
        Log.d(TAG, "点击隐私弹窗「我已知晓」按钮")
        val btn = findPrivacyPopupButton()
        if (btn != null) {
            Log.d(TAG, "找到「我已知晓」按钮")
            return clickNodeSafe(btn)
        }
        Log.d(TAG, "未找到「我已知晓」按钮，弹窗不存在")
        return false
    }

    /**
     * 关闭"未勾选隐私协议"弹窗（兜底用）
     * 
     * @return 是否找到并关闭了弹窗
     */
    suspend fun dismissPrivacyPopup(): Boolean {
        return clickPrivacyPopupButton()
    }

    /**
     * 勾选隐私协议
     * 
     * 直接使用坐标点击（游戏 Image 节点不响应无障碍 ACTION_CLICK）
     */
    fun checkPrivacyPolicy(): Boolean {
        Log.d(TAG, "勾选隐私协议")
        
        val checkBox = findPrivacyCheckBox()
        if (checkBox != null) {
            Log.d(TAG, "找到隐私勾选框, isClickable=${checkBox.isClickable}, isChecked=${checkBox.isChecked}")
            
            // 如果已经勾选，直接返回成功
            if (checkBox.isChecked) {
                Log.d(TAG, "✅ 隐私协议已勾选，无需操作")
                return true
            }
            
            // 坐标点击（Unity 游戏不响应无障碍节点点击，必须用 dispatchGesture）
            val rect = android.graphics.Rect()
            checkBox.getBoundsInScreen(rect)
            val centerX = rect.centerX()
            val centerY = rect.centerY()
            Log.d(TAG, "坐标点击勾选框: ($centerX, $centerY)")
            return service.clickAt(centerX, centerY)
        }
        
        Log.w(TAG, "未找到隐私勾选框")
        return false
    }

    /**
     * 点击进入游戏按钮（区域图像识别）
     * 搜索区域: x=200, y=880, width=350, height=300
     */
    suspend fun clickEnterGame(): Boolean {
        // 通过 BasePage.clickImage() 完成「区域截图 + 模板匹配 + 点击」
        // 搜索区域 (200, 880, 350x300) 是进入游戏按钮在屏幕上的大致位置
        // 区域搜索进入游戏按钮（200,880 起点，350x300 范围）
        clickImageOpencv(
            templateFileName = RUN_GAME_TEMPLATE,
            region = null,
            timeoutMs = 1000,
            threshold = 0.9f
        )



        val clicked = clickImageOpencv(
            templateFileName = GO_GAME_TEMPLATE,
            region = RUN_GAME_REGION,
            timeoutMs = 1000,
            threshold = 0.9f
        )
        if (clicked){
            Log.w(TAG, "opencv点击进入游戏 成功")
            return true
        }
        val clickedOld = clickImageOld(
            templateFileName = GO_GAME_TEMPLATE,
            region = null,
            timeoutMs = 1000,
            threshold = 0.8f
        )
        if (clickedOld){
            Log.w(TAG, "原生识别点击进入游戏成功")
            return true
        }else{
            Log.w(TAG, "坐标点击进入游戏")
            tapPercent(0.5f, 0.78f)
            return true
        }
    }

    /**
     * 执行完整登录流程
     */
    suspend fun login(username: String, password: String): Boolean {
        Log.d(TAG, "========== 开始登录流程 ==========")
        Log.d(TAG, "账号: $username")
        // ✅ 先检查节点树是否有效，如果无效则切换后台刷新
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
        // 注：登录页检测和节点树等待已在 TaskRunner.prepareGame 中完成，这里直接走 XML 操作
        
        // 1. 切换到账号登录（如果是手机号登录）
        service.sendStatusUpdate("步骤1/7: 切换到账号登录...")
        switchToAccountLogin()
        delay(1000)
        
        // 2. 勾选隐私政策
        service.sendStatusUpdate("步骤2/7: 勾选隐私政策...")
        checkPrivacyPolicy()
        delay(500)
        
        // 3. 输入账号
        service.sendStatusUpdate("步骤3/7: 输入账号...")
        if (!inputUsername(username)) {
            Log.e(TAG, "输入账号失败")
            return false
        }
        delay(500)
        
        // 4. 输入密码
        service.sendStatusUpdate("步骤4/7: 输入密码...")
        if (!inputPassword(password)) {
            Log.e(TAG, "输入密码失败")
            return false
        }

        delay(500)
        // 5. 点击登录按钮
        service.sendStatusUpdate("步骤5/7: 点击登录...")
        if (!clickLoginButton()) {
            Log.e(TAG, "点击登录按钮失败")
            return false
        }

        // 5b. 兜底：检测"未勾选隐私协议"弹窗
        delay(800)
        if (dismissPrivacyPopup()) {
            Log.w(TAG, "检测到未勾选隐私协议弹窗，重新勾选后重试登录")
            delay(300)
            checkPrivacyPolicy()
            delay(300)
        }


        delay(500)
        // 5. 点击跳过绑定手机号按钮
        service.sendStatusUpdate("步骤6/7: 跳过绑定手机号点击返回...")
        if (!clickfanhuiButton()) {
            Log.e(TAG, "点击跳过绑定手机号返回按钮失败，继续流程")
        }


        
        // 6. 等待并点击进入游戏
        delay(1000)
        service.sendStatusUpdate("步骤7/7: 点击进入游戏...")
        Log.d(TAG, "========== 点击进入游戏 ==========")


        if (clickEnterGame()) {
            Log.d(TAG, "========== 登录流程完成 ==========")
            delay(3000)
        }


        return true


    }
}
