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
class BoGuPage(service: GameAccessibilityService) : BasePage(service) {

    companion object {



        private const val TAG = "DungeonPage"

        // ==================== 模板常量 ====================
        // 领取收益
        private const val TEMPLATE_REVENUE = "templates/BoGuPage/revenue.png"
        // 寻经问道
        private const val TEMPLATE_REASON = "templates/BoGuPage/reason.png"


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
            templateFileName = TEMPLATE_REVENUE,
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
     * 博古通今收益
     */
    suspend fun goRevenue(): Boolean {
        Log.d(TAG, "攻城奖励")
        delay(500)

        // 点击征收
        val clicked =  clickImageOpencv(
            templateFileName = TEMPLATE_REVENUE,
            region = null,
            threshold = 0.8f
        )
        if (clicked){
            Log.w(TAG, "领取收益成功")
            delay(1000)
            repeat(2) { index ->
                tapPercent(0.3f, 0.95f)
                delay(1000)
            }
            return true
        }
        return false
    }


    /**
     * 切换到寻经问道
     */
    suspend fun goReason(): ActivityPage? {
        Log.d(TAG, "切换到寻经问道")
        delay(500)

        // 点击征收
        val clicked =  clickImageOpencv(
            templateFileName = TEMPLATE_REASON,
            region = null,
            threshold = 0.8f
        )
        if (clicked){
            Log.w(TAG, "切换到寻经问道 成功")
            delay(1000)

            return ActivityPage(service)
        }
        Log.w(TAG, "切换到寻经问道 失败")
        return null
    }




}