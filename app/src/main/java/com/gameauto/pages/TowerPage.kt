// pages/TowerPage.kt
package com.gameauto.pages

import android.util.Log
import com.gameauto.service.GameAccessibilityService
import com.gameauto.utils.ImageUtils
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

        // vip经验宝箱
        private const val TEMPLATE_CHEST_BTN = "templates/tower_page/chest.png"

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
     * 出战
     */
    suspend fun doFight(): BattlePage? {
        Log.d(TAG, "出战")
        delay(500)
        // 点击挑战按钮
        val clicked = clickImage(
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


}