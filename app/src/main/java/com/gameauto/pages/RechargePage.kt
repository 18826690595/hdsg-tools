// pages/VipPage.kt
package com.gameauto.pages

import android.util.Log
import com.gameauto.service.GameAccessibilityService
import com.gameauto.utils.ImageUtils
import kotlinx.coroutines.delay

/**
 * 神魔页面 PO
 *
 * 功能：
 * - 神魔页面
 * - 购买神魔礼包
 */
class RechargePage(service: GameAccessibilityService) : BasePage(service) {

    companion object {



        private const val TAG = "RechargePage"

        // ==================== 模板常量 ====================
        //免费领取按钮
        private const val TEMPLATE_FREE = "templates/RechargePage/free.png"
        // 切换每月礼包
        private const val TEMPLATE_MONTHLY = "templates/RechargePage/Monthly.png"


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
            templateFileName = TEMPLATE_FREE,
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
     * 领取免费奖励
     */
    suspend fun goFree(): Boolean {
        Log.d(TAG, "领取免费奖励")

        // 点击宝箱按钮
        val clicked = clickImageOpencv(
            templateFileName = TEMPLATE_FREE,
            region = null,
            timeoutMs = 1000,
            threshold = 0.9f
        )
        if (clicked) {
            Log.d(TAG, "✅ 领取免费奖励 成功")
            return true
        }
        Log.w(TAG, "领取免费奖励 失败")
        return false
    }


    /**
     * 切换每月礼包
     */
    suspend fun goMonthly(): Boolean {
        Log.d(TAG, "切换每月礼包")

        // 点击宝箱按钮
        val clicked = clickImageOpencv(
            templateFileName = TEMPLATE_MONTHLY,
            region = null,
            timeoutMs = 1000,
            threshold = 0.8f
        )
        if (clicked) {
            Log.d(TAG, "✅ 切换每月礼包 成功")
            return true
        }
        Log.w(TAG, "切换每月礼包 失败")
        return false
    }



}