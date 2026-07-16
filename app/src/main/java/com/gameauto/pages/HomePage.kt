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

        //联系客服弹窗（每周弹）
        const val HOME_PAGE_POUPS3 = "templates/home_page/popups3.png"

        // 好友入口
        const val HOME_PAGE_FRIENDS = "templates/home_page/friends.png"

        // 聊天入口
        const val HOME_PAGE_CHAT = "templates/home_page/chat_page.png"

        // 弹窗搜索区域
        private val POPUP_REGION = ImageUtils.Region(
            x = 500,
            y = 180,
            width = 300,
            height = 380
        )
        //所有弹窗放到一起
        private val POPUP_TEMPLATES = listOf(
            HOME_PAGE_POUPS1,
            HOME_PAGE_POUPS2,
            HOME_PAGE_POUPS3
        )

        // 首页导航元素位置（百分比）- 需要根据实际游戏调整
        const val MAIL_ICON_X = 0.93f
        const val MAIL_ICON_Y = 0.96f

        const val ARENA_ICON_X = 0.85f
        const val ARENA_ICON_Y = 0.70f

        const val DUNGEON_ICON_X = 0.50f
        const val DUNGEON_ICON_Y = 0.80f

        const val ACTIVITY_ICON_X = 0.15f
        const val ACTIVITY_ICON_Y = 0.70f




        
        // 首页特征元素
        const val HOME_TEMPLATE = "templates/home_page/home_page.png"  // 主城图标模板
    }

    /**
     * 检测是否在首页（实现 BasePage 的抽象方法）
     */
    override suspend fun isCurrentPage(): Boolean {
        return inHome()
    }

    /**
     * 检测是否在首页
     * 
     * 通过多种方式检测：
     * 1. 查找首页特征文字（主城、邮件等）
     * 2. 图像识别首页模板
     * 3. 检测特定区域的颜色特征
     * 
     * @return 是否在首页
     */
    suspend fun inHome(): Boolean {
        val swipeByhome = swipeBy(x = 200, y = 600, deltaX = 600, deltaY = 601, duration = 300)
        if (swipeByhome) {
            Log.d(TAG, "✅ 通过滑动到页面最左")
        }

        // 检测关闭弹窗（等待 10 秒，一旦关闭成功就立即返回）
        Log.d(TAG, "检测弹窗...")
        if (closePopup(timeout = 10000L)) {
            Log.d(TAG, "✅ 弹窗已关闭，继续检测首页")
        } else {
            Log.d(TAG, "⏳ 未检测到弹窗")
        }

        // 检测首页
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

    /**
     * 确保在首页
     * 
     * 如果不在首页，则执行返回操作直到回到首页
     * 支持多次返回，最多尝试 5 次
     * 
     * @return 是否成功回到首页
     */
    suspend fun goHome(): Boolean {
        Log.d(TAG, "确保在首页")
        
        if (inHome()) {
            Log.d(TAG, "已在首页，无需返回")
            return true
        }
        
        // 尝试返回首页，最多 5 次
        var retryCount = 0
        while (!inHome() && retryCount < 5) {
            Log.d(TAG, "尝试返回首页，第 ${retryCount + 1} 次")
            
            // 方式1：点击主城按钮
            //点击左下角返回主城
            tapPercent(0.035f,0.96f)

            
            delay(500)
            retryCount++
            

        }

        val success = inHome()
        if (success) {
            Log.d(TAG, "✅ 成功回到首页")
        } else {
            Log.w(TAG, "⚠️ 无法回到首页，可能需要人工干预")
        }

        return success
    }



    /**
     * 确保在首页且无弹窗
     *
     * 进入首页后持续检测 10 秒（弹窗约在 8 秒后出现，预留网络延迟余量）
     * 期间若有弹窗则关闭并重置计时，10 秒无弹窗才确认首页干净
     *
     * @return 是否成功进入无弹窗的首页
     */
    suspend fun ensureHomePageClean(timeoutMs: Long = 10_000): Boolean {
        Log.d(TAG, "确保首页无弹窗，最长等待 ${timeoutMs}ms...")

        // 先回到首页
        if (!goHome()) {
            Log.w(TAG, "无法回到首页")
            return false
        }

        val startTime = System.currentTimeMillis()
        val checkInterval = 1000L  // 每秒检测一次

        while (System.currentTimeMillis() - startTime < timeoutMs) {
            // 检测弹窗
            val popupClosed = closePopup()
            if (popupClosed) {
                Log.d(TAG, "检测到弹窗已关闭，重置等待计时")
                // 弹窗关闭后给一点缓冲，继续监测（可能有连续弹窗）
                delay(500)
                continue
            }

            // 确认仍在首页
            if (!inHome()) {
                Log.w(TAG, "检测期间离开了首页，尝试返回")
                goHome()
            }

            delay(checkInterval)
        }

        Log.d(TAG, "✅ 首页无弹窗确认完成")
        return true
    }

    //    关闭页面弹窗
    suspend fun closePopup(): Boolean {
        Log.d(TAG, "开始检测并关闭弹窗...")

        val results = POPUP_TEMPLATES.map { template ->
            val closed = clickImage(
                templateName = template,
                regionX = POPUP_REGION.x,
                regionY = POPUP_REGION.y,
                regionWidth = POPUP_REGION.width,
                regionHeight = POPUP_REGION.height,
                threshold = 0.8f
            )
            if (closed) {
                Log.d(TAG, "✅ 关闭了弹窗: $template")
            }
            closed
        }

        val closedCount = results.count { it }
        Log.d(TAG, "共关闭了 $closedCount/${results.size} 个弹窗")

        // 返回是否所有弹窗都处理成功（没有弹窗也返回 true）
        return results.all { it }
    }

    /**
     * 关闭弹窗（持续检测 10 秒）
     * @param timeout 最大等待时间（毫秒），默认 10 秒
     * @return true-弹窗已关闭，false-超时未检测到弹窗
     */
    suspend fun closePopup(timeout: Long = 10000L): Boolean {
        Log.d(TAG, "开始检测并关闭弹窗...（持续 ${timeout}ms）")

        val startTime = System.currentTimeMillis()
        var popup1Closed = false
        var popup2ClosedCount = 0

        while (System.currentTimeMillis() - startTime < timeout) {
            Log.d(TAG, "⏳ 检测弹窗...")

            // ========== 1. 优先处理弹窗1（遮挡层） ==========
            if (!popup1Closed) {
                val hasPopup1 = hasImageInRegion(
                    templateFileName = HOME_TEMPLATE,
                    region = ImageUtils.Region(380, 820, 250, 100),
                    threshold = 0.8f
                )

                if (hasPopup1) {
                    Log.d(TAG, "✅ 检测到弹窗1，执行返回操作")
                    if (goBackToHome()) {
                        popup1Closed = true
                        delay(500)
                        Log.d(TAG, "✅ 弹窗1已关闭，继续检测弹窗2")
                        continue
                    }
                } else {
                    // 弹窗1不存在，标记为已处理
                    popup1Closed = true
                    Log.d(TAG, "未检测到弹窗1，跳过")
                }
            }

            // ========== 2. 检测并关闭弹窗2 ==========
            // 只有弹窗1已处理，才真正检测弹窗2
            if (popup1Closed) {
                val closed2 = clickImage(
                    templateName = HOME_PAGE_POUPS2,
                    regionX = 620,
                    regionY = 210,
                    regionWidth = 80,
                    regionHeight = 80,
                    threshold = 0.8f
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
                    // 弹窗2检测不到，可能已关闭或今日不再提醒
                    if (popup2ClosedCount > 0) {
                        Log.d(TAG, "弹窗2已关闭完成")
                        return true
                    }
                    // 首次检测不到弹窗2，等待一下再试
                    if (System.currentTimeMillis() - startTime > 1500) {
                        Log.d(TAG, "弹窗2未出现（今日不再提醒）")
                        return true
                    }
                }
            }

            delay(300)
        }

        Log.d(TAG, "⏳ 超时")
        return popup1Closed
    }

    /**
     * 进入邮件页面
     *
     * 流程：
     * 1. 确认在首页
     * 2. 点击邮件图标
     * 3. 等待邮件页面加载
     * 4. 返回 EmailPage 对象
     *
     * @return EmailPage 对象
     */
    suspend fun enterEmail(): EmailPage {
        Log.d(TAG, "进入邮件页面")

        // 确保在首页
        if (!goHome()) {
            Log.w(TAG, "无法回到首页，进入邮件页面可能失败")
        }

        // 点击邮件图标
        clickMailIcon()

        // 等待页面加载
        delay(1000)

        return EmailPage(service, this)
    }

    /**
     * 进入竞技场页面
     *
     * @return ArenaPage 对象
     */
    suspend fun enterArena(): ArenaPage {
        Log.d(TAG, "进入竞技场页面")

        if (!goHome()) {
            Log.w(TAG, "无法回到首页，进入竞技场可能失败")
        }

        clickArenaIcon()
        delay(1000)

        return ArenaPage(service, this)
    }

    /**
     * 进入副本页面
     *
     * @return DungeonPage 对象
     */
    suspend fun enterDungeon(): DungeonPage {
        Log.d(TAG, "进入副本页面")

        if (!goHome()) {
            Log.w(TAG, "无法回到首页，进入副本可能失败")
        }

        clickDungeonIcon()
        delay(1000)

        return DungeonPage(service, this)
    }

    /**
     * 进入活动页面
     *
     * @return ActivityPage 对象
     */
    suspend fun enterActivity(): ActivityPage {
        Log.d(TAG, "进入活动页面")

        if (!goHome()) {
            Log.w(TAG, "无法回到首页，进入活动可能失败")
        }

        clickActivityIcon()
        delay(1000)

        return ActivityPage(service, this)
    }

    // ==================== 私有方法：点击各图标 ====================

    private fun clickMailIcon(): Boolean {
        Log.d(TAG, "点击邮件图标")

        // 方式1：文字定位
        val mailBtn = findNodeByText("邮件") ?: findNodeByDesc("邮件")
        if (mailBtn != null && clickNodeSafe(mailBtn)) {
            return true
        }

        // 方式2：图像识别
        if (clickByTemplateFile("mail_icon.png", 0.8f)) {
            return true
        }

        // 方式3：坐标点击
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



    suspend fun clickStore(): Boolean {
        val swipeByhome = swipeBy(x = 600, y = 600, deltaX = 200, deltaY = 601, duration = 300)
        if (swipeByhome){
            Log.d(TAG, "✅ 通过滑动到页面最右")
        }

        Log.d(TAG, "检测是否在首页点击clickStore")
        
        
        inHome()


        return false
    }


    // 识别找到好友入口(10,820,80,300)
    suspend fun enterFriend(): FriendPage? {
        // ✅ 确保在首页
        if (!goHome()) {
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
            Log.d(HomePage.TAG, "✅ 通过图像识别点击好友入口")
            return FriendPage(service)
        }
        return null

    }

    // 识别找到好友入口(10,820,80,300)
    // 进入聊天页面，返回 ChatPage 实例
    suspend fun enterChat(): ChatPage? {
        // ✅ 确保在首页
        if (!goHome()) {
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
            Log.d(HomePage.TAG, "✅ 通过图像识别点击聊天入口")
            delay(1000)
            return ChatPage(service)
        }

        Log.d(HomePage.TAG, "❌ 点击聊天入口失败")
        return null
    }

    suspend fun enterSetting(): SettingsPage? {
        // ✅ 确保在首页
        if (!goHome()) {
            Log.w(TAG, "无法回到首页")
            return null
        }

        tapPercent(0.04f, 0.05f)
        return SettingsPage(service)
    }



}



