package com.gameauto.pages

import android.util.Log
import com.gameauto.service.GameAccessibilityService
import com.gameauto.utils.ImageUtils
import com.gameauto.utils.ImageUtilsOpencv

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
        const val HOME_PAGE_CODE = "templates/home_page/code.png"
        // 联系客服不再提醒
        const val HOME_PAGE_CODE_NOT = "templates/home_page/code_not.png"
        // 关闭联系客服弹窗
        const val HOME_PAGE_CODE_X = "templates/home_page/code_x.png"

        // 好友入口
        const val HOME_PAGE_FRIENDS = "templates/home_page/friends.png"
        // 聊天入口
        const val HOME_PAGE_CHAT = "templates/home_page/chat_page.png"
        // vip入口
        const val HOME_PAGE_VIP = "templates/home_page/vip.png"
        // 首页特征元素-擂台
        const val HOME_TEMPLATE = "templates/home_page/home_page.png"

        // 军团入口
        const val HOME_PAGE_LEGION = "templates/home_page/legion.png"

        // 任务入口
        const val HOME_TASK_DOOR = "templates/home_page/TaskDoor.png"

        // 神魔入口
        const val HOME_PAGE_DEMON = "templates/home_page/demon.png"
        // 帝魂入口
        const val HOME_PAGE_DI_HUN = "templates/home_page/diHun.png"
        // 真灵
        const val HOME_SPIRIT = "templates/home_page/Spirit.png"
        // 皇榜
        const val HOME_PAGE_ROYAL_DECREE = "templates/home_page/royalDecree.png"
        // 充值页面
        const val HOME_RECHARGE = "templates/home_page/Recharge.png"
        // 福利页面
        const val HOME_WELFARE = "templates/home_page/Welfare.png"
        // 阵营夺魁
        const val HOME_CAMP = "templates/home_page/camp.png"

        // 入口Conquest
        const val HOME_CONQUEST = "templates/home_page/conquest.png"
        // 野外入口
        const val HOME_OUT_DOOR = "templates/home_page/outDoor.png"
        // 助战入口
        const val HOME_SUPPORT = "templates/home_page/Support.png"
        // 税收入口
        const val HOME_TAX = "templates/home_page/tax.png"
        // 领取免费税收
        const val HOME_FREE_TAX = "templates/home_page/FreeTax.png"
        // 试炼塔
        const val HOME_TOWER_DOOR = "templates/home_page/towerDoor.png"
        // 商店入口
        const val HOME_STORE = "templates/home_page/Store.png"
        // 将军府入口
        const val HOME_GENERAL = "templates/home_page/general.png"
        // 天降鸿运
        const val HOME_FORTUNE_EVENT = "templates/home_page/FortuneEvent.png"


        // 活动区域
        private val DEMON_REGION = ImageUtilsOpencv.Region(
            x = 0,
            y = 100,
            width = 720,
            height = 550
        )


        // 活动区域
        private val TEST_REGION = ImageUtilsOpencv.Region(
            x = 610,
            y = 200,
            width = 100,
            height = 356
        )




        // 军团区域
        private val LEGION_REGION = ImageUtilsOpencv.Region(
            x = 0,
            y = 1130,
            width = 720,
            height = 150
        )


        // 弹窗1搜索区域
        private val POPUP1_REGION = ImageUtilsOpencv.Region(
            x = 380,
            y = 820,
            width = 250,
            height = 100
        )

        // 弹窗2搜索区域
        private val POUPS2_REGION = ImageUtilsOpencv.Region(
            x = 620,
            y = 210,
            width = 80,
            height = 80
        )

        // 好友icon friends
        private val FRIENDS_REGION = ImageUtilsOpencv.Region(
            x = 10,
            y = 820,
            width = 80,
            height = 300
        )

        // 聊天icon
        private val CHAT__REGION = ImageUtilsOpencv.Region(
            x = 10,
            y = 820,
            width = 80,
            height = 300
        )


        // 首页检测擂台icon
        private val ARENA_REGION = ImageUtilsOpencv.Region(
            x = 100,
            y = 510,
            width = 300,
            height = 300
        )

        // VIP icon
        private val VIP_REGION = ImageUtilsOpencv.Region(
            x = 0,
            y = 0,
            width = 300,
            height = 300
        )

        // 所有弹窗模板
        private val POPUP_TEMPLATES = listOf(
            HOME_PAGE_POUPS1,
            HOME_PAGE_POUPS2,
            HOME_PAGE_CODE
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


    }

    // ==================== 检测方法 ====================

    /**
     * 检测是否在首页（实现 BasePage 的抽象方法）
     */
    override suspend fun isCurrentPage(): Boolean {
        return isAtHome()
    }

    /**
     * 纯检测是否在首页 — 不关闭弹窗、不改变任何状态
     * 仅做一次图像识别，供任务入口快速判断
     */
    suspend fun isAtHome(): Boolean {
        val hasHomeIcon = hasImageOpencv(
            templateFileName = HOME_TEMPLATE,
            region = ARENA_REGION,
            threshold = 0.8f
        )
        if (hasHomeIcon) {
            Log.d(TAG, "✅ isAtHome: 已在首页")
        } else {
            Log.d(TAG, "❌ isAtHome: 不在首页")
        }
        return hasHomeIcon
    }

    /**
     * 检测是否在首页（旧版，含弹窗关闭）
     * @deprecated 任务中请用 isAtHome()；登录后请用 confirmAtHome()
     */
    @Deprecated("Use isAtHome() or confirmAtHome() instead", ReplaceWith("isAtHome()"))
    suspend fun inHome(timeout: Long = 15000L): Boolean {
        Log.d(TAG, "inHome（旧版，含弹窗关闭）")
        closePopup(timeout)
        return isAtHome()
    }

    // ==================== 导航方法 ====================

    /**
     * 快速返回首页
     * - 滑动 + 点返回主城
     * - isAtHome 失败后扫弹窗（可能是弹窗挡住了首页图标）
     */
    suspend fun goHomeFast(): Boolean {
        Log.d(TAG, "goHomeFast: 快速返回首页")

        val maxRetries = 5
        var retryCount = 0
        while (retryCount < maxRetries) {
            Log.d(TAG, "goHomeFast: 第 ${retryCount + 1} 次尝试")
            var i = 0
            while (i < 3) {
                tapPercent(0.05f, 0.97f)
                delay(500)
                i++
            }
            swipeBy(x = 200, y = 600, deltaX = 600, deltaY = 20, duration = 300)
            delay(500)

            if (isAtHome()) {
                Log.d(TAG, "✅ goHomeFast: 成功回到首页")
                return true
            }

            // 不在首页 → 可能是弹窗挡住了，先扫一次弹窗
            Log.d(TAG, "goHomeFast: 不在首页，尝试关弹窗...")
            closePopup(timeout = 1200L)

            if (isAtHome()) {
                Log.d(TAG, "✅ goHomeFast: 关弹窗后找到首页")
                return true
            }

            retryCount++
        }
        Log.w(TAG, "❌ goHomeFast: 5 次重试后仍无法回到首页")
        return false
    }

    /**
     * 返回首页（任务入口调用版）
     * 流程：检测 → 不在就 goHomeFast → 扫弹窗 → 确认
     */
    suspend fun returnToHome(): Boolean {
        // 1. 先检测是否已在首页
        if (isAtHome()) {
            // 已在首页，但弹窗可能刚冒出来挡入口
            closePopup(timeout = 1200L)
            if (isAtHome()) {
                Log.d(TAG, "✅ returnToHome: 已在首页，弹窗已清"); return true
            }
            // closePopup 可能把弹窗关了，首页图标出来了 → 走下面
            Log.d(TAG, "returnToHome: 关弹窗后重新检测到首页")
        }

        // 2. 不在首页 → 先返回
        Log.d(TAG, "returnToHome: 不在首页，执行 goHomeFast")
        if (!goHomeFast()) {
            Log.w(TAG, "❌ returnToHome: goHomeFast 失败"); return false
        }

        // 3. 返回后扫弹窗（返回过程中弹窗可能冒出来）
        closePopup(timeout = 1200L)

        val finalCheck = isAtHome()
        if (finalCheck) Log.d(TAG, "✅ returnToHome: 回到首页 + 弹窗已清")
        else Log.w(TAG, "⚠️ returnToHome: goHomeFast 成功但最终仍不在首页")
        return finalCheck
    }

    /**
     * 确认在首页（登录完成后使用）
     * - 先在首页持续检测弹窗 5 秒（登录后弹窗可能延迟 3-5 秒才冒出来）
     * - 再确认在首页
     * - 这是唯一会彻底关弹窗的地方；后续 returnToHome 只做快速处理
     */
    suspend fun confirmAtHome(popupTimeoutMs: Long = 3000L): Boolean {
        Log.d(TAG, "confirmAtHome: 登录后确认首页 + 持续关弹窗 ${popupTimeoutMs}ms")

        if (!goHomeFast()) {
            Log.w(TAG, "❌ confirmAtHome: 无法回到首页"); return false
        }

        // 关键：登录后弹窗需要时间冒出来，先等 1 秒让画面稳定
        delay(1000)

        // 持续检测并关闭弹窗（比 returnToHome 的 1.5 秒更久，确保所有弹窗都冒出来）
        Log.d(TAG, "confirmAtHome: 持续检测弹窗 ${popupTimeoutMs}ms...")
        closePopup(timeout = popupTimeoutMs)

        // 最后再确认一次真的在首页
        if (!isAtHome()) {
            Log.w(TAG, "⚠️ confirmAtHome: 关弹窗后又不在首页了")
            goHomeFast()
            closePopup(timeout = 1000L)
        }

        return true
    }

    /**
     * 完整版：确保在首页（旧版，等价 confirmAtHome）
     * @deprecated 登录后用 confirmAtHome()；任务中用 returnToHome()
     */
    @Deprecated("Use confirmAtHome() instead", ReplaceWith("confirmAtHome()"))
    suspend fun goHome(): Boolean {
        return confirmAtHome()
    }

    /**
     * 确保首页干净（持续检测弹窗）
     * 专门用于需要确保页面干净的场景
     */
    suspend fun ensureHomePageClean(timeoutMs: Long = 10000L): Boolean {
        Log.d(TAG, "确保首页干净（持续检测弹窗 ${timeoutMs}ms）...")

        // 先回到首页
        if (!returnToHome()) {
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
     * 关闭弹窗（快速检测一次，单次 timeout 短）
     */
    suspend fun closePopup(): Boolean {
        return closePopupInternal(singleCheckMs = 800)
    }

    /**
     * 关闭弹窗（持续检测）
     * @param timeout 最大检测总时长（毫秒）
     */
    suspend fun closePopup(timeout: Long = 8000L): Boolean {
        return closePopupInternal(singleCheckMs = timeout)
    }

    /**
     * 统一的弹窗关闭实现
     * @param singleCheckMs 单次检测的超时时间（同时也是循环总时长）
     */
    private suspend fun closePopupInternal(singleCheckMs: Long): Boolean {
        Log.d(TAG, "closePopup: 检测弹窗（单次/总时长 ${singleCheckMs}ms）")

        val startTime = System.currentTimeMillis()
        var popup1Closed = false
        var popup3Closed = false
        var popup2ClosedCount = 0

        while (System.currentTimeMillis() - startTime < singleCheckMs) {
            Log.d(TAG, "⏳ 检测弹窗...")
            tapPercent(0.05f, 0.97f)  // 点返回，防止其他弹窗阻碍检测

            // ========== 1. 联系客服弹窗 ==========
            if (!popup3Closed) {
                val codePopup = hasImageOpencv(
                    templateFileName = HOME_PAGE_CODE,
                    threshold = 0.8f
                )

                if (codePopup) {
                    Log.d(TAG, "✅ 检测到联系客服弹窗")
                    val codeNotBtn = clickImageOpencv(
                        templateFileName = HOME_PAGE_CODE_NOT,
                        timeoutMs = singleCheckMs,
                        threshold = 0.8f
                    )
                    if (codeNotBtn) {
                        Log.d(TAG, "✅ 已勾选不再提醒")
                        val closeX = clickImageOpencv(
                            templateFileName = HOME_PAGE_CODE_X,
                            timeoutMs = singleCheckMs,
                            threshold = 0.8f
                        )
                        if (closeX) {
                            popup3Closed = true
                            delay(500)
                            Log.d(TAG, "✅ 联系客服弹窗已关闭")
                        }
                    }
                } else {
                    popup3Closed = true
                    Log.d(TAG, "未检测到联系客服弹窗")
                }
            }

            // ========== 2. 弹窗1（强制弹窗） ==========
            if (!popup1Closed) {
                val hasPopup1 = hasImageOpencv(
                    templateFileName = HOME_PAGE_POUPS1,
                    region = POPUP1_REGION,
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

            // ========== 3. 弹窗2 ==========
            if (popup1Closed && popup3Closed) {
                val closed2 = clickImageOpencv(
                    templateFileName = HOME_PAGE_POUPS2,
                    region = POUPS2_REGION,
                    timeoutMs = singleCheckMs,
                    threshold = 0.8f
                )

                if (closed2) {
                    popup2ClosedCount++
                    Log.d(TAG, "✅ 关闭弹窗2（第 ${popup2ClosedCount} 次）")
                    if (popup2ClosedCount >= 2) {
                        Log.d(TAG, "✅ 弹窗2已完全关闭"); return true
                    }
                    delay(300)
                } else {
                    if (popup2ClosedCount > 0) {
                        Log.d(TAG, "✅ 弹窗2已关闭完成"); return true
                    }
                    if (System.currentTimeMillis() - startTime > 1500) {
                        Log.d(TAG, "弹窗2未出现（今日不再提醒）"); return true
                    }
                }
            }

            delay(300)
        }

        Log.d(TAG, "⏳ 弹窗检测超时")
        return popup1Closed && popup3Closed
    }


    suspend fun goBackHome(): Boolean {
        return goOpencvBack()
    }


    // ==================== 页面入口方法 ====================

    /**
     * 进入邮件页面
     */
    suspend fun enterEmail(): EmailPage {
        Log.d(TAG, "进入邮件页面")

        if (!returnToHome()) {
            Log.w(TAG, "无法回到首页，进入邮件页面可能失败")
        }

        delay(1000)
        return EmailPage(service, this)
    }

    /**
     * 进入竞技场页面
     */
    suspend fun enterArena(): ArenaPage? {
        Log.d(TAG, "进入竞技场页面")

        if (!returnToHome()) {
            Log.w(TAG, "无法回到首页，进入竞技场可能失败")
        }
        val clickButtonIcon = clickImageOpencv(
            templateFileName = HOME_TEMPLATE,
            region = ARENA_REGION,
            threshold = 0.8f
        )

        if (clickButtonIcon) {
            Log.d(TAG, "✅ 通过图像识别点击擂台入口")
            delay(300)
            return ArenaPage(service)
        }


        delay(300)
        return null
    }





    /**
     * 进入好友页面
     */
    suspend fun enterFriend(): FriendPage? {
        if (!returnToHome()) {
            Log.w(TAG, "无法回到首页")
            return null
        }

        val clickButtonIcon = clickImageOpencv(
            templateFileName = HOME_PAGE_FRIENDS,
            region = FRIENDS_REGION,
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
        if (!returnToHome()) {
            Log.w(TAG, "无法回到首页")
            return null
        }

        val clickButtonIcon = clickImageOpencv(
            templateFileName = HOME_PAGE_CHAT,
            region = CHAT__REGION,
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
        if (!returnToHome()) {
            Log.w(TAG, "无法回到首页")
            return null
        }

        tapPercent(0.04f, 0.05f)
        delay(500)
        return SettingsPage(service)
    }

    /**
     * 进入VIP页面
     */
    suspend fun enterVip(): VipPage? {
        if (!returnToHome()) {
            Log.w(TAG, "无法回到首页")
            return null
        }
        val clickButtonIcon = clickImageOpencv(
            templateFileName = HOME_PAGE_VIP,
            region = VIP_REGION,
            threshold = 0.7f
        )
        // 兜底坐标点击
        if (!clickButtonIcon){
            tapPercent(0.08f, 0.1f)
        }
        Log.d(TAG, "点击vip入口")
        delay(300)
        return VipPage(service)
    }


    // 试炼塔入口
    suspend fun enterTower(): TowerPage? {
        if (!returnToHome()) {
            Log.w(TAG, "无法回到首页")
            return null
        }
        delay(300)

        // 识别点击试炼塔入口
        val clickButtonIcon = clickImageOpencv(
            templateFileName = HOME_TOWER_DOOR,
            region = null,
            threshold = 0.8f
        )
        if (clickButtonIcon) {
            Log.d(TAG, "✅ 通过图像识别点击试炼塔入口")
            delay(1000)
            return TowerPage(service)
        }
        return null
    }

    // 商店入口
    suspend fun enterStore(): StorePage? {
        if (!returnToHome()) {
            Log.w(TAG, "无法回到首页")
            return null
        }
        delay(300)
        // 滑动到最右边
        val res = swipeBy(x = 600, y = 800, deltaX = -400, deltaY = 0, duration = 300)
        Log.d(TAG, "首页滑动到最右${res}")

        delay(500)

        val clickButtonIcon = clickImageOpencv(
            templateFileName = HOME_STORE,
            region = null,
            threshold = 0.8f
        )
        if (clickButtonIcon) {
            Log.d(TAG, "点击商店入口")
            delay(1000)
            return StorePage(service)
        }
        return null


    }

    // 将军府入口
    suspend fun enterRecruit(): RecruitPage? {
        if (!returnToHome()) {
            Log.w(TAG, "无法回到首页")
            return null
        }
        delay(300)
        // 滑动到最右边
        val res = swipeBy(x = 600, y = 800, deltaX = -400, deltaY = 0, duration = 300)
        Log.d(TAG, "首页滑动到最右${res}")

        delay(500)


        //点击将军府
        val clickButtonIcon = clickImageOpencv(
            templateFileName = HOME_GENERAL,
            region = null,
            threshold = 0.8f
        )
        if (clickButtonIcon) {
            Log.d(TAG, "点击 将军府入口")
            delay(1000)
            return RecruitPage(service)
        }
        return null
    }

    // 任务入口
    suspend fun enterTaskDoor(): TaskPage? {
        if (!returnToHome()) {
            Log.w(TAG, "任务入口")
            return null
        }
        delay(300)

        // 识别点击任务入口
        val clickButtonIcon = clickImageOpencv(
            templateFileName = HOME_TASK_DOOR,
            region = null,
            threshold = 0.8f
        )

        if (clickButtonIcon) {
            Log.d(TAG, "✅ 通过图像识别点击任务入口")
            delay(1000)
            return TaskPage(service)
        }
        return null
    }


    // 神魔活动入口
    suspend fun enterDemonActivity(): ActivityPage? {
        if (!returnToHome()) {
            Log.w(TAG, "无法回到首页")
            return null
        }
        delay(300)

        // 识别点击军团
        val clickButtonIcon = clickImageOpencv(
            templateFileName = HOME_PAGE_DEMON,
            region = DEMON_REGION,
            threshold = 0.8f
        )

        if (clickButtonIcon) {
            Log.d(TAG, "✅ 通过图像识别点击神魔活动入口")
            delay(1000)
            return ActivityPage(service)
        }
        return null
    }


    // 帝魂活动入口
    suspend fun enterDiHunActivity(): ActivityPage? {
        if (!returnToHome()) {
            Log.w(TAG, "无法回到首页")
            return null
        }
        delay(300)

        // 识别点击帝魂
        val clickButtonIcon = clickImageOpencv(
            templateFileName = HOME_PAGE_DI_HUN,
            region = DEMON_REGION,
            threshold = 0.8f
        )

        if (clickButtonIcon) {
            Log.d(TAG, "✅ 通过图像识别点击 帝魂 活动入口")
            delay(1000)
            return ActivityPage(service)
        }
        return null
    }


    // 真灵活动入口
    suspend fun enterSpiritActivity(): ActivityPage? {
        if (!returnToHome()) {
            Log.w(TAG, "无法回到首页")
            return null
        }
        delay(300)

        // 识别点击净世真灵
        val clickButtonIcon = clickImageOpencv(
            templateFileName = HOME_SPIRIT,
            region = DEMON_REGION,
            threshold = 0.8f
        )

        if (clickButtonIcon) {
            Log.d(TAG, "✅ 通过图像识别点击 真灵 活动入口")
            delay(1000)
            return ActivityPage(service)
        }
        return null
    }


    // 皇榜活动入口
    suspend fun enterRoyalDecree(): RoyalDecreePage? {
        if (!returnToHome()) {
            Log.w(TAG, "无法回到首页")
            return null
        }
        delay(300)

        // 识别点击皇榜
        val clickButtonIcon = clickImageOpencv(
            templateFileName = HOME_PAGE_ROYAL_DECREE,
            region = DEMON_REGION,
            threshold = 0.8f
        )

        if (clickButtonIcon) {
            Log.d(TAG, "✅ 通过图像识别点击 皇榜 活动入口")
            delay(1000)
            return RoyalDecreePage(service)
        }
        return null
    }


    // 天降鸿运活动入口
    suspend fun enterFortuneEvent(): ActivityPage? {
        if (!returnToHome()) {
            Log.w(TAG, "天降鸿运活动入口")
            return null
        }
        delay(300)

        // 识别点击军团
        val clickButtonIcon = clickImageOpencv(
            templateFileName = HOME_FORTUNE_EVENT,
            region = DEMON_REGION,
            threshold = 0.8f
        )

        if (clickButtonIcon) {
            Log.d(TAG, "✅ 通过图像识别点击天降鸿运活动入口")
            delay(1500)
            return ActivityPage(service)
        }
        return null
    }

    // 充值入口、每周每月礼包
    suspend fun enterRechargePage(): RechargePage? {
        if (!returnToHome()) { Log.w(TAG, "无法回到首页"); return null }
        delay(300)

        // 识别点击充值
        val clickButtonIcon = clickImageOpencv(
            templateFileName = HOME_RECHARGE,
            region = DEMON_REGION,
            threshold = 0.8f
        )
        if (clickButtonIcon) {
            Log.d(TAG, "✅ 通过图像识别点击充值入口")
            delay(1000)
            return RechargePage(service)
        }

        return null
    }



    // 福利入口、每日礼包
    suspend fun enterWelfarePage(): WelfarePage? {
        if (!returnToHome()) { Log.w(TAG, "无法回到首页"); return null }
        delay(300)

        // 识别点击福利入口
        val clickButtonIcon = clickImageOpencv(
            templateFileName = HOME_WELFARE,
            region = DEMON_REGION,
            threshold = 0.8f
        )
        if (clickButtonIcon) {
            Log.d(TAG, "✅ 通过图像识别点击福利入口")
            delay(1000)
            return WelfarePage(service)
        }

        return null
    }



    // 阵营夺魁
    suspend fun enterCamp(): CampPage? {
        if (!returnToHome()) { Log.w(TAG, "无法回到首页"); return null }
        delay(300)

        // 识别点击福利入口
        val clickButtonIcon = clickImageOpencv(
            templateFileName = HOME_CAMP,
            region = DEMON_REGION,
            threshold = 0.8f
        )
        if (clickButtonIcon) {
            Log.d(TAG, "✅ 通过图像识别点击福利入口")
            delay(1000)
            return CampPage(service)
        }

        return null
    }





    // 征战入口
    suspend fun enterConquest(): ConquestPage? {
        if (!returnToHome()) {
            Log.w(TAG, "无法回到首页")
            return null
        }
        delay(300)

        // 识别点击征战
        val clickButtonIcon = clickImageOpencv(
            templateFileName = HOME_CONQUEST,
            region = LEGION_REGION,
            threshold = 0.8f
        )

        if (clickButtonIcon) {
            Log.d(TAG, "✅ 通过图像识别点击征战入口")
            delay(1000)
            return ConquestPage(service)
        }

        return null
    }



    // 军团入口
    suspend fun enterLegion(): LegionPage? {
        if (!returnToHome()) {
            Log.w(TAG, "无法回到首页")
            return null
        }
        delay(300)

        // 识别点击军团
        val clickButtonIcon = clickImageOpencv(
            templateFileName = HOME_PAGE_LEGION,
            region = LEGION_REGION,
            threshold = 0.8f
        )

        if (clickButtonIcon) {
            Log.d(TAG, "✅ 通过图像识别点击军团入口")
            delay(1000)
            return LegionPage(service)
        }

        return null
    }

    // 野外入口
    suspend fun enterOutdoor(): OutDoorPage? {
        if (!returnToHome()) { Log.w(TAG, "无法回到首页"); return null }
        delay(300)

        // 识别点击野外
        val clickButtonIcon = clickImageOpencv(
            templateFileName = HOME_OUT_DOOR,
            region = LEGION_REGION,
            threshold = 0.8f
        )

        if (clickButtonIcon) {
            Log.d(TAG, "✅ 通过图像识别点击野外入口")
            delay(1000)
            return OutDoorPage(service)
        }

        return null
    }


    // 助战入口
    suspend fun enterSupport(): SupportPage? {
        if (!returnToHome()) {
            Log.w(TAG, "无法回到首页")
            return null
        }
        delay(300)

        // 识别点击野外
        val clickButtonIcon = clickImageOpencv(
            templateFileName = HOME_SUPPORT,
            region = LEGION_REGION,
            threshold = 0.8f
        )

        if (clickButtonIcon) {
            Log.d(TAG, "✅ 通过图像识别点击征战入口")
            delay(1000)
            return SupportPage(service)
        }

        return null
    }


    // 税收
    suspend fun enterTax(): Boolean {
        if (!returnToHome()) {
            Log.w(TAG, "无法回到首页")
            return false
        }
        delay(300)

        // 识别点击税收入口
        val clickButtonIcon = clickImageOpencv(
            templateFileName = HOME_TAX,
            region = null,
            threshold = 0.8f
        )

        if (clickButtonIcon) {
            Log.d(TAG, "✅ 通过图像识别点击税收入口")
            delay(500)
            // 领取免费税收

            for (index in 0 until 9){
                val clickButtonIcon = clickImageOpencv(
                    templateFileName = HOME_FREE_TAX,
                    region = null,
                    timeoutMs = 1000,
                    threshold = 0.9f
                )
                if (clickButtonIcon) {
                    Log.d(TAG, "✅ 领取免费税收成功")
                    delay(100)
                    continue
                }

                // 如果第二次开始没有免费税收则提前退出循环
                if (index >= 1){
                    break
                }
            }
            return true

        }

        return false
    }





}