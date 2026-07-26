// pages/TowerPage.kt
package com.gameauto.pages

import android.util.Log
import com.gameauto.service.GameAccessibilityService
import com.gameauto.utils.ImageUtilsOpencv
import kotlinx.coroutines.delay

/**
 * 试炼塔页面
 */
class TowerPage(service: GameAccessibilityService) : BasePage(service) {

    companion object {



        private const val TAG = "TowerPage"

        // ==================== 模板常量 ====================
        //挑战按钮
        private const val TEMPLATE_ATTACK = "templates/tower_page/attack.png"

        // 领取入口
        private const val TEMPLATE_CHEST_BTN = "templates/tower_page/Chest.png"

        // 领取按钮
        private const val TEMPLATE_CLAIM_BTN = "templates/tower_page/Claim.png"

        // ==================== 区域常量 ====================

        private val ALL_REGION = ImageUtilsOpencv.Region(
            x = 0,
            y = 0,
            width = 720,
            height = 1280
        )

        //奖励区域Claim
        private val CLAIM_REGION = ImageUtilsOpencv.Region(
            x = 620,
            y = 200,
            width = 100,
            height = 260
        )

        //领取区域Claim
        private val CLICK_CLAIM_REGION = ImageUtilsOpencv.Region(
            x = 238,
            y = 961,
            width = 258,
            height = 130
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
     * 挑战试炼塔
     */
    suspend fun doFight(): BattlePage? {
        Log.d(TAG, "挑战")
        delay(500)
        // 点击挑战按钮
        val clicked = clickImageOpencv(
            templateFileName = TEMPLATE_ATTACK,
            region = ALL_REGION,
            threshold = 0.8f
        )
        if (clicked) {
            Log.d(TAG, "✅ 点击出战成功")
            delay(500)
            return BattlePage(service)
        }
        Log.w(TAG, "❌ 点击出战按钮失败")
        return null
    }



    /**
     * 领取试炼塔奖励
     */
    suspend fun doClaim(): Boolean {
        Log.d(TAG, "试炼塔奖励")
        delay(500)
        // 点击挑战按钮
        val clicked = clickImageOpencv(
            templateFileName = TEMPLATE_CHEST_BTN,
            region = CLAIM_REGION,
            threshold = 0.6f
        )
        if (clicked) {
            val clickedClaim = clickImageOpencv(
                templateFileName = TEMPLATE_CLAIM_BTN,
                region = CLICK_CLAIM_REGION,
                threshold = 0.8f
            )
            if (clickedClaim) {
                Log.d(TAG, "✅ 试炼塔奖励领取成功")
                delay(1000)
                tapPercent(0.4f, 0.95f)
                delay(500)
                return true
            }

        }
        Log.w(TAG, "❌ 试炼塔奖励领取失败")
        return false
    }


}