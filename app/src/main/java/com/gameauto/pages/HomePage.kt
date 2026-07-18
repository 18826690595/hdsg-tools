package com.gameauto.pages

import android.util.Log
import com.gameauto.service.GameAccessibilityService
import com.gameauto.utils.ImageUtils

/**
 * 游戏首页页面对象（导航中心）
 */
class HomePage(service: GameAccessibilityService) : BasePage(service) {

    companion object {
        const val TAG = "HomePage"

        // 强制弹窗1
        const val HOME_PAGE_POUPS1 = "templates/home_page/popups1.png"
        // 强制弹窗2
        const val HOME_PAGE_POUPS2 = "templates/home_page/popups2.png"
        // 联系客服弹窗（每周弹）
        const val HOME_PAGE_POUPS3 = "templates/home_page/popups3.png"

        // 好友入口
        const val HOME_PAGE_FRIENDS = "templates/home_page/friends.png"
        // 聊天入口
        const val HOME_PAGE_CHAT = "templates/home_page/chat_page.png"
        // vip入口
        const val HOME_PAGE_VIP = "templates/home_page/vip.png"

        // 弹窗1搜索区域
        private val POPUP2_REGION = ImageUtils.Region(
            x = 500,
            y = 180,
            width = 300,
            height = 380
        )

        // 弹窗2搜索区域
        private val POUPS1_REGION = ImageUtils.Region(
            x = 620,
            y = 210,
            width = 80,
            height = 80
        )

        // 所有弹窗模板
        private val POPUP_TEMPLATES = listOf(
            HOME_PAGE_POUPS1,
            HOME_PAGE_POUPS2,
            HOME_PAGE_POUPS3
        )

        // 首页导航元素位置（百分比）
        const val MAIL_ICON_X = 0.93f
        const val MAIL_ICON_Y = 0.96f
        const val ARENA_ICON_X = 0.85f
        const val ARENA_ICON_Y = 0.70f
        const val DUNGEON_ICON_X = 0.50f
        const val DUNGEON_ICON_Y = 0.80f
        const val ACTIVITY_ICON_X = 0.15f
        const val ACTIVITY_ICON_Y = 0.70f

        // 首页特征元素
        const val HOME_TEMPLATE = "templates/home_page/home_page.png"
    }

    // ==================== 检测方法 ====================

    /**
     * 检测是否在首页（实现 BasePage 的抽象方法）
     */
    override suspend fun isCurrentPage(): Boolean {
        return inHome()
    }

    /**
     * 纯检测是否在首页（不改变页面状态）
     * - 不滑动
     * - 不关闭弹窗
     * - 只做图像识别
     */
    suspend fun inHome(): Boolean {
        Log.d(TAG, "检测是否在首页")

        val hasHomeIcon = hasImageInRegion(
            templateFileName = HOME_TEMPLATE,
            region = ImageUtils.Region(
                x = 200,
                y = 510,
                width = 300,
                height = 380
            ),
            threshold = 0.8f
        )

        if (hasHomeIcon) {
            Log.d(TAG, "✅ 通过图像识别检测到首页")
            return true
        }

        Log.d(TAG, "❌ 当前不在首页")
        return false
    }

    // ==================== 导航方法 ====================

    /**
     * 快速返回首页（任务执行中使用）
     * - 滑动到最左
     * - 点击返回主城
     * - 不等待弹窗
     */
    suspend fun goHomeFast(): Boolean {
        Log.d(TAG, "快速返回首页")

        // 滑动到最左
        swipeBy(x = 200, y = 600, deltaX = 600, deltaY = 20, duration = 300)

        // 检查是否已在首页
        if (inHome()) {
            Log.d(TAG, "已在首页")
            return true
        }

        // 尝试返回首页，最多 5 次
        var retryCount = 0
        while (!inHome() && retryCount < 5) {
            Log.d(TAG, "尝试返回首页，第 ${retryCount + 1} 次")
            tapPercent(0.035f, 0.96f)
            delay(500)
            retryCount++
        }

        val success = inHome()
        if (success) {
            Log.d(TAG, "✅ 成功回到首页")
        } else {
            Log.w(TAG, "⚠️ 无法回到首页")
        }
        return success
    }

    /**
     * 完整版：确保在首页（登录后使用）
     * - 快速返回首页
     * - 持续检测并关闭弹窗
     */
    suspend fun goHome(): Boolean {
        Log.d(TAG, "确保在首页（完整版）")

        // 先快速返回首页
        if (!goHomeFast()) {
            Log.w(TAG, "无法回到首页")
            return false
        }

        // 持续检测弹窗 10 秒
        Log.d(TAG, "检测弹窗（持续 10 秒）...")
        closePopup(timeout = 10000L)

        return true
    }

    /**
     * 确保首页干净（持续检测弹窗）
     * 专门用于需要确保页面干净的场景
     */
    suspend fun ensureHomePageClean(timeoutMs: Long = 10000L): Boolean {
        Log.d(TAG, "确保首页干净（持续检测弹窗 ${timeoutMs}ms）...")

        // 先回到首页
        if (!goHomeFast()) {
            Log.w(TAG, "无法回到首页")
            return false
        }

        // 持续检测弹窗
        val popupClosed = closePopup(timeout = timeoutMs)
        if (popupClosed) {
            Log.d(TAG, "✅ 弹窗已关闭")
        } else {
            Log.d(TAG, "⏳ 未检测到弹窗")
        }

        return true
    }

    // ==================== 弹窗处理方法 ====================

    /**
     * 关闭弹窗（快速检测一次）
     */
    suspend fun closePopup(): Boolean {
        Log.d(TAG, "快速检测并关闭弹窗...")

        val results = POPUP_TEMPLATES.map { template ->
            val closed = clickImage(
                templateFileName = template,
                region = POPUP2_REGION,
                threshold = 0.8f
            )
            if (closed) {
                Log.d(TAG, "✅ 关闭了弹窗: $template")
            }
            closed
        }

        val closedCount = results.count { it }
        Log.d(TAG, "共关闭了 $closedCount/${results.size} 个弹窗")
        return results.all { it }
    }

    /**
     * 关闭弹窗（持续检测）
     * @param timeout 最大等待时间（毫秒）
     * @return true-弹窗已关闭，false-超时
     */
    suspend fun closePopup(timeout: Long = 10000L): Boolean {
        Log.d(TAG, "持续检测并关闭弹窗...（最长 ${timeout}ms）")

        val startTime = System.currentTimeMillis()
        var popup1Closed = false
        var popup2ClosedCount = 0

        while (System.currentTimeMillis() - startTime < timeout) {
            Log.d(TAG, "⏳ 检测弹窗...")

            // ========== 1. 优先处理弹窗1（遮挡层） ==========
            if (!popup1Closed) {
                val hasPopup1 = hasImageInRegion(
                    templateFileName = HOME_PAGE_POUPS1,
                    region = ImageUtils.Region(380, 820, 250, 100),
                    threshold = 0.8f
                )

                if (hasPopup1) {
                    Log.d(TAG, "✅ 检测到弹窗1，执行返回操作")
                    if (goBack()) {
                        popup1Closed = true
                        delay(500)
                        Log.d(TAG, "✅ 弹窗1已关闭")
                        continue
                    }
                } else {
                    popup1Closed = true
                    Log.d(TAG, "未检测到弹窗1")
                }
            }

            // ========== 2. 检测并关闭弹窗2 ==========
            if (popup1Closed) {
                val closed2 = clickByImageGrayscale(
                    templateFileName = HOME_PAGE_POUPS2,
                    region = POUPS1_REGION,
                    threshold = 0.4f
                )

                if (closed2) {
                    popup2ClosedCount++
                    Log.d(TAG, "✅ 关闭弹窗2（第 ${popup2ClosedCount} 次）")
                    if (popup2ClosedCount >= 2) {
                        Log.d(TAG, "✅ 弹窗2已完全关闭")
                        return true
                    }
                    delay(300)
                } else {
                    if (popup2ClosedCount > 0) {
                        Log.d(TAG, "✅ 弹窗2已关闭完成")
                        return true
                    }
                    if (System.currentTimeMillis() - startTime > 1500) {
                        Log.d(TAG, "弹窗2未出现（今日不再提醒）")
                        return true
                    }
                }
            }

            delay(300)
        }

        Log.d(TAG, "⏳ 弹窗检测超时")
        return popup1Closed
    }

    // ==================== 页面入口方法 ====================

    /**
     * 进入邮件页面
     */
    suspend fun enterEmail(): EmailPage {
        Log.d(TAG, "进入邮件页面")

        if (!goHomeFast()) {
            Log.w(TAG, "无法回到首页，进入邮件页面可能失败")
        }

        clickMailIcon()
        delay(1000)
        return EmailPage(service, this)
    }

    /**
     * 进入竞技场页面
     */
    suspend fun enterArena(): ArenaPage {
        Log.d(TAG, "进入竞技场页面")

        if (!goHomeFast()) {
            Log.w(TAG, "无法回到首页，进入竞技场可能失败")
        }

        clickArenaIcon()
        delay(1000)
        return ArenaPage(service, this)
    }

    /**
     * 进入副本页面
     */
    suspend fun enterDungeon(): DungeonPage {
        Log.d(TAG, "进入副本页面")

        if (!goHomeFast()) {
            Log.w(TAG, "无法回到首页，进入副本可能失败")
        }

        clickDungeonIcon()
        delay(1000)
        return DungeonPage(service, this)
    }

    /**
     * 进入活动页面
     */
    suspend fun enterActivity(): ActivityPage {
        Log.d(TAG, "进入活动页面")

        if (!goHomeFast()) {
            Log.w(TAG, "无法回到首页，进入活动可能失败")
        }

        clickActivityIcon()
        delay(1000)
        return ActivityPage(service, this)
    }

    /**
     * 进入好友页面
     */
    suspend fun enterFriend(): FriendPage? {
        if (!goHomeFast()) {
            Log.w(TAG, "无法回到首页")
            return null
        }

        val clickButtonIcon = clickByImageInRegion(
            templateFileName = HOME_PAGE_FRIENDS,
            region = ImageUtils.Region(
                x = 10,
                y = 820,
                width = 80,
                height = 300
            ),
            threshold = 0.8f
        )

        if (clickButtonIcon) {
            Log.d(TAG, "✅ 通过图像识别点击好友入口")
            return FriendPage(service)
        }
        return null
    }

    /**
     * 进入聊天页面
     */
    suspend fun enterChat(): ChatPage? {
        if (!goHomeFast()) {
            Log.w(TAG, "无法回到首页")
            return null
        }

        val clickButtonIcon = clickByImageInRegion(
            templateFileName = HOME_PAGE_CHAT,
            region = ImageUtils.Region(
                x = 10,
                y = 820,
                width = 80,
                height = 300
            ),
            threshold = 0.8f
        )

        if (clickButtonIcon) {
            Log.d(TAG, "✅ 通过图像识别点击聊天入口")
            delay(1000)
            return ChatPage(service)
        }

        Log.d(TAG, "❌ 点击聊天入口失败")
        return null
    }

    /**
     * 进入设置页面
     */
    suspend fun enterSetting(): SettingsPage? {
        if (!goHomeFast()) {
            Log.w(TAG, "无法回到首页")
            return null
        }

        tapPercent(0.04f, 0.05f)
        return SettingsPage(service)
    }

    /**
     * 进入VIP页面
     */
    suspend fun enterVip(): VipPage? {
        if (!goHomeFast()) {
            Log.w(TAG, "无法回到首页")
            return null
        }
        delay(300)

        tapPercent(0.08f, 0.1f)
        Log.d(TAG, "点击vip入口")
        delay(300)
        return VipPage(service)
    }

    // ==================== 私有方法：点击各图标 ====================

    private fun clickMailIcon(): Boolean {
        Log.d(TAG, "点击邮件图标")

        val mailBtn = findNodeByText("邮件") ?: findNodeByDesc("邮件")
        if (mailBtn != null && clickNodeSafe(mailBtn)) {
            return true
        }

        if (clickByTemplateFile("mail_icon.png", 0.8f)) {
            return true
        }

        return tapPercent(MAIL_ICON_X, MAIL_ICON_Y)
    }

    private fun clickArenaIcon(): Boolean {
        Log.d(TAG, "点击竞技场图标")

        val arenaBtn = findNodeByText("竞技场") ?: findNodeByText("竞技")
        if (arenaBtn != null && clickNodeSafe(arenaBtn)) {
            return true
        }

        if (clickByTemplateFile("arena_icon.png", 0.8f)) {
            return true
        }

        return tapPercent(ARENA_ICON_X, ARENA_ICON_Y)
    }

    private fun clickDungeonIcon(): Boolean {
        Log.d(TAG, "点击副本图标")

        val dungeonBtn = findNodeByText("副本") ?: findNodeByText("挑战")
        if (dungeonBtn != null && clickNodeSafe(dungeonBtn)) {
            return true
        }

        if (clickByTemplateFile("dungeon_icon.png", 0.8f)) {
            return true
        }

        return tapPercent(DUNGEON_ICON_X, DUNGEON_ICON_Y)
    }

    private fun clickActivityIcon(): Boolean {
        Log.d(TAG, "点击活动图标")

        val activityBtn = findNodeByText("活动") ?: findNodeByText("福利")
        if (activityBtn != null && clickNodeSafe(activityBtn)) {
            return true
        }

        if (clickByTemplateFile("activity_icon.png", 0.8f)) {
            return true
        }

        return tapPercent(ACTIVITY_ICON_X, ACTIVITY_ICON_Y)
    }
}