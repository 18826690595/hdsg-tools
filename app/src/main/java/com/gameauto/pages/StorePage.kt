// pages/StorePage.kt
package com.gameauto.pages

import android.util.Log
import com.gameauto.service.GameAccessibilityService
import com.gameauto.utils.ImageUtilsOpencv

/**
 * 试炼塔页面
 */
class StorePage(service: GameAccessibilityService) : BasePage(service) {

    companion object {



        private const val TAG = "StorePage"

        // ==================== 模板常量 ====================
        //挑战按钮
        private const val TEMPLATE_BUY = "templates/store_page/buy.png"

        // vip经验宝箱
        private const val TEMPLATE_CHEST_BTN = "templates/store_page/chest.png"

        // ==================== 区域常量 ====================

        private val ALL_REGION = ImageUtilsOpencv.Region(
            x = 0,
            y = 0,
            width = 720,
            height = 1280
        )

        private val BUY_REGION = ImageUtilsOpencv.Region(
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
            templateFileName = TEMPLATE_CHEST_BTN,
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
     * 购买名将令
     */
    suspend fun doBuy(): Boolean {
        Log.d(TAG, "购买名将令")

        //点击名将令
        tapPercent(0.2f, 0.5f)
        delay(500)

        // 点击购买按钮
        val clicked = clickImageOpencv(
            templateFileName = TEMPLATE_BUY,
            region = BUY_REGION,
            threshold = 0.8f
        )
        if (clicked) {
            Log.d(TAG, "✅ 购买成功")
            delay(1000)
            return true
        }
        Log.w(TAG, "❌ 购买失败")
        return false
    }


}