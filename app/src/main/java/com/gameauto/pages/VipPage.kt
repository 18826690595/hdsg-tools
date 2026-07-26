// pages/VipPage.kt
package com.gameauto.pages

import android.util.Log
import com.gameauto.service.GameAccessibilityService
import com.gameauto.utils.ImageUtils
import com.gameauto.utils.ImageUtilsOpencv
import kotlinx.coroutines.delay

/**
 * 游戏设置页面 PO
 *
 * 功能：
 * - 进入设置页面
 * - 调整画质/音效
 * - 切换账号/退出登录
 * - 其他设置操作
 */
class VipPage(service: GameAccessibilityService) : BasePage(service) {

    companion object {



        private const val TAG = "VipPage"

        // ==================== 模板常量 ====================
        //领取按钮
        private const val TEMPLATE_CLAIM = "templates/vip_page/claim.png"

        // vip经验宝箱
        private const val TEMPLATE_CHEST_BTN = "templates/vip_page/chest.png"

        // ==================== 区域常量 ====================

        private val ALL_REGION = ImageUtilsOpencv.Region(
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
     * 退出登录
     */
    // SettingsPage.kt
    suspend fun claimChest(): Boolean {
        Log.d(TAG, "领取vip宝箱")

        // 点击宝箱按钮
        val clicked = clickImageOpencv(
            templateFileName = TEMPLATE_CLAIM,
            region = ALL_REGION,
            threshold = 0.8f
        )
        if (clicked) {
            Log.d(TAG, "✅ 点击宝箱成功")
            delay(1000)

            // 点击领取按钮
            val confirm = clickImageOpencv(
                templateFileName = TEMPLATE_CHEST_BTN,
                region = ALL_REGION,
                threshold = 0.8f
            )

            if (confirm) {
                Log.d(TAG, "✅ 领取vip奖励成功")
                delay(1000)
                return true
            }
        }
        Log.w(TAG, "领取vip奖励失败")
        return false
    }

    suspend fun tapClaimChest(): Boolean {
        Log.d(TAG, "领取vip宝箱")

        // 点击宝箱按钮
        tapPercent(0.92f, 0.23f)
        delay(1000)

        // 点击领取按钮
        tapPercent(0.5f, 0.55f)
        delay(300)
        Log.w(TAG, "领取vip奖励成功")
        return true
    }


}