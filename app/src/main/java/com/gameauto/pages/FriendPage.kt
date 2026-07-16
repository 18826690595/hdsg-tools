// pages/FriendPage.kt
package com.gameauto.pages

import android.util.Log
import com.gameauto.service.GameAccessibilityService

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
        private const val TEMPLATE_GIFT_SEND = "templates/friend/gift_send_btn.png"
        private const val TEMPLATE_GIFT_SUCCESS = "templates/friend/gift_success.png"
        private const val TEMPLATE_GIFT_ALL = "templates/friend_page/gift_all_btn.png"
        private const val TEMPLATE_GIFT_RECEIVE = "templates/friend/gift_receive.png"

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

        val startTime = System.currentTimeMillis()
        val timeout = 5000L  // 5 秒超时
        var attempt = 0

        while (System.currentTimeMillis() - startTime < timeout) {
            attempt++
            Log.d(FriendPage.TAG, "⏳ 第 $attempt 次检测一键赠礼按钮...")

            val clicked = clickImage(
                templateName = TEMPLATE_GIFT_ALL,
                regionX = 420,
                regionY = 1050,
                regionWidth = 300,
                regionHeight = 100,
                threshold = 0.8f
            )

            if (clicked) {
                Log.d(FriendPage.TAG, "✅ 通过图像识别点击一键赠礼（耗时 ${System.currentTimeMillis() - startTime}ms）")
                return true
            }

            // 等待 300ms 再试
            delay(300)
        }

        Log.d(FriendPage.TAG, "❌ 5秒内未找到一键赠礼按钮，共尝试 $attempt 次")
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







}