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
class SevenStarsPage(service: GameAccessibilityService) : BasePage(service) {

    companion object {



        private const val TAG = "DungeonPage"

        // ==================== 模板常量 ====================
        private const val TEMPLATE_START = "templates/SevenStarsPage/Start.png"
        // 勾选
        private const val TEMPLATE_CHECK = "templates/SevenStarsPage/Check.png"
        // 确定
        private const val TEMPLATE_SURE = "templates/SevenStarsPage/sure.png"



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
            templateFileName = TEMPLATE_START,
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
     * 点击开始
     */
    suspend fun goStart(): Boolean {

        // 点击挑战
        val confirm = clickImageOpencv(
            templateFileName = TEMPLATE_START,
            region = null,
            threshold = 0.8f
        )

        if (confirm) {
            Log.d(TAG, "✅ 点击开始 成功")
            delay(1000)
            return true
        }
        return false
    }


    /**
     * 跳过购买骰子弹窗
     */
    suspend fun goCheckSure(): Boolean {

        // 跳过购买骰子弹窗
        val confirm = clickImageOpencv(
            templateFileName = TEMPLATE_CHECK,
            region = null,
            threshold = 0.8f
        )

        if (confirm) {
            Log.d(TAG, "✅ 点击勾选 成功")
            delay(300)
            val confirm = clickImageOpencv(
                templateFileName = TEMPLATE_SURE,
                region = null,
                threshold = 0.8f
            )

            if (confirm) {
                Log.d(TAG, "✅ 点击确定 成功")
                delay(1000)
                return true
            }
        }
        return false
    }



}