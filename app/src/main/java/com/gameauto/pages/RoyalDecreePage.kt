// pages/VipPage.kt
package com.gameauto.pages

import android.util.Log
import com.gameauto.service.GameAccessibilityService
import com.gameauto.utils.ImageUtils

/**
 * 神魔页面 PO
 *
 * 功能：
 * - 神魔页面
 * - 购买神魔礼包
 */
class RoyalDecreePage(service: GameAccessibilityService) : BasePage(service) {

    companion object {



        private const val TAG = "RoyalDecreePage"

        // ==================== 模板常量 ====================
        // 礼包
        private const val TEMPLATE_GIFT = "templates/RoyalDecreePage/gift.png"
        // 免费
        private const val TEMPLATE_FREE = "templates/RoyalDecreePage/free.png"


        // ==================== 区域常量 ====================

        private val ALL_REGION = ImageUtils.Region(
            x = 0,
            y = 0,
            width = 720,
            height = 1280
        )

    }

    /**
     * 判断是否在设置页面
     */
    override suspend fun isCurrentPage(): Boolean {
        return hasImageInRegion(
            templateFileName = TEMPLATE_GIFT,
            threshold = 0.8f
        )
    }

    /**
     * 等待设置页面加载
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
     * 领取助战礼包
     */
    suspend fun goRoyalDecree(): Boolean {
        Log.d(TAG, "领取助战礼包")

        // 切换到神兽降世
        val clicked = clickImageOpencv(
            templateFileName = TEMPLATE_GIFT,
            region = null,
            threshold = 0.9f
        )
        if (clicked) {
            Log.d(TAG, "✅ 点击助战礼包入口 成功")
            delay(800)
            // 切换到神兽降世
            val clicked = clickImageOpencv(
                templateFileName = TEMPLATE_FREE,
                region = null,
                threshold = 0.9f
            )
            if (clicked) {
                Log.d(TAG, "✅ 点击领取助战免费礼包 成功")
                delay(800)
                return true
            }
        }
        Log.w(TAG, "切换到神兽降世 失败")
        return false
    }





}