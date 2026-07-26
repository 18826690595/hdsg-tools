// pages/DungeonPage.kt
package com.gameauto.pages

import android.util.Log
import com.gameauto.service.GameAccessibilityService
import com.gameauto.utils.ImageUtilsOpencv

/**
 * 游戏设置页面 PO
 *
 * 功能：
 * - 进入设置页面
 * - 调整画质/音效
 * - 切换账号/退出登录
 * - 其他设置操作
 */
class VientianePage(service: GameAccessibilityService) : BasePage(service) {

    companion object {



        private const val TAG = "DungeonPage"

        // ==================== 模板常量 ====================
        // 每日奖励
        private const val TEMPLATE_DAILY_REWARD = "templates/VientianePage/dailyReward.png"
        // 领取
        private const val TEMPLATE_RECEIVE = "templates/VientianePage/receive.png"


        // ==================== 区域常量 ====================

        private val INDICATOR_REGION = ImageUtilsOpencv.Region(
            x = 600,
            y = 900,
            width = 120,
            height = 300
        )

        private val LOGOUT_REGION = ImageUtilsOpencv.Region(
            x = 200,
            y = 700,
            width = 300,
            height = 190
        )
    }

    /**
     * 判断是否在设置页面
     */
    override suspend fun isCurrentPage(): Boolean {
        return hasImageInRegion(
            templateFileName = TEMPLATE_DAILY_REWARD,
            threshold = 0.8f
        ) || findNodeByText("联盟") != null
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
     * 领取万象每日奖励
     */
    suspend fun goSacrifice(): Boolean {
        Log.d(TAG, "领取万象奖励")
        delay(500)
        // 点击祭祀入口
        val confirm = clickImageOpencv(
            templateFileName = TEMPLATE_DAILY_REWARD,
            region = null,
            threshold = 0.8f
        )

        if (confirm) {
            Log.d(TAG, "✅ 每日奖励入口点击 成功")
            delay(1000)

            // 点击祭祀
            val confirm = clickImageOpencv(
                templateFileName = TEMPLATE_RECEIVE,
                region = null,
                threshold = 0.8f
            )

            if (confirm) {
                Log.d(TAG, "✅ 领取万象奖励 成功")
                delay(1000)

            }
            repeat(2) { index ->
                tapPercent(0.3f, 0.95f)
                delay(1000)
            }
            return true
        }

        Log.w(TAG, "领取万象奖励失败")
        return false
    }



}