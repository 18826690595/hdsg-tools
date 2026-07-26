// pages/FriendPage.kt
package com.gameauto.pages

import android.util.Log
import com.gameauto.service.GameAccessibilityService
import com.gameauto.utils.ImageUtils
import com.gameauto.utils.ImageUtilsOpencv

/**
 * 好友页面 PO
 *
 * 功能：
 * - 赠礼给所有好友
 * - 领取回礼
 * - 批量操作
 */
class FriendPage(service: GameAccessibilityService) : BasePage(service) {

    companion object {
        private const val TAG = "FriendPage"

        // ==================== 模板常量 ====================
        private const val TEMPLATE_PAGE_INDICATOR = "templates/friend/page_indicator.png"
        private const val TEMPLATE_GIFT_BTN = "templates/friend/gift_btn.png"
        private const val TEMPLATE_GIFT_ALL = "templates/friend_page/gift_all_btn.png"
        // 切磋
        private const val TEMPLATE_SPAR = "templates/friend_page/spar.png"

        // 一键赠礼按钮区域参数
        private val GIFT_ALL_REGION = ImageUtilsOpencv.Region(
            x = 420,
            y = 1050,
            width = 300,
            height = 100
        )



        // 切磋区域 30,900,675,380
        private val SPAR_REGION = ImageUtilsOpencv.Region(
            x = 30,
            y = 900,
            width = 675,
            height = 380
        )


        // ==================== 坐标配置 ====================
        private val GIFT_COORDINATES = listOf(
            Pair(100, 300), Pair(300, 300), Pair(500, 300),
            Pair(100, 500), Pair(300, 500), Pair(500, 500),
            Pair(100, 700), Pair(300, 700), Pair(500, 700)
        )
        private val CONFIRM_COORDINATES = Pair(360, 640)
        private val CLOSE_COORDINATES = Pair(100, 100)
    }

    /**
     * 判断是否在好友页面
     */
    override suspend fun isCurrentPage(): Boolean {
        return hasImageInRegion(
            templateFileName = TEMPLATE_PAGE_INDICATOR,
            threshold = 0.8f
        ) || hasImageInRegion(
            templateFileName = TEMPLATE_GIFT_BTN,
            threshold = 0.7f
        )
    }

    /**
     * 等待好友页面加载
     */
    suspend fun waitForPageLoad(timeout: Long = 5000L): Boolean {
        val startTime = System.currentTimeMillis()
        while (System.currentTimeMillis() - startTime < timeout) {
            if (isCurrentPage()) return true
            delay(300)
        }
        return false
    }






    /**
     * 一键赠礼
     */
    suspend fun giftAllInOne(): Boolean {
        Log.d(TAG, "尝试一键赠礼...")
        // 点击好友列表，确认在好友列表
        delay(500)
        clickFriendList()

        val clicked = clickImageOpencv(
            templateFileName = TEMPLATE_GIFT_ALL,
            region = GIFT_ALL_REGION,
            threshold = 0.8f
        )

        if (clicked) {
            Log.d(FriendPage.TAG, "✅ 通过图像识别点击一键赠礼")
            delay(300)
            return true
        }


        Log.d(FriendPage.TAG, "❌ 未找到一键赠礼按钮")
        return false
    }

    // ==================== 赠礼核心功能 ====================

    /**
     * 执行赠礼（完整流程）
     */
    /**
     * 执行一键赠礼（完整流程）
     * @return true 表示一键赠礼成功，false 表示失败
     */
    suspend fun executeGiftAll(): Boolean {
        Log.d(FriendPage.TAG, "========== 开始执行一键赠礼 ==========")

        if (!waitForPageLoad()) {
            Log.e(FriendPage.TAG, "好友页面加载超时")
            return false
        }

        val success = giftAllInOne()

        if (success) {
            Log.d(FriendPage.TAG, "========== ✅ 一键赠礼成功 ==========")
        } else {
            Log.d(FriendPage.TAG, "========== ❌ 一键赠礼失败 ==========")
        }

        return success
    }


    // 点击好友头像
    suspend fun clickFriendAvatar() {
        // 滑动到顶部
        // swipeBy(x = 300, y = 300, deltaX = 20, deltaY = 600, duration = 300)


        tapPercent(0.12f, 0.2f)
        Log.d(FriendPage.TAG, "点击好友头像")
        delay(300)


    }


    // 与玩家切磋
    suspend fun spar(): BattlePage? {

        //点击好友头像
        clickFriendAvatar()

        //点击切磋
        val clickSpar = clickImageOpencv(
            templateFileName = TEMPLATE_SPAR,
            region = SPAR_REGION,
            threshold = 0.8f
        )

        if (clickSpar) {
            Log.d(FriendPage.TAG, "✅ 通过图像识别点击切磋")
            delay(1000)
            return BattlePage(service)
        }

        return null


    }


    // 切磋窗口兜底关闭

    suspend fun clickFriend() {

        // 图像识别点击返回 暂无需求
        delay(2300)


        // 通过坐标点击返回
        tapPercent(0.88f, 0.03f)
        Log.d(FriendPage.TAG, "点击好友列表")
        delay(300)



    }


    // 点击进入好友列表
    suspend fun clickFriendList() {

        // 图像识别点击返回 暂无需求


        // 通过坐标点击返回
        tapPercent(0.88f, 0.95f)
        Log.d(FriendPage.TAG, "点击好友列表")
        delay(300)



    }







}