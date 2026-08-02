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
class ChiBiPage(service: GameAccessibilityService) : BasePage(service) {

    companion object {



        private const val TAG = "DungeonPage"

        // ==================== 模板常量 ====================
        // 扫荡
        private const val TEMPLATE_SWEEPING = "templates/ChiBiPage/sweeping.png"
        // 一键扫荡
        private const val TEMPLATE_ONE_CLICK_SWEEPING = "templates/ChiBiPage/oneClickSweeping.png"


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
            templateFileName = TEMPLATE_SWEEPING,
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
     * 扫荡操作
     */
    suspend fun goSweeping(): Boolean {
        Log.d(TAG, "祭祀操作")
        delay(500)
        // 点击一键扫荡
        val confirm = clickImageOpencv(
            templateFileName = TEMPLATE_ONE_CLICK_SWEEPING,
            region = null,
            threshold = 0.8f
        )

        if (confirm) {
            Log.d(TAG, "✅ 一键扫荡操作 成功")
            delay(1000)

            // 点击扫荡
            val confirm = clickImageOpencv(
                templateFileName = TEMPLATE_SWEEPING,
                region = null,
                threshold = 0.8f
            )

            if (confirm) {
                Log.d(TAG, "✅ 扫荡操作 成功")
                delay(1000)
                repeat(2){index->
                    tapPercent(0.5f, 0.2f)
                    delay(1000)
                }
            }
        }

        Log.w(TAG, "扫荡失败")
        return false
    }



}